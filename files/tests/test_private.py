"""What is switched off in a chat is really off: no memories, no lessons, nothing online, also not through links, commands, the shell, a browser on the screen or a task for later."""
import importlib.machinery, importlib.util, json, os, queue, sys, tempfile, threading, http.server
T = tempfile.mkdtemp(); os.environ["QWEN_CHAT_DIR"] = T; os.environ["JUNO_EXTRAS"] = T + "/extras"; os.environ["JUNO_HIDDEN"] = T + "/ram"; sys.dont_write_bytecode = True
p = os.path.dirname(os.path.abspath(__file__)) + "/../bin/qwen-chat-link"; l = importlib.machinery.SourceFileLoader("juno", p); C = importlib.util.module_from_spec(importlib.util.spec_from_loader("juno", l)); l.exec_module(C)
C.CHATS = T + "/chats"; C.changed = lambda *a: None; open(T + "/screen-token", "w").close(); saved = []; C.memory = lambda *a: saved.append(a) or "- likes tea"; C.SELF.note = lambda t: saved.append(("note", t)) or "ok"; C.installed = lambda: ""
M = {"m": {"id": "m", "name": "Test", "photos": True, "room": 90000}, "online/x/y": {"id": "online/x/y", "name": "Far", "photos": True, "room": 90000, "online": "x"}}; C.model = lambda i: M[i or "m"]; C.local_models = lambda: [M["m"]]; C.Talk.consent = lambda *a, **k: None
new = lambda **q: C.TALKS[C.new_talk(q, M["m"], "T")]; run = lambda: {"think": "", "text": "", "doing": "", "stop": False, "hand": False, "screen": True, "steer": []}; names = lambda t: {x["function"]["name"] for x in t.tools_now(run())}
# Uses a tool and gives back what went wrong, or an empty text.
def use(t, n, **a):
    t.d["ms"].append({"role": "user", "content": "x"}); t.d["ms"].append({"role": "assistant", "content": "", "tool_calls": [{"id": "1", "function": {"name": n, "arguments": json.dumps(a)}}]})
    try: t.tool(n, a, run()); return ""
    except RuntimeError as e: return str(e)
    finally: C.USING.release()
t = new(); assert {"memory_save", "setup_note", "web_search", "open_link", "weather"} <= names(t) and C.shut_in(t.d) == [] and use(t, "memory_save", text="a") == "" == use(t, "setup_note", text="b") and len(saved) == 2
# a private chat: both are gone, for the model and in the code, and it says so
saved.clear(); t = new(shut=["private"], leave="delete"); assert C.shut_in(t.d) == ["private", "memory", "lessons"] and not names(t) & {"memory_save", "memory_forget", "setup_note"} and "web_search" in names(t)
assert "switched off" in use(t, "memory_save", text="secret") and "switched off" in use(t, "memory_forget", text="x") and "switched off" in use(t, "setup_note", text="secret") and saved == []
assert "private chat" in t.context()[0]["content"] and C.Talk.closed(t.d) and not C.Talk.closed(new().d), "an earlier chat that is private is not simply read or found by its meaning"
# each switch by itself, also in the middle of a chat, and back
out = queue.Queue(); t = new(); C.op_set({"id": t.d["id"], "shut": ["lessons", "nonsense"]}, None, out); assert t.d["shut"] == ["lessons"] and "memory_save" in names(t) and "setup_note" not in names(t); C.op_set({"id": t.d["id"], "shut": []}, None, out); assert "setup_note" in names(t)
# offline: every way out
t = new(shut=["online"]); assert not names(t) & C.SHUT["online"] and "memory_save" in names(t) and "file_read" in names(t) and "run_command" in names(t) and "offline" in t.context()[0]["content"]
for n, a in (("web_search", {"query": "x"}), ("web_read", {"url": "https://x.test"}), ("weather", {"place": "x"}), ("open_link", {"url": "https://x.test"}), ("shell_run", {"command": "curl x"}), ("shell_keys", {"text": "x"})): assert "offline" in use(t, n, **a), n
class H:
    """A screen with one window in front."""
    app = "Microsoft Edge"; done = []
    # Notes the step and shows the window.
    def __call__(s, **q): s.done.append(q["op"]); return {"image": "", "windows": [{"app": s.app, "title": "x", "front": True, "box": [0, 0, 1000, 1000], "at": 0}], "at": 0, "screen": 1, "screens": 1, "box": [0, 0, 1000, 1000]}
    # No name at the pointer is needed here.
    def tell(s, *a): pass
    # Nothing to close.
    def close(s): pass
