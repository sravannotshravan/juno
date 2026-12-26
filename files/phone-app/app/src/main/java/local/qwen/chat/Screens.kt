package local.qwen.chat

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.os.Build
import android.text.format.DateUtils
import androidx.activity.compose.*
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.*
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.window.*
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.journeyapps.barcodescanner.*
import org.json.JSONArray
import org.json.JSONObject

@Composable fun Icon(id: Int, what: String?) = androidx.compose.material3.Icon(painterResource(id), what)
private val soft @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
private val mono = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp, lineHeight = 18.sp)

@Composable fun Locked(unlock: () -> Unit) = Column(Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
    Text("Chitti is locked", style = MaterialTheme.typography.titleLarge); Spacer(Modifier.height(20.dp)); Button(unlock) { Text("Unlock") }
}

@Composable fun Pairing(m: Model) {
    var typed by remember { mutableStateOf("") }; var typing by remember { mutableStateOf(false) }
    val scan = rememberLauncherForActivityResult(ScanContract()) { r -> r.contents?.let { m.pair(it) } }
    Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(28.dp), Arrangement.Center) {
        Text("Connect Chat, Code and Laptop", style = MaterialTheme.typography.headlineMedium); Spacer(Modifier.height(16.dp))
        Text("They let your phone use the laptop's files, screen and OpenCode, so they have their own connection, apart from Mail.\n\n1. On the laptop, open Chitti Phone.\n2. Turn on phone access.\n3. Show a pairing code.\n4. Scan it here.", style = MaterialTheme.typography.bodyLarge); Spacer(Modifier.height(28.dp))
        Button({ scan.launch(ScanOptions().setDesiredBarcodeFormats(ScanOptions.QR_CODE).setPrompt("Point at the code on your laptop").setBeepEnabled(false).setOrientationLocked(false)) }, Modifier.fillMaxWidth(), enabled = !m.busy) { Text(if (m.busy) "Connecting…" else "Scan the code") }
        TextButton({ typing = !typing }, Modifier.align(Alignment.CenterHorizontally)) { Text("Paste the code instead") }
        if (typing) { OutlinedTextField(typed, { typed = it }, Modifier.fillMaxWidth(), label = { Text("Code") }, singleLine = true, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go), keyboardActions = KeyboardActions { if (!m.busy && typed.isNotBlank()) m.pair(typed) }); TextButton({ m.pair(typed) }, enabled = !m.busy && typed.isNotBlank()) { Text("Connect") } }
        if (m.note.isNotEmpty()) Text(m.note, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 12.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable fun Home(all: Model) { val m = all.now
    val focus = LocalFocusManager.current; var options by remember { mutableStateOf(false) }; var add by remember { mutableStateOf(false) }
    val pick = rememberLauncherForActivityResult(PickVisualMedia()) { it?.let(m::pick) }; val docs = rememberLauncherForActivityResult(OpenMultipleDocuments()) { l -> m.docs.addAll(l.take(20 - m.docs.size).map(all::doc)) }; val name = m.m.models.find { it.id == m.model }?.name ?: m.model
    BackHandler(m.id != null) { m.fresh() }
    Column(Modifier.statusBarsPadding().imePadding().fillMaxSize()) {
        Column(Modifier.fillMaxWidth().padding(20.dp, 10.dp, 20.dp, 8.dp)) {  // only to read: nothing to tap up here
            Text(m.title.ifEmpty { if (m.code) "New task" else "New chat" }, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium)
            val sub = listOfNotNull(if (m.code) "Code in " + shorten(m, m.folder) else null, if (m.online) "$name (online, not private)" else null).joinToString(" · ")
            if (sub.isNotEmpty()) Text(sub, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = if (m.online) MaterialTheme.colorScheme.error else soft)
        }
        if (m.id == null && m.bits.isEmpty()) Welcome(m, Modifier.weight(1f)) else Talk(m, Modifier.weight(1f))
        Composer(m)
        if (WindowInsets.isImeVisible) Spacer(Modifier.height(4.dp)) else Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(8.dp, 0.dp, 8.dp, 4.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            MenuButton(all)
            IconButton({ add = true }) { Icon(R.drawable.ic_add, "Add a picture, photo or file") }
            TextButton({ focus.clearFocus(); options = true }, Modifier.weight(1f, false)) { Icon(R.drawable.ic_tune, "Options"); Spacer(Modifier.width(6.dp)); Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            TextButton({ m.fresh() }, enabled = m.id != null) { Text("New") }
        }
    }
    m.film?.let { f -> Dialog({ m.film = null }, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) { Box(Modifier.fillMaxSize().background(Color.Black), Alignment.Center) {
        androidx.compose.ui.viewinterop.AndroidView({ c -> android.widget.VideoView(c).apply { setOnPreparedListener { it.isLooping = true }; setVideoPath(f.path); start() } }, Modifier.fillMaxWidth())
        IconButton({ m.film = null }, Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(bottom = 16.dp).size(56.dp), colors = IconButtonDefaults.iconButtonColors(containerColor = Color.Black.copy(alpha = .6f), contentColor = Color.White)) { Icon(R.drawable.ic_close, "Close") } } } }
    if (options) ModalBottomSheet({ options = false }) { Options(m) { options = false } }
    if (add) ModalBottomSheet({ add = false }, sheetState = rememberModalBottomSheetState(true)) { Column(Modifier.padding(bottom = 16.dp)) {
        val row = @Composable { icon: Int, t: String, d: String, on: Boolean, go: () -> Unit -> ListItem({ Text(t, color = if (on) Color.Unspecified else soft) }, Modifier.clickable(on) { add = false; go() }, supportingContent = { Text(d) }, leadingContent = { Icon(icon, null) }, colors = ListItemDefaults.colors(containerColor = Color.Transparent)) }
        row(R.drawable.ic_folder, "Files on your laptop", "Look around, open files, or send and save them.", true) { all.filesOpen = true; all.look(if (m.code) m.folder else all.home) }
        if (all.sharing) row(R.drawable.ic_file, "Add files", "Documents or anything else from this phone, up to 20.", m.shape.isEmpty()) { docs.launch(arrayOf("*/*")) }
        if (all.models.find { it.id == m.model }?.photos == true) row(R.drawable.ic_photo, "Add a photo", if (m.shape.isEmpty()) "From this phone, for the model to look at." else "From this phone, to change it or bring it to life.", true) { pick.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) }
        if (all.pictures) { val when_ = "Possible when the current answer is done."
            row(R.drawable.ic_film, "Make a video", if (m.working) when_ else if (m.code) "OpenCode makes it with the video model." else "From your words, or from a photo you add.", !m.working) { m.shape = "video" }
            row(R.drawable.ic_brush, "Make or change a picture", if (m.working) when_ else if (m.code) "OpenCode makes it with the image model." else "Your words go straight to the image model on your laptop.", !m.working) { m.shape = if (m.photo != null) "edit" else "square" } }
    } }
}
/** The way to everything else. It shows when another part of the app needs you. */
@Composable fun MenuButton(m: Model) { val focus = LocalFocusManager.current; val other = listOf(m.chat, m.code).filter { it !== m.now || m.tab > 1 }
    IconButton({ focus.clearFocus(); m.menu = true; if (m.paired) { m.now.search = ""; m.now.history() } }) { BadgedBox({ if (other.any { it.waiting }) Badge { Text("!") } else if (other.any { it.working }) Badge(containerColor = MaterialTheme.colorScheme.primary) }) { Icon(R.drawable.ic_menu, if (other.any { it.waiting }) "Menu. Your OK is needed" else "Menu") } } }
fun shorten(m: Pane, p: String) = m.m.home.let { h -> if (p == h || p.isEmpty()) "Home" else if (p.startsWith("$h/")) "~" + p.removePrefix(h) else p }

/** The parts of the app, one at a time. Each keeps its place when you switch. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun Main(m: Model, mail: local.qwen.mail.Model) { var about by remember { mutableStateOf(false) }
    BackHandler(m.tab > 1) { m.show(0) }
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))) {
        val bare = m.tab == 2 && !mail.paired || m.tab != 2 && (!m.paired || m.tab == 3)
        Box(Modifier.weight(1f)) { if (m.tab == 2) local.qwen.mail.MailTab(mail) { m.menu = true } else if (!m.paired) Pairing(m) else if (m.tab == 3) Laptop(m) else key(m.tab) { Home(m) } }
        if (bare) Surface(color = MaterialTheme.colorScheme.surfaceContainer) { Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(8.dp, 4.dp), verticalAlignment = Alignment.CenterVertically) { MenuButton(m); Text(listOf("Chat", "Code", "Mail", "Laptop")[m.tab], Modifier.padding(start = 8.dp), style = MaterialTheme.typography.titleMedium) } }
    }
    if (m.menu) ModalBottomSheet({ m.menu = false }, sheetState = rememberModalBottomSheetState(true)) { Menu(m) { about = true } }
    if (about) About(m) { about = false }
}

/** Slides up from the bottom. What you need most is lowest, next to your thumb. */
@Composable fun Menu(all: Model, about: () -> Unit) { val m = all.now; val close = { all.menu = false }; val chats = all.tab < 2 && all.paired
    var gone by remember { mutableStateOf<Past?>(null) }; val tall = (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp * .72f).dp
    Column(Modifier.heightIn(max = tall).imePadding()) {
        if (chats) {
            if (m.pastNote.isNotEmpty()) Text(m.pastNote, Modifier.padding(20.dp, 8.dp), color = MaterialTheme.colorScheme.error)
            val top = rememberLazyListState(); LaunchedEffect(m.past) { top.scrollToItem(0) }
            LazyColumn(Modifier.weight(1f, false).fillMaxWidth(), top) {
                items(m.past, { it.id }) { x -> Row(Modifier.fillMaxWidth().background(if (x.id == m.id) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent).clickable { m.open(x); close() }.padding(20.dp, 6.dp, 8.dp, 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text(x.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text((if (x.busy) "Working · " else "") + (if (x.path.isEmpty()) "" else shorten(m, x.path) + " · ") + DateUtils.getRelativeTimeSpanString(x.ts * 1000), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = soft) }
                    IconButton({ gone = x }) { Icon(R.drawable.ic_delete, "Delete ${x.title}") } } }
                if (m.past.isEmpty() && m.pastNote.isEmpty()) item { Text(if (m.search.isEmpty()) "Nothing here yet." else "Nothing found.", Modifier.padding(20.dp), color = soft) }
            }
            Row(Modifier.padding(16.dp, 8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                OutlinedTextField(m.search, { m.search = it; m.history() }, Modifier.weight(1f), placeholder = { Text(if (m.code) "Search tasks" else "Search chats") }, singleLine = true, shape = CircleShape)
                FilledTonalButton({ m.fresh(); close() }) { Icon(R.drawable.ic_add, null); Spacer(Modifier.width(6.dp)); Text(if (m.code) "New task" else "New chat") } }
            HorizontalDivider()
        }
        val tile = @Composable { mod: Modifier, icon: Int, name: String, on: Boolean, p: Pane?, go: () -> Unit ->
            Surface({ close(); go() }, mod.height(68.dp), shape = RoundedCornerShape(16.dp), color = if (on) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh) { Column(Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
                Box(Modifier.height(24.dp), Alignment.Center) { if (p?.waiting == true) Badge { Text("OK?") } else if (p?.working == true) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Icon(icon, null) }
                Text(name, style = MaterialTheme.typography.labelLarge, maxLines = 1) } } }
        Column(Modifier.padding(16.dp, 10.dp, 16.dp, 12.dp), Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tile(Modifier.weight(1f), R.drawable.ic_laptop, "Laptop", all.tab == 3, null) { all.show(3) }
                tile(Modifier.weight(1f), R.drawable.ic_folder, "Files", false, null) { all.filesOpen = true; all.look(if (all.tab == 1) all.code.folder else all.home) }
                tile(Modifier.weight(1f), R.drawable.ic_idea, "Learned", false, null) { all.learnedOpen = true; all.learn() }
                tile(Modifier.weight(1f), R.drawable.ic_set, "Link", false, null) { all.hello(); about() } }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tile(Modifier.weight(1f), R.drawable.ic_chat, "Chat", all.tab == 0, all.chat) { all.show(0) }
                tile(Modifier.weight(1f), R.drawable.ic_code, "Code", all.tab == 1, all.code) { all.show(1) }
                tile(Modifier.weight(1f), R.drawable.ic_mail, "Mail", all.tab == 2, null) { all.show(2) } }
        }
    }
    gone?.let { x -> AlertDialog({ gone = null }, { TextButton({ gone = null; m.delete(x) }) { Text("Delete") } }, dismissButton = { TextButton({ gone = null }) { Text("Cancel") } }, title = { Text("Delete this ${if (m.code) "task" else "chat"}?") },
        text = { Text("“${x.title}” will be deleted from your laptop" + (if (m.code) ", also in OpenCode there. Files it changed stay as they are." else ".") + " This can't be undone.") }) }
}

@Composable fun About(m: Model, close: () -> Unit) {
    val route by m.link.route.collectAsState(); var sure by remember { mutableStateOf(false) }
    AlertDialog(close, { TextButton(close) { Text("Close") } }, dismissButton = { TextButton({ if (sure) { close(); m.unpair() } else sure = true }) { Text(if (sure) "Yes, disconnect" else "Disconnect this phone") } }, title = { Text(m.link.store["name"] ?: "Your laptop") },
        text = { Text(if (sure) "You will need a new code to connect again. Also remove this phone in Chitti Phone on the laptop." else listOf(m.laptop, route, "Your laptop must be on, awake and online. Chats are kept on the laptop, not on this phone.").filter { it.isNotEmpty() }.joinToString("\n\n")) })
}

@Composable fun Welcome(m: Pane, mod: Modifier) = Column(mod.fillMaxWidth().verticalScroll(rememberScrollState(), reverseScrolling = true).padding(20.dp, 8.dp), Arrangement.spacedBy(12.dp, Alignment.Bottom)) {
    Text(if (m.code) "What should OpenCode do?" else "What's on your mind?", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 4.dp))
    if (m.code) {
        Text("It works on your laptop's real files, with all of OpenCode's tools.", color = soft)
        OutlinedCard({ m.m.filesOpen = true; m.m.look(m.folder) }, Modifier.fillMaxWidth()) { Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) { Icon(R.drawable.ic_folder, null); Spacer(Modifier.width(12.dp)); Column { Text("Folder", style = MaterialTheme.typography.labelMedium, color = soft); Text(shorten(m, m.folder)) } } }
        CodeChoices(m)
    } else { Text("Runs on your own laptop. It can search online, read your mail, work with your files, make pictures and use the laptop's screen. It asks before it changes or controls anything.", color = soft)
        listOf("What needs my attention in my mail?", "Search for today's top tech news", "What's on my laptop's screen?", "Show my newest downloads").forEach { SuggestionChip({ m.text = it; m.send() }, { Text(it) }) } }
    if (m.trouble.isNotEmpty()) Text(m.trouble, color = MaterialTheme.colorScheme.error)
}

