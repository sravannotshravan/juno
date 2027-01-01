"""Settings of a chat by words: to less at once when asked, as a card when only hinted at, and back to more only with a fingerprint or the passphrase. Also compacting on request, and what the user customised."""
import importlib.machinery, importlib.util, os, queue, sys, tempfile, threading, time
sys.dont_write_bytecode = True; T = tempfile.mkdtemp(); os.environ["QWEN_CHAT_DIR"] = T; os.environ["JUNO_HIDDEN"] = T + "/ram"; os.environ["JUNO_EXTRAS"] = T + "/x"
import atexit, shutil; atexit.register(shutil.rmtree, T, True)
p = os.path.dirname(os.path.abspath(__file__)) + "/../bin/qwen-chat-link"; l = importlib.machinery.SourceFileLoader("juno", p); C = importlib.util.module_from_spec(importlib.util.spec_from_loader("juno", l)); l.exec_module(C)
C.CHATS = T + "/chats"; os.makedirs(C.CHATS); M = [{"id": "q", "name": "Qwen4-35B-A3B", "photos": True, "room": 98304}, {"id": "a", "name": "Ajax 9B", "photos": True, "room": 24000}]; C.local_models = lambda: M; C.online_models = lambda: []; C.model = lambda i: next(m for m in M if m["id"] == i)
i = "0" * 16; t = C.Talk({"id": i, "created": 1, "updated": 1, "ms": [], "model": "q", "room": 98304, "tools": list(C.TOOLS), "title": "t", "deep": True, "ask": True}); C.TALKS[i] = t
# Sends a request of an app, and gives back its answer.
def ask(op, dev="d", **q): o = queue.Queue(); C.OPS[op](q, dev, o); return o.get()
# Runs something that has to be refused, and gives back the reason.
def no(f, *a, **q):
    try: f(*a, **q)
    except RuntimeError as e: return str(e)
    raise SystemExit("allowed")
def say(setting, to, asked=True, answer=None):
    """The model changes a setting. answer: what the user does with the card. Gives back the card, or None if there was none."""
    r = {"stop": False, "steer": [], "hand": False, "doing": ""}; res = []; card = []; w = threading.Thread(target=lambda: res.append(t.tool("change_chat", {"setting": setting, "to": to, "asked": asked}, r))); w.start()
    while w.is_alive():
        if C.ASKED and not card: k = next(iter(C.ASKED.values())); card.append(k); assert answer, "a card came: " + k["title"]; answer(k["id"])
        time.sleep(.02)
    say.r = r; say.res = res[0]; return card[0] if card else None
