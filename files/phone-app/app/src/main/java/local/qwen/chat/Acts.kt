package local.qwen.chat

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.*

// ---------- what it is doing, drawn small: the star browses, points, reads, writes, remembers and codes. app.js on the laptop draws the same ----------
private val NAMES = mapOf("web" to "Browsing the web", "computer" to "Using your computer", "read" to "Reading", "write" to "Writing", "remember" to "Remembering", "code" to "Coding", "wait" to "Waiting", "ask" to "Juno has a question")
private const val PI_ = Math.PI.toFloat(); private const val TAU = 2 * PI_; private val PENS = floatArrayOf(50f, 60f, 36f, 56f, 44f)
private fun soft(x: Float) = x.coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }
/** Where the star of a scene is. */
private class At(val x: Float, val y: Float, val size: Float, val turn: Float, val seen: Float = 1f, val behind: Boolean = false)
/** What flies behind the globe: as it is beside it, and faint through it. */
private fun DrawScope.behind(beside: DrawScope.() -> Unit, through: DrawScope.() -> Unit) { val globe = Path().apply { addOval(Rect(Offset.Zero, 25f)) }; clipPath(globe, ClipOp.Difference) { beside() }; clipPath(globe) { through() } }
/** One picture of a scene, with its middle at 0,0. t: seconds. a: how much of it is there. */
private fun DrawScope.draws(kind: String, t: Float, a: Float, ink: Color, gold: Color): At {
    fun c(col: Color, al: Float) = col.copy(alpha = (al * a).coerceIn(0f, 1f))
    fun line(col: Color, al: Float, w: Float, x: Float, y: Float, x2: Float, y2: Float) = drawLine(c(col, al), Offset(x, y), Offset(x2, y2), w, StrokeCap.Round)
    fun box(col: Color, al: Float, w: Float?, x: Float, y: Float, bw: Float, bh: Float, r: Float) = drawRoundRect(c(col, al), Offset(x, y), Size(bw, bh), CornerRadius(r), if (w == null) Fill else Stroke(w))
    when (kind) {
        "web" -> { val r = 25f; val spin = t * .55f; drawCircle(c(ink, .55f), r, Offset.Zero, style = Stroke(1.8f))  // a turning globe, and the star flies around it
            val lat = Path(); for (y in listOf(-11f, 0f, 11f)) { val x = sqrt(r * r - y * y); lat.moveTo(-x, y); lat.quadraticTo(0f, y + 5, x, y) }; drawPath(lat, c(ink, .26f), style = Stroke(1.3f, cap = StrokeCap.Round))
            for (i in 0..3) { val f = ((i / 4f + spin / PI_) % 1f) * PI_; val x = cos(f) * r; drawArc(c(ink, .34f * sin(f).coerceAtLeast(0f).pow(.7f)), if (x > 0) -90f else 90f, 180f, false, Offset(-abs(x), -r), Size(2 * abs(x), 2 * r), style = Stroke(1.3f)) }
            fun at(f: Float): FloatArray { val x = cos(f) * 43; val y = sin(f) * 14; return floatArrayOf(x * .95f + y * .3f, y * .95f - x * .3f, sin(f)) }
            val f = t * 1.7f; val p = List(31) { at(f - it * .05f) }; fun wide(k: Int) = 1.7f * (1 - k / 30f).coerceAtLeast(0f).pow(.8f)
            fun ribbon(from: Int, to: Int, al: Float) { val o = Path(); fun side(k: Int, d: Float, first: Boolean) { val a0 = p[max(0, k - 1)]; val b0 = p[min(30, k + 1)]; val l = hypot(a0[0] - b0[0], a0[1] - b0[1]).coerceAtLeast(.001f); val x = p[k][0] + d * wide(k) * (a0[1] - b0[1]) / l; val y = p[k][1] - d * wide(k) * (a0[0] - b0[0]) / l; if (first) o.moveTo(x, y) else o.lineTo(x, y) }
                for (k in from..to) side(k, 1f, k == from); for (k in to downTo from) side(k, -1f, false); o.close(); drawPath(o, c(gold, al)) }  // one piece, so that no joints show
            var k = 0; while (k < 30) { var e = k; while (e < 30 && (p[e + 1][2] < 0) == (p[k][2] < 0)) e++; val to = min(30, e + 1); val from = k; if (p[k][2] < 0) behind({ ribbon(from, to, .8f) }, { ribbon(from, to, .22f) }) else ribbon(from, to, .8f); k = to }
            return At(p[0][0], p[0][1], 9 + p[0][2] * 1.6f, t * 1.2f, 1f, p[0][2] < 0) }
        "computer" -> { box(ink, .55f, 1.8f, -37f, -31f, 74f, 49f, 5f); line(ink, .55f, 1.8f, -11f, 27f, 11f, 27f); line(ink, .55f, 1.8f, 0f, 18f, 0f, 27f)  // a screen, and the star is the pointer that clicks
            val ps = listOf(-22f to -14f, 18f to -10f, 4f to 7f); val bs = listOf(floatArrayOf(-30f, -20f, 16f, 12f), floatArrayOf(5f, -20f, 25f, 20f), floatArrayOf(-9f, 3f, 26f, 8f)); val u = t / 1.25f; val i = floor(u).toInt() % 3; val f = u - floor(u)
            bs.forEachIndexed { k, b -> box(ink, .15f, null, b[0], b[1], b[2], b[3], 3f); val on = if (k == i) soft((f - .56f) / .1f) else if (k == (i + 2) % 3) 1 - soft(f / .3f) else 0f; if (on > 0) box(gold, .62f * on, null, b[0], b[1], b[2], b[3], 3f) }
            val g = soft(f / .5f); val (x0, y0) = ps[(i + 2) % 3]; val (x1, y1) = ps[i]; val tap = sin(soft((f - .5f) / .18f) * PI_); val k = (f - .56f) / .4f; if (k > 0 && k < 1) drawCircle(c(gold, .8f * (1 - k)), 6 + 13 * soft(k), Offset(x1, y1), style = Stroke(2 * (1 - k) + .4f))
            return At(x0 + (x1 - x0) * g, y0 + (y1 - y0) * g - sin(g * PI_) * 7, 9.5f - tap * 3, (g + i) * PI_ / 2) }
        "write", "read" -> { val w = kind == "write"; val u = t / (if (w) 1.15f else .9f); val n = floor(u).toInt(); val f = u - n; val go = if (w) soft(f / .74f) * .5f + min(1f, f / .74f) * .5f else soft(f / .74f); val back = soft((f - .74f) / .26f)
            fun len(k: Int) = PENS[Math.floorMod(k, 5)] * 1.25f
            val l = -36f  // lines appear behind the star, or are there and light up under it
            for (k in n - 3..n + (if (w) 0 else 3)) { val y = (k - n - back) * 13 + 6; val e = l + len(k); val edge = min(soft((y + 35) / 12), soft((35 - y) / 12)); val now = k == n; if (!w || !now) line(ink, .3f * edge, 4f, l, y, e, y) else if (back > 0) line(ink, .3f * edge * back, 4f, l, y, e, y)
                if (now || k == n - 1 && !w) { val x = if (now) l + len(k) * go else e; val al = if (now) 1 - back * (if (w) .7f else .5f) else .5f * (1 - soft(f / .5f)); if (x > l + .5f && al > 0) line(gold, al * edge * .95f, 4f, l, y, x, y) } }
            return At((l + len(n) * go) * (1 - back) + l * back + 7 * (1 - back), 6 - (if (w) 4 + (if (f < .74f) abs(sin(t * 13)) * 1.6f else 0f) else 0f) - sin(back * PI_) * 5, 8.5f, (go + back) * PI_ / 2) }
        "remember" -> { (0..5).map { i -> val f = -t * .62f + i * TAU / 6; cos(f) * 43 to sin(f) }.sortedBy { it.second }.forEach { (x, z) -> val s = .62f + .3f * (z + 1) / 1.35f; val on = soft((z - .72f) / .26f); val y = 9 + z * 12 - on * 3; val w = 22 * s; val h = 16 * s  // earlier cards come round from behind, and the one in front lights up
                box(ink, .16f + .3f * (z + 1) / 2, 1.5f, x - w / 2, y - h / 2, w, h, 3 * s); if (on > 0) { box(gold, on * .95f, 1.8f, x - w / 2, y - h / 2, w, h, 3 * s); box(gold, on * .16f, null, x - w / 2, y - h / 2, w, h, 3 * s) }
                for ((q, e) in listOf(-.17f to .3f, .17f to .1f)) line(if (on > .5f) gold else ink, (.14f + .3f * (z + 1) / 2) * (1 + on * .8f), 1.6f * s, x - w * .3f, y + h * q, x + w * e, y + h * q)
                if (on > 0) for (k in 0..2) { val g = (t * 1.1f + k / 3f) % 1f; val e = soft(g); drawCircle(c(gold, on * sin(g * PI_) * .9f), 1.7f, Offset(x * (1 - e), (y - h / 2) * (1 - e) - 17 * e)) } }
            return At(0f, -18f, 11 + sin(t * 2.6f) * .9f, -t * .8f) }
        "ask" -> { val u = t / 3.6f; val f = u - floor(u); val p = soft(f / .3f); val e = soft((f - .84f) / .16f); val line = Path().apply { moveTo(-11f, -15f); cubicTo(-11f, -30f, 12f, -31f, 12f, -15.5f); cubicTo(12f, -5f, 0f, -5f, 0f, 6.5f) }; val m = PathMeasure().apply { setPath(line, false) }  // a question mark draws itself, and the star is its dot
            if (p > e) drawPath(Path().also { m.getSegment(m.length * e, m.length * p, it, true) }, c(ink, .78f), style = Stroke(5.4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            val hop = sin(((f - .27f) / .2f).coerceIn(0f, 1f) * PI_); return At(0f, 21f - hop * 4, 8.6f + hop * 2.4f, t * 1.5f) }
        "wait" -> { val u = t / 3.8f; val n = floor(u).toInt(); val f = u - n; val p = min(1f, f / .8f); val flip = soft((f - .8f) / .2f) * PI_; val left = 23 * sqrt(1 - p); val up = 23 - left  // an hourglass: the sand runs through the star, and then it turns over
            val glass = Path().apply { moveTo(-15f, -24f); cubicTo(-15f, -10f, -2.6f, -7f, -2.6f, 0f); cubicTo(-2.6f, 7f, -15f, 10f, -15f, 24f); lineTo(15f, 24f); cubicTo(15f, 10f, 2.6f, 7f, 2.6f, 0f); cubicTo(2.6f, -7f, 15f, -10f, 15f, -24f); close() }
            rotate(flip * 180 / PI_, Offset.Zero) { clipPath(glass) { drawRect(c(gold, .62f), Offset(-20f, -left), Size(40f, left)); drawRect(c(gold, .62f), Offset(-20f, 24 - up), Size(40f, up + 1)) }
                if (p < 1) for (k in 0..3) { val g = (t * 1.7f + k / 4f) % 1f; val y = 4 + g * g * (18 - up); if (y < 23 - up) drawCircle(c(gold, .95f * soft(p / .06f) * soft((1 - p) / .06f)), 1.15f, Offset(sin(k * 2.4f) * .8f, y)) }
                drawPath(glass, c(ink, .55f), style = Stroke(1.8f, join = StrokeJoin.Round)); for (y in listOf(-26.5f, 26.5f)) drawLine(c(ink, .6f), Offset(-18f, y), Offset(18f, y), 2.8f, StrokeCap.Round) }
            return At(0f, 0f, 7.6f + sin(t * 5) * .5f, flip + n * PI_) }
        "code" -> { val u = t / 1.05f; val n = floor(u).toInt(); val f = u - n; val q = min(1f, f / .5f); val k = 1 - (1 - q).pow(3); val push = sin(((f - .12f) / .6f).coerceIn(0f, 1f) * PI_) * 4.5f  // brackets that breathe, with the star turning between them and bits flying out
            for (d in listOf(-1f, 1f)) { val x = d * (35 + push); drawPath(Path().apply { moveTo(x, -16f); lineTo(x + d * 13, 0f); lineTo(x, 16f) }, c(ink, .62f), style = Stroke(3.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
            for (i in 0..5) { val d = if (i % 2 == 1) 1f else -1f; val y = listOf(-12f, -6f, 0f, 6f, 12f, 1f)[(i + n) % 6]; val g = ((f - i * .035f) / .62f).coerceIn(0f, 1f); if (g <= 0 || g >= 1) continue; val e = 1 - (1 - g).pow(2); val x = d * (9 + e * 21); val w = 3f + (i * 7 + n) % 5; line(gold, sin(g * PI_) * .9f, 2.6f, x, y * (.4f + .6f * e), x + d * w * (1 - g * .4f), y * (.4f + .6f * e)) }
            return At(0f, 0f, 13 * (1 + sin(q * PI_) * .16f), (n + k) * PI_ / 2) } }
    val u = t / 2.6f; val f = soft(min(1f, (u - floor(u)) / .7f)); return At(0f, 0f, 13 * (1 - .28f * sin(f * PI_)), (f + floor(u)) * PI_) }

/** The star and what it is doing. Short gaps between two steps don't make it jump, and one scene turns into the next. */
@Composable private fun Stage(want: String, hide: Boolean, mod: Modifier, turned: (String) -> Unit) { val ink = MaterialTheme.colorScheme.onSurface; val gold = gold; val c = LocalContext.current; val still = remember { android.provider.Settings.Global.getFloat(c.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
    var t by remember { mutableFloatStateOf(1.5f) }; if (!still) LaunchedEffect(Unit) { val z = withFrameNanos { it }; while (true) withFrameNanos { t = (it - z) / 1e9f } }
    var old by remember { mutableStateOf("") }; var kind by remember { mutableStateOf("") }; val mix = remember { Animatable(1f) }
    LaunchedEffect(want) { if (want == kind) return@LaunchedEffect; kotlinx.coroutines.delay(60); mix.snapTo(0f); old = kind; kind = want; turned(want); mix.animateTo(1f, tween(480, easing = LinearEasing)) }
    Canvas(mod) { val u = density; withTransform({ translate(center.x, center.y); scale(u, u, Offset.Zero) }) { val m = if (still) 1f else soft(mix.value)
        fun part(k: String, a: Float): At { var r: At? = null; val q = .86f + .14f * a; scale(q, q, Offset.Zero) { r = draws(k, t, a, ink, gold) }; return r!! }
        val a = if (m < 1) part(old, 1 - m) else null; val b = part(kind, m); val quarter = PI_ / 2
        fun mid(x: Float, y: Float) = x + (y - x) * m
        val s = if (a == null) b else At(mid(a.x, b.x), mid(a.y, b.y), mid(a.size, b.size), a.turn + ((((b.turn - a.turn + quarter / 2) % quarter) + quarter) % quarter - quarter / 2) * m, mid(a.seen, b.seen), if (m < .5f) a.behind else b.behind)  // a quarter turn looks the same, so it takes the short way round
        fun shine(al: Float) { val o = Offset(s.x, s.y); drawCircle(Brush.radialGradient(listOf(gold.copy(alpha = .3f * al), gold.copy(alpha = 0f)), o, s.size * 2.5f), s.size * 2.5f, o); rotate(s.turn * 180 / PI_, o) { drawPath(starPath(s.size * 2, o), gold.copy(alpha = al)) } }
        if (!hide) { if (s.behind) behind({ shine(s.seen) }, { shine(s.seen * .28f) }) else shine(s.seen) } } } }

/** What it is doing now, under everything that was said, with what comes out of it if you want to see that. */
@Composable fun Doing(step: String, scene: String, out: String, open: Boolean, show: (Boolean) -> Unit) { var told by remember { mutableStateOf(scene to step) }; var since by remember { mutableLongStateOf(android.os.SystemClock.elapsedRealtime()) }
    LaunchedEffect(scene, step) { if (told.first.isNotEmpty() && scene != told.first && scene != "ask" && told.first != "ask") kotlinx.coroutines.delay((since + (if (scene.isEmpty()) 2400 else 1100) - android.os.SystemClock.elapsedRealtime()).coerceAtLeast(0)); if (scene != told.first) since = android.os.SystemClock.elapsedRealtime(); told = scene to step }  // many steps take less than a second: a scene stays for a moment, while Juno already thinks about the next step
    Shown(told.second, told.first, out, open, show) }
@Composable private fun Shown(step: String, scene: String, out: String, open: Boolean, show: (Boolean) -> Unit) = Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) { val f = LocalFlight.current; DisposableEffect(Unit) { onDispose { f.to = null } }
    val name = NAMES[scene]; var on by remember { mutableStateOf("") }; val wide by animateDpAsState(if (on.isNotEmpty()) 112.dp else 34.dp, tween(280, if (on.isEmpty()) 330 else 0, FastOutSlowInEasing), label = "wide"); val quiet = MaterialTheme.colorScheme.onSurfaceVariant; val ink = MaterialTheme.colorScheme.onSurface
    Row(Modifier.fillMaxWidth().height(80.dp).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(wide).height(76.dp), Alignment.Center) { Stage(if (name != null) scene else "", f.on, Modifier.requiredSize(124.dp, 76.dp)) { on = it }; Box(Modifier.size(26.dp).onGloballyPositioned { f.to = whole(it) }) }; Spacer(Modifier.width(14.dp))
        val x by rememberInfiniteTransition(label = "light").animateFloat(-1f, 2f, infiniteRepeatable(tween(2200, easing = LinearEasing)), label = "x"); val light = Brush.linearGradient(listOf(quiet, ink, quiet), Offset(x * 400 - 120, 0f), Offset(x * 400 + 120, 0f))
        Column(Modifier.weight(1f)) { if (name != null) Text(name, style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp, fontWeight = FontWeight.SemiBold), maxLines = 1); if (name == null || !step.equals(name, true)) Text(step, maxLines = if (name == null) 1 else 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium.copy(brush = light)) } }
    if (out.isNotEmpty()) { val turn by animateFloatAsState(if (open) 180f else 0f, label = "see"); val s = rememberScrollState(); LaunchedEffect(out, open) { if (s.maxValue - s.value < 120 || s.value == 0) s.scrollTo(s.maxValue) }
        TextButton({ show(!open) }, Modifier.offset(x = (-8).dp).semantics { stateDescription = if (open) "Shown" else "Hidden" }, contentPadding = PaddingValues(8.dp, 4.dp), colors = ButtonDefaults.textButtonColors(contentColor = quiet)) { Box(Modifier.size(18.dp).rotate(turn)) { Icon(R.drawable.ic_down, null) }; Spacer(Modifier.width(6.dp)); Text(if (open) "Hide output" else "Show output") }
        if (open) Text(out, Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh).heightIn(max = 240.dp).verticalScroll(s).padding(14.dp, 10.dp), style = mono) } }
