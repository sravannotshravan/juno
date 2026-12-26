#!/bin/bash
# OpenSky 0.9.17: fetches it, checks it, unpacks it (so that its sandbox stays on), fills in the local connection and puts in the fixes. Can be run again.
set -euo pipefail
F=$(cd "$(dirname "$0")" && pwd); O=$HOME/.local/opt/opensky; N=Opensky-0.9.17-linux-x64.AppImage; H=ff7bb4734edd84f80f9c29bf9595f488df0d6f070a77cf98a61171e0f8469a08
if [ ! -x "$O/opensky" ]; then
  T=$(mktemp -d); trap 'rm -rf "$T"' EXIT; cd "$T"
  curl -fLsS --retry 5 -o "$N" "https://github.com/saadkamal/opensky/releases/download/v0.9.17/$N"; echo "$H  $N" | sha256sum -c --quiet
  chmod +x "$N"; "./$N" --appimage-extract >/dev/null; mkdir -p "$(dirname "$O")"; cp -a squashfs-root "$O"; chmod 755 "$O"; echo "unpacked: OpenSky 0.9.17"
else echo "already there: OpenSky"; fi
mkdir -p -m 700 "$HOME/.config/Opensky"; P=$HOME/.config/Opensky/preferences.json; [ -e "$P" ] || install -m 600 "$F/opensky/preferences.json" "$P"
python3 "$F/opensky/patch.py"
mkdir -p "$HOME/.cache"; sed "s#^profile opensky .*#profile opensky $O/opensky flags=(unconfined) {#" "$F/opensky/apparmor-opensky" > "$HOME/.cache/apparmor-opensky"
if [ -e /etc/apparmor.d/opensky ]; then echo "The sandbox rule is there."; else echo "One step needs your password. Run this once, or OpenSky won't start:"; echo "  sudo install -m 644 ~/.cache/apparmor-opensky /etc/apparmor.d/opensky && sudo apparmor_parser -r /etc/apparmor.d/opensky"; fi
