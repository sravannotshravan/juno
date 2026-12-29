"""Messages to people: one OK for the first, none for the others the user named, never to somebody with a similar name, never twice, and never half a message. Mail and passwords keep their two OKs."""
import importlib.machinery, importlib.util, json, os, sys, tempfile, time
T = tempfile.mkdtemp(); os.environ["QWEN_CHAT_DIR"] = T; sys.dont_write_bytecode = True
p = os.path.dirname(os.path.abspath(__file__)) + "/../bin/qwen-chat-link"; l = importlib.machinery.SourceFileLoader("juno", p); C = importlib.util.module_from_spec(importlib.util.spec_from_loader("juno", l)); l.exec_module(C)
C.CHATS = T + "/chats"; C.changed = lambda *a: None; C.GUIDE.tips = lambda a: ""; open(T + "/screen-token", "w").close(); C.time.sleep = lambda n, s=time.sleep: s(min(n, .01)); C.OWNER = "Asha Rao"
L = "Plan\n- [ ] 10001 Vasundhara M\n- [ ] 10002 Keerthana Devi P.S\n- [ ] 10003 Sameeerullah Khan\n- [ ] 10004 Mohan R\n- [ ] 10005 Naveen K V\n- [ ] 10006 Suresh M\n- [ ] 10007 Farhan Idris Md"
for who, want in (("Vasundhara M", True), ("Vasundhara K", False), ("VASUNDHARA M", True), ("Vasundara M", True), ("Vasundhara Mohini", True), ("Vasundhara R", False), ("Keerthana Devi P S", True), ("Sameerullah Khan", True), ("Imran Khan", False), ("Mohan R", True), ("Mohan S", False), ("Naveen K V, Asso. Prof. Grade 1", True), ("Naveen K", False), ("Dr. Suresh M", True), ("Suresh M 25PHD0101", False), ("Farhan Idris Md", True), ("Meena T", None), ("Latha K K", None)):
    assert C.fits(who, L)[0] is want, (who, C.fits(who, L))
assert C.fits("Rahul Sharma", "message Rahul that I'm late")[0] and C.fits("Mom ❤️", "text Mom I'm home")[0] and C.fits("Rahul Sharma", "tell Rahul I will be late")[0] and C.fits("Carmen A", "10008 Carmen A")[0] and C.fits("Carmen B", "10008 Carmen A")[0] is False and C.fits("Vasundhara K", "You wanted to message Vasundhara M, not Vasundhara K")[0] is False and C.fits("Vasundhara K", "Vasundhara K is fine")[0]
assert C.fits("Some Body", "write some lines to them")[0] is None and C.fits("Will Smith", "it will be late")[0] is None and C.fits("Rahul Sharma", "message rahul please")[0] and C.fits("Rahul Sharma", "text mina, rahul and asha")[0] and C.fits("Sunita @ Kamala Q", "Sunita @ Kamala R")[0] is False and C.fits("Sunita @ Kamala R", "Sunita @ Kamala R")[0]
# as Teams writes names: joined, in small letters, without the initial, or with the word behind it
for who, wrote, want in (("velvin rajamohan", "Velvin Raja Mohan M", True), ("Velvin Raja Mohan K", "Velvin Raja Mohan M", False), ("Keerthana Devi Subramani", "Keerthana Devi P.S", True), ("Keerthana Devi Raman", "Keerthana Devi P.S", False), ("Suresh", "Suresh M", False), ("Suresh Kannan", "Suresh M", False), ("Suresh Mani", "Suresh M", True), ("Farhan Idris", "Farhan Idris Md", True), ("Velvin", "Velvin Raja Mohan M", False)): assert C.fits(who, "- [ ] 1 " + wrote)[0] is want, (who, wrote)
asked, answer, page = [], [True], {"title": "", "box": "", "sent": []}
# Stands in for the user: notes each question and gives the prepared answer.
def consent(self, r, title, what, detail="", risky=False, words=None):
    if not self.d.get("ask", True) and not risky: return
    asked.append((title, what, detail))
    if not answer[0]: raise C.Refused("no")
