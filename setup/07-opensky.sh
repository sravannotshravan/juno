#!/bin/bash
# OpenSky with its fixes, two shortcuts and voice. Asks for sudo once: a rule that lets it keep its sandbox on.
. "$(dirname "$0")/lib.sh"
"$ROOT/install.sh" opensky; "$ROOT/install.sh" voice
if [ ! -e /etc/apparmor.d/opensky ]; then sudo install -m 644 ~/.cache/apparmor-opensky /etc/apparmor.d/opensky; sudo apparmor_parser -r /etc/apparmor.d/opensky; fi
echo "Ready. Super+Alt+O opens it, Super+Alt+Esc stops it."
