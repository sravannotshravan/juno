#!/bin/bash
# Fetches the language models that are still missing. Goes on where it stopped, also after a restart, and switches itself off when all are there.
F=$HOME/QwenSetup/files; bad=0
python3 -I "$F/get-nemotron.py" || bad=1
python3 -I "$F/get-gemma.py" E2B E4B 26B-A4B || bad=1
python3 -I "$F/get-qwen-vl.py" || bad=1
N=$HOME/Documents/Strata/models/nemochonk; V=NemoChonk-Nano-95B-A7B-Vision.strata
if [ -d "$N" ] && [ ! -e "$N/$V" ]; then
  curl -fLsS -C - --retry 8 --retry-all-errors -o "$N/$V.part" "https://huggingface.co/strata-engine/NemoChonk-Nano-95B-A7B-Preview-Strata/resolve/main/$V" &&
    echo "61441ddcea8bba6e78495407f3e85ce6b2d04b9c15a16012b664d32c4b7259bf  $N/$V.part" | sha256sum -c --quiet && mv "$N/$V.part" "$N/$V" && echo "checked: $V" || bad=1
fi
[ $bad = 0 ] || exit 1
echo "All models are there."; systemctl --user disable qwen-models.service 2>/dev/null; exit 0
