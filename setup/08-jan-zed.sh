#!/bin/bash
# Jan 0.8.8 and Zed 1.33.0, both connected to the local models. Say jan or zed to get only one.
. "$(dirname "$0")/lib.sh"; W=${1:-both}
if [ "$W" != zed ]; then
  if [ -e ~/.local/opt/jan/Jan.AppImage ]; then echo "already there: Jan"; else
    fetch https://github.com/janhq/jan/releases/download/v0.8.8/Jan_0.8.8_amd64.AppImage ef98314c0230e3066235fd195ff1ffdf652b85b264bbd9ddf337f99d077c9159 ~/.local/opt/jan/Jan.AppImage; chmod +x ~/.local/opt/jan/Jan.AppImage; fi
  [ -e ~/.local/share/applications/jan.desktop ] || printf '[Desktop Entry]\nType=Application\nName=Jan\nExec=%s\nIcon=Jan-Desktop\nTerminal=false\nCategories=Utility;\n' "$HOME/.local/opt/jan/Jan.AppImage" > ~/.local/share/applications/jan.desktop
  python3 "$ROOT/setup/connect-apps.py" jan; fi
if [ "$W" != jan ]; then
  if [ -x ~/.local/bin/zed ]; then echo "already there: Zed"; else
    C=~/.cache/chitti-setup/zed.tar.gz; fetch https://github.com/zed-industries/zed/releases/download/v1.33.0/zed-linux-x86_64.tar.gz 6faf1458d6b77315b9db8d1e5d2ce8d38bf0b0ed31b70d546abc040760da3eba "$C"
    tar xzf "$C" -C ~/.local; mkdir -p ~/.local/bin; ln -sf ~/.local/zed.app/bin/zed ~/.local/bin/zed
    mkdir -p ~/.local/share/applications; sed "s#^TryExec=zed#TryExec=$HOME/.local/zed.app/bin/zed#; s#^Exec=zed#Exec=$HOME/.local/zed.app/bin/zed#; s#^Icon=zed#Icon=$HOME/.local/zed.app/share/icons/hicolor/512x512/apps/zed.png#" ~/.local/zed.app/share/applications/*.desktop > ~/.local/share/applications/dev.zed.Zed.desktop; fi
  python3 "$ROOT/setup/connect-apps.py" zed; fi
