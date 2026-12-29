"""A tool list that a model wrote as text is handed on as a list. Nothing else changes."""
import importlib.util, json, os
sp = importlib.util.spec_from_file_location("lock", os.path.dirname(os.path.abspath(__file__)) + "/../strata-ondemand/ondemand.py"); m = importlib.util.module_from_spec(sp); sp.loader.exec_module(m)
body = json.dumps({"tools": [{"function": {"name": "desktop", "parameters": {"properties": {"steps": {"type": "array"}, "note": {"type": "string"}}}}}]})
# Sends a tool call through the repair and gives back what comes out.
def run(args):
    d = json.dumps({"choices": [{"message": {"tool_calls": [{"function": {"name": "desktop", "arguments": args if isinstance(args, str) else json.dumps(args)}}]}}]}).encode()
    out = m.mended(body, d); return out == d, json.loads(out)["choices"][0]["message"]["tool_calls"][0]["function"]["arguments"]
click = [{"action": "click", "x": 9, "y": 23}]
for t in ('[{"action": "click", "x": 9, y": 23}]', '[{"action": "click", "x": 9, y: 23}]', json.dumps(click)): assert json.loads(run({"steps": t})[1])["steps"] == click, t
tricky = '[{"action": "type", "text": "a, y: 1, z\\": 2", y": 3}]'
assert json.loads(run({"steps": tricky})[1])["steps"] == [{"action": "type", "text": 'a, y: 1, z": 2', "y": 3}]
for a in ({"steps": click}, {"note": '[{"a": 1}]'}, {"steps": "click there"}, {"steps": '[{"x": 1'}, {"steps": '[{"x": 1 "y": 2}]'}, "not json"): assert run(a)[0], a
assert m.mended("{}", b"junk") == b"junk"
full = json.dumps({"messages": [{"role": "user", "content": [{"type": "image_url", "image_url": {"url": "pic"}}]}], "tools": [{"function": {"name": "desktop", "parameters": {"properties": {"steps": {"type": "array", "items": {"properties": {}}}}}}}]}).encode()
s = json.loads(m.steady(full)); assert s["temperature"] == 0.1 and "target" in s["tools"][0]["function"]["parameters"]["properties"]["steps"]["items"]["properties"]
for b in (b'{"tools": [], "x": "desktop"}', b'{"messages": []}', b'"desktop" junk'): assert m.steady(b) == b
import base64, io
from PIL import Image
o = io.BytesIO(); Image.new("RGB", (1000, 1000)).save(o, "PNG"); pic = "data:image/png;base64," + base64.b64encode(o.getvalue()).decode()
# Finds a place with these prepared answers from the model.
def looks(*boxes): it = iter(boxes); m.ask_place = lambda *a: next(it); return m.place("m", pic, "x")
assert looks([480, 480, 520, 520], [480, 480, 550, 550]) == (506.0, 506.0) and looks([480, 480, 520, 520], [450, 200, 550, 300]) == (500.0, 500.0)
assert looks([480, 480, 520, 520], None) == (500.0, 500.0) and looks(None) is None
# Sends clicks through the correction with this prepared place.
def aimed(steps, found):
    m.place, m.log = (lambda *a: found) if not isinstance(found, Exception) else (lambda *a: (_ for _ in ()).throw(found)), lambda *a: None
    d = json.dumps({"choices": [{"message": {"tool_calls": [{"function": {"name": "desktop", "arguments": json.dumps({"steps": steps})}}]}}]}).encode()
    return json.loads(json.loads(m.aim("m", full, d))["choices"][0]["message"]["tool_calls"][0]["function"]["arguments"])["steps"]
one = {"action": "click", "x": 1, "y": 2, "effect": "send", "target": "Send"}; bare = {k: v for k, v in one.items() if k != "target"}
assert aimed([one], (5, 6)) == [{**bare, "x": 5, "y": 6}] and aimed([one], None) == [bare] and aimed([one], OSError()) == [bare]
assert aimed([{"action": "type", "text": "a"}, bare], (5, 6)) == [{"action": "type", "text": "a"}, bare]

# The strict form for a small model
m.presets = lambda: {"s": {"llama": [], "small": True}, "big": {"llama": []}}
req = {"model": "s", "messages": [{"role": "system", "content": "long"}, {"role": "user", "content": [{"type": "image_url", "image_url": {"url": pic}}]}, {"role": "assistant", "content": None, "tool_calls": [{"id": "1", "function": {"name": "desktop", "arguments": '{"steps": []}'}}]}, {"role": "tool", "tool_call_id": "1", "content": "Executed"}, {"role": "user", "content": [{"type": "image_url", "image_url": {"url": pic}}]}],
       "tools": [{"function": {"name": "desktop", "parameters": {"properties": {"steps": {"type": "array", "items": {"properties": {"effect": {"type": "string", "enum": ["none", "send"]}}}}}}}}]}
ways = lambda r: [list(x["properties"]) for x in json.loads(m.steady(json.dumps(r).encode()))["response_format"]["json_schema"]["schema"]["anyOf"]]
for k, w in ((True, [["steps"]]), (False, [["answer"]]), (None, [["answer"], ["steps"]])): m.wants_action = lambda d: k; assert ways({**req, "messages": req["messages"][:2]}) == w and ways(req) == [["answer"], ["steps"]]
f = json.loads(m.steady(json.dumps(req).encode())); assert "tools" not in f and "response_format" in f and [x["role"] for x in f["messages"]] == ["system", "user", "assistant", "user"]
assert "tools" in json.loads(m.steady(json.dumps({**req, "model": "big"}).encode()))
# Turns a filled-in form back into a tool call.
def filled(content, found): m.place = lambda *a: found; return json.loads(m.unform("s", json.dumps(req).encode(), json.dumps({"choices": [{"message": {"content": content}}]}).encode()))["choices"][0]["message"]
click = '{"steps": [{"action": "click", "target": "Send", "effect": "send"}]}'
assert json.loads(filled(click, (5, 6))["tool_calls"][0]["function"]["arguments"]) == {"steps": [{"action": "click", "effect": "send", "x": 5, "y": 6}]}
assert "tool_calls" not in filled(click, None) and "can't find" in filled(click, None)["content"]
assert filled('{"answer": "Done"}', None)["content"] == "Done" and "tool_calls" not in filled('{"steps": [', (5, 6))
