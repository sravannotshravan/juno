package local.qwen.chat

import android.content.*
import android.os.SystemClock
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*

// ---------- colours and type, the same as on the laptop: the deep teal, gold and cream of the icon ----------
// The colours of the app, for light or dark.
private fun scheme(dark: Boolean) = if (dark) darkColorScheme(primary = Color(0xFFF0B445), onPrimary = Color(0xFF1D1A10), primaryContainer = Color(0xFF24474B), onPrimaryContainer = Color(0xFFF6F1E4), secondary = Color(0xFF8FD3C6), onSecondary = Color(0xFF0E2024), secondaryContainer = Color(0xFF1F4046), onSecondaryContainer = Color(0xFFF3F0E6), tertiary = Color(0xFF8FD3C6),
    background = Color(0xFF0E2024), onBackground = Color(0xFFF3F0E6), surface = Color(0xFF0E2024), onSurface = Color(0xFFF3F0E6), onSurfaceVariant = Color(0xFFA3B5B1), surfaceVariant = Color(0xFF1A373C), outline = Color(0xFF55706F), outlineVariant = Color(0xFF2A4549), error = Color(0xFFFF9F8C), onError = Color(0xFF3A0B04),
    surfaceContainerLowest = Color(0xFF0B1A1D), surfaceContainerLow = Color(0xFF132A2F), surfaceContainer = Color(0xFF152C31), surfaceContainerHigh = Color(0xFF19353A), surfaceContainerHighest = Color(0xFF21424A), surfaceTint = Color.Transparent)
else lightColorScheme(primary = Color(0xFF164048), onPrimary = Color.White, primaryContainer = Color(0xFFD3E2DE), onPrimaryContainer = Color(0xFF12282C), secondary = Color(0xFF0D6668), onSecondary = Color.White, secondaryContainer = Color(0xFFD3E2DE), onSecondaryContainer = Color(0xFF12282C), tertiary = Color(0xFF0D6668),
    background = Color(0xFFEDF2F0), onBackground = Color(0xFF12282C), surface = Color(0xFFEDF2F0), onSurface = Color(0xFF12282C), onSurfaceVariant = Color(0xFF4F6364), surfaceVariant = Color(0xFFDFE7E4), outline = Color(0xFF7F9391), outlineVariant = Color(0xFFCBD7D3), error = Color(0xFFA8321F), onError = Color.White,
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFF6F9F8), surfaceContainer = Color(0xFFE0E8E5), surfaceContainerHigh = Color.White, surfaceContainerHighest = Color(0xFFD5E0DC), surfaceTint = Color.Transparent)
val Gold = Color(0xFFFFB01F); /** Whether the app is dark now: by the phone, or because the user wants it so. */ val night @Composable get() = Mine.night(isSystemInDarkTheme())
val gold @Composable get() = if (!Mine.plain) Mine.four(isSystemInDarkTheme()).gold else if (night) Gold else Color(0xFFE2980C)
// The Ubuntu font in a weight and width.
@OptIn(ExperimentalTextApi::class) private fun ubuntu(w: Int, wide: Float = 100f) = Font(R.font.ubuntu_sans, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w), FontVariation.width(wide)))
val Sans = FontFamily(ubuntu(400), ubuntu(500), ubuntu(600), ubuntu(700)); val Narrow = FontFamily(ubuntu(750, 80f))
// The narrow, bold letters of the headings.
fun big(size: Int, tight: Float = -.03f) = TextStyle(fontFamily = Narrow, fontWeight = FontWeight(750), fontSize = size.sp, lineHeight = (size * 1.06f).sp, letterSpacing = tight.em)
// Gives everything inside it Juno's colours, fonts and shapes.
@Composable fun Juno(content: @Composable () -> Unit) { val t = Typography(); val f = { s: TextStyle -> s.copy(fontFamily = Sans) }
    val dark = isSystemInDarkTheme(); val colors = remember(dark, Mine.theme, Mine.colors, Mine.look) { if (Mine.plain) scheme(Mine.night(dark)) else Mine.four(dark).scheme() }; val lit = colors.background.luminance() > .4f; val view = androidx.compose.ui.platform.LocalView.current; val near = androidx.compose.ui.platform.LocalDensity.current
    SideEffect { (view.context as? android.app.Activity)?.window?.let { androidx.core.view.WindowCompat.getInsetsController(it, view).run { isAppearanceLightStatusBars = lit; isAppearanceLightNavigationBars = lit } } }  // the clock and the battery stay readable on any background
    CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides Density(near.density, near.fontScale * Mine.size)) { MaterialTheme(colors, shapes = Shapes(RoundedCornerShape(4.dp), RoundedCornerShape(6.dp), RoundedCornerShape(8.dp), RoundedCornerShape(12.dp), RoundedCornerShape(16.dp)),
        typography = Typography(big(56), big(46), big(38), big(34), big(30), big(26, -.02f), big(24, -.02f), f(t.titleMedium).copy(fontWeight = FontWeight.SemiBold), f(t.titleSmall).copy(fontWeight = FontWeight.SemiBold), f(t.bodyLarge).copy(lineHeight = 25.sp, letterSpacing = 0.sp), f(t.bodyMedium).copy(letterSpacing = 0.sp), f(t.bodySmall).copy(letterSpacing = 0.sp), f(t.labelLarge).copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp), f(t.labelMedium), f(t.labelSmall)), content = content) } }

