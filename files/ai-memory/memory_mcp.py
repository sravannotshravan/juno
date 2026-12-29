#!/usr/bin/env python3
"""MCP server (stdio) sharing long-term memory between chat apps and models.

Memories are the "- " lines under "## Saved memories" in OpenCode's global
AGENTS.md, the same place OpenCode's own memory plugin uses.
"""
import json, os, sys

FILE = os.environ.get("AI_MEMORY_FILE", os.path.expanduser("~/.config/opencode/AGENTS.md"))
HEADING = "## Saved memories"
MAX_ENTRY, MAX_ENTRIES = 400, 150
TEXT = {"type": "object", "properties": {"text": {"type": "string"}}, "required": ["text"]}
TOOLS = [
    {"name": "memory_list", "description": "Read everything remembered about the user from earlier chats. Call this at the start of a chat.",
     "inputSchema": {"type": "object", "properties": {}}},
    {"name": "memory_save", "description": "Remember one lasting fact or preference the user stated, as one short self-contained sentence. Never save passwords or keys.",
     "inputSchema": TEXT},
    {"name": "memory_forget", "description": "Delete one memory. text: words found in that memory.", "inputSchema": TEXT},
]

# Reads the memories, and the text above them, which is left alone.
def load():
    try:
        with open(FILE, encoding="utf-8") as f: text = f.read()
    except FileNotFoundError:
        text = ""
    head, found, body = text.partition(HEADING)
    if not found: head = (text.rstrip() + "\n\n").lstrip("\n")
    return head, [l[2:].strip() for l in body.split("\n") if l.startswith("- ")]

# Writes the memories back in one go, below the same text.
def store(head, items):
    tmp = f"{FILE}.{os.getpid()}.tmp"
    with open(tmp, "w", encoding="utf-8") as f:
        f.write(f"{head}{HEADING}\n\n" + "".join(f"- {i}\n" for i in items))
    os.replace(tmp, FILE)

# Lists, saves or deletes a memory. Too long, repeated or too many ones are refused.
def call(name, args):
    head, items = load()
    if name == "memory_list":
        return "\n".join(f"- {i}" for i in items) or "No saved memories."
    text = " ".join(str(args.get("text", "")).split())
    if not text: return "Error: text is required."
    if name == "memory_save":
        if len(text) > MAX_ENTRY: return f"Error: keep it under {MAX_ENTRY} characters."
        if text.lower() in (i.lower() for i in items): return "Already saved."
        if len(items) >= MAX_ENTRIES: return "Error: memory is full. Forget something outdated first."
        store(head, items + [text]); return f"Saved: {text}"
    if name == "memory_forget":
        hits = [i for i in items if text.lower() in i.lower()]
        if not hits: return "No matching memory."
        if len(hits) > 1: return "Error: several match, be more specific:\n" + "\n".join(f"- {i}" for i in hits)
        items.remove(hits[0]); store(head, items); return f"Forgot: {hits[0]}"
    raise ValueError(f"unknown tool {name}")

for line in sys.stdin:
    if not line.strip(): continue
    try: m = json.loads(line)
    except ValueError: continue
    if "id" not in m or "method" not in m: continue
    out, meth, p = {"jsonrpc": "2.0", "id": m["id"]}, m["method"], m.get("params") or {}
    try:
        if meth == "initialize":
            out["result"] = {"protocolVersion": p.get("protocolVersion", "2025-06-18"), "capabilities": {"tools": {}},
                             "serverInfo": {"name": "memory", "version": "1.0"}}
        elif meth == "tools/list": out["result"] = {"tools": TOOLS}
        elif meth == "ping": out["result"] = {}
        elif meth == "tools/call":
            t = call(p.get("name"), p.get("arguments") or {})
            out["result"] = {"content": [{"type": "text", "text": t}], "isError": t.startswith("Error")}
        else: out["error"] = {"code": -32601, "message": "method not found"}
    except Exception as e:
        out.pop("result", None); out["error"] = {"code": -32603, "message": str(e)}
    print(json.dumps(out), flush=True)
