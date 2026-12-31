"""The Models page: downloads from a made-up Hugging Face on this laptop, with small files, no network and no model."""
import collections, hashlib, http.server, importlib.machinery, importlib.util, json, os, sys, tempfile, threading, time, urllib.parse
sys.dont_write_bytecode = True
T = os.path.realpath(tempfile.mkdtemp(prefix="juno-models-test-")); HERE = os.path.dirname(os.path.abspath(__file__))
os.environ.update(JUNO_MODELS_DIR=T + "/lock", JUNO_MODELS_FILES=T + "/hf", JUNO_MODELS_PRESETS=T + "/presets", JUNO_MODELS_STRATA=T + "/strata-home", JUNO_MODELS_WEIGHTS=T + "/weights"); os.makedirs(T + "/lock")
# Loads a program from this folder.
def module(n, f): l = importlib.machinery.SourceFileLoader(n, HERE + f); x = importlib.util.module_from_spec(importlib.util.spec_from_loader(n, l)); l.exec_module(x); return x
fresh = lambda: module("models", "/../bin/juno-models"); m = fresh(); bad = []
# Notes what is not as it should be.
def ok(what, good):
    if not good: bad.append(what)
# Checks that something is refused, and for the right reason.
def no(what, words, f, *a):
    try: f(*a); bad.append(what + ": was allowed")
    except RuntimeError as e: ok(f"{what}: said {e}", words in str(e))

# ---------- a small Hugging Face ----------
DATA = {"a-Q4_K_M.gguf": b"q" * 300_000, "a-Q8_0.gguf": b"8" * 400_000, "a-F16.gguf": b"f" * 500_000, "mmproj-F16.gguf": b"m" * 50_000, "mmproj-BF16.gguf": b"b" * 40_000, "big-Q4_0-00001-of-00002.gguf": b"1" * 9000, "big-Q4_0-00002-of-00002.gguf": b"2" * 8000, "half-Q5_0-00001-of-00003.gguf": b"1" * 70, "sub dir/evil $HOME-Q2_K.gguf": b"e" * 1000, "../../up-Q6_K.gguf": b"u"}
SIZES, SUMS, ASKED = {}, {}, []; SLOW, KIND, GATED = [0], ["llama"], [False]
# A made-up model as Hugging Face would describe it.
def repo(): return {"id": "maker/A-GGUF", "gated": GATED[0], "gguf": {"architecture": KIND[0]}, "cardData": {"license": "mit"}, "siblings": [{"rfilename": n, "lfs": {"size": SIZES.get(n, len(b)), "sha256": SUMS.get(n) or hashlib.sha256(b).hexdigest()}} for n, b in DATA.items()] + [{"rfilename": "README.md"}, {"rfilename": "small.gguf"}]}
# Stands in for Hugging Face, also with broken connections and wrong files.
class Hub(http.server.BaseHTTPRequestHandler):
    # Keeps the web server from writing a line for every request.
    def log_message(self, *a): pass
    # Answers questions about the made-up model and hands out its files.
    def do_GET(self):
        u = urllib.parse.urlsplit(self.path); p = urllib.parse.unquote(u.path)
        if p.startswith("/api/models/maker/"): b = json.dumps(repo()).encode()
        elif p == "/api/models": b = json.dumps([{**repo(), "pipeline_tag": "text-generation"}, {"id": "x/closed", "gated": "manual"}, {"id": "x/sound", "pipeline_tag": "text-to-speech"}]).encode()
        elif (n := p.partition("/resolve/main/")[2]) in DATA: b = DATA[n]
        else: self.send_error(404); return
        at = int((self.headers.get("Range") or "bytes=0-").split("=")[1].split("-")[0]); ASKED.append((p.rsplit("/", 1)[-1], at)); self.send_response(206 if at else 200)
        if at: self.send_header("Content-Range", f"bytes {at}-{len(b) - 1}/{len(b)}")
        self.send_header("Content-Length", str(len(b) - at)); self.end_headers()
        try:
            for i in range(at, len(b), 20_000): self.wfile.write(b[i:i + 20_000]); self.wfile.flush(); time.sleep(SLOW[0])
        except OSError: pass
