#!/usr/bin/python3
"""Loads Strata models on demand. Apps connect to 127.0.0.1:8090/v1; the model named
in a request is started from its Strata preset, replacing any other model.

It also holds the lock on the graphics card. Every prompt, for a language model or for ComfyUI,
waits in one line. Its turn starts when what runs before it has ended and the other side's model
is verified to be gone. If that can't be verified, the prompt is refused, never run next to it.

models.json maps model IDs to Strata presets, or to {"llama": [options]} for a model that llama.cpp runs.
Both kinds use port 8080, so only one of them can ever be there.
"""
import http.client, json, os, re, select, socket, subprocess, sys, threading, time, urllib.request
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

PORT, UPSTREAM = int(os.environ.get("ONDEMAND_PORT", "8090")), ("127.0.0.1", 8080)
COMFY = int(os.environ.get("ONDEMAND_COMFY_PORT", "8188"))
PATIENCE = 1800  # seconds a prompt waits for its turn
IDLE = float(os.environ.get("ONDEMAND_IDLE_MINUTES", "15")) * 60
STRATA = os.path.expanduser("~/.local/bin/strata")
LLAMA, UNIT = os.path.expanduser("~/.local/share/llama/current/llama-server"), "llama-ondemand.service"
MODELS = os.path.join(os.path.dirname(os.path.abspath(__file__)), "models.json")
SKIP = {"connection", "keep-alive", "transfer-encoding", "content-length", "host", "te", "trailer", "upgrade", "proxy-authorization", "accept-encoding"}
cv = threading.Condition()
used, active, images, owned, last_use, line = False, 0, 0, None, time.monotonic(), []  # answers and pictures being made, and who waits, in order

class Refused(Exception):
    def __init__(self, code, msg): super().__init__(msg); self.code = code

class Gone(Exception): pass

def log(*a): print(*a, flush=True)
def presets():
    """The models that can be used now. One whose files are still being downloaded is left out until they are all there."""
    with open(MODELS) as f: return {i: p for i, p in json.load(f).items() if isinstance(p, str) or os.path.exists(LLAMA) and all(os.path.exists(os.path.expanduser(x)) for x in p["llama"] if x.endswith(".gguf"))}

def get_ids(port):
    try:
        with urllib.request.urlopen(f"http://127.0.0.1:{port}/v1/models", timeout=3) as r:
            return [m["id"] for m in json.load(r)["data"]]
    except Exception: return []

def listening(port):
    with socket.socket() as s: s.settimeout(0.5); return s.connect_ex(("127.0.0.1", port)) == 0

def strata(*a, timeout):
    try: r = subprocess.run([STRATA, "launch", *a], capture_output=True, text=True, timeout=timeout, stdin=subprocess.DEVNULL)
    except subprocess.TimeoutExpired: return False, "timed out"
    return r.returncode == 0, (r.stdout + r.stderr).strip()[-600:]

def start(model):
    """Starts a model with the program it belongs to. Returns whether it worked, and what the program said."""
    p = presets()[model]
    if isinstance(p, str): return strata("--preset", p, "--yes", "--no-tui", timeout=900)  # Strata may update itself first
    subprocess.run(["systemctl", "--user", "reset-failed", UNIT], capture_output=True)
    r = subprocess.run(["systemd-run", "--user", "-q", "--collect", "--unit", UNIT, LLAMA, "--alias", model, "--host", UPSTREAM[0], "--port", str(UPSTREAM[1]), *(os.path.expanduser(a) for a in p["llama"])], capture_output=True, text=True)
    end = time.monotonic() + 180
    while r.returncode == 0 and time.monotonic() < end:
        if model in get_ids(UPSTREAM[1]) and healthy(): return True, ""
        if subprocess.run(["systemctl", "--user", "is-active", "-q", UNIT]).returncode: break
        time.sleep(.3)
    subprocess.run(["systemctl", "--user", "stop", UNIT], capture_output=True)
    return False, r.stderr or subprocess.run(["journalctl", "--user", "-u", UNIT, "-n", "5", "-o", "cat", "--no-pager"], capture_output=True, text=True).stdout

def stop(model):
    p = presets()[model]
    if isinstance(p, str): strata("--stop", "--preset", p, timeout=90)
    else: subprocess.run(["systemctl", "--user", "stop", UNIT], capture_output=True, timeout=90)

def healthy():
    try:
        with urllib.request.urlopen(f"http://127.0.0.1:{UPSTREAM[1]}/health", timeout=3) as r: return r.status == 200
    except OSError: return False

