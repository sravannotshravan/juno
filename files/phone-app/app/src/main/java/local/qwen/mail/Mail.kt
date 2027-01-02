package local.qwen.mail

import android.app.Application
import android.app.KeyguardManager
import android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_WEAK
import android.hardware.biometrics.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import android.hardware.biometrics.BiometricPrompt
import android.net.ConnectivityManager
import android.net.Network
import android.os.*
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.dp
import androidx.lifecycle.*
import com.journeyapps.barcodescanner.*
import java.security.SecureRandom
import kotlinx.coroutines.*
import local.qwen.chat.Little
import local.qwen.chat.Mailing
import local.qwen.chat.R
import local.qwen.chat.day
import local.qwen.chat.gold
import org.json.JSONArray
import org.json.JSONObject

data class Item(val account: String, val uid: String, val from: String, val subject: String, val seen: Boolean, val ts: Long) { val key get() = "$account|$uid" }
data class Mail(val from: String, val date: String, val subject: String, val body: String, val files: List<String>, val replyTo: String, val sender: String, val mid: String)
data class Draft(val account: String, val folder: String, val uid: String, val text: String)
/** One question and everything Qwen thought, did and said about it. Trail entries are (is a step, text). */
class Turn(val question: String) {
    val trail = mutableStateListOf<Pair<Boolean, String>>(); var answer by mutableStateOf(""); var draft by mutableStateOf<Draft?>(null); var error by mutableStateOf(""); var busy by mutableStateOf(true); var open by mutableStateOf(true)
    // Takes over one piece of news: thinking, a step, more of the answer, or a draft.
    fun event(e: JSONObject) {
        val v = e.optString("v")
        when (e.getString("t")) {
            "think" -> { if (trail.lastOrNull()?.first == false) trail[trail.size - 1] = false to trail.last().second + v else trail.add(false to v) }
            "step" -> { answer = ""; trail.add(true to v) }
            "text" -> answer += v
            "ok" -> { answer = e.optString("text"); e.optJSONObject("draft")?.let { draft = Draft(it.getString("account"), it.optString("folder", "INBOX"), it.getString("uid"), it.getString("text")) } }
        }
    }
}

class Model(app: Application) : AndroidViewModel(app) {
    val link = Link(app, Store(app))
    var paired by mutableStateOf(link.laptop != null); var locked by mutableStateOf(true); var tab by mutableIntStateOf(0)
    var note by mutableStateOf(""); var busy by mutableStateOf(false)
    var items by mutableStateOf(listOf<Item>()); var more by mutableStateOf(false); var problem by mutableStateOf(""); var loading by mutableStateOf(false)
    var accounts by mutableStateOf(listOf<String>()); var account by mutableStateOf(""); var search by mutableStateOf(""); var unread by mutableStateOf(false); var limit = 40
    var open by mutableStateOf<Draft?>(null); var mail by mutableStateOf<Mail?>(null); var side by mutableStateOf<Turn?>(null)
    var want by mutableStateOf(""); var reply by mutableStateOf(""); var writing by mutableStateOf(false); var sending by mutableStateOf(false); var mailed by mutableStateOf(false)
    val turns = mutableStateListOf<Turn>()
    /** The emails that are picked, or nothing while nobody picks. */ var picked by mutableStateOf<Set<String>?>(null); /** Emails that are about to go to the trash, while the two questions are asked. */ var doomed by mutableStateOf<List<Item>>(emptyList()); var moving by mutableStateOf(false)
    private var listing: Job? = null; private var reading: Job? = null; private var helping: Job? = null
    private var nonce = ""; private var nonceFor = ""

