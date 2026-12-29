#!/bin/bash
# Puts the Qwen setup in place. Never uses sudo. A file it would change is kept next to it as NAME.before-setup.
#   ./install.sh files      scripts, settings, app icons, service files
#   ./install.sh comfyui    ComfyUI v0.49.0 with PyTorch, the helper and the workflows
#   ./install.sh models     image and video models, 42 GB, checked after download
#   ./install.sh language   Nemotron Bolt, Gemma 4 E2B, E4B and 26B, Qwen3-VL 2B, and llama.cpp, 36 GB, checked after download
#   ./install.sh voice      speech to text for OpenSky, on the processor, 190 MB
#   ./install.sh opensky    OpenSky: use the laptop by voice or text, 125 MB, with two shortcuts
#   ./install.sh services   switch the services on
#   ./install.sh check      say what is there and what is missing
set -euo pipefail
HERE=$(cd "$(dirname "$0")" && pwd); F=$HERE/files
put() { # source, target, mode: with the home folder filled in
  local t; t=$(mktemp); sed "s#__HOME__#$HOME#g" "$1" > "$t"
  if [ -e "$2" ] && ! cmp -s "$t" "$2" && [ ! -e "$2.before-setup" ]; then cp -p "$2" "$2.before-setup"; fi
  mkdir -p "$(dirname "$2")"; install -m "$3" "$t" "$2"; rm "$t"; }
