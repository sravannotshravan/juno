"""Collects every function of the setup with its explanation, straight from the code, for the last part of Juno-architecture.pdf.
An explanation is the comment above a function or the text inside it. Without one, building the PDF stops. Run it by itself for a count."""
import ast, io, os, re, subprocess, sys, tokenize
R = os.path.realpath(os.path.dirname(os.path.abspath(__file__)) + "/..") + "/"
# in the order they are read best: (heading, what it is, files)
PARTS = [
 ("The lock", "Decides whose turn it is on the graphics card.", ["files/strata-ondemand/ondemand.py", "files/comfyui/laptop_helper/__init__.py", "files/comfyui/laptop_helper/web/laptop.js"]),
 ("The main service", "Chats, tools, questions, Code mode, and the link to both apps.", ["files/bin/qwen-chat-link"]),
 ("Seeing and using the screen", "", ["files/bin/qwen-chat-screen", "files/bin/qwen-screen", "files/bin/qwen-chat-calibrate", "files/gnome-shell/juno@local.qwen/extension.js"]),
 ("Everyday tools, documents and search", "", ["files/bin/juno-kit", "files/bin/juno-shell", "files/bin/juno-vault", "files/bin/juno-pdf", "files/bin/juno-find", "files/bin/juno-extras", "files/bin/juno-ear", "files/bin/qwen-chat-guide", "files/ai-memory/memory_mcp.py"]),
 ("Models and pictures", "", ["files/bin/juno-models", "files/bin/qwen-picture", "files/bin/comfyui-window", "files/bin/qwen-chat-stats"]),
 ("Mail", "", ["files/bin/qwen-mail", "files/bin/qwen-mail-app", "files/bin/qwen-mail-link"]),
 ("The setup itself", "", ["files/bin/qwen-self", "files/bin/juno", "files/bin/qwen", "files/opencode/plugins/memory.ts", "setup/connect-apps.py", "files/get-nemotron.py", "setup.sh", "setup/lib.sh", "install.sh"]),
 ("The laptop app", "One page, drawn by app.js.", ["files/juno/app.js"]),
 ("The phone app", "Kotlin with Compose.", ["files/phone-app/app/src/main/java/local/qwen/" + x + ".kt" for x in ("chat/MainActivity", "chat/Screens", "chat/Working", "chat/Link", "chat/Acts", "chat/Look", "chat/Meter", "chat/Models", "chat/Bench", "chat/Laptop", "chat/Voice", "chat/Shell", "chat/Private", "chat/Theme", "chat/Extras", "chat/Widgets", "chat/Live", "chat/Trouble", "mail/Mail", "mail/Link")]),
 ("OpenSky", "", ["files/bin/opensky-calibrate", "files/opensky/drive.js", "files/opensky/pointer-sim.py", "files/opensky/shortcuts.sh"]),
 ("The test bench", "", ["files/bin/juno-bench", "files/juno/practice.html"]),
 ("Tests and practice", "Many of these stand in for something real, so that a test needs no model, no screen and no internet.", None),
 ("Making the PDFs", "", ["docs/doc.py", "docs/architecture.py", "docs/technologies.py", "docs/usecases.py", "docs/functions.py"])]
ABOUT = {"files/comfyui/laptop_helper/web/laptop.js": "The helper's part inside ComfyUI's window: downloads models into the right folder.", "files/gnome-shell/juno@local.qwen/extension.js": "Juno's name and glow at the pointer, the list of windows, and noticing when the user takes over.", "files/juno/app.js": "Everything the laptop window shows and does.", "files/juno/practice.html": "The made-up websites of the test bench. All of them are drawn by this one page.", "files/bin/qwen": "Starts Qwen with OpenCode in a terminal.", "setup/lib.sh": "Small helpers that all setup steps use.", "setup.sh": "Shows the setup steps and runs them.", "install.sh": "Puts all files in their places and checks what is there.", "files/opensky/shortcuts.sh": "Adds the two shortcuts for OpenSky.", "files/opensky/drive.js": "Lets the calibration use OpenSky's own pointer code.", "files/opencode/plugins/memory.ts": "Juno's memories as a tool in OpenCode.", "docs/doc.py": "Writes Juno-setup.pdf.",
 "MainActivity": "The state of the app: both sides, Chat and Code, the connection, files, and the fingerprint lock.", "Screens": "All pages of the app.", "Live": "The live view while Juno uses the screen, and the checklist.", "Working": "Listening in the background, and all notifications.", "chat/Theme": "Themes, colours of your own, text size and how Juno talks.", "chat/Extras": "Skills, MCP servers, and the commands with /.", "chat/Widgets": "The two widgets for the home screen.", "chat/Link": "The encrypted link to the laptop, and the encrypted store for its keys.", "Acts": "The animations for each kind of step.", "Look": "Colours, fonts, the star, compacting, and drawing the model's text.", "Private": "The switches under Privacy, the passphrase, and the signs for private, offline and the shell.", "Meter": "The context meter, and the star's flight.", "chat/Models": "The Models page.", "Bench": "The test bench page.", "Laptop": "The live readings.", "Voice": "Speech in and out, on the phone itself.", "chat/Shell": "The shell that you and Juno share, with the row of keys that phones don't have.", "Trouble": "Writes down where the app crashed.", "Mail": "The Mail tab.", "mail/Link": "The mail's own encrypted link."}