    // Turns an error into words. If the laptop has removed this phone, forgets the pairing.
    private fun fail(e: Throwable): String {
        if (e is CancellationException) throw e
        if ((e as? LinkError)?.unpaired == true) { link.forget(); paired = false; clear(); note = e.message ?: "" }
        return e.message?.takeIf { e is LinkError } ?: "Something went wrong. Try again."
    }
    // Forgets all mail that is shown.
    private fun clear() { items = emptyList(); mail = null; open = null; turns.clear(); side = null; reply = ""; want = ""; accounts = emptyList(); account = ""; picked = null; doomed = emptyList() }
    // Pairs with the laptop's mail link.
    fun pair(code: String) = viewModelScope.launch {
        busy = true; note = ""
        try { link.pair(code, Build.MODEL); paired = true; locked = false; load() } catch (e: Throwable) { note = fail(e) } finally { busy = false }
    }
    // Forgets the laptop.
    fun unpair() { link.forget(); paired = false; clear() }
    // Gets the list of mails, or 40 more.
    fun load(extra: Boolean = false) {
        listing?.cancel(); limit = if (extra) minOf(limit + 40, 200) else 40
        listing = viewModelScope.launch {
            loading = true
            try {
                link.call("list", "account" to account, "text" to search, "unread" to unread, "limit" to limit).collect { e ->
                    items = e.getJSONArray("items").objects().map { Item(it.getString("account"), it.getString("uid"), it.getString("from"), it.getString("subject"), it.getBoolean("seen"), it.getLong("ts")) }
                    more = e.getBoolean("more") && limit < 200; problem = e.getJSONArray("problems").strings().joinToString("\n")
                }
                if (accounts.isEmpty()) link.call("status").collect { accounts = it.getJSONArray("accounts").strings() }
            } catch (e: Throwable) { problem = fail(e) } finally { if (listing === coroutineContext[Job]) loading = false }
        }
    }
    // Moves the emails that the user said yes to twice into the trash of their account.
    fun trash() {
        val l = doomed; doomed = emptyList(); if (l.isEmpty() || moving) return
        viewModelScope.launch {
            moving = true; val app = getApplication<Application>(); val say = { t: String -> Toast.makeText(app, t, Toast.LENGTH_LONG).show() }
            try {
                var bad = ""; link.call("trash", "items" to JSONArray(l.map { JSONObject().put("account", it.account).put("uid", it.uid).put("from", it.from).put("subject", it.subject) })).collect { bad = it.getJSONArray("problems").strings().joinToString("\n") }
                picked = null; if (open?.let { o -> l.any { it.account == o.account && it.uid == o.uid } } == true) close()
                say(bad.ifEmpty { if (l.size == 1) "Moved to the trash" else "Moved to the trash: ${l.size} emails" }); load()
            } catch (e: Throwable) { say(fail(e)) } finally { moving = false }
        }
    }
    // Removes an account from the laptop. The mailbox itself stays as it is.
    fun remove(a: String) = viewModelScope.launch { try { link.call("forget", "account" to a).collect { accounts = it.getJSONArray("accounts").strings() }; if (account == a) account = ""; items = items.filter { it.account != a }; if (accounts.isNotEmpty()) load() } catch (e: Throwable) { Toast.makeText(getApplication(), fail(e), Toast.LENGTH_LONG).show() } }
    // Opens a mail, with a draft if there is one.
    fun show(d: Draft) {
        reading?.cancel(); helping?.cancel(); writing = false; open = d; mail = null; side = null; want = ""; reply = d.text; note = ""
        reading = viewModelScope.launch {
            try { link.call("read", "account" to d.account, "folder" to d.folder, "uid" to d.uid).collect { e -> mail = Mail(e.getString("from"), e.getString("date"), e.getString("subject"), e.getString("body"), e.getJSONArray("files").strings(), e.getString("reply_to"), e.getString("sender"), e.getString("mid")) } }
            catch (e: Throwable) { note = fail(e) }
        }
    }
    // Closes the open mail.
    fun close() { reading?.cancel(); helping?.cancel(); writing = false; open = null; mail = null; side = null; note = "" }
    // Has the model sum up the mail or write a reply. If that fails, your own text comes back.
    fun help(op: String) {
        val d = open ?: return; val before = reply; helping?.cancel(); val t = Turn(op); side = t; if (op == "draft") writing = true; note = ""
        helping = viewModelScope.launch {
            try {
                link.call(op, "account" to d.account, "folder" to d.folder, "uid" to d.uid, "want" to want).collect { t.event(it); if (op == "draft" && t.answer.isNotEmpty()) reply = t.answer }
                if (op == "draft") t.answer = ""
            } catch (e: Throwable) { if (op == "draft") { reply = before; t.answer = "" }; t.error = fail(e) }
            finally { t.busy = false; if (side === t) writing = false }
        }
    }
    // Sends the reply. A one-time number keeps it from going out twice.
    fun send() {
        val d = open ?: return; val m = mail ?: return; val text = reply.trim(); if (text.isEmpty() || writing || sending) return
        val what = "${d.account}|${d.uid}|$text"
        if (what != nonceFor) { nonce = ByteArray(16).also { SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }; nonceFor = what }
        viewModelScope.launch {
            sending = true; mailed = false; note = ""
            try {
                link.call("send", "account" to d.account, "folder" to d.folder, "uid" to d.uid, "to" to m.replyTo, "mid" to m.mid, "text" to text, "nonce" to nonce).collect { }
                mailed = true; nonceFor = ""; Toast.makeText(getApplication(), "Sent to ${m.replyTo}", Toast.LENGTH_LONG).show(); if (open === d) { reply = ""; want = "" }
            } catch (e: Throwable) { note = fail(e) } finally { sending = false }
        }
    }
    // Asks a question about the mail.
    fun ask(q: String) {
        if (q.isBlank() || turns.lastOrNull()?.busy == true) return
        val new = turns.none { it.error.isEmpty() }; val t = Turn(q.trim()); turns.add(t)
        viewModelScope.launch { try { link.call("ask", "text" to t.question, "new" to new).collect { t.event(it) } } catch (e: Throwable) { t.error = fail(e) } finally { t.busy = false } }
    }
    private var left = 0L
    // The app is out of sight.
    fun away() { left = SystemClock.elapsedRealtime() }
    // The app is open again: connects anew after a pause, and locks after a minute.
    fun back() { val gone = if (left > 0) SystemClock.elapsedRealtime() - left else 0; left = 0; if (gone > 20_000 && turns.none { it.busy } && !sending && !writing) link.drop(); if (gone > 60_000) locked = true }
}
// The entries of a list as objects.
fun JSONArray.objects() = (0 until length()).map { getJSONObject(it) }
// The entries of a list as texts.
fun JSONArray.strings() = (0 until length()).map { getString(it) }

