"""OpenSky's pointer code against a pretend GNOME, on many resolutions and scalings: how many moves are confirmed, and where the pointer really is.   sim.py HELPER"""
import importlib.util, math, os, random, sys, time, types
p = sys.argv[1]; sys.path.insert(0, os.path.dirname(p)); from importlib.machinery import SourceFileLoader
sp = importlib.util.spec_from_loader("portal", SourceFileLoader("portal", p)); m = importlib.util.module_from_spec(sp); sys.dont_write_bytecode = True; sp.loader.exec_module(m)
clock = [100.0]; jobs = []; m.time = types.SimpleNamespace(monotonic=lambda: clock[0])
# Stands in for GLib with a clock of its own, so that waiting takes no time.
class G:
    # Everything else comes from the real GLib.
    def __getattr__(self, k): return getattr(REAL, k)
    # Notes what has to run later instead of waiting for it.
    def timeout_add(self, ms, f): jobs.append([clock[0] + ms / 1000, ms / 1000, f]); return 1
REAL = m.GLib; m.GLib = G()
# Plays 25 pointer moves on a made-up screen, with or without GNOME's fault, and tells how far each one was off.
def run(pw, ph, scale, bug, n=25):
    w, h = round(pw / scale), round(ph / scale); d = m.Desktop.__new__(m.Desktop); r = random.Random(1); true = [5.3, 7.7]; sent = []
    d.origin, d.size, d.node, d.stopping, d.target, d.cursor, d.point, d.shown, d.repeats, d.observed, d.requested, d.pending_move = (1920, 0), (w, h), 1, False, None, None, None, object(), 0, 0, 0, None; d.activity = m.Activity()
    show = lambda: sent.append((clock[0] + .016, (min(pw - 1, int(true[0] * pw / w)), min(ph - 1, int(true[1] * ph / h)))))
    d.stream = types.SimpleNamespace(refresh=show)
    # Moves the made-up pointer the way GNOME would.
    def notify(k, sig, *a):
        if k.endswith("Absolute"): f = (w / pw, h / ph) if bug else (1, 1); true[:] = [a[1] * f[0], a[2] * f[1]]
        else: true[0] += a[0]; true[1] += a[1]
        true[:] = [min(max(true[0], 0), w - .01), min(max(true[1], 0), h - .01)]; show()
    d.notify = notify; d.update(None, (pw, ph), (8, 12), clock[0]); ok, worst = 0, 0
    for _ in range(n):
        x, y = 1920 + r.randrange(w), r.randrange(h); end = []; d.after_move({"x": x, "y": y}, lambda: end.append(1), lambda t: end.append(0)); stop = clock[0] + 3
        while not end and clock[0] < stop:
            clock[0] += .004
            while sent and sent[0][0] <= clock[0]: t, q = sent.pop(0); d.update(None, (pw, ph), q, t)
            for j in jobs[:]:
                if j[0] <= clock[0]:
                    if j[2](): j[0] = clock[0] + j[1]
                    else: jobs.remove(j)
        if end == [1]: ok += 1; worst = max(worst, abs(true[0] - (x - 1920)), abs(true[1] - y))
        jobs.clear(); sent.clear(); clock[0] += 1
    return ok, worst
total = good = 0; far = 0
for bug in (True, False):
    for scale in (1, 1.25, 1.5, 5 / 3, 1.75, 2, 2.5, 3):
        for pw, ph in ((1920, 1080), (2560, 1600), (3840, 2160), (2880, 1800)): k, f = run(pw, ph, scale, bug); total += 25; good += k; far = max(far, f)
    print("GNOME with the jump bug" if bug else "GNOME without it", f"so far {good} of {total} moves confirmed, at most {far:.2f} points off")
print("this laptop's screen:", *run(2560, 1600, 5 / 3, True)); sys.exit(good != total)
