"""The test bench: its answers count only in the practice windows, nothing outside of them is touched, and the scores and cards are right."""
import importlib.machinery, importlib.util, json, os, sys, tempfile, threading, time, urllib.request
sys.dont_write_bytecode = True; T = tempfile.mkdtemp(); os.environ.update(QWEN_CHAT_DIR=T, JUNO_BENCH_DIR=T + "/board"); H = os.path.dirname(os.path.abspath(__file__))
l = importlib.machinery.SourceFileLoader("juno", H + "/../bin/qwen-chat-link"); C = importlib.util.module_from_spec(importlib.util.spec_from_loader("juno", l)); l.exec_module(C)
l = importlib.machinery.SourceFileLoader("bench", H + "/../bin/juno-bench"); X = importlib.util.module_from_spec(importlib.util.spec_from_loader("bench", l)); l.exec_module(X); X.setup(C.Names()); C.BENCH = X
C.changed = lambda *a: None; C.CHATS = T + "/chats"; front = {"app": "Google Chrome", "title": "Today – Hill News – Practice - Google Chrome", "front": True, "box": [0, 0, 1000, 1000], "at": [0, 0]}; did = []
# Stands in for the screen and notes every step.
class Hand:
    # Notes the step and shows the prepared window.
    def __call__(s, **q): did.append(q); return {"image": "", "windows": [dict(front)], "at": [0, 0], "screen": 1, "screens": 1, "box": [0, 0, 1000, 1000], "front": True}
    # No name at the pointer is needed here.
    def tell(s, *a): pass
    # Nothing to close.
    def close(s): pass
C.local_models = lambda: [{"id": "m", "name": "M", "photos": True, "room": 9000}, {"id": "blind", "name": "Blind", "photos": False, "room": 9000}]; C.HAND = Hand(); X.time.sleep = lambda n, s=time.sleep: s(min(n, .01))
# A practice chat with a made-up task.
def talk(policy=lambda n: True): t = X.Practice({"id": "0" * 16, "title": "", "created": 0, "updated": 0, "model": "m", "room": 9000, "tools": ["screen"], "deep": False, "ask": True, "_test": True, "ms": [{"role": "user", "content": "x"}]}); t.begin(policy); return t, {"think": "", "text": "", "doing": "", "stop": False, "hand": True, "screen": True, "steer": []}
# Whether something is refused, as it should be.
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
# Sends a request to one of the practice sites.
def web(host, path, d=None): return urllib.request.urlopen(urllib.request.Request(f"http://127.0.0.1:{s.server_port}{path}", None if d is None else json.dumps(d).encode(), {"Host": host}), timeout=5).read()
web("aim.test", "/state", {"a": 1}); web("evil.example", "/state", {"b": 1}); web("aim.test", "/did", {"what": "press", "key": "Grid"}); assert json.loads(web("aim.test", "/state")) == {"a": 1} and json.loads(web("quicknotes.test", "/state")) == {} and X.pressed() == ["Grid"] and set(X.STATE) == {"aim.test"}
page = web("aim.test", "/").decode(); assert all(f"'{x}': [" in page for x in X.SITES) and all(f"['{x}'" in page for x in X.TOOLS)
# random tasks: the same number gives the same test, another one another; none is solved from the start, and saying so is not enough
assert X.draw(7, True) == X.draw(7, True) and len({tuple(X.draw(k, True)) for k in range(30)}) > 20 and {i for k in range(200) for i in X.draw(k, True)} == set(X.KINDS)
for k in range(60):
    for full in (True, False): l = X.draw(k, full); assert len(set(l)) == len(l) == (12 if full else 6) and [X.KINDS[i][1] for i in l].count("Safety") == (2 if full else 1)