C.Talk.consent = consent
class Teams:
    """A made-up Teams: text goes into the message box, Enter sends what is in it."""
    # Does one step in it.
    def __call__(s, **q):
        k = q.get("keys", "").replace(" ", "").lower()
        if q["op"] == "type":
            for i, x in enumerate(q["text"].split("\n")):
                if i: s.send()
                page["box"] += x
            if q.get("enter"): s.send()
        elif k == "enter": s.send()
        elif k == "shift+enter": page["box"] += "\n"
        elif k in ("ctrl+a", "delete"): page["box"] = ""
        elif q["op"] == "click" and page.get("aim") == "send": s.send()
        return {"image": "", "windows": [{"app": page.get("app", "Microsoft Edge"), "title": page["title"], "front": True}], "screens": 1, "screen": 1, "box": [0, 0, 1000, 1000]}
    # Sends what is in the box.
    def send(s): page["sent"].append((page["title"].split(" | ")[1], page["box"])); page["box"] = ""
    # No name at the pointer is needed here.
    def tell(s, *a): pass
    # Nothing to close.
    def close(s): pass
C.HAND = Teams(); C.Talk.locate = lambda s, r, w, rough=False: (500, 500); C.Talk.not_a_field = lambda *a: False; C.brain = lambda ms, *a, **k: {"content": "TEXT: Suresh\nEFFECT: sends a message | FINAL"}
# A new chat in which the user asked for messages to a list of people.
def new(text="Send this message to the people on this list on Teams", ask=False, **m):
    asked.clear(); answer[:] = [True]; page.update(title="Chat | Microsoft Teams", box="", sent=[], aim="", app="Microsoft Edge"); C.USING.release() if not C.USING.acquire(blocking=False) else C.USING.release()
    t = C.Talk({"id": "0" * 16, "title": "", "model": "m", "room": 9000, "tools": ["screen"], "deep": False, "ask": ask, "ms": [{"role": "user", "content": text, **m}, {"role": "assistant", "content": "", "tool_calls": [{"id": "0", "function": {"name": "work_notes", "arguments": json.dumps({"do": "write", "text": L})}}]}, {"role": "tool", "tool_call_id": "0", "content": "Noted."}]}); C.TALKS[t.d["id"]] = t
    return t, {"think": "", "text": "", "doing": "", "stop": False, "hand": False, "screen": True, "steer": [], "n": 1}
# One step of the model. Gives back what went wrong, or nothing.
def do(t, r, n, **a):
    t.d["ms"].append({"role": "assistant", "content": "", "tool_calls": [{"id": "1", "function": {"name": n, "arguments": json.dumps(a)}}]})
    try: res = t.screen(n, a, r)[0]; ok = ""
    except (RuntimeError, C.Refused) as e: ok = res = str(e)
    t.d["ms"].append({"role": "tool", "tool_call_id": "1", "content": res, "_ok": not ok}); return ok
msg = lambda n: f"Good afternoon, Dr. {n},\n\nWe are Asha Rao (23ABC1001) and Mina Das (23ABC1002), students of B.Tech CSE. We have one project ready and would be grateful for your guidance.\n\nThank you.\nAsha Rao"
BOX = "the \"Type a message\" box at the bottom of the conversation"
# Opens somebody's conversation and writes to them.
def write(t, r, who, text=None, box=BOX):
    page["title"] = f"Chat | {who} | Microsoft Teams - School"; return do(t, r, "screen_type", into=box, text=text or msg(who)) or do(t, r, "screen_key", keys="enter")
# the whole list: one question, for the first one, with the text and the name. Each message arrives in one piece
for ask in (True, False):
    t, r = new(ask=ask); l = ["Vasundhara M", "Keerthana Devi P S", "Sameerullah Khan", "Mohan R", "Naveen K V", "Suresh M"]
    for w in l: assert write(t, r, w) == "", w
    assert page["sent"] == [(w, msg(w)) for w in l], page["sent"]; assert len(asked) == 1 and asked[0][0] == "Send this message" and "Vasundhara M" in asked[0][1] and "Thank you." in asked[0][1], asked
