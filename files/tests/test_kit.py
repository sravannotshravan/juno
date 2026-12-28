"""The everyday tools: right results, nothing replaced, plans that come on time, and an OK where one is needed.
All of it happens in a made-up home folder inside a temporary one, so a mistake here can't touch a real file."""
import datetime, importlib.machinery, importlib.util, json, os, re, shutil, subprocess, sys, tempfile, time, zipfile
sys.path.append(os.path.expanduser("~/.local/share/qwen-mail-link/lib")); T = os.path.realpath(tempfile.mkdtemp(prefix="juno-kit-test-")); H = T + "/home"
for d in ("Documents", "Desktop", ".ssh"): os.makedirs(f"{H}/{d}")
shutil.copytree(os.path.dirname(os.path.abspath(__file__)) + "/../bin", H + "/.local/bin")  # the programs, as if installed there
os.environ.update(HOME=H, QWEN_CHAT_DIR=T + "/conf", XDG_DATA_HOME=H + "/.local/share", XDG_CONFIG_HOME=H + "/.config"); sys.dont_write_bytecode = True
p = os.path.dirname(os.path.abspath(__file__)) + "/../bin/qwen-chat-link"; l = importlib.machinery.SourceFileLoader("juno", p); C = importlib.util.module_from_spec(importlib.util.spec_from_loader("juno", l)); l.exec_module(C)
assert C.HOME == H and os.path.expanduser("~") == H, "not in the made-up home folder: stop here"
C.CHATS = T + "/chats"; C.changed = lambda *a: None; K = C.KIT; asked, no = [], [False]; real_sh = K.sh; C.qm.desktop_env = lambda: dict(os.environ)
def sh(*a, **k):  # no message, no ringing phone, and a trash of its own
    if a[:2] == ("/usr/bin/gio", "trash"): assert a[2].startswith(H + "/"), a; os.makedirs(T + "/trash", exist_ok=True); shutil.move(a[2], T + "/trash"); return 0, ""
    raise AssertionError(f"this test must not run {a[:2]}")
K.sh = sh
def consent(self, r, title, what, detail="", risky=False, words=None):
    if not self.d.get("ask", True) and not risky: return
    asked.append(title)
    if no[0]: raise C.Refused("no")
C.Talk.consent = consent; C.local_models = lambda: [{"id": "m", "name": "M", "photos": True, "room": 9000}]
def fails(f, *a):
    try: f(*a); return ""
    except RuntimeError as e: return str(e)
for a, b in (("3*1299*1.05", "4,091.85"), ("18% of 14112", "2,540.16"), ("₹1,29,900 / 12", "10,825"), ("0.1+0.2", "0.3"), ('days("2026-12-29", "2027-01-02")', "4"), ("2^10", "1,024"), ("round(10/3, 2)", "3.33"), ("200 * 10%", "20")): assert K.calc(a) == b, (a, K.calc(a))
for x in ("__import__('os').getcwd()", "open('a')", "().__class__", "9**9**9", "1/0", ""): assert fails(K.calc, x), x
# plans: on time, late, repeated, cancelled
now = time.time(); K.remind("tea", minutes=0); K.remind("weekly", at=(datetime.datetime.now() + datetime.timedelta(days=2)).strftime("%Y-%m-%d %H:%M"), repeat="weekly"); assert "past" in fails(K.remind, "x", "2020-01-01 10:00") and "repeat can be" in fails(K.remind, "x", "", 5, "yearly") and fails(K.remind, "x", "tomorrow")
sat = datetime.datetime.now().replace(hour=8, minute=0); sat += datetime.timedelta(days=(5 - sat.weekday()) % 7 or 7); assert "Mon" in K.remind("work", sat.strftime("%Y-%m-%d %H:%M"), repeat="weekdays"); K.reminder_cancel("work")
seen, ran = [], []; time.sleep(.05); assert K.due(seen.append, ran.append) == 1 and seen == ["tea"] and len(K.reminders()) == 1
real_dt = datetime.datetime
class At(real_dt):
    t = None
    @classmethod
    def now(cls, tz=None): return cls.t
