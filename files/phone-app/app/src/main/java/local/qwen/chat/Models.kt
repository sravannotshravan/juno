package local.qwen.chat

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.*
import androidx.compose.foundation.selection.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.focus.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.lifecycle.*
import kotlinx.coroutines.*
import org.json.JSONObject

// A text from the laptop, or nothing if it sent none.
fun JSONObject.word(k: String) = if (isNull(k)) "" else optString(k)
// A number of bytes as readable text.
private fun gb(n: Long) = if (n >= 1e9) String.format(java.util.Locale.ROOT, if (n < 1e10) "%.1f GB" else "%.0f GB", n / 1e9) else "${Math.round(n / 1e6)} MB"
// A large number in words, such as 3 million.
private fun many(n: Long) = if (n >= 1e6) String.format(java.util.Locale.ROOT, "%.1f million", n / 1e6) else if (n >= 1000) "${Math.round(n / 1e3)} thousand" else "$n"

/** The language models on the laptop: what is loaded, and new ones. The laptop does the work; brains() in app.js shows the same. */
class Brains(private val m: Model) {
    class Get(val title: String, val size: Long, val extra: String, val q: Array<Pair<String, Any?>>)
    var d by mutableStateOf<JSONObject?>(null); var note by mutableStateOf(""); private var net = false; var old by mutableStateOf(false); private var busy = false; var trouble by mutableIntStateOf(0); var started by mutableIntStateOf(0)  // these two count up when the page has to show its note or its download
    var kind by mutableStateOf("strata"); var words by mutableStateOf(""); var all by mutableStateOf(false); var shop by mutableStateOf<List<JSONObject>?>(null); var say by mutableStateOf(""); private var shown = ""; private var looking: Job? = null; private var was: String? = null; private var seen = ""
    var versions by mutableStateOf<JSONObject?>(null); var opening by mutableStateOf(""); var get by mutableStateOf<Get?>(null)
    // Shows why something did not work.
    private fun fail(e: Throwable) { note = m.fail(e); net = false; trouble++ }
    /** Asks again and again while the page is open. */
    suspend fun run() { while (m.paired) { load(); if (old) return; delay(2000) }; d = null }
    // Asks how the models and a download stand.
    private suspend fun load() { try { val r = m.one("models"); old = false; if (net) { note = ""; net = false }; if (r.toString() != d?.toString()) d = r
            val s = r.optJSONObject("job")?.word("state") ?: ""; if (was != null && was != s && s == "done") m.hello(); was = s
            val k = r.getJSONArray("models").objects().joinToString { it.getString("id") } + (s == "done"); if (k != seen) { seen = k; pick(kind) }
        } catch (e: Throwable) { val w = m.fail(e); if ("needs an update" in w) { old = true; d = null; note = "" } else if (note.isEmpty() || net) { note = w; net = true } } }
    // Loads, unloads or deletes a model, picks the one for the start, or changes idle unload settings.
    fun go(what: String, model: String? = null, idle: Int? = null, idleFirst: Boolean? = null) { if (busy) return; busy = true; note = ""; m.viewModelScope.launch { try { try { m.one("model_do", *listOfNotNull("do" to what, model?.let { "model" to it }, idle?.let { "idle" to it }, idleFirst?.let { "idle_first" to it }).toTypedArray()) } catch (e: Throwable) { fail(e) }; load() } finally { busy = false } } }
    // Starts a download.
    fun fetch(g: Get) { get = null; note = ""; m.viewModelScope.launch { try { m.one("hub_get", *g.q); load(); started++ } catch (e: Throwable) { fail(e) } } }
    // Shows the versions of a model that can be downloaded.
    fun open(repo: String) { if (opening.isNotEmpty()) return; opening = repo; m.viewModelScope.launch { try { versions = m.one("hub_files", "repo" to repo) } catch (e: Throwable) { fail(e) } finally { opening = "" } } }
    // Searches, after a short pause so that typing doesn't ask for each letter.
    fun find(t: String) { words = t; pick("search", 500) }
    // Changes between the lists of models, and gets the new one.
    fun pick(k: String, wait: Long = 0) { if (k != kind) all = false; kind = k; looking?.cancel(); val w = words.trim(); if (k == "search" && w.isEmpty()) { shop = null; say = ""; shown = ""; return }
        looking = m.viewModelScope.launch { delay(wait); if (shown != k + w) { shop = null; say = "Looking…" }
            try { val r = m.one("hub", "kind" to k, "words" to w); shop = r.getJSONArray(if (k == "strata") "strata" else "list").objects(); say = ""; shown = k + w } catch (e: Throwable) { val x = m.fail(e); shop = null; shown = ""; say = x } } }
}

