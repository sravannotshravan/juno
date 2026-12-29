#!/usr/bin/python3
"""Connects Zed to the models on this laptop, through the lock at 127.0.0.1:8090. Keeps everything else in their settings, and a copy of the file from before."""
import json, os, re, shutil, time
H = os.path.expanduser("~"); API = "http://127.0.0.1:8090/v1"
CAT = json.load(open(os.path.dirname(os.path.abspath(__file__)) + "/../files/opencode/opencode.json"))["providers"]["strata"]["models"]
MODELS = [(i, m.get("name", i), "image" in (m.get("capabilities") or {}).get("input", []), (m.get("limit") or {}).get("input", 32768), (m.get("limit") or {}).get("output", 8192)) for i, m in CAT.items()]
# Writes a settings file and keeps a dated copy of the old one.
def save(p, text):
    if os.path.exists(p): shutil.copy2(p, f"{p}.before-setup-{time.strftime('%Y%m%d-%H%M%S')}")
    os.makedirs(os.path.dirname(p), exist_ok=True); open(p + ".new", "w").write(text); os.replace(p + ".new", p); print("connected:", p.replace(H, "~"))
# Connects Zed to the local models and to OpenCode, unless it is connected already.
def zed():
    p = H + "/.config/zed/settings.json"; text = open(p).read() if os.path.exists(p) else "{}"
    if API in text: print("already connected: Zed"); return
    clean = re.sub(r'("(?:\\.|[^"\\])*")|//[^\n]*|/\*.*?\*/', lambda m: m[1] or "", text, flags=re.S); clean = re.sub(r'("(?:\\.|[^"\\])*")|,(?=\s*[}\]])', lambda m: m[1] or "", clean)
    if clean != text and len(clean.strip()) > 2: print("Your comments in Zed's settings are only kept in the copy from before.")
    s = json.loads(clean or "{}"); s.setdefault("agent_servers", {}).setdefault("OpenCode", {"type": "custom", "command": H + "/.local/bin/opencode", "args": ["acp"], "env": {}})
    s.setdefault("language_models", {}).setdefault("openai_compatible", {})["Local AI"] = {"api_url": API, "available_models": [{"name": i, "display_name": n, "max_tokens": a + b, "max_output_tokens": b, "capabilities": {"tools": True, "images": see, "parallel_tool_calls": False, "prompt_cache_key": False}} for i, n, see, a, b in MODELS]}
    save(p, json.dumps(s, indent=2, ensure_ascii=False) + "\n"); print("In Zed, open the agent panel's settings and give “Local AI” any word as its key: the local service doesn't check it.")
zed()
