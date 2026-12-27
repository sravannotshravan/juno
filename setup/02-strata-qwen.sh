#!/bin/bash
# Strata and Qwen4-35B, about 38 GB to download. Saves the settings under the name qwen.
# Pictures are read on the graphics card, at full detail: on the processor Strata shrinks them to a third, and clicks miss. Small prompts are not kept in memory: Juno's looks at the screen would push the chat out. 13766 is Qwen's word "tool": Strata then saves its place before the newest tool result. The screen picture in it is put away at the next step, and a place saved after it is lost, so that the whole chat is read again.
. "$(dirname "$0")/lib.sh"
command -v nvidia-smi >/dev/null && nvidia-smi >/dev/null || die "The NVIDIA driver doesn't work yet. Do step 01 and restart."
if [ ! -x ~/.local/bin/strata ]; then
  T=$(mktemp -d); curl -fsSL https://github.com/Niko1221/Strata/releases/latest/download/install.sh -o "$T/strata-install.sh"
  echo "Strata's own installer is in $T/strata-install.sh. Have a look at it before it runs."
  yes_no "Run it?" || die "Not run. Run it yourself when you like: sh $T/strata-install.sh"; sh "$T/strata-install.sh"
fi
if [ -f ~/.local/state/strata/launch/qwen.choices.json ]; then echo "already there: preset qwen"; else
  space 60; strata launch --family qwen4-35b-a3b --model gsq-rco-iq3_xxs --context 128k --kv q4_0 --vision gpu --drafting dflash2 --tune skip \
    --access local --port 8080 --set STRATA_PREFILL_LAYER_MAJOR=0 --set conversation-cache-min-tokens=1024 --set tail-role-token=13766 --save-preset qwen --yes --no-tui
  strata launch --stop --preset qwen; fi