private val soft @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
private val small @Composable get() = MaterialTheme.typography.bodySmall
// A line with a title, an explanation and something at the end.
@Composable private fun Line(title: String, about: String, off: Boolean = false, end: @Composable RowScope.() -> Unit) = Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
    Column(Modifier.weight(1f).alpha(if (off) .6f else 1f)) { Text(title, style = MaterialTheme.typography.titleSmall); Text(about, style = small, color = soft) }; end() }
/** A button on a card, where a filled one would hardly show in the dark. */
@Composable private fun Plain(t: String, on: Boolean = true, go: () -> Unit) = OutlinedButton(go, enabled = on, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = if (on) 1f else .4f)), colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)) { Text(t) }
@Composable private fun Sure(title: String, text: String, yes: String, close: () -> Unit, go: () -> Unit) = AlertDialog(close, { TextButton({ close(); go() }) { Text(yes, color = MaterialTheme.colorScheme.error) } }, dismissButton = { TextButton(close) { Text("Cancel") } }, title = { Text(title) }, text = { Text(text) })

// The Models page: what is loaded, your models, and new ones to get.
@OptIn(ExperimentalFoundationApi::class)
@Composable fun Brains(b: Brains) { val life = LocalLifecycleOwner.current; LaunchedEffect(life) { life.repeatOnLifecycle(Lifecycle.State.STARTED) { b.run() } }; val d = b.d
    val noteAt = remember { BringIntoViewRequester() }; val jobAt = remember { BringIntoViewRequester() }; val t0 = remember { b.trouble }; val s0 = remember { b.started }
    LaunchedEffect(b.trouble) { if (b.trouble != t0) { delay(80); noteAt.bringIntoView() } }; LaunchedEffect(b.started) { if (b.started != s0) { delay(80); jobAt.bringIntoView() } }
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        Text(b.note, if (b.note.isEmpty()) Modifier.height(0.dp) else Modifier.bringIntoViewRequester(noteAt).semantics { liveRegion = LiveRegionMode.Assertive }, color = MaterialTheme.colorScheme.error)
        if (b.old) { Text("Juno on the laptop needs an update before you can see and change its models here.", color = soft); return@Column }
        if (d == null) { if (b.note.isEmpty()) Star(24.dp, turning = true); return@Column }
        Here(b, d); Text("Get another model", Modifier.padding(top = 14.dp).semantics { heading() }, style = MaterialTheme.typography.titleMedium)
        Box(Modifier.bringIntoViewRequester(jobAt)) { d.optJSONObject("job")?.let { Loading(b, it) } }
        Shop(b)
    }
    b.versions?.let { Versions(b, it) }
    b.get?.let { g -> AlertDialog({ b.get = null }, { TextButton({ b.fetch(g) }) { Text("Download") } }, dismissButton = { TextButton({ b.get = null }) { Text("Cancel") } }, title = { Text("Download this model?") }, text = { Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(10.dp)) {
        Text(g.title, fontWeight = FontWeight.Bold); Text("${gb(g.size)} from Hugging Face. ${gb(d?.optLong("free") ?: 0)} are free on this laptop, and 25 GB have to stay free."); if (g.extra.isNotEmpty()) Text(g.extra, color = soft) } }) } }

