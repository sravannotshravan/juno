package local.qwen.chat

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.os.Build
import androidx.activity.compose.*
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.*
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
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import com.journeyapps.barcodescanner.*
import org.json.JSONArray
import org.json.JSONObject

// An icon with a name for screen readers.
@Composable fun Icon(id: Int, what: String?) = androidx.compose.material3.Icon(painterResource(id), what)
private val soft @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
val mono = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp, lineHeight = 18.sp)

// The page while the app is locked.
@Composable fun Locked(unlock: () -> Unit) = Column(Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
    Text("Juno is locked", style = MaterialTheme.typography.titleLarge); Spacer(Modifier.height(20.dp)); Button(unlock) { Text("Unlock") }
}

// The page for pairing, by camera or by typing the code.
@Composable fun Pairing(m: Model) {
    var typed by remember { mutableStateOf("") }; var typing by remember { mutableStateOf(false) }
    val scan = rememberLauncherForActivityResult(ScanContract()) { r -> r.contents?.let { m.pair(it) } }
    Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(28.dp), Arrangement.Center) {
        Text("Connect Chat, Code and Laptop", style = MaterialTheme.typography.headlineMedium); Spacer(Modifier.height(16.dp))
        Text("They let your phone use the laptop's files, screen and OpenCode, so they have their own connection, apart from Mail.\n\n1. On the laptop, open Juno.\n2. Turn on phone access.\n3. Show a pairing code.\n4. Scan it here.", style = MaterialTheme.typography.bodyLarge); Spacer(Modifier.height(28.dp))
        Button({ scan.launch(ScanOptions().setDesiredBarcodeFormats(ScanOptions.QR_CODE).setPrompt("Point at the code on your laptop").setBeepEnabled(false).setOrientationLocked(false)) }, Modifier.fillMaxWidth(), enabled = !m.busy) { Text(if (m.busy) "Connecting…" else "Scan the code") }
        TextButton({ typing = !typing }, Modifier.align(Alignment.CenterHorizontally)) { Text("Paste the code instead") }
        if (typing) { OutlinedTextField(typed, { typed = it }, Modifier.fillMaxWidth(), label = { Text("Code") }, singleLine = true, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go), keyboardActions = KeyboardActions { if (!m.busy && typed.isNotBlank()) m.pair(typed) }); TextButton({ m.pair(typed) }, enabled = !m.busy && typed.isNotBlank()) { Text("Connect") } }
        if (m.note.isNotEmpty()) Text(m.note, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 12.dp))
    }
}

// The main page: the conversation, the message box, and the menus.
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable fun Home(all: Model, m: Pane) {
    val focus = LocalFocusManager.current; var options by remember { mutableStateOf(false) }; var privacy by remember { mutableStateOf(false) }; var add by remember { mutableStateOf(false) }
    val pick = rememberLauncherForActivityResult(PickVisualMedia()) { it?.let(m::pick) }; val docs = rememberLauncherForActivityResult(OpenMultipleDocuments()) { l -> m.docs.addAll(l.take(20 - m.docs.size).map(all::doc)) }; val llm = all.models.find { it.id == m.model }; val name = llm?.name ?: m.model
    if (!m.code) LaunchedEffect(all.wish) { if (all.wish == "photo") { all.wish = ""; pick.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) } }
    var going by remember { mutableStateOf(false) }; if (going) AlertDialog({ going = false }, { TextButton({ going = false; m.fresh() }) { Text("Delete it") } }, dismissButton = { TextButton({ going = false }) { Text("Stay") } }, title = { Text("Leave this private chat?") }, text = { Text("It is deleted for good when you leave it.") })  // a swipe back happens by accident
    BackHandler(m.id != null) { if (m.secret && m.leave == "delete") going = true else m.fresh() }; val empty = m.id == null && m.bits.isEmpty(); val fly = remember(m) { Flight() }; var base by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }; var was by remember(m) { mutableStateOf(empty) }; val c = LocalContext.current
    if (was != empty) { if (!empty && android.os.SystemClock.elapsedRealtime() - m.sentAt < 8000 && fly.from != null && android.provider.Settings.Global.getFloat(c.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f) fly.ready = true; was = empty }
    CompositionLocalProvider(LocalFlight provides fly) { Box(Modifier.fillMaxSize().onGloballyPositioned { base = it.boundsInRoot() }) { Column(Modifier.imePadding().fillMaxSize()) {
        if (!empty) Row(Modifier.fillMaxWidth().statusBarsPadding().padding(22.dp, 0.dp, 14.dp, 0.dp), verticalAlignment = Alignment.CenterVertically) {
            Star(13.dp); Spacer(Modifier.width(8.dp)); val bad = m.online || llm?.online?.isNotEmpty() == true
            Text(listOfNotNull(if (m.code) "Code in " + shorten(m, m.folder) else "Chat", if (bad) "$name is online, not private" else null).joinToString(". "), Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = if (bad) MaterialTheme.colorScheme.error else soft); if (!m.code) Signs(m) { focus.clearFocus(); privacy = true }; ShellSign(m) { focus.clearFocus(); m.openShell() }; Ring(m) { focus.clearFocus(); options = true } }
        AnimatedContent(empty, Modifier.weight(1f), transitionSpec = { (fadeIn(tween(260)) + slideInVertically(tween(320)) { it / 14 }) togetherWith fadeOut(tween(140)) }, label = "page") { if (it) Welcome(m, Modifier.fillMaxSize()) else Talk(m, Modifier.fillMaxSize()) }
        if (m.shell?.second == true) Button({ focus.clearFocus(); m.openShell() }, Modifier.fillMaxWidth().padding(16.dp, 6.dp)) { Text("Type your password in the shell") }
        Composer(m)
        if (WindowInsets.isImeVisible) Spacer(Modifier.height(4.dp)) else Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(10.dp, 0.dp, 10.dp, 4.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            MenuButton(all)
            IconButton({ focus.clearFocus(); add = true }) { Icon(R.drawable.ic_add, "Add a picture, photo or file") }
            TextButton({ focus.clearFocus(); options = true }, Modifier.weight(1f, false), colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)) { Icon(R.drawable.ic_tune, "Options"); Spacer(Modifier.width(6.dp)); Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            if (m.id == null && !m.code) Signs(m) { focus.clearFocus(); privacy = true } else TextButton({ m.fresh() }, enabled = m.id != null, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)) { Text("New") }
        }
    }; Fly(fly, base) } }
    m.film?.let { f -> Dialog({ m.film = null }, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) { Box(Modifier.fillMaxSize().background(Color.Black), Alignment.Center) {
        androidx.compose.ui.viewinterop.AndroidView({ c -> android.widget.VideoView(c).apply { setOnPreparedListener { it.isLooping = true }; setVideoPath(f.path); start() } }, Modifier.fillMaxWidth())
        IconButton({ m.film = null }, Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(bottom = 16.dp).size(56.dp), colors = IconButtonDefaults.iconButtonColors(containerColor = Color.Black.copy(alpha = .6f), contentColor = Color.White)) { Icon(R.drawable.ic_close, "Close") } } } }
    if (options || m.optionsOpen) ModalBottomSheet({ options = false; m.optionsOpen = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) { Options(m, { privacy = true }) { options = false; m.optionsOpen = false } }
    if (privacy) ModalBottomSheet({ privacy = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) { Locks(m) }
    if (add) ModalBottomSheet({ add = false }, sheetState = rememberModalBottomSheetState(true)) { Column(Modifier.padding(bottom = 16.dp)) {
        val row = @Composable { icon: Int, t: String, d: String, on: Boolean, go: () -> Unit -> ListItem({ Text(t, color = if (on) Color.Unspecified else soft) }, Modifier.clickable(on) { add = false; go() }, supportingContent = { Text(d) }, leadingContent = { Icon(icon, null) }, colors = ListItemDefaults.colors(containerColor = Color.Transparent)) }
        row(R.drawable.ic_folder, "Files on your laptop", "Add them to this chat, open, save or send them.", m.shape.isEmpty()) { all.filesOpen = true; if (m.code) all.look(m.folder) else all.seek("") }
        if (!m.code || m.id != null) row(R.drawable.ic_shell, "Shell", "A real terminal on your laptop. You and Juno can both type in it.", true) { m.openShell() }
        if (all.sharing) row(R.drawable.ic_file, "Add files", "Documents or anything else from this phone, up to 20.", m.shape.isEmpty()) { docs.launch(arrayOf("*/*")) }
        if (all.models.find { it.id == m.model }?.photos == true) row(R.drawable.ic_photo, "Add a photo", if (m.shape.isEmpty()) "From this phone, for the model to look at." else "From this phone, to change it or bring it to life.", true) { pick.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) }
        if (all.sharing && all.models.find { it.id == m.model }?.photos == true && m.shape.isEmpty()) row(R.drawable.ic_laptop, "Screenshot of your laptop", "Its screen as it is now, to look at or to ask about.", m.progress.isEmpty()) { m.snap() }
        if (all.pictures) { val when_ = "Possible when the current answer is done."
            row(R.drawable.ic_film, "Make a video", if (m.working) when_ else if (m.code) "OpenCode makes it with the video model." else "From your words, or from a photo you add.", !m.working) { m.shape = "video" }
            row(R.drawable.ic_brush, "Make or change a picture", if (m.working) when_ else if (m.code) "OpenCode makes it with the image model." else "Your words go straight to the image model on your laptop.", !m.working) { m.shape = if (m.photo != null) "edit" else "square" } }
    } }
}
/** The way to everything else. It shows when another part of the app needs you. */
@Composable fun MenuButton(m: Model) { val focus = LocalFocusManager.current; val other = listOf(m.chat, m.code).filter { it !== m.now || m.tab > 1 }
    IconButton({ focus.clearFocus(); m.menu = true; if (m.paired) { m.now.search = ""; m.now.history() } }) { BadgedBox({ if (other.any { it.waiting }) Badge { Text("!") } else if (other.any { it.working }) Badge(containerColor = MaterialTheme.colorScheme.primary) }) { Icon(R.drawable.ic_menu, if (other.any { it.waiting }) "Menu. Your OK is needed" else "Menu") } } }
// The heading for a date in the list, such as Today.
fun day(ts: Long): String { val n = java.time.temporal.ChronoUnit.DAYS.between(java.time.Instant.ofEpochSecond(ts).atZone(java.time.ZoneId.systemDefault()).toLocalDate(), java.time.LocalDate.now()); return if (n <= 0) "Today" else if (n == 1L) "Yesterday" else if (n <= 7) "Last 7 days" else if (n <= 30) "Last 30 days" else "Earlier" }
// A folder in short form, with ~ for the home folder.
fun shorten(m: Pane, p: String) = m.m.home.let { h -> if (p == h || p.isEmpty()) "Home" else if (p.startsWith("$h/")) "~" + p.removePrefix(h) else p }

