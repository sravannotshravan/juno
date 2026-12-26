"""PDFs: words in tables stay whole, nothing is fetched or run, and other people's files are not replaced without two OKs."""
import importlib.machinery, importlib.util, os, re, subprocess, sys, tempfile
sys.dont_write_bytecode = True; T = tempfile.mkdtemp(); p = os.path.dirname(os.path.abspath(__file__)) + "/../bin/juno-pdf"
l = importlib.machinery.SourceFileLoader("jp", p); P = importlib.util.module_from_spec(importlib.util.spec_from_loader("jp", l)); l.exec_module(P)
text = "# Trip\n\nIntro with **bold** and `code`.\n\n## Travel\n\n| Option | Details | Cost | Notes |\n|---|---|---|---|\n" + "".join(f"| Overnight bus {i} | {'Direct sleeper buses from Koyambedu and Vadapalani, ' * 4} | ₹1,299 | Convenient for families |\n" for i in range(14)) + "\n1. One\n   - Inner\n2. Two\n\n> A note\n\n- [x] done\n- [ ] open\n\nEnd <script>alert(1)</script>"
P.make(T + "/a.pdf", text); t = subprocess.run(["pdftotext", "-layout", T + "/a.pdf", "-"], capture_output=True, text=True).stdout
assert t.count("Overnight") == 14 and t.count("Option") >= 2 and "Koyambedu" in t and "₹1,299" in t and "<script>" in t and "A note" in t and "☑ done" in t and "|--" not in t, t[:900]
n = int(re.search(r"Pages:\s+(\d+)", subprocess.run(["pdfinfo", T + "/a.pdf"], capture_output=True, text=True).stdout)[1]); assert 2 <= n <= 4 and re.search(rf"1\s*/\s*{n}\b", t), (n, t[-200:])
h = P.Clean(T); h.feed('<html><head><style>x{}</style></head><body onload="x()"><h1 onclick="x()">A</h1><script>bad()</script><img src="http://x.test/a.png"><iframe src="http://x.test"></iframe><a href="javascript:x()">l</a><table><tr><th>A</th><th>B</th></tr><tr><td>1</td><td><b>two</b> & 3</td></tr></table></body></html>'); o = "".join(h.o)
assert not re.search(r"onload|onclick|bad\(|x\.test|javascript|x\{\}", o) and "<b>two</b> &amp; 3" in o and "<thead>" in o, o
assert P.picture("/etc/passwd", "/") == "" and P.picture("~/.ssh/a.png", "/") == ""
print("ok")
