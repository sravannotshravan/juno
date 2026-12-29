package local.qwen.chat

import android.content.ClipboardManager
import android.text.InputType
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.BaseInputConnection
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.*
import org.json.*

/** The shell that Juno and the user share. The laptop keeps the picture of it. This only draws it and passes on the keys. */
class Shell(private val p: Pane, private val id: String) {
    val rows = mutableStateMapOf<Int, JSONArray>(); var first by mutableIntStateOf(0); var count by mutableIntStateOf(0); var at by mutableStateOf<Pair<Int, Int>?>(null)
    var runs by mutableStateOf(""); var folder by mutableStateOf(""); var secret by mutableStateOf(false); var by by mutableStateOf(""); var note by mutableStateOf(""); var size = 0 to 0; var ctrl by mutableStateOf(false); var typed by mutableIntStateOf(0)
    private val line = ArrayDeque<Pair<String, String>>(); private var busy = false

    /** Keeps listening until the screen closes, and connects again after a break. Returns when the shell has ended. */
    suspend fun listen(r: Int, c: Int) { var wait = 700L
        while (true) { var over = false
            try { p.m.link.call("shell", "mode" to p.mode, "id" to id, "rows" to r, "cols" to c).collect { e -> if (e.optString("t") == "shell") { take(e); wait = 700L; over = !e.optBoolean("alive", true) } }; if (over) return }
            catch (e: CancellationException) { throw e } catch (e: Throwable) { note = p.m.fail(e) }
            rows.clear(); delay(wait); wait = minOf(wait * 2, 10_000) } }
    // Takes over what changed: rows, the cursor, and what runs.
    private fun take(e: JSONObject) { note = ""; first = e.getInt("first"); count = e.getInt("count"); val s = e.getJSONObject("set"); for (k in s.keys()) rows[k.toInt()] = s.getJSONArray(k); for (k in rows.keys.toList()) if (k < first || k >= first + count) rows.remove(k)
        at = e.optJSONArray("cursor")?.let { it.getInt(0) to it.getInt(1) }; runs = e.word("runs"); folder = e.word("folder"); secret = e.optBoolean("secret"); by = e.word("by"); e.optJSONArray("size")?.let { size = it.getInt(0) to it.getInt(1) } }
    /** Sends letters as they are. After Ctrl was tapped, the next letter goes with it. */
    fun text(t: String) { if (t.isEmpty()) return; if (ctrl && t.length == 1 && t[0].lowercaseChar() in 'a'..'z') { ctrl = false; return key("ctrl+" + t.lowercase()) }; ctrl = false; line += t.replace('\n', '\r') to ""; send() }
    // Sends one key by its name, such as enter or ctrl+c.
    fun key(k: String) { line += "" to k; send() }
    // One request after the other, so that no key overtakes another.
    private fun send() { typed++; if (busy) return; busy = true
        p.go { try { while (line.isNotEmpty()) { var (t, k) = line.removeFirst(); while (k.isEmpty() && line.firstOrNull()?.second?.isEmpty() == true) t += line.removeFirst().first; p.m.one("shell_type", "mode" to p.mode, "id" to id, "text" to t, "key" to k) } } catch (e: CancellationException) { throw e } catch (e: Throwable) { line.clear(); note = p.m.fail(e) } finally { busy = false } } }
    // Asks the laptop for another size, for example after the keyboard came up.
    suspend fun fit(r: Int, c: Int) { if (size != 0 to 0 && size != r to c) try { p.m.one("shell_do", "mode" to p.mode, "id" to id, "do" to "size", "rows" to r, "cols" to c) } catch (e: CancellationException) { throw e } catch (e: Throwable) { note = p.m.fail(e) } }
}