/** The parts of the app, one at a time. Each keeps its place when you switch. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun Main(m: Model, mail: local.qwen.mail.Model) { var about by remember { mutableStateOf(false) }; val tell = rememberLauncherForActivityResult(RequestPermission()) { }
    LaunchedEffect(m.paired) { if (m.paired && Build.VERSION.SDK_INT >= 33) tell.launch(Manifest.permission.POST_NOTIFICATIONS) }  // before the first question, not after it
    BackHandler(m.tab > 1) { m.show(0) }
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))) {
        val bare = m.tab == 2 && !mail.paired || m.tab != 2 && (!m.paired || m.tab == 3)
        AnimatedContent(m.tab, Modifier.weight(1f).clipToBounds(), transitionSpec = { if (initialState < 2 && targetState < 2) { val d = if (targetState > initialState) 1 else -1; (slideInHorizontally(spring(.9f, 380f)) { d * it } + fadeIn(tween(220))) togetherWith (slideOutHorizontally(spring(.9f, 380f)) { -d * it } + fadeOut(tween(180))) } else fadeIn(tween(220)) togetherWith fadeOut(tween(120)) }, label = "part") { t ->
            Box(Modifier.fillMaxSize()) { if (t == 2) local.qwen.mail.MailTab(mail) { m.menu = true } else if (!m.paired) Pairing(m) else if (t == 3) Laptop(m) else Home(m, if (t == 1) m.code else m.chat) } }
        if (bare) Surface(color = MaterialTheme.colorScheme.surfaceContainer) { Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(8.dp, 4.dp), verticalAlignment = Alignment.CenterVertically) { MenuButton(m); Text(listOf("Chat", "Code", "Mail", "Laptop")[m.tab], Modifier.padding(start = 8.dp), style = MaterialTheme.typography.titleMedium) } }
    }
    if (m.menu) ModalBottomSheet({ m.menu = false }, sheetState = rememberModalBottomSheetState(true)) { Menu(m) { about = true } }
    if (about) About(m) { about = false }
}

/** Slides up from the bottom. What you need most is lowest, next to your thumb. */
@Composable fun Menu(all: Model, about: () -> Unit) { val m = all.now; val close = { all.menu = false }; val chats = all.tab < 2 && all.paired; LaunchedEffect(m) { while (chats) { kotlinx.coroutines.delay(4000); m.history() } }  // chats from the laptop show up by themselves
    var gone by remember { mutableStateOf<Past?>(null) }; var name by remember { mutableStateOf<Past?>(null) }; var named by remember { mutableStateOf("") }; val tall = (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp * .72f).dp
    Column(Modifier.heightIn(max = tall).imePadding()) {
        if (chats) {
            if (m.pastNote.isNotEmpty()) Text(m.pastNote, Modifier.padding(20.dp, 8.dp), color = MaterialTheme.colorScheme.error)
            val top = rememberLazyListState(); LaunchedEffect(m.past) { top.scrollToItem(0) }
            LazyColumn(Modifier.weight(1f, false).fillMaxWidth(), top) {
                m.past.groupBy { day(it.ts) }.forEach { (d, l) -> item(key = d) { Text(d, Modifier.padding(start = 52.dp, top = 14.dp, bottom = 2.dp), style = MaterialTheme.typography.bodySmall, color = soft) }
                    items(l, { it.id }) { x -> var more by remember { mutableStateOf(false) }; Row(Modifier.fillMaxWidth().animateItem().clickable { m.open(x); close() }.padding(start = 20.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.width(32.dp)) { if (x.busy || x.id == m.id) Star(15.dp, turning = x.busy) }
                        if (x.secret) { androidx.compose.material3.Icon(painterResource(R.drawable.ic_lock), if (x.locked) "Locked" else "Private", Modifier.padding(end = 8.dp).size(18.dp), tint = gold) }; Column(Modifier.weight(1f)) { Text(x.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = if (x.id == m.id) FontWeight.Bold else null); if (x.path.isNotEmpty()) Text(shorten(m, x.path), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = soft) }
                        Box { IconButton({ more = true }) { androidx.compose.material3.Icon(painterResource(R.drawable.ic_dots), "More for ${x.title}", tint = soft) }
                            DropdownMenu(more, { more = false }) { if (all.edits) DropdownMenuItem({ Text("Rename") }, { more = false; name = x; named = x.title }, leadingIcon = { Icon(R.drawable.ic_edit, null) }); DropdownMenuItem({ Text("Delete", color = MaterialTheme.colorScheme.error) }, { more = false; gone = x }, leadingIcon = { Icon(R.drawable.ic_delete, null) }) } } } } }
                if (m.past.isEmpty() && m.pastNote.isEmpty()) item { Text(if (m.search.isEmpty()) "Nothing here yet." else "Nothing found.", Modifier.padding(20.dp), color = soft) }
            }
            Row(Modifier.padding(16.dp, 8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                OutlinedTextField(m.search, { m.search = it; m.history() }, Modifier.weight(1f), placeholder = { Text(if (m.code) "Search tasks" else "Search chats") }, singleLine = true, shape = RoundedCornerShape(10.dp))
                FilledTonalButton({ m.fresh(); close() }) { Icon(R.drawable.ic_add, null); Spacer(Modifier.width(6.dp)); Text(if (m.code) "New task" else "New chat") } }
            HorizontalDivider()
        }
        val tile = @Composable { mod: Modifier, icon: Int, name: String, on: Boolean, p: Pane?, go: () -> Unit ->
            Surface({ close(); go() }, mod.height(60.dp), shape = RoundedCornerShape(8.dp), color = if (on) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent) { Column(Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
                Box(Modifier.height(24.dp), Alignment.Center) { if (p?.waiting == true) Badge { Text("OK?") } else if (p?.working == true) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Icon(icon, null) }
                Text(name, style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false) } } }
        Column(Modifier.padding(16.dp, 10.dp, 16.dp, 12.dp), Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tile(Modifier.weight(1f), R.drawable.ic_laptop, "Laptop", all.tab == 3, null) { all.show(3) }
                tile(Modifier.weight(1f), R.drawable.ic_folder, "Files", false, null) { all.filesOpen = true; all.look(if (all.tab == 1) all.code.folder else all.home) }
                tile(Modifier.weight(1f), R.drawable.ic_idea, "Learned", false, null) { all.learnedOpen = true; all.learn() }
                tile(Modifier.weight(1f), R.drawable.ic_plug, "Skills", false, null) { all.extrasOpen = true }
                tile(Modifier.weight(1f), R.drawable.ic_mail, "Mail", all.tab == 2, null) { all.show(2) }
                tile(Modifier.weight(1f), R.drawable.ic_set, "Settings", false, null) { all.hello(); if (all.paired) { all.keysOpen = true; all.key(null) } else about() } }
            ModeSwitch(all)
        }
    }
    name?.let { x -> AlertDialog({ name = null }, { TextButton({ name = null; m.rename(x, named.trim()) }, enabled = named.isNotBlank()) { Text("Rename") } }, dismissButton = { TextButton({ name = null }) { Text("Cancel") } }, title = { Text("Rename") }, text = { OutlinedTextField(named, { named = it.take(80) }, singleLine = true) }) }
    gone?.let { x -> AlertDialog({ gone = null }, { TextButton({ gone = null; m.delete(x) }) { Text("Delete") } }, dismissButton = { TextButton({ gone = null }) { Text("Cancel") } }, title = { Text("Delete this ${if (m.code) "task" else "chat"}?") },
        text = { Text("“${x.title}” will be deleted from your laptop" + (if (m.code) ", also in OpenCode there. Files it changed stay as they are." else ".") + " This can't be undone.") }) }
}

