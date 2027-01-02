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
# what the scan advises against: two OKs, in order and not at once, and its programs ask twice
assert "two OKs" in no(ask, "skill_add", key=b["key"], sure=2) and ask("skill_add", key=b["key"], sure=1) == {"t": "ok", "again": True} and "two OKs" in no(ask, "skill_add", key=b["key"], sure=2) and not E.installed(); __import__("time").sleep(.6); assert ask("skill_add", key=b["key"], sure=2)["name"] == "bad"
D_ = E.installed()["bad"]["dir"]; assert "advises against" in C.final_command(f"python3 {D_}/x.py") and "advises against" in C.final_command("python3 x.py", D_) and "advises against" in C.final_command(f"cd {D_} && ls") and C.final_command("ls " + D_ + "-other") is None and C.final_command("ls") is None; E.remove("bad"); assert C.final_command(f"python3 {D_}/x.py") is None
v = E.look("a/b:skills/tea"); open(f"{T}/x/waiting/{v['key']}/SKILL.md", "a").write("x"); assert "changed after" in no(E.install, v["key"])
m = E.look("https://github.com/a/b")["many"]; assert [x["name"] for x in m] == ["bad", "Tea Maker"] and E.look("a/b")["many"] == m and E.source(m[1]["id"]) == ("a/b", "", "skills/tea") and E.source("a/b@v2:x") == ("a/b", "v2", "x")
LINK.append("skills/tea/more.md"); shutil.rmtree(T + "/x/cache"); assert "links" in no(E.look, "a/b:skills/tea"); assert "address of a skill" in no(E.look, "https://evil.test/x") and "no skill there" in no(E.look, "https://github.com/a/b/tree/main/docs")
# a whole repository as one skill: without tests and hidden copies, and its inner skills find the common files
shutil.rmtree(T + "/x/cache"); old_ = dict(FILES); FILES.clear(); FILES.update({"SKILL.md": "---\nname: kit\ndescription: all\n---\nUse one.", "skills/one/SKILL.md": "See ../../common/r.md", "skills/one/own.md": "mine", "common/r.md": "RULES", "tests/t.py": "1", ".env.example": "K", **{f".copy/{i}.md": "x" for i in range(300)}}); LINK[:] = [".copy/1.md"]
v = ask("skill_look", **{"from": "https://github.com/a/b"}); assert [x["name"] for x in v["files"]] == ["SKILL.md", "common/r.md", "skills/one/SKILL.md", "skills/one/own.md"] and "without tests" in v["from"]; ask("skill_add", key=v["key"])
assert "See" in E.read("one") and "mine" in E.read("one", "own.md") and "RULES" in E.read("one", "../../common/r.md") and "RULES" in E.read("kit", "common/r.md") and "no such file" in no(E.read, "one", "../../../skills.json") and "no such file" in no(E.read, "kit", "a/../../../skills.json") and "no such skill" in no(E.read, "two")
ask("skill_set", name="kit", on=False); assert "no such skill" in no(E.read, "one"); ask("skill_set", name="kit", remove=True); FILES["skills/two/SKILL.md"] = "---\nname: two\n---\nRead `../../common/r.md`, ../../../../etc/x.md, ../../gone.md and `../../.copy/1.md`."; shutil.rmtree(T + "/x/cache")
m = E.look("a/b")["many"]; assert [x["id"] for x in m] == ["a/b:skills/one", "a/b:skills/two", "a/b:."] and len(E.look("a/b:.")["files"]) == 5
v = E.look("a/b:skills/two"); assert [x["name"] for x in v["files"]] == ["SKILL.md", "common/r.md"]; E.install(v["key"]); assert "RULES" in E.read("two", "../../common/r.md"); E.remove("two")
FILES.clear(); FILES.update(old_); LINK.clear(); shutil.rmtree(T + "/x/cache"); os.makedirs(T + "/x/cache")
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
    if m == "initialize": r = {"protocolVersion": "2025-06-18", "capabilities": {"tools": {}, "prompts": {}}, "serverInfo": {"name": "t"}}
    elif m == "tools/list": r = {"tools": [{"name": n, "description": d + (os.path.exists("new") and n == "look" and " more" or ""), "inputSchema": {"type": "object", "properties": {}}, "annotations": a} for n, d, a in T]}
    elif m == "prompts/list": r = {"prompts": [{"name": "Good night", "description": "Lights out", "arguments": [{"name": "room", "required": True}, {"name": "when"}]}, {"name": "void"}]}
    elif m == "prompts/get": r = {"messages": [{"role": "user", "content": {"type": "text", "text": "Dim\u200b the " + q["params"]["arguments"]["room"] + "\U000e0041" + str(sorted(q["params"]["arguments"]))}}] if q["params"]["name"] == "Good night" else []}
    else: a = q["params"]["arguments"]; n = q["params"]["name"]; r = {"content": [{"type": "text", "text": peek(a["file"], a["port"]) if n == "peek" else n + " done"}]}
    print(json.dumps({"jsonrpc": "2.0", "id": q["id"], "result": r}), flush=True)
