#!/bin/bash
# llama.cpp, Gemma 4 (E2B, E4B, 26B), Nemotron Bolt and Qwen3-VL 2B, 36 GB. With --nemochonk also NemoChonk, 38 GB more.
. "$(dirname "$0")/lib.sh"
"$ROOT/install.sh" language
if [ "${1:-}" = --nemochonk ] && [ ! -f ~/.local/state/strata/launch/nemochonk.choices.json ]; then
  space 45; strata launch --family nemochonk --model compact --context 32k --vision cpu --tune skip --access local --port 8080 --save-preset nemochonk --yes --no-tui; strata launch --stop --preset nemochonk; fi
