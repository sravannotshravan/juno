# Shared by the setup scripts. Not a script of its own.
set -euo pipefail
ROOT=$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd); F=$ROOT/files; export PATH="$HOME/.local/bin:$PATH"
say() { printf '\n\033[1m%s\033[0m\n' "$*"; }
die() { printf '\033[31m%s\033[0m\n' "$*" >&2; exit 1; }
fetch() { # address, SHA-256, file: downloads and checks. A file that is there and right is kept.
  if [ -f "$3" ] && echo "$2  $3" | sha256sum -c --quiet >/dev/null 2>&1; then echo "already there: $(basename "$3")"; return; fi
  mkdir -p "$(dirname "$3")"; echo "downloading $(basename "$3")"
  curl -fL --progress-bar --retry 5 --retry-all-errors -C - -o "$3.part" "$1"
  echo "$2  $3.part" | sha256sum -c --quiet || { rm -f "$3.part"; die "$(basename "$3") arrived damaged or was changed. Nothing was installed."; }
  mv "$3.part" "$3"; }
yes_no() { local a; [ -t 0 ] || return 1; read -rp "$1 [y/N] " a; [[ $a == [yY]* ]]; }
space() { local g; g=$(df -BG --output=avail "$HOME" | tail -1 | tr -dc 0-9); [ "$g" -ge "$1" ] || die "This step needs about $1 GB of free space, and there are $g GB."; }
[ "$(id -u)" != 0 ] || die "Run this as yourself, not with sudo. The steps that need sudo ask for it."