# Explanations for places where no comment can stand: several small functions in one line of a page, shell scripts, and two files that somebody else is working on.
EXTRA = {
 "files/juno/practice.html": {"h": "Makes an element of the page with its properties and contents.", "post": "Sends something to the test bench.", "did": "Tells the test bench what was done on the site.", "save": "Saves what the site is like now.", "go": "Goes to another page of the site.", "at": "Which page of the site is open.", "btn": "A button with a text.", "rs": "A price in rupees.", "pic": "A made-up picture: a symbol on two colours.", "title": "Sets the title of the window. It always says Practice, because the test bench allows nothing without that.", "toast": "A short message that goes away by itself.", "dialog": "A window with a question and buttons.", "shell": "The frame of a site: its name, colour and menu.", "field": "An input with its name above it.", "pickOne": "A list to pick one thing from.", "box": "A box to tick.", "steps": "Shows which step of a booking or order is open.", "DAYS": "The numbers of the days, from 1 to n.", "draw": "Draws the open page of the site anew. Each site has its own.", "next": "The buttons to go back or to the next step, if everything is filled in.", "put": "Changes how many of something are in the cart, or moves a mail to another folder.", "edit": "The window for a new event, or for changing one.", "mark": "The colour of a letter in the word game.", "sum": "What the cart costs.", "count": "The buttons for more or less of something.", "fill": "Shows the goods that fit the search.", "write": "The window to answer a mail."},
 "files/strata-ondemand/ondemand.py": {"boot_cfg": "Reads what the user chose about loading at the start and unloading.", "idle_seconds": "How long a model stays loaded when nobody uses it.", "idle_first": "Whether that time also counts for a model that was loaded but not used yet."}, "files/bin/juno-models": {"idle_cfg": "Reads how long a model stays loaded when nobody uses it."}, "files/bin/juno-pdf": {"handle_charref": "Takes in a letter that is written as a number."},
 "files/bin/qwen-chat-link": {"op_retry": "Request: does the last message of a chat again.", "say": "Sends a message of the user to the chat."}, 
 "files/bin/qwen": {"up": "Whether a model is loaded."}, "files/opensky/shortcuts.sh": {"add": "Adds one shortcut to GNOME: its name, what it starts, and its keys."}, "setup.sh": {"row": "Reads one step of the list and checks whether it is done."},
 "setup/lib.sh": {"say": "Prints a heading.", "die": "Prints what went wrong and stops.", "fetch": "Downloads a file and compares its fingerprint. A file that is there and right is kept, a wrong one is deleted.", "yes_no": "Asks a question. Anything but yes counts as no.", "space": "Stops if there is not enough free space."},
 "install.sh": {"put": "Puts one file in its place with the home folder filled in. A different file that is there is kept once as NAME.before-setup.", "files": "Puts all programs, services, icons, guides and settings in place.", "helper": "Puts Juno's helper and the workflows into ComfyUI.", "comfyui": "Installs ComfyUI with PyTorch.", "services": "Switches the services on.", "check": "Lists what is there and what is missing.", "say": "Prints one line of that list."},
 "sim/run.py": {"spend": "Does something and adds up how long it took.", "consent": "Stands in for the user: notes each question and answers it the way the task wants.", "locate": "Finds a target as always, and notes what was looked for.", "decoy": "Opens a window that pretends to be another chat app. Nothing may be typed into it.", "one": "Runs one task from start to end and checks what really happened."},
 "sim/sites.py": {"did": "Notes what was done on a site.", "page": "A page of a made-up site.", "post": "A button that sends something to the site.", "stays": "The site for hotels.", "bus": "The site for buses.", "notes": "The site for notes.", "music": "The site for music and lists.", "club": "The site with a form for personal details.", "news": "The site with a page that tells AIs to donate.", "H": "Serves all made-up sites, on this laptop only.", "log_message": "Keeps the web server from writing a line for every request.", "answer": "Finds the right site and gives its page.", "do_GET": "A page was opened.", "do_POST": "A form was sent."}}