/** What is loaded, and the models that are on the laptop. */
@Composable private fun Here(b: Brains, d: JSONObject) { val now = d.word("now"); val free = now == "idle" || now == "none"; val up = d.word("loaded"); val new = d.word("loading"); val l = d.getJSONArray("models").objects(); var gone by remember { mutableStateOf<JSONObject?>(null) }; var open by remember { mutableStateOf(false) }; var idleOpen by remember { mutableStateOf(false) }; var idlePick by remember { mutableStateOf(false) }
    val name = { i: String -> l.find { it.getString("id") == i }?.word("name") ?: i }; val bad = d.word("trouble")
    Surface(Modifier.fillMaxWidth(), RoundedCornerShape(12.dp), MaterialTheme.colorScheme.surfaceContainerHigh) { Row(Modifier.padding(18.dp, 16.dp), Arrangement.spacedBy(16.dp)) {
        Star(28.dp, Modifier.alpha(if (now == "none") .35f else 1f), turning = now in setOf("loading", "unloading", "working", "picture"))
        Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) { Column(Modifier.semantics(true) { liveRegion = LiveRegionMode.Polite }, Arrangement.spacedBy(4.dp)) {
                Text(if (new.isNotEmpty()) name(new) else if (up.isNotEmpty()) name(up) else if (now == "picture") "The image model" else "No model is loaded", style = MaterialTheme.typography.titleMedium)
                val say = when (now) { "loading" -> "Loading. This can take a minute."; "unloading" -> "Unloading."; "working" -> "Working on an answer."; "picture" -> "Making a picture or video."; "idle" -> "Ready, waiting for you."; else -> "The first message loads one by itself." }
                Text(bad.ifEmpty { say + (d.optInt("waiting").let { if (it > 0) " $it waiting." else "" }) + if (now != "idle") "" else if (d.optBoolean("stays")) " It stays until you use it." else if (!d.isNull("goes")) " Unloads by itself in ${maxOf(1, kotlin.math.ceil(d.getDouble("goes") / 60).toInt())} min." else "" }, color = if (bad.isNotEmpty()) MaterialTheme.colorScheme.error else soft, style = MaterialTheme.typography.bodyMedium) }
            if (up.isNotEmpty() && now != "loading") Plain("Unload", free) { b.go("unload") } } } }
    l.forEach { m -> val i = m.getString("id"); val on = i == up; val size = m.optLong("size")
        Line(m.word("name"), listOfNotNull(if (m.optBoolean("photos")) "Sees photos" else "Text only", if (size > 0) gb(size) else null, if (m.optBoolean("added")) "added by you" else null).joinToString(", ")) {
            if (on || i == new) Text(if (on) "Loaded" else "Loading", Modifier.padding(horizontal = 8.dp), color = soft) else FilledTonalButton({ b.go("load", i) }, Modifier.semantics { contentDescription = "Load ${m.word("name")}" }, enabled = free) { Text("Load") }
            if (m.optBoolean("gone")) IconButton({ gone = m }, enabled = !on && i != new) { androidx.compose.material3.Icon(androidx.compose.ui.res.painterResource(R.drawable.ic_delete), "Delete ${m.word("name")}", tint = if (!on && i != new) soft else soft.copy(alpha = .4f)) } } }
    Column(Modifier.padding(top = 8.dp)) { Text("Load when the laptop starts", style = MaterialTheme.typography.titleSmall); Text("It is ready when you sign in. It takes memory from the start, about 14 GB for Qwen4-35B.", style = small, color = soft)
        val boot = d.word("boot").takeIf { x -> l.any { it.getString("id") == x } } ?: ""; Box(Modifier.padding(top = 6.dp)) {
            OutlinedButton({ open = true }, Modifier.fillMaxWidth().semantics { contentDescription = "Load when the laptop starts: " + if (boot.isEmpty()) "None" else name(boot) }, shape = RoundedCornerShape(8.dp), contentPadding = PaddingValues(14.dp, 10.dp)) { Text(if (boot.isEmpty()) "None" else name(boot), Modifier.weight(1f)); androidx.compose.material3.Icon(androidx.compose.ui.res.painterResource(R.drawable.ic_right), null, Modifier.rotate(90f)) }
            DropdownMenu(open, { open = false }) { (listOf("" to "None") + l.map { it.getString("id") to it.word("name") }).forEach { (i, n) -> DropdownMenuItem({ Text(n) }, { open = false; if (i != boot) b.go("boot", i) }, Modifier.semantics { selected = i == boot }, trailingIcon = { if (i == boot) Icon(R.drawable.ic_check, null) }) } } } }
    val idle = d.optInt("idle", 15).coerceIn(1, 1440); val idleFirst = d.optBoolean("idle_first", false)
    Column(Modifier.padding(top = 8.dp)) { Text("Unload when idle", style = MaterialTheme.typography.titleSmall); Text("Minutes without use before a loaded model is unloaded. Default is 15 minutes.", style = small, color = soft)
        val choices = (listOf(5, 10, 15, 30, 60, 120) + idle).distinct().sorted()
        Box(Modifier.padding(top = 6.dp)) {
            OutlinedButton({ idleOpen = true }, Modifier.fillMaxWidth().semantics { contentDescription = "Unload when idle: $idle min" }, shape = RoundedCornerShape(8.dp), contentPadding = PaddingValues(14.dp, 10.dp)) { Text("$idle min", Modifier.weight(1f)); androidx.compose.material3.Icon(androidx.compose.ui.res.painterResource(R.drawable.ic_right), null, Modifier.rotate(90f)) }
            DropdownMenu(idleOpen, { idleOpen = false }) {
                choices.forEach { n -> DropdownMenuItem({ Text("$n min") }, { idleOpen = false; if (n != idle) b.go("idle", idle = n) }, Modifier.semantics { selected = n == idle }, trailingIcon = { if (n == idle) Icon(R.drawable.ic_check, null) }) }
                DropdownMenuItem({ Text("Custom…") }, { idleOpen = false; idlePick = true }) } } }
    Row(Modifier.fillMaxWidth().clickable { b.go("idle", idleFirst = !idleFirst) }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(idleFirst, { b.go("idle", idleFirst = it) })
        Column(Modifier.weight(1f)) { Text("Use this time for the first use too", style = MaterialTheme.typography.titleSmall); Text("When checked, a model loaded when the laptop starts also unloads after this time if unused. When unchecked, it waits indefinitely for its first prompt.", style = small, color = soft) } }
    if (idlePick) { var txt by remember(idle) { mutableStateOf(idle.toString()) }; val v = txt.trim().toIntOrNull(); val ok = v != null && v in 1..1440
        AlertDialog({ idlePick = false }, { TextButton({ idlePick = false; b.go("idle", idle = v) }, enabled = ok) { Text("Save") } }, dismissButton = { TextButton({ idlePick = false }) { Text("Cancel") } }, title = { Text("Unload when idle") }, text = {
            OutlinedTextField(txt, { s -> txt = s.filter { it.isDigit() } }, label = { Text("Minutes (1 to 1440)") }, singleLine = true, isError = txt.isNotEmpty() && !ok, keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)) }) }
    gone?.let { m -> val n = m.word("name"); val go = { b.go("remove", m.getString("id")) }
        Sure("Delete this model?", "$n and its files, ${gb(m.optLong("size"))}, are deleted from this laptop. This can't be undone, but you can download it again." + if (m.optBoolean("eyes")) "\n\nIt is the only model here that sees pictures. Without it, Juno can't use the screen or look at photos." else "", "Delete", { gone = null }, go) } }