/** Your laptop, and your own keys for online models. */
@Composable fun Settings(m: Model) { val route by m.link.route.collectAsState(); var sure by remember { mutableStateOf(false) }; var add by remember { mutableStateOf(false) }; var gone by remember { mutableStateOf<JSONObject?>(null) }; val out = { m.keysOpen = false }; BackHandler { out() }; val d = m.keys
    Column(Modifier.fillMaxSize().statusBarsPadding().imePadding()) { Column(Modifier.weight(1f).verticalScroll(rememberScrollState(), reverseScrolling = false).padding(22.dp, 20.dp), Arrangement.spacedBy(10.dp)) {
        Text("Settings", style = big(52, -.045f)); Text("Make it yours", Modifier.padding(top = 8.dp).semantics { heading() }, style = big(26, -.02f)); Yours(m); val hold = m.models.filter { it.online.isEmpty() }.maxOfOrNull { it.room } ?: 0; if (hold > 0) { Text("Length of chats", Modifier.padding(top = 8.dp).semantics { heading() }, style = big(26, -.02f)); Text("For all chats, old and new.", color = soft); Limits(m, hold) }; Text("Models", Modifier.padding(top = 8.dp).semantics { heading() }, style = big(26, -.02f)); Brains(m.brains)
        Text("Test bench", Modifier.padding(top = 18.dp).semantics { heading() }, style = big(26, -.02f)); BenchPage(m.bench, m)
        Notices()
        Text("Privacy", Modifier.padding(top = 18.dp).semantics { heading() }, style = big(26, -.02f)); Toggle("Fingerprint when Juno opens", if (m.guarded) "The whole app asks for it at the start, and after a minute away." else "Off. Whoever can unlock this phone can use Juno and your laptop with it. Private chats still ask.", m.guarded) { m.guard(it) }
        Text(m.link.store["name"] ?: "Your laptop", Modifier.padding(top = 18.dp), style = big(26, -.02f)); Text(listOf(m.laptop, route, "Your laptop must be on, awake and online. Chats are kept on the laptop, not on this phone.").filter { it.isNotEmpty() }.joinToString("\n\n"), color = soft)
        OutlinedButton({ sure = true }) { Text("Disconnect this phone") }
        Text("Your own API keys", Modifier.padding(top = 18.dp), style = big(26, -.02f)); Text("With a key you can also pick models from Claude, OpenAI and others in Chat. They cost money on your key, and what is in such a chat leaves your laptop. Juno asks you twice before it uses one in a chat. The key stays in the laptop's keyring.", color = soft)
        if (m.keyNote.isNotEmpty()) Text(m.keyNote, color = MaterialTheme.colorScheme.error)
        d?.getJSONArray("keys")?.objects()?.forEach { k -> Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text(k.getString("name") + ", ends in " + k.getString("end"), style = MaterialTheme.typography.titleSmall); Text(k.getJSONArray("models").strings().joinToString(", ").ifEmpty { "No models picked yet." }, style = MaterialTheme.typography.bodySmall, color = soft) }
            TextButton({ m.key("key_models", "key" to k.getString("id")) { m.keyPick = it.put("had", k.getJSONArray("ids")) } }, enabled = !m.keyBusy) { Text("Models") }; IconButton({ gone = k }) { Icon(R.drawable.ic_delete, "Remove this key") } } }
        if (d != null) Button({ add = true }, enabled = !m.keyBusy) { Text("Add a key") } else if (m.keyNote.isEmpty()) Star(24.dp, turning = true) }
        TextButton(out, Modifier.navigationBarsPadding().padding(10.dp, 4.dp)) { Icon(R.drawable.ic_close, null); Spacer(Modifier.width(6.dp)); Text("Close") } }
    if (sure) AlertDialog({ sure = false }, { TextButton({ out(); m.unpair() }) { Text("Disconnect") } }, dismissButton = { TextButton({ sure = false }) { Text("Cancel") } }, title = { Text("Disconnect this phone?") }, text = { Text("You will need a new code to connect again. Also remove this phone in Juno on the laptop, under Settings.") })
    gone?.let { k -> AlertDialog({ gone = null }, { TextButton({ gone = null; m.key("key_remove", "key" to k.getString("id")) }) { Text("Remove") } }, dismissButton = { TextButton({ gone = null }) { Text("Cancel") } }, title = { Text("Remove this key?") }, text = { Text("Chats with models from ${k.getString("name")} can go on with another model.") }) }
    if (add && d != null) { val l = d.getJSONArray("presets").objects(); var from by remember { mutableStateOf(l.first().getString("id")) }; var key by remember { mutableStateOf("") }; var name by remember { mutableStateOf("") }; var url by remember { mutableStateOf("https://") }
        AlertDialog({ add = false }, { TextButton({ add = false; m.key("key_add", "preset" to from, "key" to key.trim(), "name" to name, "url" to url) { m.keyPick = it } }, enabled = key.isNotBlank()) { Text("Add") } }, dismissButton = { TextButton({ add = false }) { Text("Cancel") } }, title = { Text("Add your API key") }, text = { Column(Modifier.verticalScroll(rememberScrollState())) {
            (l.map { it.getString("id") to it.getString("name") } + ("" to "Another one that works like OpenAI")).forEach { (i, n) -> Row(Modifier.fillMaxWidth().clickable { from = i }, verticalAlignment = Alignment.CenterVertically) { RadioButton(from == i, { from = i }); Text(n) } }
            if (from.isEmpty()) { OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true); OutlinedTextField(url, { url = it }, label = { Text("Address") }, singleLine = true) }
            OutlinedTextField(key, { key = it }, label = { Text("Key") }, singleLine = true, visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Password)); Text("Adding it is free. It is tried by asking for the list of models.", Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodySmall) } }) }
    m.keyPick?.let { r -> val on = remember(r) { mutableStateListOf<String>().apply { r.optJSONArray("had")?.strings()?.let(::addAll) } }; var find by remember { mutableStateOf("") }; val l = remember(r) { r.getJSONArray("models").objects().sortedByDescending { it.getString("id") in on } }
        AlertDialog({ m.keyPick = null }, { TextButton({ m.keyPick = null; m.key("key_models", "key" to r.getString("id"), "models" to JSONArray(on.toList())) }) { Text("Show in Juno") } }, dismissButton = { TextButton({ m.keyPick = null }) { Text("Cancel") } }, title = { Text("Which models?") }, text = { Column { if (l.size > 12) OutlinedTextField(find, { find = it }, placeholder = { Text("Find a model") }, singleLine = true)
            LazyColumn(Modifier.heightIn(max = 340.dp)) { items(l.filter { (it.getString("name") + it.getString("id")).contains(find, true) }, { it.getString("id") }) { x -> val i = x.getString("id"); val tap = { if (i in on) on.remove(i) else on.add(i); Unit }; Row(Modifier.fillMaxWidth().clickable { tap() }, verticalAlignment = Alignment.CenterVertically) { Checkbox(i in on, { tap() }); Text(x.getString("name")) } } } } }) } }
/** Whether questions reach this phone, and what stands in the way. */
@Composable fun Notices() { val c = LocalContext.current; var stay by remember { mutableStateOf(Hub.stay(c)) }; var look by remember { mutableIntStateOf(0) }; val life = androidx.lifecycle.compose.LocalLifecycleOwner.current
    LaunchedEffect(life) { life.lifecycle.currentStateFlow.collect { look++ } }; val nm = c.getSystemService(android.app.NotificationManager::class.java); val go = { a: String -> try { c.startActivity(android.content.Intent(a).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, c.packageName).apply { if (a == android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS) data = android.net.Uri.fromParts("package", c.packageName, null) }) } catch (e: Exception) { } }
    Text("Notifications", Modifier.padding(top = 18.dp).semantics { heading() }, style = big(26, -.02f))
    Toggle("Always listen", "Juno's questions reach this phone at any time, also from chats on the laptop. A quiet notification stays while it listens, and it uses some battery.", stay) { stay = it; Hub.stay(c, it) }
    val muted = remember(look) { !nm.areNotificationsEnabled() || nm.getNotificationChannel("asks")?.importance == 0 }; val flat = remember(look) { Build.VERSION.SDK_INT >= 36 && !nm.canPostPromotedNotifications() }; val sleepy = remember(look) { !c.getSystemService(android.os.PowerManager::class.java).isIgnoringBatteryOptimizations(c.packageName) }
    if (muted) { Text("Notifications are switched off for Juno, so you don't hear its questions.", color = MaterialTheme.colorScheme.error); Button({ go(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS) }) { Text("Switch them on") } }
    else if (flat) { Text("Live updates are switched off for Juno. With them you see what it does at the top of the screen.", color = soft); OutlinedButton({ go("android.settings.APP_NOTIFICATION_PROMOTION_SETTINGS") }) { Text("Switch them on") } }
    if (stay && sleepy && !muted) { Text("If questions come late: open App info, then Battery, and choose Unrestricted.", color = soft, style = MaterialTheme.typography.bodySmall); TextButton({ go(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS) }, contentPadding = PaddingValues(0.dp)) { Text("Open App info") } } }
// The window with the laptop, the connection and how to unpair.
@Composable fun About(m: Model, close: () -> Unit) {
    val route by m.link.route.collectAsState(); var sure by remember { mutableStateOf(false) }
    AlertDialog(close, { TextButton(close) { Text("Close") } }, dismissButton = { TextButton({ if (sure) { close(); m.unpair() } else sure = true }) { Text(if (sure) "Yes, disconnect" else "Disconnect this phone") } }, title = { Text(m.link.store["name"] ?: "Your laptop") },
        text = { Text(if (sure) "You will need a new code to connect again. Also remove this phone in Juno on the laptop." else listOf(m.laptop, route, "Your laptop must be on, awake and online. Chats are kept on the laptop, not on this phone.").filter { it.isNotEmpty() }.joinToString("\n\n")) })
}

// The greeting on an empty page, with ideas to start from.
@OptIn(ExperimentalLayoutApi::class)
@Composable fun Welcome(m: Pane, mod: Modifier) { val turn = remember { Animatable(0f) }; LaunchedEffect(Unit) { turn.animateTo(1f, tween(900, easing = CubicBezierEasing(.16f, .84f, .24f, 1f))) }; val hour = remember { java.time.LocalTime.now().hour }; val ink = MaterialTheme.colorScheme.onSurface
    BoxWithConstraints(mod.clipToBounds()) { val wide = minOf(maxWidth * .95f, maxHeight * .52f); val typing = WindowInsets.isImeVisible
        val star0 = if (Mine.plain) Gold else gold; if (!typing) Canvas(Modifier.align(Alignment.TopEnd).offset(wide * .30f, -wide * .10f).size(wide)) { drawCircle(Brush.radialGradient(listOf(star0.copy(alpha = .28f * turn.value), Color.Transparent), center, size.width * .74f), size.width * .74f) }  // round and still: only the star turns
        if (!typing) Box(Modifier.align(Alignment.TopEnd).offset(wide * .30f, -wide * .10f).graphicsLayer { rotationZ = -70 * (1 - turn.value); alpha = turn.value; scaleX = .5f + turn.value / 2; scaleY = scaleX; compositingStrategy = CompositingStrategy.ModulateAlpha }) { val f = LocalFlight.current; Star(wide, Modifier.graphicsLayer { alpha = if (f.on) 0f else 1f }.onGloballyPositioned { if (!f.on && (turn.value >= 1f || f.from == null)) f.from = it.boundsInRoot() }); Star(wide * .18f, Modifier.offset(wide * .02f, wide * .2f), ink.copy(alpha = .92f)) }
        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().heightIn(max = maxHeight).verticalScroll(rememberScrollState(), reverseScrolling = true).statusBarsPadding().padding(22.dp, 8.dp)) {
            if (!typing) Text(if (m.code) "Build something." else when { hour < 5 -> "Still up?"; hour < 12 -> "Good morning."; hour < 18 -> "Good afternoon."; else -> "Good evening." }, Modifier.widthIn(max = 300.dp).semantics { heading() }, style = big(62, -.045f).copy(lineHeight = 56.sp)); Spacer(Modifier.height(14.dp))
            if (m.code) { Text("OpenCode works on your laptop's real files, with all of its tools.", color = soft)
                Row(Modifier.fillMaxWidth().clickable { m.m.filesOpen = true; m.m.look(m.folder) }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) { Icon(R.drawable.ic_folder, null); Spacer(Modifier.width(12.dp)); Text(shorten(m, m.folder), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.StartEllipsis); Text("Change", color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.labelLarge) }
                CodeChoices(m)
            } else { Text(if (m.secret) "A private chat: no memories, no lessons. It is ${if (m.leave == "delete") "deleted" else "locked"} when you leave it." else if ("online" in m.shut) "This chat stays offline. Everything runs on your own laptop." else "Everything runs on your own laptop. It asks before it changes or controls anything.", color = soft); Spacer(Modifier.height(6.dp))
                listOf("What needs my attention in my mail?", "Search for today's top tech news", "What's on my laptop's screen?", "Show my newest downloads").forEach { Text(it, Modifier.fillMaxWidth().clickable { m.text = it; m.send() }.padding(vertical = 9.dp), style = MaterialTheme.typography.titleMedium) } }
            if (m.trouble.isNotEmpty()) Text(m.trouble, color = MaterialTheme.colorScheme.error); Spacer(Modifier.height(14.dp)); ModeSwitch(m.m) } } }

