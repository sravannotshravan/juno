#!/bin/bash
# Practice for Juno on made-up websites, in a desktop of its own that nobody sees. Your screen, chats, mail and browser are not touched, and its browser can't reach the internet.
set -u; H=$(cd "$(dirname "$0")" && pwd); T=${SIM_DIR:-$(mktemp -d)}; mkdir -p "$T"/{run,data/gnome-shell/extensions,data/applications,config,cache,out}; chmod 700 "$T/run"
cp -r "$H/../files/gnome-shell/juno@local.qwen" "$T/data/gnome-shell/extensions/"
cat > "$T/data/applications/google-chrome.desktop" <<D
[Desktop Entry]
Type=Application
Name=Google Chrome
Exec=/usr/bin/google-chrome --user-data-dir=$T/out/chrome --ozone-platform=wayland --disable-gpu --no-first-run --no-default-browser-check --password-store=basic --disable-sync --disable-extensions --disable-features=HttpsUpgrades,HttpsFirstBalancedModeAutoEnable,Translate --ignore-certificate-errors --test-type --start-maximized "--host-resolver-rules=MAP *.test:80 127.0.0.1:8099,MAP *.test:443 127.0.0.1:8100,MAP * ~NOTFOUND,EXCLUDE 127.0.0.1" %U
Categories=Network;WebBrowser;
MimeType=text/html;x-scheme-handler/http;x-scheme-handler/https;
D
printf '[Desktop Entry]\nType=Application\nName=Claude\nExec=true\n' > "$T/data/applications/com.example.ClaudeDecoy.desktop"
printf '[Default Applications]\nx-scheme-handler/http=google-chrome.desktop\nx-scheme-handler/https=google-chrome.desktop\ntext/html=google-chrome.desktop\n' > "$T/config/mimeapps.list"
openssl req -x509 -newkey rsa:2048 -nodes -days 2 -subj "/CN=*.test" -keyout "$T/out/k.pem" -out "$T/out/c.pem" 2>/dev/null; cat "$T/out/k.pem" "$T/out/c.pem" > "$T/out/cert.pem"  # only for the made-up sites
export PIPEWIRE_RUNTIME_DIR=$XDG_RUNTIME_DIR; unset DISPLAY GNOME_SETUP_DISPLAY; export HOME XDG_RUNTIME_DIR=$T/run XDG_DATA_HOME=$T/data XDG_CONFIG_HOME=$T/config XDG_CACHE_HOME=$T/cache SIM_OUT=$T/out GSETTINGS_BACKEND=keyfile WAYLAND_DISPLAY=wayland-0 XDG_CURRENT_DESKTOP=GNOME
exec dbus-run-session -- bash -c 'gsettings set org.gnome.shell enabled-extensions "[\"juno@local.qwen\"]"; gsettings set org.gnome.shell welcome-dialog-last-shown-version 99; gsettings set org.gnome.desktop.session idle-delay 0
env -u WAYLAND_DISPLAY gnome-shell --headless --virtual-monitor 1600x1000 > "$SIM_OUT/shell.log" 2>&1 & S=$!; sleep 7; python3 "'"$H"'/run.py" "$@"; pkill -f "user-data-dir=$SIM_OUT/chrome"; kill $S; wait $S' bash "$@" 2> "$T/out/err.log"