def fitted(model, body):
    """llama.cpp switches thinking on and off in its own way."""
    if isinstance(presets().get(model), str): return body
    d = json.loads(body); e = d.pop("reasoning_effort", None); k = d.setdefault("chat_template_kwargs", {}); k.setdefault("enable_thinking", e != "none")
    if "max_completion_tokens" in d: d.setdefault("max_tokens", d.pop("max_completion_tokens"))
    if "reasoning_budget_tokens" in d: d["thinking_budget_tokens"] = d.pop("reasoning_budget_tokens")
    return json.dumps(d).encode()

def steady(body):
    """OpenSky doesn't say how freely a model may answer. For clicks, little freedom is best."""
    if b'"desktop"' not in body: return body
    try:
        d = json.loads(body)
        if "temperature" in d or not any(t["function"]["name"] == "desktop" for t in d.get("tools") or []): return body
        return json.dumps({**d, "temperature": 0.1}).encode()
    except (ValueError, KeyError, TypeError, AttributeError): return body

def reread(text):
    """Reads a list or object that a model wrote as text. The only slip it mends is a missing quote around a key, exactly where reading fails."""
    for _ in range(100):
        try: v = json.loads(text)
        except json.JSONDecodeError as e:
            m = re.compile(r'(\w+)"?(?=\s*:)').match(text, e.pos) if e.msg.startswith("Expecting property name") else None
            if not m: return None
            text = text[:e.pos] + '"' + m[1] + '"' + text[m.end():]
        else: return v if isinstance(v, (list, dict)) else None

def mended(body, data):
    """Qwen sometimes gives a tool a list as text. Hand it on as the list the tool asked for; leave everything else alone."""
    try:
        kinds = {t["function"]["name"]: t["function"]["parameters"].get("properties", {}) for t in json.loads(body)["tools"]}
        reply, changed = json.loads(data), False
        for c in reply["choices"]:
            for t in c["message"].get("tool_calls") or []:
                f = t["function"]; args = json.loads(f["arguments"])
                for k, v in args.items():
                    if isinstance(v, str) and kinds.get(f["name"], {}).get(k, {}).get("type") in ("array", "object") and (new := reread(v)) is not None: args[k] = new; changed = True
                f["arguments"] = json.dumps(args, ensure_ascii=False)
        return json.dumps(reply, ensure_ascii=False).encode() if changed else data
    except (ValueError, KeyError, TypeError, AttributeError): return data

def holder(port):
    """The process that listens on a port."""
    r = subprocess.run(["ss", "-Hltnp", f"sport = :{port}"], capture_output=True, text=True).stdout
    return int(m[1]) if (m := re.search(r"pid=(\d+)", r)) else None

def on_card(pid):
    """MiB of graphics memory a process holds."""
    r = subprocess.run(["nvidia-smi", "--query-compute-apps=pid,used_memory", "--format=csv,noheader,nounits"], capture_output=True, text=True, timeout=20)
    if r.returncode: raise Refused(503, "The graphics card does not answer, so it is not certain that it is free.")
    return sum(int(l.split(",")[1]) for l in r.stdout.splitlines() if l.split(",")[0].strip() == str(pid))

def comfy(path, body=None):
    q = urllib.request.Request(f"http://127.0.0.1:{COMFY}/laptop/{path}", None if body is None else json.dumps(body).encode(), {"Content-Type": "application/json"})
    with urllib.request.urlopen(q, timeout=10) as r: return json.load(r)

def empty_comfy():
    """Has ComfyUI let go of its models, and checks that it did."""
    end = time.monotonic() + 30
    while listening(COMFY):
        try: comfy("unload", {}); break
        except Exception as e:  # it may just be starting or closing; only an old one answers that it doesn't know the question
            if isinstance(e, urllib.error.HTTPError) and e.code in (404, 405) or time.monotonic() > end: raise Refused(503, "ComfyUI is open, but it does not share the graphics card. Close it, then open it again from its icon.")
            time.sleep(.4)
    else: return
    pid = holder(COMFY); end = time.monotonic() + 90
    while time.monotonic() < end:
        try:
            c = comfy("card")
            if c["models"] == 0 and c["turn"] != "used" and (not pid or on_card(pid) < 1000): return
        except OSError:
            if not listening(COMFY): return
        time.sleep(.3)
    raise Refused(503, "ComfyUI did not let go of its model, so nothing else was loaded.")

