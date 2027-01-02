"""Moving mails to the trash: the right ones, only to the trash, and never for good. With a made-up mail server on this laptop. "serve FOLDER" keeps that server running, to look at the mail window with it."""
import email.utils, http.server, importlib.machinery, importlib.util, json, os, re, socketserver, sys, tempfile, threading, time
SERVE = sys.argv[1:2] == ["serve"]; T = sys.argv[2] if SERVE else tempfile.mkdtemp(); os.environ.update(QWEN_MAIL_DIR=T, QWEN_MAIL_TEST_PASSWORD="x")
H = os.path.dirname(os.path.dirname(os.path.abspath(__file__))); l = importlib.machinery.SourceFileLoader("qm", H + "/bin/qwen-mail"); Q = importlib.util.module_from_spec(importlib.util.spec_from_loader("qm", l)); l.exec_module(Q)
S = {"can": "IMAP4rev1 MOVE UIDPLUS", "bin": r'(\HasNoChildren \Trash) "/" "[Gmail]/Bin"', "log": []}; NOW = time.time()
# One made-up mail.
def mail(f, s, ago, seen, text): return [f"From: {f}\r\nTo: me@a.test\r\nSubject: {s}\r\nDate: {email.utils.formatdate(NOW - ago, True)}\r\nMessage-ID: <{abs(hash(s))}@t>\r\nContent-Type: text/plain; charset=utf-8\r\n\r\n{text}\r\n", seen]
BOX = {"a": {"INBOX": {11: mail("Meera Iyer <meera@lab.test>", "Slides for Monday", 90000, False, "Hi,\n\ncould you send me the slides for Monday before the evening? I would like to read them on the train.\n\nI have put the room and the time into the calendar. If you want to change the order of the talks, tell me by Saturday.\n\nThanks,\nMeera"), 12: mail("City Library <desk@library.test>", "Two books are due", 7200, False, "Two books are due on Friday."), 13: mail("Old News <news@n.test>", "Winter sale", 400000, True, "Everything must go.")}, "[Gmail]/Bin": {}}}
BOX["b"] = {"INBOX": {11: mail("Tom Berg <tom@work.test>", "Trip plan", 1500, True, "The trains are booked."), 12: mail("Bank <info@bank.test>", "Your statement for December is ready and can be read online", 180000, True, "Your statement is ready.")}, "[Gmail]/Bin": {}}
class One(socketserver.StreamRequestHandler):
    """A mail server with just what Juno uses."""
    # Talks to one program until it leaves.
    def handle(s):
        say = lambda t: (s.wfile.write(t if isinstance(t, bytes) else t.encode() + b"\r\n"), s.wfile.flush()); say("* OK hi"); who = at = None; rw = False
        for l in s.rfile:
            tag, c, *_ = l.decode().strip().split(" ") + [""]; l = l.decode().strip()[len(tag) + 1:]; ok = "OK"; name = (re.findall(r'"([^"]*)"', l) or [""])[-1]
            if c == "LOGIN": who = l.split()[1].strip('"')[0]
            elif c == "CAPABILITY": say("* CAPABILITY " + S["can"])
            elif c == "LIST": say(r'* LIST (\HasNoChildren) "/" "INBOX"'); S["bin"] and say("* LIST " + S["bin"])
            elif c in ("SELECT", "EXAMINE"): at = BOX[who].get(name); rw = c == "SELECT"; say("* 1 EXISTS"); ok = "OK" if at is not None else "NO"
            elif c == "LOGOUT": say("* BYE"); say(f"{tag} OK"); return
            elif c == "UID":
                _, v, r, *_ = l.split(" ") + ["", ""]; ids = [int(x) for x in re.findall(r"\d+", r)]
                if v not in ("SEARCH", "FETCH"): S["log"].append(l); assert rw
                if v == "SEARCH": w = (re.search(r'TEXT "([^"]*)"', l) or ["", ""])[1].lower(); say("* SEARCH " + " ".join(str(k) for k, (t, seen) in sorted(at.items()) if w in t.lower() and not ("UNSEEN" in l and seen)))
                elif v == "FETCH":
                    for k in ids:
                        if k in at: b = (at[k][0] if "BODY.PEEK[]" in l else at[k][0].split("\r\n\r\n")[0] + "\r\n\r\n").encode(); say(f"* 1 FETCH (UID {k} FLAGS ({chr(92) + 'Seen' if at[k][1] else ''}) BODY[] {{{len(b)}}}\r\n".encode() + b + b")\r\n")
                elif v in ("MOVE", "COPY"):
                    for k in ids: BOX[who][name][k] = at[k]; v == "MOVE" and at.pop(k)
                elif v == "EXPUNGE": [at.pop(k) for k in ids]
            say(f"{tag} {ok} done")
