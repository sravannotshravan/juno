package local.qwen.chat

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

// ---------- private chats, and the switches for what Juno can reach. app.js on the laptop has the same ----------
/** One switch: its key, icon, name, what is said when it is on and when it is off, its animation, and the group of tools it belongs to. */
private class Lock(val key: String, val icon: Int, val name: String, val on: String, val off: String, val scene: String, val group: String)
private val LOCKS = listOf(Lock("memory", R.drawable.ic_mark, "Save memories", "Lasting facts about you, for all chats.", "Nothing new is remembered.", "nomem", "memory"), Lock("lessons", R.drawable.ic_book, "Save lessons", "What it finds out about this setup.", "No lesson is written down.", "nolesson", ""),
    Lock("online", R.drawable.ic_world, "Go online", "Search, web pages, links and the weather. Search words leave the laptop.", "Blocked, also for commands and for the browser.", "offline", "web"), Lock("files", R.drawable.ic_folder, "Files and commands", "Finds, reads and changes files, and runs commands.", "Blocked, the shell too.", "nofiles", "files"),
    Lock("screen", R.drawable.ic_laptop, "Desktop", "Sees the laptop's screen, clicks, types, and uses the clipboard and the volume.", "Blocked.", "noscreen", "screen"), Lock("mail", R.drawable.ic_mail, "Mail", "Reads your mail and writes drafts. Only you can send them.", "Blocked.", "nomail", "mail"))
// What is off in this chat. A private one saves no memories and no lessons.
private fun off(m: Pane) = if (m.secret) m.shut + "memory" + "lessons" else m.shut
// Whether Juno may do this in the chat.
private fun may(m: Pane, l: Lock) = l.key !in off(m) && (l.group.isEmpty() || l.group in m.tools)
// An icon, with a line through it while the thing is switched off.
@Composable private fun Sign(icon: Int, cut: Boolean, lit: Boolean, size: Int = 22) = Box(Modifier.size(size.dp)) { val soft = MaterialTheme.colorScheme.onSurfaceVariant
    Icon(painterResource(icon), null, Modifier.fillMaxSize(), tint = if (lit) gold else soft.copy(alpha = if (cut) .6f else 1f)); val a by animateFloatAsState(if (cut) 1f else 0f, tween(220), label = "cut"); if (a > 0) Icon(painterResource(R.drawable.ic_slash), null, Modifier.fillMaxSize().graphicsLayer { alpha = a }, tint = gold) }
