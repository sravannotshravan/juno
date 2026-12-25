"""The one-at-a-time rule: many prompts at once, never two at the same time, and never a second model."""
import importlib.util, os, random, socket, sys, threading, time
sp = importlib.util.spec_from_file_location("lock", os.path.dirname(os.path.abspath(__file__)) + "/../strata-ondemand/ondemand.py"); m = importlib.util.module_from_spec(sp); sp.loader.exec_module(m)
loaded, running, bad = [None], [0], []
def load(x): loaded[0] = None; time.sleep(random.random() / 200); loaded[0] = x
m.load, m.unload, m.presets, m.log = load, lambda: load("pictures"), lambda: {"a": "a", "b": "b"}, lambda *a: None
def job(x):
    a, b = socket.socketpair(); m.acquire(x, a); running[0] += 1
    if running[0] != 1: bad.append("two at once")
    if loaded[0] != (x or "pictures"): bad.append("wrong model loaded")
    time.sleep(random.random() / 200); running[0] -= 1; m.release(x is None); a.close(); b.close()
t = [threading.Thread(target=job, args=(random.choice(["a", "b", None]),), daemon=True) for _ in range(60)]; [x.start() for x in t]; [x.join(30) for x in t]
if any(x.is_alive() for x in t): bad.append("stuck")
sys.exit("; ".join(sorted(set(bad))) if bad else 0)