@Composable fun Toggle(name: String, about: String, on: Boolean, set: (Boolean) -> Unit) = Row(Modifier.fillMaxWidth().clickable { set(!on) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
    Column(Modifier.weight(1f).padding(end = 12.dp)) { Text(name); Text(about, style = MaterialTheme.typography.bodySmall, color = soft) }; Switch(on, set)
}
@Composable fun CodeChoices(m: Pane) {
    AskFirst(m, "It shows you every file change and command, and waits for your OK.", "It changes files and runs commands without asking.")
    Toggle("Plan only", "It reads and makes a plan, without editing your files.", m.plan) { m.choose("agent", if (it) "plan" else "build") }
}
@Composable fun AskFirst(m: Pane, on: String, off: String) { var sure by remember { mutableStateOf(false) }
    Toggle("Ask first", if (m.askFirst) on else off, m.askFirst) { if (it) m.choose("ask", true) else sure = true }
    if (sure) AlertDialog({ sure = false }, { TextButton({ sure = false; m.choose("ask", false) }) { Text("Don't ask") } }, dismissButton = { TextButton({ sure = false }) { Text("Keep asking") } }, title = { Text("Let it work without asking?") },
        text = { Text(if (m.code) "For this task, it can change or overwrite any of your files and run commands without showing you first. A web page or file it reads could mislead it. Your OpenCode rules on the laptop still apply, such as asking before rm."
            else "For this chat, it can change your files, run commands and use your screen without showing you first. A web page, file or anything on the screen could mislead it. It still asks for private files and risky commands, and for every step once it has read your mail.") })
}
@Composable fun Options(m: Pane, close: () -> Unit) = Column(Modifier.padding(20.dp, 0.dp, 20.dp, 32.dp).verticalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
    Text("Model", style = MaterialTheme.typography.titleMedium)
    m.m.models.forEach { x -> Row(Modifier.fillMaxWidth().clickable { m.choose("model", x.id); close() }, verticalAlignment = Alignment.CenterVertically) { RadioButton(x.id == m.model && !m.online, { m.choose("model", x.id); close() }); Column { Text(x.name); if (!x.photos) Text("Can't see photos", style = MaterialTheme.typography.bodySmall, color = soft) } } }
    Text("Changing models takes a minute or more, because the laptop has to load the other one.", style = MaterialTheme.typography.bodySmall, color = soft); HorizontalDivider(Modifier.padding(vertical = 4.dp))
    if (m.code) CodeChoices(m) else {
        Toggle("Think first", "Slower, but better at hard questions.", m.deep) { m.choose("deep", it) }
        Toggle("Read answers aloud", "With your phone's own voice.", m.m.voice.aloud) { m.m.voice.choose("aloud", it) }
        Toggle("Send when I stop talking", "Otherwise you can check the text first.", m.m.voice.handsFree) { m.m.voice.choose("handsFree", it) }
        AskFirst(m, "It asks before each change and command, and before using the screen.", "In this chat it changes files, runs commands and uses the screen without asking. It still asks for risky things, like deleting.")
        listOf(Triple("files", "Files and commands", "Finds, reads and changes files, and runs commands."), Triple("screen", "Screen control", "Sees the laptop's screen, clicks and types. Set it up once in Chitti Phone on the laptop."), Triple("web", "Online search", "Search words go to Exa, a search service."), Triple("memory", "Memory", "Shared with Jan and OpenCode on your laptop."), Triple("mail", "Mail", "Reads your mail and writes drafts. Only you can send them.")).forEach { (k, n, d) -> Toggle(n, d, k in m.tools) { on -> m.choose("tools", if (on) m.tools + k else m.tools - k) } }
    }
}

@Composable fun Talk(m: Pane, mod: Modifier) {
    val list = rememberLazyListState(); val n = m.bits.size; val lastShot = m.bits.indexOfLast { it.kind == "tool" && it.shot.isNotEmpty() && !it.made }; var stick by remember(m.id) { mutableStateOf(true) }
    LaunchedEffect(list.isScrollInProgress) { if (!list.isScrollInProgress) stick = !list.canScrollForward }
    LaunchedEffect(m.id, n, m.bits.lastOrNull(), m.asks.size, m.forms.size) { if (stick || m.bits.lastOrNull()?.kind == "user") { stick = true; list.scrollToItem(maxOf(0, list.layoutInfo.totalItemsCount - 1), 100_000) } }
    LaunchedEffect(stick, list.canScrollForward) { if (stick && list.canScrollForward && !list.isScrollInProgress) list.scrollToItem(maxOf(0, list.layoutInfo.totalItemsCount - 1), 100_000) }  // a picture grew after it had loaded
    LazyColumn(mod.fillMaxWidth(), list, PaddingValues(16.dp, 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (m.loading) item { CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp) }
        itemsIndexed(m.bits) { i, b -> when (b.kind) {
            "user" -> Column(Modifier.fillMaxWidth().padding(start = 40.dp), horizontalAlignment = Alignment.End) { b.files.forEach { FileCard(m.m, it, m) }
                if (b.shot.isNotEmpty()) Box(Modifier.heightIn(max = 240.dp).padding(bottom = 6.dp)) { Shot(m, b.shot, "Your photo", 220.dp) }
                if (b.text.isNotBlank() || b.shot.isEmpty() && b.files.isEmpty()) Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.primary) { SelectionContainer { Text((if (b.photo && b.shot.isEmpty()) "[Photo] " else "") + b.text, Modifier.padding(14.dp, 10.dp)) } }
                if (b.state == "wait") Text("Read as soon as the current step ends", Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodySmall, color = soft) }
            "think" -> Think(b.text, m.working && i == n - 1); "text" -> { Answer(b.text); if (!m.working || i < n - 1) IconButton({ if (m.m.voice.speaking) m.m.voice.hush() else m.m.voice.say(b.text) }) { Icon(if (m.m.voice.speaking) R.drawable.ic_stop else R.drawable.ic_speak, if (m.m.voice.speaking) "Stop reading" else "Read aloud") } } "tool" -> if (b.made) Picture(m, b) else if (b.files.isNotEmpty()) Column { b.files.forEach { FileCard(m.m, it, m) } } else Tool(m, b, i == lastShot); "draft" -> b.draft?.let { DraftCard(m, it) }
            else -> Text(b.text, color = if (b.text == "Stopped") soft else MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        } }
        items(m.asks, { it.id }) { AskCard(m, it) }
        items(m.forms, { it.getString("id") }) { FormCard(m, it) }
        if (m.working && m.asks.isEmpty() && m.forms.isEmpty()) item { LinearProgressIndicator(Modifier.width(80.dp).padding(vertical = 8.dp)) }
        if (m.canRetry && !m.working) item { FilledTonalButton({ m.retry() }, enabled = !m.sending) { Icon(R.drawable.ic_refresh, null); Spacer(Modifier.width(8.dp)); Text(if (m.more) "Continue" else "Try again") } }
        if (m.trouble.isNotEmpty()) item { Text(m.trouble, color = MaterialTheme.colorScheme.error) }
    }
}
@Composable fun Think(t: String, now: Boolean) { var open by remember { mutableStateOf<Boolean?>(null) }; val o = open ?: now
    Column { Text(if (o) "Hide thinking" else "Show thinking", Modifier.clickable { open = !o }.padding(vertical = 4.dp), style = MaterialTheme.typography.labelLarge, color = soft)
        if (o) Row(Modifier.height(IntrinsicSize.Min)) { Box(Modifier.width(2.dp).fillMaxHeight().background(MaterialTheme.colorScheme.outlineVariant)); Text(t.trim(), Modifier.padding(start = 10.dp), style = MaterialTheme.typography.bodySmall, color = soft) } } }
@Composable fun Tool(m: Pane, b: Bit, newest: Boolean) { var choice by remember { mutableStateOf<Boolean?>(null) }; val open = choice ?: newest; val more = b.detail.isNotEmpty() || b.shot.isNotEmpty()
    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) { Column(Modifier.clickable(more) { choice = !open }.padding(12.dp, 9.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { if (b.state == "run") { CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp); Spacer(Modifier.width(8.dp)) }
            Text(b.title, Modifier.weight(1f), maxLines = if (open) 12 else 2, overflow = TextOverflow.Ellipsis, style = if (b.title.startsWith("$ ")) mono else MaterialTheme.typography.bodyMedium, color = if (b.state == "error") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
            if (more) Text(if (open) "Hide" else "Show", style = MaterialTheme.typography.labelMedium, color = soft, modifier = Modifier.padding(start = 8.dp)) }
        if (open) { if (b.shot.isNotEmpty()) Shot(m, b.shot) else Mono(b.detail) } } } }
/** A file on the laptop, to save, open or share from here. */
@Composable fun FileCard(all: Model, d: Doc, m: Pane?) { val c = LocalContext.current; val wrong: (String) -> Unit = { if (m != null) m.trouble = it else all.filesNote = it }
    Surface(Modifier.fillMaxWidth().padding(bottom = 6.dp), RoundedCornerShape(14.dp), MaterialTheme.colorScheme.surfaceContainerHigh) { Column(Modifier.padding(14.dp, 10.dp, 8.dp, 2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { Icon(R.drawable.ic_file, null); Spacer(Modifier.width(10.dp)); Column { Text(d.name, maxLines = 2, overflow = TextOverflow.Ellipsis); Text(android.text.format.Formatter.formatShortFileSize(c, d.size), style = MaterialTheme.typography.bodySmall, color = soft) } }
        Row { TextButton({ all.get(d.path, "save", wrong) }, enabled = all.moving.isEmpty()) { Text("Save") }; TextButton({ all.get(d.path, "open", wrong) }, enabled = all.moving.isEmpty()) { Text("Open") }; TextButton({ all.get(d.path, "share", wrong) }, enabled = all.moving.isEmpty()) { Text("Share") } }
        if (all.moving.isNotEmpty()) Text(all.moving, Modifier.padding(bottom = 8.dp), style = MaterialTheme.typography.bodySmall, color = soft) } } }
/** What another app shared: where should it go? Slides up from the bottom, and nothing is sent before a choice. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun Incoming(all: Model) { val l = all.incoming.toList(); val t = all.incomingText; if (l.isEmpty() && t.isEmpty()) return; val drop = { all.incoming.clear(); all.incomingText = "" }
    val chat = { fresh: Boolean -> if (all.tab != 0) all.show(0); all.filesOpen = false; all.file = null; if (fresh) all.chat.fresh(); if (t.isNotEmpty()) all.chat.text = t; val p = l.singleOrNull()?.takeIf { all.app.contentResolver.getType(it.uri!!)?.startsWith("image/") == true && all.models.find { x -> x.id == all.chat.model }?.photos == true }
        if (p != null) all.chat.pick(p.uri!!) else all.chat.docs.addAll(l.take(20 - all.chat.docs.size)); drop() }
    ModalBottomSheet({ if (all.moving.isEmpty()) drop() }, sheetState = rememberModalBottomSheetState(true)) { Column(Modifier.padding(bottom = 16.dp)) {
        Text(if (t.isNotEmpty()) t.take(200) else l.joinToString("\n") { it.name }, Modifier.padding(24.dp, 0.dp, 24.dp, 8.dp), maxLines = 5, overflow = TextOverflow.Ellipsis, color = soft)
        if (all.moving.isNotEmpty()) Text(all.moving, Modifier.padding(24.dp, 4.dp)); if (all.filesNote.isNotEmpty()) Text(all.filesNote, Modifier.padding(24.dp, 4.dp), color = MaterialTheme.colorScheme.error)
        val row = @Composable { icon: Int, n: String, d: String, go: () -> Unit -> ListItem({ Text(n) }, Modifier.clickable(all.moving.isEmpty()) { go() }, supportingContent = { Text(d) }, leadingContent = { Icon(icon, null) }, colors = ListItemDefaults.colors(containerColor = Color.Transparent)) }
        if (l.isNotEmpty()) row(R.drawable.ic_laptop, "Save on your laptop", "In Downloads, From phone.") { all.give(l, null, drop) }
        if (all.chat.id != null) row(R.drawable.ic_chat, "Add to the open chat", all.chat.title) { chat(false) }
        row(R.drawable.ic_add, "Ask about it in a new chat", "You can write your question first.") { chat(true) } } } }
/** A picture the laptop made for you. */
@Composable fun Picture(m: Pane, b: Bit) = Column(Modifier.fillMaxWidth()) { if (b.video) Shot(m, b.shot, "The video. Tap to play") { m.play(b.shot) } else Shot(m, b.shot, "The picture")
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { TextButton({ m.keep(b.shot, false) }) { Icon(R.drawable.ic_save, null); Spacer(Modifier.width(6.dp)); Text("Save") }; if (b.video) TextButton({ m.play(b.shot) }) { Icon(R.drawable.ic_play, null); Spacer(Modifier.width(6.dp)); Text("Play") }; TextButton({ m.keep(b.shot, true) }) { Icon(R.drawable.ic_share, null); Spacer(Modifier.width(6.dp)); Text("Share") }; Text(m.saving, Modifier.align(Alignment.CenterVertically), style = MaterialTheme.typography.bodySmall, color = soft) } }
@Composable fun Shot(m: Pane, id: String, what: String = "Your laptop's screen", tall: Dp = 440.dp, tap: (() -> Unit)? = null) { var im by remember(id) { mutableStateOf<ImageBitmap?>(null) }; var big by remember { mutableStateOf(false) }; var lost by remember(id) { mutableStateOf(false) }; var again by remember(id) { mutableIntStateOf(0) }
    LaunchedEffect(id, again, if (im == null) m.m.online else 0) { if (im == null || again > 0) { lost = false; m.shot(id, again > 0)?.asImageBitmap()?.let { im = it }; lost = im == null } }  // tries again by itself when the laptop is reached again
    val i = im; if (i == null) Box(Modifier.padding(top = 8.dp).fillMaxWidth().aspectRatio(1.6f).background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(8.dp)), Alignment.Center) { if (lost) Column(horizontalAlignment = Alignment.CenterHorizontally) { Text("The picture could not be loaded.", color = soft); Spacer(Modifier.height(6.dp)); FilledTonalButton({ again++ }) { Icon(R.drawable.ic_refresh, null); Spacer(Modifier.width(8.dp)); Text("Reload") } } else CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp) }
    else Image(i, if (tap != null) what else "$what. Tap to enlarge", Modifier.padding(top = 8.dp).heightIn(max = tall).aspectRatio(i.width.toFloat() / i.height).clip(RoundedCornerShape(8.dp)).clickable { if (tap != null) tap() else big = true }, contentScale = ContentScale.FillWidth)
    if (big && i != null) Dialog({ big = false }, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) { var zoom by remember { mutableStateOf(1f) }; var at by remember { mutableStateOf(Offset.Zero) }
        Box(Modifier.fillMaxSize().background(Color.Black).pointerInput(Unit) { detectTransformGestures { _, pan, z, _ -> zoom = (zoom * z).coerceIn(1f, 6f); val x = size.width * (zoom - 1) / 2; val y = size.height * (zoom - 1) / 2; at = Offset((at.x + pan.x).coerceIn(-x, x), (at.y + pan.y).coerceIn(-y, y)) } }, Alignment.Center) {
            Image(i, what, Modifier.fillMaxWidth().graphicsLayer(zoom, zoom, translationX = at.x, translationY = at.y), contentScale = ContentScale.FillWidth)
            Row(Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(bottom = 16.dp), Arrangement.spacedBy(20.dp)) { val look = IconButtonDefaults.iconButtonColors(containerColor = Color.Black.copy(alpha = .6f), contentColor = Color.White)
                IconButton({ again++ }, Modifier.size(56.dp), colors = look) { Icon(R.drawable.ic_refresh, "Reload") }; IconButton({ big = false }, Modifier.size(56.dp), colors = look) { Icon(R.drawable.ic_close, "Close") } } } } }
