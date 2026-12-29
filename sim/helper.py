"""Juno's real screen program, for the hidden desktop: only the way in differs. GNOME's own interface instead of the permission window, and apps start inside the hidden desktop."""
import os, subprocess, sys, time
P = os.path.dirname(os.path.abspath(__file__)) + "/../files/bin/qwen-chat-screen"; src = open(P).read(); src = src[:src.rindex("main(); sys.stdout.flush()")]; g = {"__name__": "helper"}; exec(compile(src, P, "exec"), g)
Gio, GLib, Gst, S = g["Gio"], g["GLib"], g["Gst"], g["Screen"]; V = GLib.Variant; RD = "org.gnome.Mutter.RemoteDesktop"; SC = "org.gnome.Mutter.ScreenCast"
# Opens the screens of the hidden desktop directly, because nobody is there to click Share.
def opened(self):
    if self.session: return
    b = self.bus; c = lambda n, p, i, m, v=None: b.call_sync(n, p, i, m, v, None, 0, 8000, None).unpack()
    self.rd = c(RD, "/org/gnome/Mutter/RemoteDesktop", RD, "CreateSession")[0]; i = b.call_sync(RD, self.rd, "org.freedesktop.DBus.Properties", "Get", V("(ss)", (RD + ".Session", "SessionId")), None, 0, 5000, None).unpack()[0]
    s = c(SC, "/org/gnome/Mutter/ScreenCast", SC, "CreateSession", V("(a{sv})", ({"remote-desktop-session-id": V("s", i)},)))[0]; mon = b.call_sync("org.gnome.Mutter.DisplayConfig", "/org/gnome/Mutter/DisplayConfig", "org.gnome.Mutter.DisplayConfig", "GetCurrentState", None, None, 0, 5000, None).unpack(); self.views = []; todo = []
    for l in mon[2]:
        st = c(SC, s, SC + ".Session", "RecordMonitor", V("(sa{sv})", (l[5][0][0], {"cursor-mode": V("u", 1)})))[0]; mode = next(m for m in next(x for x in mon[1] if x[0][0] == l[5][0][0])[1] if m[6].get("is-current")); v = {"node": st, "size": (round(mode[1] / l[2]), round(mode[2] / l[2])), "at": (l[0], l[1]), "sample": None, "new": g["threading"].Event()}; todo.append((st, v))
        b.signal_subscribe(SC, SC + ".Stream", "PipeWireStreamAdded", st, None, 0, lambda *a, v=v: v.__setitem__("pw", a[5].unpack()[0]))
    c(RD, self.rd, RD + ".Session", "Start"); e = time.time() + 6
    while any("pw" not in v for _, v in todo) and time.time() < e: time.sleep(.05)
    for st, v in todo:
        p = Gst.parse_launch(f"pipewiresrc path={v['pw']} always-copy=true ! video/x-raw,format=(string){{BGRx,BGRA,RGBx,RGBA}} ! appsink name=a max-buffers=1 drop=true sync=false emit-signals=true")
        # Keeps the newest picture of the hidden screen.
        def new(sink, v=v): v["sample"] = sink.emit("pull-sample"); v["new"].set(); return Gst.FlowReturn.OK
        p.get_by_name("a").connect("new-sample", new); p.set_state(Gst.State.PLAYING); self.pipe.append(p); self.views.append(v)
    self.session = s; time.sleep(.4)
# Sends a pointer or keyboard event the way the hidden desktop wants it.
def do(self, method, sig, *a):
    m, s, a = {"NotifyPointerMotion": ("NotifyPointerMotionRelative", "(dd)", a), "NotifyPointerMotionAbsolute": ("NotifyPointerMotionAbsolute", "(sdd)", a), "NotifyPointerButton": ("NotifyPointerButton", "(ib)", (a[0], bool(a[-1]))), "NotifyPointerAxisDiscrete": ("NotifyPointerAxisDiscrete", "(ui)", a), "NotifyKeyboardKeysym": ("NotifyKeyboardKeysym", "(ub)", (a[0], bool(a[-1])))}[method]
    self.bus.call_sync(RD, self.rd, RD + ".Session", m, V(s, a), None, 0, 5000, None)
S.open, S.do, S.locked = opened, do, lambda self: False
# Starts a program on its own.
def apart(name, *cmd): subprocess.Popen(cmd, stdin=subprocess.DEVNULL, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, start_new_session=True); return True
g["apart"] = apart; g["TOKEN"] = "/dev/null"; g["main"](); sys.stdout.flush(); os._exit(0)
