#!/bin/bash
# Sets everything up, step by step. Every step can be run again: what is there is kept.
#   ./setup.sh            show the steps and which are done
#   ./setup.sh 04         run one step (more words go to the step: ./setup.sh 06 --nemochonk)
#   ./setup.sh all        run the steps that are missing, asking before each
cd "$(dirname "$0")"; . setup/lib.sh
STEPS=("01|setup/01-system.sh|NVIDIA driver and Ubuntu packages (sudo)|nvidia-smi && command -v ffmpeg cmake && python3 -c 'import gi'"
"02|setup/02-strata-qwen.sh|Strata and Qwen4-35B, 38 GB|test -f ~/.local/state/strata/launch/qwen.choices.json"
"03|setup/03-opencode.sh|OpenCode, command line and app (sudo)|test -x ~/.local/bin/opencode"
"04|setup/04-assistant.sh|The assistant: lock, phone links, mail, guides|systemctl --user is-active strata-ondemand qwen-chat-link qwen-mail-link"
"05|setup/05-pictures.sh|Pictures and videos, 42 GB|test -f ~/ComfyUI/models/diffusion_models/z_image_turbo_int8_convrot.safetensors"
"06|setup/06-more-models.sh|Gemma, Nemotron and small models, 36 GB (optional)|test -f ~/.local/share/llama/models/gemma-4-E2B_q4_0-it.gguf"
"07|setup/07-opensky.sh|OpenSky with voice (optional, sudo)|test -x ~/.local/opt/opensky/opensky && test -e /etc/apparmor.d/opensky"
"08|setup/08-zed.sh|Zed, a code editor (optional)|grep -q 127.0.0.1:8090 ~/.config/zed/settings.json"
"09|setup/09-phone-app.sh|Build the phone app, Juno|ls Juno-*.apk"
"10|setup/10-extras.sh|Clock for dual boot, ASUS controls (optional, sudo)|false"
"11|setup/11-search.sh|Its own search engine, SearXNG in Docker, 0.2 GB (optional, sudo)|curl -fs -m 3 http://127.0.0.1:8888/healthz"
"12|setup/12-dictation.sh|TinyASR, small and quick dictation, 0.1 GB (optional, needs Rust)|test -f ~/.local/share/tinyasr/libtinyasr.so"
"13|setup/13-skillspector.sh|SkillSpector by NVIDIA, scans skills before you install them, 0.3 GB (optional, needs uv)|test -x ~/.local/bin/skillspector")
row() { IFS='|' read -r n f t c <<< "$1"; if eval "$c" >/dev/null 2>&1; then s=done; else s=""; fi; }
case "${1:-}" in
  "") for x in "${STEPS[@]}"; do row "$x"; printf '  %s  %-5s %s\n' "$n" "$s" "$t"; done; echo; echo "Run one: ./setup.sh 04    All that are missing: ./setup.sh all    Check: ./install.sh check" ;;
  all) for x in "${STEPS[@]}"; do row "$x"; if [ "$s" = done ]; then echo "done: $n $t"; continue; fi; if yes_no "Step $n: $t. Run it now?"; then bash "$f"; fi; done ;;
  *) for x in "${STEPS[@]}"; do row "$x"; if [ "$n" = "$1" ]; then shift; exec bash "$f" "$@"; fi; done; die "There is no step $1." ;;
esac
