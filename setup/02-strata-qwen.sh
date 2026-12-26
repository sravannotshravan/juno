#!/bin/bash
# Strata and Qwen4-35B, about 38 GB to download. Saves the settings under the name qwen.
. "$(dirname "$0")/lib.sh"
command -v nvidia-smi >/dev/null && nvidia-smi >/dev/null || die "The NVIDIA driver doesn't work yet. Do step 01 and restart."
if [ ! -x ~/.local/bin/strata ]; then
  T=$(mktemp -d); curl -fsSL https://github.com/Niko1221/Strata/releases/latest/download/install.sh -o "$T/strata-install.sh"
  echo "Strata's own installer is in $T/strata-install.sh. Have a look at it before it runs."
  yes_no "Run it?" || die "Not run. Run it yourself when you like: sh $T/strata-install.sh"; sh "$T/strata-install.sh"
fi
if [ -f ~/.local/state/strata/launch/qwen.choices.json ]; then echo "already there: preset qwen"; else
  space 60; strata launch --family qwen4-35b-a3b --model gsq-rco-iq3_xxs --context 128k --kv q4_0 --vision on --drafting dflash2 --tune skip \
    --access local --port 8080 --set STRATA_PREFILL_LAYER_MAJOR=0 --save-preset qwen --yes --no-tui
  strata launch --stop --preset qwen; fi
