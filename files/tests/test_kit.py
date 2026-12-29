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
# Stands in for running programs, so that no message is shown, no phone rings, and nothing goes to the real trash.
def sh(*a, **k):  # no message, no ringing phone, and a trash of its own
    if a[:2] == ("/usr/bin/gio", "trash"): assert a[2].startswith(H + "/"), a; os.makedirs(T + "/trash", exist_ok=True); shutil.move(a[2], T + "/trash"); return 0, ""
    raise AssertionError(f"this test must not run {a[:2]}")
K.sh = sh
# Stands in for the user: notes each question, and says no if that is prepared.
def consent(self, r, title, what, detail="", risky=False, words=None):
    if not self.d.get("ask", True) and not risky: return
    asked.append(title)
    if no[0]: raise C.Refused("no")
C.Talk.consent = consent; C.local_models = lambda: [{"id": "m", "name": "M", "photos": True, "room": 9000}]
# What a function complains about, or nothing if it works.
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
# A clock that shows the time the test wants.
class At(real_dt):
    t = None
    # That time.
    @classmethod
    def now(cls, tz=None): return cls.t
import types; Mod = types.SimpleNamespace(datetime=At, timedelta=datetime.timedelta, date=datetime.date)
# When something that repeats is due next.
def nxt(start, rep, at): At.t = At(*at); keep, K.datetime = K.datetime, Mod; v = K.after(real_dt(*start).timestamp(), rep); K.datetime = keep; return real_dt.fromtimestamp(v).strftime("%Y-%m-%d %H:%M")
assert nxt((2026, 12, 25, 8), "weekdays", (2026, 12, 25, 9, 0)) == "2026-12-28 08:00" and nxt((2026, 12, 25, 8), "daily", (2026, 12, 27, 7, 0)) == "2026-12-27 08:00" and nxt((2027, 1, 31, 8), "monthly", (2027, 1, 31, 9, 0)) == "2027-02-28 08:00" and nxt((2026, 12, 31, 8), "monthly", (2026, 12, 31, 9, 0)) == "2027-01-31 08:00" and nxt((2026, 11, 30, 8), "monthly", (2026, 11, 30, 9, 0)) == "2026-12-30 08:00"
# A made-up chat.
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
looks, keep_brain = [], C.brain; C.brain = lambda ms, *a, **k: (looks.append(ms), {"content": "Sure" if len(looks) == 1 else '[{"name": "Better cow", "price": "₹549", "rating": "4.1 out of 5", "ratings": "(1.2K)"}, {"name": "cut'})[1]; text += "\n## My picks\n- **Small cow** 4★ (4 ratings)\n"; t.d["ms"].append({"role": "tool", "_made": True, "content": "saved as ~/Pictures/Screenshots/gone.png. Check"})
for e in ("docx", "pdf"):  # its screenshots are read again one by one, but only once
    v = t.tool("make_document", {"path": f"{q}.{e}", "text": text}, r()); assert "3 pictures, 3 links" in v[0] and ("from memory" in v[0]) == (e == "docx") and "Better cow (4.1★ from 1,200)" in v[0] and "only open" not in v[0] and len(looks) == 3 and "image_url" in str(looks[0])[:400], (e, v[0], len(looks))
C.brain = keep_brain
z = zipfile.ZipFile(q + ".docx"); rel, x = z.read("word/_rels/document.xml.rels").decode(), z.read("word/document.xml").decode(); assert x.count("<w:drawing>") == 3 and x.count("<w:hyperlink ") == x.count("</w:hyperlink>") == 3 and "pid=A&amp;x=1" in rel and "![" not in x and [n for n in z.namelist() if "media" in n] == ["word/media/image1.png", "word/media/image2.png"], (z.namelist(), rel)
import xml.dom.minidom
for n in z.namelist():
    if n.endswith((".xml", ".rels")): xml.dom.minidom.parseString(z.read(n))