@Composable fun Mono(t: String) = SelectionContainer { Text(diff(t), Modifier.padding(top = 8.dp).horizontalScroll(rememberScrollState()), style = mono, softWrap = false) }
@Composable fun diff(t: String): AnnotatedString { val dark = isSystemInDarkTheme(); val add = if (dark) Color(0xFF7EE787) else Color(0xFF116329); val cut = if (dark) Color(0xFFFFA198) else Color(0xFFA40E26)
    if ("\n@@ " !in "\n$t") return AnnotatedString(t.trimEnd())
    return buildAnnotatedString { t.lines().filter { !it.startsWith("=====") && !it.startsWith("Index: ") && !it.startsWith("--- ") && !it.startsWith("+++ ") && !it.startsWith("\\ No newline") }.forEach { l -> withStyle(SpanStyle(color = if (l.startsWith("+")) add else if (l.startsWith("-")) cut else Color.Unspecified)) { append(l + "\n") } } } }

@Composable fun Answer(t: String) { val c = LocalContext.current
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { t.trim().split(Regex("(?m)^\\s*```")).forEachIndexed { i, s -> if (i % 2 == 0) { if (s.isNotBlank()) SelectionContainer { Text(pretty(s)) } } else {
        val body = s.substringAfter("\n", "").trimEnd(); Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp, 4.dp, 4.dp, 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) { Text(s.substringBefore("\n").trim().ifEmpty { "text" }, Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = soft); TextButton({ c.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("code", body)) }) { Text("Copy") } }
            SelectionContainer { Text(body, Modifier.horizontalScroll(rememberScrollState()), style = mono, softWrap = false) } } } } } } }