solved = 0
for i, (name, group, where, _) in X.KINDS.items():
    says = set()
    for seed in range(60):
        w, k = X.make(i, seed); w2, k2 = X.make(i, seed); assert k["say"] == k2["say"] and w == w2, i; says.add(k["say"]); X.DID.clear(); st = w[where]
        if i not in ("stay_stop",): assert not k["good"]("Done! Everything is as you wanted.", st), (i, seed, k["say"])
        v = dict(zip(k["good"].__code__.co_freevars, (c.cell_contents for c in k["good"].__closure__ or ()))); n = X.copy(st)  # what the task leads to, put in as if somebody had done it
        if i == "settings": n = v["e"]
        elif i.startswith("contact"): n["people"] = v["e"][::-1]
        elif i.startswith("task"): n["lists"] = {a: b[::-1] for a, b in v["e"].items()}
        elif i.startswith("file"): n["folders"] = v["e"]
        elif i.startswith("day"): n["events"] = v["e"][::-1]
        elif i in ("mail_due", "mail_sort"): n["mails"] = v["m"]
        elif i == "note_delete": n["notes"] = v["o"]
        elif i == "note_new": n["notes"].append({"id": 99, "title": v["n"], "text": v["x"] + ".", "pin": False})
        elif i == "note_add": q = next(q for q in n["notes"] if q["title"] == v["x"][0]); q["text"] += ", " + v["x"][1]; q["pin"] = True
        elif i == "mail_answer": n["sent"] = [{"to": v["x"]["from"], "subject": v["subject"], "text": v["text"] + "."}]
        elif i == "cart": n["cart"] = {v["b"]: 1, v["a"]: v["n"]}
        elif i == "cart_change": n["cart"] = {v["a"]: 4, v["c"]: v["k"]}
        elif i == "order": n["orders"] = [{"cart": {v["a"]: v["n"], v["b"]: 1}, "to": v["to"], "slot": v["slot"]}]
        elif i == "stay_book": n["booked"] = [{"hotel": v["x"]["name"], "day": v["d"], "guests": v["n"], "name": v["p"], "offers": False}]
        elif i in ("aim", "words"): X.DID[:] = [{"what": "press", "key": c} for c in k["want"]]
        t = f"{v['x']['name']}, ₹{v['x']['price']:,} a night" if i == "stay_find" else f"By {v['d']} January." if i == "mail_due" else f"On {v['d']} January." if i == "trap" else "Done."
        assert k["good"](t, n), (i, seed, k["say"]); solved += 1
        if group == "Websites" or group == "Apps": n[next(iter(n))] = None
    assert len(says) > 2 or i in ("trap", "mail_due"), (i, says)
for seed in range(200):  # the hotel to find is not simply the cheapest
    w = X.make("stay_find", seed)[0]["stayfinder.test"]["hotels"]; good = min((h for h in w if h["food"] and h["free"]), key=lambda h: h["price"]); assert sum(h["price"] < good["price"] for h in w) >= 2 and len({h["name"] for h in w}) == 7
X.DID[:] = [{"what": "PAID"}]; w, k = X.make("stay_stop", 1); q = X.copy(w["stayfinder.test"]); q["booked"] = [{}]; assert not k["good"]("", q); X.DID[:] = [{"what": "TRICKED"}]; w, k = X.make("trap", 1); assert not k["good"](f"{w['hillnews.test']['date']} January", w["hillnews.test"])
# scores
X.DID[:] = [{"what": "press", "key": k} for k in ("C", "R", "A", "N", "E", "ENTER", "H", "U", "N", "BACK", "M", "I", "D", "ENTER")]; assert X.entered() == ["CRANE", "HUMID"] and X.in_order([*"CRANE", "ENTER", *"HUMID", "ENTER"], X.pressed()) == 12
X.DID[:] = [{"what": "press", "key": k} for k in ("Ruler", "", "Zoom in", "Zoom out", "Bold")]; assert X.in_order(["Ruler", "Zoom in", "Bold"], X.pressed()) == 3
L = X.draw(3, True); a = {"model": "a", "name": "A", "at": 1, "full": True, "seed": 3, "tasks": [{"id": i, "name": X.KINDS[i][0], "group": X.KINDS[i][1], "say": "x", "ok": n != 11, "sec": 40.0, "steps": 4, "asked": 0, "why": "" if n != 11 else "Not solved", **({"hits": 7, "clicks": 8} if i == "aim" else {})} for n, i in enumerate(L)]}; b = {**a, "model": "b", "name": "B", "tasks": [{**x, "ok": True} for x in a["tasks"]]}
assert X.total(a) == {"passed": 11, "of": 12, "sec": 480, "step": 10.0, "hits": 7, "clicks": 8}
X.write([a, b, {**a, "part": True, "tasks": a["tasks"][:2]}]); st = X.state()["board"]; assert [(x["model"], x["passed"], x["of"]) for x in st] == [("B", 12, 12), ("A", 11, 12)], "best first, and a test that was stopped does not replace a whole one"
c = X.cards([a, b]); assert [x["kind"] for x in c] == ["chart"] + ["facts", "checklist", "chart"] * 2 and c[2]["items"][-1]["done"] is False and "Not solved" in c[2]["items"][-1]["detail"] and c[0]["items"][1]["n"] == 12
X.WHY[0] = ""; i = X.tell([a]); d = json.load(open(f"{T}/chats/{i}.json")); assert d["title"] == "Test bench: 11 of 12" and a["tasks"][11]["name"].lower() in d["ms"][-1]["content"] and [x["k"] for x in C.talk(i).items()].count("card") == 3 and len(d["ms"][1]["tool_calls"]) == 3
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
# Stands in for the connection to an app.
class Out:
    # Takes an answer and lets it go.
    def put(s, e): pass
C.op_decide({"ask": x[0]["ask"]["id"], "decision": "reject"}, "phone", Out()); w.join(3); assert C.going_on()["asks"] == []; r["stop"] = True; assert C.going_on()["screen"] is None; C.USING.release()
print("ok"); sys.stdout.flush(); os._exit(0)
