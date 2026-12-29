"""Replays Juno's aim on pictures of real screens, with the real model, and says where it lands.
  python3 aim.py FOLDER --collect    copies the failed aims of the last 3 chats there. They show your screen: keep them out of the repository
  python3 aim.py FOLDER [numbers]    replays them; cases.json holds {"file", "target", "at": [x, y] of 1000, or null when it isn't there}, or "boxes": [[left, top, right, bottom], ...] as aimpages.py makes them
"""
import base64, glob, importlib.machinery, importlib.util, io, json, os, re, shutil, sys, time
D = os.path.abspath(sys.argv[1]); os.makedirs(D, mode=0o700, exist_ok=True)
if "--collect" in sys.argv:
    out = []
    for f in sorted(glob.glob(os.path.expanduser("~/.local/share/qwen-chat/chats/*.json")), key=os.path.getmtime, reverse=True)[:3]:
        last, args = None, {}
        for m in json.load(open(f))["ms"]:
            for k in m.get("tool_calls") or []: args[k["id"]] = (k["function"]["name"], json.loads(k["function"]["arguments"] or "{}"))
            if m["role"] != "tool": continue
            n, a = args.get(m["tool_call_id"], ("", {}))
            if not m.get("_ok") and "Could not find" in m["content"] and last: g = f"{len(out):02d}.jpg"; shutil.copy(f"{f[:-5]}/{last}.jpg", f"{D}/{g}"); out.append({"file": g, "target": a.get("target") or a.get("into") or a.get("from"), "at": "?"})
            if m.get("_shot") and n != "screen_zoom": last = m["_shot"]
    json.dump(out, open(D + "/cases.json", "w"), indent=1, ensure_ascii=False); print(len(out), "failed aims"); raise SystemExit
from PIL import Image
os.environ["QWEN_CHAT_DIR"] = D + "/conf"; sys.dont_write_bytecode = True; l = importlib.machinery.SourceFileLoader("juno", os.path.dirname(os.path.abspath(__file__)) + "/../files/bin/qwen-chat-link"); C = importlib.util.module_from_spec(importlib.util.spec_from_loader("juno", l)); l.exec_module(C); C.changed = lambda *a: None
# Stands in for the screen and shows a drawn page.
class Hand:
    # Cuts the asked part out of the page.
    def __call__(s, **q):
        w, h = s.im.size; sh = q["share"]; pw, ph = w * sh, h * (q.get("tall") or sh); l, t = min(max(q["x"] / 1000 * w - pw / 2, 0), w - pw), min(max(q["y"] / 1000 * h - ph / 2, 0), h - ph)
        im = s.im.crop((round(l), round(t), round(l + pw), round(t + ph))); k = min(1.5, 1280 / im.width, 1280 / im.height); im = im.resize((round(im.width * k), round(im.height * k)), Image.LANCZOS); o = io.BytesIO(); im.save(o, "JPEG", quality=85)
        return {"image": base64.b64encode(o.getvalue()).decode(), "box": [l / w * 1000, t / h * 1000, (l + pw) / w * 1000, (t + ph) / h * 1000]}
    # No name at the pointer is needed here.
    def tell(s, *a): pass
C.HAND = Hand(); log = []; real = C.brain
asks = [0]
# Asks the real model, and counts how often and what the check with the red frame said.
def brain(ms, *a, **k): asks[0] += 1; x = real(ms, *a, **k); "red frame" in ms[-1]["content"][1]["text"] and log.append((x.get("content") or "")[:100].replace("\n", " ")); return x
C.brain = brain; T = C.Talk({"id": "0" * 16, "title": "", "model": C.local_models()[0]["id"], "room": 30000, "ms": []}); good = n = bad = looks = 0; t0 = time.time(); only = [int(x) for x in sys.argv[2:]]
for i, c in enumerate(json.load(open(D + "/cases.json"))):
    if only and i not in only: continue
    C.HAND.im = Image.open(f"{D}/{c['file']}").convert("RGB"); log.clear(); s = time.time(); near = c.get("near") or [45, 45]; asks[0] = 0; c.setdefault("at", (b := c["boxes"]) and [round((b[0][0] + b[0][2]) / 2), round((b[0][1] + b[0][3]) / 2)])
    try: p = T.locate({"stop": False, "doing": "", "steer": []}, c["target"])
    except RuntimeError: p = None
    ok = None if c["at"] == "?" else p is None if c["at"] is None else p is not None and any(b[0] - 1 <= p[0] <= b[2] + 1 and b[1] - 1 <= p[1] <= b[3] + 1 for b in c["boxes"]) if c.get("boxes") else p is not None and abs(p[0] - c["at"][0]) <= near[0] and abs(p[1] - c["at"][1]) <= near[1]; n += ok is not None; good += ok is True; bad += ok is False and p is not None; looks += asks[0]
    print({True: "ok   ", False: "MISS " if p is None else "WRONG", None: "     "}[ok], i, "none" if p is None else "%d,%d" % p[:2], "should be", c["at"], f"{time.time() - s:.1f} s", asks[0], "looks", c["target"][:62], "|", " ; ".join(log), flush=True)
if n: print(f"{good} of {n} right, {bad} wrong clicks, {n - good - bad} not found, {time.time() - t0:.0f} s, {looks} looks")
