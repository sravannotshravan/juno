#!/bin/bash
# GNOME shortcuts for OpenSky: Super+Alt+O opens the bar, Super+Alt+Esc stops it. Keeps shortcuts that are already there. Can be run again.
set -euo pipefail
K=org.gnome.settings-daemon.plugins.media-keys; B=/org/gnome/settings-daemon/plugins/media-keys/custom-keybindings; X="$HOME/.local/opt/opensky/opensky --ozone-platform=x11"
add() { local p="$B/$1/"; gsettings set "$K.custom-keybinding:$p" name "$2"; gsettings set "$K.custom-keybinding:$p" command "$3"; gsettings set "$K.custom-keybinding:$p" binding "$4"
  local now; now=$(gsettings get $K custom-keybindings); case $now in *"'$p'"*) ;; "@as []"|"[]") gsettings set $K custom-keybindings "['$p']" ;; *) gsettings set $K custom-keybindings "${now%]}, '$p']" ;; esac; }
add opensky "OpenSky" "$X" "<Super><Alt>o"
add opensky-stop "Stop OpenSky" "$X --stop" "<Super><Alt>Escape"