C.HAND = H(); C.Talk.locate = lambda *a, **k: (500, 500); C.Talk.keep = lambda *a: "i"; C.Talk.unsure = lambda *a, **k: 0
for n, a in (("screen_click", {"target": "the first result"}), ("screen_type", {"text": "x"}), ("screen_key", {"keys": "ctrl+l"}), ("open_app", {"name": "Google Chrome"})): assert "browser" in use(t, n, **a), n
assert not set(H.done) & {"click", "type", "key", "app"}; H.app = "Text Editor"; assert use(t, "screen_type", text="hello") == "" and "type" in H.done
# commands run, but have no network: not even this laptop's own services
s = http.server.HTTPServer(("127.0.0.1", 0), http.server.SimpleHTTPRequestHandler); s.RequestHandlerClass.log_message = lambda *a: None; hit = []; s.RequestHandlerClass.do_GET = lambda h: (hit.append(1), h.send_response(200), h.end_headers()); threading.Thread(target=s.serve_forever, daemon=True).start(); u = f"http://127.0.0.1:{s.server_port}/"
c = f"echo here; curl -s -m 3 {u}; echo web $?; ls /run/user/{os.getuid()} | wc -l; echo bus=$DBUS_SESSION_BUS_ADDRESS"
# Runs that command in a chat.
def cmd(t): t.d["ms"].append({"role": "user", "content": "x"}); return t.tool("run_command", {"command": c}, run())[0]
if C.shutil.which("bwrap"): x = cmd(t); assert "here" in x and "web 0" not in x and not hit and "\n0\nbus=" in x and not x.rstrip().endswith("/bus"), x; x = cmd(new()); assert "web 0" in x and hit, x
C.shutil.which, w_ = (lambda n: None), C.shutil.which; assert "bubblewrap" in use(t, "run_command", command="ls"); C.shutil.which = w_
# a model that is online itself can't be in an offline chat, in either order
for q in ({"shut": ["online"], "model": "online/x/y"}, {"model": "online/x/y"}):
    try: C.op_set({"id": t.d["id"], **q}, None, out); raise SystemExit("allowed")
    except RuntimeError as e: assert "online" in str(e)
# a task for later stays offline, the apps are told, and an old chat without any of this is open
assert C.shell_state(t.d["id"])["shut"] == ["online"] and t.state()["shut"] == ["online"]; o = new(); o.d.pop("shut"); assert C.shut_in(o.d) == [] and "web_search" in names(o)
C.KIT.BASE = T + "/kit"; os.makedirs(C.KIT.BASE, exist_ok=True); real = C.Talk.consent; C.Talk.consent = lambda *a, **k: None; t = new(shut=["private", "online"], leave="delete"); use(t, "schedule", what="task", text="tidy my notes", minutes=60, repeat=""); C.Talk.consent = real
assert sorted(next(y for y in C.KIT.reminders() if "task" in y)["task"]["shut"]) == ["lessons", "memory", "online"] and '"shut": x["task"].get("shut") or []' in open(p).read()  # a planned task is blocked just the same, but is a chat of its own that is not private