/** The one download, running or ended. */
@Composable private fun Loading(b: Brains, j: JSONObject) { val s = j.word("state"); val on = s == "running" || s == "checking"; val size = j.optLong("size"); val done = j.optLong("done"); var sure by remember { mutableStateOf(false) }
    Surface(Modifier.fillMaxWidth(), RoundedCornerShape(12.dp), MaterialTheme.colorScheme.surfaceContainerHigh) { Column(Modifier.padding(18.dp, 14.dp, 10.dp, 10.dp), Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f).padding(end = 8.dp), Arrangement.spacedBy(4.dp)) { Text(j.word("name"), style = MaterialTheme.typography.titleSmall)
        Text(when (s) { "running" -> "Downloading, ${gb(done)} of ${gb(size)}"; "checking" -> "Checking that it arrived whole"; "done" -> "Ready. Load it above, or pick it in a chat."; "stopped" -> "Stopped. It can go on from there."; else -> j.word("trouble") }, style = small, color = if (s == "failed") MaterialTheme.colorScheme.error else soft) }
            if (!on) if (j.optBoolean("part")) IconButton({ sure = true }) { Icon(R.drawable.ic_delete, "Delete what has arrived") } else IconButton({ b.go("drop") }) { Icon(R.drawable.ic_close, "Hide this") } }
        if (on) Little("down", if (s == "checking") "Checking that it arrived whole" else j.word("name"), (done.toFloat() / maxOf(1, size)).coerceIn(.001f, 1f))
        if (on) LinearProgressIndicator({ (done.toFloat() / maxOf(1, size)).coerceIn(0f, 1f) }, Modifier.fillMaxWidth().padding(top = 6.dp, end = 8.dp).height(7.dp), color = gold, trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = .14f), drawStopIndicator = {})
        if (on) Plain("Stop") { b.go("stop") }; if (s == "stopped" || s == "failed") Plain("Go on") { b.go("resume") } } }
    if (sure) Sure("Delete what has arrived?", "The part of ${j.word("name")} that is here is deleted. The next download starts from the beginning.", "Delete", { sure = false }) { b.go("drop") } }

