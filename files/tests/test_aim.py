"""How Juno finds what it clicks: when it asks again, what it never accepts, and where a scroll goes. Without a model."""
import base64, importlib.machinery, importlib.util, io, os, sys, tempfile
os.environ["QWEN_CHAT_DIR"] = tempfile.mkdtemp(); sys.dont_write_bytecode = True
from PIL import Image
l = importlib.machinery.SourceFileLoader("juno", os.path.dirname(os.path.abspath(__file__)) + "/../bin/qwen-chat-link"); C = importlib.util.module_from_spec(importlib.util.spec_from_loader("juno", l)); l.exec_module(C); C.changed = lambda *a: None
bad = []
# Notes a result that is not what it should be.
def check(name, got, want):
    if got != want: bad.append(f"{name}: {got}, not {want}")
for a, b, e in (("Subscribe button", "Subscribed", 1), ("Subscribe button", "Subscribe", 0), ("Unsubscribe", "Subscribe", 1), ("Subscribe", "Unsubscribe", 1), ("Follow button", "Following", 1), ("Subscribed button", "Subscribed", 0), ("Unmute", "Mute", 1), ("Like button", "Like 4.1K", 0), ("Dislike button", "Like", 1), ("Save", "Saved", 1), ("Pin tab", "Unpin tab", 1), ("Unlock", "Lock", 1), ("Liked Songs", "Liked Songs", 0)): check(f"opposite {a}/{b}", C.opposite(a, b), bool(e))
for t, e in (("", 0), ("the page", 0), ("search results", 0), ("the list on the left", 1), ("sidebar", 1), ("comments", 1)): check("part of a window: " + t, bool(C.PART.search(t)), bool(e))
# Stands in for the screen: a made-up one of 1000 by 1000 points.
class Hand:  # a screen of 1000 x 1000, so that places are the same everywhere
    blank = False
    # Hands out the asked part of the made-up screen.
    def __call__(s, **q):
        w, h = q["share"] * 1000, (q.get("tall") or q["share"]) * 1000; x, y = min(max(q["x"] - w / 2, 0), 1000 - w), min(max(q["y"] - h / 2, 0), 1000 - h); o = io.BytesIO(); im = Image.new("RGB", (max(int(w), 20), max(int(h), 20))); s.blank or im.paste("white", (5, 5, 12, 12)); im.save(o, "JPEG"); s.box = [x, y, x + w, y + h]
        return {"image": base64.b64encode(o.getvalue()).decode(), "box": s.box}
    # No name at the pointer is needed here.
    def tell(s, *a): pass
C.HAND = Hand(); T = C.Talk({"id": "0" * 16, "title": "", "model": "local", "room": 30000, "ms": []})
def aim(what, *answers):
    """Where it clicks, and how many questions that took. A place (x, y) as an answer means that the model points there."""
    left = list(answers); n = [0]
    # Stands in for the model and answers with prepared places.
    def brain(ms, *a, **k):
        n[0] += 1; v = left.pop(0)
        if isinstance(v, tuple): a, b, c, d = C.HAND.box; x, y = (v[0] - a) / (c - a) * 1000, (v[1] - b) / (d - b) * 1000; v = f"[{x - 4:.0f}, {y - 4:.0f}, {x + 4:.0f}, {y + 4:.0f}]"
        return {"content": v}
    C.brain = brain
    try: p = T.locate({"stop": False, "doing": "", "steer": []}, what)
    except RuntimeError: p = None
    return p and (round(p[0], -1), round(p[1], -1)), n[0], len(left)
check("both looks agree", aim("Send icon", (400, 300), (402, 304)), ((400, 300), 2, 0))
check("they disagree, the first is right", aim("Edit button of Ravi", (400, 300), (400, 360), "Edit button in the row Ravi | YES"), ((400, 300), 3, 0))
check("they disagree, the second is right", aim("Edit button of Ravi", (400, 300), (400, 360), "Edit button in the row Asha | NO", "Edit button in the row Ravi | YES"), ((400, 360), 4, 0))
check("nothing is right", aim("Edit button of Omar", (400, 300), "[]", "Edit button in the row Asha | NO"), (None, 3, 0))
check("yes without a word about it does not count twice", aim("Edit button", (400, 300), "[]", "NO"), (None, 3, 0))
check("both agree on the opposite", aim("Subscribe button", (400, 300), (400, 300), "Subscribed"), (None, 3, 0))
check("only a part of the screen shows something like it", aim("Dark mode switch", "[]", (200, 300), (200, 300), "Switch in the row Night light | NO", "[]"), (None, 5, 0))
check("not there", aim("Mushroom", "[]", "[]", "[]"), (None, 3, 0))
Hand.blank = True; check("nothing is drawn there", aim("Next button", (400, 300), "[]"), (None, 2, 0)); Hand.blank = False
# how many pictures of the screen stay in the chat
import json
C.CHATS = tempfile.mkdtemp(); C.memory = lambda *a: ""; C.installed = lambda: ""; os.makedirs(C.CHATS + "/" + "0" * 16)
# How many pictures the model would still get after this many steps.
def kept(model, n):
    C.local_models = lambda: [{"id": model, "name": "x", "photos": True, "room": 60000}]; ms = [{"role": "user", "content": "go"}]
    for i in range(n):
        open(f"{C.CHATS}/{'0' * 16}/{i:012x}.jpg", "wb").write(b"x"); ms += [{"role": "assistant", "content": "", "tool_calls": [{"id": str(i), "type": "function", "function": {"name": "screen_look", "arguments": "{}"}}]}, {"role": "tool", "tool_call_id": str(i), "content": f"step {i}", "_shot": f"{i:012x}", "_ok": True}]
    t = C.Talk({"id": "0" * 16, "title": "", "model": model, "room": 60000, "tools": ["screen"], "ms": ms}); return [m["content"][0]["text"] for m in t.context() if m["role"] == "tool" and not isinstance(m["content"], str)]
for n in range(1, 24): k = kept("qwen4-35b", n); check(f"pictures after {n} steps", (3 <= len(k) <= 6 or len(k) == n, k and k[-1]), (True, f"step {n - 1}"))
check("a small model gets one picture", len(kept("gemma-4-e2b", 9)), 1)
sys.exit("\n".join(bad) if bad else 0)