# ---- files, screen and mail have switches too
C.op_set({"id": t.d["id"], "shut": []}, None, out)
for k, n, a in (("files", "run_command", {"command": "ls"}), ("files", "file_read", {"path": "/etc/hostname"}), ("files", "shell_look", {}), ("screen", "screen_look", {}), ("screen", "clipboard", {"do": "write", "text": "x"}), ("mail", "mail_search", {"query": "x"})): t = new(shut=[k]); assert n not in names(t) and "switched off" in use(t, n, **a), n
t = new(shut=list(C.SHUT)); assert names(t) <= {"about_setup", "work_notes", "chats_search", "chat_read", "calculate", "schedule", "phone", "show_card", "how_to", "make_picture", "edit_picture", "make_video", "chats_find", "change_chat", "task_list"}, names(t)
# ---- deleted when the user leaves: never on the disk, and gone afterwards
import time, glob; disk = lambda: sorted(os.path.basename(x) for x in glob.glob(C.CHATS + "/*") if not os.path.islink(x)); everything = lambda: b"".join(open(os.path.join(d, f), "rb").read() for b in (C.CHATS,) for d, _, l in os.walk(b) for f in l)
before = disk(); t = new(shut=["private"], leave="delete"); i = t.d["id"]; t.d["ms"].append({"role": "user", "content": "the secret word is platypus"}); t.save(); C.Talk.notes(t, {"do": "write", "text": "platypus notes"})
assert disk() == before and b"platypus" not in everything() and os.path.islink(f"{C.CHATS}/{i}") and os.path.exists(f"{T}/ram/{i}/work.md"); C.op_leave({"id": i}, None, out); assert i not in C.TALKS and not os.path.lexists(f"{C.CHATS}/{i}") and not os.path.exists(f"{T}/ram/{i}")
# ---- locked when the user leaves: a passphrase first, then sealed on the disk, and only the right words open it
# Runs something that has to be refused, and gives back the reason.
def no(f, *a):
    try: f(*a)
    except RuntimeError as e: return str(e)
    raise SystemExit("allowed")
