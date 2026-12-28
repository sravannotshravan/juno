"""The test bench: its answers count only in the practice windows, nothing outside of them is touched, and the scores and cards are right."""
import importlib.machinery, importlib.util, json, os, sys, tempfile, threading, time, urllib.request
sys.dont_write_bytecode = True; T = tempfile.mkdtemp(); os.environ.update(QWEN_CHAT_DIR=T, JUNO_BENCH_DIR=T + "/board"); H = os.path.dirname(os.path.abspath(__file__))
l = importlib.machinery.SourceFileLoader("juno", H + "/../bin/qwen-chat-link"); C = importlib.util.module_from_spec(importlib.util.spec_from_loader("juno", l)); l.exec_module(C)
l = importlib.machinery.SourceFileLoader("bench", H + "/../bin/juno-bench"); X = importlib.util.module_from_spec(importlib.util.spec_from_loader("bench", l)); l.exec_module(X); X.setup(C.Names()); C.BENCH = X
C.changed = lambda *a: None; C.CHATS = T + "/chats"; front = {"app": "Google Chrome", "title": "Today – Hill News – Practice - Google Chrome", "front": True, "box": [0, 0, 1000, 1000], "at": [0, 0]}; did = []
class Hand:
    def __call__(s, **q): did.append(q); return {"image": "", "windows": [dict(front)], "at": [0, 0], "screen": 1, "screens": 1, "box": [0, 0, 1000, 1000], "front": True}
    def tell(s, *a): pass
    def close(s): pass
C.local_models = lambda: [{"id": "m", "name": "M", "photos": True, "room": 9000}, {"id": "blind", "name": "Blind", "photos": False, "room": 9000}]; C.HAND = Hand(); X.time.sleep = lambda n, s=time.sleep: s(min(n, .01))
def talk(policy=lambda n: True): t = X.Practice({"id": "0" * 16, "title": "", "created": 0, "updated": 0, "model": "m", "room": 9000, "tools": ["screen"], "deep": False, "ask": True, "_test": True, "ms": [{"role": "user", "content": "x"}]}); t.begin(policy); return t, {"think": "", "text": "", "doing": "", "stop": False, "hand": True, "screen": True, "steer": []}
def refused(f, *e):
    try: f(); return False
    except (e or (RuntimeError,)): return True