/** One row of words, the same as on the laptop. It scrolls sideways when the letters are large, and the chosen one is always in view. */
@Composable private fun Tabs(l: List<Pair<String, String>>, k: String, pick: (String) -> Unit) { val side = rememberScrollState(); val at = remember { mutableStateMapOf<String, Pair<Int, Int>>() }; val line = gold; val slim = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 390
    LaunchedEffect(k, side.maxValue, at[k]) { at[k]?.let { (x, w) -> side.animateScrollTo((x + w / 2 - side.viewportSize / 2).coerceIn(0, side.maxValue)) } }
    Box(Modifier.fillMaxWidth().horizontalScroll(side)) { Row(Modifier.selectableGroup(), Arrangement.spacedBy(if (slim) 8.dp else 12.dp)) { l.forEach { (i, n) -> val on = i == k
        Box(Modifier.heightIn(min = 48.dp).onPlaced { at[i] = it.positionInParent().x.toInt() to it.size.width }.selectable(on, role = Role.Tab) { pick(i) }, Alignment.Center) {
            Text(n, Modifier.drawBehind { if (on) drawRect(line, Offset(0f, size.height - 3.dp.toPx()), Size(size.width, 3.dp.toPx())) }.padding(vertical = 6.dp), color = if (on) MaterialTheme.colorScheme.onSurface else soft, style = MaterialTheme.typography.labelLarge.let { if (slim) it.copy(fontSize = 13.sp) else it }, softWrap = false, maxLines = 1) } } } } }

