"""Dictation: the choice between Whisper and TinyASR is kept, only what is installed can be picked, and the sound goes to the right one in the right language."""
import base64, importlib.machinery, importlib.util, io, os, queue, sys, tempfile
sys.dont_write_bytecode = True; T = tempfile.mkdtemp(); os.environ["QWEN_CHAT_DIR"] = T; p = os.path.dirname(os.path.abspath(__file__)) + "/../bin/qwen-chat-link"; l = importlib.machinery.SourceFileLoader("juno", p); C = importlib.util.module_from_spec(importlib.util.spec_from_loader("juno", l)); l.exec_module(C)
# Sends a request of the laptop window, and gives back its answer.
def ask(op, **q): o = queue.Queue(); C.DESK_OPS[op](q, "d", o); return o.get()
# Runs something that has to be refused, and gives back the reason.
def no(*a, **q):
    try: ask(*a, **q)
    except RuntimeError as e: return str(e)
    raise SystemExit("allowed")
C.EAR = T + "/none"; d = ask("ear"); assert (d["engine"], d["lang"], d["tiny"]) == ("whisper", "en", []) and "setup.sh 12" in no("ear", engine="tinyasr")
C.EAR = T + "/ear"; open(C.EAR, "w").write("#!/bin/bash\nif [ \"$1\" = --languages ]; then echo en te xx; else echo \"heard $1 $(wc -c)\"; fi\n"); os.chmod(C.EAR, 0o755)
assert ask("ear")["tiny"] == ["en", "te"] and "no Hindi" in no("ear", engine="tinyasr", lang="hi") and "no such choice" in no("ear", lang="zz") and "no such choice" in no("ear", engine="sh")
assert ask("ear", engine="tinyasr", lang="te")["engine"] == "tinyasr" and ask("ear")["lang"] == "te"; w = base64.b64encode(b"RIFF1234").decode(); assert ask("hear", wav=w)["text"] == "heard te 8" and "Nothing was recorded" in no("hear", wav="")
ask("ear", engine="whisper", lang="hi"); got = []; real = C.urllib.request.urlopen; C.urllib.request.urlopen = lambda r, timeout=0: (got.append(r.data), io.BytesIO(b'{"text": " hello [BLANK_AUDIO]"}'))[1]
assert ask("hear", wav=w)["text"] == "hello" and b'name="language"\r\n\r\nhi\r\n' in got[0]; C.urllib.request.urlopen = real
print("ok")