// A switch with a title and an explanation.
@Composable fun Toggle(name: String, about: String, on: Boolean, set: (Boolean) -> Unit) = Row(Modifier.fillMaxWidth().clickable { set(!on) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
    Column(Modifier.weight(1f).padding(end = 12.dp)) { Text(name); Text(about, style = MaterialTheme.typography.bodySmall, color = soft) }; Switch(on, set)
}
// The choices for a new coding task.
@Composable fun CodeChoices(m: Pane) {
    AskFirst(m, "It shows you every file change and command, and waits for your OK.", "It changes files and runs commands without asking.")
    Toggle("Plan only", "It reads and makes a plan, without editing your files.", m.plan) { m.choose("agent", if (it) "plan" else "build") }
}
// The switch for asking first. Switching it off is confirmed.
@Composable fun AskFirst(m: Pane, on: String, off: String) { var sure by remember { mutableStateOf(false) }
    Toggle("Ask first", if (m.askFirst) on else off, m.askFirst) { if (it) m.choose("ask", true) else sure = true }
    if (sure) AlertDialog({ sure = false }, { TextButton({ sure = false; m.choose("ask", false) }) { Text("Don't ask") } }, dismissButton = { TextButton({ sure = false }) { Text("Keep asking") } }, title = { Text("Let it work without asking?") },
        text = { Text(if (m.code) "For this task, it can change or overwrite any of your files and run commands without showing you first. A web page or file it reads could mislead it. Your OpenCode rules on the laptop still apply, such as asking before rm."
            else "For this chat, it can change your files, run commands and use your screen without showing you first. A web page, file or anything on the screen could mislead it. It still asks for private files and risky commands, and for every step once it has read your mail.") })
}
private val STYLES = listOf(Triple("Creative", 1.3f, "Freer with words. Good for ideas and stories."), Triple("Balanced", -1f, "The model's own setting. Good for most things."), Triple("Precise", .2f, "Sticks to the likeliest words. Good for facts and code."))
// The choice of style: Creative, Balanced, Precise, or an exact temperature.
@Composable fun Styles(m: Pane) = Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) { Text("Style of the answers", style = MaterialTheme.typography.titleMedium)
    if (m.m.models.find { it.id == m.model }?.online?.isNotEmpty() == true) { Text("Online models use their own setting.", color = soft, style = MaterialTheme.typography.bodySmall); return@Column }
    var t by remember(m.temp) { mutableFloatStateOf(m.temp) }; val own = t < 0; val now = STYLES.find { kotlin.math.abs(it.second - t) < .005f || it.second < 0 && t < 0 }
    val show = { if (t < 0) "" else java.math.BigDecimal(Math.round(t * 100)).movePointLeft(2).stripTrailingZeros().toPlainString() }; var typed by remember(m.temp) { mutableStateOf(show()) }; val focus = LocalFocusManager.current
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(9.dp)).padding(4.dp), Arrangement.spacedBy(4.dp)) { STYLES.forEach { s -> val on = s === now
        Box(Modifier.weight(1f).clip(RoundedCornerShape(6.dp)).background(if (on) MaterialTheme.colorScheme.primary else Color.Transparent).selectable(on, role = androidx.compose.ui.semantics.Role.RadioButton) { t = s.second; typed = show(); m.choose("temp", t) }.heightIn(min = 44.dp), Alignment.Center) { Text(s.first, color = if (on) MaterialTheme.colorScheme.onPrimary else soft, style = MaterialTheme.typography.labelLarge, maxLines = 1) } } }
    Text(now?.third ?: "Your own temperature.", style = MaterialTheme.typography.bodySmall, color = soft)
    val keep = rememberUpdatedState { val v = typed.replace(',', '.').toFloatOrNull(); if (typed.isBlank()) t = -1f else if (v != null) t = Math.round(v.coerceIn(0f, 2f) * 100) / 100f; typed = show(); if (kotlin.math.abs(t - m.temp) > .004f) m.choose("temp", t) }
    DisposableEffect(Unit) { onDispose { keep.value() } }  // typed, and the sheet pulled down
    Row(verticalAlignment = Alignment.CenterVertically) { Text("Temperature"); Slider(if (own) 1f else t, { t = Math.round(it * 10) / 10f; typed = show() }, Modifier.weight(1f).padding(horizontal = 12.dp).semantics { contentDescription = "Temperature" }, valueRange = 0f..2f, steps = 19, onValueChangeFinished = { m.choose("temp", t) })
        var had by remember { mutableStateOf(false) }; val at = remember { androidx.compose.foundation.relocation.BringIntoViewRequester() }; val ime = WindowInsets.isImeVisible
        LaunchedEffect(had, ime) { if (had && ime) { kotlinx.coroutines.delay(350); at.bringIntoView() } }  // stays in view above the keyboard
        OutlinedTextField(typed, { x -> typed = x.filter { it.isDigit() || it in ".," }.take(4) }, Modifier.width(84.dp).bringIntoViewRequester(at).semantics { contentDescription = "Exact temperature, from 0 to 2" }.onFocusChanged { if (had && !it.isFocused) keep.value(); had = it.isFocused }, placeholder = { Text("Own") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done), keyboardActions = KeyboardActions { focus.clearFocus() }) }
}
// The sheet with the models and settings of the chat.
@Composable fun Options(m: Pane, privacy: () -> Unit, close: () -> Unit) = Column(Modifier.imePadding().padding(20.dp, 0.dp, 20.dp, 32.dp).verticalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
    Text("Model", style = MaterialTheme.typography.titleMedium)
    m.m.models.filter { !m.code || it.online.isEmpty() }.forEach { x -> Row(Modifier.fillMaxWidth().clickable { m.choose("model", x.id); close() }, verticalAlignment = Alignment.CenterVertically) { RadioButton(x.id == m.model && !m.online, { m.choose("model", x.id); close() }); Column { Text(x.name); if (x.online.isNotEmpty()) Text("${x.online}. Online, costs money on your key", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) else if (!x.photos) Text("Can't see photos", style = MaterialTheme.typography.bodySmall, color = soft) } } }
    Text("Changing models takes a minute or more, because the laptop has to load the other one.", style = MaterialTheme.typography.bodySmall, color = soft); if (!m.code) TextButton({ close(); m.m.keysOpen = true; m.m.key(null) }, contentPadding = PaddingValues(0.dp)) { Text("Add your own API key") }; HorizontalDivider(Modifier.padding(vertical = 4.dp))
    if (m.code) { CodeChoices(m); Meter(m) } else {
        Styles(m); Toggle("Think first", "Slower, but better at hard questions.", m.deep) { m.choose("deep", it) }
        Toggle("Read answers aloud", "With your phone's own voice.", m.m.voice.aloud) { m.m.voice.choose("aloud", it) }
        Toggle("Send when I stop talking", "Otherwise you can check the text first.", m.m.voice.handsFree) { m.m.voice.choose("handsFree", it) }
        Meter(m)
        AskFirst(m, "It asks before each change and command, and before using the screen.", "In this chat it changes files, runs commands and uses the screen without asking. It still asks for risky things, like deleting.")
        Row(Modifier.fillMaxWidth().clickable { close(); privacy() }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text("Privacy, and what Juno can reach"); Text("Private chat, online, files, desktop and mail.", style = MaterialTheme.typography.bodySmall, color = soft) }; Icon(R.drawable.ic_right, null) }
    }
}

// The conversation: scrolls along, and shows the animation, the questions and any trouble at the end.
@Composable fun Talk(m: Pane, mod: Modifier) { val list = rememberLazyListState(); var stick by remember(m.id) { mutableStateOf(true) }; var news by remember(m.id) { mutableStateOf(false) }; val dragged by list.interactionSource.collectIsDraggedAsState(); val scope = rememberCoroutineScope(); val close = with(androidx.compose.ui.platform.LocalDensity.current) { 120.dp.toPx() }
    val blocks = blocks(m.bits.toList(), m.working && m.asks.isEmpty() && m.forms.isEmpty()); val lastUser = m.bits.indexOfLast { it.kind == "user" }; val used = m.bits.drop(lastUser + 1).any { it.kind == "tool" }; val total = { list.layoutInfo.totalItemsCount }
    LaunchedEffect(dragged) { if (dragged) stick = false }
    val near = { list.layoutInfo.let { i -> i.visibleItemsInfo.lastOrNull()?.let { it.index >= i.totalItemsCount - 2 && it.offset + it.size - i.viewportEndOffset < close } == true } }  // almost at the end counts as the end: while text grows, nobody hits it exactly
    LaunchedEffect(m.id) { snapshotFlow { !dragged && (!list.isScrollInProgress || list.lastScrolledForward) && near() }.collect { if (it) { stick = true; news = false } } }
    LaunchedEffect(lastUser, m.sentAt) { stick = true; news = false }; LaunchedEffect(blocks.size, m.asks.size, m.forms.size) { if (!stick) news = true }
    LaunchedEffect(stick, m.id) { if (!stick) return@LaunchedEffect; var first = true  // glides along with the text, unless you scrolled up to read
        while (true) { withFrameNanos { }; if (!list.canScrollForward) { if (total() > 0) first = false; snapshotFlow { list.canScrollForward }.first { it }; continue }
            val i = list.layoutInfo; val end = i.visibleItemsInfo.lastOrNull(); if (first || end == null || end.index < i.totalItemsCount - 2) { list.scrollToItem(maxOf(0, i.totalItemsCount - 1), 100_000); continue }
            val left = if (end.index == i.totalItemsCount - 1) (end.offset + end.size + i.afterContentPadding - i.viewportEndOffset).toFloat() else 600f; list.scrollBy(maxOf(1.5f, left * .2f)) } }
    Box(mod) { LazyColumn(Modifier.fillMaxSize(), list, PaddingValues(22.dp, 4.dp, 22.dp, 20.dp)) {
        if (m.loading) item(key = "load") { Now("Opening") }
        items(blocks, { it.key }) { b -> val last = b === blocks.last(); val live = m.working && last; val x = m.bits.getOrNull(b.at[0]) ?: return@items
            Column(Modifier.fillMaxWidth().animateItem(fadeInSpec = tween(300), placementSpec = null, fadeOutSpec = null).padding(bottom = 14.dp)) { when {
                b.steps -> { if (!packing(x) || b.at.size > 1) Steps(m, b, live && !packing(m.bits.lastOrNull())) }; x.kind == "user" -> Asked(m, x, b.at[0] == 0)
                x.kind == "text" -> { Answer(x.text, live); if (!live) Under(m, x, last && !m.working && !used) }
                x.kind == "tool" -> if (x.made) Picture(m, x) else Column { x.files.forEach { FileCard(m.m, it, m) } }
                x.kind == "plan" -> TaskCard(x, m.working && b.at[0] > start(m)); x.kind == "draft" -> x.draft?.let { DraftCard(m, it) }; x.kind == "card" -> x.card?.let { CardView(m, it) }; x.kind == "bill" -> x.bill?.let { b -> Slab { Column(Modifier.padding(18.dp)) { Bill(b) } } }
                else -> Text(x.text, color = if (x.text.startsWith("Stopped") || x.text.startsWith("Summed up")) soft else MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) } } }
        if (m.asks.isNotEmpty() || m.forms.isNotEmpty()) item(key = "asking") { Column(Modifier.animateItem()) { Doing(m.asks.firstOrNull()?.title ?: m.forms.firstOrNull()?.optString("title").orEmpty().ifEmpty { "Your answer is needed" }, "ask", "", false) { } } }
        items(m.asks, { it.id }) { Column(Modifier.animateItem().padding(bottom = 12.dp)) { AskCard(m, it) } }
        items(m.forms, { it.getString("id") }) { Column(Modifier.animateItem().padding(bottom = 12.dp)) { FormCard(m, it) } }
        if (m.working && m.asks.isEmpty() && m.forms.isEmpty()) item(key = "now") { val x = m.bits.lastOrNull(); if (packing(x)) Compacting(x!!.part) else { val run = x?.kind == "tool" && x.state == "run"; val last = if (run) null else m.bits.takeLast(12).lastOrNull { it.kind == "user" || it.kind == "tool" && it.detail.isNotEmpty() }
            Doing(if (run) x!!.title.trimEnd('…') else if (x?.kind == "text") "Writing" else "Thinking", if (run) x!!.scene else if (x?.kind == "text") "write" else "", if (run) x!!.live.ifEmpty { x.detail } else last?.detail ?: "", m.m.see, if (run) x!!.part else 0f) { m.m.see = it } } }
        if (m.done && !m.working) item(key = "done") { Column(Modifier.animateItem()) { Doing("Done", "done", "", false) { } } }
        if (m.canRetry && !m.working) item(key = "retry") { Button({ m.retry() }, enabled = !m.sending) { Icon(R.drawable.ic_refresh, null); Spacer(Modifier.width(8.dp)); Text(if (m.more) "Continue" else "Try again") } }
        if (m.trouble.isNotEmpty()) item(key = "trouble") { Text(m.trouble, color = MaterialTheme.colorScheme.error) }
        item(key = "end") { Spacer(Modifier.height(1.dp)) } }
        val far by remember { derivedStateOf { list.canScrollForward } }
        AnimatedVisibility(far && !stick, Modifier.align(Alignment.BottomEnd).padding(16.dp), enter = fadeIn() + scaleIn(spring(.6f, 500f), .6f) + slideInVertically { it / 2 }, exit = fadeOut() + scaleOut(targetScale = .7f)) {
            Box { FilledIconButton({ news = false; scope.launch { stick = true } }, Modifier.size(48.dp), colors = IconButtonDefaults.filledIconButtonColors(MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.colorScheme.onSurface)) { Icon(R.drawable.ic_down, if (news) "To the newest message. There is something new" else "To the newest message") }
                if (news) Box(Modifier.align(Alignment.TopEnd).size(12.dp).background(gold, CircleShape)) } } } }
