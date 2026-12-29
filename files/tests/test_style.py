"""The style of the answers: what the user picks reaches the model, is kept with the chat, and never makes it looser while it uses the screen."""
import importlib.machinery, importlib.util, json, os, queue, sys, tempfile, time
T = tempfile.mkdtemp(); os.environ["QWEN_CHAT_DIR"] = T; sys.dont_write_bytecode = True
p = os.path.dirname(os.path.abspath(__file__)) + "/../bin/qwen-chat-link"; l = importlib.machinery.SourceFileLoader("juno", p); C = importlib.util.module_from_spec(importlib.util.spec_from_loader("juno", l)); l.exec_module(C)
C.CHATS = T + "/chats"; C.changed = lambda *a: None; C.Talk.wake = lambda s, r: None; C.Talk.know = lambda s, r: None; C.Talk.wanted = lambda s, r: None; C.installed = lambda: ""; C.memory = lambda *a: ""
C.model = lambda i: {"id": i, "name": "Test", "photos": False, "room": 24000}
assert [C.heat(x) for x in (None, "", "hot", True, float("nan"), -3, 0, .734, 1, 9)] == [None, None, None, None, None, 0, 0, .73, 1, 2]
assert C.warmth(None, False) == {} and C.warmth(0, False) == {"temperature": 0} and C.warmth(1.3, False) == {"temperature": 1.3, "top_p": .9}
assert C.warmth(1.3, True) == {} and C.warmth(.2, True) == {"temperature": .2}
got = []
# Stands in for the model and keeps the settings it was called with.
def chat(ms, a=None, b=None, **k): got.append(k); return {"content": "Yes."}
C.qm.chat = chat
# Sends a message and gives back the settings that reached the model.
def go(t):
    t.d["ms"].append({"role": "user", "content": "Hello"}); t.start(); end = time.time() + 20
    while t.run and time.time() < end: time.sleep(.01)
    assert not t.run; return got[-1]
t = C.Talk({"id": "0" * 16, "title": "", "created": 0, "updated": 0, "model": "m", "room": 24000, "tools": [], "deep": True, "ask": True, "ms": []}); C.TALKS[t.d["id"]] = t
assert "temperature" not in go(t) and t.state()["temp"] is None, "an old chat keeps the model's own setting"
for v, w in ((.2, .2), (1.3, 1.3), ("", None), (None, None)):
    C.op_set({"mode": "chat", "id": t.d["id"], "temp": v}, None, queue.Queue()); assert t.state()["temp"] == w and go(t).get("temperature") == w, (v, got[-1])
assert json.load(open(f"{C.CHATS}/{t.d['id']}.json"))["temp"] is None
print("style of the answers: ok")
