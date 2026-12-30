#!/bin/bash
# NVIDIA driver and the Ubuntu packages the rest needs. Uses sudo.
. "$(dirname "$0")/lib.sh"
. /etc/os-release; [ "${ID:-}" = ubuntu ] || die "Made for Ubuntu 26.04. This is ${PRETTY_NAME:-something else}."
[ "$VERSION_ID" = 26.04 ] || echo "Tested on Ubuntu 26.04 only. This is $VERSION_ID, so package names may differ."
sudo apt update
sudo apt install -y git curl ffmpeg cmake build-essential python3-venv python3-pip python3-gi python3-pil python3-cryptography gir1.2-gtk-4.0 gir1.2-adw-1 gir1.2-atspi-2.0 \
  gir1.2-gstreamer-1.0 gir1.2-gst-plugins-base-1.0 gstreamer1.0-pipewire libnotify-bin wl-clipboard kdeconnect zenity unzip
if nvidia-smi >/dev/null 2>&1; then echo "The NVIDIA driver works: $(nvidia-smi --query-gpu=name,driver_version --format=csv,noheader)"
else sudo apt install -y nvidia-driver-620-open linux-modules-nvidia-620-open-generic-hwe-26.04; say "Restart the laptop now, then go on with step 02."; fi
command -v microsoft-edge google-chrome chromium >/dev/null || echo "Also install Microsoft Edge or Google Chrome: the ComfyUI window needs one of them."