subprocess.run(["libreoffice", f"-env:UserInstallation=file://{T}/lo", "--headless", "--convert-to", "pdf", "--outdir", T, q + ".docx"], capture_output=True, timeout=90); assert len(subprocess.run(["pdfimages", "-list", T + "/pics.pdf"], capture_output=True, text=True).stdout.splitlines()) >= 5
v = fails(lambda: t.tool("make_document", {"path": q + "2.docx", "text": "# A\n![](~/Pictures/nothing here.png)"}, r())); assert "nothing here.png" in v and not os.path.exists(q + "2.docx"), v
D = C.Talk.doubts; assert len(D("- **Price:** ₹499 (MRP ₹2,299, 62% off)\n- ₹199 (MRP ₹778, 77% off)\n- ₹341 (MRP ₹769, 45% off)")) == 3 and not D("₹529 (MRP ₹999, 47% off)\n₹401 (MRP ₹999, 60% off)\n₹990 (MRP ₹1,500, 34% off)\n₹849 (MRP ₹1,499, 43% off)\nhttps://www.flipkart.com/x/p/itm9?pid=S&q=cow")
v = t.tool("make_document", {"path": q + "3.docx", "text": "# A\n[View](https://www.amazon.in/s?k=run+cow)"}, r())[0]; assert "not right yet" in v and "only open a search" in v, v
assert C.plain_link("https://www.amazon.in/Highland-Running/dp/B0HNVQZGS4/ref=sr_1_8?dib=abc") == "https://www.amazon.in/dp/B0HNVQZGS4" and C.plain_link("https://user:pw@shop.example/p/itm1?pid=A&lid=B&token=x&q=a+b#top") == "https://shop.example/p/itm1?pid=A&q=a+b" and not C.plain_link("file:///etc/passwd")
t = talk(); t.d["ms"] += [{"role": "tool", "content": 'href="/daisy-cow/p/itm527d3dd94f222?pid=S and https://www.amazon.in/dp/B0HNVQZGS4.'}]; assert t.strange("[a](https://www.amazon.in/dp/B0HNVQZGS4) https://www.flipkart.com/daisy-cow/p/itm527d3dd94f222?pid=S https://www.flipkart.com/") == [] and t.strange("[a](https://www.amazon.in/dp/B0HNWQZGS4)") == ["https://www.amazon.in/dp/B0HNWQZGS4"], t.strange("x")
o = C.Talk.passed_over("## Best deals\n- **BlingNBeats Cow, 20 cm — ₹199**, 4.3★ from 237 ratings\n- **Ritu Cow — ₹401**, 4★ but only 4 ratings\n## All\n- **SCOOBA Bouncy Cattle 35 cm** — ₹549, **4.1★ (1.2K ratings)**\n- **BUNNYBOX Cow** — 3.9★ (2,900 ratings)\n- **BlingNBeats Cow, 20 cm** — 4.3★ (237 ratings)\n"); assert o == ["SCOOBA Bouncy Cattle 35 cm (4.1★ from 1,200)"], o
assert not C.Talk.passed_over("# Trip\n- **Hotel A** 4.5★ (900 ratings)") and C.Talk.passed_over("## Top picks\n| A cow toy | ₹1 | 4★ (4) |\n## Rest\n| Other cow | ₹2 | 4.2★ (167) |") == ["Other cow (4.2★ from 167)"]
# the working file: plan, facts, ticks, and reminders that come from the program and not from the model's memory
t = talk(id="1" * 16); w = lambda **a: t.tool("work_notes", a, r())[0]; assert "empty" in w(do="read") and "Still open: 2, next: - [ ] Read a.txt" in w(do="write", text="# Plan\n- [ ] Read a.txt\n- [ ] Read b.txt") and w(do="add", text="a.txt says 42") and "next: - [ ] Read b.txt" in w(do="done", text="a.txt") and "Every part is ticked" in w(do="done", text="read b.txt") and "No open line" in fails(lambda: w(do="done", text="c")), w(do="read")
assert w(do="read") == "# Plan\n- [x] Read a.txt\n- [x] Read b.txt\n\na.txt says 42" and oct(os.stat(f"{C.CHATS}/{t.d['id']}/work.md").st_mode)[-3:] == "600"
q = r(); say = lambda n, **a: "Automatic note" in t.keep_notes(q, n, a, "text"); assert [say("file_read", path=x) for x in "aabcdef"] == [False, False, False, True, False, False, True] and not say("calculate") and not say("work_notes", do="add") and not say("file_read", path="g")
q = r(); assert "Write the plan" in [talk(id="2" * 16).keep_notes(q, "take_screenshot", {}, "x") for _ in range(3)][-1]
# earlier chats: found by words, private ones only after an OK, and what comes from them stays marked
for i, title, ms in (("a", "Cow plushie", [{"role": "user", "content": "Find a cow plushie"}, {"role": "tool", "content": "secret tool text"}, {"role": "assistant", "content": "The best cow is SCOOBA, 549 rupees"}]), ("b", "My mail about Zed", [{"role": "user", "content": "What does Zed want?"}, {"role": "tool", "content": "mail", "_mail": True}, {"role": "assistant", "content": "Zed wants the plushie money"}]), ("c", "Key", [{"role": "tool", "content": "k", "_priv": True}, {"role": "assistant", "content": "plushie key"}])):
    json.dump({"id": i * 16, "title": title, "updated": 1798470000, "ms": ms, "model": "m", "tools": []}, open(f"{C.CHATS}/{i * 16}.json", "w"))