// An icon with a name for screen readers.
@Composable fun Icon(id: Int, what: String?) = androidx.compose.material3.Icon(painterResource(id), what)

// The page for pairing the mail.
@Composable fun Pairing(m: Model) {
    var typed by remember { mutableStateOf("") }; var typing by remember { mutableStateOf(false) }
    val scan = rememberLauncherForActivityResult(ScanContract()) { r -> r.contents?.let { m.pair(it) } }
    Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(28.dp), Arrangement.Center) {
        Text("Connect your mail", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(16.dp))
        Text("Mail has its own connection.\n\n1. On the laptop, open Qwen Mail.\n2. Open the menu and choose Phone.\n3. Turn on phone access and show the code.\n4. Scan it here.", style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(28.dp))
        Button({ scan.launch(ScanOptions().setDesiredBarcodeFormats(ScanOptions.QR_CODE).setPrompt("Point at the code on your laptop").setBeepEnabled(false).setOrientationLocked(false)) }, Modifier.fillMaxWidth(), enabled = !m.busy) { Text(if (m.busy) "Connecting…" else "Scan the code") }
        TextButton({ typing = !typing }, Modifier.align(Alignment.CenterHorizontally)) { Text("Paste the code instead") }
        if (typing) { OutlinedTextField(typed, { typed = it }, Modifier.fillMaxWidth(), label = { Text("Code") }, singleLine = true, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go), keyboardActions = KeyboardActions { if (!m.busy && typed.isNotBlank()) m.pair(typed) }); TextButton({ m.pair(typed) }, enabled = !m.busy && typed.isNotBlank()) { Text("Connect") } }
        if (m.note.isNotEmpty()) Text(m.note, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 12.dp))
    }
}

