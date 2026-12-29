// Model downloads go to ComfyUI's own folders, and a note says when a picture waits for the graphics card.
import { app } from "../../scripts/app.js";
import { api } from "../../scripts/api.js";

const MODEL = /\.(safetensors|sft|ckpt|pth|pt|bin|gguf)$/i, HOSTS = ["huggingface.co", "civitai.com", "civitai.red", "github.com"];
const jobs = new Map(); let box;
// Makes an element of the page with a style and text.
const el = (tag, css, text) => { const e = document.createElement(tag); e.style.cssText = css || ""; if (text) e.textContent = text; return e; };
// A number of bytes as readable text.
const gb = n => n >= 1e9 ? (n / 1e9).toFixed(1) + " GB" : Math.round(n / 1e6) + " MB";
// Shows a message in ComfyUI's window.
const say = (severity, summary, detail) => app.extensionManager.toast.add({ severity, summary, detail, life: 8000 });
// Sends a request to the helper.
const post = (p, b) => api.fetchApi(p, { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(b) });
// A link without what follows the question mark.
const bare = u => u.split("?")[0];

// The folder that the open workflow wants a file in, if it names this link.
function wanted(url) { // the folder the open workflow asks for
  let found; const walk = o => { if (found || !o || typeof o !== "object") return; if (o.url && o.directory && bare(String(o.url)) === bare(url)) { found = o.directory; return; } Object.values(o).forEach(walk); };
  try { walk(app.graph.serialize()); } catch { /* no workflow open */ }
  return found;
}
// Draws the list of downloads in the corner.
function draw() {
  box ??= document.body.appendChild(el("div", "position:fixed;right:16px;bottom:16px;z-index:10000;width:330px;display:flex;flex-direction:column;gap:8px;font:13px system-ui,sans-serif"));
  box.id = "laptop-downloads"; box.replaceChildren();
  for (const j of jobs.values()) {
    const c = el("div", "background:#1f2023;color:#eee;border:1px solid #44464c;border-radius:10px;padding:10px 12px;box-shadow:0 4px 16px #0008"), top = el("div", "display:flex;gap:8px;align-items:center");
    const n = el("div", "flex:1;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;font-weight:600", j.filename); n.title = j.filename;
    const x = el("button", "background:none;border:0;color:#aaa;cursor:pointer;font-size:15px", "✕"), on = ["pending", "downloading"].includes(j.status);
    x.title = on ? "Cancel" : "Close"; x.onclick = () => on ? post("/laptop/download/cancel", { id: j.id }) : (jobs.delete(j.id), draw());
    top.append(n, x); c.append(top);
    const f = j.totalBytes ? j.receivedBytes / j.totalBytes : 0;
    if (on) { const b = el("div", "height:5px;background:#3a3c42;border-radius:3px;margin:8px 0 6px;overflow:hidden"); b.append(el("div", `height:100%;width:${f * 100}%;background:#4c9aff`)); c.append(b); }
    c.append(el("div", "color:#b5b7bd;overflow-wrap:anywhere", j.choose ? "Which kind of model is it?" : on ? (j.totalBytes ? `${gb(j.receivedBytes)} of ${gb(j.totalBytes)} · to models/${j.directory}` : "Starting…") : j.status === "completed" ? `Saved in models/${j.directory}` : j.status === "cancelled" ? "Cancelled" : j.error));
    if (j.choose) { const s = el("select", "margin-top:8px;width:100%;padding:5px;background:#2b2d31;color:#eee;border:1px solid #55575e;border-radius:6px"); s.append(el("option", "", "Choose a folder…"), ...j.choose.map(d => el("option", "", d))); s.onchange = () => { if (!s.selectedIndex) return; jobs.delete(j.id); start(j.url, j.filename, s.value, true); }; c.append(s); }
    if (j.status === "error" && !j.choose) { const b = el("button", "margin-top:8px;padding:4px 10px;background:#3a3c42;color:#eee;border:0;border-radius:6px;cursor:pointer", "Try again"); b.onclick = () => { jobs.delete(j.id); start(j.url, j.filename, j.directory, !!j.directory); }; c.append(b); }
    box.append(c);
  }
}
// Takes over news about a download. Finished ones go away after a moment.
function show(j) {
  const was = jobs.get(j.id)?.status; jobs.set(j.id, j); draw();
  if (j.status === "completed" && was !== "completed") { app.extensionManager.command.execute("Comfy.RefreshNodeDefinitions").catch(() => {}); setTimeout(() => { jobs.delete(j.id); draw(); }, 15000); }
  if (j.status === "cancelled") setTimeout(() => { jobs.delete(j.id); draw(); }, 3000);
}
// Asks the helper to download a model, and shows what it answers.
async function start(url, name, directory, chosen) {
  try {
    const r = await post("/laptop/download", { url, name, directory, chosen }), a = await r.json();
    if (r.ok) show(a); else if (a.choose) show({ id: url, url, filename: name, status: "error", choose: a.choose }); else if (a.have) say("info", "Already there", a.error); else show({ id: url, url, filename: name, directory, status: "error", error: a.error });
  } catch (e) { show({ id: url, url, filename: name, directory, status: "error", error: "ComfyUI does not answer." }); }
}
// The file's name if a link downloads a model, otherwise nothing.
function model(a) { // the file's name, if this link downloads a model
  let u; try { u = new URL(a.href); } catch { return; }
  if (u.protocol !== "https:" || !HOSTS.includes(u.hostname)) return;
  const last = decodeURIComponent(u.pathname.split("/").pop());
  if (a.download && MODEL.test(a.download)) return a.download;
  if (MODEL.test(last) && /\/(resolve|releases\/download)\//.test(u.pathname)) return last;
}
const click = HTMLAnchorElement.prototype.click;
HTMLAnchorElement.prototype.click = function () { const n = model(this); if (n) start(this.href, n, wanted(this.href)); else click.call(this); };
document.addEventListener("click", e => { const a = e.target.closest?.("a[href]"), n = a && model(a); if (n) { e.preventDefault(); e.stopPropagation(); start(a.href, n, wanted(a.href)); } }, true);

app.registerExtension({
  name: "laptop.helper",
  // Listens for news from the helper and catches clicks on links to models.
  async setup() {
    api.addEventListener("laptop.download", e => show(e.detail));
    api.addEventListener("laptop.card", e => { if (e.detail.state === "waiting") say("info", "Waiting for the graphics card", "The language model finishes and unloads first. Then your picture starts by itself."); });
    try { for (const j of await (await api.fetchApi("/laptop/downloads")).json()) if (["pending", "downloading"].includes(j.status)) show(j); } catch { /* older server */ }
  },
});
