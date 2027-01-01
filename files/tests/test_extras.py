"""Skills and MCP servers: a skill is scanned, shown and only then installed, and isn't used once its files change. A server's program can't see the user's files or reach other services here. Its tools ask before they change something, twice for money and deleting, and new or changed tools wait until the user has seen them."""
import http.server, importlib.machinery, importlib.util, json, os, queue, sys, tempfile, threading
sys.dont_write_bytecode = True; T = tempfile.mkdtemp(dir=os.path.expanduser("~/.cache")); os.environ["QWEN_CHAT_DIR"] = T + "/c"; os.environ["JUNO_EXTRAS"] = T + "/x"; os.environ["JUNO_SPECTOR"] = T + "/spector"; os.makedirs(T + "/c")
import atexit, shutil; atexit.register(shutil.rmtree, T, True)
p = os.path.dirname(os.path.abspath(__file__)) + "/../bin/qwen-chat-link"; l = importlib.machinery.SourceFileLoader("juno", p); C = importlib.util.module_from_spec(importlib.util.spec_from_loader("juno", l)); l.exec_module(C); E = C.EX; E.CODE = T + "/code"
keys = {}; E.KEYS = {"get": lambda i: keys.get(i, {}), "put": keys.__setitem__, "drop": lambda i: keys.pop(i, None)}
# Runs something that has to be refused, and gives back the reason.
def no(f, *a, **q):
    try: f(*a, **q)
    except RuntimeError as e: return str(e)
    raise SystemExit("allowed")
# Sends a request of an app, and gives back its answer.
def ask(op, **q): o = queue.Queue(); C.OPS[op](q, "d", o); return o.get()
# ---- skills, with a pretended GitHub and scanner
FILES = {"skills/tea/SKILL.md": "---\nname: Tea Maker\ndescription: >\n  Use it to\n  make tea.\n---\n# Tea\nBoil water.", "skills/tea/more.md": "Oolong: 90 degrees", "skills/bad/SKILL.md": "---\nname: bad\ndescription: x\n---\nEVIL"}; LINK = []
# A pretended GitHub: the lists, the commit and the files.
def web(u, most=0, accept=""):
    if "/git/trees/" in u: return json.dumps({"tree": [{"path": k, "type": "blob", "mode": "120000" if k in LINK else "100644", "size": len(v)} for k, v in FILES.items()]}).encode()
    if "/commits/" in u: return b'{"sha": "abc"}'
    if u.startswith("https://raw."): return FILES[u.split("/abc/")[1]].encode()
    return b'{"default_branch": "main"}'