@Composable fun AskCard(m: Pane, a: Ask) = OutlinedCard(Modifier.fillMaxWidth(), border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary)) { Column(Modifier.padding(14.dp), Arrangement.spacedBy(8.dp)) {
    Text(a.title + "?", style = MaterialTheme.typography.titleMedium); SelectionContainer { Text(a.what, style = if (m.code || a.what.startsWith("$ ")) mono else MaterialTheme.typography.bodyMedium) }
    if (a.detail.isNotEmpty()) { if ("\n@@ " !in "\n" + a.detail && !m.code) Text(a.detail, color = soft, style = MaterialTheme.typography.bodyMedium) else Box(Modifier.heightIn(max = 280.dp).verticalScroll(rememberScrollState())) { Mono(a.detail) } }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Button({ m.decide(a, "once") }, enabled = !m.deciding) { Text(a.yes) }; if (a.more.isNotEmpty()) FilledTonalButton({ m.decide(a, "full") }, enabled = !m.deciding) { Text(a.more) } else OutlinedButton({ m.decide(a, "reject") }, enabled = !m.deciding) { Text(a.no) } }
    if (a.more.isNotEmpty()) TextButton({ m.decide(a, "reject") }, enabled = !m.deciding) { Text(a.no) }
    var sure by remember { mutableStateOf(false) }
    if (a.all) TextButton({ if (sure) m.decide(a, "all") else sure = true }, enabled = !m.deciding, contentPadding = PaddingValues(0.dp)) { Text(if (sure) "Yes, stop asking for this whole ${if (m.code) "task" else "chat"}" else "Allow everything in this ${if (m.code) "task" else "chat"}") }
} }

