package local.qwen.chat

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import org.json.JSONObject

private val soft @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
// A number of tokens in short form, such as 12k.
private fun k(n: Int) = if (n < 1000) "$n" else if (n < 10_000) String.format(java.util.Locale.US, "%.1fk", n / 1000f) else "${Math.round(n / 1000f)}k"
// How full the chat is, from 0 to 1.
private fun full(c: JSONObject) = (c.optInt("used").toFloat() / maxOf(1, c.optInt("room"))).coerceIn(0f, 1f)

/** How full the model's memory for this chat is, as a small ring. The gap in it is where it gets compacted. */
@Composable fun Ring(m: Pane, open: () -> Unit) { val c = m.ctx ?: return; val f by animateFloatAsState(full(c), tween(600), label = "full"); val at = (c.optInt("at").toFloat() / maxOf(1, c.optInt("room"))).coerceIn(0f, 1f); val back = MaterialTheme.colorScheme.outlineVariant; val ink = MaterialTheme.colorScheme.onSurface; val g = gold; val near = c.optInt("used") > c.optInt("at") * .9f
    TextButton(open, Modifier.heightIn(min = 40.dp).semantics { contentDescription = "Context ${Math.round(full(c) * 100)} percent full" }, contentPadding = PaddingValues(8.dp, 0.dp)) { Canvas(Modifier.size(16.dp)) { val w = 3.dp.toPx(); val s = Stroke(w, cap = StrokeCap.Butt); val o = Offset(w / 2, w / 2); val z = Size(size.width - w, size.height - w)
            drawArc(back, -90f, 360f, false, o, z, style = s); drawArc(if (near) ink else g, -90f, 360 * f, false, o, z, style = s); drawArc(ink, -90 + 360 * at - 9, 18f, false, o, z, style = s) }
        Spacer(Modifier.width(6.dp)); Text("${Math.round(full(c) * 100)}%", color = soft, style = MaterialTheme.typography.labelMedium) } }

/** The context meter: what fills it, how much is left, and the two limits you can move. */
@Composable fun Meter(m: Pane) = Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) { val c = m.ctx; val top = c?.optInt("max") ?: m.m.models.find { it.id == m.model }?.room ?: 0
    Text("Context", style = MaterialTheme.typography.titleMedium); if (top <= 0) { Text("Shown after the first answer.", color = soft, style = MaterialTheme.typography.bodySmall); return@Column }
    if (c != null) { val room = maxOf(1, c.optInt("room")).toFloat(); val at = c.optInt("at"); val used = c.optInt("used"); val ink = MaterialTheme.colorScheme.onSurface; val back = MaterialTheme.colorScheme.surfaceContainerHighest; val own = soft; val g = gold; val pic = MaterialTheme.colorScheme.primary; val f by animateFloatAsState(1f, tween(500), label = "bar")
        Text("${k(used)} of ${k(room.toInt())} tokens, ${Math.round(full(c) * 100)}% full. " + if (used < at) "${k(at - used)} left until it is compacted." else "It is compacted at the next step.", style = MaterialTheme.typography.bodyMedium)
        Canvas(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 6.dp).height(18.dp).semantics { contentDescription = "Context meter" }) { val h = 12.dp.toPx(); val y = (size.height - h) / 2; val clip = Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(0f, y, size.width, y + h, CornerRadius(h / 2))) }
            drawContext.canvas.save(); drawContext.canvas.clipPath(clip); drawRect(back, Offset(0f, y), Size(size.width, h)); val x0 = size.width * at / room; var z = x0 - h; while (z < size.width) { drawLine(own.copy(alpha = .35f), Offset(maxOf(z, x0), y + h - maxOf(0f, x0 - z)), Offset(z + h, y), 1.5.dp.toPx()); z += 6.dp.toPx() }  // the buffer
            var x = 0f; listOf(c.optInt("own") to own, c.optInt("photos") to pic, c.optInt("chat") to g).forEach { (n, col) -> val w = size.width * n / room * f; drawRect(col, Offset(x, y), Size(w, h)); x += w }
            drawContext.canvas.restore(); drawRect(ink, Offset((x0 - 1.dp.toPx()).coerceIn(0f, (size.width - 2.dp.toPx()).coerceAtLeast(0f)), 0f), Size(2.dp.toPx(), size.height)) }
        val dot = @Composable { col: Color, t: String -> Row(verticalAlignment = Alignment.CenterVertically) { Canvas(Modifier.size(8.dp)) { drawCircle(col) }; Spacer(Modifier.width(5.dp)); Text(t, color = own, style = MaterialTheme.typography.bodySmall) } }
        @OptIn(ExperimentalLayoutApi::class) FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) { if (c.optInt("own") > 0) dot(own, "Instructions and tools ${k(c.optInt("own"))}"); if (c.optInt("photos") > 0) dot(pic, "Pictures ${k(c.optInt("photos"))}"); dot(g, "Chat ${k(c.optInt("chat"))}") } }
    if (m.code) { Text("OpenCode compacts by itself when ${k((c?.optInt("room") ?: top) - (c?.optInt("at") ?: top - 12000))} tokens are left.", Modifier.padding(top = 6.dp), color = soft, style = MaterialTheme.typography.bodySmall); return@Column }
    Limits(m.m, top) }
