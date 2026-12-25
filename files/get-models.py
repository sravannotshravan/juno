#!/usr/bin/python3
"""Downloads the image and video models from Comfy-Org on Hugging Face into ~/ComfyUI/models and checks every file. Can be run again: it goes on where it stopped."""
import hashlib, json, os, subprocess, urllib.request
M = os.path.expanduser("~/ComfyUI/models")
W = {"Z-Image-Turbo": ["diffusion_models/z_image_turbo_int8_convrot", "text_encoders/qwen_3_4b_fp8_mixed", "vae/ae"],
     "Flux-2-Klein-4B": ["diffusion_models/flux-2-klein-4b", "text_encoders/qwen_3_4b_fp4_flux2", "vae/flux2-vae"],
     "Wan_2.2_ComfyUI_Repackaged": ["diffusion_models/wan2.2_ti2v_5B_fp16", "vae/wan2.2_vae"],
     "Wan_2.1_ComfyUI_repackaged": ["text_encoders/umt5_xxl_fp8_e4m3fn_scaled"]}
for repo, files in W.items():
    with urllib.request.urlopen(f"https://huggingface.co/api/models/Comfy-Org/{repo}?blobs=true", timeout=30) as r: info = json.load(r)
    known = {s["rfilename"]: s["lfs"] for s in info["siblings"] if s.get("lfs")}
    for f in files:
        name = f"split_files/{f}.safetensors"; out = f"{M}/{f}.safetensors"; part = out + ".part"
        if os.path.exists(out): print("already there:", f); continue
        os.makedirs(os.path.dirname(out), exist_ok=True); print(f"downloading {f}, {known[name]['size'] / 1e9:.1f} GB", flush=True)
        subprocess.run(["curl", "-fL", "--progress-bar", "-C", "-", "--retry", "8", "--retry-all-errors", "-o", part, f"https://huggingface.co/Comfy-Org/{repo}/resolve/main/{name}"], check=True)
        with open(part, "rb") as h: good = hashlib.file_digest(h, "sha256").hexdigest() == known[name]["sha256"]
        if not good: os.remove(part); raise SystemExit(f"{f} arrived damaged. Run this again.")
        os.rename(part, out); print("checked:", f)
