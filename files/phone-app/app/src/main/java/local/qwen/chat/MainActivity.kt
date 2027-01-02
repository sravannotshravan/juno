package local.qwen.chat

import android.app.Application
import android.app.KeyguardManager
import android.content.*
import android.graphics.*
import android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_WEAK
import android.hardware.biometrics.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import android.hardware.biometrics.BiometricPrompt
import android.net.ConnectivityManager
import android.net.Network
import android.net.Uri
import android.os.*
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Base64
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.*
import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.util.UUID
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject

// A word for a button that the laptop may have chosen, or the usual one.
fun JSONObject.word(k: String, or: String) = optJSONObject("words")?.optString(k)?.ifEmpty { null } ?: or
// Bytes as text, two characters for each.
fun ByteArray.hex() = joinToString("") { "%02x".format(it) }
// The kind of a picture, from the ending of its name.
fun mime(ext: String) = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "image/jpeg"
// The entries of a list as objects.
fun JSONArray.objects() = (0 until length()).map { getJSONObject(it) }
// The entries of a list as texts.
fun JSONArray.strings() = (0 until length()).map { getString(it) }

/** One thing in a conversation, exactly as the laptop describes it. Kind is user, think, text, tool, draft or note. */
data class Bit(val kind: String, val text: String, val title: String = "", val detail: String = "", val state: String = "", val photo: Boolean = false, val draft: JSONObject? = null, val shot: String = "", val made: Boolean = false, val video: Boolean = false, val files: List<Doc> = emptyList(), val at: Int = -1, val bill: JSONObject? = null, val card: JSONObject? = null, val part: Float = 0f, val scene: String = "", val live: String = "", val tasks: List<Pair<String, Boolean>> = emptyList())
/** A file: on the laptop when it has a path, on the phone when it has an address. */
data class Doc(val name: String, val size: Long, val path: String = "", val uri: Uri? = null, val up: String = "")
// Reads one entry of a conversation as the laptop sent it.
fun bit(o: JSONObject) = Bit(o.getString("k"), o.optString("text"), o.optString("title"), o.optString("detail"), o.optString("state"), o.optBoolean("photo"), if (o.getString("k") == "draft") o else null, o.optString("shot"), o.optBoolean("made"), o.optBoolean("video"), o.optJSONArray("files")?.objects()?.map { Doc(it.getString("name"), it.optLong("size"), it.getString("path")) } ?: emptyList(), o.optInt("at", -1), o.optJSONObject("bill"), o.optJSONObject("card"), o.optDouble("part", 0.0).toFloat(), o.optString("scene"), o.optString("live"), o.optJSONArray("tasks")?.objects()?.map { it.getString("text") to it.optBoolean("done") } ?: emptyList())
data class Ask(val id: String, val title: String, val what: String, val detail: String, val all: Boolean, val yes: String = "Allow", val no: String = "Don't allow", val more: String = "", val mode: String = "", val bill: String = "", val proof: Boolean = false)
data class Llm(val id: String, val name: String, val photos: Boolean, val online: String = "", val room: Int = 0)
data class Past(val id: String, val title: String, val ts: Long, val folder: String, val path: String, val busy: Boolean, val secret: Boolean = false, val locked: Boolean = false)
/** A folder of the laptop, or files that were found there. places: where each found file is, by its name in the list. */
data class Listing(val path: String, val show: String, val up: String, val items: List<Pair<String, Boolean>>, val more: Boolean, val places: List<String> = emptyList())

