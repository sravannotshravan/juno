"""A new chat gets a title that fits after its first answer. A name from the user stays, a private chat stays "Private chat", and nothing loads a model for it."""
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
asked = []; answer = ["Mango cake recipe"]; loaded = ["m"]; C.LLM.state = lambda: {"loaded": loaded}
# A pretend model, which notes what it was asked.
def brain(ms, on_text=None, on_think=None, **k):
    asked.append((ms, k)); on_text and on_text(answer[0]); return {"content": answer[0]}
C.brain = brain
# A chat with one question and its answer.
def chat(**q):
    t = new(**q); t.d["title"] = "can you tell me how to"; t.d["ms"] += [{"role": "user", "content": "can you tell me how to bake a mango cake"}, {"role": "assistant", "content": "Take two ripe mangoes."}]; return t
t = chat(); t.name_it(); assert t.d["title"] == "Mango cake recipe" and "_auto" not in t.d and "two ripe mangoes" in str(asked[-1][0]) and not asked[-1][1].get("tools") and json.load(open(f"{C.CHATS}/{t.d['id']}.json"))["title"] == "Mango cake recipe"
n = len(asked); t.name_it(); assert len(asked) == n  # once only
# ---- the name from the user stays, also when it comes while the title is being made
t = chat(); C.op_rename({"id": t.d["id"], "title": "My cake"}, None, queue.Queue()); t.name_it(); assert t.d["title"] == "My cake" and len(asked) == n
t = chat(); old = C.brain; C.brain = lambda *a, **k: (C.op_rename({"id": t.d["id"], "title": "Mine"}, None, queue.Queue()), {"content": "Other"})[1]; t.name_it(); C.brain = old; assert t.d["title"] == "Mine"
# ---- the next message goes first, and a deleted chat doesn't come back
t = chat(); C.brain = lambda ms, see, *a, **k: (setattr(t, "run", run()), see("x")); t.name_it(); assert t.d["title"].startswith("can you") and t.d["_auto"]
t = chat(); t.save(); C.brain = lambda *a, **k: (C.op_delete({"id": t.d["id"]}, None, queue.Queue()), {"content": "Back again"})[1]; t.name_it(); C.brain = old; assert not os.path.exists(f"{C.CHATS}/{t.d['id']}.json")
# ---- private: not asked at all. With mail in it: only what the user wrote. No model loaded: none is
n = len(asked); t = chat(shut=["private"], leave="delete"); t.d["title"] = "Private chat"; t.name_it(); assert len(asked) == n and t.d["title"] == "Private chat"
t = chat(); t.d["ms"].append({"role": "tool", "content": "x", "_mail": True}); t.name_it(); assert len(asked) == n + 1 and "mangoes" not in str(asked[-1][0])
loaded.clear(); t = chat(); t.name_it(); assert len(asked) == n + 1 and t.d["_auto"]; loaded.append("m")
# ---- what is not a title is not taken
for a, b in (("“Mango cake”.", "Mango cake"), ("Title: Mango cake\nmore", "Mango cake"), ("**Mango cake**", "Mango cake"), ("", ""), ("I am sorry, but I can not give this conversation any title because it is not clear", ""), ("x" * 90, "")): assert C.tidy_title(a) == b, a
answer[0] = ""; t = chat(); t.name_it(); assert t.d["title"].startswith("can you") and t.d["_auto"]
# ---- it happens by itself at the end of an answer, and not after Stop
import time
answer[0] = "Mango cake recipe"; t = chat(); t.run = r_ = run(); t.end(r_); time.sleep(.6); assert t.d["title"] == "Mango cake recipe"
t = chat(); t.run = r_ = {**run(), "stop": True}; t.end(r_); time.sleep(.6); assert t.d["title"].startswith("can you")
print("ok")