// The Mail tab with its pages.
@Composable fun Home(m: Model, menu: () -> Unit) {
    BackHandler(m.tab != 0) { m.tab = 0 }
    Scaffold(bottomBar = { NavigationBar { NavigationBarItem(false, menu, { Icon(R.drawable.ic_menu, null) }, label = { Text("Menu") })
        listOf(R.drawable.ic_mail to "Inbox", R.drawable.ic_ask to "Ask", R.drawable.ic_set to "Laptop").forEachIndexed { i, (icon, name) -> NavigationBarItem(m.tab == i, { m.tab = i }, { Icon(icon, null) }, label = { Text(name) }) }
    } }) { p -> Box(Modifier.padding(p).consumeWindowInsets(p).imePadding().fillMaxSize()) { when (m.tab) { 0 -> Inbox(m); 1 -> Ask(m); else -> Laptop(m) } } }
}

/** The round picture of a sender: the first letters of the name. Bright while the mail is unread. */
@Composable fun Face(from: String, bright: Boolean, size: Int = 40) { val n = sender(from).split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotEmpty() }; val t = (n.firstOrNull()?.take(1) ?: "?") + if (n.size > 1) n.last().take(1) else ""; val back = if (bright) gold else MaterialTheme.colorScheme.secondaryContainer
    Box(Modifier.size(size.dp).clip(CircleShape).background(back), Alignment.Center) { Text(t.uppercase(), color = if (bright) (if (back.luminance() > .35f) androidx.compose.ui.graphics.Color(0xFF12191B) else androidx.compose.ui.graphics.Color.White) else MaterialTheme.colorScheme.onSecondaryContainer, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall, modifier = Modifier.clearAndSetSemantics { }) } }
// The colour that stands for an account.
fun dot(n: Int) = androidx.compose.ui.graphics.Color(listOf(0xFFE2980C, 0xFF3F9C8F, 0xFF8A6FD1, 0xFFD9576F, 0xFF4B8FD6, 0xFF7A9A3C)[maxOf(n, 0) % 6])
/** Two questions before emails go to the trash, one after the other, each saying what will happen. */
@Composable fun Doom(m: Model) { val l = m.doomed; if (l.isEmpty()) return; var second by remember(l) { mutableStateOf(false) }; var wait by remember(second) { mutableStateOf(second) }; LaunchedEffect(second) { if (second) { delay(800); wait = false } }; val n = l.size; val what = if (n == 1) "this email" else "$n emails"; val red = MaterialTheme.colorScheme.error
    AlertDialog({ m.doomed = emptyList() }, { TextButton({ if (second) m.trash() else second = true }, enabled = !wait) { Text(if (!second) "Move to trash" else if (n == 1) "Yes, move it" else "Yes, move them", color = if (wait) red.copy(alpha = .4f) else red) } }, dismissButton = { TextButton({ m.doomed = emptyList() }) { Text("Cancel") } }, title = { Text(if (second) "Are you sure?" else "Move $what to the trash?") },
        text = { Text(if (!second) l.take(6).joinToString("\n") { "“${it.subject.take(70).ifEmpty { "(no subject)" }}” from ${sender(it.from)}" } + (if (n > 6) "\nand ${n - 6} more" else "") else "Second and last check. ${if (n == 1) "It goes" else "They go"} to the trash of ${l.map { it.account }.distinct().joinToString()}. You can get ${if (n == 1) "it" else "them"} back there until your provider empties it.") }) }

