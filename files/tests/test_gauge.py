"""The meter shows how full the model's memory for a chat is, the buffer moves the point where it is compacted, and phones hear about every question."""
import importlib.machinery, importlib.util, json, os, queue, sys, tempfile, threading, time
T = tempfile.mkdtemp(); os.environ["QWEN_CHAT_DIR"] = T; sys.dont_write_bytecode = True
p = os.path.dirname(os.path.abspath(__file__)) + "/../bin/qwen-chat-link"; l = importlib.machinery.SourceFileLoader("juno", p); C = importlib.util.module_from_spec(importlib.util.spec_from_loader("juno", l)); l.exec_module(C)
C.CHATS = T + "/chats"; C.Talk.wake = lambda s, r: None; C.Talk.know = lambda s, r: None; C.Talk.wanted = lambda s, r: None; C.installed = lambda: ""; C.memory = lambda *a: "x" * 500
M = {"id": "m", "name": "Test", "photos": True, "room": 40000}; C.model = lambda i: M; C.local_models = lambda: [M]
# A made-up chat.
def talk(i="0" * 16, **k): t = C.TALKS[i] = C.Talk({"id": i, "title": "T", "created": 0, "updated": 0, "model": "m", "room": 40000, "tools": ["files", "memory"], "deep": False, "ask": True, "ms": [], **k}); return t
assert [C.slack(x) for x in (None, "", True, "a", .05, .25, .9)] == [None, None, None, None, .1, .25, .6]
t = talk(); a = t.gauge(); assert a["used"] == a["own"] > 0 and a["at"] == 28000 and a["buffer"] == .3 and a["room"] == 40000, a
t.d["ms"] += [{"role": "user", "content": "word " * 4000}]; b = t.gauge(); assert b["chat"] > 5000 and b["used"] == b["own"] + b["chat"] and not t.long(), b
t.d["ms"] += [{"role": "tool", "tool_call_id": "a", "content": "x", "_shot": "gone"}]; c = t.gauge(); assert c["photos"] > 500 and t.gauge() is c, "counted without loading the picture, and only once"
# the model's own count corrects the guess
t.counted(c, {"_used": round(c["letters"] * .25)}); assert t.d["_k"] == .25 and abs(t.gauge()["used"] - c["letters"] * .25) < 5
t.counted(t.gauge(), {"_used": 0}); t.counted(t.gauge(), {}); assert t.d["_k"] == .25; t.counted(t.gauge(), {"_used": 10 ** 9}); assert t.d["_k"] == .5
# the buffer, and that it moves the point
t = talk(); t.d["_k"] = .27; t.d["ms"] = [{"role": "user", "content": "word " * 11000}]; out = queue.Queue(); assert not t.long()
C.op_set({"mode": "chat", "id": t.d["id"], "buffer": .6}, None, out); assert C.limits()["buffer"] == .6 and "buffer" not in t.d and t.gauge()["at"] == 16000 and t.long()
C.op_set({"mode": "chat", "id": t.d["id"], "buffer": .1}, None, out); assert t.gauge()["at"] == 36000 and not t.long()
C.op_set({"mode": "chat", "id": t.d["id"], "buffer": None}, None, out); assert C.limits()["buffer"] is None and C.view({"id": t.d["id"]})[1]["ctx"]["at"] == 28000
for b_ in (.1, .3, .6):  # what the model gets always holds more than the point where it is compacted, so nothing is dropped unseen before that
    C.set_limits({"buffer": b_}); t = talk(_k=.27); big = [{"role": "user", "content": f"{n} " + "word " * 1000} for n in range(40)]; n = 0
    while not t.long(): t.d["ms"].append(big[n]); t.d["ms"].append({"role": "assistant", "content": "ok"}); n += 1; kept = sum(m["role"] == "user" for m in t.context()[1:]); assert kept == n, (b_, kept, n)