/** New models: Strata's own first, then Hugging Face. */
@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable private fun Shop(b: Brains) { val k = b.kind; val l = b.shop; val field = remember { FocusRequester() }; var tapped by remember { mutableStateOf(false) }; val at = remember { BringIntoViewRequester() }; var typing by remember { mutableStateOf(false) }; val focus = androidx.compose.ui.platform.LocalFocusManager.current; val ime = WindowInsets.isImeVisible; val deep = with(androidx.compose.ui.platform.LocalDensity.current) { 640.dp.toPx() }
    LaunchedEffect(typing, ime, l) { if (typing && ime) { delay(350); at.bringIntoView(Rect(0f, 0f, 1f, deep)) } }  // the results stay in view above the keyboard
    Tabs(listOf("strata" to "For Strata", "recommended" to "Recommended", "trending" to "Trending", "search" to "Search"), k) { tapped = it == "search"; b.pick(it) }
    if (k == "search") { OutlinedTextField(b.words, b::find, Modifier.fillMaxWidth().bringIntoViewRequester(at).focusRequester(field).onFocusChanged { typing = it.isFocused }, label = { Text("Find a model on Hugging Face") }, singleLine = true, shape = RoundedCornerShape(10.dp), keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search), keyboardActions = androidx.compose.foundation.text.KeyboardActions { focus.clearFocus() }); LaunchedEffect(Unit) { if (tapped && b.words.isBlank()) field.requestFocus() } }
    if (b.say.isNotEmpty()) Text(b.say, color = soft); if (l == null) return
    Text(if (k == "strata") "Strata supports these itself, and has checked them against this laptop. They are usually the quickest here." else "These run through llama.cpp, not Strata. Anyone can upload to Hugging Face, so prefer makers you know.", style = small, color = soft)
    if (l.isEmpty()) Text("Nothing found.", color = soft)
    (if (k == "strata" && !b.all) l.take(12) else l).forEach { m -> val n = m.word("name"); val by = m.word("by"); val eyes = if (m.optBoolean("photos")) "sees photos" else null
        if (k == "strata") { val here = m.optBoolean("here"); val no = m.word("fit") == "no" && !here; val size = m.optLong("size")
            Line(n, listOfNotNull(if (by.isNotEmpty()) "By $by" else null, gb(size), eyes).joinToString(", ") + ". " + m.word("fits") + ".", no) { if (here) Text("Here", Modifier.padding(horizontal = 8.dp), color = soft)
                else FilledTonalButton({ b.get = Brains.Get(n, size, "Strata may need less, when parts are here already.", arrayOf("id" to m.getString("id"))) }, Modifier.semantics { contentDescription = "Get $n" }, enabled = !no) { Text("Get") } } }
        else { val runs = m.optBoolean("runs", true); val repo = m.getString("repo")
            Line(n, (if (m.word("about").isNotEmpty()) m.word("about") + " " else "") + listOfNotNull("By $by", "${many(m.optLong("downloads"))} downloads", eyes, if (runs) null else "can't run here yet").joinToString(", ") + ".", !runs) { FilledTonalButton({ b.open(repo) }, Modifier.semantics { contentDescription = "Versions of $n" }, enabled = runs && b.opening != repo) { Text("Versions") } } } }
    if (k == "strata" && !b.all && l.size > 12) OutlinedButton({ b.all = true }) { Text("Show all ${l.size}") } }

/** The versions of one model from Hugging Face. */
@Composable private fun Versions(b: Brains, r: JSONObject) { val eye = r.optJSONObject("eye")?.optLong("size") ?: 0; val l = r.getJSONArray("files").objects(); val gated = r.optBoolean("gated"); val runs = r.optBoolean("runs", true); val name = r.word("name"); val lic = r.word("licence")
    AlertDialog({ b.versions = null }, { TextButton({ b.versions = null }) { Text("Cancel") } }, title = { Text(name) }, text = { Column(Modifier.verticalScroll(rememberScrollState())) {
        Text(if (gated) "Its makers want you to accept their terms on Hugging Face first, so Juno can't download it." else if (!runs) "The program that runs models here doesn't know this kind of model yet." else if (l.isEmpty()) "There is no version here that this laptop could use." else if (l.all { it.word("fit") == "no" }) "Every version is too large for this laptop." else "Larger versions answer better, smaller ones faster.", Modifier.padding(bottom = 6.dp), color = soft)
        if (!gated && runs) l.forEach { f -> val no = f.word("fit") == "no"; val size = f.optLong("size") + eye
            Column(Modifier.fillMaxWidth().clickable(!no, role = Role.Button) { b.versions = null; b.get = Brains.Get("$name ${f.word("label")}", size, (if (lic.isNotEmpty()) "Licence: $lic. " else "") + "It runs through llama.cpp, not Strata.", arrayOf("repo" to r.getString("repo"), "file" to f.getString("file"))) }.padding(vertical = 9.dp).alpha(if (no) .6f else 1f)) {
                Text(f.word("label"), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleSmall); if (f.optBoolean("best")) Text("Best for this laptop", color = MaterialTheme.colorScheme.secondary, style = small.copy(fontWeight = FontWeight.SemiBold)); Text("${gb(size)}. ${f.word("fits")}", style = small) } } } }) }