// The list of mails with its search. Holding one starts picking several.
@OptIn(ExperimentalFoundationApi::class)
@Composable fun Inbox(m: Model) = Column(Modifier.fillMaxSize()) { val soft = MaterialTheme.colorScheme.onSurfaceVariant; val picks = m.picked; BackHandler(picks != null) { m.picked = null }
    Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(20.dp, 10.dp, 8.dp, 2.dp), verticalAlignment = Alignment.CenterVertically) {
        if (picks == null) { Text("Inbox", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() }); val n = m.items.count { !it.seen }; if (n > 0) Text("$n${if (m.more) "+" else ""} unread", Modifier.padding(start = 12.dp, top = 6.dp).weight(1f), color = soft, style = MaterialTheme.typography.bodyMedium) else Spacer(Modifier.weight(1f)); TextButton({ m.picked = emptySet() }, enabled = m.items.isNotEmpty()) { Text("Select") } }
        else { Text(if (picks.isEmpty()) "Pick emails" else "${picks.size} picked", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge); IconButton({ m.doomed = m.items.filter { it.key in picks } }, enabled = picks.isNotEmpty() && !m.moving) { Icon(R.drawable.ic_delete, "Move to trash") }; TextButton({ m.picked = null }) { Text("Done") } } }
    if (m.loading || m.moving) LinearProgressIndicator(Modifier.fillMaxWidth()) else Spacer(Modifier.height(4.dp))
    if (m.problem.isNotEmpty()) Text(m.problem, Modifier.padding(20.dp, 8.dp), color = MaterialTheme.colorScheme.error)
    LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(8.dp, 0.dp, 8.dp, 8.dp)) {
        var last = ""; m.items.forEach { x -> val d = day(x.ts)
            if (d != last) { last = d; item("day$d${x.key}") { Text(d, Modifier.padding(12.dp, 14.dp, 12.dp, 4.dp).semantics { heading() }, color = soft, style = MaterialTheme.typography.labelLarge) } }
            item(x.key) { val on = picks?.contains(x.key) == true; val flip = { m.picked = (m.picked ?: emptySet()).let { if (x.key in it) it - x.key else it + x.key } }
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (on) MaterialTheme.colorScheme.surfaceContainerHigh else androidx.compose.ui.graphics.Color.Transparent).combinedClickable(onLongClickLabel = "Pick several", onLongClick = flip) { if (picks != null) flip() else m.show(Draft(x.account, "INBOX", x.uid, "")) }.padding(12.dp, 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (picks == null) Face(x.from, !x.seen) else Box(Modifier.size(40.dp), Alignment.Center) { Checkbox(on, null) }
                    Column(Modifier.padding(start = 14.dp).weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) { Text(sender(x.from), Modifier.weight(1f).semantics { if (!x.seen) stateDescription = "Unread" }, fontWeight = if (x.seen) FontWeight.Medium else FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis); Text(time(x.ts), Modifier.padding(start = 10.dp), style = MaterialTheme.typography.labelMedium, color = soft) }
                        Row(verticalAlignment = Alignment.CenterVertically) { Text(x.subject.ifEmpty { "(no subject)" }, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, color = if (x.seen) soft else MaterialTheme.colorScheme.onSurface, fontWeight = if (x.seen) FontWeight.Normal else FontWeight.Medium, style = MaterialTheme.typography.bodyMedium)
                            if (m.accounts.size > 1 && m.account.isEmpty()) Box(Modifier.padding(start = 10.dp).size(8.dp).clip(CircleShape).background(dot(m.accounts.indexOf(x.account))).semantics { contentDescription = x.account }) } } } } }
        if (m.items.isEmpty() && !m.loading && m.problem.isEmpty()) item { Text("No emails here.", Modifier.padding(16.dp, 24.dp), color = soft) }
        if (m.more) item { TextButton({ m.load(true) }, Modifier.fillMaxWidth()) { Text("Show older") } }
    }
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(12.dp, 4.dp), Arrangement.spacedBy(8.dp)) {
        FilterChip(m.unread, { m.unread = !m.unread; m.load() }, { Text("Unread") })
        if (m.accounts.size > 1) m.accounts.forEachIndexed { i, a -> FilterChip(m.account == a, { m.account = if (m.account == a) "" else a; m.load() }, { Text(a) }, leadingIcon = { Box(Modifier.size(8.dp).clip(CircleShape).background(dot(i))) }) }
    }
    Row(Modifier.padding(12.dp, 0.dp, 4.dp, 8.dp), verticalAlignment = Alignment.CenterVertically) {
        val none = androidx.compose.ui.graphics.Color.Transparent; TextField(m.search, { m.search = it }, Modifier.weight(1f), placeholder = { Text("Search mail") }, singleLine = true, shape = RoundedCornerShape(12.dp), colors = TextFieldDefaults.colors(focusedIndicatorColor = none, unfocusedIndicatorColor = none),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions { m.load() })
        IconButton({ m.load() }) { Icon(R.drawable.ic_refresh, "Refresh") }
    }
    Doom(m)
}
// The time of a mail: the hour today, otherwise the date.
fun time(ts: Long): String { if (ts == 0L) return ""; val t = java.time.Instant.ofEpochSecond(ts).atZone(java.time.ZoneId.systemDefault()); return t.format(java.time.format.DateTimeFormatter.ofPattern(if (t.toLocalDate() == java.time.LocalDate.now()) "HH:mm" else "d MMM")) }

