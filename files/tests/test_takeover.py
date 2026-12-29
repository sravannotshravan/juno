"""When the user touches the mouse or keyboard, the whole answer ends, the helper is not started again, and the chat says why."""
import importlib.machinery, importlib.util, os, sys, tempfile, threading, time
sys.dont_write_bytecode = True; os.environ["QWEN_CHAT_DIR"] = tempfile.mkdtemp(); B = os.path.dirname(os.path.abspath(__file__)) + "/../bin/"
# Loads a program from this folder.
def load(n, p): l = importlib.machinery.SourceFileLoader(n, p); m = importlib.util.module_from_spec(importlib.util.spec_from_loader(n, l)); l.exec_module(m); return m
S = load("screen", B + "qwen-screen"); C = S.C; C.changed = lambda *a: None; D = tempfile.mkdtemp()
real = C.subprocess.Popen; started = []
# Stands in for the screen helper, which ends the way the real one does when the user takes over.
def fake(cmd, **k):  # a helper that answers, and ends as the real one does when the user takes over: at once, or while it is asked something
    if not str(cmd[0]).endswith("qwen-chat-screen"): return real(cmd, **k)
    started.append(1); return real([sys.executable, "-c", "import sys,os,json,threading,time\nif sys.argv[1]=='idle': threading.Timer(.3,lambda:os._exit(7)).start()\nfor l in sys.stdin:\n if sys.argv[1]=='busy' and json.loads(l)['op']!='say': time.sleep(.1); os._exit(7)\n if sys.argv[1]=='crash': os._exit(1)\n print('{\"ok\": true}',flush=True)", MODE[0]], **k)
C.subprocess.Popen = fake; MODE = [""]
# A made-up chat with the screen switched on.
def talk():
    t = C.Talk({"id": "0" * 16, "title": "", "created": 0, "updated": 0, "model": "", "room": 30000, "tools": ["screen"], "deep": False, "ask": True, "ms": [{"role": "user", "content": "x"}]}); t.save = lambda: None
    t.run = r = {"think": "", "text": "", "doing": "", "stop": False, "hand": True, "screen": True, "steer": []}; assert C.USING.acquire(); C.USING.by = t; return t, r
for mode in ("busy", "idle"):  # during a step, and while the model is thinking
    MODE[0] = mode; started.clear(); t, r = talk()
    if mode == "busy":
        try: C.HAND(op="click"); assert 0
        except RuntimeError as e: assert "took over" in str(e)
    else:
        C.HAND(op="say"); e = time.time() + 3
        while not r["stop"] and time.time() < e: time.sleep(.02)
    time.sleep(.1); assert r["stop"] and t.run is None and [m["content"] for m in t.d["ms"] if m["role"] == "note"] == ["Stopped: you took over the mouse or keyboard. Write “continue” to let Juno go on."], (mode, t.d["ms"])
    try: t.add(r, {"role": "tool"}); assert 0
    except C.Stopped: t.let_go(r)
    assert len(started) == 1 and not C.USING.f, mode
MODE[0] = "crash"; t, r = talk()  # a helper that breaks is not a takeover
try: C.HAND(op="click"); assert 0
except RuntimeError as e: assert "took over" not in str(e)
assert not r["stop"]; t.let_go(r); MODE[0] = ""; C.HAND.close()
# In another chat app: the step fails with a clear word, and the next one asks again
d = S.Desk(); S.loaded = lambda: "m"; MODE[0] = "busy"
# A step that uses the screen.
def step(n, a, r): r["screen"] = r["hand"] = True; C.USING.acquire(); C.USING.by = d; return C.HAND(op="click"), "", {}
d.screen = step
try: d.do("screen_click", {}); assert 0
except RuntimeError as e: assert str(e) == C.TOOK
assert not d.r["screen"] and not d.r["hand"] and not C.USING.f
print("ok"); sys.stdout.flush(); os._exit(0)
