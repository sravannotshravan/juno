"""The checklist that the user sees while Juno works, and the live picture of the screen: it is right at every moment, never ahead of what the phone has taken, and ends when Juno lets go of the screen."""
import importlib.machinery, importlib.util, io, json, os, queue, re, socket, sys, tempfile, threading, time, types
sys.dont_write_bytecode = True; os.environ["QWEN_CHAT_DIR"] = T = tempfile.mkdtemp(); B = os.path.dirname(os.path.abspath(__file__)) + "/../bin/"
from PIL import Image, ImageChops, ImageDraw
# Loads a program from this folder.
def load(n, p): l = importlib.machinery.SourceFileLoader(n, p); m = importlib.util.module_from_spec(importlib.util.spec_from_loader(n, l)); l.exec_module(m); return m
C = load("juno", B + "qwen-chat-link"); C.CHATS = T + "/chats"; C.model = lambda i: {"id": "m", "name": "M", "room": 90000, "photos": True}; C.installed = lambda: ""; C.memory = lambda *a: ""
# A made-up chat.
def talk(): return C.Talk({"id": "1" * 16, "title": "x", "created": 0, "updated": 0, "model": "m", "room": 90000, "tools": ["screen"], "deep": False, "ask": True, "ms": [{"role": "user", "content": "claim the free game"}]})
# Notes one step of the made-up chat.
def note(t, n, res): t.d["ms"].append({"role": "tool", "tool_call_id": "a", "content": res[0], "_title": res[1], "_ok": True, **res[2]})

# ---------- the checklist ----------
t = talk(); r = {"hand": True, "stop": False, "steer": []}; do = lambda **a: note(t, "task_list", t.checklist(a))
try: t.checklist({"done": [1]}); assert 0
except RuntimeError as e: assert "no list yet" in str(e)
made = []; keep = C.Talk.make_list; C.Talk.make_list = lambda s, r: made.append(1); assert not any(t.remind(r, "file_read") for _ in range(5)) and len(made) == 2; C.Talk.make_list = keep  # a job without the screen gets its list at the third step
do(tasks=["1. Log in", "- [ ] Search for the game", "Claim", "Claim", "Verify"]); assert t.plan() == [["Log in", False], ["Search for the game", False], ["Claim", False], ["Verify", False]]
t.remind(r, "task_list"); note(t, "screen_click", ("ok", "Clicked", {})); do(done=[1, 9, 0]); assert [d for _, d in t.plan()] == [True, False, False, False]
l = t.items(); assert [x["k"] for x in l] == ["user", "plan", "tool"] and l[1]["text"] == "1 of 4 tasks done" and l[1]["tasks"][0] == {"text": "Log in", "done": True}  # one list, which changes where it is
t.d["ms"].append({"role": "user", "content": "the other one", "_steer": True}); do(done=["claim"]); assert [x["k"] for x in t.items()] == ["user", "plan", "tool", "user"] and t.plan()[2][1]  # a word in between keeps the list
r["unlisted"] = 0; assert [("Open: 2 Search" in t.remind(r, "screen_click")) for _ in range(6)] == [False] * 5 + [True]
do(tasks=["Log in", "Search again", "Claim"]); assert t.plan() == [["Log in", True], ["Search again", False], ["Claim", True]]  # a new plan keeps what is done
asked = []; C.is_online = lambda m: False; t.tools_now = lambda r: []; t.context = lambda *a, **k: []; t.save = lambda: None; C.changed = lambda *a: None
C.brain = lambda ms, *a, **k: asked.append(ms[-1]["content"]) or {"content": "2"}; t.tick_off(r); assert not asked; t.d["ms"].append({"role": "assistant", "content": "Done."}); t.tick_off(r); assert len(asked) == 1 and all(d for _, d in t.plan()); t.tick_off(r); assert len(asked) == 1
t.d["ms"].append({"role": "user", "content": "thanks"}); assert t.plan() == [] and len(t.plan(True)) == 3; do(tasks=["A", "B"]); t.d["ms"].append({"role": "assistant", "content": "x"}); C.brain = lambda *a, **k: {"content": "none"}; t.tick_off(r); C.brain = lambda *a, **k: {"content": "", "tool_calls": [{"function": {"name": "task_list", "arguments": "{\"done\": [2"}}]}; t.tick_off(r); assert t.plan() == [["A", False], ["B", False]] and [x["k"] for x in t.items()].count("plan") == 2
# the list that the service makes itself, and the steps that say where they belong
# Waits until something is true.
def until(f): e = time.time() + 3; [time.sleep(.02) for _ in iter(lambda: not f() and time.time() < e, False)]; assert f()
keep = C.Talk.save; C.Talk.save = lambda s: None; t = talk(); t.run = r = {"stop": False, "steer": []}; C.brain = lambda *a, **k: {"content": "1. Open the shop; Search for the game\n- Claim it."}; t.on_task(r, 1); t.make_list(r); time.sleep(.1); assert not t.plan(); t.make_list(r); until(t.plan); assert t.plan() == [["Open the shop", False], ["Search for the game", False], ["Claim it", False]]
t.on_task(r, 3); assert not t.plan()[0][1]; assert "as task the number" in t.remind(r, "screen_click") and not t.remind(r, "screen_click"); ticks = lambda: [d for _, d in t.plan()]  # a number that was given before the model knew the list means nothing
for k, want in ((1, [0, 0, 0]), (2, [1, 0, 0]), (3, [1, 1, 0]), (2, [1, 0, 0]), (9, [1, 0, 0]), (None, [1, 0, 0]), ("3", [1, 0, 0])): t.on_task(r, k); assert ticks() == want, (k, ticks())
assert all(m["role"] != "note" for m in C.Talk.context(t)); t.d["ms"].append({"role": "user", "content": "Continue"}); t.run = r = {"stop": False, "steer": []}; t.make_list(r); assert ticks() == [1, 0, 0]  # goes on with the same list
t = talk(); t.run = r = {"stop": False, "steer": []}; C.brain = lambda *a, **k: {"content": "none"}; t.make_list(r); t.make_list(r); time.sleep(.2); assert t.plan() == []; C.Talk.save = keep
f = {x["function"]["name"]: x["function"]["parameters"] for x in C.SCREEN}; assert "task" in f["screen_click"]["required"] and "task" not in f["how_to"]["properties"] and not any("task" in x["function"]["parameters"]["properties"] for x in C.TOOLS["screen"])
assert C.todos({"state": {"input": {"todos": [{"content": "a", "status": "completed"}, {"content": "b", "status": "pending"}, {"content": "c", "status": "cancelled"}]}}}) == [["a", True], ["b", False]] and C.todos({"state": {"input": "{"}}) == []