srv = http.server.ThreadingHTTPServer(("127.0.0.1", 0), Hub); srv.daemon_threads = True; threading.Thread(target=srv.serve_forever, daemon=True).start()
LOCK = {"loaded": [], "answers": 0, "pictures": 0, "waiting": 0, "loading": None}; LOADS = []; Disk = collections.namedtuple("Disk", "total used free"); FREE = [500e9]
json.dump({"builtin": "qwen"}, open(T + "/lock/models.json", "w"))
# Points the program at the test's own folders and servers.
def set_up(x):
    # Stands in for the lock and notes what it is asked.
    def ask(path, body=None, timeout=20):
        if path == "/state": return dict(LOCK)
        if path == "/v1/models": return {"data": [{"id": i} for i in ("builtin", *x.own())]}
        LOADS.append((path, body))
        if FAIL[0]: raise RuntimeError(FAIL[0])
    x.ask = ask; x.HUB = f"http://127.0.0.1:{srv.server_port}"; x.PROTO = "=http"; x.TRIES, x.PAUSE = 2, .1; x.knows = lambda a: a != "strange"; return x
FAIL = [""]; set_up(m); m.shutil.disk_usage = lambda p: Disk(1e12, 0, FREE[0])
# Waits until a download has ended in one way or another.
def wait(x=m, until=("done", "failed", "stopped")):
    end = time.time() + 20
    while time.time() < end and (x.job() or {}).get("state") not in until: time.sleep(.02)
    return x.job() or {}

# ---------- what is offered ----------
d = m.files("maker/A-GGUF"); by = {f["label"]: f for f in d["files"]}
ok("versions: " + str(list(by)), set(by) == {"Q4_K_M", "Q8_0", "F16", "Q4_0", "Q2_K"} and d["files"][0]["label"] == "Q4_K_M" and by["Q4_K_M"]["best"])
ok("a split model is one version, with all its parts", by["Q4_0"]["size"] == 17000 and len(by["Q4_0"]["all"]) == 2)
ok("the part for photos", d["eye"]["file"] == "mmproj-BF16.gguf")
ok("lists leave out closed ones and other kinds", [x["repo"] for x in m.listed("trending")] == ["maker/A-GGUF"])
for x in ("../etc", "a/b/c", "", None, "a b/c"): no(f"repository {x!r}", "not a model", m.files, x)

# ---------- a whole download, and what it becomes ----------
no("a file that isn't there", "not there any more", m.fetch, "maker/A-GGUF", "../../etc/passwd")
m.fetch("maker/A-GGUF", "a-Q4_K_M.gguf"); no("a second download at once", "Another model", m.fetch, "maker/A-GGUF", "a-Q8_0.gguf"); j = wait(); one = j["id"]; o = m.own().get(one, {})
ok(f"download: {j}", j["state"] == "done" and j["done"] == j["size"] == 340_000)
a = o.get("llama", []); ok("both files are there, whole", [open(x, "rb").read() for x in a if x.endswith(".gguf")] == [DATA["a-Q4_K_M.gguf"], DATA["mmproj-BF16.gguf"]] and o["photos"] is True)
ok("its name can't be one of the setup's", one.startswith("hf-") and one not in m.builtin()); ok("no note of a finished download is left", not os.path.exists(m.LAST))
no("the same again", "already here", m.fetch, "maker/A-GGUF", "a-Q4_K_M.gguf")
m.fetch("maker/A-GGUF", "big-Q4_0-00001-of-00002.gguf"); j = wait(); f = [x for x in m.own().get(j["id"], {}).get("llama", []) if x.endswith(".gguf")]
ok("a split model", j["state"] == "done" and f[0].endswith("-00001-of-00002.gguf") and os.path.getsize(f[0].replace("00001-of", "00002-of")) == 8000)
m.fetch("maker/A-GGUF", "sub dir/evil $HOME-Q2_K.gguf"); j = wait(); f = m.own().get(j["id"], {}).get("llama", ["", ""])[1]
ok("a file name can't lead anywhere else: " + f, j["state"] == "done" and os.path.dirname(f) == f"{T}/hf/{j['id']}" and "$" not in f and " " not in f)