// One switch with its icon.
@Composable private fun Switched(icon: Int, name: String, about: String, on: Boolean, cut: Boolean, lit: Boolean, set: (Boolean) -> Unit) = Row(Modifier.fillMaxWidth().toggleable(on, role = Role.Switch, onValueChange = set).padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) { Sign(icon, cut, lit); Spacer(Modifier.width(14.dp))
    Column(Modifier.weight(1f).padding(end = 12.dp)) { Text(name); Text(about, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }; Switch(on, null) }

/** All switches, with the animation of the last one that was moved. */
@Composable fun Locks(m: Pane) { var last by remember { mutableStateOf("private") }; var note by remember { mutableStateOf("") }; val all = LOCKS.all { may(m, it) }
    // Moves one or more switches at once.
    fun move(l: List<Lock>, on: Boolean, k: String) { note = ""; var keys = l; last = k
        if (!on && keys.any { it.key == "online" } && m.m.models.find { it.id == m.model }?.online?.isNotEmpty() == true) { note = "This model is online. Pick a model on your laptop first."; keys = keys.filter { it.key != "online" }; if (keys.isEmpty()) return }
        if (on) { val add = keys.map { it.group }.filter { it.isNotEmpty() && it !in m.tools }; if (add.isNotEmpty()) m.choose("tools", m.tools + add) }
        val names = keys.map { it.key }.toSet(); m.close(if (on) m.shut - names else m.shut + names) }
    Column(Modifier.padding(20.dp, 0.dp)) { Text("Privacy, and what Juno can reach", style = MaterialTheme.typography.titleMedium); Spacer(Modifier.height(10.dp))
        val l = LOCKS.find { it.key == last }; if (l != null) Gate(l.scene, l.name, if (may(m, l)) "Allowed" else "Switched off", !may(m, l)) else if (last == "all") Gate("all", "Everything", if (all) "Everything is allowed." else "Everything is switched off.", !all) else if (last == "leave" && m.secret) Gate("gone", "Delete when I leave", if (m.leave == "delete") "Gone for good when you leave it." else "Kept, and locked when you leave it.", m.leave == "delete") else Gate("private", "Private chat", if (!m.secret) "Off" else if (m.leave == "delete") "Deleted when you leave it." else "Locked when you leave it.", m.secret)
        // The scene above stays in sight while the switches scroll.
        Column(Modifier.weight(1f, false).verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
        if (note.isNotEmpty() || m.trouble.isNotEmpty()) Text(note.ifEmpty { m.trouble }, Modifier.padding(vertical = 6.dp), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        Switched(R.drawable.ic_lock, "Private chat", if (m.secret) "No memories, no lessons, and other chats never hear of it." else "Off. Other chats can find this one, and Juno may keep what helps later.", m.secret, false, m.secret) { on -> last = "private"; note = ""; if (!on) m.close(m.shut - "private") else if (m.leave == "delete") m.close(m.shut + "private") else m.m.needVault { m.close(m.shut + "private", "lock") } }
        if (m.secret) Switched(R.drawable.ic_delete, "Delete when I leave", if (m.leave == "delete") "It is gone for good as soon as you open another chat or close Juno, or after half an hour away." else "Off. It is kept, encrypted, and opens only with your fingerprint or your passphrase.", m.leave == "delete", false, m.leave == "delete") { on -> last = "leave"; if (on) m.close(m.shut, "delete") else m.m.needVault { m.close(m.shut, "lock") } }
        val mine = LOCKS.filter { !(m.secret && (it.key == "memory" || it.key == "lessons")) }; HorizontalDivider(Modifier.padding(vertical = 6.dp))
        Switched(R.drawable.ic_check, "Everything", "Switches all of the following on or off at once.", mine.all { may(m, it) }, mine.none { may(m, it) }, false) { move(mine, it, "all") }
        LOCKS.forEach { x -> val yes = may(m, x); val held = x !in mine; Switched(x.icon, x.name, if (yes) x.on else if (held) "Off, because the chat is private." else x.off, yes, !yes, false) { if (held) note = "Switch off Private chat first." else move(listOf(x), it, x.key) } } } } }

/** The signs in the head of a chat: private, offline, and whatever else is switched off. A tap opens the switches. */
@Composable fun Signs(m: Pane, open: () -> Unit) { val o = off(m); val say = (if (m.secret) listOf(if (m.leave == "delete") "Private, deleted when you leave" else "Private, locked when you leave") else emptyList()) + LOCKS.filter { it.key in o }.map { it.name + ": off" }
    TextButton(open, Modifier.semantics(mergeDescendants = true) { contentDescription = if (say.isEmpty()) "Privacy, and what Juno can reach" else say.joinToString(". ") }, contentPadding = PaddingValues(8.dp, 0.dp)) { Row(Modifier.clearAndSetSemantics { }, Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
        Sign(if (m.secret && m.leave == "delete") R.drawable.ic_delete else R.drawable.ic_lock, false, m.secret, 20); LOCKS.filter { it.key in o && !(m.secret && (it.key == "memory" || it.key == "lessons")) }.let { l -> l.take(3).forEach { Sign(it.icon, true, false, 18) }; if (l.size > 3) Text("+${l.size - 3}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) } } } }

/** The shell in the head of a chat. While something runs in it, it says what and who started it, and a dot beats. */
@Composable fun ShellSign(m: Pane, open: () -> Unit) { val s = m.shell ?: return; val runs = s.first; val who = if (m.shellBy.equals("juno", true)) "Juno" else "You"
    if (runs.isEmpty()) IconButton(open) { Icon(painterResource(R.drawable.ic_shell), "Open the shell", Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant) }
    else { val beat by rememberInfiniteTransition(label = "beat").animateFloat(1f, .35f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "beat")
        Row(Modifier.padding(horizontal = 4.dp).clip(RoundedCornerShape(8.dp)).border(1.5.dp, gold, RoundedCornerShape(8.dp)).clickable(onClickLabel = "Open the shell", onClick = open).semantics(mergeDescendants = true) { contentDescription = "In the shell, ${if (who == "Juno") "Juno runs" else "you run"} $runs" }.padding(9.dp, 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_shell), null, Modifier.size(17.dp), tint = gold); Spacer(Modifier.width(6.dp)); Text("$who: $runs", Modifier.widthIn(max = 110.dp), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelMedium); Spacer(Modifier.width(6.dp)); val g = gold; Box(Modifier.size(7.dp).graphicsLayer { alpha = beat }.background(g, CircleShape)) } } }

/** What the passphrase is asked for. twice: a new one, typed two times. use: what is done with it, and it fails with a reason. */
class Phrase(val title: String, val about: String, val twice: Boolean, val use: suspend (String) -> Unit)
/** The window for the passphrase of private chats. It is never saved on the phone. */
@Composable fun AskPhrase(m: Model, p: Phrase) { var a by remember(p) { mutableStateOf("") }; var b by remember(p) { mutableStateOf("") }; var bad by remember(p) { mutableStateOf("") }; var busy by remember(p) { mutableStateOf(false) }; val scope = rememberCoroutineScope()
    val go = { if (p.twice && a != b) bad = "The two are not the same." else if (!busy) { busy = true; bad = ""; scope.launch { try { p.use(a); m.phrase = null } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Throwable) { bad = m.fail(e) } finally { busy = false } } } }
    // One line to type it in.
    val field = @Composable { v: String, name: String, end: Boolean, set: (String) -> Unit -> OutlinedTextField(v, { set(it); bad = "" }, Modifier.fillMaxWidth().padding(top = 10.dp), label = { Text(name) }, singleLine = true, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false, imeAction = if (end) ImeAction.Done else ImeAction.Next), keyboardActions = KeyboardActions(onDone = { go() })) }
    AlertDialog({ if (!busy) m.phrase = null }, { TextButton({ go() }, enabled = !busy && a.isNotEmpty() && (!p.twice || b.isNotEmpty())) { Text(if (busy) "One moment…" else if (p.twice) "Set it" else "Open") } }, dismissButton = { TextButton({ m.phrase = null }, enabled = !busy) { Text("Cancel") } }, title = { Text(p.title) },
        text = { Column { Text(p.about); field(a, "Passphrase", !p.twice) { a = it }; if (p.twice) field(b, "The same again", true) { b = it }; if (bad.isNotEmpty()) Text(bad, Modifier.padding(top = 8.dp), color = MaterialTheme.colorScheme.error) } }) }