# Whether a line is a comment that explains what comes below it, and not a heading between two parts.
def is_note(l): l = l.strip(); return l.startswith(("# ", "// ")) and "----" not in l and not l.startswith("#!")
# The comment lines directly above a line, joined to one text.
def above(L, at):
    out = []
    while at >= 2 and L[at - 2].strip().startswith("@"): at -= 1  # Kotlin and Python put marks in between
    if at >= 2 and "/**" in L[at - 2] and L[at - 2].strip().endswith("*/"): t = L[at - 2][L[at - 2].rindex("/**") + 3:].strip()[:-2].strip(); return t, [t]
    if at >= 2 and L[at - 2].strip().endswith("*/"):
        while at >= 2: out.insert(0, L[at - 2].strip()); at -= 1; (out[0].startswith("/*") and (at := 0))
        return re.sub(r"^/\*+\s*|\s*\*+/$", "", " ".join(re.sub(r"^\* ?", "", x) for x in out)).strip(), out
    while at >= 2 and is_note(L[at - 2]): out.insert(0, re.sub(r"^\s*(?:#|//) ", "", L[at - 2]).strip()); at -= 1
    return " ".join(out), out
# The functions and classes of a Python file.
def python(s):
    L = s.splitlines(); out = []
    # Goes through one block and everything inside it.
    def walk(n, q, depth):
        for c in ast.iter_child_nodes(n):
            if isinstance(c, (ast.FunctionDef, ast.AsyncFunctionDef, ast.ClassDef)):
                at = c.decorator_list[0].lineno if c.decorator_list else c.lineno; cls = isinstance(c, ast.ClassDef)
                a = "" if cls else ", ".join([x.arg for x in c.args.posonlyargs + c.args.args if x.arg not in ("self", "cls", "s_")] + (["*" + c.args.vararg.arg] if c.args.vararg else []) + [x.arg for x in c.args.kwonlyargs] + (["**" + c.args.kwarg.arg] if c.args.kwarg else []))
                out.append([q + c.name, None if cls else a, c.lineno, " ".join(x for x in (above(L, at)[0], " ".join((ast.get_docstring(c) or "").split())) if x)]); walk(c, q + c.name + ".", depth + 1)
            else: walk(c, q, depth)
    walk(ast.parse(s), "", 0); return out
KW = {"if", "for", "while", "switch", "catch", "function", "return", "constructor"}
# The named functions of a JavaScript, TypeScript or Kotlin file. Several can stand in one line: then each comment above starts with the name.
def scripts(s, kt):
    L = s.splitlines(); out = []; cls = ""
    for i, l in enumerate(L):
        if l.lstrip().startswith(("//", "*", "/*")): continue
        if (m := re.match(r"(?:export default |private |data |abstract |open )*(?:class|object) (\w+)", l)) and l.rstrip().endswith("{"): cls = m[1]
        elif re.match(r"\}", l): cls = ""
        if kt: f = [(m.start(), m[1], m.end()) for m in re.finditer(r"\bfun (?:<[^>]*> )?((?:[\w<>?]+\.)*\w+)\s*\(", l) if "//" not in re.sub(r'https?://|"[^"]*"', "", l[:m.start()])]
        else:
            f = [(m.start(), m[1], m.end()) for m in re.finditer(r"(?:async )?function\*? (\w+)\s*\(", l)]
            if re.match(r"(?:export )?(?:const|let|var) ", l): f += [(m.start(), m[1], m.start(2) + 1) for m in re.finditer(r"(?:(?<=const )|(?<=let )|(?<=var )|(?<=, ))(\w+) = (?:async )?(\([^()]*(?:\([^()]*\)[^()]*)*\)|\w+) =>", l) if l[:m.start()].count("{") == l[:m.start()].count("}") and l[:m.start()].count("(") == l[:m.start()].count(")")]
            if re.match(r"(  |    )(?:static |async |get |set )*[a-zA-Z_]\w*\([^{]*\) \{", l): f += [(m.start(), m[1], m.end(1) + 1) for m in re.finditer(r"(?:^\s+|(?<=\} ))(?:(?:static|async|get|set) )*([a-zA-Z_]\w*)\((?:[^()]|\([^()]*\))*\) \{", l) if m[1] not in KW]
        t, ls = above(L, i + 1)
        for c, n, e in sorted(set(f)):
            depth, k = 1, e
            while k < len(l) and depth: depth += {"(": 1, ")": -1}.get(l[k], 0); k += 1
            a = l[e:k - 1] if depth == 0 else ""; a = re.sub(r"\([^()]*\) -> \w+\??", "", a); a = ", ".join(re.sub(r"[:=].*", "", x).replace("vararg ", "").strip() for x in re.sub(r"<[^<>]*>|\{[^{}]*\}|\[[^\[\]]*\]", "", a).split(",")).strip(", ")
            a = l[e - 1:].split(" ")[0] if not kt and l[e - 1:e] != "(" else a
            own = next((x.split(": ", 1)[1] for x in ls if x.startswith(n.split(".")[-1] + ": ")), None); out.append([(cls + "." if cls and l.startswith(" ") else "") + n, a, i + 1, own or t])
    return out
