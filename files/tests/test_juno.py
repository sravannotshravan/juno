"""Juno knows who it is and its own apps: it introduces itself as Juno and not as a model, finds the right page of its guide, and the guide names only buttons that are really there."""
import importlib.machinery, importlib.util, os, re, shutil, sys, tempfile
sys.dont_write_bytecode = True; F = os.path.dirname(os.path.abspath(__file__)) + "/.."; T = tempfile.mkdtemp(); os.environ["QWEN_SELF_DIR"] = T; os.environ["QWEN_CHAT_DIR"] = T + "/c"; shutil.copytree(F + "/qwen-self/guides", T + "/guides")
# Loads one of the programs.
def load(n): l = importlib.machinery.SourceFileLoader(n.replace("-", "_"), f"{F}/bin/{n}"); m = importlib.util.module_from_spec(importlib.util.spec_from_loader(l.name, l)); l.exec_module(m); return m
S, C = load("qwen-self"), load("qwen-chat-link"); S.facts = lambda: "FACTS"; S.problems = lambda *a: "PROBLEMS"
# ---- who it is: always the same two chapters, without the model and the graphics card
for q in ("Introduce yourself", "Brief me about yourself. Who are you? What tools do you have? What features do you have? Everything, list them all.", "who are you?", "What can you do?", "tell my friend about yourself", "what is your name", "list all your features", "hey, what can you do"):
    a = S.ask(q); assert C.ABOUT_SELF.search(q), q; assert "Your name is Juno" in a and "Privacy: private chats" in a and "FACTS" not in a and "RTX" not in a and "Qwen" not in a, q
for q in ("which model are you?", "what are you doing", "what can you do about this error in my code"): assert not S.WHO.search(q) or q.startswith("what can"), q
assert "FACTS" in S.ask("which model are you running?")
assert "FACTS" not in S.ask("where do i switch off the internet for one chat on my phone") and "FACTS" in S.ask("is a phone paired")  # nothing beside the point
p = C.SYSTEM.format(name="Qwen4", today="x", pics="one", more=""); assert p.startswith("You are Juno") and p.index("Juno") < p.index("Qwen4") and "You run as the model" not in p
# ---- where something is: the right chapter is found
for q, w in (("where is the button for private chats in juno", "Privacy"), ("how do I switch off online search in this chat", "Go online"), ("what is in the plus menu of the app", "Screenshot in 5 seconds"), ("where do I pair a phone", "Pair a phone"), ("what does think first do", "slower, better at hard questions"), ("how do I open the sidebar in the juno window", "sidebar"), ("what is at the bottom of the phone app", "three lines"), ("where are the settings for the test bench", "Scoreboard"), ("what does the shell button do", "Shell"), ("how do I edit a message I sent", "Edit and send again"), ("what is on the learned page", "Planned"), ("how do I see the output of a step", "Show output")): assert w in S.ask(q), (q, S.ask(q)[:300])
for q in ("where is the privacy button", "what does juno's shell button do", "what is on the learned page", "what are your features", "explain the test bench"): assert C.ABOUT_SELF.search(q), q
for q in ("juno, open spotify and play a song", "what can you do with this file", "write a mail to Sam", "find a gift for my sister"): assert not C.ABOUT_SELF.search(q), q
# ---- the guide names only what is there
web = open(F + "/juno/app.js", encoding="utf8").read(); phone = "".join(open(f"{F}/phone-app/app/src/main/java/local/qwen/{x}.kt", encoding="utf8").read() for x in ("chat/Screens", "chat/Private", "chat/Models", "chat/Bench", "chat/Look", "mail/Mail"))
both = "Add files|Add a photo|Make or change a picture|Make a video|Leave this mode|Style of the answers|Creative|Balanced|Precise|Think first|Read answers aloud|Send when I stop talking|Ask first|Plan only|Private chat|Delete when I leave|Everything|Save memories|Save lessons|Go online|Files and commands|Desktop|Length of chats|Load when the laptop starts|Get another model|Test bench|Scoreboard|Your own API keys|Add a key|Learned|Planned|Lessons|Answer again|Edit and send again|Rename|Shell"
for n in both.split("|"): assert n in web and n in phone, n
for n in "Screenshot in 5 seconds|Phone access|Pair a phone|Screen control|Show in its folder|New chat|Search chats".split("|"): assert n in web, n
for n in "Files on your laptop|Screenshot of your laptop|Always listen|Open App info|Disconnect this phone|Summarise|Ask about your mail|Unread".split("|"): assert n in phone, n
g = open(F + "/qwen-self/guides/this-setup.md", encoding="utf8").read(); assert all(n in g for n in both.split("|"))
print("ok")