// ---------- the star ----------
/** Where something is, with its full size, also when a part of it is off the screen. */
fun whole(x: LayoutCoordinates): Rect { val p = x.positionInRoot(); return Rect(p, Size(x.size.width.toFloat(), x.size.height.toFloat())) }
/** The star of the icon. It turns only while something is being done. */
@Composable fun Star(size: Dp, mod: Modifier = Modifier, color: Color = gold, turning: Boolean = false, glow: Boolean = false) {
    val a = if (turning) rememberInfiniteTransition(label = "star").animateFloat(0f, 1f, infiniteRepeatable(tween(2600, easing = LinearEasing)), label = "turn") else null
    Canvas(mod.size(size)) { val t = a?.value ?: 0f; val e = FastOutSlowInEasing.transform((t / .7f).coerceIn(0f, 1f)); val s = this.size.minDimension; val k = 1 - .28f * kotlin.math.sin(e * Math.PI.toFloat())
        if (s <= 0f) return@Canvas; if (glow) drawCircle(Brush.radialGradient(listOf(color.copy(alpha = .30f), Color.Transparent), center, s * .72f), s * .72f)
        drawContext.transform.apply { rotate(e * 180, center); scale(k, k, center) }; drawPath(starPath(s, center), color) } }
// The outline of the star, for drawing.
fun starPath(s: Float, c: Offset) = Path().apply { val r = s / 2; val n = r * .125f; val m = r * .32f; moveTo(c.x, c.y - r); listOf(1f to -1f, 1f to 1f, -1f to 1f, -1f to -1f).forEachIndexed { i, (x, y) -> if (i % 2 == 0) cubicTo(c.x + x * n, c.y + y * m, c.x + x * m, c.y + y * n, c.x + x * r, c.y) else cubicTo(c.x + x * m, c.y + y * n, c.x + x * n, c.y + y * m, c.x, c.y + y * r) }; close() }
/** What it is doing now, next to the turning star. A light runs over the words. */
@Composable fun Now(t: String) = Row(Modifier.padding(vertical = 6.dp).semantics { liveRegion = LiveRegionMode.Polite }, verticalAlignment = Alignment.CenterVertically) { val f = LocalFlight.current; DisposableEffect(Unit) { onDispose { f.to = null } }; key(f.landed) { Star(22.dp, Modifier.onGloballyPositioned { f.to = whole(it) }.alpha(if (f.on) 0f else 1f), turning = !f.on, glow = true) }; Spacer(Modifier.width(12.dp))
    val x by rememberInfiniteTransition(label = "light").animateFloat(-1f, 2f, infiniteRepeatable(tween(2200, easing = LinearEasing)), label = "x"); val soft = MaterialTheme.colorScheme.onSurfaceVariant; val ink = MaterialTheme.colorScheme.onSurface
    Text(t, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium.copy(brush = Brush.linearGradient(listOf(soft, ink, soft), Offset(x * 400 - 120, 0f), Offset(x * 400 + 120, 0f)))) }