t = talk(id="1" * 16); v = t.tool("chats_search", {"text": "plushie"}, r())[0]; assert v.startswith("3 earlier") and "SCOOBA" not in v.split("\n")[0] and "Zed" not in v and "money" not in v and v.count("(private chat)") == 2 and "Cow plushie" in v, v
assert "No earlier chat" in t.tool("chats_search", {"text": "secret tool"}, r())[0] and "SCOOBA, 549" in t.tool("chats_search", {"text": "best scooba"}, r())[0]; asked.clear()
v = t.tool("chat_read", {"id": "a" * 16, "find": "best"}, r()); assert "SCOOBA, 549" in v[0] and "secret tool" not in v[0] and not asked and not v[2]
t.d["ask"] = False; v = t.tool("chat_read", {"id": "b" * 16}, r()); assert asked == ["Read an earlier chat"] and v[2] == {"_mail": True}; assert t.tool("chat_read", {"id": "c" * 16}, r())[2] == {"_priv": True}; no[0] = True
try: t.tool("chat_read", {"id": "b" * 16}, r()); raise SystemExit("read a private chat without an OK")
except C.Refused: pass
no[0] = False; asked.clear(); keep_on, C.is_online = C.is_online, lambda m: True; t.tool("chats_search", {"text": "cow"}, r()); t.tool("chat_read", {"id": "a" * 16}, r()); assert asked == ["Search your earlier chats", "Read an earlier chat"]; C.is_online = keep_on
assert "No such chat" in fails(lambda: t.tool("chat_read", {"id": "../../x"}, r()))
z = time.time(); C.OC.up = True; real_call = C.OC.call; C.OC.call = lambda *a: time.sleep(9); assert "Cow plushie" in t.tool("chats_search", {"text": "plushie"}, r())[0] and time.time() - z < 5; C.OC.call = lambda m, p, *a: {"title": "Fix the parser", "time": {"updated": 1798470000000}} if re.fullmatch(r"/api/session/ses_[a-z]+", p) else [{"type": "assistant", "content": [{"type": "text", "text": "Fixed line 9"}, {"type": "tool"}]}, {"type": "user", "text": "Fix it"}] if "/message" in p else [{"id": "ses_abcdefghijkl", "title": "Fix the parser", "time": {"updated": 1798470000000}}]
v = t.tool("chats_search", {"text": "parser"}, r())[0]; assert "ses_abcdefghijkl" in v and "a task in Code" in v; asked.clear(); v = t.tool("chat_read", {"id": "ses_abcdefghijkl"}, r()); assert "User: Fix it\n\nYou: Fixed line 9" in v[0] and asked == ["Read an earlier chat"] and v[2] == {"_priv": True}; C.OC.call, C.OC.up = real_call, False
assert [C.scene(*x) for x in (("web_search", "Searching…"), ("screen_click", ""), ("make_document", "Reading screenshot 1 of 3 again…"), ("chats_search", ""), ("run_command", "$ ls"), ("bash",), ("webfetch",), ("screen_click", "Waiting for your OK…"), ("web_read", "Compacting the chat…"), ("calculate", ""), (None, ""), ("screen_wait", "Scan the code to pay…"), (None, "Loading Qwen. This can take a minute."))] == ["web", "computer", "write", "remember", "code", "code", "web", "wait", "", "", "", "wait", "load"]
assert [C.scene(*x) for x in (("file_find", "Looking for a.txt"), ("file_list", ""), ("make_plot", ""), ("", "Loading Qwen4-35B. This can take a minute."), ("file_read", ""), ("grep",), ("screen_look", "Waiting for your OK…"))] == ["find", "find", "chart", "load", "read", "find", "wait"]  # each kind of work has its own scene
for c_, w_ in (("echo hi > a.txt", "write"), ("cat <<E >> ~/notes.md", "write"), ("ls | tee list.txt", "write"), ("sed -i s/a/b/ x", "write"), ("ls 2>/dev/null", "code"), ("make 2>&1", "code"), ("ls > /dev/null", "code"), ("python3 -c 'print(1)'", "code"), ("test 3 -gt 2 && echo ok", "code")): assert C.scene("run_command", "$ " + c_) == w_ == C.scene("bash", "$ " + c_), c_  # a command that writes a file shows writing
# before it types, it looks whether there is a field: a no is checked twice, anything unclear lets it go on
b = __import__("io").BytesIO(); Image.new("RGB", (400, 200), "white").save(b, "JPEG"); import base64; hand = C.HAND; H_ = type("H_", (), {"tell": lambda *a: None, "__call__": lambda self, **k: self.g}); C.HAND = H_(); H_.g = {"image": base64.b64encode(b.getvalue()).decode(), "box": [200, 350, 800, 650], "windows": [{"app": "Microsoft Edge", "title": "x", "front": True}]}
# Whether a place counts as no field, with these answers from the model.
def says(*l): l = list(l); C.brain = lambda *a, **k: {"content": l.pop(0)}; return t.not_a_field(500, 500)
assert not says("Yes") and says("No", "[]") and not says("No.", "[[100, 480, 900, 520]]") and says("no", "[[100, 80, 900, 120]]") and not says("No", "I can't tell") and not says("")
t = talk(tools=["screen"]); q = {**r(), "screen": True, "hand": False}; assert "select the whole page" in fails(lambda: t.screen("screen_key", {"keys": "ctrl+a"}, q)); q["spot"] = (500, 500); C.brain = lambda ms, *a, **k: {"content": "No" if "red lines" in str(ms)[-900:] else "[]"}; assert "select the whole page" in fails(lambda: t.screen("screen_key", {"keys": "Ctrl + A"}, q)); C.brain, C.HAND = keep_brain, hand
# an address with a house number: nothing of what the user gave may get lost, and a complaint is believed
AD = "Meena\n7/24\nGreen Park Colony\nUdaipur, Rajasthan 313001\nIndia\nPhone number: \u202a9000012345\u202c\n\nthis is the address. place an order through upi. make it a gift"
assert C.details(AD) == ["Meena", "7/24", "Green Park Colony", "Udaipur", "Rajasthan 313001", "India", "9000012345"] and C.details("7/24 is the house number") == ["7/24"] and C.details("the flat number is 7") == ["7"] and not C.details("deliver it by 2 Jan for ₹500") and not C.details("add a gift box") and not C.details("Compare 3 cows")
t = talk(id="3" * 16, tools=["screen"]); ms = t.d["ms"]; ms[:] = [{"role": "user", "content": AD}, {"role": "tool", "_ok": True, "_shot": "x", "content": "Opened a page"}]; assert t.untyped() == []
ms.append({"role": "tool", "_ok": True, "_shot": "x", "content": "Did all 4 steps: Typed “Meena Rao”; Typed “90000 12345”; Typed “313001”; Typed “Green Park Colony”; Typed “Udaipur”."}); assert t.untyped() == ["7/24", "Rajasthan", "India"], t.untyped()
v = t.tip("you messed up the address"); assert "Believe them" in v and "7/24" in v; v = t.tip("7/24 is the house number"); assert "7/24" in v and "Believe" not in v and "7/24" not in t.tip("and add a gift box").split("Not typed")[0]
q = {**r(), "screen": True, "hand": True}; hand, C.HAND = C.HAND, H_(); H_.g = {"image": base64.b64encode(b.getvalue()).decode(), "windows": [{"app": "Microsoft Edge", "title": "Checkout", "front": True}], "screens": 1, "box": [0, 0, 1000, 1000]}; spot = C.Talk.locate, C.Talk.right_spot, C.Talk.unsure; C.Talk.locate = lambda *a: (500, 500); C.Talk.right_spot = lambda *a: ""; C.Talk.unsure = lambda *a: 0; keep_, C.Talk.keep = C.Talk.keep, lambda *a: "p"; C.Talk.bill = lambda *a: None
click = lambda g: t.screen("screen_click", {"target": g}, q); ms.append({"role": "assistant", "content": "", "tool_calls": []}); v = fails(lambda: click("Use this address button")); assert "never typed: 7/24" in v, v; assert "Clicked" in click("Use this address button")[0]  # once: it may stand there because the user typed it
ms.append({"role": "tool", "_ok": True, "content": "Clicked into the house field and typed “7/24, Green Park Colony”."}); assert t.untyped() == ["Rajasthan", "India"] and "Clicked" in click("Save address button")[0]
# before it pays or says that it is done, it goes through every message; a new message only cancels a step that it changes
ms += [{"role": "user", "content": "add a gift box"}, {"role": "user", "content": "from field should have my name"}]; v = t.wishes(q); assert "2. add a gift box" in v and "3. from field" in v and "7/24" in v and t.wishes(q) == ""
st = lambda x: t.at_once({"steer": [{"content": x}]}); assert [st(x) for x in ("and add a gift box", "make it blue as well", "no, the other one", "7/24 is the house number", "you forgot the name", "stop")] == [False, False, True, True, True, True]
C.Talk.locate, C.Talk.right_spot, C.Talk.unsure = spot; C.Talk.keep = keep_; C.HAND = hand
t = talk(id="1" * 16); v = t.tool("chats_search", {"text": "Dumbledore cow plushie wizard"}, r())[0]; assert "No chat has “dumbledore”, “wizard”: perhaps misheard" in v and v.split("\n")[1].endswith("Cow plushie"), v; assert "No earlier chat" in t.tool("chats_search", {"text": "zebra violin"}, r())[0]
assert "Cow plushie" in t.tool("chats_search", {"text": "what did we find about the cow"}, r())[0]
# choosing how to pay is looked at once and asks nothing if it is harmless; paying is something else
P = C.PICK.search; assert all(P(x) for x in ("Change payment link", "Scan and Pay with UPI radio button", "Use this payment method button", "the payment options link", 'the radio button next to "Scan and Pay with UPI"', "Pay by card option", "Proceed to buy button")) and not any(P(x) for x in ("Pay with UPI button", "Pay ₹584", "Place your order", "Confirm payment button", "Pay now", "Make payment button"))
C.HAND = H_(); C.brain = lambda *a, **k: {"content": "TEXT: Paying with card 1001\nEFFECT: opens the list of ways to pay | HARMLESS"}; t = talk(tools=["screen"]); assert t.unsure(r(), "Click it", 5, 5, True) == 0 and t.unsure(r(), "Click it", 5, 5) == 2; C.brain = lambda *a, **k: {"content": "TEXT: Total 584\nEFFECT: pays 584 | FINAL"}; assert t.unsure(r(), "Click it", 5, 5, True) == 2; C.brain, C.HAND = keep_brain, hand
# waiting for a payment: it says what to do, an unclear look doesn't end it, and it ends when it is there
C.HAND = H_(); seen = [C.Talk.screen, C.Talk.keep, C.Talk.open_now, C.Talk.which]; C.Talk.screen = C.Talk.open_now = C.Talk.which = lambda *a: ""; C.Talk.keep = lambda *a: "p"; l = [RuntimeError("Qwen did not finish its answer"), "No", "Yes"]
# Stands in for the model with prepared answers or errors.
def brain(*a, **k):
    x = l.pop(0)
    if isinstance(x, Exception): raise x
    return {"content": x}