# ---------- the live picture ----------
src = open(B + "qwen-chat-screen").read(); H = types.ModuleType("helper"); exec(compile(src[:src.rindex("\nmain();")], "helper", "exec"), H.__dict__); H.named = lambda at: [{"name": f"screen {i + 1}"} for i in range(len(at))]
class Screens:
    """Two made-up screens. A picture stands for itself."""
    # Two screens that look different.
    def __init__(self): self.on = 0; self.views = [{"at": (0, 0), "sample": Image.new("RGB", (1600, 1000), "#eee")}, {"at": (1600, 0), "sample": Image.new("RGB", (1000, 800), "#135")}]
    # The picture as it is.
    def newest(self, v, s=None): return s or v["sample"]
S = Screens(); ours, its = socket.socketpair(); live = H.Live(S, its.detach()); E = C.Eye(); got = queue.Queue(); E.open(ours); E.add("a", 0, got.put); base = [None]; seen = []
def take(ok=True, wait=2):
    """Does what the phone does: puts the piece where it belongs, and says so."""
    e = got.get(timeout=wait); im = Image.open(io.BytesIO(C.base64.b64decode(e["image"]))).convert("RGB"); a, b, c, d = e["box"]
    if not base[0] or base[0].size != tuple(e["of"]): base[0] = Image.new("RGB", tuple(e["of"]))
    base[0].paste(im.resize((c - a, d - b)), (a, b)); seen.append(e)
    if ok: E.say({"id": "a", "ok": e["n"]})
    return e
# Whether the phone shows what is on the screen.
def same(im): d = ImageChops.difference(base[0], im).convert("L"); return sum(d.histogram()[40:]) < 30
e = take(); assert e["of"] == [1600, 1000] and e["box"] == [0, 0, 1600, 1000] and e["on"] == 1 and e["screens"] == ["screen 1", "screen 2"] and not e["sharp"]; assert take()["sharp"] and same(S.views[0]["sample"])
im = S.views[0]["sample"].copy(); ImageDraw.Draw(im).rectangle((400, 300, 430, 330), "black"); S.views[0]["sample"] = im; e = take(); assert e["box"] == [400, 288, 432, 336], e["box"]; assert take()["sharp"] and same(im)  # only what changed
time.sleep(.3); assert got.empty()  # nothing moves: nothing is sent
n = 0
for k in range(12): im = im.copy(); ImageDraw.Draw(im).rectangle((k * 90, 500, k * 90 + 60, 560), "red"); S.views[0]["sample"] = im; time.sleep(.09)
while not got.empty(): take(ok=False); n += 1
assert n == 3, n  # the phone is slow: no more than three are on their way
for e in seen[-3:]: E.say({"id": "a", "ok": e["n"]})
while not take()["sharp"]: pass
assert same(im)  # and nothing of what it missed is lost
S.on = 1; e = take(); assert e["on"] == 2 and e["of"] == [1000, 800]; take(); E.drop("a"); E.add("a", 1, got.put); base[0] = None; assert take()["on"] == 1; E.drop("a")  # follows Juno, or stays on the chosen screen

# ---------- only while Juno uses the screen ----------
out = types.SimpleNamespace(put=(news := []).append, gone=threading.Event())
try: C.op_live({}, "phone", out); assert 0
except RuntimeError as e: assert "not using the screen" in str(e)
t = talk(); t.run = r = {"think": "", "text": "", "doing": "", "stop": False, "hand": True, "screen": True, "steer": [], "since": 1}; C.USING.acquire(); C.USING.by = t; do(tasks=["A", "B"], done=[1]); assert C.going_on()["screen"]["tasks"] == [1, 2]
w = threading.Thread(target=C.op_live, args=({"screen": 7}, "phone", out), daemon=True); w.start(); time.sleep(.1); assert len(C.HAND.eye.who) == 1; r["hand"] = False; w.join(2); assert not w.is_alive() and [x["t"] for x in news] == ["eye", "ok"] and not C.HAND.eye.who; C.USING.release()
try: C.at_desk("say", {}) ; C.USING.acquire(); C.at_desk("live", {}); assert 0
except RuntimeError as e: assert "only shows" in str(e)
print("ok", flush=True); os._exit(0)