def unload():
    """Stops the language model that is loaded, whichever it is, and checks that it is gone."""
    global owned
    if get_ids(47831): raise Refused(503, "The Strata app has a model loaded. Unload it there, then try again.")
    now = get_ids(UPSTREAM[1])
    if not now:
        if listening(UPSTREAM[1]): subprocess.run(["systemctl", "--user", "stop", UNIT], capture_output=True, timeout=90)  # a llama.cpp model that was still loading
        if listening(UPSTREAM[1]): raise Refused(503, "Port 8080 is used by something else.")
        owned = None; return
    old = presets().get(now[0]); pid = holder(UPSTREAM[1])
    if not old: raise Refused(503, f"{now[0]} is already running and isn't managed here. Stop it, then try again.")
    log("unloading", now[0]); stop(now[0]); owned = None; end = time.monotonic() + 60
    while listening(UPSTREAM[1]) or pid and (os.path.exists(f"/proc/{pid}") or on_card(pid)):
        if time.monotonic() > end: raise Refused(503, f"{now[0]} did not let go of the graphics card, so nothing else was loaded.")
        time.sleep(.2)

def load(model):
    """Makes `model` the loaded one. Runs with no other prompt active."""
    global owned
    empty_comfy()
    if model in get_ids(UPSTREAM[1]): return
    unload(); t = time.monotonic(); log("loading", model)
    ok, out = start(model)
    if not ok or model not in get_ids(UPSTREAM[1]):
        log("failed:", out); raise Refused(503, f"{model} could not be loaded: {out[-300:]}")
    owned = model; log(f"ready {model} in {time.monotonic() - t:.0f}s")

def client_gone(sock):
    """True when the app that asked has hung up."""
    try:
        if not select.select([sock], [], [], 0)[0]: return False
        return sock.recv(1, socket.MSG_PEEK) == b""
    except OSError: return True

def acquire(model, sock):
    """Waits in line for the graphics card, then counts this prompt as active. model None: a picture."""
    global active, images, last_use
    if model and model not in presets(): raise Refused(404, f"'{model}' is not here. It may still be downloading, or it is missing in {MODELS}.")
    me = object(); end = time.monotonic() + PATIENCE
    def wait_until(ready):
        while not ready():
            if client_gone(sock): raise Gone()
            if time.monotonic() > end: raise Refused(503, "The graphics card is still busy with another prompt. Try again later.")
            cv.wait(.5)
    with cv: line.append(me)
    try:
        with cv:
            wait_until(lambda: line[0] is me and not images and not active)
        # first in line: nobody else starts anything until this one leaves the line
        if model: load(model)
        else: unload()
        if client_gone(sock): raise Gone()
        with cv:
            if model: active += 1
            else: images += 1
    finally:
        with cv: line.remove(me); last_use = time.monotonic(); cv.notify_all()

def release(picture=False):
    global active, images, last_use
    with cv:
        if picture: images -= 1
        else: active -= 1
        last_use = time.monotonic(); cv.notify_all()

def idle_watch():
    global owned
    while True:
        time.sleep(min(30, IDLE / 2))
        with cv:
            if owned and not active and not images and not line and time.monotonic() - last_use > IDLE:
                log("idle")
                try: unload()
                except Refused as e: log(e)

CALM = 600  # seconds the laptop stays awake after the last prompt: a coding task may run commands between two prompts
def battery_low():
    """On battery with 10% or less: then sleeping is better than running empty."""
    def read(p):
        try:
            with open(p) as f: return f.read().strip()
        except OSError: return ""
    d = "/sys/class/power_supply/"; n = os.listdir(d) if os.path.isdir(d) else []
    return any(read(d + x + "/type") == "Battery" and read(d + x + "/scope") != "Device" and read(d + x + "/status") == "Discharging" and int(read(d + x + "/capacity") or 100) <= 10 for x in n)
def working():
    return bool(active or images or line or used and time.monotonic() - last_use < CALM)
def keep_awake():
    """Holds off automatic sleep while a prompt is waiting or being worked on. Closing the lid still puts the laptop to sleep."""
    global used
    hold = None
    while True:
        with cv: used = used or bool(active or images or line); want = working()
        want = want and not battery_low()
        if hold and hold.poll() is not None: hold = None
        if want and not hold: hold = subprocess.Popen(["systemd-inhibit", "--what=sleep:idle", "--mode=block", "--who=AI models", "--why=A model is working", "sleep", "infinity"], stdin=subprocess.DEVNULL); log("staying awake")
        elif hold and not want: hold.terminate(); hold.wait(10); hold = None; log("may sleep again")
        time.sleep(2)

