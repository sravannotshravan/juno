"""Clicks land where they should on every resolution and scaling, with GNOME's jump bug and without it."""
import os, sys, types
src = open(os.path.dirname(os.path.abspath(__file__)) + "/../bin/qwen-chat-screen").read()
g = {"__name__": "screen"}; os.environ.pop("QWEN_CHAT_RAW", None); os.environ["QWEN_CHAT_DIR"] = "/nonexistent"; exec(compile(src[:src.index("def main():")], "screen", "exec"), g); Screen = g["Screen"]
# Stands in for what GNOME says about a picture: its width and height.
class Caps:
    # w, h: the size of the picture.
    def __init__(self, w, h): self.w, self.h = w, h
    # Stands in for the real thing.
    def get_caps(self): return self
    # Stands in for the real thing.
    def get_structure(self, _): return self
    # The width or the height.
    def get_value(self, k): return self.w if k == "width" else self.h
# Moves the pointer on a made-up screen, with or without GNOME's fault, and tells how far off it ends.
def at(pw, ph, scale, bug, tune=None, sample=True):
    w, h = round(pw / scale), round(ph / scale); s = Screen.__new__(Screen); s.on, s.at, s.tune = 0, None, {} if tune is None else tune; s.views = [{"node": 1, "size": (w, h), "sample": Caps(pw, ph) if sample else None}]; p = [0, 0]
    # Moves the made-up pointer the way GNOME would.
    def do(m, sig, *a):
        if m.endswith("Absolute"):
            assert 0 <= a[1] <= w and 0 <= a[2] <= h, "GNOME refuses this position"
            p[:] = [a[1] * (w / pw if bug else 1), a[2] * (h / ph if bug else 1)]
        else: p[0] += a[0]; p[1] += a[1]
    s.do = do; return s, p, w, h
g["PAUSE"] = 0
for pw, ph in ((1280, 800), (1366, 768), (1920, 1080), (1920, 1200), (2560, 1440), (2560, 1600), (2880, 1800), (3440, 1440), (3840, 2160), (1080, 1920)):
    for scale in (1, 1.25, 1.5, 5 / 3, 1.75, 2, 2.5, 3):
        for bug in (True, False):
            s, p, w, h = at(pw, ph, scale, bug)
            if not bug: s.tune = {s.name(s.views[0]): {"reach": [1, 1], "line": [1, 0, 1, 0]}}  # as qwen-chat-calibrate would measure it
            for x, y in ((0, 0), (37, 951), (500, 500), (940, 60), (1000, 1000)):
                s.move(x, y); assert abs(p[0] - min(x / 1000 * w, w - 1)) < .01 and abs(p[1] - min(y / 1000 * h, h - 1)) < .01, (pw, ph, scale, bug, x, y, p)
            s.move(100, 100); s.move(800, 700, slide=True); assert abs(p[0] - .8 * w) < .01 and abs(p[1] - .7 * h) < .01
s, p, w, h = at(2560, 1600, 5 / 3, True); k = s.name(s.views[0])
s.tune = {k: {"reach": [.6, .6], "line": [1.01, 5, .99, -3]}}; s.move(500, 500); assert abs(p[0] / w * 1000 - (500 - 5) / 1.01) < .01
for bad in ({"reach": [0, 9]}, {"reach": ["x", 1], "line": [1, 0, 1, 0]}, 5): s.tune = {k: bad}; s.move(500, 500); assert abs(p[0] - w / 2) < .01  # a broken file changes nothing
# the click that is played at the pointer is not the page answering, but everything else still counts
s, p, w, h = at(2560, 1600, 5 / 3, False); s.at = (w / 2, h / 2); old = [bytes([9]) * 96 * 51]
# A tiny picture with one bright dot where the pointer is.
def dot(x, y): b = bytearray(old[0]); b[(int(y / h * 54) - 3) * 96 + int(x / w * 96)] = 200; return [bytes(b)]
for dx, dy in ((0, 0), (65, 0), (-65, 0), (0, 65), (0, -65)): assert s.around(dot(w / 2 + dx, h / 2 + dy)) == s.around(old), (dx, dy)
assert s.around(dot(w / 2 + 120, h / 2)) != s.around(old) and s.around(dot(w / 2, h / 2 - 120)) != s.around(old)
for c in ((0, 0), (w - 1, h - 1)): s.at = c; assert len(s.around(old)[0]) == 96 * 51  # at the edges too
assert s.around([None]) == [None]