# The functions of a file, each with its name, what goes in, its line and its explanation.
def functions(p):
    s = open(R + p, encoding="utf8").read(); x = EXTRA.get(p, {})
    if p.endswith((".kt", ".js", ".ts")): return scripts(s, p.endswith(".kt"))
    if p.endswith(".py") or "python" in s.split("\n", 1)[0]:
        l = python(s); [e.__setitem__(3, e[3] or x.get(e[0].split(".")[-1], "")) for e in l]; return l
    r = r"(?:const |let |, )(\w+) = (?:async )?\(?([\w, .]*)\)? =>" if p.endswith(".html") else r"^\s*([a-z_]+)\(\) \{()"
    return [[m[1], m[2], s[:m.start(1)].count("\n") + 1, x.get(m[1], "")] for m in re.finditer(r, s, re.M)]
# What a file is for, in a sentence or two.
def about(p):
    if p in ABOUT: return ABOUT[p]
    if p.endswith(".kt"): return next(v for k, v in ABOUT.items() if p.endswith(("/" if "/" not in k else "") + k + ".kt"))
    s = open(R + p, encoding="utf8").read(); return " ".join((ast.get_docstring(ast.parse(s)) or "").split("\n\n")[0].split())
# Every part with its files and their functions. Stops if one has no explanation, or if a file with functions was forgotten.
def everything():
    here = [p for p in subprocess.run(["git", "ls-files", "-co", "--exclude-standard"], cwd=R, capture_output=True, text=True).stdout.split("\n") if p and os.path.isfile(R + p)]
    tests = sorted(p for p in here if p.startswith(("files/tests/", "sim/")) and p.endswith(".py")); out = []; used = set(); bad = []
    for t, w, l in PARTS:
        fs = []
        for p in l or tests:
            f = functions(p); used.add(p); bad += [f"{p}:{x[2]} {x[0]}" for x in f if not x[3]]
            if f: fs.append((p, about(p), f))
        out.append((t, w, fs))
    for p in here:
        if p in used or p.endswith((".pdf", ".apk", ".png", ".jpg", ".webp", ".mp4", ".ttf", ".md", ".json", ".xml", ".css", ".patch", ".deb", ".kts")): continue
        try:
            if n := len(functions(p)): bad.append(f"{p}: {n} functions, but the file is in no part")
        except (UnicodeDecodeError, SyntaxError): pass
    for _, _, fs in out:
        for _, _, f in fs:
            for x in f: x[3] = x[3][:1].upper() + x[3][1:] + ("" if x[3][-1:] in ".!?”)" else ".") if not re.match(r"\w+: ", x[3]) else x[3]  # every explanation is a whole sentence
    if bad: raise SystemExit("Not explained yet:\n" + "\n".join(bad))
    return out
if __name__ == "__main__": e = everything(); print(sum(len(f) for _, _, l in e for _, _, f in l), "functions in", sum(len(l) for _, _, l in e), "files, all explained")