// Whether this entry is the chat being compacted.
private fun packing(x: Bit?) = x?.kind == "tool" && x.state == "run" && (x.title.startsWith("Compacting the chat") || x.title.startsWith("Summing up the earlier"))
/** What is drawn as one: everything it did between two answers folds into a single line. */
class Block(val key: String, val steps: Boolean, val at: List<Int>)
/** Puts the steps between two answers together. shown: the step that runs now is told next to the star, so it is not listed as well. */
fun blocks(l: List<Bit>, shown: Boolean = false): List<Block> { val o = ArrayList<Block>(); l.forEachIndexed { i, b -> if (shown && i == l.lastIndex && b.kind == "tool" && b.state == "run") return@forEachIndexed; val s = b.kind == "think" || b.kind == "tool" && !b.made && b.files.isEmpty(); val p = o.lastOrNull(); if (s && p?.steps == true) o[o.lastIndex] = Block(p.key, true, p.at + i) else o += Block((if (s) "s" else "i") + i, s, listOf(i)) }; return o }
/** What you wrote, on the right. Hold it to copy or change it. */
@Composable fun Asked(m: Pane, b: Bit, first: Boolean) { var menu by remember { mutableStateOf(false) }; var edit by remember { mutableStateOf<String?>(null) }; val c = LocalContext.current; val h = LocalHapticFeedback.current
    Column(Modifier.fillMaxWidth().padding(start = 44.dp, top = if (first) 4.dp else 16.dp), horizontalAlignment = Alignment.End) { b.files.forEach { FileCard(m.m, it, m) }; if (b.shot.isNotEmpty()) Box(Modifier.heightIn(max = 240.dp).padding(bottom = 10.dp)) { Shot(m, b.shot, "Your photo", 220.dp) }
        if (b.text.isNotBlank() || b.shot.isEmpty() && b.files.isEmpty()) Box { Text((if (b.photo && b.shot.isEmpty()) "[Photo] " else "") + b.text, Modifier.clip(RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp)).background(MaterialTheme.colorScheme.primaryContainer).combinedClickable(onLongClickLabel = "Copy or change", onLongClick = { h.performHapticFeedback(HapticFeedbackType.LongPress); menu = true }) { }.padding(15.dp, 9.dp), color = MaterialTheme.colorScheme.onPrimaryContainer, style = MaterialTheme.typography.bodyLarge)
            DropdownMenu(menu, { menu = false }) { DropdownMenuItem({ Text("Copy") }, { menu = false; copy(c, b.text) }, leadingIcon = { Icon(R.drawable.ic_copy, null) }); if (m.m.edits && !m.code && b.at >= 0 && !m.working) DropdownMenuItem({ Text("Edit and send again") }, { menu = false; edit = b.text }, leadingIcon = { Icon(R.drawable.ic_edit, null) }) } }
        if (b.state == "wait") Text("Read as soon as the current step ends", Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodySmall, color = soft) }
    edit?.let { t -> AlertDialog({ edit = null }, { TextButton({ edit = null; m.edit(b, t.trim()) }, enabled = t.isNotBlank()) { Text("Send") } }, dismissButton = { TextButton({ edit = null }) { Text("Cancel") } }, title = { Text("Edit your message") }, text = { Column { OutlinedTextField(t, { edit = it }, Modifier.fillMaxWidth(), maxLines = 8); Text("Everything after this message is removed, and it is answered anew. Things it already did on your laptop stay done.", Modifier.padding(top = 10.dp), style = MaterialTheme.typography.bodySmall) } }) } }
/** Under an answer: copy, share, read aloud, and answer again when nothing was done on the laptop for it. */
@Composable fun Under(m: Pane, b: Bit, again: Boolean) { val c = LocalContext.current; val v = m.m.voice; val h = LocalHapticFeedback.current; var done by remember { mutableStateOf(false) }; LaunchedEffect(done) { if (done) { kotlinx.coroutines.delay(1500); done = false } }
    Row(Modifier.offset(x = (-12).dp)) { CompositionLocalProvider(LocalContentColor provides soft) {
        IconButton({ copy(c, b.text); done = true; h.performHapticFeedback(HapticFeedbackType.TextHandleMove) }) { AnimatedContent(done, label = "copied") { Icon(if (it) R.drawable.ic_check else R.drawable.ic_copy, if (it) "Copied" else "Copy") } }
        IconButton({ if (v.speaking) v.hush() else v.say(b.text) }) { Icon(if (v.speaking) R.drawable.ic_stop else R.drawable.ic_speak, if (v.speaking) "Stop reading" else "Read aloud") }
        IconButton({ c.startActivity(android.content.Intent.createChooser(android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT, b.text), null)) }) { Icon(R.drawable.ic_share, "Share") }
        if (again && m.m.edits && !m.code) IconButton({ m.edit(null, null) }) { Icon(R.drawable.ic_refresh, "Answer again") } } } }
/** What it did, folded into one line. While it works, that line is the current step, with the newest picture of the screen under it. */
@Composable fun Steps(m: Pane, b: Block, live: Boolean) { var open by rememberSaveable(b.key) { mutableStateOf(false) }; val l = b.at.mapNotNull { m.bits.getOrNull(it) }; val did = l.filter { it.kind == "tool" && !packing(it) }; val bad = did.count { it.state == "error" }; val newest = did.lastOrNull(); val turn by animateFloatAsState(if (open) 90f else 0f, label = "arrow")
    Column(Modifier.animateContentSize(spring(1f, 700f))) { Row(Modifier.fillMaxWidth().clickable(onClickLabel = if (open) "Hide" else "Show") { open = !open }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.offset(x = (-3).dp).size(20.dp).graphicsLayer(rotationZ = turn)) { Icon(R.drawable.ic_right, null) }; Spacer(Modifier.width(4.dp))
            Text(if (did.isNotEmpty()) "${did.size} ${if (did.size == 1) "step" else "steps"}" + (if (bad > 0) ", $bad didn't work" else "") + (if (live) " so far" else "") else if (live) "Thinking" else "Its thoughts", maxLines = if (open) 6 else 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge, color = soft) }
        if (open) { val line = MaterialTheme.colorScheme.outlineVariant; Column(Modifier.padding(start = 6.dp).drawBehind { drawRect(line, size = androidx.compose.ui.geometry.Size(2.dp.toPx(), size.height)) }.padding(start = 16.dp, top = 2.dp, bottom = 2.dp), Arrangement.spacedBy(10.dp)) { l.forEachIndexed { i, x -> key(b.at[i]) { if (x.kind == "think") Text(x.text.trim(), style = MaterialTheme.typography.bodyMedium, color = soft) else Tool(m, x) } } } }
        else if (live && newest != null && newest.shot.isNotEmpty()) Shot(m, newest.shot) } }