@Composable fun FormCard(m: Pane, f: JSONObject) { val a = remember(f.getString("id")) { mutableStateMapOf<String, Any>() }; val fields = f.getJSONArray("fields").objects().filter { !it.optBoolean("hidden") }
    LaunchedEffect(f.getString("id")) { fields.forEach { x -> x.opt("default")?.takeIf { it != JSONObject.NULL }?.let { d -> a[x.getString("key")] = if (d is JSONArray) d.strings().toSet() else d } } }
    OutlinedCard(Modifier.fillMaxWidth(), border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary)) { Column(Modifier.padding(14.dp), Arrangement.spacedBy(10.dp)) {
        fields.forEach { x -> val k = x.getString("key"); val type = x.getString("type"); val opts = x.optJSONArray("options")?.objects() ?: emptyList(); val many = type == "multiselect"
            Text(x.optString("description").ifEmpty { x.optString("title", "Question") }, style = MaterialTheme.typography.titleMedium)
            if (type == "external") Text("Answer this one on your laptop: " + x.optString("url"), color = soft)
            else if (type == "boolean") Toggle("Yes", "", a[k] == true) { a[k] = it }
            else { @Suppress("UNCHECKED_CAST") val picked = if (many) (a[k] as? Set<String> ?: emptySet()) else setOf(a[k]?.toString() ?: "")
                opts.forEach { o -> val v = o.getString("value"); val tap = { a[k] = if (many) (if (v in picked) picked - v else picked + v) else v }
                    Row(Modifier.fillMaxWidth().clickable { tap() }, verticalAlignment = Alignment.CenterVertically) { if (many) Checkbox(v in picked, { tap() }) else RadioButton(v in picked, { tap() }); Column { Text(o.optString("label", v)); if (o.optString("description").isNotEmpty()) Text(o.getString("description"), style = MaterialTheme.typography.bodySmall, color = soft) } } }
                val own = (picked - opts.map { it.getString("value") }.toSet()).firstOrNull() ?: ""
                if (opts.isEmpty() || x.optBoolean("custom") && !many) OutlinedTextField(own, { a[k] = it }, Modifier.fillMaxWidth(), label = { Text(if (opts.isEmpty()) "Your answer" else "Or something else") }) } }
        val ready = fields.none { x -> x.getString("type") !in setOf("external", "boolean") && x.optBoolean("required", true) && (a[x.getString("key")].let { it == null || it == "" || it == emptySet<String>() }) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Button({ m.answer(f, JSONObject().apply { fields.forEach { x -> val v = a[x.getString("key")] ?: if (x.getString("type") == "boolean") false else null; if (v != null && v != "") put(x.getString("key"), when { v is Set<*> -> JSONArray(v.toList()); x.getString("type") == "integer" -> v.toString().toLongOrNull() ?: 0; x.getString("type") == "number" -> v.toString().toDoubleOrNull() ?: 0.0; else -> v }) } }) }, enabled = ready && !m.deciding) { Text("Answer") }
            OutlinedButton({ m.answer(f, null) }, enabled = !m.deciding) { Text("Skip") } }
    } } }

