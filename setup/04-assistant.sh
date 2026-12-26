#!/bin/bash
# The lock, the links for the phone, mail, the guides and the settings. Then switches the services on.
. "$(dirname "$0")/lib.sh"
"$ROOT/install.sh" files; "$ROOT/install.sh" services; "$ROOT/install.sh" check