C.set_limits({"buffer": None})
# both limits count for every chat, whatever an older version kept in a chat, and also for one that starts later
a, b = talk("4" * 16, limit=9000, buffer=.6), talk("5" * 16); assert a.gauge()["at"] == b.gauge()["at"] == 28000
C.op_limits({"limit": 30000, "buffer": .5}, None, out); l = [x for x in iter(lambda: out.get_nowait() if not out.empty() else None, None)][-1]; assert (l["limit"], l["buffer"]) == (30000, .5) and [(x.gauge()["room"], x.gauge()["at"]) for x in (a, b)] == [(30000, 15000)] * 2
n = C.TALKS[C.new_talk({"limit": 9000, "buffer": .1}, M, "new")]; assert n.gauge()["room"] == 30000 and "limit" not in n.d; C.op_limits({"buffer": .3}, None, out); assert C.limits() == {"limit": 30000, "buffer": .3}, "changing one leaves the other"
C.op_status({}, None, out); assert any(x.get("limits") == {"limit": 30000, "buffer": .3} for x in iter(lambda: out.get_nowait() if not out.empty() else None, None)); C.op_limits({"limit": None, "buffer": None}, None, out)
# the user's own limit: smaller is kept, larger than the model can hold is not, and the tools always fit
assert [C.most(x) for x in (None, "", 0, True, 100, 20000, 10 ** 9)] == [None, None, None, None, 8000, 20000, 2000000]
t = talk(_k=.27); C.op_set({"mode": "chat", "id": t.d["id"], "limit": 25000}, None, out); g = t.gauge(); assert (g["room"], g["max"], g["limit"], g["at"]) == (25000, 40000, 25000, 17500), g
C.op_set({"mode": "chat", "id": t.d["id"], "limit": 90000}, None, out); assert t.gauge()["room"] == 40000; C.op_set({"mode": "chat", "id": t.d["id"], "limit": 8000}, None, out); g = t.gauge(); assert g["room"] >= g["own"] * 1.3 and g["at"] > g["own"], g
C.op_set({"mode": "chat", "id": t.d["id"], "limit": None}, None, out); assert t.gauge()["room"] == 40000
# a model whose tools fill it is not compacted for ever
M["room"] = 9000; t = talk(room=9000); g = t.gauge(); assert g["at"] > g["own"] or g["at"] == round(.95 * 9000), g
M["room"] = 40000
# the phone hears what runs and what waits, also from chats it did not start
t = talk("1" * 16); t.run = r = {"think": "", "text": "", "doing": "", "stop": False, "hand": False, "screen": False, "steer": [], "since": 5}; g = C.going_on(); assert g["runs"] == [{"mode": "chat", "id": "1" * 16, "title": "T", "doing": "Thinking", "since": 5, "step": 0, "last": ""}] and g["asks"] == []
out = queue.Queue(); out.gone = threading.Event(); w = threading.Thread(target=C.op_watch, args=({}, "phone1", out), daemon=True); w.start(); assert out.get(timeout=5)["runs"]; assert list(C.LISTENING.values()) == ["phone1"]
threading.Thread(target=lambda: t.consent(r, "Change a file", "a.txt"), daemon=True).start(); n = out.get(timeout=5)
while not n.get("asks"): n = out.get(timeout=5)
assert n["asks"][0]["ask"]["title"] == "Change a file" and n["asks"][0]["id"] == "1" * 16; r["stop"] = True; out.gone.set(); w.join(5); assert not C.LISTENING
t.run = None; assert C.going_on()["runs"] == []
# compacting tells how far it is, only ever forwards, and every step is told in a few words
t = talk("2" * 16); t.d["ms"] = [m for n in range(30) for m in ({"role": "user", "content": f"q{n} " + "word " * 90}, {"role": "assistant", "content": "a " * 200})]; r = {**r, "stop": False}; t.run = r; parts = []; ch = C.changed; C.changed = lambda: (parts.append((r.get("part"), C.going_on()["runs"][0].get("part"), t.items()[-1].get("part"))), ch())
# Stands in for a model that takes its time and then writes notes bit by bit.
def slow(ms, a, b, **k):
    time.sleep(1.5)
    for n in range(1, 21): a("Goal: x. " * 12 * n); time.sleep(.01)
    return {"content": "Goal: x. " * 240}
C.brain = slow; assert t.compact(r); C.changed = ch; p = [x[0] for x in parts if x[0]]; assert p == sorted(p) and p[0] < .1 and p[-1] >= .9 and any(.05 < x < .46 for x in p), p; assert all(a == b == c for a, b, c in parts if a) and "part" not in r and t.d["ms"][-1].get("_sum")
assert C.doing_now("file_write", {"path": "/a/b/notes.txt"}) == "Writing notes.txt…" and C.doing_now("mail_search", {"query": "secret"}) == "Searching your mail…" and C.doing_now("odd", {}) == "Working…"
# a model that holds 128K gives all of it to the chat, but never so much that no room is left for the answer
for b_ in (.1, .3, .6):
    t = talk("3" * 16); C.set_limits({"buffer": b_}); t.d.update(room=131072); t.d["ms"] = [{"role": "user", "content": "word " * 200000}, {"role": "assistant", "content": "ok"}, {"role": "user", "content": "go"}]; g = t.gauge(); assert g["max"] == g["room"] == 131072 and g["at"] <= 131072 - 12000, g
    n = len(json.dumps(t.context(light=True), ensure_ascii=False)) * t.weight(); assert n <= 131072 - 9000, (b_, n)
print("meter and questions: ok")
