package local.qwen.chat

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.selection.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.*
import androidx.lifecycle.*
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.*

private val soft @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant

/** The laptop's screen as a live picture. The laptop sends only what changed; here the pieces are put together. */
class Sight(private val m: Model) {
    var im: Bitmap? = null; private set; var tick by mutableIntStateOf(0); private set; var shape by mutableFloatStateOf(1.6f); private set
    var screens by mutableStateOf(listOf<String>()); private set; var on by mutableIntStateOf(0); private set; var live by mutableStateOf(false); private set
    private var turn = 0  // which watch is the newest: one that is just ending must not say that nothing is live
    private val paint = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG)
    /** Watches until it is cancelled. which: 0 goes where Juno goes, otherwise the number of a screen. Begins again when the connection breaks. */
    suspend fun watch(which: Int) = coroutineScope { var id = ""; val me = ++turn
        try { while (true) {
            try { m.link.call("live", "screen" to which).collect { e -> when (e.optString("t")) { "eye" -> id = e.getString("id")
                "live" -> { withContext(Dispatchers.Default) { put(e) }; on = e.getInt("on"); e.getJSONArray("screens").strings().let { if (it != screens) screens = it }; live = true; tick++; val n = e.getInt("n"); launch { try { m.one("live_ok", "id" to id, "n" to n) } catch (x: LinkError) { } } } } } }
            catch (x: LinkError) { }
            if (turn == me) live = false; delay(900) } } finally { if (turn == me) live = false } }
    // Puts one piece where it belongs. The first one, and one from another screen, covers everything.
    private fun put(e: org.json.JSONObject) { val b = Base64.decode(e.getString("image"), Base64.DEFAULT); val p = BitmapFactory.decodeByteArray(b, 0, b.size) ?: return; val of = e.getJSONArray("of"); val w = of.getInt(0); val h = of.getInt(1); val x = e.getJSONArray("box")
        val to = im?.takeIf { it.width == w && it.height == h } ?: Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { im = it; shape = w.toFloat() / h }
        android.graphics.Canvas(to).drawBitmap(p, null, android.graphics.Rect(x.getInt(0), x.getInt(1), x.getInt(2), x.getInt(3)), paint); p.recycle() }
}

/** The checklist of a job. The task it is on has a golden ring. */
@Composable fun Tasks(l: List<Pair<String, Boolean>>, live: Boolean, mod: Modifier = Modifier) = Column(mod, Arrangement.spacedBy(10.dp)) { val at = if (live) l.indexOfFirst { !it.second } else -1
    l.forEachIndexed { i, (t, done) -> Row(Modifier.semantics(mergeDescendants = true) { stateDescription = if (done) "Done" else if (i == at) "Now" else "Open" }, verticalAlignment = Alignment.Top) { val fill by animateFloatAsState(if (done) 1f else 0f, spring(.55f, 500f), label = "tick"); val edge by animateColorAsState(if (done || i == at) gold else MaterialTheme.colorScheme.outline, label = "edge"); val ink = MaterialTheme.colorScheme.background; val g = gold
        Canvas(Modifier.padding(top = 1.dp).size(20.dp)) { val r = size.minDimension / 2; drawCircle(edge, r - 1.dp.toPx(), style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx())); if (fill > 0) { drawCircle(g, r * fill.coerceAtMost(1f)); val p = androidx.compose.ui.graphics.Path().apply { moveTo(r * .55f, r * 1.02f); lineTo(r * .88f, r * 1.34f); lineTo(r * 1.46f, r * .70f) }; drawPath(p, ink.copy(alpha = fill.coerceIn(0f, 1f)), style = androidx.compose.ui.graphics.drawscope.Stroke(2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)) } }
        Spacer(Modifier.width(12.dp)); Text(t, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, fontWeight = if (i == at) FontWeight.SemiBold else FontWeight.Normal, color = if (done) soft else MaterialTheme.colorScheme.onSurface) } } }
