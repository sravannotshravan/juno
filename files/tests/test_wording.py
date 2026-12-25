"""Which messages count as asking for a picture, a change or a video."""
import os, re, sys
s = open(os.path.dirname(os.path.abspath(__file__)) + "/../bin/qwen-chat-link", encoding="utf8").read(); i = s.index('_verb = r"'); n = {"re": re}; exec(s[i:s.index("NEEDS_CHAT", i)], n)
A = [("make an image of a cat on the moon", 0, "make"), ("draw a dragon", 0, "make"), ("generate a short video of waves", 0, "video"), ("make a video player in python", 0, None), ("create an image gallery page", 0, None), ("make a list of pictures in my downloads", 0, None), ("what is in this picture?", 1, None), ("make this look like a painting", 1, "edit"), ("animate this", 1, "video"), ("turn this into a table", 1, None), ("open my pictures", 0, None)]
B = [("make it a video", "make", "video"), ("animate it", "make", "video"), ("without video", "make", None), ("slower", "video", None), ("just a picture", "video", "make"), ("make the sky darker", "make", None), ("a movie star", "make", None)]
bad = [(t, g) for t, p, e in A if (g := (n["wish"](t, p) or [None])[0]) != e] + [(t, g) for t, k, e in B if (g := n["other_mode"](t, k, 1)) != e]
sys.exit(f"wrong: {bad}" if bad else 0)
