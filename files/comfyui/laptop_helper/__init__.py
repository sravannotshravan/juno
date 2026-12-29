"""For ComfyUI on this laptop: shares the graphics card with the local language models, one prompt at a time,
and saves models that a workflow asks for in the folder they belong in, instead of the browser's Downloads."""
import asyncio, glob, http.client, json, logging, os, re, select, threading, time, urllib.parse
import aiohttp, torch
from aiohttp import web
import comfy.model_management as mm
import execution, folder_paths
from server import PromptServer

NODE_CLASS_MAPPINGS = {}
WEB_DIRECTORY = "./web"
SERVER = PromptServer.instance; Q = SERVER.prompt_queue; ROUTES = SERVER.routes
LOCK = ("127.0.0.1", int(os.environ.get("LAPTOP_LOCK_PORT", "8090")))

# ---------- the graphics card: no prompt runs without holding the lock ----------
class Turn:
    """This ComfyUI's place in the line for the graphics card. The lock is held for as long as the connection is open."""
    # state: none, waiting, held or used.
    def __init__(self): self.lock = threading.Lock(); self.state = "none"; self.conn = self.sock = self.keep = None; self.error = ""  # none, waiting, held, used
    # Gets in line for the graphics card, unless it is already waiting or has it.
    def ask(self):
        with self.lock:
            if self.state != "none": return
            self.state = "waiting"; self.error = ""; self.conn = c = http.client.HTTPConnection(*LOCK, timeout=2400)
        threading.Thread(target=self.wait, args=(c,), daemon=True).start()
    # Waits in the background until the lock says "yours". Keeps the connection open, because that holds the turn.
    def wait(self, c):
        late = threading.Timer(1.5, lambda: self.tell("waiting")); late.start(); err = ""
        try:
            c.request("POST", "/picture", b""); self.sock = c.sock; r = c.getresponse()  # the socket stays open until r is let go
            if r.status != 200: err = json.loads(r.read())["error"]["message"]
            elif r.fp.readline() != b"yours\n": err = "The graphics card lock gave an unexpected answer."
        except Exception as e: err = f"The service that shares the graphics card does not answer ({e}). Nothing was run, so that two models never load at once."
        late.cancel(); self.tell("ready")
        with self.lock:
            if self.conn is not c: return
            self.keep = None if err else r; self.error = err; self.state = "held"
        wake()
    # Gives the turn back by closing the connection. Also ends a wait.
    def end(self):
        with self.lock:
            c, self.conn, self.keep, self.state = self.conn, None, None, "none"
        if c:
            try: self.sock and self.sock.shutdown(2)  # also ends a wait that is still going on
            except OSError: pass
            c.close()
        wake()
    # Whether the lock closed the connection, for example because it was restarted.
    def lost(self):
        try: return bool(select.select([self.sock], [], [], 0)[0])
        except (OSError, ValueError, AttributeError, TypeError): return True
    # Tells ComfyUI's window how the turn stands.
    def tell(self, s): SERVER.send_sync("laptop.card", {"state": s})
TURN = Turn()
# Has ComfyUI look at its queue again.
def wake():
    f = getattr(Q, "on_change", None)
    if f: f()
real_get, real_run = Q.get, execution.PromptExecutor.execute_async
def get(timeout=None):
    """Hands out a prompt only when it is this ComfyUI's turn. Until then it stays in the queue, where it can be cancelled."""
    if not Q.queue:
        if TURN.state in ("held", "waiting"): TURN.end()  # it was cancelled meanwhile
        return real_get(timeout)
    if TURN.state == "held" and not TURN.error and TURN.lost(): TURN.end()  # the lock service restarted: ask again
    if TURN.state == "held":
        item = real_get(timeout)
        if item is not None: TURN.state = "used"
        return item
    TURN.ask(); return None
# Runs a job only if ComfyUI really has the graphics card to itself. Otherwise the job fails with the reason.
async def run(self, prompt, prompt_id, extra_data={}, execute_outputs=[]):
    try:
        if TURN.state == "used" and not TURN.error and TURN.conn: return await real_run(self, prompt, prompt_id, extra_data, execute_outputs)
        why = TURN.error or "This prompt did not have the graphics card to itself, so it was not run."
        logging.error(why); p = execution.PromptRun(prompt_id, extra_data.get("client_id")); p.success = False; n = next(iter(prompt), None)
        p.history_result = {"outputs": {}, "meta": {}}
        self.add_message(p, "execution_start", {"prompt_id": prompt_id}, broadcast=False)
        self.add_message(p, "execution_error", {"prompt_id": prompt_id, "node_id": n, "node_type": prompt[n]["class_type"] if n else "", "executed": [], "exception_message": why, "exception_type": "GraphicsCardBusy", "traceback": [], "current_inputs": {}, "current_outputs": []}, broadcast=False)
        return p
    finally: TURN.end()