/** The same in the chat, with how far it is. */
@Composable fun TaskCard(b: Bit, live: Boolean) = Surface(Modifier.fillMaxWidth(), RoundedCornerShape(8.dp), MaterialTheme.colorScheme.surfaceContainerHigh) { Column(Modifier.padding(18.dp, 14.dp, 18.dp, 18.dp)) {
    Row(Modifier.fillMaxWidth().padding(bottom = 12.dp)) { Text("Tasks", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium); Text("${b.tasks.count { it.second }} of ${b.tasks.size}", style = MaterialTheme.typography.bodyMedium, color = soft) }; Tasks(b.tasks, live) } }

/** Opens the live view when Juno begins to use the screen for the chat that is open, and leaves it when Juno is done. Somebody who went back to the chat stays there. */
@Composable fun Watching(m: Model) { val s = m.screen; val id = s?.optString("id") ?: ""
    LaunchedEffect(id) { if (s == null) { delay(1600); m.watching = false } else if (!s.optBoolean("test") && m.tab == 0 && m.chat.id == id && m.unwatched != id && !m.locked && !m.keysOpen && !m.learnedOpen && !m.extrasOpen && !m.filesOpen && m.file == null && !m.chat.shellOpen) { m.menu = false; m.watching = true } }
    LaunchedEffect(m.chat.working) { if (!m.chat.working) m.unwatched = "" } }

/** The page on which you watch Juno use the laptop: the screen as it is now or its thinking, what it does, its checklist, Stop, and the box to steer it. */
@Composable fun LiveView(m: Model) { val p = m.chat; val s = m.screen; val eye = remember { Sight(m) }; var think by remember { mutableStateOf(false) }; var which by remember { mutableIntStateOf(0) }; val out = { m.unwatched = p.id ?: ""; m.watching = false }; BackHandler { if (think) think = false else out() }
    val life = LocalLifecycleOwner.current; val there = s != null; if (!think && there) LaunchedEffect(which, life) { life.repeatOnLifecycle(Lifecycle.State.STARTED) { eye.watch(which) } }
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        Row(Modifier.fillMaxWidth().padding(4.dp, 4.dp, 16.dp, 0.dp), verticalAlignment = Alignment.CenterVertically) { IconButton(out) { Icon(R.drawable.ic_back, "Back to the chat") }
            listOf(false to "Live view", true to "Thinking").forEach { (k, n) -> val on = think == k; val line = gold; Text(n, Modifier.padding(end = 20.dp).selectable(on, role = Role.Tab) { think = k }.drawBehind { if (on) drawRect(line, Offset(0f, size.height - 3.dp.toPx()), Size(size.width, 3.dp.toPx())) }.padding(vertical = 10.dp), style = big(24, -.02f), color = if (on) MaterialTheme.colorScheme.onSurface else soft) } }
        if (think) Thoughts(p, Modifier.weight(1f)) else Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) { Sees(eye, which) { which = it }; Spacer(Modifier.height(18.dp)); Does(m); Questions(p); plan(p).let { if (it.isNotEmpty()) Tasks(it, p.working, Modifier.padding(start = if (p.waiting) 4.dp else 102.dp, top = if (p.waiting) 20.dp else 6.dp, bottom = 12.dp)) } }
        if (think) Box(Modifier.padding(horizontal = 16.dp)) { Column { Does(m); Questions(p) } }
        p.bits.lastOrNull { it.kind == "user" && it.state == "wait" }?.let { Text("You: ${it.text}", Modifier.padding(24.dp, 4.dp), style = MaterialTheme.typography.bodyMedium, color = soft, maxLines = 2, overflow = TextOverflow.Ellipsis) }
        if (p.trouble.isNotEmpty()) Text(p.trouble, Modifier.padding(24.dp, 4.dp), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        Composer(p) } }
