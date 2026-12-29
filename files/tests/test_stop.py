"""Stop comes first: while a model loads, during a question, while the chat is busy with something else, and while a message is still being sent."""
import http.server, importlib.machinery, importlib.util, json, os, queue, select, socket, sys, tempfile, threading, time
T = tempfile.mkdtemp(); os.environ["QWEN_CHAT_DIR"] = T; sys.dont_write_bytecode = True; asked, left = [], []
class Slow(http.server.BaseHTTPRequestHandler):
    """A model that is still loading: it takes the question and says nothing."""
    # Keeps the web server from writing a line for every request.
    def log_message(s, *a): pass
    # Says that there is one model.
    def do_GET(s): b = b'{"data": [{"id": "m"}]}'; s.send_response(200); s.send_header("Content-Length", str(len(b))); s.end_headers(); s.wfile.write(b)
    # Takes the question, says nothing, and notes when the other side hangs up.
    def do_POST(s):
        s.rfile.read(int(s.headers["Content-Length"])); asked.append(time.time()); end = time.time() + 15
        while time.time() < end:
            if select.select([s.connection], [], [], .05)[0] and not s.connection.recv(1, socket.MSG_PEEK): left.append(time.time()); break
        s.close_connection = True
v = http.server.ThreadingHTTPServer(("127.0.0.1", 0), Slow); v.daemon_threads = True; threading.Thread(target=v.serve_forever, daemon=True).start(); os.environ["QWEN_MAIL_API"] = f"http://127.0.0.1:{v.server_port}/v1"
B = os.path.dirname(os.path.abspath(__file__)) + "/../bin/"
# Loads a program from this folder.
def new(n, f): l = importlib.machinery.SourceFileLoader(n, f); m = importlib.util.module_from_spec(importlib.util.spec_from_loader(n, l)); l.exec_module(m); return m
C = new("juno", B + "qwen-chat-link"); C.qm = new("qm", B + "qwen-mail"); C.CHATS = T + "/chats"; C.model = lambda i: {"id": "m", "name": "M", "room": 90000, "photos": True}; C.L.models = lambda: [{"id": "m"}]
# Waits until something is true, or fails after some seconds.
def wait(f, s=6):
    end = time.time() + s
    while not f():
        assert time.time() < end, "it took too long"
        time.sleep(.02)
# A made-up chat.
def talk(i): t = C.Talk({"id": i * 16, "title": "x", "created": 0, "updated": 0, "model": "m", "room": 90000, "tools": [], "deep": False, "ask": True, "ms": []}); C.TALKS[i * 16] = t; return t
# Checks that something takes less than half a second.
def quick(f): t0 = time.time(); f(); assert time.time() - t0 < .5, time.time() - t0
n0 = threading.active_count()
# the model is loading: the answer ends at once, and the laptop hangs up, so that the next message doesn't have to wait
t = talk("1"); t.say("Hello", ""); wait(lambda: asked); r = t.run; quick(t.stop); assert not t.run and not t.state()["busy"] and t.d["ms"][-1]["content"] == "Stopped"; wait(lambda: left, 1)
t.say("Again", ""); wait(lambda: len(asked) == 2); quick(t.stop); wait(lambda: len(left) == 2, 1); wait(lambda: threading.active_count() <= n0, 3); assert [m["role"] for m in t.d["ms"]] == ["user", "note", "user", "note"], t.d["ms"]
# something else holds the chat: Stop takes hold all the same
t = talk("2"); t.say("Hello", ""); wait(lambda: len(asked) == 3); r = t.run; t.lock.acquire(); threading.Thread(target=t.stop, daemon=True).start(); wait(lambda: len(left) == 3 and r["stop"], 1); t.lock.release(); wait(lambda: not t.run, 1)
# a question is open: Stop ends it, and counts more than an Allow just before
for ok in (False, True):
    t = talk("3"); t.run = r = {"think": "", "text": "", "doing": "", "stop": False, "hand": False, "steer": []}; res = []
    # Asks a question and notes how it ended.
    def job():
        try: t.consent(r, "Allow this", "x"); res.append("done")
        except C.Stopped: res.append("stopped")
    w = threading.Thread(target=job); w.start(); wait(lambda: C.ASKED)
    if ok: a = next(iter(C.ASKED.values())); a["yes"] = True; r["stop"] = True; a["event"].set()
    quick(t.stop); w.join(2); assert res == ["stopped"] and not C.ASKED, res
# nothing touches the screen for an answer that was stopped
def late():
    C.on_line({"stop": True})
    try: C.HAND(op="click"); bad.append("clicked")
    except C.Stopped: pass
bad = []; w = threading.Thread(target=late); w.start(); w.join(5); assert not bad and C.HAND.p is None
# a message that is still on its way
class Out:
    # Collects the answers of a request.
    def __init__(s): s.l = []
    # Adds an answer.
    def put(s, e): s.l.append(e)
o = Out(); C.op_stop({"mode": "chat", "id": None, "nonce": "n1"}, "phone", o); assert o.l[-1] == {"t": "ok", "id": None, "sent": False}
try: C.op_say({"mode": "chat", "text": "Hi", "model": "m", "nonce": "n1"}, "phone", o); raise SystemExit("it was sent all the same")
except RuntimeError as e: assert "not sent" in str(e)
C.op_say({"mode": "chat", "text": "Hi", "model": "m", "nonce": "n2"}, "phone", o); i = o.l[-1]["id"]; quick(lambda: C.op_stop({"mode": "chat", "nonce": "n2"}, "phone", o)); assert o.l[-1] == {"t": "ok", "id": i, "sent": True} and not C.talk(i).run
# Code mode: the question that is open goes too
calls = []; C.OC.call = lambda m, p, b=None: calls.append((m, p, b)); C.OC.root = lambda s: s; C.sess = lambda i: i; C.OC.asks = {"p1": {"id": "p1", "sessionID": "s1"}, "p2": {"id": "p2", "sessionID": "s2"}}; C.OC.forms = {"f1": {"id": "f1", "sessionID": "s1"}}
C.op_stop({"mode": "code", "id": "s1"}, "phone", o); assert calls == [("POST", "/api/session/s1/interrupt", None), ("POST", "/api/session/s1/permission/p1/reply", {"decision": "reject"}), ("DELETE", "/api/session/s1/form/f1", None)], calls
# the loader: an app that hangs up while the model is still reading frees the graphics card
m = new("lock", B + "../strata-ondemand/ondemand.py"); m.load = lambda x: None; m.presets = lambda: {"m": "m"}; m.log = lambda *a: None; m.UPSTREAM = ("127.0.0.1", v.server_port); m.H.allowed = lambda s: True; m.steady = lambda b: b; m.fitted = lambda x, b: b; n = len(left)
u = http.server.ThreadingHTTPServer(("127.0.0.1", 0), m.H); u.daemon_threads = True; threading.Thread(target=u.serve_forever, daemon=True).start(); s = socket.create_connection(u.server_address); b = b'{"model": "m"}'
s.sendall(b"POST /v1/chat/completions HTTP/1.1\r\nHost: 127.0.0.1\r\nContent-Length: %d\r\n\r\n" % len(b) + b); wait(lambda: m.active == 1); s.close(); wait(lambda: m.active == 0 and len(left) > n, 3)
print("ok")