/** An invisible field that hands every key of the phone's keyboard on, without suggestions and without keeping anything. */
class Keys(c: android.content.Context) : View(c) { var shell: Shell? = null
    init { isFocusable = true; isFocusableInTouchMode = true; importantForAutofill = IMPORTANT_FOR_AUTOFILL_NO; importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO }
    // Tells Android that this field takes text, so that the keyboard comes up.
    override fun onCheckIsTextEditor() = true
    // Brings the keyboard up, or puts it away.
    fun show(on: Boolean) { val i = context.getSystemService(InputMethodManager::class.java); if (on) { requestFocus(); post { i.showSoftInput(this, 0) } } else i.hideSoftInputFromWindow(windowToken, 0) }
    // Connects the keyboard to the shell, without suggestions and without learning what is typed.
    override fun onCreateInputConnection(o: EditorInfo): BaseInputConnection { o.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS; o.imeOptions = EditorInfo.IME_FLAG_NO_FULLSCREEN or EditorInfo.IME_FLAG_NO_EXTRACT_UI or EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING or EditorInfo.IME_ACTION_NONE
        return object : BaseInputConnection(this, false) { var half = ""  // half: letters that the keyboard may still change
            // A word that the keyboard is still changing. It waits until it is final.
            override fun setComposingText(t: CharSequence, n: Int): Boolean { half = t.toString(); return true }
            // Final letters go to the shell.
            override fun commitText(t: CharSequence, n: Int): Boolean { half = ""; shell?.text(t.toString()); return true }
            // The waiting word is final now.
            override fun finishComposingText(): Boolean { val t = half; half = ""; shell?.text(t); return true }
            // Deleting becomes the backspace key.
            override fun deleteSurroundingText(b: Int, a: Int): Boolean { if (half.isNotEmpty()) half = half.dropLast(b) else repeat(b.coerceAtMost(50)) { shell?.key("backspace") }; return true }
            // The button at the bottom right of the keyboard is Enter.
            override fun performEditorAction(a: Int): Boolean { finishComposingText(); shell?.key("enter"); return true }
            // Some keyboards send keys instead of letters.
            override fun sendKeyEvent(e: KeyEvent): Boolean { if (e.action == KeyEvent.ACTION_DOWN) press(e); return true } } }
    // A key of a real keyboard.
    override fun onKeyDown(k: Int, e: KeyEvent) = press(e) || super.onKeyDown(k, e)
    // A key that comes as a key and not as text, also from a real keyboard. True if it was meant for the shell.
    private fun press(e: KeyEvent): Boolean { val s = shell ?: return false
        val n = when (e.keyCode) { KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> "enter"; KeyEvent.KEYCODE_DEL -> "backspace"; KeyEvent.KEYCODE_FORWARD_DEL -> "delete"; KeyEvent.KEYCODE_TAB -> if (e.isShiftPressed) "shift+tab" else "tab"; KeyEvent.KEYCODE_ESCAPE -> "esc"
            KeyEvent.KEYCODE_DPAD_UP -> "up"; KeyEvent.KEYCODE_DPAD_DOWN -> "down"; KeyEvent.KEYCODE_DPAD_LEFT -> "left"; KeyEvent.KEYCODE_DPAD_RIGHT -> "right"; KeyEvent.KEYCODE_MOVE_HOME -> "home"; KeyEvent.KEYCODE_MOVE_END -> "end"; KeyEvent.KEYCODE_PAGE_UP -> "pageup"; KeyEvent.KEYCODE_PAGE_DOWN -> "pagedown"; else -> "" }
        if (n.isNotEmpty()) { s.key(n); return true }; if (e.isCtrlPressed && e.keyCode in KeyEvent.KEYCODE_A..KeyEvent.KEYCODE_Z) { s.key("ctrl+" + ('a' + (e.keyCode - KeyEvent.KEYCODE_A))); return true }
        val u = e.unicodeChar; if (u == 0 || u and android.view.KeyCharacterMap.COMBINING_ACCENT != 0) return false; s.text(String(Character.toChars(u))); return true }
}

private val INK = Color(0xFFDFE7E4); private val NIGHT = Color(0xFF0B181B); private val COLORS = longArrayOf(0xFF46585B, 0xFFFF7B72, 0xFF7EE787, 0xFFF0B445, 0xFF79B8FF, 0xFFD2A8FF, 0xFF76E3EA, 0xFFDFE7E4, 0xFF7D8F91, 0xFFFFA198, 0xFFA5F3B0, 0xFFFFD27A, 0xFFA5D0FF, 0xFFE2C5FF, 0xFFA5EEF3, 0xFFFFFFFF).map { Color(it) }
// A colour of the terminal: one of the first 16, one of the 256 that terminals know, or an exact one.
private fun tone(v: Any?): Color? = when (v) { is String -> try { Color(android.graphics.Color.parseColor(v)) } catch (e: IllegalArgumentException) { null }
    is Number -> v.toInt().let { n -> if (n < 16) COLORS[n.coerceAtLeast(0)] else if (n > 231) (8 + (n - 232) * 10).coerceAtMost(255).let { Color(it, it, it) } else { val f = { x: Int -> if (x == 0) 0 else 55 + x * 40 }; Color(f((n - 16) / 36), f((n - 16) / 6 % 6), f((n - 16) % 6)) } }; else -> null }