files() {
  local x
  for x in "$F"/bin/*; do put "$x" "$HOME/.local/bin/$(basename "$x")" 755; done
  for x in "$F"/systemd/*; do put "$x" "$HOME/.config/systemd/user/$(basename "$x")" 644; done
  for x in "$F"/applications/*; do put "$x" "$HOME/.local/share/applications/$(basename "$x")" 644; done
  for x in "$F"/strata-ondemand/*; do put "$x" "$HOME/.local/share/strata-ondemand/$(basename "$x")" 644; done
  for x in "$F"/juno/*; do put "$x" "$HOME/.local/share/juno/$(basename "$x")" 644; done
  for x in "$F"/gnome-shell/juno@local.qwen/*; do put "$x" "$HOME/.local/share/gnome-shell/extensions/juno@local.qwen/$(basename "$x")" 644; done
  # the name at the pointer: GNOME loads it after you log out and in once
  python3 -I - <<'P'
from gi.repository import Gio
s = Gio.Settings.new("org.gnome.shell"); l = s.get_strv("enabled-extensions")
if "juno@local.qwen" not in l: s.set_strv("enabled-extensions", l + ["juno@local.qwen"]); Gio.Settings.sync()
P
  put "$F/ai-memory/clean-run.sh" "$HOME/.local/share/ai-memory/clean-run.sh" 755; put "$F/ai-memory/memory_mcp.py" "$HOME/.local/share/ai-memory/memory_mcp.py" 644
  for x in "$F"/qwen-chat-guide/guides/*; do put "$x" "$HOME/.local/share/qwen-chat-guide/guides/$(basename "$x")" 644; done
  for x in "$F"/qwen-self/guides/*; do put "$x" "$HOME/.local/share/qwen-self/guides/$(basename "$x")" 644; done
  for x in "$F"/opencode/commands/*; do put "$x" "$HOME/.config/opencode/commands/$(basename "$x")" 644; done
  put "$F/opencode/opencode.json" "$HOME/.config/opencode/opencode.json" 600; put "$F/opencode/cli.json" "$HOME/.config/opencode/cli.json" 644
  put "$F/opencode/plugins/memory.ts" "$HOME/.config/opencode/plugins/memory.ts" 644; put "$F/opencode/mail-folder/opencode.json" "$HOME/QwenMail/opencode.json" 644
  [ -e "$HOME/.config/opencode/AGENTS.md" ] || put "$F/opencode/AGENTS.md" "$HOME/.config/opencode/AGENTS.md" 600   # holds your saved memories: never replaced
  mkdir -p "$HOME/.local/share/icons/hicolor/512x512/apps"; cp "$F"/icons/*.png "$HOME/.local/share/icons/hicolor/512x512/apps/"; gtk-update-icon-cache -q -f -t "$HOME/.local/share/icons/hicolor" || true
  python3 -m pip install -q --disable-pip-version-check --upgrade --target "$HOME/.local/share/qwen-mail-link/lib" iroh==2.0.0 segno==1.6.6
  if [ -d "$HOME/ComfyUI" ]; then helper; fi
  echo "Files are in place."; }
helper() {
  put "$F/comfyui/laptop_helper/__init__.py" "$HOME/ComfyUI/custom_nodes/laptop_helper/__init__.py" 644; put "$F/comfyui/laptop_helper/web/laptop.js" "$HOME/ComfyUI/custom_nodes/laptop_helper/web/laptop.js" 644
  local x; for x in "$F"/comfyui/workflows/*; do [ -e "$HOME/ComfyUI/user/default/workflows/$(basename "$x")" ] || put "$x" "$HOME/ComfyUI/user/default/workflows/$(basename "$x")" 644; done; }
comfyui() {
  [ -d "$HOME/ComfyUI" ] || git clone -q --branch v0.49.0 --depth 1 https://github.com/Comfy-Org/ComfyUI.git "$HOME/ComfyUI"
  cd "$HOME/ComfyUI"; [ -d .venv ] || python3 -m venv .venv
  .venv/bin/pip install -q --disable-pip-version-check torch torchvision torchaudio --extra-index-url https://download.pytorch.org/whl/cu132
  .venv/bin/pip install -q --disable-pip-version-check -r requirements.txt
  helper; .venv/bin/python -c "import torch; print('PyTorch', torch.__version__, '- graphics card:', torch.cuda.get_device_name(0) if torch.cuda.is_available() else 'NOT FOUND, check the NVIDIA driver')"; }
services() { systemctl --user daemon-reload; systemctl --user enable --now strata-ondemand.service qwen-mail-link.service qwen-chat-link.service; systemctl --user --no-pager --lines=0 status strata-ondemand qwen-mail-link qwen-chat-link | grep -E '●|Active' || true; }
check() {
  say() { if eval "$2" >/dev/null 2>&1; then echo "  ok       $1"; else echo "  MISSING  $1"; fi; }
  say "NVIDIA driver" "nvidia-smi"; say "Strata" "test -x ~/.local/bin/strata"; say "OpenCode" "command -v opencode || test -x ~/.local/bin/opencode"
  for p in qwen nemochonk; do say "Strata preset $p" "test -f ~/.local/state/strata/launch/$p.choices.json"; done
  say "ComfyUI" "test -x ~/ComfyUI/.venv/bin/python"; say "ComfyUI helper" "test -f ~/ComfyUI/custom_nodes/laptop_helper/__init__.py"
  for m in diffusion_models/z_image_turbo_int8_convrot diffusion_models/flux-2-klein-4b diffusion_models/wan2.2_ti2v_5B_fp16 text_encoders/qwen_3_4b_fp8_mixed text_encoders/qwen_3_4b_fp4_flux2 text_encoders/umt5_xxl_fp8_e4m3fn_scaled vae/ae vae/flux2-vae vae/wan2.2_vae; do say "model $m" "test -f ~/ComfyUI/models/$m.safetensors"; done
  say "llama.cpp" "test -x ~/.local/share/llama/current/llama-server"
  for m in Nemotron-3.5-Bolt-E4B-Q4_K_M gemma-4-E2B_q4_0-it gemma-4-E4B_q4_0-it gemma-4-26B_q4_0-it Qwen3VL-2B-Instruct-Q4_K_M; do say "model $m" "test -f ~/.local/share/llama/models/$m.gguf"; done
  say "self-knowledge" "~/.local/bin/qwen-self ask setup | grep -q ."
  say "Juno on the laptop" "test -x ~/.local/bin/juno && curl -s -o /dev/null http://127.0.0.1:8791/juno"
  say "Juno at the pointer (log out and in once)" "gnome-extensions info juno@local.qwen | grep -q ACTIVE"
  say "phone link library" "test -d ~/.local/share/qwen-mail-link/lib/iroh"
  for s in strata-ondemand qwen-mail-link qwen-chat-link; do say "service $s" "systemctl --user is-active $s"; done
  say "search engine (optional)" "curl -fs -m 3 http://127.0.0.1:8888/healthz"
  say "OpenSky" "test -x ~/.local/opt/opensky/opensky && test -e /etc/apparmor.d/opensky"
  say "speech to text for OpenSky" "test -x ~/.local/share/whisper/whisper-server && systemctl --user is-active opensky-voice.socket"
  say "model service answers" "curl -sf -m 5 http://127.0.0.1:8090/v1/models"; }
case "${1:-}" in files|comfyui|services|check) "$1" ;; models) python3 "$F/get-models.py" ;; language) "$F/get-all-models.sh" ;; opensky) "$F/get-opensky.sh" && "$F/opensky/shortcuts.sh" ;; voice) "$F/get-whisper.sh"; systemctl --user daemon-reload; systemctl --user enable --now opensky-voice.socket ;; *) sed -n '2,10p' "$0" | cut -c3- ;; esac
