"""A tool list that a model wrote as text is handed on as a list. Nothing else changes."""
import importlib.util, json, os
sp = importlib.util.spec_from_file_location("lock", os.path.dirname(os.path.abspath(__file__)) + "/../strata-ondemand/ondemand.py"); m = importlib.util.module_from_spec(sp); sp.loader.exec_module(m)
body = json.dumps({"tools": [{"function": {"name": "desktop", "parameters": {"properties": {"steps": {"type": "array"}, "note": {"type": "string"}}}}}]})
def run(args):
    d = json.dumps({"choices": [{"message": {"tool_calls": [{"function": {"name": "desktop", "arguments": args if isinstance(args, str) else json.dumps(args)}}]}}]}).encode()
    out = m.mended(body, d); return out == d, json.loads(out)["choices"][0]["message"]["tool_calls"][0]["function"]["arguments"]
click = [{"action": "click", "x": 9, "y": 23}]
for t in ('[{"action": "click", "x": 9, y": 23}]', '[{"action": "click", "x": 9, y: 23}]', json.dumps(click)): assert json.loads(run({"steps": t})[1])["steps"] == click, t
tricky = '[{"action": "type", "text": "a, y: 1, z\\": 2", y": 3}]'
assert json.loads(run({"steps": tricky})[1])["steps"] == [{"action": "type", "text": 'a, y: 1, z": 2', "y": 3}]
for a in ({"steps": click}, {"note": '[{"a": 1}]'}, {"steps": "click there"}, {"steps": '[{"x": 1'}, {"steps": '[{"x": 1 "y": 2}]'}, "not json"): assert run(a)[0], a
assert m.mended("{}", b"junk") == b"junk"
assert json.loads(m.steady(body.encode()))["temperature"] == 0.1
for b in (b'{"tools": [], "x": "desktop"}', b'{"messages": []}', b'"desktop" junk', json.dumps({**json.loads(body), "temperature": 1}).encode()): assert m.steady(b) == b