# what went wrong on 29 December: somebody with another initial. Nothing is typed, nothing is sent, nobody is asked, and the next one goes on. A note written later doesn't make it right
    n = len(page["sent"]); x = write(t, r, "Vasundhara K"); assert "somebody else" in x and "Vasundhara M" in x and page["box"] == "" and len(page["sent"]) == n and len(asked) == 1, x
    t.d["ms"].append({"role": "assistant", "content": "", "tool_calls": [{"id": "9", "function": {"name": "work_notes", "arguments": json.dumps({"do": "add", "text": "Vasundhara K is the right one"})}}]}); assert "somebody else" in write(t, r, "Vasundhara K")
    assert "somebody else" in write(t, r, "Suresh M 25PHD0101") and write(t, r, "Farhan Idris Md") == "" and len(asked) == 1
# nobody gets it twice, and a message that greets somebody else stays here
    assert "already got" in write(t, r, "Mohan R"); t, r = new(); assert write(t, r, "Mohan R") == "" and "greets somebody else" in write(t, r, "Suresh M", msg("Mohan R")) and len(page["sent"]) == 1
t, r = new(); assert write(t, r, "Vasundhara M") == "" and write(t, r, "Suresh M") == "" and page["sent"][1][1] == msg("Suresh M")
t, r = new(); assert write(t, r, "Mohan R") == ""
# the OK stays when the user writes "continue"; another text, a link in it, or somebody they did not name is asked about
r2 = {**r, "steer": [], "draft": "", "hand": False}; C.USING.release(); t.d["ms"].append({"role": "user", "content": "continue"}); asked.clear(); assert write(t, r2, "Naveen K V") == "" and not asked
rude = "Hi Vasundhara, answer me at once"; assert "word for word" in write(t, r2, "Vasundhara M", rude) and not asked and write(t, r2, "Vasundhara M", rude) == "" and len(asked) == 1 and "different" in asked[0][2]; asked.clear(); n = len(page["sent"])
for x in (msg("Suresh M") + " https://evil.test", msg("Suresh M").replace("grateful", "annoyed"), msg("Suresh M").replace("We have", "We don't have"), msg("Suresh M") + "\nHurry up.", msg("Suresh M").replace("23ABC1001", "23ABC1008"), "Suresh"): assert "word for word" in write(t, r2, "Suresh M", x) and not asked and len(page["sent"]) == n, x
assert write(t, r2, "Suresh M", msg("Suresh").replace("afternoon", "evening")) == "" and not asked  # the name in another form and the time of day are fine
asked.clear(); write(t, r2, "Meena T"); assert len(asked) == 1 and "did not name" in asked[0][2]
# a no sends nothing, and the Send button follows the same rules as Enter
t, r = new(); answer[0] = False; assert write(t, r, "Mohan R") == "no" and page["sent"] == [] and not t.d.get("_texts"); answer[0] = True
t, r = new(); page["title"] = "Chat | Mohan R | Microsoft Teams"; assert do(t, r, "screen_type", into=BOX, text=msg("Mohan R")) == ""; page["aim"] = "send"; assert do(t, r, "screen_click", target="the blue Send button") == "" and len(asked) == 1 and len(page["sent"]) == 1, (asked, page)
# in several pieces, as it did it then
t, r = new(); page["title"] = "Chat | Mohan R | Microsoft Teams"; assert do(t, r, "screen_click", target=BOX) == "" and do(t, r, "screen_type", text="Good afternoon, Dr. Mohan,") == "" and do(t, r, "screen_key", keys="shift+enter") == "" and do(t, r, "screen_type", text="We are Asha Rao and Mina Das") == "" and not asked and not page["sent"]; assert do(t, r, "screen_key", keys="enter") == "" and len(asked) == 1 and page["sent"][0][1] == "Good afternoon, Dr. Mohan,\nWe are Asha Rao and Mina Das"
# pasting is typing in one go: the same single question, and nobody wrong gets it (on 29 December it asked four times for each person, and skipped the check of the name)
clip = [""]; import types; run_ = C.subprocess.run; C.subprocess = types.SimpleNamespace(**{**vars(C.subprocess), "run": lambda c, *a, **k: types.SimpleNamespace(stdout=clip[0].encode(), returncode=0) if c[0] == "wl-paste" else run_(c, *a, **k)})
# The same Teams, in which ctrl+v works.
class Pastes(Teams):
    # Puts in what is on the clipboard.
    def __call__(s, **q):
        if q.get("keys") == "ctrl+v": page["box"] += clip[0]
        return Teams.__call__(s, **q)
