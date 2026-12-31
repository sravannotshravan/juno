"""The one-at-a-time rule: many prompts at once, never two at the same time, and never a second model."""
import importlib.util, os, random, socket, sys, threading, time
sp = importlib.util.spec_from_file_location("lock", os.path.dirname(os.path.abspath(__file__)) + "/../strata-ondemand/ondemand.py"); m = importlib.util.module_from_spec(sp); sp.loader.exec_module(m)
loaded, running, bad = [None], [0], []
# Stands in for loading a model, which takes a moment here too.
def load(x): loaded[0] = None; time.sleep(random.random() / 200); loaded[0] = x
m.load, m.unload, m.presets, m.log = load, lambda: load("pictures"), lambda: {"a": "a", "b": "b"}, lambda *a: None
# One prompt or picture that checks whether it is really alone and has the right model.
def job(x):
    a, b = socket.socketpair(); m.acquire(x, a); running[0] += 1
    if running[0] != 1: bad.append("two at once")
    if loaded[0] != (x or "pictures"): bad.append("wrong model loaded")
    time.sleep(random.random() / 200); running[0] -= 1; m.release(x is None); a.close(); b.close()
t = [threading.Thread(target=job, args=(random.choice(["a", "b", None]),), daemon=True) for _ in range(60)]; [x.start() for x in t]; [x.join(30) for x in t]
if any(x.is_alive() for x in t): bad.append("stuck")
# unloading by hand, and the model for the start
with m.cv: m.active = 1
try: m.free_up(); bad.append("unloaded while a model worked")
except m.Refused: pass
with m.cv: m.active = 0
m.free_up()
if loaded[0] != "pictures" or m.images: bad.append("not unloaded, or still marked as busy")
import json, tempfile
d = tempfile.mkdtemp(); os.environ["XDG_RUNTIME_DIR"] = d; m.BOOT = d + "/boot.json"; json.dump({"model": "b"}, open(m.BOOT, "w")); m.preload()
if loaded[0] != "b" or not m.kept or m.active: bad.append("not preloaded")
if m.idle_seconds() != m.IDLE or m.idle_first(): bad.append("wrong idle defaults")
json.dump({"model": "b", "idle": 5, "idle_first": True}, open(m.BOOT, "w"))
if m.idle_seconds() != 300 or not m.idle_first(): bad.append("idle config ignored")
load("a"); m.preload()
if loaded[0] != "a": bad.append("preloaded twice")
sys.exit("; ".join(sorted(set(bad))) if bad else 0)