# ---------- what is refused ----------
GATED[0] = "manual"; no("closed by its makers", "accept their terms", m.fetch, "maker/A-GGUF", "a-Q8_0.gguf"); GATED[0] = False
KIND[0] = "strange"; no("an unknown kind", "doesn't know", m.fetch, "maker/A-GGUF", "a-Q8_0.gguf"); KIND[0] = "llama"
SIZES["a-Q8_0.gguf"] = int(40e9); no("too large", "too large", m.fetch, "maker/A-GGUF", "a-Q8_0.gguf"); SIZES.clear()
FREE[0] = 25e9; no("a full disk", "Not enough room", m.fetch, "maker/A-GGUF", "a-Q8_0.gguf"); FREE[0] = 500e9
SUMS["a-Q8_0.gguf"] = "0" * 64; m.fetch("maker/A-GGUF", "a-Q8_0.gguf"); j = wait(); SUMS.clear()
ok(f"a wrong fingerprint: {j}", j["state"] == "failed" and "damaged" in j["trouble"] and j["id"] not in m.own() and not m.left(j["id"]))

# ---------- stop, go on, restart ----------
SLOW[0] = .1; m.resume(); wait(until=("running",)); time.sleep(.7); m.stop(); j = wait(); part = f"{T}/hf/{j['id']}/a-Q8_0.gguf.part"; had = os.path.getsize(part)
ok(f"stopped: {j}, {had}", j["state"] == "stopped" and j["part"] and 0 < had < 400_000 and j["id"] not in m.own())
no("another one while this lies there", "only partly here", m.fetch, "maker/A-GGUF", "a-F16.gguf")
n = set_up(fresh()); ok("after a restart it can go on", (n.job() or {}).get("state") == "stopped"); SLOW[0] = 0; ASKED.clear(); n.resume(); j = wait(n)
ok(f"went on where it stopped: {j}, {ASKED}", j["state"] == "done" and ("a-Q8_0.gguf", had) in ASKED and open(part[:-5], "rb").read() == DATA["a-Q8_0.gguf"])
json.dump({"name": "X", "id": "hf-x", "size": 9, "done": 1, "state": "running", "source": {"repo": "a/b", "file": "c"}}, open(m.LAST, "w")); ok("cut off by a restart", fresh().job()["state"] == "stopped"); os.remove(m.LAST)
m.JOB.clear(); SLOW[0] = .1; m.fetch("maker/A-GGUF", "a-F16.gguf"); time.sleep(.5); no("putting away a running one", "Stop the download", m.drop); m.stop(); j = wait(); SLOW[0] = 0
p = f"{T}/hf/{j['id']}/a-F16.gguf.part"; open(p, "wb").write(DATA["a-F16.gguf"]); m.resume(); j = wait(); ok(f"a part that is whole already: {j}", j["state"] == "done")
m.remove(j["id"]); ok("deleting clears the line about it", m.job() is None)
DATA["gone-Q3_K.gguf"] = b"g" * 100; r = m.files("maker/A-GGUF"); del DATA["gone-Q3_K.gguf"]; real, m.files = m.files, lambda x: r; m.fetch("maker/A-GGUF", "gone-Q3_K.gguf"); j = wait(); m.files = real
ok(f"taken off Hugging Face: {j}", j["state"] == "failed" and "doesn't give out" in j["trouble"]); m.drop(); ok("put away", m.job() is None and not os.path.exists(f"{T}/hf/{j['id']}") and not os.path.exists(m.LAST))
hub, m.HUB = m.HUB, "http://127.0.0.1:9"; no("offline", "could not be reached", m.listed, "trending"); m.files = lambda x: r; m.fetch("maker/A-GGUF", "gone-Q3_K.gguf"); j = wait(); m.HUB, m.files = hub, real
ok(f"offline while downloading: {j}", j["state"] == "failed" and "broke off" in j["trouble"]); m.drop()