@Composable fun DraftCard(m: Pane, d: JSONObject) { val sent = d.getBoolean("sent"); var t by remember(d.getString("id"), sent) { mutableStateOf(d.getString("text")) }; var sure by remember { mutableStateOf(false) }; val to = d.getString("to"); val from = d.getString("sender"); val focus = LocalFocusManager.current
    OutlinedCard(Modifier.fillMaxWidth()) { Column(Modifier.padding(14.dp), Arrangement.spacedBy(8.dp)) {
        Text(if (sent) "Reply sent" else "Reply to check", style = MaterialTheme.typography.titleMedium); Text("To: $to\nFrom: ${d.getString("account")}\nSubject: ${d.getString("subject")}", style = MaterialTheme.typography.bodySmall)
        if (to != from) Text("Careful: this goes to $to, not to the sender, $from.", color = MaterialTheme.colorScheme.error)
        OutlinedTextField(t, { t = it }, Modifier.fillMaxWidth(), readOnly = sent || m.deciding)
        if (!sent) Button({ focus.clearFocus(); sure = true }, enabled = t.isNotBlank() && !m.deciding) { Text("Send") }
    } }
    if (sure) AlertDialog({ sure = false }, { TextButton({ sure = false; m.sendDraft(d, t.trim()) }) { Text("Send") } }, dismissButton = { TextButton({ sure = false }) { Text("Cancel") } }, title = { Text("Send this reply?") }, text = { Text("To $to, from ${d.getString("account")}." + if (to != from) "\n\nThis is not the sender's address." else "") }) }