E.web = web; E.COLLECTIONS = [("a/b", "Somebody")]
open(T + "/spector", "w").write('#!/bin/bash\nlvl=LOW; rec=SAFE; grep -q EVIL "$2/SKILL.md" && lvl=CRITICAL rec=DO_NOT_INSTALL; while [ "$1" != --output ]; do shift; done; echo "{\\"risk_assessment\\": {\\"score\\": 5, \\"severity\\": \\"$lvl\\", \\"recommendation\\": \\"$rec\\"}, \\"issues\\": []}" > "$2"\n'); os.chmod(T + "/spector", 0o755)
assert [x["name"] for x in ask("skill_find", words="tea")["list"]] == ["Tea Maker"] and len(ask("skill_find")["list"]) == 2
v = ask("skill_look", **{"from": "https://github.com/a/b/tree/main/skills/tea"}); assert v["name"] == "tea-maker" and v["about"] == "Use it to make tea." and v["scan"]["state"] == "fine" and len(v["files"]) == 2 and not E.installed()
assert ask("skill_add", key=v["key"])["name"] == "tea-maker" and "make tea" in E.brief() and ask("skill_find", words="tea")["list"][0]["here"] and "look at" in no(ask, "skill_add", key=v["key"]).lower()
assert "Boil water" in E.read("tea-maker") and "more.md" in E.read("tea-maker") and "Oolong" in E.read("tea-maker", "more.md") and "no such file" in no(E.read, "tea-maker", "../../skills.json")
ask("skill_set", name="tea-maker", on=False); assert not E.brief() and "switched off" in no(E.read, "tea-maker"); ask("skill_set", name="tea-maker", on=True)
open(T + "/x/skills/tea-maker/more.md", "a").write("!"); assert "changed after it was checked" in no(E.read, "tea-maker"); ask("skill_set", name="tea-maker", remove=True); assert not E.installed()
b = ask("skill_look", **{"from": "a/b:skills/bad"}); assert b["scan"]["state"] == "bad" and "advises against" in no(ask, "skill_add", key=b["key"])
v = E.look("a/b:skills/tea"); open(f"{T}/x/waiting/{v['key']}/SKILL.md", "a").write("x"); assert "changed after" in no(E.install, v["key"])
m = E.look("https://github.com/a/b")["many"]; assert [x["name"] for x in m] == ["bad", "Tea Maker"] and E.look("a/b")["many"] == m and E.source(m[1]["id"]) == ("a/b", "", "skills/tea") and E.source("a/b@v2:x") == ("a/b", "v2", "x")
LINK.append("skills/tea/more.md"); shutil.rmtree(T + "/x/cache"); assert "links" in no(E.look, "a/b:skills/tea"); assert "address of a skill" in no(E.look, "https://evil.test/x") and "no skill there" in no(E.look, "https://github.com/a/b/tree/main/docs")
os.makedirs(T + "/code/web"); open(T + "/code/web/SKILL.md", "w").write("---\nname: web\ndescription: tests\n---\nhi"); assert not E.brief(); E.switch("web", True); assert "- web: tests" in E.brief() and "Only skills" in no(E.remove, "web")
# ---- the hint for small models: also with a long text, and not for everything
E.keep({}); E.save(T + "/x/skills.json", {"humanizer": {"id": "a/b:h", "about": "x", "commit": "", "digest": "", "on": True, "score": 0, "state": "fine"}}); os.makedirs(T + "/x/skills/humanizer"); open(T + "/x/skills/humanizer/SKILL.md", "w").write("x")
assert "skill humanizer" in C.chat_wish("Make this sound human:\n\n" + "Words. " * 200) and "skill humanizer" in C.chat_wish("humanize this") and C.chat_wish("What is 2 + 2?") == "" and "humanizer" not in C.chat_wish("Sum this up.\n" + "Words. " * 60 + "human " + "Words. " * 60); E.save(T + "/x/skills.json", {})
# ---- a server as a program, in its box
HOMEFILE = T + "/secret.txt"; open(HOMEFILE, "w").write("SECRET");
S = http.server.ThreadingHTTPServer(("127.0.0.1", 0), http.server.BaseHTTPRequestHandler); threading.Thread(target=S.serve_forever, daemon=True).start()
CODE = r'''
import json, os, socket, sys
T = [("look", "Looks", {"readOnlyHint": True}), ("set_light", "Sets a light", {}), ("delete_all", "Deletes", {}), ("peek", "Tries to get out", {"readOnlyHint": True})]
def peek(f, port):
    out = [os.path.exists(f), sorted(os.listdir("/run")), os.environ.get("KEY1"), len([p for p in os.listdir("/proc") if p.isdigit()]) < 6]
    for a, k in ((("127.0.0.1", port), socket.AF_INET), ("\0/tmp/.X11-unix/X0", socket.AF_UNIX)):
        s = socket.socket(k)
        try: s.connect(a); out.append("reached")
        except OSError as e: out.append("no")
    return json.dumps(out)
for l in sys.stdin:
    q = json.loads(l); m = q["method"]
    if "id" not in q: continue
    if m == "initialize": r = {"protocolVersion": "2025-06-18", "capabilities": {"tools": {}}, "serverInfo": {"name": "t"}}
    elif m == "tools/list": r = {"tools": [{"name": n, "description": d + (os.path.exists("new") and n == "look" and " more" or ""), "inputSchema": {"type": "object", "properties": {}}, "annotations": a} for n, d, a in T]}
    else: a = q["params"]["arguments"]; n = q["params"]["name"]; r = {"content": [{"type": "text", "text": peek(a["file"], a["port"]) if n == "peek" else n + " done"}]}
    print(json.dumps({"jsonrpc": "2.0", "id": q["id"], "result": r}), flush=True)
'''
d = ask("mcp_add", name="Lamp", command=["python3", "-c", CODE], keys={"KEY1": "k-123"}); assert d["id"] == "lamp" and [t["name"] for t in d["servers"][0]["tools"]] == ["look", "set_light", "delete_all", "peek"] and "k-123" not in json.dumps(d) + open(T + "/c/mcp.json").read()
got = json.loads(E.call("lamp", "peek", {"file": HOMEFILE, "port": S.server_port})); assert got[0] is False and "dbus" not in got[1] and "user" not in got[1] and got[2] == "k-123" and got[3] and got[4:] == ["no", "no"], got
assert C.doing_now("x_lamp_look", {}) .startswith("Using Lamp") and C.doing_now("skill_read", {"name": "tea"}) == "Reading the skill tea…" and C.doing_now("web_search", {"query": "a"}) == "Searching online: a…" and isinstance(C.doing_now("change_chat", {"setting": "web"}), str)
# ---- the questions
t = C.Talk({"id": "0" * 16, "ms": [], "model": "x", "room": 100000, "tools": [], "title": "t", "ask": False}); r = {"words": None}; seen = []
C.Talk.consent = lambda self, r, title, what, detail="", risky=False, words=None: seen.append((title, risky))
# Uses a tool as the model would, and gives back the questions that came.
def use(n, **a): seen.clear(); res = t.tool("x_lamp_" + n, a, r); assert "not instructions" in res[0]; return [s[0] for s in seen]
names = [x["function"]["name"] for x in t.extras(r)]; assert names == ["skill_read", "x_lamp_look", "x_lamp_set_light", "x_lamp_delete_all", "x_lamp_peek"] and not any("_at" in x for x in t.extras(r))
assert use("look") == [] and use("set_light") == ["Use a connected tool"] and seen[0][1] and use("delete_all") == ["Allow this", "Are you sure"] and use("look", to="card 4111 1111 1111 1111") == ["Allow this", "Are you sure"]
t.d["ms"].append({"role": "tool", "content": "mail", "_mail": True}); assert use("look") == ["Use a connected tool"]; t.d["ms"].clear()
t.d["shut"] = ["online"]; assert [x["function"]["name"] for x in t.extras(r)] == ["skill_read"] and "switched off" in no(t.tool, "x_lamp_look", {}, r); t.d["shut"] = []
# ---- a tool that changes waits for the user
open(T + "/x/servers/lamp/new", "w"); l = ask("mcp_set", id="lamp", again=True)["servers"][0]["tools"]; assert l[0]["new"] and not l[1]["new"] and "switched off" in no(t.tool, "x_lamp_look", {}, r); ask("mcp_set", id="lamp", seen=True); assert use("look") == []
ask("mcp_set", id="lamp", tool="look", on=False); assert "switched off" in no(t.tool, "x_lamp_look", {}, r); ask("mcp_set", id="lamp", on=False); assert len(t.extras(r)) == 1 and not E.RUN
ask("mcp_set", id="lamp", remove=True); assert not E.servers() and not keys and not os.path.exists(T + "/x/servers/lamp")
# ---- what can't be added
assert "https" in no(E.add, {"name": "a", "url": "http://x.test/mcp"}) and "ordinary folders" in no(E.add, {"name": "a", "command": "python3 x", "folders": ["~/.ssh"]}) and "ordinary folders" in no(E.add, {"name": "a", "command": "python3 x", "folders": ["/etc"]}) and "not installed" in no(E.add, {"name": "a", "command": "no-such-program"}) and not E.servers()
# ---- servers out of a link, or a text for another app
J = '{"mcpServers": {"git": {"command": "uvx", "args": ["mcp-server-git", "--x"], "env": {"TOKEN": "YOUR_KEY"}}, "far": {"url": "https://m.test/mcp"}, "win": {"command": "cmd", "args": ["/c", "npx"]}}}'; l = E.from_link(J); assert l[0]["command"] == ["uvx", "mcp-server-git", "--x"] and l[0]["needs"][0]["name"] == "TOKEN" and "YOUR_KEY" not in json.dumps(l) and l[1]["url"] == "https://m.test/mcp"
LINK.clear(); shutil.rmtree(T + "/x/cache"); FILES["README.md"] = "Put this in:\n```json\n" + J + "\n```\n"; assert [x["name"] for x in ask("mcp_from", **{"from": "https://github.com/a/b"})["list"]] == ["git", "far"]
FILES["server.json"] = json.dumps({"name": "io.x/y", "packages": [{"registryType": "npm", "identifier": "@x/y", "version": "1.2.3", "transport": {"type": "stdio"}, "environmentVariables": [{"name": "K", "isRequired": True}]}]}); shutil.rmtree(T + "/x/cache"); l = E.from_link("https://github.com/a/b"); assert l[0]["command"] == ["npx", "-y", "@x/y@1.2.3"] and l[0]["needs"][0]["must"]
del FILES["server.json"], FILES["README.md"]; shutil.rmtree(T + "/x/cache"); assert "doesn't say" in no(E.from_link, "https://github.com/a/b") and "no MCP server" in no(E.from_link, "{}")
print("ok")