C.brain = brain; t = talk(tools=["screen"]); t.run = q = {**r(), "hand": True, "think": "", "text": ""}; z = time.time(); assert "Say in tell" in fails(lambda: t.wait_for({"until": "the payment is confirmed"}, q)); v = t.wait_for({"until": "the payment is confirmed", "tell": "Scan the code to pay ₹584", "seconds": 30}, q); assert "it is there now" in v[0] and not l and t.d["ms"][-1] == {"role": "note", "content": "Scan the code to pay ₹584"}, v
C.Talk.screen, C.Talk.keep, C.Talk.open_now, C.Talk.which = seen; C.brain, C.HAND = keep_brain, hand
# a document is shown while it is written: the text grows, and a harmless message doesn't throw it away
assert [C.half(x, "text") for x in ('{"path":"a.docx","text":"Hi\\nyou', '{"text":"a \\', '{"text":"a\\u20', '{"text":"said \\"no\\" to', '{"path":"x', '{"text":"done"}')] == ["Hi\nyou", "a ", "a", 'said "no" to', "", "done"] and C.half('{"path":"~/Tea.docx","te', "path") == "~/Tea.docx"
t = talk(id="4" * 16, ms=[]); steps = []; ends = [False]
# Stands in for a model that writes a note bit by bit, to see that the text is shown as it grows.
def brain(ms, on_text, on_think, on_call, **k):
    if ends[0]: return {"content": "Done."}
    ends[0] = True; on_text("I write it."); full = json.dumps({"path": "~/Documents/Tea.txt", "text": "Tea is good. " * 40})
    for i in range(20, len(full), 60):
        on_call("file_write", full[:i]); time.sleep(.05)
        if i == 200: t.run["steer"].append({"role": "user", "content": "and add a picture", "_steer": True})
        steps.append(next((x for x in t.items() if x["k"] == "tool" and x.get("state") == "run"), None))
    return {"content": "I write it.", "tool_calls": [{"id": "z", "type": "function", "function": {"name": "file_write", "arguments": full}}]}
