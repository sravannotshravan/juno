"""Cards and checkout totals: only short plain texts get through, whatever the model sends, and nothing is made up."""
import importlib.machinery, importlib.util, json, os, sys, tempfile
T = tempfile.mkdtemp(); os.environ["QWEN_CHAT_DIR"] = T; sys.dont_write_bytecode = True
p = os.path.dirname(os.path.abspath(__file__)) + "/../bin/qwen-chat-link"; l = importlib.machinery.SourceFileLoader("juno", p); C = importlib.util.module_from_spec(importlib.util.spec_from_loader("juno", l)); l.exec_module(C)
C.CHATS = T + "/chats"; C.changed = lambda *a: None
c = C.card({"kind": "options", "title": "Hotels", "items": [{"title": "A", "value": 3900, "link": "javascript:alert(1)"}, {"title": "B\nB", "detail": "x" * 999, "link": "https://a.test/b"}, {"value": "no title"}, "C"], "total": "5"})
assert [i["title"] for i in c["items"]] == ["A", "B B", "C"] and "link" not in c["items"][0] and c["items"][1]["link"] == "https://a.test/b" and len(c["items"][1]["detail"]) <= 221 and c["total"] == "" and c["items"][0]["value"] == "3900"
assert len(C.card({"kind": "plan", "title": "", "items": json.dumps([{"title": str(i)} for i in range(99)])})["items"]) == 24
assert [i["n"] for i in C.card({"kind": "chart", "title": "x", "items": [{"title": "a", "value": "₹1,900"}, {"title": "b", "value": "2.5 h"}]})["items"]] == [1900, 2.5]
for bad in ({}, {"kind": "html", "items": [{"title": "a"}]}, {"kind": "facts", "items": []}, {"kind": "chart", "title": "", "items": [{"title": "a", "value": "many"}]}):
    try: C.card(bad); raise SystemExit(f"accepted {bad}")
    except RuntimeError: pass
# Stands in for the screen.
class H:
    # Gives an empty picture.
    def __call__(s, **q): return {"image": ""}
C.HAND = H(); say = [""]; n = [0]
# Stands in for the model with a prepared answer.
def brain(*a, **k): n[0] += 1; return {"content": say[0]}
C.brain = brain; t = C.Talk({"id": "0" * 16, "title": "", "model": "m", "room": 9, "ask": False, "ms": [{"role": "user", "content": "x"}]}); r = {"stop": False, "doing": "", "steer": [], "hand": False}; g = lambda title: {"windows": [{"app": "Chrome", "title": title, "front": True}]}
say[0] = 'Here: {"seller": "S", "item": "Room", "rows": [["Tax", "₹5"], ["x"], "y"], "total": "₹105", "pay": "", "refund": "None"}'
assert t.bill(r, g("Hotels in Ooty")) is None and n[0] == 0; b = t.bill(r, g("Your booking – S")); assert b["total"] == "₹105" and b["rows"] == [["Tax", "₹5"]]
assert t.bill(r, g("Your booking – S")) is None and n[0] == 1, "read twice"
seen = []; C.ASKED.clear(); import threading, time
# Says yes to both questions and keeps the bill that was shown with them.
def answer():
    while len(seen) < 2:
        for i, a in list(C.ASKED.items()): seen.append(a.get("bill")); a["yes"] = True; a["event"].set(); time.sleep(.4)
        time.sleep(.02)
threading.Thread(target=answer, daemon=True).start(); t.twice(r, "Click pay", "It costs money."); assert seen == [b, b], seen
say[0] = "{}"; assert t.bill(r, g("Checkout")) is None; say[0] = '{"item": "Room", "total": "soon"}'; assert t.bill(r, g("Payment"))["total"] == ""
t.d["ms"] += [{"role": "tool", "content": "", "_card": c, "_title": "x"}, {"role": "tool", "content": "", "_bill": b, "_title": "Clicked", "_ok": True}]; assert [i["k"] for i in t.items()] == ["user", "card", "tool", "bill"]
print("ok")
