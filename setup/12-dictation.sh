#!/bin/bash
# TinyASR by Telegram (Apache 2.0): small and quick speech to text for the laptop window. Builds it from its source, and gets English, Hindi, Tamil, Telugu and more, 0.1 GB.
. "$(dirname "$0")/lib.sh"
D=$HOME/.local/share/tinyasr; R=https://huggingface.co/TelegramMessenger/TinyASR/resolve/688bb321efd4609a4ff1378647faba0a6ce4e48e/models; V=82df8aaa266baacd80f54f80459028dd24e55b31
CARGO=$(command -v cargo || echo "$HOME/.cargo/bin/cargo"); [ -x "$CARGO" ] || die "This step needs Rust. Get it from https://rustup.rs, or: sudo apt install cargo"
space 2; mkdir -p "$D"; B=$(mktemp -d "$HOME/.cache/tinyasr.XXXXXX"); trap 'rm -rf "$B"' EXIT
if [ ! -f "$D/libtinyasr.so" ]; then  # only the code: the whole repository has 2 GB
  git init -q "$B"; git -C "$B" remote add origin https://github.com/dkaraush/tinyasr; git -C "$B" sparse-checkout set src include; git -C "$B" fetch -q --depth 1 --filter=blob:none origin $V; git -C "$B" checkout -q $V
  (cd "$B" && nice "$CARGO" rustc -q --release --features c-api --lib --crate-type cdylib); install -m 755 "$B/target/release/libtinyasr.so" "$D/"
fi
# name and fingerprint of each pack. More languages: the names are on the page of the model, and go here in the same way.
while read -r n s; do [ -f "$D/$n" ] || { fetch "$R/$n.gz" "$s" "$B/$n.gz"; gunzip -c "$B/$n.gz" > "$D/$n.part"; mv "$D/$n.part" "$D/$n"; }; done <<'E'
silero_vad.onnx 4f4fd094f7d05a852d037c5c190c91fd2c0b87047f4f788da63ad7322e7fbc13
en-es-it-pt.tzf 7f2dcfcf16abd076769291aff538afa48ae08697c1ec69b90c7b9896f28b2e20
hi-mr-ur.tzf e3e961db0dfb0fc7508b70015280a1e7aae97d5a458840ca08b7d475e59a94ed
ta-te-kn-ml.tzf 650a602c38c3472f0edc7aed79419fa059dc1b8887dc2e49e2333503add04853
E
say "Done. In Juno on the laptop: Settings, Dictation, TinyASR."