Q.get = get; execution.PromptExecutor.execute_async = run
# Makes a queue function that also has ComfyUI look at its queue again afterwards.
def then_wake(f):
    # Does the same as f, then wakes the queue.
    def g(*a, **k):
        try: return f(*a, **k)
        finally: wake()
    return g
Q.delete_queue_item, Q.wipe_queue = then_wake(Q.delete_queue_item), then_wake(Q.wipe_queue)  # a cancelled prompt gives up its place

def far():
    """How much of the picture or video is made, 0 to 1: the steps of the sampler, which take nearly all of the time."""
    try:
        from comfy_execution import progress; p = progress.get_progress_state(); l = [s for i, s in list(p.nodes.items()) if s["max"] > 1 and "Sampler" in p.dynprompt.get_node(i)["class_type"]]
        return round(max((min(1.0, s["value"] / s["max"]) for s in l), default=0.0), 3)
    except Exception: return 0.0
# How ComfyUI is doing: loaded models, memory, its turn, how far the picture is, and what waits.
@ROUTES.get("/laptop/card")
async def card(request): return web.json_response({"models": len(mm.current_loaded_models), "reserved": torch.cuda.memory_reserved() if torch.cuda.is_available() else 0, "turn": TURN.state, "far": far() if TURN.state == "used" else 0.0, "queue": Q.get_tasks_remaining(), "downloads": sum(j["status"] in ACTIVE for j in JOBS.values())})
# Has ComfyUI let go of its models.
@ROUTES.post("/laptop/unload")
async def unload(request):
    await request.json(); Q.set_flag("unload_models", True); Q.set_flag("free_memory", True); wake(); return web.json_response({"ok": True})

# ---------- model downloads ----------
JOBS, TASKS, ACTIVE = {}, {}, ("pending", "downloading")
ENDS = (".safetensors", ".sft", ".ckpt", ".pth", ".pt", ".bin", ".gguf")
HOSTS = ("huggingface.co", "civitai.com", "civitai.red", "github.com")
KNOWN = None
def known():
    """Which folder the ready-made and the saved workflows want each link in."""
    global KNOWN
    if KNOWN is None:
        KNOWN = {}
        # Collects every link that comes with a folder.
        def walk(o):
            if isinstance(o, dict):
                if o.get("url") and o.get("directory"): KNOWN.setdefault(clean(str(o["url"])), str(o["directory"]))
                for v in o.values(): walk(v)
            elif isinstance(o, list):
                for v in o: walk(v)
        import comfyui_workflow_templates_json as t
        for f in glob.glob(os.path.dirname(t.__file__) + "/templates/*.json") + glob.glob(folder_paths.get_user_directory() + "/*/workflows/**/*.json", recursive=True):
            try:
                with open(f, encoding="utf-8") as h: walk(json.load(h))
            except (OSError, ValueError): pass
    return KNOWN
clean = lambda u: u.split("?")[0].split("#")[0]
def folder_for(url, hint):
    """The kind of model: from the workflow, else from the link's own path. None if it is not clear."""
    all_ = folder_paths.folder_names_and_paths; ok = lambda d: d if d in all_ and d not in ("custom_nodes", "configs") else None
    for d in (hint, known().get(clean(url))):
        if d and ok(d): return d
    parts = urllib.parse.unquote(clean(url)).lower().split("/"); names = {"unet": "diffusion_models", "clip": "text_encoders", "lora": "loras", "checkpoint": "checkpoints", "text_encoder": "text_encoders", "controlnets": "controlnet"}
    for p in reversed(parts[:-1]):
        if ok(names.get(p, p)): return names.get(p, p)
    return next((d for w, d in (("lora", "loras"), ("vae", "vae"), ("controlnet", "controlnet")) if w in parts[-1]), None)
# Whether a download address is https and belongs to one of the known sites.
def allowed(url):
    u = urllib.parse.urlsplit(url); return u.scheme == "https" and u.hostname in HOSTS and u.port in (None, 443) and not u.username
