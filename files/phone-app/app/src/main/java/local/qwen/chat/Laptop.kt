package local.qwen.chat

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.staggeredgrid.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.lifecycle.*
import kotlinx.coroutines.*
import org.json.JSONObject

/** One group of readings. The laptop decides what there is to show, so new readings need no new app. */
data class Row3(val name: String, val value: String, val share: Float?)
data class Curve(val name: String, val v: Float, val text: String)
data class Card3(val id: String, val title: String, val sub: String, val value: String, val warn: String, val max: Float, val lines: List<Curve>, val rows: List<Row3>, val bars: List<Float>)
// Reads one card of readings as the laptop sent it.
fun card(o: JSONObject) = Card3(o.getString("id"), o.getString("title"), o.getString("sub"), o.getString("value"), o.getString("warn"), o.getDouble("max").toFloat(),
    o.getJSONArray("lines").objects().map { Curve(it.getString("name"), it.getDouble("v").toFloat(), it.getString("text").ifEmpty { o.getString("value") }) },
    o.getJSONArray("rows").let { a -> (0 until a.length()).map { a.getJSONArray(it) }.map { Row3(it.getString(0), it.getString(1), if (it.length() > 2) it.getDouble(2).toFloat() else null) } },
    o.getJSONArray("bars").let { a -> (0 until a.length()).map { a.getDouble(it).toFloat() } })

/** The laptop's readings. They only flow while this tab is on the screen. */
class Watch(private val m: Model) {
    var cards by mutableStateOf(listOf<Card3>()); var note by mutableStateOf(""); private val past = mutableStateMapOf<String, List<Curve>>(); private var last = 0L
    // The earlier values of a curve.
    fun line(c: Card3, l: Curve) = past[c.id + "/" + l.name] ?: emptyList()
    // Gets the readings once a second while the page is open.
    suspend fun run() {
        if (android.os.SystemClock.elapsedRealtime() - last > 4000) past.clear(); var wait = 1000L  // turning the phone keeps the lines
        while (true) {
            try { m.link.call("stats").collect { e -> withContext(Dispatchers.Main) { val n = e.getJSONArray("cards").objects().map(::card); n.forEach { c -> c.lines.forEach { l -> val k = c.id + "/" + l.name; past[k] = (past[k] ?: emptyList()).plus(l).takeLast(LONG) } }; last = android.os.SystemClock.elapsedRealtime(); cards = n; note = ""; wait = 1000 } } }
            catch (e: Throwable) { note = m.fail(e); if (!m.paired) return; if ("Update Qwen Chat" in note) return; note += " Reconnecting…"; past.clear() }
            delay(wait); wait = minOf(wait * 2, 15_000)
        }
    }
    companion object { const val LONG = 60 }
}

private val quiet @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant

// The page with the live readings of the laptop.
@Composable fun Laptop(m: Model) { val w = m.watch; val life = LocalLifecycleOwner.current
    LaunchedEffect(life) { life.repeatOnLifecycle(Lifecycle.State.STARTED) { w.run() } }
    val old = w.note.isNotEmpty()
    LazyVerticalStaggeredGrid(StaggeredGridCells.Adaptive(300.dp), Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(12.dp, 12.dp, 12.dp, 16.dp), verticalItemSpacing = 10.dp, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (old) item(span = StaggeredGridItemSpan.FullLine) { Text(w.note + if (w.cards.isNotEmpty()) " These are the last readings." else "", Modifier.padding(6.dp), color = MaterialTheme.colorScheme.error) }
        else if (w.cards.isEmpty()) item(span = StaggeredGridItemSpan.FullLine) { Row(Modifier.padding(6.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp); Text("Reading your laptop…", color = quiet) } }
        items(w.cards, { it.id }) { Reading(w, it, old) }
    }
}

// One card with its value, curve and rows.
@Composable private fun Reading(w: Watch, c: Card3, old: Boolean) = Surface(Modifier.fillMaxWidth().graphicsLayer(alpha = if (old) .5f else 1f), RoundedCornerShape(18.dp), MaterialTheme.colorScheme.surfaceContainer) { Column(Modifier.padding(16.dp, 14.dp), Arrangement.spacedBy(8.dp)) {
    Row(verticalAlignment = Alignment.Top) { Column(Modifier.weight(1f)) { Text(c.title, style = MaterialTheme.typography.titleMedium); if (c.sub.isNotEmpty()) Text(c.sub, style = MaterialTheme.typography.bodySmall, color = quiet) }
        if (c.value.isNotEmpty()) Text(c.value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold) }
    if (c.warn.isNotEmpty()) Surface(shape = CircleShape, color = MaterialTheme.colorScheme.errorContainer) { Text("⚠  " + c.warn, Modifier.padding(12.dp, 4.dp), style = MaterialTheme.typography.labelLarge) }
    val top = if (c.max > 0) c.max else maxOf(1f, c.lines.maxOfOrNull { l -> w.line(c, l).maxOfOrNull { it.v } ?: 0f } ?: 0f) * 1.1f  // lines of one card share a scale
    c.lines.forEach { l -> Line(l, w.line(c, l), top, c.max > 0) }
    if (c.bars.isNotEmpty()) Cores(c.bars)
    c.rows.forEach { r -> Column(Modifier.semantics(true) { }, Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { if (r.name.isNotEmpty()) Text(r.name, Modifier.weight(1f), color = quiet, style = MaterialTheme.typography.bodyMedium); Text(r.value, style = MaterialTheme.typography.bodyMedium, textAlign = if (r.name.isEmpty()) null else androidx.compose.ui.text.style.TextAlign.End) }
        r.share?.let { s -> Box(Modifier.fillMaxWidth().height(4.dp).background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape)) { Box(Modifier.fillMaxWidth(s.coerceIn(0f, 1f)).fillMaxHeight().background(MaterialTheme.colorScheme.primary, CircleShape)) } } } }
} }

