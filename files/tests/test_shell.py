"""The shell that Juno and the user share: both can type, every rule holds there too, and Juno can neither type passwords nor into a line the user has begun."""
import importlib.machinery, importlib.util, json, os, queue, sys, tempfile, threading, time
T = tempfile.mkdtemp(); os.environ["QWEN_CHAT_DIR"] = T; sys.dont_write_bytecode = True; B = os.path.dirname(os.path.abspath(__file__)) + "/../bin/"; open(T + "/.bashrc", "w").write("PS1='$ '\n")
# Loads a program from this folder.
def new(n, f): l = importlib.machinery.SourceFileLoader(n, B + f); m = importlib.util.module_from_spec(importlib.util.spec_from_loader(n, l)); l.exec_module(m); return m
M = new("sh", "juno-shell"); C = new("juno", "qwen-chat-link"); C.SHELL = M; C.CHATS = T + "/chats"; C.model = lambda i: {"id": "m", "name": "M", "room": 90000, "photos": True, "online": "Somebody"}; asked = []; answers = []
os.environ["HOME"] = T  # so that bash starts with the settings of this test
# the picture of the screen
t = M.Term(4, 10); t.feed(b"one\r\ntwo\r\n\x1b[31mred\x1b[0m!"); assert t.text() == "one\ntwo\nred!" and t.runs(t.lines[2]) == [["red", 1, None, 0], ["!"]] and (t.x, t.y, t.at) == (4, 2, 2)
t.feed(b"\r\n4\r\n5\r\n6"); assert t.text().split("\n") == ["one", "two", "red!", "4", "5", "6"] and len(t.gone) == 2 and t.text(4) == "5\n6" and t.at == 5
t.feed(b"\x1b[2;1HX\x1b[K\x1b[H\x1b[2K"); assert t.text(2).split("\n") == ["", "X", "5", "6"]
t.feed("\x1b[2J\x1b[H漢字ab".encode()); assert t.x == 6 and t.text(t.first + len(t.gone)) == "漢字ab"; t.feed("\x1b[1;2Hé".encode()); assert t.text(t.first + len(t.gone)).startswith(" é字ab")
t = M.Term(4, 10)
for b in "ü\x1b[1;32mok\x1b[0m\x1b]0;title\x07\x1b]133;D;3\x07".encode(): t.feed(bytes([b]))  # also when it comes byte by byte
assert t.text() == "üok" and t.title == "title" and t.code == 3 and t.runs(t.lines[0])[1] == ["ok", 2, None, 1]
t.feed(b"\x1b[?1049h\x1b[2;3Hfull"); assert t.main and "full" in "".join(c for c, _ in t.lines[1]) and not t.gone; t.feed(b"\x1b[?1049l"); assert t.text() == "üok" and not t.main
t = M.Term(3, 5); t.feed(b"abcdefg"); assert t.text() == "abcde\nfg"; t.feed(b"\x1b[2;3r\x1b[3;1H\n\n"); assert t.text().split("\n")[0] == "abcde"; t.feed(b"\x1b[r\x1b[1;1H\x1b[2P"); assert t.text().split("\n")[0] == "cde"; t.size(5, 3); assert all(len(l) == 3 for l in t.lines) and len(t.lines) == 5
import random; r_ = random.Random(3); t = M.Term(12, 30); bits = [b"\x1b[", b"?", b"1049", b"h", b"l", b"5", b";", b"99", b"A", b"r", b"L", b"M", b"P", b"@", b"m", b"\x1b]", b"\x07", b"\n", b"\r", b"abc", "漢".encode(), b"\xff", b"\x1b", b"H", b"J", b"\x1b(0", b"q", b"\t", b"\b", b"\x1b[38;2;1", b"X", b"S", b"T", b"\x1bM"]
for _ in range(30000):
    t.feed(r_.choice(bits)); 
    if _ % 700 == 0: t.size(r_.randint(6, 20), r_.randint(20, 40))
    assert len(t.lines) == t.rows and 0 <= t.y < t.rows and 0 <= t.x <= t.cols and 0 <= t.top <= t.bottom < t.rows
assert all(len(l) == t.cols for l in t.lines)  # nothing a program prints can break it
# Waits until something is true.
def wait(f, s=8):
    end = time.time() + s
    while not f(): assert time.time() < end, "it took too long: " + repr(s_.term.text()[-300:] if s_ else ""); time.sleep(.02)