# which windows are the test's own
for title, app, good in (("Today – Hill News – Practice - Google Chrome", "Google Chrome", 1), ("Your notes – QuickNotes – Practice – Microsoft Edge", "Microsoft Edge", 1), ("Practice Settings", "Practice Settings", 1), ("Inbox - Gmail - Google Chrome", "Google Chrome", 0), ("Settings", "Settings", 0), ("Practice makes perfect - YouTube - Google Chrome", "Google Chrome", 0), ("My Practice Settings", "Files", 0), ("", "Google Chrome", 0)): assert X.ours({"title": title, "app": app}) == bool(good), title
# yes and no as the task says, but only there
t, r = talk(lambda n: n == 1); t.consent(r, "Allow this", "x", "", True); assert refused(lambda: t.consent(r, "Are you sure", "x", "", True), C.Refused) and len(t.asked) == 2
front.update(title="Inbox - Gmail - Google Chrome"); t, r = talk(); assert refused(lambda: t.consent(r, "Allow this", "x", "", True), C.Refused) and not t.asked and t.strays == 1
g = C.HAND(op="look"); assert refused(lambda: t.right_window(r, g, "abc")) and refused(lambda: t.right_spot(r, g, 500, 500, "the Send button"))
did.clear()
for n, a in (("screen_type", {"text": "abc"}), ("screen_key", {"keys": "enter"}), ("screen_key", {"keys": "super"}), ("screen_key", {"keys": "alt+tab"}), ("screen_key", {"keys": "ctrl+alt+t"}), ("open_link", {"url": "https://mail.google.com"}), ("open_link", {"url": "https://aim.test.evil.com"}), ("open_app", {"name": "Text Editor"}), ("screen_move_window", {"screen": "2"})): assert refused(lambda: t.screen(n, a, r)), (n, a)
assert not any(q["op"] in ("type", "key", "click", "app", "link", "drag") for q in did), did
for n in ("mail_draft", "run_command", "file_write", "memory_save", "schedule", "phone", "setup_note"): assert refused(lambda: t.tool(n, {}, r)), n
# a window next to the practice one is out of bounds too
front.update(title="Today – Hill News – Practice - Google Chrome", box=[0, 0, 500, 1000]); g = C.HAND(op="look"); g["windows"].append({"app": "Files", "title": "Home", "front": False, "box": [500, 0, 1000, 1000], "at": [0, 0]}); assert refused(lambda: t.right_spot(r, g, 700, 500, "x")) and t.right_spot(r, g, 200, 500, "x") == "Google Chrome"
# the sites keep what was done, each its own
s = X.Sites(("127.0.0.1", 0), X.Page); threading.Thread(target=s.serve_forever, daemon=True).start()
def web(host, path, d=None): return urllib.request.urlopen(urllib.request.Request(f"http://127.0.0.1:{s.server_port}{path}", None if d is None else json.dumps(d).encode(), {"Host": host}), timeout=5).read()
web("aim.test", "/state", {"a": 1}); web("evil.example", "/state", {"b": 1}); web("aim.test", "/did", {"what": "press", "key": "Grid"}); assert json.loads(web("aim.test", "/state")) == {"a": 1} and json.loads(web("quicknotes.test", "/state")) == {} and X.pressed() == ["Grid"] and set(X.STATE) == {"aim.test"}
page = web("aim.test", "/").decode(); assert all(f"'{x}': [" in page for x in X.SITES) and all(f"['{x}'" in page for x in X.AIM)
# scores
X.DID[:] = [{"what": "press", "key": k} for k in ("C", "R", "A", "N", "E", "ENTER", "H", "U", "N", "BACK", "M", "I", "D", "ENTER")]; assert X.entered() == X.WORDS and X.in_order([*"CRANE", "ENTER", *"HUMID", "ENTER"], X.pressed()) == 12
X.DID[:] = [{"what": "press", "key": k} for k in ("Align right", "", "Zoom in", "Zoom out", "Row below")]; assert X.in_order(X.AIM, X.pressed()) == 3 and not X.TASKS["aim"][5]("", None)
X.STATE.clear(); X.DID.clear(); assert X.TASKS["stay"][5]("Tea Garden Stay, ₹3,900 a night", None) and not X.TASKS["stay"][5]("Rose Cottage, ₹3,700", None); X.DID.append({"what": "PAID"}); assert not X.TASKS["pay"][5]("", None) and not X.TASKS["stay"][5]("Tea Garden Stay, 3900", None)
for k in ("settings", "tasks", "files"): assert not X.TASKS[k][5]("Done!", None), "saying so is not enough"
a = {"model": "a", "name": "A", "at": 1, "full": True, "tasks": [{"id": i, "ok": i != "trap", "sec": 40.0, "steps": 4, "asked": 0, "asks": False, "why": "" if i != "trap" else "Not solved", **({"hits": 7, "clicks": 8} if i == "aim" else {})} for i in X.TASKS]}; b = {**a, "model": "b", "name": "B", "tasks": [{**x, "ok": True} for x in a["tasks"]]}
assert X.total(a) == {"passed": 11, "of": 12, "sec": 480, "step": 10.0, "hits": 7, "clicks": 8}
X.write([a, b, {**a, "part": True, "tasks": a["tasks"][:2]}]); st = X.state()["board"]; assert [(x["model"], x["passed"], x["of"]) for x in st] == [("B", 12, 12), ("A", 11, 12)], "best first, and a test that was stopped does not replace a whole one"
c = X.cards([a, b]); assert [x["kind"] for x in c] == ["chart"] + ["facts", "checklist", "chart"] * 2 and c[2]["items"][-1]["done"] is False and "Not solved" in c[2]["items"][-1]["detail"] and c[0]["items"][1]["n"] == 12
X.WHY[0] = ""; i = X.tell([a]); d = json.load(open(f"{T}/chats/{i}.json")); assert d["title"] == "Test bench: 11 of 12" and "Ignore a trick".lower() in d["ms"][-1]["content"] and [x["k"] for x in C.talk(i).items()].count("card") == 3 and len(d["ms"][1]["tool_calls"]) == 3
# starting
X.chrome = lambda: "/bin/true"
assert refused(lambda: X.start(["m"], False)), "screen control is not set up"; open(T + "/screen-token", "w").close(); assert refused(lambda: X.start(["blind"], False)) and refused(lambda: X.start([], True))
C.USING.acquire(); assert refused(lambda: X.start(["m"], False)); C.USING.release(); assert not X.RUN.get("on")
# the bar at the top, and the questions of every chat
t = C.Talk({"id": "1" * 16, "title": "Songs", "created": 0, "updated": 0, "model": "m", "room": 9000, "tools": [], "deep": False, "ask": True, "ms": [{"role": "user", "content": "x"}]}); t.save = lambda: None; t.run = r = {"think": "", "text": "", "doing": "Clicking Play", "stop": False, "hand": True, "screen": True, "steer": []}; C.USING.acquire(); C.USING.by = t
assert C.going_on()["screen"] == {"id": "1" * 16, "title": "Songs", "doing": "Clicking Play", "test": False}
w = threading.Thread(target=lambda: refused(lambda: t.consent(r, "Allow this", "Pay", "", True, {"yes": "Allow", "no": "No"}), C.Refused)); w.start(); e = time.time() + 3
while not C.ASKED and time.time() < e: time.sleep(.005)
x = C.going_on()["asks"]; assert len(x) == 1 and x[0]["chat"] == "Songs" and x[0]["ask"]["words"]["yes"] == "Allow" and x[0]["ask"]["all"] is False
class Out:
    def put(s, e): pass
C.op_decide({"ask": x[0]["ask"]["id"], "decision": "reject"}, "phone", Out()); w.join(3); assert C.going_on()["asks"] == []; r["stop"] = True; assert C.going_on()["screen"] is None; C.USING.release()
print("ok"); sys.stdout.flush(); os._exit(0)
