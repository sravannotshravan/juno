#!/bin/bash
# Makes ~/QwenSetup/Juno-setup.pdf from doc.py and bench-all.json, Juno-architecture.pdf from architecture.py, and Juno-technologies.pdf from technologies.py
cd "$(dirname "$0")" && python3 doc.py || exit 1
T=$(mktemp -d); microsoft-edge --headless=new --disable-gpu --no-first-run --user-data-dir="$T" --no-pdf-header-footer --print-to-pdf="$PWD/../Juno-setup.pdf" "file://$PWD/doc.html" >/dev/null 2>&1; rm -r "$T"; pdfinfo ../Juno-setup.pdf | grep -E 'Pages|Title'
python3 architecture.py
python3 technologies.py
# Juno-use-cases.pdf, with its pictures, only when no model is loaded: python3 usecases.py shots && python3 usecases.py