// One step, which opens to show its result.
@Composable fun Tool(m: Pane, b: Bit) { var open by rememberSaveable { mutableStateOf(false) }; val more = b.detail.isNotEmpty() || b.shot.isNotEmpty()
    Column(Modifier.fillMaxWidth().clickable(more, onClickLabel = if (open) "Hide" else "Show") { open = !open }.animateContentSize()) { Text(b.title, Modifier.heightIn(min = 24.dp), maxLines = if (open) 12 else 2, overflow = TextOverflow.Ellipsis, style = if (b.title.startsWith("$ ")) mono else MaterialTheme.typography.bodyMedium, color = if (b.state == "error") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
        if (open) { if (b.shot.isNotEmpty()) Shot(m, b.shot) else Mono(b.detail) } } }
/** A file on the laptop, to save, open or share from here. */
@Composable fun FileCard(all: Model, d: Doc, m: Pane?) { val c = LocalContext.current; val wrong: (String) -> Unit = { if (m != null) m.trouble = it else all.filesNote = it }
    Surface(Modifier.fillMaxWidth().padding(bottom = 6.dp), RoundedCornerShape(7.dp), MaterialTheme.colorScheme.surfaceContainerHigh) { Column(Modifier.padding(14.dp, 10.dp, 8.dp, 2.dp)) {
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
// A picture of the chat. Tries again by itself when the laptop is back, and opens large.
@Composable fun Shot(m: Pane, id: String, what: String = "Your laptop's screen", tall: Dp = 440.dp, tap: (() -> Unit)? = null) { var im by remember(id) { mutableStateOf<ImageBitmap?>(null) }; var big by remember { mutableStateOf(false) }; var lost by remember(id) { mutableStateOf(false) }; var again by remember(id) { mutableIntStateOf(0) }
    LaunchedEffect(id, again, if (im == null) m.m.online else 0) { if (im == null || again > 0) { lost = false; m.shot(id, again > 0)?.asImageBitmap()?.let { im = it }; lost = im == null } }  // tries again by itself when the laptop is reached again
    val i = im; if (i == null) Box(Modifier.padding(top = 8.dp).fillMaxWidth().aspectRatio(1.6f).background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(8.dp)), Alignment.Center) { if (lost) Column(horizontalAlignment = Alignment.CenterHorizontally) { Text("The picture could not be loaded.", color = soft); Spacer(Modifier.height(6.dp)); FilledTonalButton({ again++ }) { Icon(R.drawable.ic_refresh, null); Spacer(Modifier.width(8.dp)); Text("Reload") } } else CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp) }
    else Image(i, if (tap != null) what else "$what. Tap to enlarge", Modifier.padding(top = 8.dp).heightIn(max = tall).aspectRatio(i.width.toFloat() / i.height).clip(RoundedCornerShape(6.dp)).clickable { if (tap != null) tap() else big = true }, contentScale = ContentScale.FillWidth)
    if (big && i != null) Dialog({ big = false }, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) { var zoom by remember { mutableStateOf(1f) }; var at by remember { mutableStateOf(Offset.Zero) }
        Box(Modifier.fillMaxSize().background(Color.Black).pointerInput(Unit) { detectTransformGestures { _, pan, z, _ -> zoom = (zoom * z).coerceIn(1f, 6f); val x = size.width * (zoom - 1) / 2; val y = size.height * (zoom - 1) / 2; at = Offset((at.x + pan.x).coerceIn(-x, x), (at.y + pan.y).coerceIn(-y, y)) } }, Alignment.Center) {
            Image(i, what, Modifier.fillMaxWidth().graphicsLayer(zoom, zoom, translationX = at.x, translationY = at.y), contentScale = ContentScale.FillWidth)
            Row(Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(bottom = 16.dp), Arrangement.spacedBy(20.dp)) { val look = IconButtonDefaults.iconButtonColors(containerColor = Color.Black.copy(alpha = .6f), contentColor = Color.White)
                IconButton({ again++ }, Modifier.size(56.dp), colors = look) { Icon(R.drawable.ic_refresh, "Reload") }; IconButton({ big = false }, Modifier.size(56.dp), colors = look) { Icon(R.drawable.ic_close, "Close") } } } } }
/** A card the model asked for. Every kind is drawn from the same few texts. A tap on an option sends it as your next message. */
@Composable fun CardView(m: Pane, c: JSONObject) { val kind = c.getString("kind"); val l = c.getJSONArray("items").objects(); var open by remember { mutableStateOf<String?>(null) }; val line = MaterialTheme.colorScheme.outlineVariant; val top = l.maxOf { kotlin.math.abs(it.optDouble("n", 0.0)) }.coerceAtLeast(1e-9); val small = MaterialTheme.typography.bodySmall; val h = LocalHapticFeedback.current; val accent = gold
    var grown by remember { mutableStateOf(false) }; LaunchedEffect(Unit) { grown = true }; val grow by animateFloatAsState(if (grown) 1f else 0f, tween(700, easing = FastOutSlowInEasing), label = "bars")
    val page = @Composable { x: JSONObject -> if (x.optString("link").isNotEmpty()) Text("Open page", Modifier.clickable { open = x.getString("link") }.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.secondary, style = small) }
    Slab { Column(Modifier.padding(18.dp)) { Text(c.getString("title"), Modifier.padding(bottom = 8.dp).semantics { heading() }, style = big(26, -.02f))
        l.forEachIndexed { i, x -> val t = x.getString("title"); val d = x.optString("detail"); val v = x.optString("value"); when (kind) {
            "options" -> Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable(!m.sending, onClickLabel = "Pick") { h.performHapticFeedback(HapticFeedbackType.LongPress); m.text = "I'd like this one: $t"; m.send() }.padding(vertical = 10.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text(t, style = MaterialTheme.typography.titleSmall); if (d.isNotEmpty()) Text(d, color = soft, style = small); page(x) }; if (v.isNotEmpty()) Text(v, style = big(23, -.02f)); androidx.compose.material3.Icon(painterResource(R.drawable.ic_right), null, tint = accent) }
            "plan" -> Row(Modifier.height(IntrinsicSize.Min)) { Box(Modifier.width(22.dp).fillMaxHeight().drawBehind { val cx = 5.dp.toPx(); if (i < l.lastIndex) drawLine(line, androidx.compose.ui.geometry.Offset(cx, 12.dp.toPx()), androidx.compose.ui.geometry.Offset(cx, size.height + 12.dp.toPx()), 2.dp.toPx()); drawCircle(accent, cx, androidx.compose.ui.geometry.Offset(cx, 12.dp.toPx())) }); Column(Modifier.padding(bottom = 14.dp)) { Row { Text(t, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall); if (v.isNotEmpty()) Text(v, color = soft, style = MaterialTheme.typography.bodyMedium) }; if (d.isNotEmpty()) Text(d, style = MaterialTheme.typography.bodyMedium); page(x) } }
            "checklist" -> Row(Modifier.padding(vertical = 6.dp).semantics(true) { stateDescription = if (x.optBoolean("done")) "Done" else "To do" }, Arrangement.spacedBy(12.dp)) { val done = x.optBoolean("done"); Box(Modifier.size(20.dp).then(if (done) Modifier.background(MaterialTheme.colorScheme.primary, RoundedCornerShape(5.dp)) else Modifier.border(2.dp, soft, RoundedCornerShape(5.dp))), Alignment.Center) { if (done) androidx.compose.material3.Icon(painterResource(R.drawable.ic_check), null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onPrimary) }; Column { Text(t, color = if (done) soft else Color.Unspecified); if (d.isNotEmpty()) Text(d, color = soft, style = small) } }
            "chart" -> Column(Modifier.padding(vertical = 5.dp)) { Row { Text(t, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium); Text(v, style = MaterialTheme.typography.titleSmall) }; Box(Modifier.padding(top = 4.dp).fillMaxWidth().height(9.dp).background(MaterialTheme.colorScheme.surfaceContainer, CircleShape)) { Box(Modifier.fillMaxWidth((kotlin.math.abs(x.optDouble("n", 0.0)) / top).toFloat().coerceIn(.01f, 1f) * grow).fillMaxHeight().background(MaterialTheme.colorScheme.primary, CircleShape)) }; if (d.isNotEmpty()) Text(d, color = soft, style = small) }
            else -> { if (i > 0) HorizontalDivider(); Row(Modifier.padding(vertical = 7.dp), Arrangement.spacedBy(16.dp)) { val facts = kind == "facts"; Column(Modifier.weight(1f)) { Text(t, color = if (facts) soft else Color.Unspecified, style = MaterialTheme.typography.bodyMedium); if (!facts && d.isNotEmpty()) Text(d, color = soft, style = small) }; Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) { Text(v.ifEmpty { if (facts) d else "" }, textAlign = androidx.compose.ui.text.style.TextAlign.End, style = MaterialTheme.typography.bodyMedium); if (facts && v.isNotEmpty() && d.isNotEmpty()) Text(d, color = soft, textAlign = androidx.compose.ui.text.style.TextAlign.End, style = small); page(x) } } } } }
        if (c.optString("total").isNotEmpty()) { HorizontalDivider(thickness = 2.dp, color = MaterialTheme.colorScheme.onSurface); Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.Bottom) { Text("Total", Modifier.weight(1f).padding(bottom = 5.dp)); Text(c.getString("total"), style = big(34, -.03f)) } }
        if (c.optString("note").isNotEmpty()) Text(c.getString("note"), Modifier.padding(top = 8.dp), color = soft, style = small) } }
    open?.let { u -> LinkDialog(u) { open = null } } }
/** What a page wants to be paid for, as Juno read it. */
@Composable fun Bill(b: JSONObject) = Column(Modifier.fillMaxWidth().padding(bottom = 6.dp), Arrangement.spacedBy(5.dp)) { val row = @Composable { a: String, t: String, bad: Boolean -> Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp)) { Text(a, color = soft, style = MaterialTheme.typography.bodyMedium); Text(t, Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.End, color = if (bad) MaterialTheme.colorScheme.error else Color.Unspecified, style = MaterialTheme.typography.bodyMedium) } }
    Text(b.optString("item").ifEmpty { "Checkout" }, style = MaterialTheme.typography.titleMedium); if (b.optString("seller").isNotEmpty()) Text(b.optString("seller"), color = soft, style = MaterialTheme.typography.bodySmall)
    Row(verticalAlignment = Alignment.Bottom) { Text("Total", Modifier.weight(1f).padding(bottom = 5.dp), color = soft); Text(b.optString("total").ifEmpty { "Not shown" }, style = big(36, -.03f)) }; HorizontalDivider(thickness = 2.dp, color = MaterialTheme.colorScheme.onSurface)
    b.optJSONArray("rows")?.let { l -> for (i in 0 until l.length()) l.getJSONArray(i).let { row(it.getString(0), it.getString(1), false) } }; if (b.optString("pay").isNotEmpty()) row("Paid with", b.optString("pay"), false)
    b.optString("refund").let { if (it.isNotEmpty()) row("Refund", it, Regex("non.?refund|no refund|not refund", RegexOption.IGNORE_CASE).containsMatchIn(it)) }
    Text("Read from the page by Juno. Check it there before you pay.", color = soft, style = MaterialTheme.typography.bodySmall) }
/** Something that waits for you. */
@Composable fun Slab(content: @Composable () -> Unit) = Surface(Modifier.fillMaxWidth(), RoundedCornerShape(8.dp), MaterialTheme.colorScheme.surfaceContainerHigh) { Column { Box(Modifier.fillMaxWidth().height(4.dp).background(gold)); content() } }
@Composable fun Mono(t: String) = SelectionContainer { Text(diff(t), Modifier.padding(top = 8.dp).horizontalScroll(rememberScrollState()), style = mono, softWrap = false) }
// Changes to a file, with colours for what was added and taken out.
@Composable fun diff(t: String): AnnotatedString { val dark = MaterialTheme.colorScheme.background.luminance() < .4f; val add = if (dark) Color(0xFF7EE787) else Color(0xFF116329); val cut = if (dark) Color(0xFFFFA198) else Color(0xFFA40E26)
    if ("\n@@ " !in "\n$t") return AnnotatedString(t.trimEnd())
    return buildAnnotatedString { t.lines().filter { !it.startsWith("=====") && !it.startsWith("Index: ") && !it.startsWith("--- ") && !it.startsWith("+++ ") && !it.startsWith("\\ No newline") }.forEach { l -> withStyle(SpanStyle(color = if (l.startsWith("+")) add else if (l.startsWith("-")) cut else Color.Unspecified)) { append(l + "\n") } } } }