// ---------- compacting: the chat's lines spiral into the star, and short notes come out. app.js on the laptop draws the same scene ----------
private val LINES = listOf(floatArrayOf(-.44f, -.40f, .30f), floatArrayOf(.16f, -.29f, .28f), floatArrayOf(-.44f, -.17f, .38f), floatArrayOf(-.44f, -.05f, .22f), floatArrayOf(.22f, .06f, .22f), floatArrayOf(-.44f, .17f, .34f), floatArrayOf(.10f, .29f, .34f), floatArrayOf(-.44f, .40f, .26f))
// Lets a number from 0 to 1 start and end gently.
private fun ease(x: Float) = x.coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }
// Draws one moment of compacting: the lines of the chat spiral into the star, and short notes come out.
private fun androidx.compose.ui.graphics.drawscope.DrawScope.scene(t: Float, ink: Color, gold: Color) { // t: 0 to 1, one round
    val u = density; val mid = center; val w = minOf(size.width, 620 * u); val out = 1 - ((t - .94f) / .06f).coerceAtLeast(0f); var fed = 0f; var hit = 0f  // nothing jumps: each line that arrives adds its bit over a moment, and the next one takes over while it still does
    LINES.indices.forEach { i -> val x = (t - .43f - i * .042f) / .11f; fed += ease(x); hit += ease(x / .3f) * (1 - ease((x - .3f) / .7f)) }; val home = ease((t - .92f) / .08f); val late = ease((t - .74f) / .06f); val burst = ((t - .76f) / .2f).coerceIn(0f, 1f); val pi = Math.PI.toFloat()
    val r = (46 + fed * 5 + hit * 22 + 60 * kotlin.math.sin(burst * pi)).coerceAtMost(size.height / 2 / u) * u; drawCircle(Brush.radialGradient(listOf(gold.copy(alpha = ((.22f + fed * .035f + minOf(1f, hit) * .2f) * out).coerceIn(0f, 1f)), gold.copy(alpha = 0f)), mid, r), r)
    LINES.forEachIndexed { i, (x, y, n) -> val a = ease((t - i * .012f) / .09f); val k = ((t - .20f - i * .042f) / .24f).coerceIn(0f, 1f); if (k < 1 && a > 0) {
        val p = Path(); for (j in 0..28) { val s = j / 28f; val q = (k * 1.35f - s * .35f).coerceIn(0f, 1f); val e = q * q * q; val x0 = x + n * (1 - s); val d = kotlin.math.hypot(x0, y) * (1 - e); val th = kotlin.math.atan2(y, x0) + e * 3.8f; val px = mid.x + kotlin.math.cos(th) * d * w; val py = mid.y + kotlin.math.sin(th) * d * size.height * .98f; if (j == 0) p.moveTo(px, py) else p.lineTo(px, py) }
        val s = androidx.compose.ui.graphics.drawscope.Stroke((9 - 6 * k) * u, cap = StrokeCap.Round, join = StrokeJoin.Round); drawPath(p, ink.copy(alpha = a * .42f * (1 - k)), style = s); if (k > 0) drawPath(p, gold.copy(alpha = minOf(1f, k * 1.6f)), style = s) } }
    if (burst > 0 && burst < 1) { for ((s, o) in listOf(1f to .5f, .62f to .8f)) drawCircle(gold.copy(alpha = o * (1 - burst)), (18 + burst * (size.height / 2 / u - 20) * s) * u, style = androidx.compose.ui.graphics.drawscope.Stroke((2.5f * (1 - burst) + .5f) * u))
        for (j in 0 until 22) { val th = j * 2.39996f; val d = (1 - (1 - burst).let { it * it * it }) * (46 + j * 37 % 74); val dir = Offset(kotlin.math.cos(th), kotlin.math.sin(th) * .8f); drawLine(gold.copy(alpha = 1 - burst), mid + dir * (d * u), mid + dir * ((d + 7 * (1 - burst)) * u), 2.2f * u, StrokeCap.Round) } }
    val star = ((13 + fed * 1.3f + minOf(1.4f, hit) * 5) * (1 - .3f * late) * (1 - home) + 13 * home) * u; val at = Offset(mid.x, mid.y - late * (1 - home) * 15 * u); drawContext.canvas.save(); drawContext.transform.rotate(t * 360 + fed * 22.5f + ease((t - .74f) / .26f) * 180, at); drawPath(starPath(star * 2, at), gold); drawContext.canvas.restore()
    listOf(54, 74, 38).forEachIndexed { i, n -> val e = ease((t - .79f - i * .025f) / .07f); if (e > 0) { val y = mid.y + (13 + i * 12) * u; drawLine(gold.copy(alpha = (e * out).coerceIn(0f, 1f)), Offset(mid.x - n / 2f * e * u, y), Offset(mid.x + n / 2f * e * u, y), 5 * u, StrokeCap.Round) } } }