// How many cells a letter takes: two for Chinese and most emoji.
private fun cells(c: Int) = if (c in 0x1100..0x115F || c in 0x2E80..0xA4CF || c in 0xAC00..0xD7A3 || c in 0xF900..0xFAFF || c in 0xFE30..0xFE6F || c in 0xFF00..0xFF60 || c in 0x1F300..0x1FAFF) 2 else if (Character.getType(c) == Character.NON_SPACING_MARK.toInt()) 0 else 1
// One row with its colours, and the cursor if it is on this row.
private fun row(l: JSONArray?, cur: Int?, gold: Color) = buildAnnotatedString {
    if (l != null) for (i in 0 until l.length()) { val r = l.getJSONArray(i); var f = tone(r.opt(1)); var b = tone(r.opt(2)); val s = r.optInt(3); if (s and 16 != 0) { val x = f ?: INK; f = b ?: NIGHT; b = x }
        withStyle(SpanStyle((f ?: INK).let { if (s and 2 != 0) it.copy(alpha = .65f) else it }, fontWeight = if (s and 1 != 0) FontWeight.Bold else null, fontStyle = if (s and 4 != 0) FontStyle.Italic else null, background = b ?: Color.Unspecified, textDecoration = if (s and 40 != 0) TextDecoration.combine(listOfNotNull(TextDecoration.Underline.takeIf { s and 8 != 0 }, TextDecoration.LineThrough.takeIf { s and 32 != 0 })) else null)) { append(r.getString(0)) } }
    if (cur != null) { val t = toAnnotatedString().text; var i = 0; var x = 0; while (i < t.length && x < cur) { val c = t.codePointAt(i); x += cells(c); i += Character.charCount(c) }; if (i >= t.length) { i += maxOf(0, cur - x); while (x <= cur) { append(' '); x++ } }
        val n = toAnnotatedString().text; addStyle(SpanStyle(NIGHT, background = gold), i.coerceAtMost(n.length - 1), (i + (if (i < n.length) Character.charCount(n.codePointAt(i)) else 1)).coerceAtMost(n.length)) } }