C.brain = brain; t.say("write about tea", ""); z = time.time()
while t.run and time.time() - z < 20: time.sleep(.05)
g = [x for x in steps if x]; assert g and g[-1]["scene"] == "write" and "Tea.txt" in g[-1]["title"] and len(g[0].get("live", "")) < len(g[-1]["live"]) and "Tea is good" in g[-1]["live"] and os.path.exists(H + "/Documents/Tea.txt"), (steps[:2], [m.get("content") for m in t.d["ms"]])
C.brain = keep_brain
# by meaning: private chats never get into it, only changed chats are read again, a deleted one is forgotten, no text is kept
F_ = C.FIND; import contextlib, array; read = []; fake = lambda l: [array.array("f", (1, 0) if re.search("cow|animal", x) else (0, 1)) for x in l]
# Stands in for the small model that search by meaning uses.
@contextlib.contextmanager
def reader(): yield lambda l: (read.append(list(l)), fake(l))[1]
keep_f = F_.ready, F_.reader; F_.ready, F_.reader = lambda: True, reader; idx = T + "/find.idx"
v = t.tool("chats_search", {"text": "stuffed animal"}, r())[0]; assert "Cow plushie" in v and v.startswith("1 earlier chat,"), v; every = " ".join(sum(read, [])); assert "SCOOBA" in every and "Zed" not in every and "plushie key" not in every and "secret tool" not in every
raw = open(idx, "rb").read(); assert b"SCOOBA" not in raw and oct(os.stat(idx).st_mode)[-3:] == "600" and "b" * 16 not in str(F_.load(idx).keys()); n = len(read); t.tool("chats_search", {"text": "animal"}, r()); assert len(read) == n + 1  # only the question
F_.forget(idx, "a" * 16); assert "a" * 16 not in F_.load(idx); F_.ready = lambda: (_ for _ in ()).throw(OSError("broken")); assert "Cow plushie" in t.tool("chats_search", {"text": "plushie"}, r())[0]; F_.ready, F_.reader = keep_f
s_, l_ = F_.rank({"a": "cow plushie amazon", "b": "amazon order", "c": "amazon"}, ["cow", "amazon", "wizard"]); assert l_ == ["wizard"] and s_["a"] == 1 and s_["b"] < .5 and "c" in s_ and F_.words("what did we find about the cow plushie?") == ["cow", "plushie"] and F_.words("what is it") == ["what", "is", "it"]
# waiting is never a command: it is done here, and only what comes after it is run, with its checks
w_ = lambda c: (m := C.WAITS.match(c)) and (m[1], m[2], c[m.end():]); assert w_("sleep 5") == ("5", "", "") and w_(" sleep 0.5s ") == ("0.5", "s", "") and w_("sleep 2m && echo done") == ("2", "m", "") and w_("sleep 5; ls -la") == ("5", "", "ls -la") and w_("python3 -c 'import time; time.sleep(3)'") == ("3", "", "") and w_("sleep 5 && rm -rf x") == ("5", "", "rm -rf x") and w_("sleep 1; echo $(rm x)")[2] == "echo $(rm x)" and not w_("ls; sleep 5") and not w_("sleepy 5") and not w_("sleep 5 | cat")
t = talk(); real_p, ran_ = C.subprocess.Popen, []; C.subprocess.Popen = lambda *a, **k: (ran_.append(a[0]), real_p(*a, **k))[1]; z = time.time(); q = r(); v = t.tool("run_command", {"command": "sleep 0.6 && echo done"}, q); assert v[0] == "Waited 1 s." and .5 < time.time() - z < 2 and not ran_ and C.scene("run_command", q["doing"]) == "wait"
v = t.tool("run_command", {"command": "sleep 0.3; echo hello"}, q); assert "Waited" in v[0] and not ran_; v = t.tool("run_command", {"command": "sleep 0.2; ls /"}, q); assert "Exit code 0" in v[0] and ran_[-1][-1] == "ls /"; q["stop"] = True; z = time.time()
try: t.tool("run_command", {"command": "sleep 30"}, q); raise SystemExit("did not stop")
except C.Stopped: assert time.time() - z < 1
asked.clear(); no[0] = True
try: t.tool("run_command", {"command": "sleep 0.1 && rm -rf " + F}, r()); raise SystemExit("deleted without an OK")
except C.Refused: assert asked and os.path.isdir(F)
no[0] = False; C.subprocess.Popen = real_p
o_ = queue.Queue() if "queue" in globals() else __import__("queue").Queue(); C.op_crash({"text": "Juno 9, main\nboom"}, "x", o_); C.op_crash({"text": "again"}, "x", o_); f_ = T + "/phone-crashes.log"; assert "boom" in open(f_).read() and "again" in open(f_).read() and oct(os.stat(f_).st_mode)[-3:] == "600"
# which animation goes with a step
for n_, d_, w_ in (("mail_search", "Searching your mail", "mail"), ("mail_read", "Reading an email", "mail"), ("mail_draft", "Writing a reply", "draft"), ("schedule", "Planning", "clock"), ("picture_make", "Making your picture…", "paint"), ("", "Making your picture…", "paint"), ("", "Changing your picture…", "repaint"), ("", "Making your video. About 2 minutes…", "film"), ("picture_video", "Finishing…", "film"), ("picture_make", "Waiting for your OK…", "wait"), ("picture_make", "Starting the image generator…", "wait"), ("picture_make", "Waiting for the graphics card. The other model unloads first…", "wait"), ("edit", "", "write"), ("file_write", "", "write"), ("web_read", "", "web"), ("screen_click", "", "computer")): assert C.scene(n_, d_) == w_, (n_, d_, C.scene(n_, d_))
# how far a picture is comes from the image generator, only for those who want to know, and an older helper says nothing
P_ = C.PIC if hasattr(C.PIC, "tells") else __import__("importlib.util").util.module_from_spec(__import__("importlib.util").util.spec_from_loader("pic", l_ := __import__("importlib.machinery").machinery.SourceFileLoader("pic", os.path.dirname(os.path.abspath(__file__)) + "/../bin/qwen-picture")))
if P_ is not C.PIC: l_.exec_module(P_)
# Has a made-up picture made and collects what is said on the way.
def made_(card_, say_):
    n__ = [0]
    # Stands in for ComfyUI: done after a few looks.
    def comfy_(path, body=None, raw=False):
        if path == "/prompt": return {"prompt_id": "j"}
        if path == "/laptop/card": return card_(n__[0])
        n__[0] += 1; return {"j": {"status": {"status_str": "success"}, "outputs": {}}} if n__[0] > 4 else {}
    P_.comfy = comfy_; P_.time = type("t", (), {"time": staticmethod(time.time), "sleep": staticmethod(lambda x: None)}); P_.run({}, "Making your picture…", lambda: False, say_)