import types; Mod = types.SimpleNamespace(datetime=At, timedelta=datetime.timedelta, date=datetime.date)
def nxt(start, rep, at): At.t = At(*at); keep, K.datetime = K.datetime, Mod; v = K.after(real_dt(*start).timestamp(), rep); K.datetime = keep; return real_dt.fromtimestamp(v).strftime("%Y-%m-%d %H:%M")
assert nxt((2026, 12, 25, 8), "weekdays", (2026, 12, 25, 9, 0)) == "2026-12-28 08:00" and nxt((2026, 12, 25, 8), "daily", (2026, 12, 27, 7, 0)) == "2026-12-27 08:00" and nxt((2027, 1, 31, 8), "monthly", (2027, 1, 31, 9, 0)) == "2027-02-28 08:00" and nxt((2026, 12, 31, 8), "monthly", (2026, 12, 31, 9, 0)) == "2027-01-31 08:00" and nxt((2026, 11, 30, 8), "monthly", (2026, 11, 30, 9, 0)) == "2026-12-30 08:00"
def talk(**d): return C.Talk({"id": "0" * 16, "title": "", "model": "m", "room": 9000, "tools": ["files", "web"], "deep": False, "ask": True, "ms": [{"role": "user", "content": "x"}], **d})
r = lambda: {"stop": False, "steer": [], "doing": "", "hand": False}
t = talk(); v = t.tool("schedule", {"what": "task", "text": "Check the news", "minutes": 0, "repeat": "daily"}, r()); assert asked == ["Plan this task"] and "planned" in v[0]; x = [y for y in K.reminders() if "task" in y]; assert x[0]["task"] == {"model": "m", "tools": ["files", "web"]}
no[0] = True
try: t.tool("schedule", {"what": "task", "text": "Other", "minutes": 5}, r()); raise SystemExit("planned without an OK")
except C.Refused: pass
no[0] = False; assert not any(y["text"] == "Other" for y in K.reminders()) and "can't plan" in fails(talk(_planned=True).tool, "schedule", {"what": "task", "text": "x", "minutes": 1}, r())
time.sleep(.05); K.due(seen.append, ran.append); assert len(ran) == 1 and ran[0]["text"] == "Check the news" and any("task" in y and y["at"] > now for y in K.reminders()); told = []; K.tell_quiet = lambda s, e=None: told.append(s)
C.Talk.know = C.Talk.wake = C.Talk.wanted = lambda s, r: None; C.installed = lambda: ""; C.memory = lambda *a: ""; got = []; C.brain = lambda ms, *a, **k: (got.append(ms), {"content": "Report: all fine."})[1]; C.planned(ran[0])
assert told and told[-1].startswith("Done") and any(y.d.get("_planned") and y.d["ms"][-1]["content"] == "Report: all fine." for y in C.TALKS.values()) and "Sent " in got[0][-1]["content"], told
K.reminder_cancel("weekly"); assert "weekly" not in [y["text"] for y in K.reminders()]
# files: nothing is ever replaced, the trash asks twice, bad archives and private places are refused
F = H + "/work"; os.makedirs(F + "/a/.hidden"); open(F + "/a/one.txt", "w").write("1"); open(F + "/a/.hidden/key", "w").write("k"); open(F + "/two.txt", "w").write("2"); t = talk(); m = lambda **a: t.tool("manage_files", a, r()); asked.clear()
assert "Copied" in m(do="copy", path=F + "/two.txt", to=F + "/b/three.txt")[0] and "Nothing is replaced" in fails(lambda: m(do="copy", path=F + "/two.txt", to=F + "/a/one.txt")) and "Moved" in m(do="move", path=F + "/b/three.txt", to=F + "/c.txt")[0] and os.path.exists(F + "/c.txt")
m(do="zip", path=F + "/a", to=F + "/a.zip"); assert zipfile.ZipFile(F + "/a.zip").namelist() == ["a/one.txt"]; m(do="unzip", path=F + "/a.zip", to=F + "/out"); assert os.path.exists(F + "/out/a/one.txt")
with zipfile.ZipFile(F + "/bad.zip", "w") as z: z.writestr("../../evil.txt", "x")
assert "outside" in fails(lambda: m(do="unzip", path=F + "/bad.zip", to=F + "/bad")) and not os.path.exists(F + "/bad")
for a in ({"do": "trash", "path": "~/Documents"}, {"do": "move", "path": "~", "to": T + "/x"}, {"do": "copy", "path": "~/.ssh", "to": F + "/ssh"}, {"do": "copy", "path": F + "/a", "to": F + "/a/b"}, {"do": "copy", "path": F + "/none", "to": F + "/n"}): assert fails(lambda: m(**a)), a
assert os.path.isdir(H + "/Documents"); asked.clear(); no[0] = True
try: m(do="trash", path=F + "/c.txt"); raise SystemExit("trashed without an OK")
except C.Refused: assert os.path.exists(F + "/c.txt")
no[0] = False; asked.clear(); m(do="trash", path=F + "/c.txt"); assert asked == ["Allow this", "Are you sure"] and not os.path.exists(F + "/c.txt")
text = "# Plan\nFor three\n\n## Costs\n| What | People | Each | Total |\n|---|---|---|---|\n| Train | 3 | ₹390 | =B2*C2 |\n| Accommodation | 1 | ₹7,800 | =B3*C3 |\n\n## Day\n- One\n- Two\n"
for e in ("xlsx", "docx", "pptx", "pdf"):
    v = t.tool("make_document", {"path": f"{F}/a/plan.{e}", "text": text}, r()); assert v[2].get("_shot"), (e, v)
    if e != "pdf": subprocess.run(["libreoffice", f"-env:UserInstallation=file://{T}/lo", "--headless", "--convert-to", "pdf", "--outdir", T, f"{F}/a/plan.{e}"], capture_output=True, timeout=90)
    w = subprocess.run(["pdftotext", "-layout", f"{F if e == 'pdf' else T}{'/a' if e == 'pdf' else ''}/plan.pdf", "-"], capture_output=True, text=True).stdout; assert "Accommodation" in w and "Train" in w and (e != "xlsx" or "1170" in w.replace(",", "")), (e, w[:500])