/** While a long chat is turned into notes. A tap explains it. */
@Composable fun Compacting(part: Float = 0f) { var why by remember { mutableStateOf(false) }; val ink = MaterialTheme.colorScheme.onSurface; val star = gold; val c = LocalContext.current; val still = remember { android.provider.Settings.Global.getFloat(c.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }; val t by rememberInfiniteTransition(label = "pack").animateFloat(0f, 1f, infiniteRepeatable(tween(4600, easing = LinearEasing)), label = "t")
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClickLabel = "What compacting is") { why = true }.padding(bottom = 12.dp).semantics { liveRegion = LiveRegionMode.Polite }, horizontalAlignment = Alignment.CenterHorizontally) { Canvas(Modifier.fillMaxWidth().height(210.dp).clipToBounds()) { scene(if (still) .9f else t, ink, star) }
        Text("Compacting the chat", style = big(22, -.02f)); Text("Juno is turning the older steps into short notes. Tap to see why.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        if (part > 0) { val p by animateFloatAsState(part, tween(600, easing = LinearEasing), label = "part"); Row(Modifier.padding(top = 12.dp).widthIn(max = 280.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { androidx.compose.material3.LinearProgressIndicator({ p }, Modifier.weight(1f).height(6.dp), color = gold, trackColor = MaterialTheme.colorScheme.surfaceContainerHighest, drawStopIndicator = {}); Text("${Math.round(part * 100)}%", Modifier.width(48.dp), textAlign = TextAlign.End, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium) } } }
    if (why) AlertDialog({ why = false }, { TextButton({ why = false }) { Text("Got it") } }, title = { Text("What compacting is") }, text = { Text("A model can keep only so much of a chat in mind at once. When a long chat or task fills that up, Juno writes itself short notes on the older part: what you want, what is done, what did not work, and what is left. Then it goes on from those notes.\n\nNothing is deleted. You still see the whole chat here.\n\nSmall details from older steps can get lost. If Juno seems to have forgotten something, just say it again.") }) }

/** Chat or Code, with what each is for. all.slide is shared by all places that show it, so that it slides on while the page changes. */
@Composable fun ModeSwitch(all: Model, mod: Modifier = Modifier) { val code = all.tab == 1; LaunchedEffect(code) { all.slide.animateTo(if (code) 1f else 0f, spring(.85f, 420f)) }; val x = all.slide.value; val h = androidx.compose.ui.platform.LocalHapticFeedback.current
    Column(mod.fillMaxWidth()) { val back = MaterialTheme.colorScheme.onSurface.copy(alpha = .09f); val fill = MaterialTheme.colorScheme.primary
        Row(Modifier.fillMaxWidth().height(50.dp).drawBehind { val p = 4.dp.toPx(); val r = CornerRadius(8.dp.toPx()); drawRoundRect(back, cornerRadius = CornerRadius(11.dp.toPx())); val w = size.width / 2 - p; drawRoundRect(fill, Offset(p + w * x, p), Size(w, size.height - p * 2), r) }) {
            listOf("Chat", "Code").forEachIndexed { i, n -> val on = (i == 1) == code; val c by animateColorAsState(if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant, label = "word")
                Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(11.dp)).clickable(role = Role.Tab) { if (!on) { h.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); all.show(i) } }.semantics { selected = on }, Alignment.Center) { Text(n, color = c, style = big(23, -.02f)) } } }
        Text(if (code) "OpenCode works on the files of a project, and shows you each change." else "Questions, mail, files, pictures, and using your laptop for you.", Modifier.padding(4.dp, 8.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) } }