g_ = []; made_(lambda k: {"turn": "used", "far": k / 4}, lambda t, far=None: g_.append(far)); assert g_ == sorted(g_) and .02 <= g_[0] < .3 and .9 < g_[-1] <= .97, g_
g_ = []; made_(lambda k: {"turn": "used"}, lambda t, far=None: g_.append(far)); assert set(g_) == {None}; made_(lambda k: {"turn": "used", "far": .5}, lambda t: g_.append(t)); assert g_[-1] == "Making your picture…"
# searching with SearXNG on this laptop: the right words go there and nowhere else, and it never turns to another service by itself
import http.server as hs_, urllib.parse as up_
QM = C.mail if hasattr(C.mail, "searx") else __import__("importlib.util").util.module_from_spec(__import__("importlib.util").util.spec_from_loader("qmail", lq_ := __import__("importlib.machinery").machinery.SourceFileLoader("qmail", os.path.dirname(os.path.abspath(__file__)) + "/../bin/qwen-mail")))
if QM is not C.mail: lq_.exec_module(QM)
asked_, reply_ = [], [{}]
# Stands in for SearXNG and notes what it is asked.
class Sx(hs_.BaseHTTPRequestHandler):
    # Keeps the web server from writing a line for every request.
    def log_message(s, *a): pass
    # Gives the prepared answer.
    def do_GET(s): asked_.append(dict(up_.parse_qsl(up_.urlsplit(s.path).query))); b = json.dumps(reply_[0]).encode(); s.send_response(200); s.send_header("Content-Length", str(len(b))); s.end_headers(); s.wfile.write(b)