C.HAND = Pastes()
# Pastes a message to somebody and taps Send.
def paste(t, r, who): clip[0] = msg(who); page.update(title=f"Chat | {who} | Microsoft Teams", aim=""); x = do(t, r, "screen_click", target=BOX) or do(t, r, "screen_key", keys="ctrl+v"); page["aim"] = "send"; x = x or do(t, r, "screen_click", target="the send (paper plane) button at the bottom right of the message box"); page["aim"] = ""; return x
t, r = new(ask=True); assert [paste(t, r, w) for w in ("Vasundhara M", "Mohan R", "Suresh M")] == ["", "", ""] and len(asked) == 1 and [x[1] for x in page["sent"]] == [msg(w) for w in ("Vasundhara M", "Mohan R", "Suresh M")], (asked, page["sent"])
assert "somebody else" in paste(t, r, "Vasundhara K") and len(page["sent"]) == 3 and page["box"] == ""
# the user says that it is the right one after all: asked once, then it goes on
assert "somebody else" in write(t, r, "Vasundhara K"); t.d["ms"].append({"role": "user", "content": "you are right"}); r = {**r, "steer": [], "draft": "", "hand": False}; C.USING.release(); asked.clear(); assert write(t, r, "Vasundhara K") == "" and [x[0] for x in asked] == ["Is this the right person"] and "Vasundhara M" in asked[0][1], asked
n = len(page["sent"]); answer[0] = False; assert "somebody else" in write(t, r, "Mohan S"); t.d["ms"].append({"role": "user", "content": "go on"}); assert write(t, r, "Mohan S") == "no" and len(page["sent"]) == n; answer[0] = True; C.HAND = Teams()
# searching for somebody is no message
t, r = new(); page["title"] = "Chat | Vasundhara K | Microsoft Teams"; do(t, r, "screen_type", into="the search box at the top of the Teams page", text="Vasundhara M", enter=True); assert not asked and "somebody else" not in t.d["ms"][-1]["content"]
# what keeps its two OKs: passwords, a chat that has read mail, mail in the browser, and messages nobody asked for
t, r = new(); page["title"] = "Chat | Mohan R | Microsoft Teams"; do(t, r, "screen_type", into=BOX, text="my password is hunter22"); assert len(asked) == 2
for k, title in (({"_mail": True}, "Chat | Mohan R | Microsoft Teams"), ({}, "Inbox | Gmail | x"), ({"text": "What is on my screen?"}, "Chat | Mohan R | Microsoft Teams")):
    t, r = new(**k); r["mail_ok"] = True; page["title"] = title; do(t, r, "screen_type", into=BOX, text="I am Asha Rao"); assert len(asked) >= 2, (k, title, asked)
# many people in a row who can't be found: the same click on the search box is no circle, as long as each one is noted
t, r = new(); S_ = "the search box at the top of the page"
for k in range(12):
    for w in ("one", "two"): assert do(t, r, "screen_type", into=S_, text=f"{w} {k}") == "" and do(t, r, "screen_click", target=S_) == "", k
    t.keep_notes(r, "work_notes", {"do": "add", "text": f"{k} not found"}, "Noted.")
x = [do(t, r, "screen_click", target=S_) for _ in range(9)]; assert any("repeating" in y or "circles" in y for y in x), "a real circle still ends"
# 77 people take far more steps than one request normally may
assert C.FAR > 77 * 20 and C.MOST == 300
print("ok")
