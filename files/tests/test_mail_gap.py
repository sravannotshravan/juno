"""A reply never goes out with a gap such as [Your Name] in it."""
import os, re, sys
s = open(os.path.dirname(os.path.abspath(__file__)) + "/../bin/qwen-mail", encoding="utf8").read(); i = s.index("GAP = r"); n = {"re": re}; exec(s[i:s.index("def ask_model(", i)], n)
bad = []
for t, w in (("See you Monday.\n\nBest,\n[Your Name]", "See you Monday.\n\nBest,"), ("Thanks!\n[User Name]", "Thanks!"), ("Fine.\n[Your Name]\n[Your Title]", "Fine."), ("See item [3] and [draft].", "See item [3] and [draft].")):
    if n["tidy"](t) != w: bad.append(t)
if not n["has_gap"]("Hi [Recipient Name], yes") or n["has_gap"]("See [3] and [draft]"): bad.append("gap")
sys.exit(f"wrong: {bad}" if bad else 0)