/** The screen with the shell: the terminal, a row of keys that phones don't have, and what runs in it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable fun ShellView(p: Pane) { val id = p.id ?: return; val s = remember(id) { Shell(p, id) }; val c = LocalContext.current; val keys = remember(id) { Keys(c).also { it.shell = s } }; val list = rememberLazyListState(); var stick by remember(id) { mutableStateOf(true) }; val dragged by list.interactionSource.collectIsDraggedAsState(); var sure by remember { mutableStateOf(false) }; var up by remember { mutableStateOf(true) }
    val out = { keys.show(false); p.shellOpen = false }; BackHandler { out() }; val gold = COLORS[3]; val st = TextStyle(INK, 12.sp, fontFamily = FontFamily.Monospace, lineHeight = 16.sp, platformStyle = PlatformTextStyle(false), lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)); val ink = MaterialTheme.colorScheme.onSurface
    Column(Modifier.fillMaxSize().imePadding()) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(16.dp, 10.dp), verticalAlignment = Alignment.CenterVertically) { Icon(painterResource(R.drawable.ic_shell), null, Modifier.size(20.dp), tint = if (s.runs.isNotEmpty()) gold else ink); Spacer(Modifier.width(10.dp))
            Text(if (s.note.isNotEmpty()) s.note else if (s.secret) "Type your password here. Juno can't see it." else if (s.runs.isNotEmpty()) (if (s.by == "juno") "Juno runs ${s.runs}" else "${s.runs} is running") else "Shell in " + shorten(p, s.folder), maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall, color = if (s.note.isNotEmpty()) MaterialTheme.colorScheme.error else ink) }
        if (p.asks.isNotEmpty() || p.forms.isNotEmpty()) Button(out, Modifier.fillMaxWidth().padding(12.dp, 0.dp, 12.dp, 8.dp)) { Text("Juno has a question. Go to the chat") }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().background(NIGHT).pointerInput(id) { detectTapGestures { up = true; keys.show(true) } }) { val m = rememberTextMeasurer(); val one = remember(m, LocalDensity.current) { m.measure("M".repeat(40), st, softWrap = false).size.width / 40f }; val d = LocalDensity.current; val rh = with(d) { 16.sp.toDp() }
            val cols = with(d) { ((maxWidth - 16.dp).toPx() / one).toInt() }.coerceIn(20, 300); val high = ((maxHeight - 12.dp) / rh).toInt().coerceIn(4, 200)
            LaunchedEffect(id) { s.listen(high, cols); p.shellOpen = false }; LaunchedEffect(high, cols, s.typed) { if (s.typed == 0) delay(250); s.fit(high, cols) }
            AndroidView({ keys }, Modifier.size(1.dp)); LaunchedEffect(id) { keys.show(true) }
            LaunchedEffect(dragged) { if (dragged) stick = false else if (!list.canScrollForward) stick = true }; LaunchedEffect(s.typed) { stick = true }
            LaunchedEffect(id) { snapshotFlow { !list.canScrollForward && !dragged }.collect { if (it) stick = true } }
            LaunchedEffect(stick) { if (stick) snapshotFlow { Triple(s.first + s.count, list.canScrollForward, high) }.collect { if (s.count > 0) list.scrollToItem(s.count - 1, 100_000) } }
            LazyColumn(Modifier.fillMaxSize(), list, PaddingValues(8.dp, 6.dp)) { items(s.count, { s.first + it }) { i -> val n = s.first + i; val l = s.rows[n]; val cur = s.at?.takeIf { it.first == n }?.second; BasicText(remember(l, cur) { row(l, cur, gold) }, Modifier.height(rh), st, softWrap = false, maxLines = 1) } } }
        Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer).horizontalScroll(rememberScrollState()).padding(6.dp, 4.dp), Arrangement.spacedBy(4.dp)) {
            val key = @Composable { t: String, say: String, on: Boolean, go: () -> Unit -> Surface(go, Modifier.height(44.dp).widthIn(44.dp).semantics { contentDescription = say }, shape = MaterialTheme.shapes.small, color = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest) { Box(Modifier.padding(horizontal = 10.dp), Alignment.Center) { Text(t, style = mono) } } }
            key("Ctrl", "Control, for the next letter", s.ctrl) { s.ctrl = !s.ctrl }; key("^C", "Stop, control C", false) { s.key("ctrl+c") }; key("Tab", "Tab", false) { s.key("tab") }; key("Esc", "Escape", false) { s.key("esc") }
            for ((t, k) in listOf("↑" to "up", "↓" to "down", "←" to "left", "→" to "right")) key(t, "Arrow $k", false) { s.key(k) }
            for (t in listOf("/", "-", "|", "~", "*", "\"", "$", "&", ">")) key(t, t, false) { s.text(t) }; key("^D", "End of input, control D", false) { s.key("ctrl+d") }; key("Home", "Start of the line", false) { s.key("home") }; key("End", "End of the line", false) { s.key("end") } }
        Surface(color = MaterialTheme.colorScheme.surfaceContainer) { Row(Modifier.fillMaxWidth().then(if (WindowInsets.isImeVisible) Modifier else Modifier.navigationBarsPadding()).padding(8.dp, 0.dp, 8.dp, 4.dp), Arrangement.SpaceBetween) {
            TextButton(out) { Icon(painterResource(R.drawable.ic_close), null); Spacer(Modifier.width(6.dp)); Text("Hide") }
            TextButton({ val t = c.getSystemService(ClipboardManager::class.java).primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(c)?.toString().orEmpty(); s.text(t) }) { Text("Paste") }
            TextButton({ up = !up; keys.show(up) }) { Text("Keyboard") }
            TextButton({ if (s.runs.isNotEmpty()) sure = true else p.endShell() }) { Text("End") } } } }
    if (sure) AlertDialog({ sure = false }, { TextButton({ sure = false; p.endShell() }) { Text("End it") } }, dismissButton = { TextButton({ sure = false }) { Text("Keep it") } }, title = { Text("End the shell?") }, text = { Text("${s.runs} is still running in it and ends too.") })
    DisposableEffect(id) { onDispose { keys.show(false); keys.shell = null } } }