yes = lambda i: ask("decide", ask=i, decision="once"); nope = lambda i: ask("decide", ask=i, decision="reject"); finger = lambda i: ask("decide", ask=i, decision="once", proof=True)
assert say("web", "off") is None and t.d["shut"] == ["online"] and say("web", "off") is None and "already" in say.res[0]
assert say("private", "on", False, nope)["title"] == "Switch to private" and "private" not in t.d["shut"] and say("private", "on", False) is None and "before" in say.res[0]
# back to more: no OK without proof, whatever the setting for asking is
C.vault().create("long enough"); t.d["ask"] = False
# Tries everything that must not be enough, then the right passphrase.
def strict(i): assert "Update it" in no(yes, i) and "by itself" in no(ask, "decide", ask=i, decision="all", proof=True) and no(ask, "decide", dev=C.DESK, ask=i, decision="once") and no(ask, "decide", dev=C.DESK, ask=i, decision="once", proof=True) and no(ask, "decide", dev=C.DESK, ask=i, decision="once", **{"pass": "wrong one"}) and t.d["shut"] == ["online"]; ask("decide", dev=C.DESK, ask=i, decision="once", **{"pass": "long enough"})
assert say("web", "on", True, strict)["words"]["proof"] and t.d["shut"] == []
t.d["ask"] = True; say("ask", "off", True, nope); assert t.d["ask"]; say("ask", "off", True, finger); assert not t.d["ask"]; assert say("ask", "on") is None and t.d["ask"]
assert say("private", "on") is None and C.is_private(t.d) and t.d["leave"] == "lock"; assert say("memory", "on") is None and "private chat saves neither" in say.res[0]; say("private", "off", True, finger); assert not C.is_private(t.d)
say("delete", "on", True, yes); assert C.is_private(t.d) and t.d["leave"] == "delete"; say("delete", "off", True, finger); assert t.d["leave"] == "lock"; t.d["shut"] = []
t.d["tools"] = ["memory"]; say("files", "on", True, finger); assert "files" in t.d["tools"]
assert say("thinking", "off") is None and t.d["deep"] is False and say("style", "precise") is None and t.d["temp"] == .2 and "one of" in no(t.tool, "change_chat", {"setting": "style", "to": "wild"}, {}) and "one of" in no(t.tool, "change_chat", {"setting": "root", "to": "on"}, {})
say("model", "ajax"); assert say.r["then"] == "a" and t.d["model"] == "q"; t.run = say.r; t.end(say.r); assert t.d["model"] == "a" and t.d["room"] == 24000; say("model", "gpt"); assert "Which model" in say.res[0] and "then" not in say.r
assert "change_chat" in [x["function"]["name"] for x in t.tools_now({})]
# ---- what people say when they mean a setting, and what they don't
W = {"Don't search anything up in this chat": "web, to off", "don’t look anything up": "web, to off", "stay off the internet": "web, to off", "you can search the web again": "web, to on", "Ok, you can go online again now.": "web, to on", "Keep out of my emails here": "mail, to off", "Hands off my files in this chat.": "files, to off", "make this private": "private, to on, asked true", "switch to private": "private, to on, asked true", "This has to stay between us": "private, to on, asked false", "don't tell anyone, but I quit": "private, to on, asked false", "I want this chat gone when I close it": "delete, to on", "No need to think so long, just answer": "thinking, to off", "stop asking me for permission": "ask, to off"}
for q, a in W.items(): assert f"setting {a}" in C.chat_wish(q), (q, C.chat_wish(q))
for q in ("What is 12 times 12?", "Search the web for trains to Ooty", "Write an email to Asha", "Explain private methods in Java", "don't forget to email the files to Ravi", "Delete the old file from Downloads", "Find my newest files", "How do I turn on the lamp?", "I don't know what to search for", "make this function private key safe"): assert "change_chat" not in C.chat_wish(q), (q, C.chat_wish(q))
P = {"Don't search anything up in this chat. What is the capital of France?": "online", "stay offline from now on": "online", "Keep out of my emails here.": "mail", "Hands off my files": "files", "Don't look it up, just guess": None, "Can you work offline?": None, "don't search for that, use the file": None, "What is 2+2?": None}
for q, a in P.items(): assert C.plain_wish(q) == a, (q, C.plain_wish(q))
t.d.update(shut=[], ms=[{"role": "user", "content": "Don't search anything up in this chat."}]); t.know({"stop": False, "hand": False}); assert t.d["shut"] == ["online"] and [m["role"] for m in t.d["ms"]] == ["user", "assistant", "tool"]; t.d.update(shut=[], ms=[])
# ---- compacting on request
t.wake = lambda r: None; t.d["_auto"] = False; ask("compact", id=i)
for _ in range(100):
    if not t.run: break
    time.sleep(.05)
assert t.d["ms"][-1]["content"].startswith("There is nothing to compact") and not t.run
# ---- customised
assert ask("custom")["theme"] == "juno" and ask("custom", colors={"bg": "#FFEEDD", "gold": "", "x": "#000000"})["colors"] == {"bg": "#ffeedd"} and ask("custom", talk=" Be brief. ", size=9, commands=[{"name": "/Morning News", "text": "Search the news"}])["commands"][0]["name"] == "morning-news" and C.custom()["size"] == 1.5 and "Be brief." in t.context(light=True)[0]["content"]
assert "no such choice" in no(ask, "custom", look="neon").lower() and "no such choice" in no(ask, "custom", colors={"bg": "url(x)"}) and "needs a name" in no(ask, "custom", commands=[{"name": "x"}]) and "already" in no(ask, "custom", commands=[{"name": "x", "text": "1"}, {"name": "X", "text": "2"}]) and C.custom()["talk"] == "Be brief."
print("ok")