// The card with a question that needs an OK.
@Composable fun AskCard(m: Pane, a: Ask) = Slab { Column(Modifier.padding(18.dp, 18.dp, 18.dp, 14.dp), Arrangement.spacedBy(8.dp)) {
    if (a.bill.isNotEmpty()) Bill(remember(a.bill) { JSONObject(a.bill) })
    Text(a.title + "?", style = big(26, -.02f)); SelectionContainer { Text(a.what, style = if (a.what.startsWith("$ ")) mono else MaterialTheme.typography.titleMedium) }
    if (a.detail.isNotEmpty()) { if ("\n@@ " !in "\n" + a.detail && !m.code) Text(a.detail, color = soft, style = MaterialTheme.typography.bodyMedium) else Box(Modifier.heightIn(max = 280.dp).verticalScroll(rememberScrollState())) { Mono(a.detail) } }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Button({ if (a.proof) m.prove(a) else m.decide(a, "once") }, enabled = !m.deciding) { Text(a.yes) }; if (a.more.isNotEmpty()) FilledTonalButton({ m.decide(a, "full") }, enabled = !m.deciding) { Text(a.more) } else OutlinedButton({ m.decide(a, "reject") }, enabled = !m.deciding) { Text(a.no) } }
    if (a.more.isNotEmpty()) TextButton({ m.decide(a, "reject") }, enabled = !m.deciding) { Text(a.no) }
    var sure by remember { mutableStateOf(false) }
    if (a.all) TextButton({ if (sure) m.decide(a, "all") else sure = true }, enabled = !m.deciding, contentPadding = PaddingValues(0.dp)) { Text(if (sure) "Yes, stop asking for this whole ${if (m.code) "task" else "chat"}" else "Allow everything in this ${if (m.code) "task" else "chat"}") }
} }

// The card with a form from OpenCode.
@Composable fun FormCard(m: Pane, f: JSONObject) { val a = remember(f.getString("id")) { mutableStateMapOf<String, Any>() }; val fields = f.getJSONArray("fields").objects().filter { !it.optBoolean("hidden") }
    LaunchedEffect(f.getString("id")) { fields.forEach { x -> x.opt("default")?.takeIf { it != JSONObject.NULL }?.let { d -> a[x.getString("key")] = if (d is JSONArray) d.strings().toSet() else d } } }
    Slab { Column(Modifier.padding(18.dp), Arrangement.spacedBy(10.dp)) {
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

// The card with a reply to check, change and send.
@Composable fun DraftCard(m: Pane, d: JSONObject) { val sent = d.getBoolean("sent"); var t by remember(d.getString("id"), sent) { mutableStateOf(d.getString("text")) }; var sure by remember { mutableStateOf(false) }; var mine by remember { mutableStateOf(false) }; LaunchedEffect(m.deciding) { if (!m.deciding) mine = false }; val to = d.getString("to"); val from = d.getString("sender"); val focus = LocalFocusManager.current
    Slab { Column(Modifier.padding(18.dp), Arrangement.spacedBy(8.dp)) {
        Text(if (sent) "Reply sent" else "Reply to check", style = big(26, -.02f)); Text("To: $to\nFrom: ${d.getString("account")}\nSubject: ${d.getString("subject")}", style = MaterialTheme.typography.bodySmall)
        if (to != from) Text("Careful: this goes to $to, not to the sender, $from.", color = MaterialTheme.colorScheme.error)
        OutlinedTextField(t, { t = it }, Modifier.fillMaxWidth(), readOnly = sent || m.deciding)
        if (!sent && !mine) Button({ focus.clearFocus(); sure = true }, enabled = t.isNotBlank() && !m.deciding) { Text("Send") }
        Mailing(mine, sent || m.mailed, to)
    } }
    if (sure) AlertDialog({ sure = false }, { TextButton({ sure = false; if (!m.deciding) { m.sendDraft(d, t.trim()); mine = true } }) { Text("Send") } }, dismissButton = { TextButton({ sure = false }) { Text("Cancel") } }, title = { Text("Send this reply?") }, text = { Text("To $to, from ${d.getString("account")}." + if (to != from) "\n\nThis is not the sender's address." else "") }) }

// The message box, with the microphone and the one round button for sending or stopping.
@Composable fun Composer(m: Pane) { val focus = LocalFocusManager.current; val tell = rememberLauncherForActivityResult(RequestPermission()) { }
    val go = { focus.clearFocus(); if (Build.VERSION.SDK_INT >= 33) tell.launch(Manifest.permission.POST_NOTIFICATIONS); meant(m)?.let { m.text = it; m.send() } }; val draw = m.shape.isNotEmpty(); val v = m.m.voice; val ask = rememberLauncherForActivityResult(RequestPermission()) { if (it) v.listen(m) else v.note = "Allow the microphone to talk instead of typing." }
    val type = remember { androidx.compose.ui.focus.FocusRequester() }; val board = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    if (!m.code) LaunchedEffect(m.m.wish) { val w = m.m.wish; if (w == "ask" || w == "picture" || w == "talk") { kotlinx.coroutines.delay(300); if (w == "talk") { if (!v.hearing) ask.launch(Manifest.permission.RECORD_AUDIO) } else { try { type.requestFocus(); board?.show() } catch (e: IllegalStateException) { } }; m.m.wish = "" } }
    Column(Modifier.padding(12.dp, 4.dp, 12.dp, 4.dp)) {
        if (v.note.isNotEmpty()) Text(v.note, Modifier.padding(8.dp, 4.dp).clickable { v.note = "" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        androidx.compose.animation.AnimatedVisibility(v.hearing) { Little("hear", "Say it. It stops by itself when you do.", v.loud.coerceAtLeast(.02f)) }
        if (v.speaking) InputChip(true, { v.hush() }, { Text("Reading aloud") }, trailingIcon = { Icon(R.drawable.ic_close, "Stop reading") })
        m.docs.toList().forEach { d -> InputChip(true, { if (!m.sending) m.docs.remove(d) }, { Text(if (m.progress.startsWith("Sending ${d.name}")) m.progress else d.name, maxLines = 1, overflow = TextOverflow.MiddleEllipsis) }, trailingIcon = { Icon(R.drawable.ic_close, "Remove ${d.name}") }, leadingIcon = { Icon(R.drawable.ic_file, null) }) }
        if (m.photo != null) InputChip(true, { if (!m.sending) m.photo = null }, { Text(m.progress.ifEmpty { m.photoInfo }) }, trailingIcon = { Icon(R.drawable.ic_close, "Remove photo") })
        if (draw) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
                (if (m.shape.startsWith("video")) listOf("video" to "Quick, 2 min", "video-full" to "Full, 16 min") else listOf("square" to "Square", "wide" to "Wide", "tall" to "Tall").filter { m.photo == null } + ("edit" to if (m.photo != null) "Change this photo" else "Change last")).forEach { (k, n) -> FilterChip(m.shape == k, { m.shape = k }, { Text(n) }) } }
            IconButton({ m.shape = "" }) { Icon(R.drawable.ic_close, "Leave this mode") } }
        Slash(m) { m.optionsOpen = true }; Filling(m)
        val busy by animateColorAsState(if (m.working) gold else Color.Transparent, tween(400), label = "busy"); val can = m.text.isNotBlank() || m.photo != null || m.docs.isNotEmpty(); val h = LocalHapticFeedback.current
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh).drawWithContent { drawContent(); drawRect(busy, androidx.compose.ui.geometry.Offset(0f, size.height - 3.dp.toPx()), androidx.compose.ui.geometry.Size(size.width, 3.dp.toPx())) }.padding(end = 6.dp), verticalAlignment = Alignment.Bottom) {
            TextField(m.text, { m.text = it }, Modifier.weight(1f).focusRequester(type), placeholder = { Text(if (v.hearing) "Listening" else if (m.shape == "edit") "What should change?" else if (m.shape.startsWith("video")) "Describe the video" else if (draw) "Describe the picture" else if (m.working) "Steer it while it works" else if (m.code) "Describe the task" else "Ask anything") }, maxLines = 6, textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp),
                colors = TextFieldDefaults.colors(focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent, disabledContainerColor = Color.Transparent, focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent))
            // the microphone is always there: what is said comes after the text. Then one round button for the next thing to do: send or stop
            Box(Modifier.padding(bottom = 4.dp), Alignment.Center) { if (v.hearing) Box(Modifier.size((40 + 16 * v.loud).dp).background(gold.copy(alpha = .3f), CircleShape))
                IconButton({ focus.clearFocus(); if (v.hearing) v.listen(m) else ask.launch(Manifest.permission.RECORD_AUDIO) }) { androidx.compose.material3.Icon(painterResource(R.drawable.ic_mic), if (v.hearing) "Done talking" else "Talk", tint = if (v.hearing) gold else soft) } }
            val what = if (m.sending) "stop" else if (can && !v.hearing && (!m.working || !draw)) "send" else if (m.working) "stop" else ""
            AnimatedVisibility(m.working && what == "send", enter = scaleIn() + fadeIn(), exit = scaleOut() + fadeOut()) { Round(R.drawable.ic_stop, "Stop", MaterialTheme.colorScheme.onSurface, MaterialTheme.colorScheme.surface) { m.stop() } }
            AnimatedContent(what, transitionSpec = { (scaleIn(spring(.55f, 600f), .4f) + fadeIn(tween(120))) togetherWith (scaleOut(targetScale = .4f) + fadeOut(tween(90))) }, contentAlignment = Alignment.Center, label = "button") { w -> when (w) {
                "send" -> Round(R.drawable.ic_send, if (draw) "Make it" else "Send", MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary) { h.performHapticFeedback(HapticFeedbackType.LongPress); go() }
                "stop" -> Round(R.drawable.ic_stop, "Stop", MaterialTheme.colorScheme.onSurface, MaterialTheme.colorScheme.surface) { h.performHapticFeedback(HapticFeedbackType.LongPress); m.stop() }
                else -> Spacer(Modifier.size(0.dp)) } }
        } } }
// A round button.
@Composable private fun Round(i: Int, what: String, back: Color, ink: Color, go: () -> Unit) = FilledIconButton(go, Modifier.padding(4.dp, 6.dp).size(44.dp), colors = IconButtonDefaults.filledIconButtonColors(back, ink)) { Icon(i, what) }