/** The two sliders: how long a chat may get, and when it is compacted. They count for all chats, so they are also in Settings. */
@Composable fun Limits(m: Model, top: Int) = Column(Modifier.fillMaxWidth()) { var bad by remember { mutableStateOf("") }; if (top <= 0) return@Column
    var lim by remember(m.limit, top) { mutableFloatStateOf((if (m.limit in 1 until top) m.limit else top).toFloat()) }; var buf by remember(m.buffer) { mutableFloatStateOf(if (m.buffer > 0) m.buffer else .3f) }; val low = minOf(16000f, top / 2f)
    val line = @Composable { t: String, v: String -> Row(Modifier.fillMaxWidth().padding(top = 10.dp), Arrangement.SpaceBetween) { Text(t); Text(v, color = soft) } }
    line("Context limit", if (lim >= top - 500) "${k(top)}, all it can hold" else k(lim.toInt()))
    Slider(lim, { lim = Math.round(it / 1000) * 1000f; if (lim > top - 1000) lim = top.toFloat() }, Modifier.semantics { contentDescription = "Context limit" }, valueRange = low..top.toFloat(), onValueChangeFinished = { m.setLimit("limit", if (lim >= top - 500) 0 else lim.toInt()) { bad = it } })
    line("Compaction limit", "${Math.round((1 - buf) * 100)}%, at about ${k((lim * (1 - buf)).toInt())}")
    Slider(1 - buf, { buf = 1 - Math.round(it * 20) / 20f }, Modifier.semantics { contentDescription = "Compaction limit" }, valueRange = .4f.. .9f, steps = 9, onValueChangeFinished = { m.setLimit("buffer", buf) { bad = it } })
    Text("${k((lim * buf).toInt())} tokens stay free as the buffer. Both limits count for all your chats, here and on the laptop. Lower limits make long chats quicker, but Juno forgets small details sooner.", color = soft, style = MaterialTheme.typography.bodySmall)
    if (bad.isNotEmpty()) Text(bad, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

/** The big star of an empty page flies to where the small one turns, and becomes it. */
class Flight { var from: Rect? = null; var to by mutableStateOf<Rect?>(null); var ready by mutableStateOf(false); val p = Animatable(1f); val on get() = ready || p.value < 1f; var landed by mutableIntStateOf(0) }
val LocalFlight = staticCompositionLocalOf { Flight() }
// The big star of the greeting flies to its place next to the first answer.
@Composable fun Fly(f: Flight, base: Rect) { val g = gold
    LaunchedEffect(f) { snapshotFlow { f.ready && f.to != null }.collect { if (it) { f.p.snapTo(0f); f.ready = false; f.p.animateTo(1f, tween(720, easing = CubicBezierEasing(.45f, 0f, .1f, 1f))); f.landed++ } } }
    LaunchedEffect(f.ready) { if (f.ready) { kotlinx.coroutines.delay(1500); f.ready = false } }  // nowhere to land: the page went another way
    val a = f.from; if (!f.on || a == null) return
    Canvas(Modifier.fillMaxSize()) { if (!f.on) return@Canvas; val p = if (f.ready) 0f else f.p.value; val b = f.to ?: a; val c = Offset(a.center.x + (b.center.x - a.center.x) * p, a.center.y + (b.center.y - a.center.y) * p) - base.topLeft; val s = a.width * Math.pow((b.width / a.width).toDouble(), p.toDouble()).toFloat()  // shrinks evenly to the eye
        if (!s.isFinite() || s < 1f || !c.x.isFinite() || !c.y.isFinite()) return@Canvas  // a place that is off the screen has no size, and nothing can be drawn with that
        drawCircle(Brush.radialGradient(listOf(g.copy(alpha = .3f), Color.Transparent), c, s * .72f), s * .72f, c); drawContext.canvas.save(); drawContext.transform.rotate(270 * p, c); drawPath(starPath(s, c), g); drawContext.canvas.restore() } }
