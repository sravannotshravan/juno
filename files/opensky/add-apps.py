#!/usr/bin/python3
"""Teaches OpenSky 0.9.17 to open more apps on Linux: its own list has no Edge or Firefox there. Always starts from the untouched copy, app.asar.original. Run again after an update of OpenSky, with OpenSky closed.
No terminal and no system tools here: a misheard sentence should not open something that runs commands."""
import hashlib, json, os, shutil, struct
A = os.path.expanduser("~/.local/opt/opensky/resources/app.asar"); O = A + ".original"
APPS = {"edge": ["microsoft-edge-stable"], "firefox": ["firefox"], "whatsapp": ["gtk-launch", "msedge-hnpfjngllnobngcgfapefoaidbinmjnm-Default"], "thunderbird": ["thunderbird"], "steam": ["steam"],
        "zed": [os.path.expanduser("~/.local/zed.app/bin/zed")], "jan": ["gtk-launch", "jan"], "comfyui": ["gtk-launch", "comfyui"], "opencode": ["gtk-launch", "ai.opencode.desktop"],
        "writer": ["libreoffice", "--writer"], "calc": ["libreoffice", "--calc"], "impress": ["libreoffice", "--impress"], "clocks": ["gnome-clocks"], "rhythmbox": ["rhythmbox"], "shotwell": ["shotwell"]}
ALIASES = {"firefox browser": "firefox", "whatsapp web": "whatsapp", "libreoffice writer": "writer", "libreoffice calc": "calc", "libreoffice impress": "impress", "clock": "clocks", "comfy ui": "comfyui", "open code": "opencode"}
CHANGES = {"linux.js": [("  notepad: [\"gnome-text-editor\"],\n};", "  notepad: [\"gnome-text-editor\"],\n  ..." + json.dumps(APPS) + ",\n};")],
           "commands.js": [("const appNames = [...Object.keys(programs), ...folders];", "const appNames = [...Object.keys(programs), ...folders];\nif (process.platform === \"linux\") appNames.push(..." + json.dumps(list(APPS)) + ");"),
                           ("const aliases = {", "const aliases = {\n  ..." + json.dumps(ALIASES) + ","),
                           ("          (platform === \"win32\" && windowsApps.includes(name))))", "          (platform === \"linux\" && appNames.includes(name) && !folders.includes(name)) ||\n          (platform === \"win32\" && windowsApps.includes(name))))")],
           "local-services.js": [('en: "Chrome, Gmail,', 'en: "Chrome, Edge, Firefox, WhatsApp, Gmail,')]}  # helps Whisper hear the names
if not os.path.exists(O): shutil.copy2(A, O)
raw = open(O, "rb").read(); size = struct.unpack("<I", raw[4:8])[0]; n = struct.unpack("<I", raw[12:16])[0]
head = json.loads(raw[16:16 + n]); data = raw[8 + size:]
for name, edits in CHANGES.items():
    f = head["files"]["app"]["files"][name]; text = data[int(f["offset"]):int(f["offset"]) + f["size"]].decode()
    for old, new in edits:
        if text.count(old) != 1: raise SystemExit(f"{name} looks different in this version of OpenSky, so nothing was changed.")
        text = text.replace(old, new)
    b = text.encode(); f["offset"], f["size"] = str(len(data)), len(b); data += b
    if "integrity" in f:
        k = f["integrity"]["blockSize"]; f["integrity"].update(hash=hashlib.sha256(b).hexdigest(), blocks=[hashlib.sha256(b[i:i + k]).hexdigest() for i in range(0, len(b), k)])
h = json.dumps(head, separators=(",", ":")).encode(); pad = -len(h) % 4
with open(A + ".new", "wb") as out: out.write(struct.pack("<4I", 4, 8 + len(h) + pad, 4 + len(h) + pad, len(h)) + h + b"\0" * pad + data)
os.chmod(A + ".new", os.stat(O).st_mode & 0o777); os.replace(A + ".new", A); print("OpenSky can now also open:", ", ".join(APPS))