// The files of the laptop: look, open, save, and send files there.
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun Files(m: Model) { val f = m.files; val send = rememberLauncherForActivityResult(OpenMultipleDocuments()) { l -> if (l.isNotEmpty()) m.give(l.take(20).map(m::doc), m.files?.path) { } }; val out = { m.filesOpen = false; m.files = null; m.picked.clear(); m.find = "" }; BackHandler { if (m.find.isNotEmpty() || f?.path == "") { m.find = ""; m.look(m.home) } else if (f != null && f.up.isNotEmpty() && f.path != m.home) m.look(f.up) else out() }
    Scaffold(topBar = { TopAppBar({ Text(f?.show ?: "Files", maxLines = 1, overflow = TextOverflow.StartEllipsis, style = MaterialTheme.typography.titleMedium) }) },
        bottomBar = { Surface(color = MaterialTheme.colorScheme.surfaceContainer) { Column(Modifier.navigationBarsPadding().padding(8.dp, 4.dp)) {
            if (m.moving.isNotEmpty()) Text(m.moving, Modifier.padding(12.dp, 6.dp), maxLines = 1, overflow = TextOverflow.MiddleEllipsis)
            if (m.picked.isNotEmpty()) Button({ m.addPicked() }, Modifier.fillMaxWidth().padding(8.dp, 4.dp)) { Icon(R.drawable.ic_chat, null); Spacer(Modifier.width(8.dp)); Text(if (m.picked.size == 1) "Add to the ${if (m.tab == 1) "task" else "chat"}" else "Add ${m.picked.size} files to the ${if (m.tab == 1) "task" else "chat"}") }
            else if (f != null && f.path.isNotEmpty() && m.sharing) FilledTonalButton({ send.launch(arrayOf("*/*")) }, Modifier.fillMaxWidth().padding(8.dp, 4.dp), enabled = m.moving.isEmpty()) { Icon(R.drawable.ic_add, null); Spacer(Modifier.width(8.dp)); Text("Send files from this phone here") }
            if (f != null && f.path.isNotEmpty() && m.picked.isEmpty() && m.tab == 1 && m.code.id == null) Button({ m.code.choose("folder", f.path); out() }, Modifier.fillMaxWidth().padding(8.dp, 4.dp)) { Text("Work in this folder") }
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { TextButton(out) { Icon(R.drawable.ic_close, null); Spacer(Modifier.width(6.dp)); Text("Close") }
                TextButton({ m.look(f!!.up) }, enabled = f?.up?.isNotEmpty() == true) { Icon(R.drawable.ic_back, null); Spacer(Modifier.width(6.dp)); Text("Up") }
                TextButton({ m.hidden = !m.hidden; m.look(f?.path ?: m.home) }) { Text(if (m.hidden) "Hide hidden" else "Show hidden") } } } } }) { p ->
        LazyColumn(Modifier.padding(p).fillMaxSize()) {
            item(key = "find") { Row(Modifier.padding(16.dp, 0.dp, 16.dp, 6.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { OutlinedTextField(m.find, { if (it.isBlank()) { m.find = ""; m.look(m.home) } else m.seek(it) }, Modifier.weight(1f), placeholder = { Text("Find a file by its name") }, singleLine = true, shape = RoundedCornerShape(10.dp)); FilledTonalButton({ m.seek("") }) { Text("Newest") } } }
            if (m.filesNote.isNotEmpty()) item { Text(m.filesNote, Modifier.padding(16.dp), color = MaterialTheme.colorScheme.error) }
            if (f == null) { if (m.filesNote.isEmpty()) item { CircularProgressIndicator(Modifier.padding(24.dp).size(24.dp), strokeWidth = 2.dp) }; return@LazyColumn }
            itemsIndexed(f.items, { _, x -> x.first }) { i, (n, dir) -> val x = if (f.path.isEmpty()) n else f.path.trimEnd('/') + "/" + n; val on = m.picked.any { it.path == x }; val name = n.substringAfterLast('/')
                ListItem({ Text(name) }, Modifier.clickable { if (dir) m.look(x) else if (m.picked.isNotEmpty()) m.pick(x) else m.show(x) }, supportingContent = f.places.getOrNull(i)?.let { w -> { Text(w, maxLines = 1, overflow = TextOverflow.StartEllipsis) } }, leadingContent = { Icon(if (dir) R.drawable.ic_folder else R.drawable.ic_file, if (dir) "Folder" else "File") },
                    trailingContent = if (dir || !m.sharing) null else ({ Row { IconButton({ m.get(x, "save") { m.filesNote = it } }, enabled = m.moving.isEmpty()) { androidx.compose.material3.Icon(painterResource(R.drawable.ic_save), "Save $name on this phone", tint = soft) }; IconButton({ m.pick(x) }) { androidx.compose.material3.Icon(painterResource(if (on) R.drawable.ic_check else R.drawable.ic_add), if (on) "$name is marked. Take it off" else "Add $name to the chat", tint = if (on) gold else MaterialTheme.colorScheme.onSurface) } } }), colors = ListItemDefaults.colors(containerColor = if (on) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent)) }
            if (f.items.isEmpty()) item { Text(if (f.path.isEmpty()) "No file has that name." else "This folder is empty.", Modifier.padding(16.dp), color = soft) }; if (f.more) item { Text("Only the first 1,000 are shown.", Modifier.padding(16.dp), color = soft) }
        } } }

/** What the assistant keeps between chats, and what it can use. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun Learned(m: Model) { val d = m.learned; var tab by remember { mutableIntStateOf(0) }; var gone by remember { mutableStateOf<Pair<String, JSONObject>?>(null) }; var find by remember { mutableStateOf("") }
    val out = { m.learnedOpen = false; m.learned = null; m.guideApp = null }; BackHandler { if (tab == 2 && m.guideApp != null) m.guideApp = null else out() }
    Scaffold(topBar = { TopAppBar({ Text("What it has learned", style = MaterialTheme.typography.titleMedium) }) },
        bottomBar = { Surface(color = MaterialTheme.colorScheme.surfaceContainer) { Column(Modifier.navigationBarsPadding().imePadding().padding(12.dp, 6.dp)) {
            if (tab == 2 && m.guideApp == null) OutlinedTextField(find, { find = it }, Modifier.fillMaxWidth(), placeholder = { Text("Find an app or a shortcut") }, singleLine = true, shape = CircleShape)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), Arrangement.spacedBy(6.dp)) { listOf("Memory", "Lessons", "Guide", "Tools", "Planned").forEachIndexed { i, n -> FilterChip(tab == i, { tab = i; if (i == 2) { m.guideApp = null; if (m.guide.isEmpty()) m.guide() } }, { Text(n + when { i == 4 && d?.optJSONArray("plans") != null -> " " + d.getJSONArray("plans").length(); d == null || i > 1 -> ""; i == 0 -> " " + d.getJSONArray("memories").length(); else -> " " + d.getJSONArray("lessons").length() }) }) } }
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
            if (tab == 4) { val l = d.optJSONArray("plans")?.objects() ?: emptyList(); item { Text("Reminders, and tasks Juno does by itself. Ask in a chat to plan one, like “every weekday at 8, tell me the news”. The laptop has to be on.", Modifier.padding(16.dp, 8.dp), color = soft, style = MaterialTheme.typography.bodyMedium) }
                items(l) { x -> Row(Modifier.fillMaxWidth().padding(16.dp, 8.dp, 4.dp, 8.dp), verticalAlignment = Alignment.Top) { Column(Modifier.weight(1f)) { Text(x.getString("text")); Text(x.getString("date"), color = soft, style = MaterialTheme.typography.bodySmall) }; IconButton({ gone = "plan" to x }) { Icon(R.drawable.ic_delete, "Remove this") } }; HorizontalDivider() }
                if (l.isEmpty()) item { Text("Nothing is planned.", Modifier.padding(16.dp), color = soft) }; return@LazyColumn }
            item { Text(listOf("Facts about you. Every chat and OpenCode use them. Newest first.", "What it found out about doing things on this laptop. Every model can look these up. Delete one if it's wrong.", "", if (d.getString("chat").isEmpty()) "What it can use. You switch groups on and off for each chat, next to the model's name." else "On or off is for the open chat, “${d.getString("chat")}”. Change it next to the model's name.")[tab], Modifier.padding(16.dp, 8.dp), color = soft, style = MaterialTheme.typography.bodyMedium) }
            if (tab < 2) { val what = if (tab == 0) "memory" else "lesson"; val l = d.getJSONArray(if (tab == 0) "memories" else "lessons").objects()
                items(l) { x -> Row(Modifier.fillMaxWidth().padding(16.dp, 8.dp, 4.dp, 8.dp), verticalAlignment = Alignment.Top) { Column(Modifier.weight(1f)) { SelectionContainer { Text(x.getString("text")) }; if (x.getString("date").isNotEmpty()) Text(x.getString("date"), color = soft, style = MaterialTheme.typography.bodySmall) }
                    IconButton({ gone = what to x }) { Icon(R.drawable.ic_delete, "Delete this $what") } }; HorizontalDivider() }
                if (l.isEmpty()) item { Text("Nothing saved yet.", Modifier.padding(16.dp), color = soft) } }
            else items(d.getJSONArray("kinds").objects()) { k -> Column(Modifier.fillMaxWidth().padding(16.dp, 8.dp)) { val on = k.getBoolean("on")
                Row(verticalAlignment = Alignment.CenterVertically) { Text(k.getString("name"), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall); Text(if (!on) "Off" else if (k.getBoolean("always")) "Always on" else "On", color = if (on) MaterialTheme.colorScheme.primary else soft, style = MaterialTheme.typography.labelLarge) }
                Text(k.getString("about"), color = soft, style = MaterialTheme.typography.bodyMedium); Spacer(Modifier.height(4.dp))
                k.getJSONArray("tools").objects().forEach { t -> Text(buildAnnotatedString { withStyle(SpanStyle(fontWeight = FontWeight.Medium)) { append(t.getString("name")) }; append("  " + t.getString("about")) }, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodySmall) } }; HorizontalDivider() }
        } }
    gone?.let { (w, x) -> AlertDialog({ gone = null }, { TextButton({ gone = null; m.forget(w, x.getString("id")) }) { Text(if (w == "plan") "Remove" else "Delete") } }, dismissButton = { TextButton({ gone = null }) { Text("Cancel") } }, title = { Text(if (w == "plan") "Remove this?" else "Delete this $w?") }, text = { Text(x.getString("text").take(300) + if (w == "plan") "" else "\n\nIt won't use this any more. This can't be undone.") }) } }

// The text of a file, with a button to save it.
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun FileView(m: Model) { val f = m.file ?: return; BackHandler { m.file = null }; val lines = remember(f) { f.getString("text").lines() }
    Scaffold(topBar = { TopAppBar({ Text(f.getString("show"), maxLines = 1, overflow = TextOverflow.StartEllipsis, style = MaterialTheme.typography.titleMedium) }) }, bottomBar = { Surface(color = MaterialTheme.colorScheme.surfaceContainer) { Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(8.dp, 4.dp)) { TextButton({ m.file = null }) { Icon(R.drawable.ic_back, null); Spacer(Modifier.width(6.dp)); Text("Back") }; Spacer(Modifier.weight(1f)); if (m.sharing) { TextButton({ m.picked.clear(); m.pick(f.getString("path")); m.addPicked() }) { Text("Add to chat") }; TextButton({ m.get(f.getString("path"), "save") { w -> m.file = null; m.filesNote = w } }, enabled = m.moving.isEmpty()) { Text("Save") }; TextButton({ m.get(f.getString("path"), "share") { w -> m.file = null; m.filesNote = w } }, enabled = m.moving.isEmpty()) { Text("Share") } } } } }) { p ->
        SelectionContainer(Modifier.padding(p)) { LazyColumn(Modifier.fillMaxSize().horizontalScroll(rememberScrollState()).padding(16.dp, 0.dp)) { items(lines) { Text(it, style = mono, softWrap = false) }; if (f.getBoolean("more")) item { Text("… only the first part is shown", color = soft) } } } } }
