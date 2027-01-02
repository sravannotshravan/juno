"""A long task goes on past the limit with a summary, nothing the user wrote is lost, and only a stuck one stops."""
import importlib.machinery, importlib.util, json, os, sys, tempfile, threading, time
T = tempfile.mkdtemp(); os.environ["QWEN_CHAT_DIR"] = T; sys.dont_write_bytecode = True
p = os.path.dirname(os.path.abspath(__file__)) + "/../bin/qwen-chat-link"; l = importlib.machinery.SourceFileLoader("juno", p); C = importlib.util.module_from_spec(importlib.util.spec_from_loader("juno", l)); l.exec_module(C)
C.CHATS = T + "/chats"; C.changed = lambda *a: None; said = []; C.SELF.problem = lambda w: said.append(w); C.Talk.wake = lambda s, r: None; C.Talk.know = lambda s, r: None; C.Talk.wanted = lambda s, r: None; C.installed = lambda: ""; C.memory = lambda *a: ""
C.model = lambda i: {"id": i, "name": "Test", "photos": False, "room": 24000}
# A made-up chat with a small memory.
def talk(): return C.Talk({"id": "0" * 16, "title": "", "created": 0, "updated": 0, "model": "m", "room": 24000, "tools": ["files"], "deep": False, "ask": False, "ms": []})
seen = []
# Runs a whole job with a made-up model and tool until it ends.
def go(t, brain, tool, text="Do the big job, and never touch B."):
    seen.clear(); said.clear(); n = [0]
    # Stands in for the model, and gives notes when it is asked to sum up.
    def chat(ms, a=None, b=None, **k):
        if "You keep notes" in ms[0]["content"]: seen.append(("sum", ms[1]["content"])); return {"content": "Goal: the big job. Done: steps so far, as the results show. Did not work: nothing. Now: open. Left: more steps to do here."}
        if "You write the checklist" in ms[0]["content"]: return {"content": "none"}
        seen.append(("work", ms)); n[0] += 1
        ids = {c["id"] for m in ms for c in m.get("tool_calls") or []}; assert all(m["tool_call_id"] in ids for m in ms if m["role"] == "tool"), "a result without its call"
        assert any(m["role"] == "user" and "never touch B" in str(m["content"]) for m in ms), "the user's request was lost"
        return brain(n[0], ms, k)
    C.qm.chat = chat; C.Talk.tool = lambda s, name, a, r: tool(n[0], a); t.d["ms"].append({"role": "user", "content": text}); t.start()
    end = time.time() + 60
    while t.run and time.time() < end: time.sleep(.01)
    assert not t.run, "did not end"; return n[0]
call = lambda i, x: {"content": "", "tool_calls": [{"id": f"c{i}", "type": "function", "function": {"name": "run_command", "arguments": json.dumps({"command": x})}}]}
# 150 useful steps: goes on past 60 by itself, sums up, ends with the answer
t = talk(); k = go(t, lambda n, ms, k: call(n, f"step {n}") if n <= 150 else {"content": "All done."}, lambda n, a: (f"result {'word ' * n}{'x' * 300}", "Ran a command", {}))
sums = [m for m in t.d["ms"] if m.get("_sum")]; assert k == 151 and t.d["ms"][-1]["content"] == "All done." and len(sums) >= 2, (k, len(sums))
assert sum(m["role"] == "tool" for m in t.d["ms"]) == 150, "steps disappeared from the chat"; assert all("result" in s for w, s in seen if w == "sum") and "Your notes so far" in [s for w, s in seen if w == "sum"][1]
assert max(sum(len(str(m["content"])) for m in ms[1:]) for w, ms in seen if w == "work") < 24000 * 3.4
# later messages of the user stay too
t.d["ms"].append({"role": "assistant", "content": "ok"}); go(t, lambda n, ms, k: {"content": "Yes."}, None, "And now this, but still never touch B."); assert "Do the big job" in str(seen[-1][1]) and "And now this" in str(seen[-1][1])
# the same failing step again and again: one hint, then it stops and says so
t = talk(); k = go(t, lambda n, ms, k: call(n, "same") if k.get("tools") else {"content": "Stuck at the same step."}, lambda n, a: (_ for _ in ()).throw(RuntimeError("Could not find it")))
assert k <= 8 and t.d["ms"][-1].get("_more") and t.d["ms"][-2]["content"] == "Stuck at the same step." and any("did not work or changed nothing" in str(ms[-1]["content"]) for w, ms in seen if w == "work"), k
items, st = t.items(), None; C.talk = lambda i: t; assert C.view({"id": "x"})[1]["more"] and C.view({"id": "x"})[1]["retry"]
k = 0; C.qm.chat = lambda ms, a=None, b=None, **kw: (seen.append(("work", ms)), {"content": "Going on."})[1]; t.retry(); time.sleep(.3); assert t.d["ms"][-2]["content"] == "Go on where you left off." and t.d["ms"][-1]["content"] == "Going on."
# different failures, 8 in a row, also stop; and no request runs for ever
t = talk(); k = go(t, lambda n, ms, k: call(n, f"try {n}") if k.get("tools") else {"content": "x"}, lambda n, a: (_ for _ in ()).throw(RuntimeError(f"no {'a' * n}"))); assert k <= 10 and t.d["ms"][-1].get("_more")
C.MOST = 70; t = talk(); k = go(t, lambda n, ms, k: call(n, f"s {n}") if k.get("tools") else {"content": "So far."}, lambda n, a: (f"ok {'b' * n}", "Ran", {})); assert k == 71 and "70 steps" in t.d["ms"][-1]["content"]
# a summary that fails must not end the work
ch = C.Talk.compact; t = talk(); C.MOST = 300
# A model that fails at summing up. The job has to go on all the same.
def broken(ms, a=None, b=None, **k):
    if "You keep notes" in ms[0]["content"]: raise RuntimeError("down")
    broken.n += 1; return call(broken.n, f"s {broken.n}") if broken.n <= 65 else {"content": "Done anyway."}
broken.n = 0; C.qm.chat = broken; C.Talk.tool = lambda s, name, a, r: (f"ok {'c' * broken.n}", "Ran", {}); t.d["ms"].append({"role": "user", "content": "x"}); t.start(); end = time.time() + 30
while t.run and time.time() < end: time.sleep(.01)
assert t.d["ms"][-1]["content"] == "Done anyway."