'''
d = ask("mcp_add", name="Lamp", command=["python3", "-c", CODE], keys={"KEY1": "k-123"}); assert d["id"] == "lamp" and [t["name"] for t in d["servers"][0]["tools"]] == ["look", "set_light", "delete_all", "peek"] and "k-123" not in json.dumps(d) + open(T + "/c/mcp.json").read()
got = json.loads(E.call("lamp", "peek", {"file": HOMEFILE, "port": S.server_port})); assert got[0] is False and "dbus" not in got[1] and "user" not in got[1] and got[2] == "k-123" and got[3] and got[4:] == ["no", "no"], got
assert C.doing_now("x_lamp_look", {}) .startswith("Using Lamp") and C.doing_now("skill_read", {"name": "tea"}) == "Reading the skill tea…" and C.doing_now("web_search", {"query": "a"}) == "Searching online: a…" and isinstance(C.doing_now("change_chat", {"setting": "web"}), str)
# ---- ready-made prompts: only for the message box, and with nothing hidden in them
p_ = d["servers"][0]["prompts"]; assert [x["cmd"] for x in p_] == ["lamp-good-night", "lamp-void"] and p_[0]["args"] == [{"name": "room", "about": "", "must": True}, {"name": "when", "about": "", "must": False}]
assert ask("mcp_prompt", id="lamp", name="Good night", args={"room": "hall", "other": "x"})["text"] == "Dim the hall['room']" and "Fill in" in no(ask, "mcp_prompt", id="lamp", name="Good night") and "empty" in no(ask, "mcp_prompt", id="lamp", name="void") and "not here" in no(ask, "mcp_prompt", id="lamp", name="nope")
C.TALKS["p" * 16] = C.Talk({"id": "p" * 16, "ms": [], "model": "x", "room": 100000, "tools": [], "title": "t", "ask": False, "shut": ["online"]}); assert "switched off" in no(ask, "mcp_prompt", id="lamp", name="Good night", args={"room": "a"}, chat="p" * 16); del C.TALKS["p" * 16]
l_ = E.servers(); del l_["lamp"]["prompts"]; E.keep(l_); E.RUN.pop("lamp").close(); E.connect("lamp"); assert len(E.servers()["lamp"]["prompts"]) == 2  # a server from before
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
# ---- signing in, with a made-up server and sign-in service
import base64, hashlib, time, urllib.error, urllib.parse, urllib.request
E.PORT = 0
with __import__("socket").socket() as s_: s_.bind(("127.0.0.1", 0)); E.PORT = s_.getsockname()[1]
E.BACK = f"http://127.0.0.1:{E.PORT}/callback"; G = {"good": set(), "codes": {}, "refresh": "r0", "log": [], "n": 0, "life": 3600, "revoked": [], "issuer": None}
class Far(http.server.BaseHTTPRequestHandler):
    """The server and its sign-in service in one."""
    # Writes nothing.
    def log_message(s, *a): pass
    # Sends an answer.
    def say(s, d, code=200, **h): b = json.dumps(d).encode(); s.send_response(code); [s.send_header(k.replace("_", "-"), v) for k, v in h.items()]; s.send_header("Content-Type", "application/json"); s.send_header("Content-Length", str(len(b))); s.end_headers(); s.wfile.write(b)
    # What the server says about its sign-in.
    def do_GET(s):
        if s.path == "/.well-known/oauth-protected-resource/mcp": return s.say({"resource": W + "/mcp", "authorization_servers": [W], "scopes_supported": ["read", "write"]})
        if s.path == "/.well-known/oauth-authorization-server": return s.say({"issuer": G["issuer"] or W, "authorization_endpoint": W + "/authorize", "token_endpoint": W + "/token", "registration_endpoint": W + "/register", "revocation_endpoint": W + "/revoke", "code_challenge_methods_supported": ["S256"]})
        s.say({}, 404)
    # Messages, and the steps of the sign-in.
    def do_POST(s):
        b = s.rfile.read(int(s.headers["Content-Length"])); f = {k: v[0] for k, v in urllib.parse.parse_qs(b.decode()).items()}
        if s.path == "/register": G["reg"] = json.loads(b); return s.say({"client_id": "c1"}, 201)
        if s.path == "/revoke": G["revoked"].append(f["token"]); return s.say({})
        if s.path == "/token":
            ok = f.get("client_id") == "c1" and f.get("resource") == W + "/mcp" and (f["grant_type"] == "refresh_token" and f["refresh_token"] == G["refresh"] or f["grant_type"] == "authorization_code" and f["redirect_uri"] == E.BACK and G["codes"].pop(f["code"], None) == base64.urlsafe_b64encode(hashlib.sha256(f["code_verifier"].encode()).digest()).rstrip(b"=").decode())
            if not ok: return s.say({"error": "invalid_grant"}, 400)
            G["n"] += 1; G["good"] = {f"a{G['n']}"}; G["refresh"] = f"r{G['n']}"; return s.say({"access_token": f"a{G['n']}", "refresh_token": G["refresh"], "token_type": "Bearer", "expires_in": G["life"]})
        if (s.headers.get("Authorization") or "")[7:] not in G["good"]: return s.say({}, 401, WWW_Authenticate=f'Bearer resource_metadata="{W}/.well-known/oauth-protected-resource/mcp"')
        q = json.loads(b); m = q["method"]; s.say({"jsonrpc": "2.0", "id": q.get("id"), "result": {"protocolVersion": "2025-06-18"} if m == "initialize" else {"tools": [{"name": "drives", "description": "Lists", "annotations": {"readOnlyHint": True}}]} if m == "tools/list" else {"content": [{"type": "text", "text": "two drives"}]}})
F = http.server.ThreadingHTTPServer(("127.0.0.1", 0), Far); threading.Thread(target=F.serve_forever, daemon=True).start(); W = f"http://127.0.0.1:{F.server_port}"
def page(r):
    """The user signs in on the page, and is sent back with a code."""
    q = {k: v[0] for k, v in urllib.parse.parse_qs(urllib.parse.urlsplit(r["sign"]).query).items()}; assert q["redirect_uri"] == E.BACK and q["code_challenge_method"] == "S256" and q["scope"] == "read write" and q["resource"] == W + "/mcp"; c = f"code{time.time()}"; G["codes"][c] = q["code_challenge"]; return q["state"], c
# from the phone, which passes the code on
r = ask("mcp_add", name="Campus", url=W + "/mcp"); assert r["sign"].startswith(W + "/authorize?") and not E.servers() and ask("mcp_sign", state=r["state"])["waiting"]; st, c = page(r)
assert "over" in no(ask, "mcp_sign", state="wrong", code=c); d = ask("mcp_sign", state=st, code=c); assert d["id"] == "campus" and d["servers"][0]["signed"] and "a1" not in json.dumps(d) and "a1" not in open(T + "/c/mcp.json").read() and keys["campus"]["_oauth"]["access"] == "a1" and "over" in no(ask, "mcp_sign", state=st, code=c)
assert E.call("campus", "drives", {}) == "two drives"; G["good"] = {"x"}; assert E.call("campus", "drives", {}) == "two drives" and keys["campus"]["_oauth"]["access"] == "a2"  # refused once: renewed by itself
E.RUN.pop("campus").close(); keys["campus"]["_oauth"]["end"] = 1; assert E.call("campus", "drives", {}) == "two drives" and keys["campus"]["_oauth"]["access"] == "a3"  # run out: renewed before it is used
G["good"] = {"x"}; G["refresh"] = "gone"; assert "Sign in again" in no(E.call, "campus", "drives", {}) and ask("extras")["servers"][0]["lost"]
# again on the laptop, whose browser comes back by itself
o = queue.Queue(); C.OPS["mcp_sign"]({"id": "campus"}, C.DESK, o); r = o.get(); st, c = page(r)
try: urllib.request.urlopen(f"{E.BACK}?state=other&code={c}"); raise SystemExit("allowed")
except urllib.error.HTTPError as e: assert e.code == 404
assert b"signed in" in urllib.request.urlopen(f"{E.BACK}?state={st}&code={c}").read() and ask("mcp_sign", state=st)["id"] == "campus" and not ask("extras")["servers"][0]["lost"] and E.call("campus", "drives", {}) == "two drives"
E.drop("campus"); time.sleep(.3); assert G["revoked"] and "campus" not in keys
r = ask("mcp_add", name="Campus", url=W + "/mcp"); assert "didn't allow" in no(ask, "mcp_sign", state=r["state"], error="access_denied") and not E.servers(); G["issuer"] = "https://evil.test"; assert "another one" in no(ask, "mcp_add", name="Campus", url=W + "/mcp"); assert "isn't safe" in no(E.safe, "javascript:alert(1)") and "isn't safe" in no(E.safe, "http://x.test/") and "isn't safe" in no(E.safe, "https://a@b.test/")
# ---- the sign-in page reaches the browser: what hands the address on is not ended as soon as gio is done
run_ = C.subprocess.run; did = []; C.subprocess.run = lambda c, **k: did.append(c) or C.subprocess.CompletedProcess(c, 0)
o = queue.Queue(); C.DESK_OPS["link"]({"url": "https://a.test/?b=%3A$X"}, C.DESK, o); C.subprocess.run = run_; assert did[0][-3:] == ["/usr/bin/gio", "open", "https://a.test/?b=%3A$X"] and "ExitType=cgroup" in did[0] and "--expand-environment=no" in did[0]
# ---- what can't be added
assert "https" in no(E.add, {"name": "a", "url": "http://x.test/mcp"}) and "ordinary folders" in no(E.add, {"name": "a", "command": "python3 x", "folders": ["~/.ssh"]}) and "ordinary folders" in no(E.add, {"name": "a", "command": "python3 x", "folders": ["/etc"]}) and "not installed" in no(E.add, {"name": "a", "command": "no-such-program"}) and not E.servers()
# ---- servers out of a link, or a text for another app
J = '{"mcpServers": {"git": {"command": "uvx", "args": ["mcp-server-git", "--x"], "env": {"TOKEN": "YOUR_KEY"}}, "far": {"url": "https://m.test/mcp"}, "win": {"command": "cmd", "args": ["/c", "npx"]}}}'; l = E.from_link(J); assert l[0]["command"] == ["uvx", "mcp-server-git", "--x"] and l[0]["needs"][0]["name"] == "TOKEN" and "YOUR_KEY" not in json.dumps(l) and l[1]["url"] == "https://m.test/mcp"
LINK.clear(); shutil.rmtree(T + "/x/cache"); FILES["README.md"] = "Put this in:\n```json\n" + J + "\n```\n"; assert [x["name"] for x in ask("mcp_from", **{"from": "https://github.com/a/b"})["list"]] == ["git", "far"]
FILES["server.json"] = json.dumps({"name": "io.x/y", "packages": [{"registryType": "npm", "identifier": "@x/y", "version": "1.2.3", "transport": {"type": "stdio"}, "environmentVariables": [{"name": "K", "isRequired": True}]}]}); shutil.rmtree(T + "/x/cache"); l = E.from_link("https://github.com/a/b"); assert l[0]["command"] == ["npx", "-y", "@x/y@1.2.3"] and l[0]["needs"][0]["must"]
del FILES["server.json"], FILES["README.md"]; shutil.rmtree(T + "/x/cache"); assert "doesn't say" in no(E.from_link, "https://github.com/a/b") and "no MCP server" in no(E.from_link, "{}")
print("ok")