// Questions wait for an answer here too, so nobody has to leave the page for them.
@Composable private fun Questions(p: Pane) = Column(Modifier.padding(top = if (p.waiting) 14.dp else 0.dp), Arrangement.spacedBy(12.dp)) { p.asks.toList().forEach { key(it.id) { AskCard(p, it) } }; p.forms.toList().forEach { key(it.getString("id")) { FormCard(p, it) } } }

/** The picture with the choice of the screen above it. Two fingers enlarge it, a tap fills the phone. */
@Composable private fun Sees(eye: Sight, which: Int, pick: (Int) -> Unit) { var open by remember { mutableStateOf(false) }; var full by remember { mutableStateOf(false) }; val names = listOf("Follow Juno") + eye.screens.mapIndexed { i, n -> "Screen ${i + 1}: ${n.removeSuffix(" (built-in)")}" }
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) { val beat by rememberInfiniteTransition(label = "live").animateFloat(1f, .35f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "beat")
        Box(Modifier.size(9.dp).alpha(if (eye.live) beat else 1f).background(if (eye.live) halt else soft, CircleShape)); Spacer(Modifier.width(8.dp)); Text(if (eye.live) "Live" else "Connecting", style = MaterialTheme.typography.labelLarge, color = soft); Spacer(Modifier.weight(1f))
        if (eye.screens.size > 1) Box { TextButton({ open = true }, contentPadding = PaddingValues(10.dp, 4.dp)) { Text(names.getOrElse(which) { names[0] }, maxLines = 1, overflow = TextOverflow.Ellipsis); Spacer(Modifier.width(4.dp)); Box(Modifier.size(18.dp)) { Icon(R.drawable.ic_down, "Which screen") } }
            DropdownMenu(open, { open = false }) { names.forEachIndexed { i, n -> DropdownMenuItem({ Text(n) }, { open = false; pick(i) }, trailingIcon = { if (i == which) Icon(R.drawable.ic_check, "Chosen") }) } } } }
    val tall = (LocalConfiguration.current.screenHeightDp * .5f).dp
    Box(Modifier.fillMaxWidth(), Alignment.Center) { Frame(eye, Modifier.heightIn(max = tall).aspectRatio(eye.shape).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest)) { full = true } }
    if (full) Dialog({ full = false }, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) { Box(Modifier.fillMaxSize().background(Color.Black), Alignment.Center) { BoxWithConstraints(Modifier.fillMaxSize(), Alignment.Center) { val side = maxHeight > maxWidth && eye.shape > 1  // an upright phone shows a wide screen on its side, so that it fills it
        val w = if (side) maxHeight else maxWidth; val h = if (side) maxWidth else maxHeight; val k = minOf(w, h * eye.shape); Frame(eye, Modifier.requiredSize(k, k / eye.shape).graphicsLayer { rotationZ = if (side) 90f else 0f }) { full = false } }
        IconButton({ full = false }, Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(bottom = 12.dp).size(52.dp), colors = IconButtonDefaults.iconButtonColors(containerColor = Color.Black.copy(alpha = .6f), contentColor = Color.White)) { Icon(R.drawable.ic_close, "Close") } } } }
// The picture itself. It is drawn anew with every piece that comes.
@Composable private fun Frame(eye: Sight, mod: Modifier, tap: () -> Unit) { var zoom by remember { mutableFloatStateOf(1f) }; var at by remember { mutableStateOf(Offset.Zero) }
    Box(mod.clipToBounds().semantics { contentDescription = "The laptop's screen, live. Tap to change its size" }.pointerInput(Unit) { detectTapGestures(onDoubleTap = { zoom = if (zoom > 1f) 1f else 2.5f; at = Offset.Zero }, onTap = { tap() }) }.pointerInput(Unit) { awaitEachGesture { awaitFirstDown(false); do { val e = awaitPointerEvent(); val two = e.changes.count { it.pressed } > 1  // one finger scrolls the page, unless the picture is enlarged
        if (two || zoom > 1f) { zoom = (zoom * e.calculateZoom()).coerceIn(1f, 6f); val x = size.width * (zoom - 1) / 2; val y = size.height * (zoom - 1) / 2; val d = e.calculatePan(); at = Offset((at.x + d.x).coerceIn(-x, x), (at.y + d.y).coerceIn(-y, y)); if (two || d != Offset.Zero) e.changes.forEach { it.consume() } } } while (e.changes.any { it.pressed }) } }, Alignment.Center) {
        Canvas(Modifier.fillMaxSize().graphicsLayer { scaleX = zoom; scaleY = zoom; translationX = at.x; translationY = at.y }) { eye.tick; eye.im?.let { drawImage(it.asImageBitmap(), dstSize = IntSize(size.width.toInt(), size.height.toInt()), filterQuality = FilterQuality.Medium) } }
        if (eye.tick == 0) CircularProgressIndicator(Modifier.size(26.dp), strokeWidth = 2.dp) } }