x = zipfile.ZipFile(F + "/a/plan.xlsx").read("xl/worksheets/sheet1.xml").decode(); assert "<f>B2*C2</f>" in x and "<v>7800.0</v>" in x and "has to end in" in fails(lambda: t.tool("make_document", {"path": F + "/x.odt", "text": "abc"}, r()))
v = t.tool("make_plot", {"kind": "line", "title": "T", "x": ["Mon", "Tue"], "series": [{"name": "Ooty", "y": [1, 2]}, {"name": "Kodai", "y": [2, 3]}]}, r()); assert v[2]["_shot"] and v[2]["_made"]
for kind in ("bar", "pie", "hist", "scatter"): K.plot(T + f"/{kind}.png", {"kind": kind, "x": [1, 2, 3], "series": '[{"name": "a", "y": [3, 4, 5]}]'}); assert os.path.getsize(T + f"/{kind}.png") > 5000
assert "have to be the same" in fails(K.plot, T + "/x.png", {"kind": "line", "x": [1], "series": [{"y": [1, 2]}]}); v = t.tool("look_at_file", {"path": F + "/a/plan.pdf"}, r()); assert v[2]["_shot"] and "page 1 of" in v[0]
assert "Only sites on the internet" in fails(K.public, "localhost") and "Only sites" in fails(K.public, "192.168.1.1")
# documents: screenshots with spaces in their names, real links, and mistakes that code can find
from PIL import Image
S_ = H + "/Pictures/Screenshots"; os.makedirs(S_); pic = S_ + "/Juno 2026-12-28 21-09-05 (1).png"; Image.new("RGB", (1853, 1048), "#e2980c").save(pic); Image.new("RGB", (90, 60), "red").save(S_ + "/b c.webp"); q = f"{F}/a/pics"
text = f"# Cows\n![the cow]({pic})\n\n![](<{S_}/b c.webp>)\n\n![]({S_.replace('Screenshots', 'Screenshots')}/b%20c.webp)\n\n- [One](https://shop.example/p/itm1?pid=A&x=1)\n- **Link:** https://shop.example/dp/B0HNVQZGS4\n\n| A | B |\n|---|---|\n| x | [two](https://shop.example/dp/2) |\n"
for e in ("docx", "pdf"):
    v = t.tool("make_document", {"path": f"{q}.{e}", "text": text}, r()); assert "3 pictures, 3 links" in v[0] and "not right" not in v[0], v[0]
z = zipfile.ZipFile(q + ".docx"); rel, x = z.read("word/_rels/document.xml.rels").decode(), z.read("word/document.xml").decode(); assert x.count("<w:drawing>") == 3 and x.count("<w:hyperlink ") == x.count("</w:hyperlink>") == 3 and "pid=A&amp;x=1" in rel and "![" not in x and [n for n in z.namelist() if "media" in n] == ["word/media/image1.png", "word/media/image2.png"], (z.namelist(), rel)
import xml.dom.minidom
for n in z.namelist():
    if n.endswith((".xml", ".rels")): xml.dom.minidom.parseString(z.read(n))
subprocess.run(["libreoffice", f"-env:UserInstallation=file://{T}/lo", "--headless", "--convert-to", "pdf", "--outdir", T, q + ".docx"], capture_output=True, timeout=90); assert len(subprocess.run(["pdfimages", "-list", T + "/pics.pdf"], capture_output=True, text=True).stdout.splitlines()) >= 5
v = fails(lambda: t.tool("make_document", {"path": q + "2.docx", "text": "# A\n![](~/Pictures/nothing here.png)"}, r())); assert "nothing here.png" in v and not os.path.exists(q + "2.docx"), v
D = C.Talk.doubts; assert len(D("- **Price:** ₹499 (MRP ₹2,299, 62% off)\n- ₹199 (MRP ₹778, 77% off)\n- ₹341 (MRP ₹769, 45% off)")) == 3 and not D("₹529 (MRP ₹999, 47% off)\n₹401 (MRP ₹999, 60% off)\n₹990 (MRP ₹1,500, 34% off)\n₹849 (MRP ₹1,499, 43% off)\nhttps://www.flipkart.com/x/p/itm9?pid=S&q=cow")
v = t.tool("make_document", {"path": q + "3.docx", "text": "# A\n[View](https://www.amazon.in/s?k=run+cow)"}, r())[0]; assert "not right yet" in v and "only open a search" in v, v
print("ok")
