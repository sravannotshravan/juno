#!/usr/bin/python3
"""Downloads Qwen3-VL 2B Instruct with its photo part from Qwen's own page, the same files OpenSky uses for its private AI, and checks them. Can be run again."""
import hashlib, os, subprocess, sys
M = os.path.expanduser("~/.local/share/llama/models")
SRC = "https://huggingface.co/Qwen/Qwen3-VL-2B-Instruct-GGUF/resolve/52d6c8ffea26cc873ac5ad116f8631268d7eb503/"
for name, sha in (("Qwen3VL-2B-Instruct-Q4_K_M.gguf", "089d75c52f4b7ffc56ba998ffc50aae89fcafc755f9e7208aacca281dca6c2ae"), ("mmproj-Qwen3VL-2B-Instruct-F16.gguf", "c3d5afbef5287953acd57b4043d2269456e5761a4eaccb3b71b062996970aea5")):
    out = f"{M}/{name}"
    if os.path.exists(out): print("already there:", name); continue
    os.makedirs(M, exist_ok=True); print("downloading", name, flush=True)
    subprocess.run(["curl", "-fLsS", "-C", "-", "--retry", "8", "--retry-all-errors", "-o", out + ".part", SRC + name], check=True)
    with open(out + ".part", "rb") as f: good = hashlib.file_digest(f, "sha256").hexdigest() == sha
    if not good: os.remove(out + ".part"); sys.exit(f"{out} arrived damaged. Run this again.")
    os.rename(out + ".part", out); print("checked:", name, flush=True)