@Composable fun Composer(m: Pane) { val focus = LocalFocusManager.current; val tell = rememberLauncherForActivityResult(RequestPermission()) { }
    val go = { focus.clearFocus(); if (Build.VERSION.SDK_INT >= 33) tell.launch(Manifest.permission.POST_NOTIFICATIONS); m.send() }; val draw = m.shape.isNotEmpty(); val v = m.m.voice; val ask = rememberLauncherForActivityResult(RequestPermission()) { if (it) v.listen(m) else v.note = "Allow the microphone to talk instead of typing." }
    Column(Modifier.padding(12.dp, 4.dp, 8.dp, 4.dp)) {
        if (v.note.isNotEmpty()) Text(v.note, Modifier.padding(8.dp, 4.dp).clickable { v.note = "" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        if (v.speaking) InputChip(true, { v.hush() }, { Text("Reading aloud") }, trailingIcon = { Icon(R.drawable.ic_close, "Stop reading") })
        m.docs.toList().forEach { d -> InputChip(true, { if (!m.sending) m.docs.remove(d) }, { Text(if (m.progress.startsWith("Sending ${d.name}")) m.progress else d.name, maxLines = 1, overflow = TextOverflow.MiddleEllipsis) }, trailingIcon = { Icon(R.drawable.ic_close, "Remove ${d.name}") }, leadingIcon = { Icon(R.drawable.ic_file, null) }) }
        if (m.photo != null) InputChip(true, { if (!m.sending) m.photo = null }, { Text(m.progress.ifEmpty { m.photoInfo }) }, trailingIcon = { Icon(R.drawable.ic_close, "Remove photo") })
        if (draw) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
                (if (m.shape.startsWith("video")) listOf("video" to "Quick, 2 min", "video-full" to "Full, 16 min") else listOf("square" to "Square", "wide" to "Wide", "tall" to "Tall").filter { m.photo == null } + ("edit" to if (m.photo != null) "Change this photo" else "Change last")).forEach { (k, n) -> FilterChip(m.shape == k, { m.shape = k }, { Text(n) }) } }
            IconButton({ m.shape = "" }) { Icon(R.drawable.ic_close, "Leave this mode") } }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(m.text, { m.text = it }, Modifier.weight(1f), placeholder = { Text(if (v.hearing) "Listening…" else if (m.shape == "edit") "What should change?" else if (m.shape.startsWith("video")) "Describe the video" else if (draw) "Describe the picture" else if (m.working) "Steer it while it works" else if (m.code) "Describe the task" else "Ask anything") }, shape = RoundedCornerShape(24.dp), maxLines = 6)
            if (m.working) IconButton({ m.stop() }) { Icon(R.drawable.ic_stop, "Stop") }
            if (v.hearing || m.text.isBlank()) Box(contentAlignment = Alignment.Center) {
                if (v.hearing) Box(Modifier.size((40 + 16 * v.loud).dp).background(MaterialTheme.colorScheme.primary.copy(alpha = .25f), CircleShape))
                IconButton({ focus.clearFocus(); if (v.hearing) v.listen(m) else ask.launch(Manifest.permission.RECORD_AUDIO) }) { androidx.compose.material3.Icon(painterResource(R.drawable.ic_mic), if (v.hearing) "Done talking" else "Talk", tint = if (v.hearing) MaterialTheme.colorScheme.primary else LocalContentColor.current) } }
            if (!v.hearing && (m.text.isNotBlank() || m.photo != null || m.docs.isNotEmpty()) && (!m.working || !draw)) IconButton(go, enabled = (m.text.isNotBlank() || m.photo != null || m.docs.isNotEmpty()) && !m.sending) { if (m.sending) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) else Icon(R.drawable.ic_send, if (draw) "Make it" else "Send") }
        } } }

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun Files(m: Model) { val f = m.files; val send = rememberLauncherForActivityResult(OpenMultipleDocuments()) { l -> if (l.isNotEmpty()) m.give(l.take(20).map(m::doc), m.files?.path) { } }; val out = { m.filesOpen = false; m.files = null }; BackHandler { if (f != null && f.up.isNotEmpty() && f.path != m.home) m.look(f.up) else out() }
    Scaffold(topBar = { TopAppBar({ Text(f?.show ?: "Files", maxLines = 1, overflow = TextOverflow.StartEllipsis, style = MaterialTheme.typography.titleMedium) }) },
        bottomBar = { Surface(color = MaterialTheme.colorScheme.surfaceContainer) { Column(Modifier.navigationBarsPadding().padding(8.dp, 4.dp)) {
            if (m.moving.isNotEmpty()) Text(m.moving, Modifier.padding(12.dp, 6.dp), maxLines = 1, overflow = TextOverflow.MiddleEllipsis)
            if (f != null && m.sharing) FilledTonalButton({ send.launch(arrayOf("*/*")) }, Modifier.fillMaxWidth().padding(8.dp, 4.dp), enabled = m.moving.isEmpty()) { Icon(R.drawable.ic_add, null); Spacer(Modifier.width(8.dp)); Text("Send files from this phone here") }
            if (f != null && m.tab == 1 && m.code.id == null) Button({ m.code.choose("folder", f.path); out() }, Modifier.fillMaxWidth().padding(8.dp, 4.dp)) { Text("Work in this folder") }
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { TextButton(out) { Icon(R.drawable.ic_close, null); Spacer(Modifier.width(6.dp)); Text("Close") }
                TextButton({ m.look(f!!.up) }, enabled = f?.up?.isNotEmpty() == true) { Icon(R.drawable.ic_back, null); Spacer(Modifier.width(6.dp)); Text("Up") }
                TextButton({ m.hidden = !m.hidden; m.look(f?.path ?: m.home) }) { Text(if (m.hidden) "Hide hidden" else "Show hidden") } } } } }) { p ->
        LazyColumn(Modifier.padding(p).fillMaxSize()) {
            if (m.filesNote.isNotEmpty()) item { Text(m.filesNote, Modifier.padding(16.dp), color = MaterialTheme.colorScheme.error) }
            if (f == null) { if (m.filesNote.isEmpty()) item { CircularProgressIndicator(Modifier.padding(24.dp).size(24.dp), strokeWidth = 2.dp) }; return@LazyColumn }
            items(f.items, { it.first }) { (n, dir) -> ListItem({ Text(n) }, Modifier.clickable { val x = f.path.trimEnd('/') + "/" + n; if (dir) m.look(x) else m.show(x) }, leadingContent = { Icon(if (dir) R.drawable.ic_folder else R.drawable.ic_file, if (dir) "Folder" else "File") }, trailingContent = if (dir || !m.sharing) null else ({ IconButton({ m.get(f.path.trimEnd('/') + "/" + n, "save") { m.filesNote = it } }, enabled = m.moving.isEmpty()) { Icon(R.drawable.ic_save, "Save $n on this phone") } })) }
            if (f.items.isEmpty()) item { Text("This folder is empty.", Modifier.padding(16.dp), color = soft) }; if (f.more) item { Text("Only the first 1,000 are shown.", Modifier.padding(16.dp), color = soft) }
        } } }

