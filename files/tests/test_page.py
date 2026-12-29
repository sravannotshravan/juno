"""The laptop app's page has no typing mistake that would leave its window empty. A browser reads it, in a folder of its own and without running it."""
import html, json, os, shutil, subprocess, tempfile
D = os.path.dirname(os.path.abspath(__file__)) + "/../juno/"; see = next((x for x in map(shutil.which, ("google-chrome", "microsoft-edge", "chromium")) if x), None)
# What the browser says about a script: ok, or its mistake.
def check(js):
    with tempfile.TemporaryDirectory(ignore_cleanup_errors=True) as t:
        open(t + "/p.html", "w").write("<meta charset=utf-8><body><script>try { new Function(" + json.dumps(js).replace("<", "\\u003c") + "); document.body.textContent = 'READ: ok' } catch (e) { document.body.textContent = 'READ: ' + e }</script>")
        out = subprocess.run([see, "--headless=new", "--disable-gpu", "--no-first-run", "--user-data-dir=" + t + "/u", "--dump-dom", "file://" + t + "/p.html"], capture_output=True, text=True, timeout=40).stdout
    return html.unescape(out.split("READ: ")[1].split("<")[0])
if see:
    assert "SyntaxError" in check("let a = { b: 1 } this.c = 2"); r = check(open(D + "app.js", encoding="utf8").read()); assert r == "ok", r
print("ok" if see else "skipped: no browser here")
