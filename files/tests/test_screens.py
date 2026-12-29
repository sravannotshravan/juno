"""The screens are called by their names, and a window ends up on the one that was asked for."""
import os, re, sys
src = open(os.path.dirname(os.path.abspath(__file__)) + "/../bin/qwen-chat-screen").read(); g = {"__name__": "screen"}; os.environ["QWEN_CHAT_DIR"] = "/nonexistent"; exec(compile(src[:src.index("def main():")], "screen", "exec"), g); S = g["Screen"]; g["time"] = type("T", (), {"sleep": staticmethod(lambda s: None), "time": staticmethod(lambda: 0)})
L, A, B = ("Built-in display", True, False), ('Acer Technologies 24"', False, True), ('Dell Inc. 27"', False, False)
# A made-up arrangement of screens.
def make(mons, on=0):
    g["monitors"] = lambda: mons; s = S.__new__(S); s.views = [{"at": p} for p in sorted(mons)]; s.on = on; s.move = lambda *a, **k: None; return s
s = make({(0, 0): A, (1920, 0): L}); n = g["named"]([v["at"] for v in s.views])
assert [x["name"] for x in n] == ['Acer 24" monitor', "laptop screen (built-in)"] and [x["side"] for x in n] == ["left", "right"] and n[0]["main"], n
for t, e in (("laptop", 2), ("the laptop screen", 2), ("built-in", 2), ("acer", 1), ("Acer monitor", 1), ("external", 1), ("monitor", 1), ("1", 1), (2, 2), ("screen 2", 2), ("right", 2), ("left", 1), ("main", 1), ("other", 2)): assert s.which(t) == e, (t, s.which(t))
s.on = 1; assert s.which("other") == 1 and s.which("my other screen") == 1
try: s.which("telly"); assert 0
except RuntimeError as e: assert "Acer" in str(e) and "laptop" in str(e)
s = make({(0, 0): L, (1536, 0): A}); assert s.which("laptop") == 1 and s.which("acer") == 2  # swapped in the settings
for mons in ({(0, 0): A, (1920, 0): L}, {(0, 0): A, (0, 1080): L}, {(0, 0): L, (1536, 0): A, (3456, 0): B}, {(0, 0): A}):  # beside, below, three, one
    p = sorted(mons); wide = len({q[0] for q in p}) == len(p)
    for start in range(len(p)):
        for want in range(len(p)):
            s = make(mons); w = [start]
            # Moves the made-up window as the keys would.
            def press(k, w=w): d = k.rsplit("+", 1)[1]; assert (d in ("left", "right")) == wide; w[0] = min(max(w[0] + (1 if d in ("right", "down") else -1), 0), len(p) - 1)
            s.press = press; s.bring(want + 1); assert w[0] == want and s.on == want, (mons, start, want, w)
s = make({(0, 0): A, (1920, 0): A}); assert [x["name"] for x in g["named"]([v["at"] for v in s.views])] == ['left Acer 24" monitor', 'right Acer 24" monitor'] and s.which("right") == 2