assert "passphrase" in no(lambda: new(shut=["private"])) and "at least 6" in no(C.op_vault, {"pass": "abc"}, None, out); C.op_vault({"pass": "a test phrase"}, "phone1", out)
t = new(shut=["private"]); i = t.d["id"]; t.d["ms"].append({"role": "user", "content": "the secret word is platypus"}); C.Talk.notes(t, {"do": "write", "text": "platypus notes"}); t.save()
f = f"{C.CHATS}/{i}"; assert b"platypus" not in everything() and json.load(open(f + ".json"))["title"] == "Private chat" and oct(os.stat(f + ".sealed").st_mode)[-3:] == "600"
C.op_leave({"id": i}, None, out); assert i not in C.TALKS and not os.path.exists(f"{T}/ram/{i}") and "locked" in no(C.talk, i) and "locked" in no(C.op_follow, {"id": i}, "d", type("O", (), {"gone": threading.Event(), "put": lambda s, x: None})())
while not out.empty(): out.get()
C.op_history({}, None, out); h = next(x for x in out.get()["items"] if x["id"] == i); assert h["locked"] and h["title"] == "Private chat" and "platypus" not in json.dumps(h); C.op_history({"text": "platypus"}, None, out); assert out.get()["items"] == []
assert "not the right" in no(C.op_unlock, {"id": i, "pass": "wrong one"}, None, out) and i not in C.TALKS
C.op_unlock({"id": i, "pass": "a test phrase", "enroll": True}, "phone1", out); key = out.get()["secret"]; assert C.talk(i).d["ms"][0]["content"].endswith("platypus") and C.talk(i).notes_now() == "platypus notes"
assert C.private(f"/run/user/1000/.config/qwen-chat-private/{i}/work.md")
# ---- another chat never hears of it, not even while it is open
o = new(); o.save(); assert "platypus" not in json.dumps(o.chats_search(run(), "platypus")) and "private chat" in no(o.chat_read, run(), i, "")
# ---- a phone opens it with its own secret, another one can't, and a removed one can't any more
C.op_leave({"id": i}, None, out); assert "can't open" in no(C.op_unlock, {"id": i, "secret": key}, "phone2", out); C.op_unlock({"id": i, "secret": key}, "phone1", out); assert C.talk(i); C.op_leave({"id": i}, None, out); C.vault().forget("phone1"); assert "can't open" in no(C.op_unlock, {"id": i, "secret": key}, "phone1", out)
assert not any(w in open(C.qm.path("vault.json")).read() for w in ("a test phrase", key))
# ---- another passphrase opens the same chats, the old one doesn't. A damaged or swapped file says so
C.op_vault({"old": "a test phrase", "pass": "another phrase"}, None, out); assert "not the right" in no(C.op_unlock, {"id": i, "pass": "a test phrase"}, None, out); C.op_unlock({"id": i, "pass": "another phrase"}, None, out); C.op_leave({"id": i}, None, out)
b = bytearray(open(f + ".sealed", "rb").read()); b[-1] ^= 1; k = C.vault().open_with("another phrase"); assert "damaged" in no(C.vault().unseal, k, bytes(b), i + " chat") and "damaged" in no(C.vault().unseal, k, open(f + ".sealed", "rb").read(), "0" * 16 + " chat")
# ---- while an answer runs, it is locked only when that is done. Coming back in between keeps it open
C.op_unlock({"id": i, "pass": "another phrase"}, None, out); t = C.talk(i); t.run = r_ = {**run(), "steer": []}; C.op_leave({"id": i}, None, out); assert i in C.TALKS and t.left; t.end(r_); time.sleep(.5); assert i not in C.TALKS
# ---- forgotten open: after half an hour it is locked by itself
C.op_unlock({"id": i, "pass": "another phrase"}, None, out); C.tidy_private(); assert i in C.TALKS; C.talk(i).seen = time.time() - 1900; C.tidy_private(); assert i not in C.TALKS
C.op_unlock({"id": i, "pass": "another phrase"}, None, out); t = C.talk(i); t.seen = 0; t.run = r_ = {**run(), "steer": []}; C.tidy_private(); assert i in C.TALKS; t.end(r_); C.tidy_private(); assert i in C.TALKS; C.op_leave({"id": i}, None, out)  # not taken away while it works, nor right after
# ---- switched on and off in the middle of a chat: nothing is left open, and everything comes back
t = new(); i2 = t.d["id"]; t.d["title"] = "Wombat facts"; t.d["ms"].append({"role": "user", "content": "tell me about the wombat"}); C.Talk.notes(t, {"do": "write", "text": "wombat notes"}); t.save(); assert b"wombat" in everything()
C.op_set({"id": i2, "shut": ["private"]}, None, out); assert b"wombat" not in everything().lower() and t.d["title"] == "Private chat"; C.op_set({"id": i2, "shut": []}, None, out); assert t.d["title"] == "Wombat facts" and b"wombat notes" in everything() and t.notes_now() == "wombat notes" and not glob.glob(f"{C.CHATS}/{i2}.sealed")
# ---- a locked chat can be deleted without opening it, and a restart leaves nothing open in memory
C.op_unlock({"id": i, "pass": "another phrase"}, None, out); C.TALKS.pop(i); C.tidy_private(True); assert not os.path.exists(T + "/ram") and "locked" in no(C.talk, i); C.op_unlock({"id": i, "pass": "another phrase"}, None, out); assert C.talk(i).notes_now() == "platypus notes"; C.op_leave({"id": i}, None, out)
C.op_delete({"id": i}, None, out); assert not glob.glob(f"{C.CHATS}/{i}*")
# ---- what the notifications get: that it works, and nothing about what
t = new(shut=["private"], leave="delete"); t.d["title"] = "Private chat"; t.d["ms"] += [{"role": "user", "content": "x"}, {"role": "tool", "content": "x", "_title": "Searched for platypus", "tool_call_id": "1"}]; t.run = {**run(), "doing": "Searching for platypus", "since": 1}; g = C.going_on(); assert len(g["runs"]) == 1 and "platypus" not in json.dumps(g); t.run = None; C.op_leave({"id": t.d["id"]}, None, out)
# ---- five wrong tries, then a pause
for _ in range(5): no(C.vault().open_with, "nope")
assert "Too many" in no(C.vault().open_with, "another phrase")
print("ok")