// One mail, with its summary, the reply and Send.
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun Reader(m: Model) {
    BackHandler { m.close() }; Doom(m)
    var sure by remember { mutableStateOf(false) }; val mail = m.mail; val focus = LocalFocusManager.current; val at = rememberScrollState(); val go = rememberCoroutineScope()
    Scaffold(topBar = { TopAppBar({ Text(m.open?.account ?: "", maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium) }, actions = { IconButton({ val o = m.open; if (o != null && mail != null) m.doomed = listOf(m.items.find { it.account == o.account && it.uid == o.uid } ?: Item(o.account, o.uid, mail.from, mail.subject, true, 0)) }, enabled = mail != null && m.open?.folder == "INBOX" && !m.moving && !m.sending) { Icon(R.drawable.ic_delete, "Move to trash") } }) }, bottomBar = { Surface(color = MaterialTheme.colorScheme.surfaceContainer) { Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(8.dp, 4.dp), Arrangement.SpaceBetween) {
        TextButton({ m.close() }) { Icon(R.drawable.ic_back, null); Spacer(Modifier.width(6.dp)); Text("Back") }
        TextButton({ go.launch { at.animateScrollTo(0) }; m.help("summarise") }, enabled = mail != null && m.side?.busy != true) { Text("Summarise") }
        TextButton({ go.launch { at.animateScrollTo(at.maxValue) } }, enabled = mail?.replyTo?.isNotEmpty() == true) { Text("Reply") } } } }) { p ->
        Column(Modifier.padding(p).consumeWindowInsets(p).imePadding().fillMaxSize().verticalScroll(at).padding(16.dp, 0.dp, 16.dp, 24.dp), Arrangement.spacedBy(14.dp)) {
            if (mail == null) { if (m.note.isEmpty()) CircularProgressIndicator(Modifier.padding(24.dp).align(Alignment.CenterHorizontally)) else Text(m.note, color = MaterialTheme.colorScheme.error); return@Column }
            Column { Text(mail.subject.ifEmpty { "(no subject)" }, style = MaterialTheme.typography.headlineSmall); Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) { Face(mail.from, false, 42); Column(Modifier.padding(start = 12.dp)) { Text(mail.from, fontWeight = FontWeight.Medium); Text(mail.date, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) } }
                if (mail.files.isNotEmpty()) Text("Attachments: " + mail.files.joinToString(), style = MaterialTheme.typography.bodySmall) }
            m.side?.takeIf { it.question != "draft" }?.let { Thinking(it) }
            SelectionContainer { Text(mail.body, style = MaterialTheme.typography.bodyLarge) }
            HorizontalDivider()
            if (mail.replyTo.isEmpty()) { Text("This email has no address to reply to."); return@Column }
            OutlinedTextField(m.want, { m.want = it }, Modifier.fillMaxWidth(), label = { Text("What should it say?") }, placeholder = { Text("Or leave empty for a suggestion") })
            FilledTonalButton({ focus.clearFocus(); m.help("draft") }, enabled = m.side?.busy != true && !m.sending) { Text(if (m.writing) "Writing…" else "Write it for me") }
            m.side?.takeIf { it.question == "draft" }?.let { Thinking(it, false) }
            OutlinedTextField(m.reply, { if (!m.writing && !m.sending) m.reply = it }, Modifier.fillMaxWidth(), label = { Text("Your reply") }, minLines = 4, readOnly = m.writing || m.sending)
            Text("To: ${mail.replyTo}\nFrom: ${m.open?.account}", style = MaterialTheme.typography.bodySmall)
            if (mail.replyTo != mail.sender) Text("Careful: replies go to ${mail.replyTo}, not to the sender, ${mail.sender}.", color = MaterialTheme.colorScheme.error)
            if (m.note.isNotEmpty()) Text(m.note, color = MaterialTheme.colorScheme.error)
            Mailing(m.sending, m.mailed, mail.replyTo)
            if (!m.sending) Button({ focus.clearFocus(); sure = true }, Modifier.align(Alignment.End), enabled = m.reply.isNotBlank() && !m.writing && !m.sending) { Icon(R.drawable.ic_send, null); Spacer(Modifier.width(8.dp)); Text("Send") }
            if (sure) AlertDialog({ sure = false }, { TextButton({ sure = false; m.send() }) { Text("Send") } }, dismissButton = { TextButton({ sure = false }) { Text("Cancel") } }, title = { Text("Send this reply?") },
                text = { Text("To ${mail.replyTo}, from ${m.open?.account}." + if (mail.replyTo != mail.sender) "\n\nThis is not the sender's address." else "") })
        }
    }
}