# ---------- Strata's own ----------
# Stands in for Strata's installer, with this result.
def installer(code, last): f = T + "/strata"; open(f, "w").write(f"#!/bin/sh\necho '{last}'\nexit {code}\n"); os.chmod(f, 0o755)
row = {"id": "qwen4-35b-a3b-new_x", "family": "qwen4-35b-a3b", "model": "NEW_X", "name": "Qwen4 NEW_X", "photos": True, "size": 1000, "here": False, "fit": "quick"}; m.strata = lambda: [row]; pop = m.subprocess.Popen
m.subprocess.Popen = lambda a, **k: pop([T + "/strata", *a[1:]] if a[0].endswith("/strata") else a, **k)
installer(1, '{"event": "error", "message": "No space left", "hint": "Make room."}'); m.fetch_strata(row["id"]); j = wait(); ok(f"the installer's own words: {j}", j["state"] == "failed" and "No space left Make room." in j["trouble"])
installer(0, "{}"); m.resume(); j = wait(); o = m.own().get(row["id"], {}); f = f"{T}/presets/{o.get('strata')}.json"
ok(f"from Strata: {j} {o}", j["state"] == "done" and json.load(open(f)) == o["launch"] and o["launch"]["access"] == "local" and o["launch"]["port"] == 8080 and os.stat(f).st_mode & 0o777 == 0o600)
no("one Strata doesn't offer", "doesn't offer", m.fetch_strata, "other")
lock = module("lock", "/../strata-ondemand/ondemand.py"); lock.OWN, lock.MODELS, lock.PRESETS = m.OWN, T + "/lock/models.json", T + "/presets"; lock.LLAMA = __file__
os.remove(f); lock.restore(row["id"], o["strata"]); ok("lost settings come back", json.load(open(f)) == o["launch"])
own = m.own(); m.save(m.OWN, {**own, "builtin": {"name": "Wrong", "size": 1, "photos": False, "room": 1, "llama": ["-m", __file__]}, "broken": 5}); l = lock.presets()
ok(f"an added model never replaces one of the setup's: {l}", l["builtin"] == "qwen" and one in l and "broken" not in l); no("deleting one whose files are not known", "nothing was deleted", m.remove, "builtin"); m.save(m.OWN, own)

# ---------- loading, and what the page shows ----------
# What the page shows when the lock is in this state.
def says(**k): LOCK.update({"loaded": [], "answers": 0, "pictures": 0, "waiting": 0, "loading": None, "unloading": False}, **k); return m.state()
ok("nothing loaded", says()["now"] == "none"); ok("ready", says(loaded=[one])["now"] == "idle"); ok("working", says(loaded=[one], answers=1)["now"] == "working"); ok("a picture", says(pictures=1)["now"] == "picture"); ok("unloading", says(loaded=[one], pictures=1, unloading=True)["now"] == "unloading")
s = says(loading=one, waiting=2); ok("the one that loads doesn't count as waiting", s["now"] == "loading" and s["waiting"] == 1)
says(loaded=[one], answers=1); no("loading while one works", "working now", m.switch, "builtin"); says(); no("one that isn't here", "not here", m.switch, "nothing"); m.switch(one); ok("loading goes through the lock", LOADS[-1] == ("/load", {"model": one}))
FAIL[0] = "It did not fit."; m.switch(one); ok("why it failed", m.state()["trouble"] == "It did not fit."); FAIL[0] = ""; ok("forgotten when another is there", says(loaded=["builtin"])["trouble"] is None)
m.boot(one); ok("the one for the start", says()["boot"] == one); no("a start with one that isn't here", "not here", m.boot, "nothing")
ok("default idle settings", says()["idle"] == 15 and says()["idle_first"] is False)
m.idle(30, True); s = says(); ok("idle settings saved", s["idle"] == 30 and s["idle_first"] is True and s["boot"] == one)
m.boot(None); s = says(); ok("changing boot preserves idle settings", s["boot"] is None and s["idle"] == 30 and s["idle_first"] is True)
m.boot(one); no("idle below 1", "between 1 and 1440", m.idle, 0); no("idle above 1440", "between 1 and 1440", m.idle, 1441); no("idle bool refused", "between 1 and 1440", m.idle, True)

