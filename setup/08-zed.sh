#!/bin/bash
# Zed 1.33.0, connected to the local models.
. "$(dirname "$0")/lib.sh"
if [ -x ~/.local/bin/zed ]; then echo "already there: Zed"; else
  C=~/.cache/juno-setup/zed.tar.gz; fetch https://github.com/zed-industries/zed/releases/download/v1.33.0/zed-linux-x86_64.tar.gz 6faf1458d6b77315b9db8d1e5d2ce8d38bf0b0ed31b70d546abc040760da3eba "$C"
  tar xzf "$C" -C ~/.local; mkdir -p ~/.local/bin; ln -sf ~/.local/zed.app/bin/zed ~/.local/bin/zed
  mkdir -p ~/.local/share/applications; sed "s#^TryExec=zed#TryExec=$HOME/.local/zed.app/bin/zed#; s#^Exec=zed#Exec=$HOME/.local/zed.app/bin/zed#; s#^Icon=zed#Icon=$HOME/.local/zed.app/share/icons/hicolor/512x512/apps/zed.png#" ~/.local/zed.app/share/applications/*.desktop > ~/.local/share/applications/dev.zed.Zed.desktop; fi
python3 "$ROOT/setup/connect-apps.py"