// ---------- the model's text ----------
data class Part(val kind: String, val text: String)
/** The text cut into parts that can be drawn one by one: while it streams, only the last one changes. */
fun parts(t: String): List<Part> { val out = ArrayList<Part>(); val cur = ArrayList<String>(); var kind = ""; val end = { if (cur.isNotEmpty()) out += Part(kind, cur.joinToString("\n")); cur.clear(); kind = "" }
    for (l in t.lines()) {
        if (kind == "code") { cur += l; if (l.trim() == "```") end(); continue }
        if (l.trimStart().startsWith("```")) { end(); kind = "code"; cur += l; continue }
        if (l.isBlank()) { if (kind == "list") cur += l else end(); continue }
        val k = when { HEAD.containsMatchIn(l) -> "head"; l.trim().let { it.length > 1 && it.startsWith("|") && it.endsWith("|") } -> "table"; ITEM.containsMatchIn(l) || kind == "list" && (l.startsWith("  ") || cur.last().isNotBlank()) -> "list"; l.trimStart().startsWith(">") -> "quote"; RULE.matches(l.trim()) -> "rule"; else -> "text" }
        if (k != kind || k == "head" || k == "rule") { end(); kind = k }; cur += l
    }; end(); return out }
private val HEAD = Regex("^#{1,6} "); private val ITEM = Regex("^\\s*([-*+]|\\d+[.)]) "); private val RULE = Regex("([-*_])(\\s*\\1){2,}")
private val INLINE = Regex("(`+)(.+?)\\1|\\*\\*(.+?)\\*\\*|~~(.+?)~~|(?<![\\w*])\\*(?!\\s)([^*\\n]+?)(?<!\\s)\\*(?![\\w*])|\\[([^\\]\\n]+)]\\((https?://[^\\s)]+)\\)|(https?://[^\\s<>\"')\\]]+[^\\s<>\"')\\].,;:!?])", RegexOption.DOT_MATCHES_ALL)
/** Bold, italic, code and links. A tap on a link shows its whole address first. */
fun inline(t: String, ink: Color, code: Color, open: (String) -> Unit): AnnotatedString = buildAnnotatedString { put(t, ink, code, open) }
// Adds a line of text with bold, code and links.
private fun AnnotatedString.Builder.put(t: String, ink: Color, code: Color, open: (String) -> Unit) { var at = 0
    for (m in INLINE.findAll(t)) { append(t.substring(at, m.range.first)); at = m.range.last + 1; val g = m.groups
        when { g[2] != null -> withStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = code, fontSize = .92.em)) { append(g[2]!!.value) }
            g[3] != null -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { put(g[3]!!.value, ink, code, open) }
            g[4] != null -> withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) { append(g[4]!!.value) }
            g[5] != null -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(g[5]!!.value) }
            else -> { val u = (g[7] ?: g[8])!!.value; withLink(LinkAnnotation.Clickable(u, TextLinkStyles(SpanStyle(ink, textDecoration = TextDecoration.Underline))) { open(u) }) { append(g[6]?.value ?: u.removePrefix("https://").removePrefix("http://").removePrefix("www.").let { if (it.length > 44) it.take(43) + "…" else it }) } } } }
    append(t.substring(at)) }
