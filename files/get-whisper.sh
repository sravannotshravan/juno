#!/bin/bash
# Speech to text for OpenSky: builds whisper.cpp 1.9.6 for the processor and fetches the base model, 148 MB, checked. Can be run again.
set -euo pipefail
W=$HOME/.local/share/whisper; V=v1.9.6; M=ggml-base.bin; H=60ed5bc3dd14eea856493d334349b405782ddcaf0028d4b5df4088345fba2efe
mkdir -p "$W"
if [ ! -x "$W/whisper-server" ]; then
  B=$(mktemp -d); trap 'rm -rf "$B"' EXIT
  git clone -q --depth 1 --branch $V https://github.com/ggml-org/whisper.cpp "$B/src"
  cmake -S "$B/src" -B "$B/build" -DCMAKE_BUILD_TYPE=Release -DBUILD_SHARED_LIBS=OFF -DGGML_CUDA=OFF -DGGML_VULKAN=OFF -DWHISPER_BUILD_TESTS=OFF > "$W/build.log" 2>&1
  nice cmake --build "$B/build" --target whisper-server -j 12 >> "$W/build.log" 2>&1
  install -m 755 "$B/build/bin/whisper-server" "$W/whisper-server"; echo "built: whisper-server $V"
else echo "already there: whisper-server"; fi
if [ ! -e "$W/$M" ]; then
  curl -fLsS -C - --retry 8 --retry-all-errors -o "$W/$M.part" "https://huggingface.co/ggerganov/whisper.cpp/resolve/main/$M"
  echo "$H  $W/$M.part" | sha256sum -c --quiet && mv "$W/$M.part" "$W/$M" && echo "checked: $M"
else echo "already there: $M"; fi