sv_ = hs_.ThreadingHTTPServer(("127.0.0.1", 0), Sx); __import__("threading").Thread(target=sv_.serve_forever, daemon=True).start(); QM.SEARCH = f"http://127.0.0.1:{sv_.server_port}"; QM.accounts = lambda: []; other_ = []; QM.exa = lambda *a, **k: other_.append(a) or ""
reply_[0] = {"answers": [{"answer": "42 km"}], "unresponsive_engines": [], "results": [{"title": "A\nhill", "url": "https://a.test/x", "content": "Text  one", "publishedDate": "2026-12-01T00:00:00"}, {"title": "bad", "url": "javascript:x", "content": ""}] + [{"title": f"T{i}", "url": f"https://b.test/{i}", "content": "c"} for i in range(20)]}
t_ = QM.t_web("tea in the hills & more", (), always=True); assert t_.startswith(QM.WEB_HEAD) and asked_ == [{"q": "tea in the hills & more", "format": "json"}] and "Short answer: 42 km" in t_ and "Title: A hill\nURL: https://a.test/x\nPublished: 2026-12-01\nText one" in t_ and "javascript" not in t_ and t_.count("URL: ") == 8, t_
assert "a.test" in QM.web_step("tea", t_) and "SearXNG" in QM.searcher(); reply_[0] = {"results": [], "unresponsive_engines": [["x", "CAPTCHA"]]}; assert "refuse" in fails(QM.t_web, "tea", (), True); reply_[0] = {"results": [], "unresponsive_engines": []}; assert "Nothing found" in QM.t_web("tea", (), True)
n_ = len(asked_); assert "email address" in fails(QM.t_web, "who is someone@example.com", (), True) and len(asked_) == n_  # what is private is stopped before it gets there
sv_.shutdown(); sv_.server_close(); assert "does not answer" in fails(QM.t_web, "tea", (), True) and not other_; QM.SEARCH = ""; QM.t_web("tea", (), True); assert other_ and "Exa" in QM.searcher()  # without it, everything is as before
print("ok")