/** What the assistant keeps between chats, and what it can use. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun Learned(m: Model) { val d = m.learned; var tab by remember { mutableIntStateOf(0) }; var gone by remember { mutableStateOf<Pair<String, JSONObject>?>(null) }; var find by remember { mutableStateOf("") }
    val out = { m.learnedOpen = false; m.learned = null; m.guideApp = null }; BackHandler { if (tab == 2 && m.guideApp != null) m.guideApp = null else out() }
    Scaffold(topBar = { TopAppBar({ Text("What it has learned", style = MaterialTheme.typography.titleMedium) }) },
        bottomBar = { Surface(color = MaterialTheme.colorScheme.surfaceContainer) { Column(Modifier.navigationBarsPadding().imePadding().padding(12.dp, 6.dp)) {
            if (tab == 2 && m.guideApp == null) OutlinedTextField(find, { find = it }, Modifier.fillMaxWidth(), placeholder = { Text("Find an app or a shortcut") }, singleLine = true, shape = CircleShape)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), Arrangement.spacedBy(6.dp)) { listOf("Memory", "Lessons", "Guide", "Tools").forEachIndexed { i, n -> FilterChip(tab == i, { tab = i; if (i == 2) { m.guideApp = null; if (m.guide.isEmpty()) m.guide() } }, { Text(n + when { d == null || i > 1 -> ""; i == 0 -> " " + d.getJSONArray("memories").length(); else -> " " + d.getJSONArray("lessons").length() }) }) } }
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { if (tab == 2 && m.guideApp != null) TextButton({ m.guideApp = null }) { Icon(R.drawable.ic_back, null); Spacer(Modifier.width(6.dp)); Text("All apps") } else TextButton(out) { Icon(R.drawable.ic_close, null); Spacer(Modifier.width(6.dp)); Text("Close") }; TextButton({ if (tab == 2) m.guide(m.guideApp) else m.learn() }) { Icon(R.drawable.ic_refresh, null); Spacer(Modifier.width(6.dp)); Text("Reload") } } } } }) { p ->
        LazyColumn(Modifier.padding(p).fillMaxSize()) {
            if (m.learnedNote.isNotEmpty()) item { Text(m.learnedNote, Modifier.padding(16.dp), color = MaterialTheme.colorScheme.error) }
            if (d == null) { if (m.learnedNote.isEmpty()) item { CircularProgressIndicator(Modifier.padding(24.dp).size(24.dp), strokeWidth = 2.dp) }; return@LazyColumn }
            if (tab == 2) { val g = m.guideApp
                if (g == null) { item { Text("How it uses your apps, with their shortcuts. It gets an app's shortcuts when the app comes to the front. Tap an app for all of it.", Modifier.padding(16.dp, 8.dp), color = soft, style = MaterialTheme.typography.bodyMedium) }
                    if (m.guide.isEmpty() && m.learnedNote.isEmpty()) item { CircularProgressIndicator(Modifier.padding(24.dp).size(24.dp), strokeWidth = 2.dp) }
                    items(m.guide.filter { find.isBlank() || (it.getString("name") + " " + it.getString("keys")).contains(find.trim(), true) }) { a -> Column(Modifier.fillMaxWidth().clickable { m.guide(a) }.padding(16.dp, 10.dp)) { Text(a.getString("name"), style = MaterialTheme.typography.titleSmall); if (a.getString("keys").isNotEmpty()) Text(a.getString("keys"), color = soft, style = MaterialTheme.typography.bodySmall) }; HorizontalDivider() } }
                else { item { Text(g.getString("name"), Modifier.padding(16.dp, 8.dp), style = MaterialTheme.typography.titleLarge) }; val t = m.guideText
                    if (t == null) { if (m.learnedNote.isEmpty()) item { CircularProgressIndicator(Modifier.padding(24.dp).size(24.dp), strokeWidth = 2.dp) } }
                    else items(t) { x -> SelectionContainer { Column(Modifier.fillMaxWidth().padding(16.dp, 8.dp)) { Text(x.getString("title"), style = MaterialTheme.typography.titleSmall); Text(pretty(x.getString("text")), Modifier.padding(top = 2.dp), style = MaterialTheme.typography.bodyMedium) } }; HorizontalDivider() } }
                return@LazyColumn }
            item { Text(listOf("Facts about you. Every chat, OpenCode and Jan use them. Newest first.", "What it found out about doing things on this laptop. Every model can look these up. Delete one if it's wrong.", "", if (d.getString("chat").isEmpty()) "What it can use. You switch groups on and off for each chat, next to the model's name." else "On or off is for the open chat, “${d.getString("chat")}”. Change it next to the model's name.")[tab], Modifier.padding(16.dp, 8.dp), color = soft, style = MaterialTheme.typography.bodyMedium) }
            if (tab < 2) { val what = if (tab == 0) "memory" else "lesson"; val l = d.getJSONArray(if (tab == 0) "memories" else "lessons").objects()
                items(l) { x -> Row(Modifier.fillMaxWidth().padding(16.dp, 8.dp, 4.dp, 8.dp), verticalAlignment = Alignment.Top) { Column(Modifier.weight(1f)) { SelectionContainer { Text(x.getString("text")) }; if (x.getString("date").isNotEmpty()) Text(x.getString("date"), color = soft, style = MaterialTheme.typography.bodySmall) }
                    IconButton({ gone = what to x }) { Icon(R.drawable.ic_delete, "Delete this $what") } }; HorizontalDivider() }
                if (l.isEmpty()) item { Text("Nothing saved yet.", Modifier.padding(16.dp), color = soft) } }
            else items(d.getJSONArray("kinds").objects()) { k -> Column(Modifier.fillMaxWidth().padding(16.dp, 8.dp)) { val on = k.getBoolean("on")
                Row(verticalAlignment = Alignment.CenterVertically) { Text(k.getString("name"), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall); Text(if (!on) "Off" else if (k.getBoolean("always")) "Always on" else "On", color = if (on) MaterialTheme.colorScheme.primary else soft, style = MaterialTheme.typography.labelLarge) }
                Text(k.getString("about"), color = soft, style = MaterialTheme.typography.bodyMedium); Spacer(Modifier.height(4.dp))
                k.getJSONArray("tools").objects().forEach { t -> Text(buildAnnotatedString { withStyle(SpanStyle(fontWeight = FontWeight.Medium)) { append(t.getString("name")) }; append("  " + t.getString("about")) }, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodySmall) } }; HorizontalDivider() }
        } }
    gone?.let { (w, x) -> AlertDialog({ gone = null }, { TextButton({ gone = null; m.forget(w, x.getString("id")) }) { Text("Delete") } }, dismissButton = { TextButton({ gone = null }) { Text("Cancel") } }, title = { Text("Delete this $w?") }, text = { Text(x.getString("text").take(300) + "\n\nIt won't use this any more. This can't be undone.") }) } }

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun FileView(m: Model) { val f = m.file ?: return; BackHandler { m.file = null }; val lines = remember(f) { f.getString("text").lines() }
    Scaffold(topBar = { TopAppBar({ Text(f.getString("show"), maxLines = 1, overflow = TextOverflow.StartEllipsis, style = MaterialTheme.typography.titleMedium) }) }, bottomBar = { Surface(color = MaterialTheme.colorScheme.surfaceContainer) { Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(8.dp, 4.dp)) { TextButton({ m.file = null }) { Icon(R.drawable.ic_back, null); Spacer(Modifier.width(6.dp)); Text("Back") }; Spacer(Modifier.weight(1f)); if (m.sharing) { TextButton({ m.get(f.getString("path"), "save") { w -> m.file = null; m.filesNote = w } }, enabled = m.moving.isEmpty()) { Text("Save") }; TextButton({ m.get(f.getString("path"), "share") { w -> m.file = null; m.filesNote = w } }, enabled = m.moving.isEmpty()) { Text("Share") } } } } }) { p ->
        SelectionContainer(Modifier.padding(p)) { LazyColumn(Modifier.fillMaxSize().horizontalScroll(rememberScrollState()).padding(16.dp, 0.dp)) { items(lines) { Text(it, style = mono, softWrap = false) }; if (f.getBoolean("more")) item { Text("… only the first part is shown", color = soft) } } } } }

/** Bold, code, headings and bullets from the model's simple Markdown. Nothing in it can become a link. */
fun pretty(t: String): AnnotatedString = buildAnnotatedString {
    t.trim().lines().forEachIndexed { i, raw ->
        if (i > 0) append("\n"); val head = Regex("^#{1,6} ").containsMatchIn(raw); var s = if (head) raw.trimStart('#', ' ') else raw.replace(Regex("^(\\s*)[-*] "), "$1•  "); if (head) s = "**" + s.replace("**", "") + "**"
        s.split("`").forEachIndexed { c, y -> if (c % 2 == 1) withStyle(SpanStyle(fontFamily = FontFamily.Monospace)) { append(y) } else y.split("**").forEachIndexed { j, x -> if (j % 2 == 1) withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(x) } else append(x) } }
    }
}