/** Qwen's thinking and steps as they happen, then its answer. */
@Composable fun Thinking(t: Turn, answer: Boolean = true) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
    if (t.trail.isNotEmpty()) TextButton({ t.open = !t.open }, contentPadding = PaddingValues(0.dp)) { Text(if (t.open) "Hide thinking" else "Show thinking") }
    if (t.open) t.trail.forEach { (step, s) -> if (s.isNotBlank()) { if (step) Text("→ $s", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        else Row(Modifier.height(IntrinsicSize.Min)) { Box(Modifier.width(2.dp).fillMaxHeight().background(MaterialTheme.colorScheme.outlineVariant)); Text(s.trim(), Modifier.padding(start = 10.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) } } }
    if (t.busy && (t.answer.isEmpty() || t.question == "draft")) Little(if (t.question == "draft") "draft" else "mail", when (t.question) { "draft" -> "A reply for you to check"; "summarise" -> "Summing it up"; else -> t.trail.lastOrNull { it.first }?.second ?: "Thinking" })
    if (answer && t.answer.isNotEmpty()) Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) { SelectionContainer { Text(pretty(t.answer), Modifier.padding(14.dp)) } }
    if (t.error.isNotEmpty()) Text(t.error, color = MaterialTheme.colorScheme.error)
}

// The page for questions about the mail.
@Composable fun Ask(m: Model) = Column(Modifier.fillMaxSize()) {
    var q by remember { mutableStateOf("") }; val scroll = rememberScrollState(); val focus = LocalFocusManager.current; val last = m.turns.lastOrNull()
    LaunchedEffect(m.turns.size) { scroll.animateScrollTo(scroll.maxValue) }
    LaunchedEffect(last?.answer?.length, last?.trail?.size, last?.trail?.lastOrNull()?.second?.length, last?.draft) { if (scroll.maxValue - scroll.value < 500) scroll.scrollTo(scroll.maxValue) }
    Column(Modifier.weight(1f).verticalScroll(scroll).padding(16.dp), Arrangement.spacedBy(14.dp)) {
        if (m.turns.isEmpty()) { Text("Ask about your mail", style = MaterialTheme.typography.headlineSmall); Text("The model runs on your laptop. It can search and read your mail and write replies for you to check.")
            listOf("What needs my attention?", "Summarise today's emails", "Who is waiting for a reply from me?").forEach { SuggestionChip({ m.ask(it) }, { Text(it) }) } }
        m.turns.forEach { t ->
            Surface(Modifier.align(Alignment.End).padding(start = 40.dp), RoundedCornerShape(16.dp), MaterialTheme.colorScheme.primary) { Text(t.question, Modifier.padding(14.dp, 10.dp)) }
            Thinking(t); t.draft?.let { d -> Button({ m.show(d) }) { Text("Check the reply") } }
        }
    }
    Row(Modifier.padding(12.dp, 8.dp), verticalAlignment = Alignment.CenterVertically) {
        val go = { if (last?.busy != true) { focus.clearFocus(); m.ask(q); q = "" } }
        OutlinedTextField(q, { q = it }, Modifier.weight(1f), placeholder = { Text("Ask about your mail") }, shape = RoundedCornerShape(24.dp), maxLines = 4, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send), keyboardActions = KeyboardActions { go() })
        IconButton(go, enabled = q.isNotBlank() && last?.busy != true) { Icon(R.drawable.ic_send, "Ask") }
    }
    if (m.turns.isNotEmpty() && last?.busy != true) TextButton({ m.turns.clear() }, Modifier.align(Alignment.CenterHorizontally)) { Text("New conversation") }
}