/** One tab: its open conversation, choices and unsent message. Both tabs stay live, whichever is in front. */
class Pane(val m: Model, val code: Boolean) {
    private val app get() = m.app; private val link get() = m.link; private val set get() = m.set
    var id by mutableStateOf<String?>(null); val bits = mutableStateListOf<Bit>()
    var title by mutableStateOf(""); var working by mutableStateOf(false); var trouble by mutableStateOf(""); var canRetry by mutableStateOf(false); var more by mutableStateOf(false); var loading by mutableStateOf(false); var sending by mutableStateOf(false)
    val asks = mutableStateListOf<Ask>(); val forms = mutableStateListOf<JSONObject>(); var deciding by mutableStateOf(false)
    var model by mutableStateOf(set.getString("model", "")!!); var online by mutableStateOf(false)
    var tools by mutableStateOf(set.getStringSet("tools", ALL)!!.toSet()); var deep by mutableStateOf(set.getBoolean("deep", true)); var temp by mutableStateOf(set.getFloat("temp", -1f))  // below 0: the model's own
    var sentAt = 0L; var ctx by mutableStateOf<JSONObject?>(null);
    var folder by mutableStateOf(set.getString("folder", "")!!); /** What is switched off in this chat, and what happens to a private one when it is left: lock or delete. */
    var shut by mutableStateOf(setOf<String>()); var leave by mutableStateOf("lock"); val secret get() = "private" in shut
    var askFirst by mutableStateOf(true); var plan by mutableStateOf(false)
    var past by mutableStateOf(listOf<Past>()); var search by mutableStateOf(""); var pastNote by mutableStateOf("")
    /** A server's ready-made prompt that is being filled in. */ var fill by mutableStateOf<Fill?>(null)
    var text by mutableStateOf(""); var photo by mutableStateOf<ByteArray?>(null); private var original: Uri? = null; private var up = ""; private var ext = ""; var photoInfo by mutableStateOf(""); var progress by mutableStateOf(""); var saving by mutableStateOf(""); var shape by mutableStateOf("")  // not empty: what you write is a picture to make
    val docs = mutableStateListOf<Doc>()  // files from this phone that go with the next message
    val waiting get() = asks.size + forms.size > 0
    private var following: Job? = null; private var listing: Job? = null; private val shots = android.util.LruCache<String, Bitmap>(12)
    val mode = if (code) "code" else "chat"
    // Turns an error into words for the user.
    private fun fail(e: Throwable) = m.fail(e)
    // Sends a request and gives back its answer.
    private suspend fun one(op: String, vararg q: Pair<String, Any?>) = m.one(op, *q)
    // Does something in the background and shows the reason if it fails.
    private fun run(done: () -> Unit = {}, work: suspend () -> Unit) = m.viewModelScope.launch { try { work() } catch (e: CancellationException) { throw e } catch (e: Throwable) { trouble = fail(e) } finally { done() } }
    // Forgets everything of this side, when the phone is no longer paired.
    fun forget() { fresh(); past = emptyList(); text = ""; trouble = "" }
    // Listens to the open chat again, unless it does so already.
    fun again() { if (id != null && !working && !sending) follow() }
    // Gets a picture of the chat, from memory or from the laptop. None if that fails.
    suspend fun shot(i: String, again: Boolean = false): Bitmap? { if (again) shots.remove(i); shots.get(i)?.let { return it }; val c = id ?: return null
        return try { val b = Base64.decode(one("shot", "mode" to mode, "id" to c, "shot" to i).getString("image"), Base64.DEFAULT); BitmapFactory.decodeByteArray(b, 0, b.size)?.also { shots.put(i, it) } } catch (e: CancellationException) { throw e } catch (e: Throwable) { null } }
    /** Copies the exact file from the laptop, piece by piece, and checks it. */
    private suspend fun fetch(c: String, i: String, first: JSONObject, o: java.io.OutputStream) { val size = first.getLong("size"); val sum = MessageDigest.getInstance("SHA-256"); var got = 0L; var x = first
        while (true) { val b = Base64.decode(x.getString("data"), Base64.DEFAULT); o.write(b); sum.update(b); got += b.size; saving = "Loading… ${got * 100 / size}%"; if (got >= size || b.isEmpty()) break; x = one("original", "mode" to mode, "id" to c, "shot" to i, "at" to got) }
        if (got != size || sum.digest().hex() != first.getString("sha")) throw LinkError("It did not arrive in one piece. Try again.") }
    var film by mutableStateOf<java.io.File?>(null)
    /** Loads a video to this phone's cache and plays it. */
    fun play(i: String) = if (saving.isNotEmpty()) null else run({ saving = "" }) { val c = id ?: return@run; val f = java.io.File(app.cacheDir, "film-" + i.replace(Regex("[^A-Za-z0-9]"), "_") + ".mp4")
        if (!f.exists()) { val t = java.io.File(f.path + ".part"); withContext(Dispatchers.IO) { app.cacheDir.listFiles { x -> x.name.startsWith("film-") }?.sortedBy { it.lastModified() }?.dropLast(5)?.forEach { it.delete() }; t.outputStream().use { fetch(c, i, one("original", "mode" to mode, "id" to c, "shot" to i, "at" to 0), it) }; t.renameTo(f) } }
        film = f }
    private val kept = mutableMapOf<String, Uri>()
    /** Saves a picture the laptop made among the phone's pictures, once, and passes it on if asked. */
    fun keep(i: String, share: Boolean) = if (saving.isNotEmpty()) null else run({ saving = "" }) { val c = id ?: return@run; val r = app.contentResolver
        var u = kept[i]?.takeIf { withContext(Dispatchers.IO) { try { r.openInputStream(it)?.close(); true } catch (e: Exception) { false } } }
        if (u == null) {  // the exact file the laptop has, checked before it shows up among your pictures
            val first = one("original", "mode" to mode, "id" to c, "shot" to i, "at" to 0); val ext = first.getString("ext"); val film = ext == "mp4"; saving = "Saving…"
            val v = ContentValues().apply { put(MediaStore.Images.Media.DISPLAY_NAME, "qwen-$i.$ext"); put(MediaStore.Images.Media.MIME_TYPE, mime(ext)); put(MediaStore.Images.Media.RELATIVE_PATH, if (film) "Movies/Juno" else "Pictures/Juno"); put(MediaStore.Images.Media.IS_PENDING, 1) }
            u = withContext(Dispatchers.IO) { val n = r.insert(if (film) MediaStore.Video.Media.EXTERNAL_CONTENT_URI else MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v) ?: throw LinkError("It could not be saved.")
                try { r.openOutputStream(n)!!.use { fetch(c, i, first, it) }; r.update(n, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null); n
                } catch (e: Throwable) { r.delete(n, null, null); throw e } }
            kept[i] = u
        }
        if (share) app.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply { type = app.contentResolver.getType(u) ?: "image/*"; putExtra(Intent.EXTRA_STREAM, u as Parcelable); clipData = ClipData.newRawUri("", u); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        else Toast.makeText(app, if (app.contentResolver.getType(u)?.startsWith("video") == true) "Saved in Movies/Juno" else "Saved in Pictures/Juno", Toast.LENGTH_SHORT).show() }
    var shellBy by mutableStateOf(""); private set  // who started what runs in the shell
    /** The shell of this chat as the laptop tells it: what runs in it, and whether it waits for a password. */
    var shell by mutableStateOf<Pair<String, Boolean>?>(null); private set; var shellOpen by mutableStateOf(false)
    // Runs something of the shell's screen, without a message in the chat.
    fun go(work: suspend () -> Unit) { m.viewModelScope.launch { work() } }
    // Opens the shell. In a new chat, that starts the chat.
    fun openShell() { if (id != null) { shellOpen = true; return }; if (code) { trouble = "Start a task first. Its shell opens in the same folder."; return }
        run { val r = one("shell_new", "model" to model, "tools" to JSONArray(tools.toList()), "deep" to deep, "temp" to warm(temp), "ask" to askFirst, "shut" to JSONArray(shut.toList()), "leave" to leave); if (id == null) { id = r.getString("id"); title = "Shell"; follow(); shellOpen = true } } }
    // Ends the shell, with everything that runs in it.
    fun endShell() = run({ shellOpen = false }) { one("shell_do", "mode" to mode, "id" to id, "do" to "close") }
    // Gets the list of chats, also by search words.
    fun history() { listing?.cancel(); listing = m.viewModelScope.launch { try { val r = one("history", "mode" to mode, "text" to search.trim()); pastNote = ""
        past = r.getJSONArray("items").objects().map { Past(it.getString("id"), it.getString("title"), it.getLong("ts"), it.getString("folder"), it.getString("path"), it.getBoolean("busy"), it.optJSONArray("shut")?.strings()?.contains("private") == true, it.optBoolean("locked")) } } catch (e: Throwable) { pastNote = fail(e) } } }
    /** An empty screen for a new conversation. */
    var done by mutableStateOf(false); private set
    // Forgets the open chat and starts with an empty one.
    fun fresh() { following?.cancel(); id?.let { if (secret) m.left(it, leave == "delete") }; shut = emptySet(); leave = "lock"; shellBy = ""; id = null; shell = null; shellOpen = false; done = false; shots.evictAll(); bits.clear(); asks.clear(); forms.clear(); title = ""; trouble = ""; working = false; canRetry = false; loading = false; online = false; askFirst = true; plan = false; photo = null; docs.clear(); shape = ""; m.voice.quiet(); m.rest()
        set.getString("model", "")!!.let { x -> if (m.models.any { it.id == x }) model = x }; tools = set.getStringSet("tools", ALL)!!.toSet(); deep = set.getBoolean("deep", true); temp = set.getFloat("temp", -1f); ctx = null; set.getString("folder", "")!!.let { if (it.isNotEmpty()) folder = it } }
    // Opens an earlier chat.
    fun open(p: Past) { if (p.locked) { m.unseal(p) { show(p) }; return }; show(p) }
    // Shows a chat that is not locked.
    private fun show(p: Past) { fresh(); id = p.id; title = p.title; if (code) folder = p.path; follow() }
    // Deletes a chat.
    fun delete(p: Past) = run({ history() }) { one("delete", "mode" to mode, "id" to p.id); if (id == p.id) fresh() }

    // Keeps listening to the open chat, and connects again after a break.
    private fun follow() {
        following?.cancel(); val my = id ?: return; loading = bits.isEmpty()
        following = m.viewModelScope.launch {
            var wait = 1000L
            while (true) {
                try { link.call("follow", "mode" to mode, "id" to my).collect { e -> if (id == my) { event(e); wait = 1000L } } }
                catch (e: Throwable) {
                    val s = fail(e); loading = false; if (!m.paired || id != my) return@launch
                    if ("chat is locked" in s) { shut = emptySet(); fresh(); history(); trouble = "The private chat was locked, because nobody looked at it."; return@launch }
                    trouble = if ("no longer exists" in s || "was deleted" in s) { working = false; s } else "$s Reconnecting…"
                    if ("Reconnecting" !in trouble) return@launch
                }
                delay(wait); wait = minOf(wait * 2, 15_000)
            }
        }
    }
    /** After a job of several steps the star draws a tick, for a moment. Not after a short answer, and not when it was stopped or went wrong. */
    private fun finish() { val l = bits.drop(bits.indexOfLast { it.kind == "user" } + 1); val end = l.lastOrNull() ?: return; if (end.kind != "text" && end.kind != "card" && !end.made || l.count { it.kind == "tool" } < 3) return
        done = true; m.viewModelScope.launch { delay(1700); done = false } }
    // Takes over one piece of news: the whole chat, one changed entry, more letters, or the state.
    private fun event(e: JSONObject) {
        when (e.getString("t")) {
            "all" -> { m.online++; val n = e.getJSONArray("items").objects().map(::bit); bits.clear(); bits.addAll(n); loading = false; trouble = "" }
            "set" -> { val i = e.getInt("i"); val b = bit(e.getJSONObject("item")); if (i < bits.size) bits[i] = b else bits.add(b) }
            "more" -> { val i = e.getInt("i"); if (i < bits.size) bits[i] = bits[i].copy(text = bits[i].text + e.getString("v")) }
            "state" -> {
                val was = working; val had = asks.size + forms.size; title = e.optString("title"); working = e.getBoolean("busy"); canRetry = e.optBoolean("retry"); more = e.optBoolean("more"); model = e.getString("model"); trouble = ""
                if (e.has("tools")) { tools = e.getJSONArray("tools").strings().toSet(); deep = e.getBoolean("deep"); temp = e.optDouble("temp", -1.0).toFloat(); if (!code) e.optJSONObject("ctx")?.let(m::limits); askFirst = e.getBoolean("ask"); shut = e.optJSONArray("shut")?.strings()?.toSet() ?: emptySet(); leave = e.optString("leave", "lock") }
                if (e.has("folder")) { folder = e.getString("folder"); askFirst = e.getBoolean("ask"); plan = e.getString("agent") == "plan"; online = e.getBoolean("online") }
                val a = e.getJSONArray("asks").objects().map { Ask(it.getString("id"), it.getString("title"), it.getString("what"), it.getString("detail"), it.optBoolean("all", true), it.word("yes", "Allow"), it.word("no", "Don't allow"), it.word("more", ""), it.word("mode", ""), it.optJSONObject("bill")?.toString() ?: "", it.optJSONObject("words")?.optBoolean("proof") == true) }; if (a != asks.toList()) { asks.clear(); asks.addAll(a) }
                val f = e.getJSONArray("forms").objects(); if (f.map { it.getString("id") } != forms.map { it.getString("id") }) { forms.clear(); forms.addAll(f) }
                if (working && !was && m.visible) Working.start(app); if (working) done = false else if (was) finish()
                ctx = e.optJSONObject("ctx"); shell = e.optJSONObject("shell")?.let { shellBy = it.word("by"); it.word("runs") to it.optBoolean("secret") }
                if (!m.visible && asks.size + forms.size > had && !Hub.watched) Working.tell(app, "Your laptop is waiting for your OK")
                if (!working && was) { if (m.visible && m.now === this) m.voice.answer(this); m.rest() }
            }
        }
    }
    // Sends the message with its photo and files. In a new chat the settings go along.
    fun send() {
        val t = text.trim(); val p = photo; if (t.isEmpty() && p == null && docs.isEmpty() || sending) return; val d = docs.toList()
        val my = id; val nonce = UUID.randomUUID().toString(); sending = true; sentAt = SystemClock.elapsedRealtime(); trouble = ""; said = nonce; Working.start(app); m.viewModelScope.launch { delay(20_000); if (!working && !sending) m.rest() }
        post = run({ if (said == nonce) { sending = false; progress = ""; said = "" } }) {
            val q = mutableListOf<Pair<String, Any?>>("mode" to mode, "id" to my, "text" to t, "photo" to p?.let { Base64.encodeToString(it, Base64.NO_WRAP) }, "model" to model, "nonce" to nonce); if (shape.isNotEmpty()) q += "picture" to shape
            if (my == null) q += if (code) listOf("folder" to folder, "ask" to askFirst, "agent" to if (plan) "plan" else "build") else listOf("tools" to JSONArray(tools.toList()), "deep" to deep, "temp" to warm(temp), "ask" to askFirst, "shut" to JSONArray(shut.toList()), "leave" to leave)
            m.voice.hush(); if (p != null) q += "original" to upload()
            if (d.isNotEmpty()) q += "files" to JSONArray(d.map { x -> if (x.uri == null) JSONObject().put("path", x.path) else m.upload(x.uri, x.up, x.name) { progress = it }.put("name", x.name) })
            val r = one("say", *q.toTypedArray()); text = ""; photo = null; docs.removeAll(d); Hub.mine += r.optString("id", my ?: "")
            if (my == null && id == null) { id = r.getString("id"); follow() }
        }
    }
    // Sends the photo in full size.
    private suspend fun upload(): JSONObject = m.upload(original ?: throw LinkError("Add the photo again."), up, "the photo") { progress = it }.put("ext", ext)
    // Tries the last message again.
    fun retry() { if (sending || working) return; id?.let { Hub.mine += it }; sending = true; canRetry = false; trouble = ""; m.voice.hush(); Working.start(app); m.viewModelScope.launch { delay(20_000); if (!working && !sending) m.rest() }
        run({ sending = false }) { try { one("retry", "mode" to mode, "id" to id) } catch (e: Throwable) { canRetry = true; throw e } } }
    /** Sends an earlier message again, changed or as it was. What came after it goes. */
    fun edit(b: Bit?, t: String?) { if (sending || working) return; id?.let { Hub.mine += it }; sending = true; trouble = ""; m.voice.hush(); Working.start(app); m.viewModelScope.launch { delay(20_000); if (!working && !sending) m.rest() }
        run({ sending = false }) { one("edit", *listOfNotNull("mode" to mode, "id" to id, b?.let { "at" to it.at }, t?.let { "text" to it }).toTypedArray()) } }
    // Gives a chat another name.
    fun rename(p: Past, t: String) = run({ history() }) { one("rename", "mode" to mode, "id" to p.id, "title" to t) }
    private var said = ""; private var post: Job? = null  // the message that is on its way
    /** Always comes first: also while a message is still being sent, and again if the connection breaks just then. */
    fun stop() { val n = if (sending) said else ""; val my = id; if (n.isNotEmpty()) { post?.cancel(); post = null }
        run { var left = 4; var r: JSONObject; while (true) try { r = one("stop", "mode" to mode, "id" to my, "nonce" to n.ifEmpty { null }); break } catch (e: LinkError) { if (e.unpaired || --left == 0) throw e; delay(600) }
            if (n.isNotEmpty() && r.optBoolean("sent")) { text = ""; photo = null; docs.clear(); if (my == null && id == null) { id = r.getString("id"); follow() } } } }
    // Sends the answer to a question: once, always, or no.
    fun decide(a: Ask, d: String) { if (deciding) return; deciding = true; run({ deciding = false }) { one("decide", "ask" to a.id, "decision" to d); if (d != "reject" && a.mode.isNotEmpty()) shape = if (d == "full") "video-full" else a.mode } }
    /** Back to a less strict chat: only after the fingerprint or the phone's screen lock. */
    fun prove(a: Ask) { val ask = m.finger; if (ask == null) { trouble = "Set up a screen lock on this phone first, or answer on the laptop."; return }; ask(a.title) { ok -> if (ok && !deciding) { deciding = true; run({ deciding = false }) { one("decide", "ask" to a.id, "decision" to "once", "proof" to true) } } } }
    // Sums up the earlier part of the chat now.
    fun compact() = run { one("compact", "id" to id) }
    var optionsOpen by mutableStateOf(false)  // asked for with a command
    // Sends the answers to a form, or that the user doesn't want to answer.
    fun answer(f: JSONObject, a: JSONObject?) { if (deciding) return; deciding = true; run({ deciding = false }) { one("answer", "form" to f.getString("id"), "answer" to a) } }
    var mailed by mutableStateOf(false); private set
    // Sends a reply that the user checked. mailed tells afterwards whether it worked.
    fun sendDraft(d: JSONObject, t: String) { if (deciding) return; deciding = true; mailed = false; trouble = ""; run({ deciding = false }) { one("send", "id" to id, "draft" to d.getString("id"), "text" to t); mailed = true } }
    // The chosen temperature as the laptop wants it. Empty for the model's own.
    private fun warm(t: Float): Any = if (t < 0) "" else Math.round(t * 100) / 100.0
    /** Changes a choice for this conversation, or for new ones when none is open. */
    fun choose(k: String, v: Any) {
        if (id == null) when (k) {
            "model" -> { model = v as String; if (m.models.find { it.id == v }?.online.isNullOrEmpty()) set.edit().putString("model", v).apply() }; "deep" -> { deep = v as Boolean; set.edit().putBoolean("deep", v).apply() }; "temp" -> { temp = v as Float; set.edit().putFloat("temp", v).apply() }
            "tools" -> { @Suppress("UNCHECKED_CAST") (v as Set<String>).let { tools = it; set.edit().putStringSet("tools", it).apply() } }
            "ask" -> askFirst = v as Boolean; "agent" -> plan = v == "plan"; "folder" -> { folder = v as String; set.edit().putString("folder", v).apply() }
        } else run { one("set", "mode" to mode, "id" to id, k to when { v is Set<*> -> JSONArray(v.toList()); k == "temp" -> warm(v as Float); else -> v }) }
    }
    /** Moves the switches for privacy and for what Juno can reach. The laptop is asked first, so a switch never shows more than what is true. */
    fun close(s: Set<String>, l: String = leave) { if (id == null) { shut = s; leave = l } else run { one("set", "mode" to mode, "id" to id, "shut" to JSONArray(s.toList()), "leave" to l); shut = s; leave = l } }
    /** A screenshot of the laptop, in full size, as the photo of the next message. */
    fun snap() { if (progress.isNotEmpty()) return; trouble = ""; progress = "Taking a screenshot…"; run({ progress = "" }) { val r = one("screenshot"); val f = java.io.File(app.cacheDir, "laptop.png"); withContext(Dispatchers.IO) { f.writeBytes(Base64.decode(r.getString("image"), Base64.DEFAULT)) }; pick(Uri.fromFile(f)).join() } }
    // Takes in a picked photo: keeps the original, and makes a smaller one for the model.
    fun pick(u: Uri) = m.viewModelScope.launch {
        photo = withContext(Dispatchers.IO) { try {
            ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(app.contentResolver.getType(u)) ?: u.lastPathSegment?.substringAfterLast('.', "")?.ifEmpty { null } ?: "jpg"; original = u; up = UUID.randomUUID().toString().replace("-", ""); var w = 0; var h = 0  // the original is sent as it is; this smaller copy is only what the model looks at
            val b = ImageDecoder.decodeBitmap(ImageDecoder.createSource(app.contentResolver, u)) { d, i, _ -> d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE; w = i.size.width; h = i.size.height; val k = 2048f / maxOf(i.size.width, i.size.height); if (k < 1) d.setTargetSize((i.size.width * k).toInt().coerceAtLeast(1), (i.size.height * k).toInt().coerceAtLeast(1)) }
            ByteArrayOutputStream().also { b.compress(Bitmap.CompressFormat.JPEG, 92, it) }.toByteArray().also { if (shape in listOf("square", "wide", "tall")) shape = "edit"; val z = app.contentResolver.openAssetFileDescriptor(u, "r")?.use { x -> x.length } ?: 0; photoInfo = "Photo, full size: $w × $h" + if (z > 0) ", " + android.text.format.Formatter.formatShortFileSize(app, z) else "" }
        } catch (e: Exception) { null } }; if (photo == null) trouble = "That photo could not be opened."
    }
    companion object { val ALL = setOf("web", "memory", "mail", "files", "screen") }
}

class Model(val app: Application) : AndroidViewModel(app) {
    companion object { var live: Model? = null }
    init { live = this }
    // The app's window is gone for good.
    override fun onCleared() { chat.id?.let { if (chat.secret) left(it, chat.leave == "delete", false) }; if (live === this) live = null; super.onCleared() }
    val screen get() = Hub.screen; var halting by mutableStateOf(false)
    // Begins to listen for questions and running work.
    fun watch() { if (paired) Hub.listen(app) }
    // Stops what is using the screen now.
    fun halt() { val s = screen ?: return; if (halting) return; halting = true; viewModelScope.launch { try { if (s.optBoolean("test")) one("bench", "do" to "stop") else one("stop", "mode" to "chat", "id" to s.getString("id")) } catch (e: Throwable) { Toast.makeText(app, fail(e), Toast.LENGTH_LONG).show() } finally { halting = false } } }
    // Opens a chat from anywhere in the app.
    fun toChat(i: String, t: String) { watching = false; keysOpen = false; learnedOpen = false; extrasOpen = false; filesOpen = false; file = null; menu = false; show(0); if (chat.id != i) chat.open(Past(i, t, 0, "", "", true)) }
    /** What a button of the widget wants from the message box: to write, to talk or to pick a photo. Done as soon as the box is there. */
    var wish by mutableStateOf("")
    // Goes where a button of the widget on the home screen leads. A new chat is only begun if nothing is lost by it.
    fun wished(w: String) { if (!paired && w != "mail") return; watching = false; keysOpen = false; learnedOpen = false; extrasOpen = false; filesOpen = false; file = null; menu = false
        when (w) { "code" -> show(1); "mail" -> show(2); "laptop" -> show(3); "files" -> { filesOpen = true; look(home) }; "skills" -> extrasOpen = true; "settings" -> { keysOpen = true; key(null) }
            else -> { show(0); chat.shellOpen = false; if (chat.id != null && !chat.sending && chat.text.isBlank() && chat.docs.isEmpty() && chat.photo == null && !(chat.secret && chat.leave == "delete")) chat.fresh()
                chat.shape = if (w == "picture") "square" else ""; when (w) { "shot" -> chat.snap(); "shell" -> chat.openShell() }; if (w in setOf("ask", "talk", "photo", "picture")) wish = w } } }
    /** Whether the page on which you watch Juno use the laptop is open. unwatched: the chat in which you left that page yourself. */
    var watching by mutableStateOf(false); var unwatched = ""
    // Opens what is using the screen: its live view, or the test bench.
    fun toScreen() { val s = screen ?: return; if (s.optBoolean("test")) keysOpen = true else { toChat(s.getString("id"), s.optString("title")); watching = true } }
    // Shows the answer in a chat that was written to from a notification.
    fun follow(i: String) { for (p in listOf(chat, code)) if (p.id == i) p.again() }
    var vaulted by mutableStateOf(false); var phrase by mutableStateOf<Phrase?>(null); var finger: ((String, (Boolean) -> Unit) -> Unit)? = null  // finger: asks for the fingerprint, while the window is open
    /** The user went out of a private chat. The laptop deletes or locks it. This also goes out while the app closes. */
    fun left(i: String, gone: Boolean, tell: Boolean = true) { CoroutineScope(Dispatchers.IO).launch { try { withTimeout(15_000) { one("leave", "id" to i) }; if (tell) withContext(Dispatchers.Main) { Toast.makeText(app, if (gone) "The private chat is deleted" else "The private chat is locked", Toast.LENGTH_SHORT).show(); chat.history() } } catch (e: Throwable) { } } }  // if it doesn't arrive, the laptop does it by itself after half an hour
    /** Opens a locked chat: with the fingerprint if this phone may, otherwise with the passphrase. After that the phone may, too. */
    fun unseal(p: Past, then: () -> Unit) { val key = link.store["vault"]; val ask = finger
        // Asks for the passphrase.
        fun words() { phrase = Phrase("Open the private chat", if (ask != null) "Next time your fingerprint is enough on this phone." else "It locks again when you leave it.", false) { w -> val r = one("unlock", "id" to p.id, "pass" to w, "enroll" to (ask != null)); r.optString("secret").let { if (it.isNotEmpty()) link.store["vault"] = it }; then() } }
        if (key == null || ask == null) { words(); return }
        ask("Open the private chat") { ok -> if (!ok) words() else viewModelScope.launch { try { one("unlock", "id" to p.id, "secret" to key); then() } catch (e: Throwable) { val s = fail(e); if ("can't open private chats" in s) { link.store["vault"] = null; words() } else chat.trouble = s } } } }
    /** Makes sure that there is a passphrase before a private chat is kept. */
    fun needVault(then: () -> Unit) { if (vaulted) { then(); return }; val may = finger != null
        phrase = Phrase("A passphrase for private chats", "Private chats that you keep are encrypted on your laptop. They open only with this passphrase" + (if (may) ", or with your fingerprint on this phone" else "") + ". It can't be recovered: without it, they stay closed for ever.", true) { w -> val r = one("vault", "pass" to w, "enroll" to may); r.optString("secret").let { if (it.isNotEmpty()) link.store["vault"] = it }; vaulted = true; then() } }
    val link = Hub.link(app); val set = app.getSharedPreferences("choices", 0)
    /** Whether the whole app asks for the fingerprint when it opens. Off unless the user wants it: private chats have a lock of their own. */
    var guarded by mutableStateOf(set.getBoolean("guarded", false)); private set
    // Switches that on or off, after the fingerprint or the phone's screen lock, and remembers it.
    fun guard(on: Boolean) { val ask = finger; if (ask == null) { Toast.makeText(app, "Set up a screen lock on this phone first", Toast.LENGTH_LONG).show(); return }
        ask(if (on) "Switch the app lock on" else "Switch the app lock off") { ok -> if (ok) { guarded = on; set.edit().putBoolean("guarded", on).apply() } } }
    var paired by mutableStateOf(link.laptop != null); var locked by mutableStateOf(guarded); var busy by mutableStateOf(false); var note by mutableStateOf("")
    val chat = Pane(this, false); val code = Pane(this, true); val watch = Watch(this); val brains = Brains(this); val bench = Bench(this); val voice = Voice(this); var tab by mutableIntStateOf(set.getInt("tab", 0)); val now get() = if (tab == 1) code else chat
    /** The context limit and the compaction limit. They count for all chats. 0: as it comes. */
    var limit by mutableIntStateOf(0); private set; var buffer by mutableFloatStateOf(0f); private set
    // Takes over the limits as the laptop tells them.
    fun limits(o: JSONObject) { limit = o.optInt("limit", 0); buffer = o.optDouble("buffer", .0).let { if (it.isNaN()) 0f else it.toFloat() } }
    // Changes one of them, for all chats. If that fails, the old value comes back.
    fun setLimit(k: String, v: Number, bad: (String) -> Unit) { val old = limit to buffer; if (k == "limit") limit = v.toInt() else buffer = v.toFloat()
        viewModelScope.launch { try { limits(one("limits", k to if (k == "limit") v.toInt().takeIf { it > 0 } ?: JSONObject.NULL else Math.round(v.toFloat() * 100) / 100.0)) } catch (e: CancellationException) { throw e } catch (e: Throwable) { limit = old.first; buffer = old.second; bad(fail(e)) } } }
    var models by mutableStateOf(listOf<Llm>()); var home by mutableStateOf(set.getString("home", "")!!); var laptop by mutableStateOf("")
    var files by mutableStateOf<Listing?>(null); var filesOpen by mutableStateOf(false); var see by mutableStateOf(false); var hidden by mutableStateOf(false); var file by mutableStateOf<JSONObject?>(null); var filesNote by mutableStateOf("")
    private var looking: Job? = null; var visible = false; var menu by mutableStateOf(false); var pictures by mutableStateOf(false)
    // Changes between Chat, Code and Mail, and remembers it.
    fun show(t: Int) { if (t != tab) { tab = t; set.edit().putInt("tab", t).apply(); if (t < 2 && paired && now.past.isEmpty()) now.history() } }
    val slide = androidx.compose.animation.core.Animatable(if (tab == 1) 1f else 0f)
    // Lets go of the connection in the background if nothing runs any more.
    fun rest() { if (!chat.working && !code.working && moving.isEmpty()) Hub.rest() }

