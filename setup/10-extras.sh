#!/bin/bash
# Optional: the same clock as Windows, and ASUS fan and battery controls. Uses sudo, and asks before each.
. "$(dirname "$0")/lib.sh"
if yes_no "Dual boot with Windows: keep the hardware clock in local time, as Windows does?"; then sudo timedatectl set-local-rtc 1; fi
if grep -qi asus /sys/class/dmi/id/sys_vendor 2>/dev/null; then D=$F/asus/asusctl-local2.deb
  if [ -f "$D" ]; then yes_no "Install asusctl 6.5.0, built for the TUF A14 FA401WV?" && sudo apt install -y "$D" || true
  else echo "asusctl: build version 6.5.0 from github.com/OpenGamingCollective/asusctl with files/asus/asusctl-fa401wv.patch (made for the TUF A14 FA401WV), and save the package as files/asus/asusctl-local2.deb."; fi; fi
