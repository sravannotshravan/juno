#!/usr/bin/python3
"""Downloads Nemotron 3.5 Bolt E4B (NVIDIA) and llama.cpp with CUDA, and checks every file. Can be run again."""
import hashlib, json, os, subprocess, sys, tarfile, urllib.request
H = os.path.expanduser("~/.local/share/llama"); TAG = "b13710"
# Asks Hugging Face about a model's files.
def info(u):
    with urllib.request.urlopen(urllib.request.Request(u, headers={"User-Agent": "setup"}), timeout=30) as r: return json.load(r)
# Downloads one file, goes on where it stopped before, and checks its size and fingerprint.
def get(url, out, size, sha):
    if os.path.exists(out): print("already there:", os.path.basename(out)); return
    os.makedirs(os.path.dirname(out), exist_ok=True); print(f"downloading {os.path.basename(out)}, {size / 1e9:.2f} GB", flush=True)
    subprocess.run(["curl", "-fLsS", "-C", "-", "--retry", "8", "--retry-all-errors", "-o", out + ".part", url], check=True)
    with open(out + ".part", "rb") as f: good = hashlib.file_digest(f, "sha256").hexdigest() == sha
    if not good: os.remove(out + ".part"); sys.exit(f"{out} arrived damaged. Run this again.")
    os.rename(out + ".part", out); print("checked:", os.path.basename(out), flush=True)
for repo, name in (("NVIDIA-Nemotron-3.5-Bolt-E4B-4GB", "Nemotron-3.5-Bolt-E4B-Q4_K_M.gguf"), ("NVIDIA-Nemotron-3.5-Bolt-E4B-4GB-DFlash", "Nemotron-3.5-Bolt-E4B-DFlash-BF16.gguf")):
    s = next(x for x in info(f"https://huggingface.co/api/models/nvidia/{repo}?blobs=true")["siblings"] if x["rfilename"] == name)
    get(f"https://huggingface.co/nvidia/{repo}/resolve/main/{name}", f"{H}/models/{name}", s["size"], s["lfs"]["sha256"])
if not os.path.exists(f"{H}/{TAG}/llama-server"):
    A = {a["name"]: a for a in info(f"https://api.github.com/repos/ggml-org/llama.cpp/releases/tags/{TAG}")["assets"]}
    for name in (f"llama-{TAG}-bin-ubuntu-cuda-13.5-x64.tar.gz", f"cudart-llama-{TAG}-bin-ubuntu-cuda-13.5-x64.tar.gz"):
        a = A[name]; f = f"{H}/{name}"; get(a["browser_download_url"], f, a["size"], a["digest"].split(":")[1]); t = f"{H}/{TAG}"
        with tarfile.open(f) as z:
            for m in z.getmembers(): m.name = m.name.split("/", 1)[-1] if m.name.startswith(("llama-", "./llama-", "cudart")) and "/" in m.name else m.name
            z.extractall(t, filter="data")
        os.remove(f)
cur = f"{H}/current"
if not os.path.exists(cur): os.symlink(TAG, cur)
print("llama.cpp:", TAG, "ready" if os.path.exists(cur + "/llama-server") else "is NOT complete")