    // Turns an error into words. If the laptop has removed this phone, forgets the pairing.
    fun fail(e: Throwable): String {
        if (e is CancellationException) throw e
        if ((e as? LinkError)?.unpaired == true) { link.forget(); paired = false; chat.forget(); code.forget(); note = e.message ?: "" }
        return e.message?.takeIf { e is LinkError } ?: "Something went wrong. Try again."
    }
    // Sends a request and gives back the last thing that was answered.
    suspend fun one(op: String, vararg q: Pair<String, Any?>): JSONObject { var r = JSONObject(); link.call(op, *q).collect { r = it }; return r }

    // Pairs with the laptop from a scanned or typed code.
    fun pair(c: String) = viewModelScope.launch { busy = true; note = ""; try { link.pair(c, Build.MODEL); paired = true; locked = false; chat.forget(); code.forget(); hello(); watch() } catch (e: Throwable) { note = fail(e) } finally { busy = false } }
    // Forgets the laptop.
    fun unpair() { Hub.off(); link.forget(); paired = false; chat.forget(); code.forget() }
    var sharing by mutableStateOf(false); var edits by mutableStateOf(false); var online by mutableIntStateOf(0)  // counts up whenever the laptop is reached again: pictures that failed then load by themselves
    var moving by mutableStateOf("")  // a file on its way, for the screens to show
    val incoming = mutableStateListOf<Doc>(); var incomingText by mutableStateOf("")  // shared from another app, waiting for the user to say where to
    // The name and size of a picked file.
    fun doc(u: Uri): Doc { var n = ""; var z = 0L; try { app.contentResolver.query(u, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { if (it.moveToFirst()) { n = it.getString(0) ?: ""; z = if (it.isNull(1)) 0 else it.getLong(1) } } } catch (e: Exception) { }
        if (n.isEmpty()) n = "file." + (MimeTypeMap.getSingleton().getExtensionFromMimeType(app.contentResolver.getType(u)) ?: "bin"); return Doc(n, z, "", u, UUID.randomUUID().toString().replace("-", "")) }
    /** Sends a file exactly as it is on the phone, piece by piece. After a broken connection it goes on where it stopped. */
    suspend fun upload(u: Uri, up: String, name: String, tell: (String) -> Unit): JSONObject = withContext(Dispatchers.IO) {
        var have = one("put", "up" to up, "at" to -1).getLong("have"); val sum = MessageDigest.getInstance("SHA-256"); val b = ByteArray(1536 * 1024); var at = 0L
        val size = try { app.contentResolver.openAssetFileDescriptor(u, "r")?.use { it.length } ?: -1 } catch (e: Exception) { -1 }
        (try { app.contentResolver.openInputStream(u) } catch (e: Exception) { null } ?: throw LinkError("$name could not be opened. Add it again.")).use { f -> while (true) {
            var n = 0; while (n < b.size) { val k = f.read(b, n, b.size - n); if (k < 0) break; n += k }
            if (n == 0) break; sum.update(b, 0, n)
            if (at + n > have) { val from = maxOf(0, have - at).toInt(); have = one("put", "up" to up, "at" to at + from, "data" to Base64.encodeToString(b, from, n - from, Base64.NO_WRAP)).getLong("have"); if (have != at + n) throw LinkError("$name could not be sent. Try again.") }
            at += n; tell("Sending $name" + if (size > 0) ", ${at * 100 / size}%" else "…") } }
        JSONObject().put("up", up).put("sha", sum.digest().hex()).put("size", at) }
    /** Files for a folder of the laptop, without a chat. */
    fun give(d: List<Doc>, folder: String?, done: () -> Unit) { if (moving.isNotEmpty()) return; val nonce = UUID.randomUUID().toString(); moving = "Sending…"; filesNote = ""; Working.start(app)
        viewModelScope.launch { try { val l = JSONArray(d.map { x -> upload(x.uri!!, x.up, x.name) { moving = it }.put("name", x.name) }); val r = one("receive", "files" to l, "folder" to folder, "nonce" to nonce)
            Toast.makeText(app, "On your laptop, in " + r.getString("folder"), Toast.LENGTH_LONG).show(); done(); files?.let { look(it.path) } } catch (e: Throwable) { filesNote = fail(e) } finally { moving = ""; rest() } } }
    /** Gets a file from the laptop into Downloads/Juno, exactly as it is there, and then opens or shares it if asked. */
    fun get(path: String, then: String, wrong: (String) -> Unit) { if (moving.isNotEmpty()) return; moving = "Getting the file…"; Working.start(app)
        viewModelScope.launch { val r = app.contentResolver; try {
            var x = one("fetch", "path" to path, "at" to 0); val first = x; val size = x.getLong("size"); val name = x.getString("name"); val type = MimeTypeMap.getSingleton().getMimeTypeFromExtension(name.substringAfterLast('.', "").lowercase()) ?: "application/octet-stream"
            val v = ContentValues().apply { put(MediaStore.Downloads.DISPLAY_NAME, name); put(MediaStore.Downloads.MIME_TYPE, type); put(MediaStore.Downloads.RELATIVE_PATH, "Download/Juno"); put(MediaStore.Downloads.IS_PENDING, 1) }
            val u = withContext(Dispatchers.IO) { val n = r.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v) ?: throw LinkError("The file could not be saved.")
                try { val sum = MessageDigest.getInstance("SHA-256"); var got = 0L; r.openOutputStream(n)!!.use { o -> while (true) {
                        val b = Base64.decode(x.getString("data"), Base64.DEFAULT); o.write(b); sum.update(b); got += b.size; if (size > 0) moving = "Getting $name, ${got * 100 / size}%"; if (got >= size || b.isEmpty()) break
                        var tries = 0; while (true) try { x = one("fetch", "path" to path, "at" to got); break } catch (e: LinkError) { if (e.unpaired || ++tries > 5) throw e; delay(2000L * tries) }  // a short break in the connection
                        if (x.getLong("stamp") != first.getLong("stamp")) throw LinkError("The file changed on the laptop while it was being sent. Try again.") } }
                    if (got != size || sum.digest().hex() != first.getString("sha")) throw LinkError("The file did not arrive in one piece. Try again."); r.update(n, ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }, null, null); n
                } catch (e: Throwable) { r.delete(n, null, null); throw e } }
            val go = when (then) { "open" -> Intent(Intent.ACTION_VIEW).setDataAndType(u, type); "share" -> Intent(Intent.ACTION_SEND).setType(type).putExtra(Intent.EXTRA_STREAM, u as Parcelable); else -> null }
            if (go == null) Toast.makeText(app, "Saved in Download/Juno", Toast.LENGTH_SHORT).show() else { go.clipData = ClipData.newRawUri("", u); go.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                try { app.startActivity(Intent.createChooser(go, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (e: ActivityNotFoundException) { Toast.makeText(app, "Saved in Download/Juno. No app here opens it.", Toast.LENGTH_LONG).show() } }
        } catch (e: Throwable) { wrong(fail(e)) } finally { moving = ""; rest() } } }
    // Asks the laptop what there is: models, folders, what is allowed. Also reports a crash, if there was one.
    fun hello() = viewModelScope.launch {
        try {
            val r = one("status"); models = r.getJSONArray("models").objects().map { Llm(it.getString("id"), it.getString("name"), it.getBoolean("photos"), it.optString("online"), it.optInt("room")) }
            for (x in listOf(chat, code)) if (x.id == null && models.none { it.id == x.model }) x.model = models.firstOrNull()?.id ?: ""
            pictures = r.optBoolean("pictures"); sharing = r.optBoolean("sharing"); r.optJSONObject("limits")?.let(::limits); edits = r.optBoolean("edits"); vaulted = r.optBoolean("vault"); home = r.getString("home"); if (code.folder.isEmpty()) code.folder = home; set.edit().putString("home", home).apply()
            laptop = when (r.getString("qwen")) { "on" -> "The model is loaded and ready."; "asleep" -> "The model is asleep. It loads when you ask something."; else -> "The model's service is not running." } + if (r.getBoolean("opencode")) "\nOpenCode is running." else "\nOpenCode is not running. It starts when you use Code mode."
            Trouble.tell(app) { one("crash", "text" to it) }; Mine.take(one("custom"))
        } catch (e: Throwable) { laptop = fail(e) }
    }
    val extras = Extras(this); var extrasOpen by mutableStateOf(false)
    /** Gets what the user customised, or changes it. */
    fun mine(vararg q: Pair<String, Any?>, bad: (String) -> Unit) { viewModelScope.launch { try { Mine.take(one("custom", *q)) } catch (e: CancellationException) { throw e } catch (e: Throwable) { if (paired) bad(fail(e)) } } }
    var learned by mutableStateOf<JSONObject?>(null); var learnedOpen by mutableStateOf(false); var learnedNote by mutableStateOf("")
    // Gets the page with memories and lessons.
    fun learn() { learnedNote = ""; viewModelScope.launch { try { learned = one("learned", "id" to chat.id) } catch (e: Throwable) { learnedNote = fail(e) } } }
    var guide by mutableStateOf(listOf<JSONObject>()); var guideApp by mutableStateOf<JSONObject?>(null); var guideText by mutableStateOf<List<JSONObject>?>(null)
    // Gets the list of guides, or the guide for one app.
    fun guide(a: JSONObject? = null) { learnedNote = ""; guideApp = a; guideText = null; viewModelScope.launch { try { val r = one("guide", "app" to a?.getString("app")); if (a == null) guide = r.getJSONArray("apps").objects() else if (guideApp == a) guideText = r.getJSONArray("sections").objects() } catch (e: Throwable) { learnedNote = fail(e) } } }
    // Deletes a memory or a lesson.
    fun forget(what: String, item: String) { learnedNote = ""; viewModelScope.launch { try { one("unlearn", "what" to what, "item" to item); learned = one("learned", "id" to chat.id) } catch (e: Throwable) { learnedNote = fail(e) } } }
    var keysOpen by mutableStateOf(false); var keys by mutableStateOf<JSONObject?>(null); var keyNote by mutableStateOf(""); var keyBusy by mutableStateOf(false); var keyPick by mutableStateOf<JSONObject?>(null)
    /** Your own API keys. The laptop keeps them in its keyring; this phone never gets one back. */
    fun key(op: String?, vararg q: Pair<String, Any?>, done: (JSONObject) -> Unit = {}) { if (keyBusy) return; keyBusy = true; keyNote = ""; viewModelScope.launch { try { if (op != null) { val r = one(op, *q); done(r) }; keys = one("keys"); hello() } catch (e: Throwable) { keyNote = fail(e) } finally { keyBusy = false } } }
    // Opens a folder of the laptop.
    fun look(path: String) { looking?.cancel(); filesNote = ""; looking = viewModelScope.launch { try { val r = one("files", "path" to path, "hidden" to hidden)
        files = Listing(r.getString("path"), r.getString("show"), r.getString("up"), r.getJSONArray("items").objects().map { it.getString("name") to it.getBoolean("dir") }, r.getBoolean("more")) } catch (e: Throwable) { filesNote = fail(e) } } }
    /** Files of the laptop that go with the next message. They are used where they are: nothing is copied to the phone. */
    val picked = mutableStateListOf<Doc>(); var find by mutableStateOf("")
    // Marks a file of the laptop for the message, or takes the mark away.
    fun pick(path: String) { val x = picked.find { it.path == path }; if (x != null) picked.remove(x) else if (picked.size < 20) picked.add(Doc(path.substringAfterLast('/'), 0, path)) else filesNote = "Up to 20 files at once." }
    // Puts the marked files on the message of the open chat or task, and goes there.
    fun addPicked() { if (tab > 1) show(0); now.docs.addAll(picked.filter { p -> now.docs.none { it.path == p.path } }.take(20 - now.docs.size)); picked.clear(); find = ""; file = null; filesOpen = false; files = null }
    // Looks for files by their name, or shows the newest ones.
    fun seek(words: String) { find = words; looking?.cancel(); filesNote = ""; looking = viewModelScope.launch { try { delay(200); val r = one("files", *(if (words.isBlank()) arrayOf("recent" to true) else arrayOf("find" to words))); val l = r.getJSONArray("items").objects()
        files = Listing("", r.getString("show"), r.getString("up"), l.map { it.getString("path") to false }, false, l.map { it.getString("where") }) } catch (e: CancellationException) { throw e } catch (e: Throwable) { filesNote = fail(e) } } }
    // Shows a text file of the laptop. Other files open in an app of the phone.
    fun show(path: String) { looking?.cancel(); filesNote = ""; looking = viewModelScope.launch { try { file = one("file", "path" to path) } catch (e: Throwable) { val w = fail(e); if ("text file" in w && sharing) get(path, "open") { filesNote = it } else filesNote = w } } }  // not text: it opens in an app of the phone
    private var left = 0L
    // The app goes to the background: stops talking, and leaves the rest to the notifications.
    fun away() { visible = false; voice.quiet(); left = SystemClock.elapsedRealtime(); Hub.away(); rest() }
    // The app is open again: locks after a minute, and connects anew after a longer pause.
    fun back() { visible = true; Hub.back(app); val gone = if (left > 0) SystemClock.elapsedRealtime() - left else 0; left = 0  // counted once: turning the phone starts the screen again without having left
        if (gone > 60_000 && (guarded || chat.secret)) locked = true  // an open private chat is covered in any case
        if (gone > 20_000 && !chat.working && !code.working && !chat.sending && !code.sending && moving.isEmpty()) { link.drop(); Hub.again(app); chat.again(); code.again() } else if (gone > 20_000 && !Hub.busy) Hub.again(app) }
}

class MainActivity : ComponentActivity() {
    private val m: Model by viewModels(); private val mail: local.qwen.mail.Model by viewModels(); private var asking = false
    // The phone has a new connection, such as Wi-Fi instead of mobile data.
    private val net = object : ConnectivityManager.NetworkCallback() { override fun onAvailable(n: Network) { m.viewModelScope.launch(Dispatchers.IO + Trouble.net) { m.link.networkChanged(); mail.link.networkChanged(); Hub.poke(); withContext(Dispatchers.Main) { m.online++ } } } }
    // Starts the window: crash reports, the network watcher and the page.
    override fun onCreate(b: Bundle?) {
        Trouble.watch(this); super.onCreate(b); if (getSystemService(KeyguardManager::class.java).isDeviceSecure) m.finger = ::finger; m.visible = true; mail.open  // both are made here, on the main thread: the network watcher below runs on another one, and making them there at the same time crashed the app
        if (b == null) take(intent); enableEdgeToEdge(); if (Build.VERSION.SDK_INT >= 33) setRecentsScreenshotEnabled(false)
        getSystemService(ConnectivityManager::class.java).registerDefaultNetworkCallback(net)
        Mine.start(m.set); setContent {
            Juno {
                Surface(Modifier.fillMaxSize()) { Watching(m); val look = m.watching && m.tab == 0 && m.paired && m.chat.id != null && !m.locked && m.file == null && !m.filesOpen && !m.chat.shellOpen && !m.extrasOpen && !m.learnedOpen && !m.keysOpen; val using = m.screen.takeIf { !m.locked && m.paired && !look }; Column { using?.let { Using(m, it) }; Box(Modifier.weight(1f).then(if (using != null) Modifier.consumeWindowInsets(WindowInsets.statusBars) else Modifier)) { when { m.locked && (m.paired || mail.paired) -> Locked(::unlock); mail.open != null && m.tab == 2 -> local.qwen.mail.Reader(mail); m.file != null -> FileView(m); m.filesOpen -> Files(m); m.now.shellOpen && m.now.id != null && m.tab < 2 && !m.learnedOpen && !m.keysOpen && !m.extrasOpen -> ShellView(m.now); m.extrasOpen -> Extra(m); m.learnedOpen -> Learned(m); m.keysOpen -> Settings(m); look -> LiveView(m); else -> Main(m, mail) } } }; if (!m.locked && m.paired) Incoming(m); if (!m.locked) m.phrase?.let { AskPhrase(m, it) } }
            }
        }
    }
    /** Something shared from another app. Nothing is sent until the user picks where it goes. */
    private fun take(i: Intent?) { if (i?.action == GO) { if (i.component?.className == MainActivity::class.java.name) m.wished(i.data?.schemeSpecificPart ?: ""); i.action = null; return }; if (i == null || i.action != Intent.ACTION_SEND && i.action != Intent.ACTION_SEND_MULTIPLE) return
        @Suppress("DEPRECATION") val u = (if (i.action == Intent.ACTION_SEND_MULTIPLE) i.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM) else i.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)?.let { arrayListOf(it) })?.filterNotNull()?.filter { it.scheme == "content" && it.authority?.startsWith(packageName) != true }?.take(20) ?: emptyList()
        m.incoming.clear(); m.incoming.addAll(u.map(m::doc)); m.incomingText = if (u.isEmpty()) i.getStringExtra(Intent.EXTRA_TEXT)?.take(50_000) ?: "" else ""; i.action = null }
    // Something was shared to Juno while it was open already.
    override fun onNewIntent(i: Intent) { super.onNewIntent(i); take(i) }
    // The window ends, so it no longer watches the network.
    override fun onDestroy() { if (isFinishing || isChangingConfigurations) m.finger = null; getSystemService(ConnectivityManager::class.java).unregisterNetworkCallback(net); super.onDestroy() }
    // The window is out of sight.
    override fun onStop() { super.onStop(); if (!isChangingConfigurations) { m.away(); mail.away() } }
    // The window is in sight.
    override fun onStart() { super.onStart(); m.back(); mail.back() }
    // The window can be used. Asks for the fingerprint if it is locked, and otherwise gets the models and chats at the start.
    override fun onResume() { super.onResume(); if ((m.paired || mail.paired) && m.locked) unlock() else if (m.paired && !m.locked && m.models.isEmpty()) { m.hello(); m.now.history() } }
    // Asks for the fingerprint or the phone's code, if the phone has one.
    private fun unlock() {
        if (asking) return
        val done = { m.locked = false; if (m.paired) { if (m.models.isEmpty()) m.hello(); m.now.history() } }
        if (!getSystemService(KeyguardManager::class.java).isDeviceSecure) { done(); return }
        finger(if (m.guarded) "Unlock Juno" else "A private chat is open") { if (it) done() }
    }
    // Asks for the fingerprint or the phone's code, and tells whether it was right.
    private fun finger(title: String, then: (Boolean) -> Unit) {
        asking = true; val p = BiometricPrompt.Builder(this).setTitle(title)
        if (Build.VERSION.SDK_INT >= 30) p.setAllowedAuthenticators(BIOMETRIC_WEAK or DEVICE_CREDENTIAL) else @Suppress("DEPRECATION") p.setDeviceCredentialAllowed(true)
        p.build().authenticate(CancellationSignal(), mainExecutor, object : BiometricPrompt.AuthenticationCallback() {
            // The right fingerprint.
            override fun onAuthenticationSucceeded(r: BiometricPrompt.AuthenticationResult?) { asking = false; then(true) }
            // No fingerprint: it stays locked.
            override fun onAuthenticationError(c: Int, t: CharSequence?) { asking = false; then(false) }
        })
    }
}