# ---------- deleting ----------
says(loaded=[one]); no("deleting a loaded one", "Unload it first", m.remove, one); says(loading=one); no("deleting one that is loading", "Unload it first", m.remove, one); says()
own = m.own(); os.makedirs(T + "/keep"); open(T + "/keep/x", "w").close(); os.symlink(T + "/keep", T + "/hf/hf-link"); m.save(m.OWN, {**own, "hf-link": own[one], "..": own[one], "../keep": own[one], "": own[one]})
for i in ("hf-link", "..", "../keep", ""): no(f"deleting outside, {i!r}", "somewhere else", m.remove, i)
ok("nothing outside was touched", os.path.exists(T + "/keep/x") and os.path.exists(T + "/lock/models.json")); m.save(m.OWN, own)
m.remove(one); ok("deleted, and not loaded at the start any more", one not in m.own() and not os.path.exists(f"{T}/hf/{one}") and m.state()["boot"] is None and os.path.isdir(f"{T}/hf"))
m.remove(row["id"]); ok("taken off the list, with its settings", row["id"] not in m.own() and not os.path.exists(f))
# ---------- deleting what came with the setup ----------
import shutil; W = T + "/weights"; SH = T + "/strata-home"; D = SH + "/Strata-data"
# Writes a file of this size.
def put(f, n=4096): os.makedirs(os.path.dirname(f), exist_ok=True); open(f, "wb").write(b"x" * n)
json.dump({"builtin": "qwen", "second": "chonk", "sister": "qwen2", "small": {"llama": ["-m", W + "/small.gguf", "--mmproj", W + "/eye.gguf"]}, "twin": {"llama": ["-m", W + "/twin.gguf", "--mmproj", W + "/eye.gguf"]}, "far": {"llama": ["-m", T + "/keep/far.gguf"]}}, open(T + "/lock/models.json", "w"))
for f in ("small", "eye", "twin"): put(f"{W}/{f}.gguf")
put(T + "/keep/far.gguf"); put(D + "/models/fam/a.gguf"); put(D + "/models/fam/a-2.gguf"); put(D + "/packs/builtin/dense.bin"); put(D + "/dflash2/fam-dflash2.pack"); put(D + "/dflash2/other-dflash2.pack"); put(D + "/models/chonk/c.gguf"); put(SH + "/terminal/1/engine")
conf = lambda i, *l: (os.makedirs(SH + "/install", exist_ok=True), json.dump({"files": list(l), "engine": SH + "/terminal/1/engine", "vision": {"max_tokens": 1024}}, open(f"{SH}/install/strata-{i}.json", "w")))
conf("builtin", D + "/models/fam/a.gguf", D + "/packs/builtin"); conf("second", D + "/models/chonk/c.gguf"); m = fresh(); set_up(m); says()
ok("the whole family, its pack and its drafter", m.parts("builtin") == [D + "/dflash2/fam-dflash2.pack", D + "/models/fam", D + "/packs/builtin"]); ok("a file that a twin needs is left out", m.parts("small") == [W + "/small.gguf"]); ok("files outside of the models' folder are never named", m.parts("far") == []); ok("how much it frees", m.weight("small") == 4096)
conf("sister", D + "/models/fam/a-2.gguf"); ok("with a sister in the folder only its own file goes", m.parts("builtin") == [D + "/models/fam/a.gguf", D + "/packs/builtin"]); m.remove("builtin")
ok("deleted, the rest is untouched", not os.path.exists(D + "/models/fam/a.gguf") and not os.path.exists(D + "/packs/builtin") and all(map(os.path.exists, (D + "/models/fam/a-2.gguf", D + "/dflash2/fam-dflash2.pack", D + "/dflash2/other-dflash2.pack", D + "/models/chonk/c.gguf", SH + "/terminal/1/engine", SH + "/install/strata-second.json"))))
ok("it is off every list, and its settings are remembered", "builtin" in m.gone() and m.gone()["builtin"]["vision"] == 1024 and "builtin" not in lock.presets() and "second" in lock.presets())
m.remove("small"); ok("a llama.cpp model", not os.path.exists(W + "/small.gguf") and os.path.exists(W + "/eye.gguf")); m.remove("twin"); ok("the last twin takes the shared file with it", not os.path.exists(W + "/eye.gguf"))
says(loaded=["second"]); no("deleting a loaded one of the setup's", "Unload it first", m.remove, "second"); says()
m.ask_ = m.ask; m.ask = lambda p, *a, **k: {"data": [{"id": "second"}]} if p == "/v1/models" else m.ask_(p, *a, **k); no("deleting the only one", "only model here", m.remove, "second"); ok("and it is still there", os.path.exists(D + "/models/chonk/c.gguf"))
shutil.rmtree(T, ignore_errors=True); sys.exit("; ".join(bad) if bad else 0)