V = socketserver.ThreadingTCPServer(("127.0.0.1", 0), One); V.daemon_threads = True; threading.Thread(target=V.serve_forever, daemon=True).start()
Q.save("accounts.json", [{"kind": "imap", "address": f"{n}@{d}.test", "name": "Me", "imap": "127.0.0.1", "smtp": "127.0.0.1", "imap_port": V.server_address[1], "smtp_port": 1} for n, d in (("a", "home"), ("b", "work"))])
if SERVE: print("up", flush=True); threading.Event().wait()
# Does something in the mailbox of an address.
def use(a, fn):
    with Q.connect(Q.account(a)) as i: i.open(); return fn(i)
# The list as the window shows it.
def items(a): return use(a, lambda i: i.listing(50))[1]
A, B = "a@home.test", "b@work.test"; l = items(A); assert [x["uid"] for x in l] == [13, 12, 11]
assert Q.trash([l[0], items(B)[0]], use) == (2, []) and [x["uid"] for x in items(A)] == [12, 11] and list(BOX["a"]["[Gmail]/Bin"]) == [13] and len(BOX["b"]["[Gmail]/Bin"]) == 1 and all(x.startswith("UID MOVE") for x in S["log"])
# another mail under the same number, or one that is gone: nothing moves, not even the others
n, bad = Q.trash([dict(l[1], subject="Something else"), l[2]], use); assert n == 0 and "has changed" in bad[0] and len(items(A)) == 2; assert "has changed" in Q.trash([l[0]], use)[1][0]
# no trash, or a server that can only delete everything that is marked: nothing is deleted
S["bin"] = ""; assert "no trash folder" in Q.trash([l[1]], use)[1][0]; S["bin"] = r'(\HasNoChildren) "/" "[Gmail]/Bin"'; S["can"] = "IMAP4rev1"; assert "can't move emails safely" in Q.trash([l[1]], use)[1][0] and len(items(A)) == 2
S["can"] = "IMAP4rev1 UIDPLUS"; S["log"].clear(); assert Q.trash([l[1]], use)[0] == 1 and [x.split()[1] for x in S["log"]] == ["COPY", "STORE", "EXPUNGE"] and S["log"][-1] == "UID EXPUNGE 12" and [x["uid"] for x in items(A)] == [11] and 12 in BOX["a"]["[Gmail]/Bin"]
# Microsoft
G = []
class Ms(http.server.BaseHTTPRequestHandler):
    """Microsoft's service, as far as it is needed."""
    # Writes nothing.
    def log_message(s, *a): pass
    # Moves a mail.
    def do_POST(s): b = s.rfile.read(int(s.headers["Content-Length"])); G.append((s.path, json.loads(b), s.headers["Content-Type"])); s.send_response(404 if "gone" in s.path else 201); s.end_headers(); s.wfile.write(b"{}")
M = http.server.ThreadingHTTPServer(("127.0.0.1", 0), Ms); threading.Thread(target=M.serve_forever, daemon=True).start(); g = Q.Graph({"address": "m@o.test", "kind": "graph", "test_url": f"http://127.0.0.1:{M.server_port}"})
assert g.trash({"A/1=": ("", "")}) == 1 and G == [("/messages/A%2F1%3D/move", {"destinationId": "deleteditems"}, "application/json")]
try: g.trash({"x": ("", ""), "gone": ("", "")}); raise SystemExit("no error")
except RuntimeError as e: assert str(e).startswith("1 of 2 were moved")
# the model has no way to it
assert set(Q.TOOLS) == {"search", "read", "folders", "reply"}
# the window and the phone have the same themes as Juno
js = dict(re.findall(r"(\w+): \['\w+', '([^']*', '[^']*)'\]", open(H + "/juno/app.js").read())); app = dict((n, a + "', '" + b) for n, a, b in re.findall(r'"(\w+)": \("([^"]*)", "([^"]*)"\)', open(H + "/bin/qwen-mail-app").read())); assert len(js) == 8 and js == app, (js, app)
print("ok")