class H(BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.1"
    def log_message(self, *a): pass

    def send(self, code, obj):
        b = json.dumps(obj).encode()
        try:
            self.send_response(code); self.send_header("Content-Type", "application/json"); self.send_header("Content-Length", str(len(b))); self.end_headers(); self.wfile.write(b)
        except OSError: self.close_connection = True

    def allowed(self):
        """Keep web pages from using this address."""
        host = (self.headers.get("Host") or "").rsplit(":", 1)[0]
        if host in ("127.0.0.1", "localhost") and not self.headers.get("Origin", "").startswith("http"): return True
        self.close_connection = True; self.send(403, {"error": {"message": "Local apps only."}}); return False

    def do_GET(self):
        if not self.allowed(): return
        if self.path.rstrip("/") in ("/v1/models", "/models"):
            up = get_ids(UPSTREAM[1])
            return self.send(200, {"object": "list", "data": [{"id": m, "object": "model", "owned_by": "strata", "status": {"value": "loaded" if m in up else "unloaded"}} for m in presets()]})
        if self.path == "/state": return self.send(200, {"answers": active, "pictures": images, "waiting": len(line), "loaded": get_ids(UPSTREAM[1])})
        self.send(404, {"error": {"message": "Not found."}})

    def picture(self):
        """Lends the graphics card to ComfyUI for one prompt: for as long as it keeps this connection open."""
        self.close_connection = True
        try: acquire(None, self.connection)
        except Gone: return
        except Refused as e: return self.send(e.code, {"error": {"message": str(e)}})
        log("picture starts")
        try:
            self.wfile.write(b"HTTP/1.1 200 OK\r\nContent-Type: text/plain\r\nConnection: close\r\n\r\nyours\n"); self.wfile.flush()
            while not client_gone(self.connection): select.select([self.connection], [], [], 5)
        except OSError: pass
        finally: release(True); log("picture ended")

    def do_POST(self):
        if not self.allowed(): return
        if self.path == "/picture": return self.picture()
        if self.path == "/load":  # only loads: for apps that start a model before they use it
            try: acquire(json.loads(self.rfile.read(int(self.headers.get("Content-Length") or 0)))["model"], self.connection)
            except Gone: self.close_connection = True; return
            except Refused as e: return self.send(e.code, {"error": {"message": str(e)}})
            except (ValueError, KeyError): return self.send(400, {"error": {"message": "Expected JSON with a model name."}})
            release(); return self.send(200, {"ok": True})
        try:
            body = self.rfile.read(int(self.headers.get("Content-Length") or 0)); model = json.loads(body)["model"]
        except Exception: return self.send(400, {"error": {"message": "Expected JSON with a model name."}})
        try: acquire(model, self.connection)
        except Gone: log("request for", model, "was abandoned"); self.close_connection = True; return
        except Refused as e: return self.send(e.code, {"error": {"message": str(e), "type": "strata_ondemand"}})
        up = None
        try:
            up = http.client.HTTPConnection(*UPSTREAM, timeout=1800)
            up.request("POST", self.path, fitted(model, steady(body)), {k: v for k, v in self.headers.items() if k.lower() not in SKIP})
            r = up.getresponse(); self.send_response(r.status)
            for k, v in r.getheaders():
                if k.lower() not in SKIP | {"date", "server"}: self.send_header(k, v)
            self.send_header("Transfer-Encoding", "chunked"); self.end_headers()
            whole = r.status == 200 and "json" in (r.getheader("Content-Type") or "") and b'"tools"' in body
            if whole and (data := mended(body, r.read())): self.wfile.write(b"%x\r\n%s\r\n" % (len(data), data))
            while chunk := r.read1(65536): self.wfile.write(b"%x\r\n%s\r\n" % (len(chunk), chunk)); self.wfile.flush()
            self.wfile.write(b"0\r\n\r\n")
        except (OSError, http.client.HTTPException) as e: log("connection ended early:", repr(e)); self.close_connection = True
        finally:
            if up: up.close()  # a client that leaves also ends the generation
            release()

if __name__ == "__main__":
    threading.Thread(target=idle_watch, daemon=True).start(); threading.Thread(target=keep_awake, daemon=True).start()
    ThreadingHTTPServer.daemon_threads = True
    log(f"listening on 127.0.0.1:{PORT}, idle unload after {IDLE / 60:g} min")
    ThreadingHTTPServer(("127.0.0.1", PORT), H).serve_forever()
