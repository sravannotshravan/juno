#!/usr/bin/python3
"""Connects Jan or Zed to the models on this laptop, through the lock at 127.0.0.1:8090. Keeps everything else in their settings, and a copy of the file from before."""
import json, os, re, shutil, sys, time
H = os.path.expanduser("~"); API = "http://127.0.0.1:8090/v1"
CAT = json.load(open(os.path.dirname(os.path.abspath(__file__)) + "/../files/opencode/opencode.json"))["providers"]["strata"]["models"]
MODELS = [(i, m.get("name", i), "image" in (m.get("capabilities") or {}).get("input", []), (m.get("limit") or {}).get("input", 32768), (m.get("limit") or {}).get("output", 8192)) for i, m in CAT.items()]
def save(p, text):
    if os.path.exists(p): shutil.copy2(p, f"{p}.before-setup-{time.strftime('%Y%m%d-%H%M%S')}")
    os.makedirs(os.path.dirname(p), exist_ok=True); open(p + ".new", "w").write(text); os.replace(p + ".new", p); print("connected:", p.replace(H, "~"))
def jan():
    d = H + "/.local/share/Jan/data"; p, q = d + "/settings.json", d + "/mcp_config.json"
    if not (os.path.exists(p) and os.path.exists(q)): print("Start Jan once, close it, then run this again: setup/08-jan-zed.sh jan"); return
    if os.system("pgrep -xi jan >/dev/null") == 0: raise SystemExit("Close Jan first.")
    s = json.load(open(p)); st = json.loads(s["model-provider"]) if s.get("model-provider") else {"state": {"providers": [], "deletedModels": []}, "version": 0}; l = st["state"]["providers"]
    models = [{"id": i, "name": i, "capabilities": ["completion", "tools"] + (["vision"] if see else [])} for i, _, see, *_ in MODELS]
    old = next((x for x in l if x.get("base_url", "").rstrip("/") == API), None)
    if old: have = {m["id"] for m in old["models"]}; old["models"] += [m for m in models if m["id"] not in have]
    else: l.append({"provider": "Local AI", "active": True, "base_url": API, "models": models, "settings": [{"key": k, "title": t, "description": "", "controller_type": "input", "controller_props": {"placeholder": "", "value": v}} for k, t, v in (("api-key", "API Key", ""), ("base-url", "Base URL", API))]})
    s["model-provider"] = json.dumps(st); save(p, json.dumps(s, indent=2, ensure_ascii=False))
    m = json.load(open(q)); run = H + "/.local/share/ai-memory/clean-run.sh"
    for n, a in (("memory", ["/usr/bin/python3", H + "/.local/share/ai-memory/memory_mcp.py"]), ("setup", [H + "/.local/bin/qwen-self", "mcp"]), ("screen", [H + "/.local/bin/qwen-screen", "mcp"])): m.setdefault("mcpServers", {}).setdefault(n, {"command": run, "args": a, "env": {}, "active": True})
    m.setdefault("mcpSettings", {}); m["mcpSettings"]["toolCallTimeoutSeconds"] = max(180, m["mcpSettings"].get("toolCallTimeoutSeconds") or 0); save(q, json.dumps(m, indent=2, ensure_ascii=False))
def zed():
    p = H + "/.config/zed/settings.json"; text = open(p).read() if os.path.exists(p) else "{}"
    if API in text: print("already connected: Zed"); return
    clean = re.sub(r'("(?:\\.|[^"\\])*")|//[^\n]*|/\*.*?\*/', lambda m: m[1] or "", text, flags=re.S); clean = re.sub(r'("(?:\\.|[^"\\])*")|,(?=\s*[}\]])', lambda m: m[1] or "", clean)
    if clean != text and len(clean.strip()) > 2: print("Your comments in Zed's settings are only kept in the copy from before.")
    s = json.loads(clean or "{}"); s.setdefault("agent_servers", {}).setdefault("OpenCode", {"type": "custom", "command": H + "/.local/bin/opencode", "args": ["acp"], "env": {}})
    s.setdefault("language_models", {}).setdefault("openai_compatible", {})["Local AI"] = {"api_url": API, "available_models": [{"name": i, "display_name": n, "max_tokens": a + b, "max_output_tokens": b, "capabilities": {"tools": True, "images": see, "parallel_tool_calls": False, "prompt_cache_key": False}} for i, n, see, a, b in MODELS]}
    save(p, json.dumps(s, indent=2, ensure_ascii=False) + "\n"); print("In Zed, open the agent panel's settings and give “Local AI” any word as its key: the local service doesn't check it.")
{"jan": jan, "zed": zed}[sys.argv[1]]()