/** For places without links, such as the guide. */
fun pretty(t: String): AnnotatedString = inline(t.trim().lines().joinToString("\n") { l -> if (HEAD.containsMatchIn(l)) "**" + l.trimStart('#', ' ').replace("**", "") + "**" else l.replace(Regex("^(\\s*)[-*] "), "$1•  ") }, Color.Unspecified, Color.Transparent) { }

/** Lets the last letters fade in. born: from which letter on, and when. */
private fun AnnotatedString.fading(shown: Int, born: List<Pair<Int, Long>>, now: Long, ink: Color): AnnotatedString { if (born.isEmpty()) return this
    return buildAnnotatedString { append(this@fading); born.forEachIndexed { i, (from, time) -> val a = (now - time) / 420f; if (a < 1) { val s = (length - (shown - from)).coerceIn(0, length); val e = (length - (shown - (born.getOrNull(i + 1)?.first ?: shown))).coerceIn(s, length); if (e > s) addStyle(SpanStyle(color = ink.copy(alpha = a.coerceIn(0f, 1f))), s, e) } } } }
/** An answer. While it is written it flows in at an even pace, however the pieces arrive, and new words fade in. */
@Composable fun Answer(t: String, live: Boolean = false) { var n by remember { mutableIntStateOf(if (live) 0 else t.length) }; var now by remember { mutableLongStateOf(0L) }; val born = remember { mutableStateListOf<Pair<Int, Long>>() }; val text by rememberUpdatedState(t); var was by remember { mutableStateOf(live) }; if (live) was = true
    if (was) LaunchedEffect(Unit) { var last = 0L; var part = 0f
        while (true) withFrameMillis { f -> val dt = if (last == 0L) 16 else minOf(100, f - last); last = f; if (n > text.length) { n = text.length; born.clear() }; val left = text.length - n
            if (left > 0) { part += dt * maxOf(.05f, left / 420f); val k = part.toInt(); if (k > 0) { part -= k; var to = minOf(text.length, n + k); while (to < text.length && !text[to].isWhitespace() && to - n < k + 14) to++; born += n to f; n = to } }
            if (born.isNotEmpty()) { now = f; born.removeAll { f - it.second > 420 } } } }
    val ps = remember(t, n) { parts(if (was) t.take(n) else t) }; var link by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) { ps.forEachIndexed { i, p -> key(i) { Drawn(p, if (i == ps.lastIndex && born.isNotEmpty()) { a, c -> a.fading(n, born, now, c) } else null) { link = it } } } }
    link?.let { u -> LinkDialog(u) { link = null } } }