// The page with the laptop, the connection and how to unpair.
@Composable fun Laptop(m: Model) = Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), Arrangement.spacedBy(12.dp)) { var gone by remember { mutableStateOf<String?>(null) }
    val route by m.link.route.collectAsState(); var sure by remember { mutableStateOf(false) }; var qwen by remember { mutableStateOf("Checking…") }
    LaunchedEffect(Unit) { qwen = try { var s = ""; m.link.call("status").collect { s = it.getString("qwen"); m.accounts = it.getJSONArray("accounts").strings() }; when (s) { "on" -> "The model is awake"; "asleep" -> "The model is asleep. It wakes up when you ask something."; else -> "The model's service is not running" } } catch (e: LinkError) { e.message ?: "" } }
    Text(m.link.store["name"] ?: "Your laptop", style = MaterialTheme.typography.headlineSmall)
    Text(qwen); if (route.isNotEmpty()) Text(route, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text("Your laptop must be on, awake and online. Email is read from it each time and is not saved on this phone.", color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text("Accounts", Modifier.padding(top = 10.dp).semantics { heading() }, style = MaterialTheme.typography.titleMedium)
    m.accounts.forEachIndexed { i, a -> Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(10.dp).clip(CircleShape).background(dot(i))); Text(a, Modifier.weight(1f).padding(horizontal = 12.dp), maxLines = 1, overflow = TextOverflow.Ellipsis); IconButton({ gone = a }) { Icon(R.drawable.ic_delete, "Remove $a") } } }
    Text("New accounts are added on the laptop, in Qwen Mail.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
    gone?.let { a -> AlertDialog({ gone = null }, { TextButton({ gone = null; m.remove(a) }) { Text("Remove", color = MaterialTheme.colorScheme.error) } }, dismissButton = { TextButton({ gone = null }) { Text("Cancel") } }, title = { Text("Remove $a?") }, text = { Text("Qwen Mail on your laptop forgets this account. Your emails are not touched. To add it again you need the laptop.") }) }
    OutlinedButton({ sure = true }, Modifier.padding(top = 10.dp)) { Text("Disconnect this phone") }
    if (sure) AlertDialog({ sure = false }, { TextButton({ sure = false; m.unpair() }) { Text("Disconnect") } }, dismissButton = { TextButton({ sure = false }) { Text("Cancel") } }, title = { Text("Disconnect from the laptop?") }, text = { Text("You will need to scan a new code to use it again. Also remove this phone under Phone in Qwen Mail on the laptop.") })
}

// The name of a sender without the address.
fun sender(f: String) = Regex("^\\s*\"?([^\"<]*?)\"?\\s*<").find(f)?.groupValues?.get(1)?.ifEmpty { null } ?: f.trim(' ', '<', '>')
/** Bold, headings and bullets from Qwen's simple Markdown. Nothing in it can become a link. */
fun pretty(t: String): AnnotatedString = buildAnnotatedString {
    t.trim().lines().forEachIndexed { i, raw ->
        if (i > 0) append("\n")
        val head = raw.startsWith("#"); var s = raw.trimStart('#', ' ').let { if (Regex("^[-*] ").containsMatchIn(it)) "•  " + it.drop(2) else it }
        if (head) s = "**" + s.replace("**", "") + "**"
        s.split("**").forEachIndexed { j, x -> if (j % 2 == 1) withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(x) } else append(x) }
    }
}

/** The Mail tab. */
@Composable fun MailTab(m: Model, menu: () -> Unit) { LaunchedEffect(m.paired) { if (m.paired && m.items.isEmpty() && !m.loading) m.load() }; if (m.paired) Home(m, menu) else Pairing(m) }