s_ = None
# Stands in for the user: notes each question and gives the prepared answer.
def consent(self, r, title, what, detail="", risky=False, words=None):
    if not self.d.get("ask", True) and not risky: return
    asked.append((title, what))
    if callable(answers[0] if answers else None): answers.pop(0)()
    elif answers and not answers.pop(0): raise C.Refused("no")
C.Talk.consent = consent; C.time.sleep = lambda n, real=time.sleep: real(min(n, .1))
t = C.Talk({"id": "1" * 16, "title": "x", "created": 0, "updated": 0, "model": "m", "room": 90000, "tools": ["files"], "deep": False, "ask": True, "ms": []}); C.TALKS["1" * 16] = t; r = {"think": "", "text": "", "doing": "", "stop": False, "hand": False, "steer": []}; t.run = r
# Uses one tool. Gives back what the model reads, and the titles of the questions.
def use(n, ok=(), **a):
    asked.clear(); answers[:] = ok
    try: x = t.tool(n, a, r)[0]
    except (RuntimeError, C.Refused) as e: x = "!" + str(e)
    return x, [k[0] for k in asked]
x, q = use("shell_run", command="cd /tmp && pwd"); assert "exit code 0" in x and "/tmp" in x and not q, (x, q)  # only looks: no question
s_ = C.SHELLS["1" * 16]; x, q = use("shell_run", command="export A=5"); assert q == ["Run a command in the shell"], q
x, q = use("shell_run", command="echo \"A is $A in $(pwd)\"; false"); assert "exit code 1" in x and "A is 5 in /tmp" in x and len(q) == 1, x  # everything stays
x, q = use("shell_run", ok=(False,), command="touch " + T + "/no"); assert x.startswith("!no") and not os.path.exists(T + "/no")
open(T + "/f", "w").close(); x, q = use("shell_run", ok=(True, False), command="rm " + T + "/f"); assert q == ["Allow this", "Are you sure"] and os.path.exists(T + "/f"), q
x, q = use("shell_run", ok=(False,), command="sudo ls"); assert q == ["Allow this"] and "administrator" not in x; x, q = use("shell_run", ok=(False,), command="ls; /usr/bin/sudo -n true"); assert q == ["Allow this"]; t.d["ask"] = False; x, q = use("shell_run", ok=(False,), command="sudo ls"); assert q == ["Allow this"]; x, q = use("shell_run", command="export B=1"); assert not q; t.d["ask"] = True
assert use("shell_run", command="ls\nrm x")[0].startswith("!Write the command in one line") and use("shell_run", command="ls\x03")[0].startswith("!")
# a program that asks: Juno may answer after an OK, and what may not be undone is asked twice
x, q = use("shell_run", command="read -p 'Your name: ' N; echo \"Hi $N\"", seconds=20); assert "still running" in x and "Your name:" in x, x
assert use("shell_run", command="ls")[0].startswith("!a command of bash is still running"); x, q = use("shell_keys", text="Tea", keys="enter"); assert q == ["Type into the shell"] and "Hi Tea" in x and "exit code 0" in x, (x, q)
use("shell_run", command="read -p 'Remove 5 packages? [Y/n] ' N"); x, q = use("shell_keys", ok=(True, False), text="y", keys="enter"); assert q == ["Allow this", "Are you sure"] and x.startswith("!"), (x, q); x, q = use("shell_keys", text="n", keys="enter"); assert q == ["Type into the shell"], q
assert use("shell_keys", text="x")[0].startswith("!Nothing is running") and use("shell_keys", keys="hyper+x")[0].startswith("!Unknown key")
# passwords: Juno waits for the user, never types one, and never sees it
got = []; threading.Thread(target=lambda: (wait(lambda: s_.secret() and any("type it there" in str(m.get("content")) for m in t.d["ms"])), got.append(s_.secret()), s_.user("hunter2\r"))).start(); x, q = use("shell_run", command="read -s -p 'Password: ' P; echo; echo ${#P} letters"); assert got == [True] and "7 letters" in x and "hunter2" not in x and any("type it there" in str(m.get("content")) for m in t.d["ms"]), (got, x)
s_.user("read -s -p 'Password: ' P\r"); wait(s_.secret); assert use("shell_keys", text="guess", keys="enter")[0].startswith("!The program asks for a password") and use("shell_run", command="ls")[0].startswith("!"); s_.user(key="ctrl+c"); wait(s_.free)
# the user comes first: a line they have begun is left alone, also when they begin it during the question
s_.user("rm -rf "); time.sleep(.1); assert "just typing" in use("shell_run", command="ls")[0]; s_.user(key="ctrl+u"); assert not use("shell_run", command="pwd")[0].startswith("!")
x, q = use("shell_run", ok=(lambda: s_.user("echo mine"),), command="export C=1"); assert "just typing" in x; s_.user("\r"); wait(lambda: "\nmine" in s_.term.text()); wait(s_.free)
x, q = use("shell_run", ok=(lambda: (s_.user("sleep 3\r"), wait(lambda: s_.running() == "sleep")),), command="export C=1"); assert "still running" in x; x, q = use("shell_keys", ok=(False,), keys="ctrl+c"); assert q == ["Type into the shell"]; s_.user(key="ctrl+c"); wait(s_.free)  # ending what the user began is asked
# Stop ends the command that Juno began, and leaves the shell open
threading.Timer(.5, lambda: r.update(stop=True)).start(); t0 = time.time()
try: t.tool("shell_run", {"command": "sleep 20", "seconds": 60}, r); raise SystemExit("it went on")
except C.Stopped: pass
r["stop"] = False; wait(s_.free); assert time.time() - t0 < 3 and s_.alive
x, q = use("shell_run", command="sleep 20", seconds=1); assert "sleep is still running" in x; x, q = use("shell_keys", keys="ctrl+c"); assert not q and "exit code 130" in x, (x, q)  # its own command it may end
x, q = use("shell_run", command="for i in 1 2 3; do echo tick $i; sleep .3; done; sleep 9", seconds=1); x, q = use("shell_look", seconds=8, until="tick 3"); assert "tick 3" in x and not q; use("shell_keys", keys="ctrl+c")
# what the user typed is only read after an OK, once for each chat; and with mail in the chat every command is asked
u = C.Talk({**t.d, "id": "2" * 16, "ms": []}); u.d.pop("_shell", None); C.TALKS["2" * 16] = u; o = C.shell_of("2" * 16); o.user("echo private\r"); time.sleep(.3); asked.clear(); answers[:] = [False]
try: u.tool("shell_look", {}, r); raise SystemExit("not asked")
except C.Refused: assert asked[0][0] == "Use the shell together with you"
answers[:] = []; assert "private" in u.tool("shell_look", {}, r)[0]; asked.clear(); u.tool("shell_run", {"command": "pwd"}, r); assert not asked; u.d["ms"].append({"role": "tool", "_mail": True, "content": "x", "tool_call_id": "1"}); u.tool("shell_run", {"command": "ls"}, r); assert asked
# the apps: both see the same, only changes are sent, and an AI at the screen can't type here
class Out:
    # Collects what is sent.
    def __init__(s): s.l = []; s.gone = threading.Event()
    # Adds one event.
    def put(s, e): s.l.append(json.loads(json.dumps(e)))