/** A link from a page or from the model: its whole address first. */
@Composable fun LinkDialog(u: String, close: () -> Unit) { val c = LocalContext.current; AlertDialog(close, { TextButton({ close(); try { c.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(u)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (e: ActivityNotFoundException) { } }) { Text("Open") } }, dismissButton = { TextButton({ copy(c, u); close() }) { Text("Copy") } }, title = { Text("Open this page?") }, text = { Text(u) }) }
fun copy(c: Context, t: String) = c.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Juno", t))
// Draws one part of an answer: a heading, list, table, note, code or paragraph.
@Composable private fun Drawn(p: Part, fade: ((AnnotatedString, Color) -> AnnotatedString)?, open: (String) -> Unit) { val ink = MaterialTheme.colorScheme.onSurface; val blue = MaterialTheme.colorScheme.secondary; val back = MaterialTheme.colorScheme.surfaceContainer; val soft = MaterialTheme.colorScheme.onSurfaceVariant; val c = LocalContext.current
    val words = @Composable { s: String -> val a = remember(s, blue) { inline(s, blue, back, open) }; fade?.invoke(a, ink) ?: a }; val body = MaterialTheme.typography.bodyLarge
    when (p.kind) {
        "head" -> { val k = p.text.takeWhile { it == '#' }.length; SelectionContainer { Text(words(p.text.trimStart('#', ' ').trimEnd('#', ' ')), Modifier.padding(top = 8.dp).semantics { heading() }, style = if (k < 3) big(if (k == 1) 28 else 24, -.015f) else body.copy(fontWeight = FontWeight.Bold)) } }
        "rule" -> HorizontalDivider()
        "quote" -> Row(Modifier.height(IntrinsicSize.Min)) { Box(Modifier.width(3.dp).fillMaxHeight().background(MaterialTheme.colorScheme.outlineVariant)); SelectionContainer { Text(words(p.text.lines().joinToString("\n") { it.trimStart().removePrefix(">").trim() }), Modifier.padding(start = 14.dp), style = body) } }
        "code" -> { val l = p.text.lines(); val b = l.drop(1).let { if (it.lastOrNull()?.trim() == "```") it.dropLast(1) else it }.joinToString("\n")
            Surface(Modifier.fillMaxWidth(), RoundedCornerShape(6.dp), back) { Column(Modifier.padding(14.dp, 2.dp, 4.dp, 12.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Text(l[0].trim().drop(3).trim().ifEmpty { "text" }, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = soft); IconButton({ copy(c, b) }) { Icon(R.drawable.ic_copy, "Copy") } }; Mono(b) } } }
        "table" -> { val rows = p.text.lines().map { r -> r.trim().trim('|').split(Regex("(?<!\\\\)\\|")).map { it.trim() } }; val sep = rows.size > 1 && rows[1].all { Regex(":?-+:?").matches(it) }; val b = if (sep) rows.filterIndexed { i, _ -> i != 1 } else rows; val cols = b.maxOf { it.size }
            Row(Modifier.horizontalScroll(rememberScrollState())) { for (x in 0 until cols) Column(Modifier.width(IntrinsicSize.Max).widthIn(max = 260.dp)) { b.forEachIndexed { y, r -> Text(inline(r.getOrElse(x) { "" }, blue, back, open), Modifier.padding(end = 24.dp, top = 8.dp, bottom = 8.dp), maxLines = 1, style = MaterialTheme.typography.bodyMedium, fontWeight = if (sep && y == 0) FontWeight.Bold else null); Box(Modifier.fillMaxWidth().height(if (sep && y == 0) 2.dp else 1.dp).background(if (sep && y == 0) ink else MaterialTheme.colorScheme.outlineVariant)) } } } }
        "list" -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { val items = remember(p.text) { val o = ArrayList<Triple<Int, String, String>>(); p.text.lines().filter { it.isNotBlank() }.forEach { l -> val m = Regex("^(\\s*)([-*+]|\\d+[.)]) (.*)$").find(l); if (m != null) o += Triple(m.groupValues[1].length, m.groupValues[2], m.groupValues[3]) else if (o.isNotEmpty()) o[o.lastIndex] = o.last().let { it.copy(third = it.third + "\n" + l.trim()) } }; o }
            items.forEachIndexed { i, (deep, mark, s) -> Row(Modifier.padding(start = (minOf(deep, 8) * 8).dp)) { Text(if (mark[0].isDigit()) mark.dropLast(1) + "." else "•", Modifier.widthIn(min = 22.dp).padding(end = 6.dp), color = blue, style = body); SelectionContainer { val a = remember(s, blue) { inline(s, blue, back, open) }; Text(if (i == items.lastIndex) fade?.invoke(a, ink) ?: a else a, style = body) } } } }
        else -> SelectionContainer { Text(words(p.text), style = body) }
    } }
