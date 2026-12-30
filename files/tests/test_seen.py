"""Juno never tells what is on the screen without a look, and is not told off for the word alone: a chat about resume screens gets its first answer."""
import importlib.machinery, importlib.util, json, os, queue, sys, tempfile, threading, http.server
T = tempfile.mkdtemp(); os.environ["QWEN_CHAT_DIR"] = T; os.environ["JUNO_HIDDEN"] = T + "/ram"; sys.dont_write_bytecode = True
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
# Whether this answer to this message is sent back.
def back(user, answer, looked=False): t = new(); t.d["ms"] += [{"role": "user", "content": user}] + [{"role": "tool", "content": "x", "tool_call_id": "1"}] * looked; return t.pretended(answer)
# ---- real cases: nobody spoke of the laptop's screen
for u, a in (("I built so many projects and I am still here", "OA cut-offs and resume screens don't read a GitHub. You designed the results screen and animated it."), ("[29/12] A: look at the results screen I made\n" * 3, "She was proud of it. The results screen is good work."), ("how do I record my screen?", "Press Ctrl+Shift+Alt+R. A red dot appears at the top of the screen."), ("which phone has the best screen", "The S25 has a bright display."),
             ("how do i clean the screen", "Use a dry cloth. Don't spray on the screen."), ("what is a good screen time for kids", "About two hours."), ("write a story about a man at his desk", "The screen shows a face. He looked at the screen."), ("where is the lock", "On your screen you will see a small lock at the top right."), ("fix the login screen of my app", "The login screen is centred now."), ("what's the best screen size", "27 inches.")): assert not back(u, a), (u, a)
# ---- made up: sent back
for u, a in (("what's on my screen?", "A browser with three tabs is open."), ("look at the screen and tell me the price", "The price is 499."), ("read what is on my laptop screen", "It says Welcome."), ("did the download finish?", "I can see on your screen that it finished."), ("is spotify open", "Your screen shows Spotify with a song playing."), ("is it done", "I checked the screen and the video is done."), ("what's there now", "On your screen there's a mail from Sam.")): assert back(u, a), (u, a)
# ---- it looked, or says that it can't: fine
assert not back("what's on my screen?", "A browser is open.", True) and not back("what's on my screen?", "I can't see your screen in this chat.") and not back("what's on my screen?", "I haven't looked at it yet. Shall I?")
print("ok")
