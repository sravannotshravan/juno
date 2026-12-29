// Runs OpenSky's own driver and model code without its bar, for opensky-calibrate. One JSON request per line in, one answer per line out.
const fs = require("fs"), { spawnSync } = require("child_process"), R = process.argv[2] + "/app/", { gnome } = require(R + "gnome.js"), { CustomGateway } = require(R + "vercel.js");
const driver = gnome({ silent: 600000 }); let b, token = null;
driver.portal.token = { load: () => token, save: (t) => (token = t), clear: () => (token = null) };
// Turns a place from 0 to 1000 into points on the screen.
const at = (s) => ({ x: Math.min(b.x + b.width - 1, Math.round(b.x + (s.x * b.width) / 1000)), y: Math.min(b.y + b.height - 1, Math.round(b.y + (s.y * b.height) / 1000)) });
// Moves to a place and clicks once.
const click = async (s) => { const p = at(s); await driver.move(p); await driver.click(p, "left", 1); };
// Takes a picture of the screen, made smaller, for the model.
const picture = async () => {
  const f = await driver.screenshot(), r = spawnSync("/usr/bin/python3", ["-I", "-c", "import sys,io\nfrom PIL import Image\nw,h=int(sys.argv[1]),int(sys.argv[2]);i=Image.frombytes('RGB',(w,h),sys.stdin.buffer.read(),'raw','BGRX');k=min(1,1920/max(w,h));i=i.resize((round(w*k),round(h*k)),Image.LANCZOS);o=io.BytesIO();i.save(o,'JPEG',quality=85);sys.stdout.buffer.write(o.getvalue())", f.width, f.height], { input: f.image, maxBuffer: 1e8 });
  return "data:image/jpeg;base64," + r.stdout.toString("base64");
};
const ops = {
  // Opens the screen and says how large it is.
  async open(q) { token = q.token || null; await driver.open(); b = await driver.monitor(); const f = await driver.screenshot(); return { ...b, token, pixels: [f.width, f.height] }; },
  // Clicks at a given place.
  async click(q) { await click(q); return {}; },
  ask: (q) => new Promise((done) => {
    let said = null, clicked = null;
    const c = new CustomGateway("", { baseUrl: "http://127.0.0.1:8090/v1", preferences: q.rules, status() {}, arm() {}, cancel() {}, prepare() {}, frame: picture,
      act: async (steps) => { const s = steps.find((x) => x.action === "click"); c.close(); let e = ""; if (s) await click(s).catch((x) => (e = x.message)); done({ clicked: s && { x: s.x, y: s.y }, ...(e && { said: e }) }); return "Executed"; }, done: (t) => done({ said: t }), error: (e) => done({ said: "ERROR " + e }) });
    c.model = q.model; c.ask(q.text);
  }),
};
let rest = "", line = Promise.resolve();
process.stdin.on("data", (d) => { rest += d; for (let i; (i = rest.indexOf("\n")) >= 0; rest = rest.slice(i + 1)) { const q = JSON.parse(rest.slice(0, i)); line = line.then(() => ops[q.op](q)).then((r) => console.log(JSON.stringify({ ok: true, ...r })), (e) => console.log(JSON.stringify({ ok: false, error: e.message }))); } });
process.stdin.on("end", () => { driver.close(); setTimeout(() => process.exit(), 1200); });