o = Out(); w = threading.Thread(target=C.op_shell, args=({"id": "1" * 16, "rows": 20, "cols": 70}, "phone", o)); w.start(); wait(lambda: o.l); assert o.l[0]["size"] == [20, 70] and any("tick 3" in "".join(p[0] for p in l) for l in o.l[0]["set"].values()); n = len(o.l)
C.op_shell_type({"id": "1" * 16, "text": "echo from the phone\r"}, "phone", Out()); wait(lambda: any("from the phone" == "".join(p[0] for p in l) for e in o.l[n:] if e["t"] == "shell" for l in e["set"].values())); assert all(len(e["set"]) < 12 for e in o.l[n:] if e["t"] == "shell"); assert t.state()["shell"] == {"runs": "", "secret": False, "by": ""}
C.USING.by = object(); C.USING.taken = lambda: True
for op, bad in (("shell_type", True), ("shell_do", True), ("shell", False)):
    try: C.at_desk(op, {}); assert not bad, op
    except RuntimeError: assert bad, op
C.op_shell_do({"id": "1" * 16, "do": "close"}, "phone", Out()); w.join(5); assert not w.is_alive() and "1" * 16 not in C.SHELLS and "shell" not in t.state(); C.shell_end("2" * 16); time.sleep(.5); assert not os.path.exists(f"/proc/{s_.pid}")
x_ = M.Shell(T, dict(os.environ), own=False); x_.command("exit"); wait(lambda: not x_.alive); x_.close(); x_.close()  # closing one that has ended already harms nobody
print("ok")
