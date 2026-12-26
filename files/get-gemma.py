#!/usr/bin/python3
"""Downloads Google's own compressed Gemma 4 models (QAT, Q4_0) with their photo parts, and checks every file. Can be run again.
Name the ones you want: get-gemma.py E2B E4B 26B-A4B"""
import hashlib, json, os, re, subprocess, sys, urllib.request
M = os.path.expanduser("~/.local/share/llama/models")
for size in sys.argv[1:] or ["E2B", "E4B", "26B-A4B"]:
    # Google's model with its photo part, and the small draft model (made by Unsloth from Google's own) that makes it faster
    files = []
    for repo, want in ((f"google/gemma-4-{size}-it-qat-q4_0-gguf", r".*\.gguf"), (f"unsloth/gemma-4-{size}-it-qat-GGUF", r"MTP/mtp-.*-Q8_0\.gguf")):
        with urllib.request.urlopen(f"https://huggingface.co/api/models/{repo}?blobs=true", timeout=30) as r: files += [(repo, s) for s in json.load(r)["siblings"] if re.fullmatch(want, s["rfilename"])]
    for repo, s in files:
        out = f"{M}/{os.path.basename(s['rfilename'])}"
        if os.path.exists(out): print("already there:", s["rfilename"]); continue
        os.makedirs(M, exist_ok=True); print(f"downloading {s['rfilename']}, {s['size'] / 1e9:.2f} GB", flush=True)
        subprocess.run(["curl", "-fLsS", "-C", "-", "--retry", "8", "--retry-all-errors", "-o", out + ".part", f"https://huggingface.co/{repo}/resolve/main/{s['rfilename']}"], check=True)
        with open(out + ".part", "rb") as f: good = hashlib.file_digest(f, "sha256").hexdigest() == s["lfs"]["sha256"]
        if not good: os.remove(out + ".part"); sys.exit(f"{out} arrived damaged. Run this again.")
        os.rename(out + ".part", out); print("checked:", s["rfilename"], flush=True)
