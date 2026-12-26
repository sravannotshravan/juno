#!/bin/bash
# OpenCode 2.6.7: the command line version, and the desktop app (sudo).
. "$(dirname "$0")/lib.sh"; C=$HOME/.cache/chitti-setup; U=https://github.com/anomalyco/opencode/releases/download/v2.6.7
if [ -x ~/.local/bin/opencode ]; then echo "already there: opencode $(opencode --version 2>/dev/null | head -1)"; else
  fetch $U/opencode-linux-x64.tar.gz 528ca8f31e1260ac12e3a1898227637fec5254fd0286f0b56dbe740b8ba87217 "$C/opencode-linux-x64.tar.gz"
  T=$(mktemp -d); tar xzf "$C/opencode-linux-x64.tar.gz" -C "$T"; install -D -m 755 "$(find "$T" -name opencode -type f | head -1)" ~/.local/bin/opencode; rm -r "$T"; fi
if [ -e /usr/share/applications/ai.opencode.desktop.desktop ]; then echo "already there: the OpenCode app"; else
  fetch $U/opencode-desktop-linux-amd64.deb f328f3c9c6653a03705f5e2eb962e98198183f3320816abe133cd9c8b94b0d0e "$C/opencode-desktop.deb"; sudo apt install -y "$C/opencode-desktop.deb"; fi
