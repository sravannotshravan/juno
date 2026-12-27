"""Every program that Juno's main service loads restarts it when it changes. Otherwise the old version would go on running."""
import importlib.machinery, importlib.util, os, re, sys
sys.dont_write_bytecode = True; B = os.path.dirname(os.path.abspath(__file__)) + "/../bin/"
l = importlib.machinery.SourceFileLoader("setup_self", B + "qwen-self"); S = importlib.util.module_from_spec(importlib.util.spec_from_loader("setup_self", l)); l.exec_module(S)
ran = []; S.sh = lambda *a, **k: ran.append(a) or (0, ""); S.time.sleep = lambda n: None
used = set(re.findall(r'= module\("\w+", "([\w-]+)"\)', open(B + "qwen-chat-link", encoding="utf8").read())) | {"qwen-chat-link", "qwen-mail-link", "qwen-mail"}
bad = [] if {"juno-kit", "juno-pdf", "qwen-self"} <= used else ["the list of loaded programs could not be read"]
for n in sorted(used):
    ran.clear(); S.restart(["bin/" + n])
    if not any("restart" in a and "qwen-chat-link" in a for a in ran): bad.append(n)
ran.clear(); S.restart(["bin/juno"])
if ran: bad.append("restarted for nothing")
sys.exit(f"wrong: {bad}" if bad else 0)