/** What Juno does now, with its animation and Stop. */
@Composable private fun Does(m: Model) { val p = m.chat; val s = m.screen; val x = p.bits.lastOrNull(); val run = x?.kind == "tool" && x.state == "run"; val asks = p.waiting
    Row(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }, verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(92.dp, 72.dp), Alignment.Center) { Stage(if (asks) "ask" else if (!p.working) "done" else if (run && x!!.scene.isNotEmpty()) x.scene else "computer", 0f, false, Modifier.requiredSize(124.dp, 76.dp)) { } }; Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) { Text(if (asks) "Juno needs your answer" else if (!p.working) "Done" else if (s != null) "Juno is using the screen" else "Juno is at work", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold); if (p.working) Text(if (run) x!!.title.trimEnd('…') else if (x?.kind == "text") "Writing" else "Thinking", style = MaterialTheme.typography.bodyMedium, color = soft, maxLines = 2, overflow = TextOverflow.Ellipsis) }
        if (p.working) { Spacer(Modifier.width(10.dp)); Button({ if (s != null) m.halt() else p.stop() }, enabled = !m.halting, colors = ButtonDefaults.buttonColors(containerColor = halt, contentColor = Color.White), contentPadding = PaddingValues(14.dp, 8.dp)) { Icon(R.drawable.ic_stop, null); Spacer(Modifier.width(6.dp)); Text("Stop") } } } }
// The checklist of the job that runs. None if it has none.
private fun plan(p: Pane): List<Pair<String, Boolean>> = p.bits.lastOrNull { it.kind == "plan" }?.tasks?.takeIf { p.bits.indexOfLast { b -> b.kind == "plan" } > start(p) } ?: emptyList()
// Where the job that runs begins: at the last message, or before its checklist if you have steered it since.
fun start(p: Pane): Int { val u = p.bits.indexOfLast { it.kind == "user" }; val t = p.bits.indexOfLast { it.kind == "plan" }; if (t in 0 until u && p.working) return p.bits.subList(0, t).indexOfLast { it.kind == "user" }; return u }

/** What Juno thinks and does, as it comes, the newest at the bottom. */
@Composable private fun Thoughts(p: Pane, mod: Modifier) { val from = (start(p) + 1).coerceAtLeast(0); val l = p.bits.toList().withIndex().drop(from).filter { (_, b) -> b.kind == "think" || b.kind == "text" || b.kind == "tool" || b.kind == "user" }.reversed()
    LazyColumn(mod.fillMaxWidth(), reverseLayout = true, contentPadding = PaddingValues(20.dp, 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.Top)) {
        items(l, { it.index }) { (_, b) -> when (b.kind) { "think" -> Text(b.text.trim(), style = MaterialTheme.typography.bodyMedium, color = soft); "text" -> Answer(b.text); "user" -> Text("You: ${b.text}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold); else -> Tool(p, b) } }
        if (l.none { it.value.kind == "think" }) item { Text(if (p.deep) "Its thoughts appear here as soon as it has some." else "“Think first” is switched off in this chat, so you only see its steps.", color = soft, style = MaterialTheme.typography.bodyMedium) } } }
