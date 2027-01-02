package local.qwen.chat

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.lifecycle.*
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject

private val soft @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
private val small @Composable get() = MaterialTheme.typography.bodySmall
val halt = Color(0xFFC62828)
// Seconds as minutes and seconds.
private fun clock(s: Double) = if (s >= 60) "${(s / 60).toInt()} min ${Math.round(s) % 60} s" else "${Math.round(s)} s"

/** The bar at the top of every page while Juno uses the laptop's screen. */
@Composable fun Using(m: Model, s: JSONObject) = Surface(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer) {
    Row(Modifier.statusBarsPadding().padding(16.dp, 8.dp, 10.dp, 8.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Star(20.dp, turning = true)
        Column(Modifier.weight(1f).clickable(onClickLabel = "Show it") { m.toScreen() }) { Text("Juno is using the screen", style = MaterialTheme.typography.titleSmall); Text((s.optJSONArray("tasks")?.let { "${it.getInt(0)} of ${it.getInt(1)}: " } ?: "") + s.optString("doing"), style = small, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        Button({ m.halt() }, enabled = !m.halting, colors = ButtonDefaults.buttonColors(containerColor = halt, contentColor = Color.White), contentPadding = PaddingValues(14.dp, 6.dp)) { Icon(R.drawable.ic_stop, null); Spacer(Modifier.width(6.dp)); Text("Stop") } } }

/** The test bench. The test runs on the laptop's own screen; bench() in app.js shows the same. */
class Bench(private val m: Model) {
    var d by mutableStateOf<JSONObject?>(null); var note by mutableStateOf(""); var old by mutableStateOf(false); var on by mutableStateOf(""); var every by mutableStateOf(false); var full by mutableStateOf(false); var silent by mutableStateOf(m.set.getBoolean("silent", false))
    // Takes over how the test stands.
    private fun got(r: JSONObject) { val l = r.getJSONArray("models").objects().map { it.getString("id") }; if (on !in l) on = l.firstOrNull() ?: ""; if (r.toString() != d?.toString()) d = r }
    // Asks for that again and again while the page is open.
    suspend fun run() { while (m.paired) { try { got(m.one("bench")) } catch (e: Throwable) { val w = m.fail(e); if ("needs an update" in w || "Unknown" in w) { old = true; return } else if (d == null) note = w }; delay(1800) } }
    // Starts or stops a test, or empties the scoreboard.
    fun go(what: String, vararg q: Pair<String, Any?>) { note = ""; m.viewModelScope.launch { try { got(m.one("bench", "do" to what, *q)) } catch (e: Throwable) { note = m.fail(e) } } }
}

// One finished task with its result.
@Composable private fun Did(t: JSONObject) { val ok = t.getBoolean("ok"); Row(Modifier.fillMaxWidth().padding(vertical = 5.dp).semantics(true) { }, Arrangement.spacedBy(12.dp)) {
    Icon(if (ok) R.drawable.ic_check else R.drawable.ic_close, if (ok) "Solved" else "Missed", Modifier.size(20.dp), if (ok) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error)
    Column(Modifier.weight(1f)) { Text(t.getString("name")); if (t.optString("say").isNotEmpty()) Text(t.getString("say"), style = small, color = soft); if (t.optString("why").isNotEmpty()) Text(t.getString("why"), style = small, color = MaterialTheme.colorScheme.error) }; Text("${clock(t.getDouble("sec"))}, ${t.getInt("steps")} steps", style = small, color = soft) } }
// A coloured icon.
@Composable private fun Icon(id: Int, what: String?, mod: Modifier, c: Color) = androidx.compose.material3.Icon(androidx.compose.ui.res.painterResource(id), what, mod, c)
// A bar from 0 to 1.
@Composable private fun Meter(x: Float) = LinearProgressIndicator({ x.coerceIn(0f, 1f) }, Modifier.fillMaxWidth().padding(top = 6.dp).height(7.dp), color = gold, trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = .14f), drawStopIndicator = {})

// The page of the test bench: the choices, the running test and the scoreboard.
@Composable fun BenchPage(b: Bench, m: Model) { val life = LocalLifecycleOwner.current; LaunchedEffect(life) { life.repeatOnLifecycle(Lifecycle.State.STARTED) { b.run() } }; var sure by remember { mutableStateOf(false) }; var wipe by remember { mutableStateOf(false) }; val d = b.d
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        Text("Juno gets random tasks for practice websites and apps on your laptop, such as booking a hotel, ordering groceries or sorting files, and has to carry them out. Nothing real is touched, and its questions are answered by the test.", color = soft)
        if (b.old) { Text("Juno on the laptop needs an update before you can start a test here.", color = soft); return@Column }
        if (b.note.isNotEmpty()) Text(b.note, Modifier.semantics { liveRegion = LiveRegionMode.Assertive }, color = MaterialTheme.colorScheme.error)
        if (d == null) { if (b.note.isEmpty()) Star(24.dp, turning = true); return@Column }
        val run = d.getJSONObject("run")
        if (run.optBoolean("on")) { val task = run.optString("task"); val i = run.optInt("i"); val n = run.optInt("n")
            Surface(Modifier.fillMaxWidth(), RoundedCornerShape(12.dp), MaterialTheme.colorScheme.surfaceContainerHigh) { Column(Modifier.padding(18.dp, 14.dp), Arrangement.spacedBy(4.dp)) { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) { Star(22.dp, turning = true); Column(Modifier.weight(1f)) { Text(task.ifEmpty { run.optString("model") }, style = MaterialTheme.typography.titleMedium); Text(if (task.isEmpty()) run.optString("doing") else "Task ${i + 1} of $n, with ${run.optString("model")}", style = small, color = soft) }
                Button({ b.go("stop") }, colors = ButtonDefaults.buttonColors(containerColor = halt, contentColor = Color.White)) { Text("Stop") } }; if (run.optString("say").isNotEmpty()) Text("“${run.getString("say")}”", Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyMedium); Meter(i / maxOf(1f, n.toFloat())) } }
            run.optJSONArray("now")?.objects()?.forEach { Did(it) } }
        else { if (run.optString("note").isNotEmpty()) Text(run.getString("note"), color = MaterialTheme.colorScheme.error)
            if (!run.isNull("chat") && run.optString("chat").isNotEmpty()) Surface(Modifier.fillMaxWidth(), RoundedCornerShape(12.dp), MaterialTheme.colorScheme.surfaceContainerHigh) { Column(Modifier.padding(18.dp, 14.dp), Arrangement.spacedBy(6.dp)) { Text("The results are in", style = MaterialTheme.typography.titleMedium); Text("With cards and charts, in a chat of their own. You can ask about them there.", color = soft); Button({ m.toChat(run.getString("chat"), "Test bench") }) { Text("See the results") } } }
            Text("Models", Modifier.padding(top = 6.dp), style = MaterialTheme.typography.titleSmall)
            val ms = d.getJSONArray("models").objects(); listOf(false to "One model", true to "All ${ms.size} models that see pictures, one after the other, with the same tasks").forEach { (v, t) -> Row(Modifier.fillMaxWidth().selectable(b.every == v, role = Role.RadioButton) { b.every = v }.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) { RadioButton(b.every == v, null, Modifier.padding(end = 12.dp)); Text(t) } }
            if (!b.every) { var open by remember { mutableStateOf(false) }; Box(Modifier.padding(start = 34.dp)) { OutlinedButton({ open = true }, Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp)) { Text(ms.find { it.getString("id") == b.on }?.getString("name") ?: "Pick a model", Modifier.weight(1f)); Icon(R.drawable.ic_down, null) }; DropdownMenu(open, { open = false }) { ms.forEach { x -> DropdownMenuItem({ Text(x.getString("name")) }, { b.on = x.getString("id"); open = false }) } } } }
            Text("Tasks", Modifier.padding(top = 6.dp), style = MaterialTheme.typography.titleSmall)
            listOf(false to "Quick, ${d.getInt("quick")} tasks. A few minutes for each model.", true to "Full, ${d.getInt("all")} tasks. About twice as long.").forEach { (v, t) -> Row(Modifier.fillMaxWidth().selectable(b.full == v, role = Role.RadioButton) { b.full = v }.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) { RadioButton(b.full == v, null, Modifier.padding(end = 12.dp)); Text(t) } }
            Text("Where", Modifier.padding(top = 6.dp), style = MaterialTheme.typography.titleSmall)
            listOf(false to "On the laptop's screen. You can watch, but nobody may touch its mouse or keyboard.", true to "Silent. Out of sight, and the laptop stays free to use.").forEach { (v, t) -> Row(Modifier.fillMaxWidth().selectable(b.silent == v, role = Role.RadioButton) { b.silent = v; m.set.edit().putBoolean("silent", v).apply() }.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) { RadioButton(b.silent == v, null, Modifier.padding(end = 12.dp)); Text(t) } }
            Button({ sure = true }, enabled = b.on.isNotEmpty()) { Text("Start the test") } }
        val l = d.getJSONArray("board").objects(); if (l.isNotEmpty()) { Text("Scoreboard", Modifier.padding(top = 14.dp).semantics { heading() }, style = MaterialTheme.typography.titleMedium)
            l.forEachIndexed { i, x -> var open by remember(x.getString("model"), x.getBoolean("full")) { mutableStateOf(false) }; val top = i == 0
                Column(Modifier.fillMaxWidth().clickable(onClickLabel = if (open) "Hide the tasks" else "Show the tasks") { open = !open }.padding(vertical = 8.dp)) { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Surface(Modifier.size(34.dp), CircleShape, if (top) gold else MaterialTheme.colorScheme.surfaceContainerHighest, if (top) Color(0xFF1D1A10) else MaterialTheme.colorScheme.onSurface) { Box(contentAlignment = Alignment.Center) { Text("${i + 1}", fontWeight = FontWeight.Bold) } }
                    Column(Modifier.weight(1f)) { Text(x.getString("model"), style = MaterialTheme.typography.titleSmall); Text(listOfNotNull(if (x.getBoolean("full")) "Full test" else "Quick test", if (x.optBoolean("silent")) "silent" else null, if (x.getBoolean("part")) "stopped early" else null, clock(x.getDouble("sec")), "${x.getDouble("step")} s a step", if (x.getInt("clicks") > 0) "${x.getInt("hits")} of ${x.getInt("clicks")} clicks right" else null).joinToString(", "), style = small, color = soft); Meter(x.getInt("passed") / maxOf(1f, x.getInt("of").toFloat())) }
                    Text("${x.getInt("passed")}/${x.getInt("of")}", style = big(26, -.02f)) }
                    if (open) Column(Modifier.padding(top = 8.dp)) { x.getJSONArray("tasks").objects().forEach { Did(it) } } } }
            TextButton({ wipe = true }) { Text("Clear the scoreboard") } } }
    if (sure) AlertDialog({ sure = false }, { TextButton({ sure = false; b.go("start", "models" to JSONArray(if (b.every) d!!.getJSONArray("models").objects().map { it.getString("id") } else listOf(b.on)), "full" to b.full, "silent" to b.silent) }) { Text("Start") } }, dismissButton = { TextButton({ sure = false }) { Text("Cancel") } }, title = { Text("Start the test?") }, text = { Text(if (b.silent) "It runs in a hidden desktop, and the laptop stays free to use. The model is busy with it, so Juno answers more slowly until it is done." else "Juno takes over the laptop's screen until it is done. Close anything private there first. You can stop it here at any time.") })
    if (wipe) AlertDialog({ wipe = false }, { TextButton({ wipe = false; b.go("clear") }) { Text("Clear", color = MaterialTheme.colorScheme.error) } }, dismissButton = { TextButton({ wipe = false }) { Text("Cancel") } }, title = { Text("Clear the scoreboard?") }, text = { Text("All results are deleted. The chats with results stay.") }) }
