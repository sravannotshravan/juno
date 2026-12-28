#!/bin/bash
# llama.cpp, Gemma 4 (E2B, E4B, 26B), Nemotron Bolt and Qwen3-VL 2B, 36 GB. With --nemochonk also NemoChonk, 38 GB more.
. "$(dirname "$0")/lib.sh"
"$ROOT/install.sh" language
# all-MiniLM-L6-v2 (Apache 2.0), 46 MB: finds earlier chats by their meaning, on the processor. Without it Juno searches by words only.
fetch https://huggingface.co/second-state/All-MiniLM-L6-v2-Embedding-GGUF/resolve/main/all-MiniLM-L6-v2-ggml-model-f16.gguf 797b70c4edf85907fe0a49eb85811256f65fa0f7bf52166b147fd16be2be4662 ~/.local/share/llama/embed/all-MiniLM-L6-v2.gguf
if [ "${1:-}" = --nemochonk ] && [ ! -f ~/.local/state/strata/launch/nemochonk.choices.json ]; then
  space 45; strata launch --family nemochonk --model compact --context 32k --vision cpu --tune skip --access local --port 8080 --save-preset nemochonk --yes --no-tui; strata launch --stop --preset nemochonk; fi