# A download without the fields that are only for this program.
def show(j): return {k: v for k, v in j.items() if k[0] != "_"}
# Tells ComfyUI's window how a download stands.
def tell(j): SERVER.send_sync("laptop.download", show(j))
# Downloads a model, goes on after a break, and puts the file in its folder once it is complete.
async def fetch(j):
    part = j["_path"] + ".part"; tries = 0; last = 0
    try:
        async with aiohttp.ClientSession(timeout=aiohttp.ClientTimeout(total=None, sock_connect=30, sock_read=60), trust_env=True) as s:
            while True:
                have = os.path.getsize(part) if os.path.exists(part) else 0
                try:
                    async with s.get(j["url"], headers={"Range": f"bytes={have}-", "Accept-Encoding": "identity"} if have else {"Accept-Encoding": "identity"}) as r:
                        if r.status in (401, 403): raise PermissionError("This model needs you to sign in or accept its terms on its website first.")
                        if r.status == 416: os.remove(part); have = 0; raise aiohttp.ClientError("starting over")
                        if r.status >= 400: raise ValueError(f"The website answered with error {r.status}.")
                        if "text/html" in r.headers.get("Content-Type", ""): raise ValueError("The link leads to a web page, not to a model.")
                        if r.status != 206: have = 0
                        size = int(r.headers.get("Content-Length") or 0) + have; free = os.statvfs(os.path.dirname(part)); free = free.f_bavail * free.f_frsize
                        if size - have > free - 2 * 10**9: raise ValueError(f"Not enough disk space: it needs {(size - have) / 1e9:.1f} GB, and {free / 1e9:.1f} GB is free.")
                        j.update(status="downloading", totalBytes=size, receivedBytes=have); tell(j)
                        with open(part, "ab" if have else "wb") as f:
                            async for b in r.content.iter_chunked(1 << 20):
                                await asyncio.to_thread(f.write, b); j["receivedBytes"] += len(b)
                                if time.monotonic() - last > .5: last = time.monotonic(); tell(j)
                        if size > have and j["receivedBytes"] != size: raise aiohttp.ClientError("the connection ended early")
                    break
                except (aiohttp.ClientError, asyncio.TimeoutError, ConnectionError) as e:
                    tries += 1
                    if tries > 5: raise ValueError(f"The connection keeps failing: {e}. Try again to go on from where it stopped.")
                    await asyncio.sleep(2 * tries)
        if j["_path"].endswith((".safetensors", ".sft")):
            with open(part, "rb") as f:
                n = int.from_bytes(f.read(8), "little"); good = 2 <= n <= 10**8 and f.read(1) == b"{"
            if not good: os.remove(part); raise ValueError("The file that came is not a model.")
        os.replace(part, j["_path"]); folder_paths.filename_list_cache.pop(j["directory"], None); j.update(status="completed")
    except asyncio.CancelledError:
        j.update(status="cancelled")
        if os.path.exists(part): os.remove(part)
    except Exception as e: j.update(status="error", error=str(e) or type(e).__name__); logging.error("Model download: %s", j["error"])
    tell(j)

# All downloads and how they stand.
@ROUTES.get("/laptop/downloads")
async def downloads(request): return web.json_response([show(j) for j in JOBS.values()])
# Starts a download after checking the address, the name, the folder and the free space.
@ROUTES.post("/laptop/download")
async def download(request):
    q = await request.json(); url = str(q.get("url") or ""); name = os.path.basename(str(q.get("name") or "") or urllib.parse.unquote(clean(url)))
    bad = lambda m, **k: web.json_response({"error": m, **k}, status=400)
    if not allowed(url): return bad("Models are only downloaded from Hugging Face, Civitai and GitHub.")
    if not name.lower().endswith(ENDS) or name.startswith(".") or re.search(r"[\x00-\x1f\\/]", name): return bad("That is not a model file.")
    d = q.get("directory") if q.get("chosen") else await asyncio.to_thread(folder_for, url, q.get("directory"))
    if d not in folder_paths.folder_names_and_paths or d in ("custom_nodes", "configs"): return bad("Which kind of model is it?", choose=sorted(k for k in folder_paths.folder_names_and_paths if k not in ("custom_nodes", "configs")))
    paths = folder_paths.get_folder_paths(d); path = os.path.join(next((p for p in paths if os.path.basename(p) == d), paths[0]), name); i = f"{d}/{name}"
    if i in JOBS and JOBS[i]["status"] in ACTIVE: return web.json_response(show(JOBS[i]))
    if os.path.exists(path): return bad(f"{name} is already in {d}.", have=True)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    j = JOBS[i] = {"id": i, "url": url, "filename": name, "directory": d, "status": "pending", "receivedBytes": 0, "totalBytes": 0, "_path": path}
    TASKS[i] = asyncio.create_task(fetch(j)); tell(j); return web.json_response(show(j))
# Cancels a download.
@ROUTES.post("/laptop/download/cancel")
async def cancel(request):
    i = (await request.json()).get("id")
    if i in TASKS: TASKS[i].cancel()
    return web.json_response({"ok": True})
