#!/usr/bin/python3
"""Improves OpenSky 0.9.17 on this laptop. It learns to open more apps (its own list has no Edge or Firefox on Linux), its clicks arrive on scaled screens, and it looks at the newest picture.
Always starts from the untouched copies, app.asar.original and gnome-portal.py.original. Run again after an update of OpenSky, with OpenSky closed.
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
# The helper that sees and clicks on GNOME. It is a file of its own.
HELPER = os.path.dirname(A) + "/app.asar.unpacked/app/gnome-portal.py"
PORTAL = [
    # A jump ends early on a scaled screen, because GNOME divides it by the scaling again. The slide after it is exact. Starting from the shown pointer, as before, adds up rounding.
    ("""    def move(self, target, exactly=True):
        x, y = target
""", """    def move(self, target, exactly=True, again=False):
        x, y = target
        if self.scaled and exactly and not again:
            self.requested = time.monotonic()
            dx, dy = float(x - self.origin[0]), float(y - self.origin[1])
            self.notify("NotifyPointerMotionAbsolute", "(oa{sv}udd)", self.node, dx, dy)
            self.notify("NotifyPointerMotion", "(oa{sv}dd)", dx * (1 - self.size[0] / self.pixels[0]), dy * (1 - self.size[1] / self.pixels[1]))
            self.target = target
            return
"""),
    ("        self.scaled = tuple(size) != tuple(self.size)\n", "        self.scaled = tuple(size) != tuple(self.size)\n        self.pixels = tuple(size)\n        if picture:\n            self.pictured = received\n"),
    # The pointer is shown in whole pixels, which are not whole points on a scaled screen: up to one point apart is the same place.
    ("            and tuple(round(value) for value in self.cursor) == target\n", "            and all(abs(value - wanted) <= 1 for value, wanted in zip(self.cursor, target))\n"),
    ("        moved = not self.scaled or self.fresh_cursor()\n", "        moved, tries = True, 0\n"),
    ("            nonlocal moved, asked, entered\n", "            nonlocal moved, asked, entered, tries\n"),
    ("            if time.monotonic() >= deadline:\n                fail(problem)\n", """            if self.scaled and tries < 3 and self.fresh_cursor() and time.monotonic() >= self.requested + QUIET:
                tries += 1  # it stands still somewhere else: slide from there
                self.move(target, again=True)
                asked = False
                return True
            if time.monotonic() >= deadline:
                fail(problem)
"""),
    # GNOME can be silent for a moment after a jump. Ask again instead of giving up; the check right before the click stays as strict.
    ("            deadline = self.requested + POINTER_TIMEOUT\n", "            deadline = self.requested + 1.2\n"),
    ("""            elif not asked and time.monotonic() >= self.requested + QUIET:
                self.stream.refresh()
                asked = True
""", """            elif time.monotonic() >= max(self.requested, asked or 0) + QUIET:
                self.stream.refresh()
                asked = time.monotonic()
"""),
    # What fills a whole screen goes straight to the monitor, and GNOME then sends no pictures of it. One pixel on top ends that.
    ("class Desktop:\n", '''class Corner:
    """One pixel in the corner of every screen, above everything. Clicks go through it. Without X it does nothing."""

    def __init__(self):
        self.windows, self.shade = [], 0
        try:
            self.x = x = ctypes.CDLL("libX11.so.6")
            fixes, screens = ctypes.CDLL("libXfixes.so.3"), ctypes.CDLL("libXinerama.so.1")
            number, handle = ctypes.c_ulong, ctypes.c_void_p
            x.XOpenDisplay.restype = handle
            x.XDefaultRootWindow.restype = x.XCreateSimpleWindow.restype = fixes.XFixesCreateRegion.restype = number
            self.display = display = handle(x.XOpenDisplay(None))
            if not display:
                return

            class Screen(ctypes.Structure):
                _fields_ = [("number", ctypes.c_int)] + [(n, ctypes.c_short) for n in ("x", "y", "width", "height")]

            class Attributes(ctypes.Structure):
                _fields_ = [("before", number * 4), ("gravity", ctypes.c_int * 3), ("planes", number * 2), ("under", ctypes.c_int), ("masks", ctypes.c_long * 2), ("unmanaged", ctypes.c_int), ("after", number * 2)]

            screens.XineramaQueryScreens.restype = ctypes.POINTER(Screen)
            count = ctypes.c_int()
            found = screens.XineramaQueryScreens(display, ctypes.byref(count))
            unmanaged = Attributes(unmanaged=1)
            for s in found[: count.value]:
                window = number(x.XCreateSimpleWindow(display, number(x.XDefaultRootWindow(display)), s.x + s.width - 1, s.y + s.height - 1, 1, 1, 0, number(0), number(0)))
                x.XChangeWindowAttributes(display, window, number(1 << 9), ctypes.byref(unmanaged))
                fixes.XFixesSetWindowShapeRegion(display, window, 2, 0, 0, number(fixes.XFixesCreateRegion(display, None, 0)))
                x.XMapRaised(display, window)
                self.windows.append(window)
            x.XFlush(display)
        except (OSError, AttributeError, ValueError):
            self.windows = []

    def repaint(self):
        """Something has to change for GNOME to send a picture."""
        self.shade ^= 1
        for window in self.windows:
            self.x.XRaiseWindow(self.display, window)
            self.x.XSetWindowBackground(self.display, window, ctypes.c_ulong(0x111111 + self.shade * 0x010101))
            self.x.XClearWindow(self.display, window)
        if self.windows:
            self.x.XFlush(self.display)


class Desktop:
'''),
    ("            self.size = properties[\"size\"]\n            self.play()\n", "            self.size = properties[\"size\"]\n            self.corner = Corner()\n            self.play()\n"),
    # A still window sends no new picture, so ask for one. Without an answer the last one is the newest.
    ("""        def ready():
            if self.stopping:
                return False
            try:
                if self.bar_shows():
""", """        asked = time.monotonic()
        self.corner.repaint()
        self.stream.refresh()

        def ready():
            if self.stopping:
                return False
            try:
                if self.bar_shows() or (getattr(self, "pictured", 0) <= asked and time.monotonic() < asked + 0.4):
"""),
]
if not os.path.exists(HELPER + ".original"): shutil.copy2(HELPER, HELPER + ".original")
helper = open(HELPER + ".original").read()
for old, new in PORTAL:
    if helper.count(old) != 1: raise SystemExit("gnome-portal.py looks different in this version of OpenSky, so nothing was changed.")
    helper = helper.replace(old, new)
helper = helper.replace("import json\n", "import ctypes\nimport json\n", 1) if "import ctypes\n" not in helper else helper
compile(helper, HELPER, "exec")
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
os.chmod(A + ".new", os.stat(O).st_mode & 0o777); os.replace(A + ".new", A)
with open(HELPER + ".new", "w") as out: out.write(helper)
os.chmod(HELPER + ".new", os.stat(HELPER + ".original").st_mode & 0o777); os.replace(HELPER + ".new", HELPER)
shutil.copy2(os.path.dirname(os.path.abspath(__file__)) + "/drive.js", os.path.expanduser("~/.local/opt/opensky/drive.js")); print("OpenSky can now also open:", ", ".join(APPS))