/** The last minute, newest at the right. Touch it, or slide along it, to read an earlier moment. */
@Composable private fun Line(l: Curve, h: List<Curve>, top: Float, percent: Boolean) { var at by remember { mutableStateOf<Int?>(null) }; val ink = MaterialTheme.colorScheme.primary; val faint = MaterialTheme.colorScheme.outlineVariant; val ground = MaterialTheme.colorScheme.surfaceContainer; val n = Watch.LONG
    val i = at?.let { it - (n - h.size) }?.takeIf { it in h.indices }; val seen = i?.let { h[it] }; val ago = i?.let { h.lastIndex - it } ?: 0
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        if (l.name.isNotEmpty() || seen != null) Row { Text(if (seen != null) listOf(l.name, if (ago == 0) "now" else "$ago s ago").filter { it.isNotEmpty() }.joinToString(", ") else l.name, Modifier.weight(1f), color = quiet, style = MaterialTheme.typography.bodyMedium); Text(seen?.text ?: l.text, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyLarge) }
        Canvas(Modifier.fillMaxWidth().height(if (percent) 56.dp else 40.dp).semantics { contentDescription = "${l.name} over the last minute, now ${l.text}" }
            .pointerInput(Unit) { detectTapGestures(onPress = { at = (it.x / size.width * (n - 1)).toInt(); tryAwaitRelease(); at = null }) }
            .pointerInput(Unit) { detectHorizontalDragGestures({ at = (it.x / size.width * (n - 1)).toInt() }, { at = null }, { at = null }) { p, _ -> at = (p.position.x / size.width * (n - 1)).toInt().coerceIn(0, n - 1) } }) {
            val pad = 4.dp.toPx(); val hi = size.height - pad * 2; val x = { k: Int -> (size.width - pad * 2) * (n - h.size + k) / (n - 1) }; val y = { v: Float -> pad + hi * (1 - (v / top).coerceIn(0f, 1f)) }
            drawLine(faint, Offset(0f, pad + hi), Offset(size.width, pad + hi), 1.dp.toPx())
            if (h.isNotEmpty()) { val p = Path(); h.forEachIndexed { k, c -> if (k == 0) p.moveTo(x(k), y(c.v)) else p.lineTo(x(k), y(c.v)) }
                val f = Path().apply { addPath(p); lineTo(x(h.lastIndex), pad + hi); lineTo(x(0), pad + hi); close() }; drawPath(f, ink.copy(alpha = .1f)); drawPath(p, ink, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                val k = i ?: h.lastIndex; if (i != null) drawLine(faint, Offset(x(k), 0f), Offset(x(k), size.height), 1.dp.toPx()); drawCircle(ground, 6.dp.toPx(), Offset(x(k), y(h[k].v))); drawCircle(ink, 4.dp.toPx(), Offset(x(k), y(h[k].v))) }
        }
    }
}

// A small bar for each core of the processor.
@Composable private fun Cores(b: List<Float>) { val ink = MaterialTheme.colorScheme.primary; val track = MaterialTheme.colorScheme.surfaceContainerHighest
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { Text("Each of the ${b.size} threads", color = quiet, style = MaterialTheme.typography.bodySmall)
        Canvas(Modifier.fillMaxWidth().height(28.dp).semantics { contentDescription = "Busiest thread ${b.max().toInt()}%" }) { val gap = 2.dp.toPx(); val wide = (size.width - gap * (b.size - 1)) / b.size; val r = CornerRadius(2.dp.toPx())
            b.forEachIndexed { k, v -> val x = k * (wide + gap); drawRoundRect(track, Offset(x, 0f), Size(wide, size.height), r); val t = size.height * (v / 100).coerceIn(0f, 1f); if (t > 0) drawRoundRect(ink, Offset(x, size.height - t), Size(wide, t), r) } } } }
