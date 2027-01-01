#!/bin/bash
# SkillSpector by NVIDIA (Apache 2.0): scans a skill for hidden instructions and risky code before Juno installs it. Without it, Juno says that nobody checked the skill.
. "$(dirname "$0")/lib.sh"
UV=$(command -v uv || echo "$HOME/.local/bin/uv"); [ -x "$UV" ] || die "This step needs uv. Get it from https://docs.astral.sh/uv/getting-started/installation/"
space 1; "$UV" tool install --python 3.13 "skillspector==2.14.0"; "$HOME/.local/bin/skillspector" --version | head -1
