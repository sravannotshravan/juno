package local.qwen.chat

import android.app.*
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.UUID
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.takeWhile
import org.json.JSONObject

/** What goes on on the laptop: what runs, who uses the screen, and every question that waits, from any chat. It belongs to the app's process and not to its window, so it goes on listening when the app is swiped away. */
object Hub {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + Trouble.net); private var job: Job? = null; private var post: Job? = null; private var dirty = false; private val poke = Channel<Unit>(Channel.CONFLATED)
    @Volatile private var one: Link? = null; private lateinit var app: Context; private var lock: PowerManager.WakeLock? = null
    /** One connection for everything: two with the same key would push each other out. */
    fun link(c: Context): Link = one ?: synchronized(this) { one ?: Link(c.applicationContext, Store(c.applicationContext)).also { app = c.applicationContext; one = it } }
    var screen by mutableStateOf<JSONObject?>(null); var runs = listOf<JSONObject>(); private set; var asks = listOf<JSONObject>(); private set
    var there = false; private set; var watched = false; private set; var visible = false; private set; private val rung = HashSet<String>(); val mine = HashSet<String>()  // chats this phone wrote in: it hears when they are done
    val busy get() = screen != null || runs.isNotEmpty() || asks.isNotEmpty()
    // The saved choices of the app.
    private fun set(c: Context) = c.getSharedPreferences("choices", 0)
    // Whether it should keep listening in the background. On unless switched off.
    fun stay(c: Context) = set(c).getBoolean("stay", true)
    // Switches that on or off.
    fun stay(c: Context, on: Boolean) { set(c).edit().putBoolean("stay", on).apply(); if (on) listen(c) else rest() }
    // Whether a laptop is paired.
    fun paired(c: Context) = link(c).laptop != null

    /** Listens until it is told to stop. The notification comes along when it should stay on, or while something runs. */
    fun listen(c: Context) { link(c); if (!paired(c)) return; Desk.watch(app); if (stay(c) || busy) Working.start(app); if (job?.isActive == true) { poke.trySend(Unit); return }
        job = scope.launch { var wait = 1000L
            while (paired(app)) {
                try { link(app).call("watch", "calm" to true).collect { hold(); if (it.optString("t") == "now") { watched = true; there = true; wait = 1000L; seen(it) } } }
                catch (e: Throwable) { if (e is CancellationException && e !is TimeoutCancellationException) throw e; if ("needs an update" in (e.message ?: "")) { watched = false; return@launch }; if ((e as? LinkError)?.unpaired == true) { Model.live?.fail(e); off(); return@launch } }
                there = false; screen = null; show(); withTimeoutOrNull(wait) { poke.receive() }; wait = minOf(wait * 2, if (visible || runs.isNotEmpty()) 15_000L else 120_000L) } } }
    // Tries to connect right away instead of waiting.
    fun poke() { if (!there) poke.trySend(Unit) }
    /** Starts listening anew, such as after a while in the pocket, when the connection may be dead without knowing it. */
    fun again(c: Context) { job?.cancel(); job = null; there = false; listen(c) }
    /** Nothing runs any more. */
    fun rest() { if (busy || !::app.isInitialized) return; if (!stay(app) || !paired(app)) { Working.stop(app); if (!visible) { job?.cancel(); job = null } } }
    // Stops listening and removes all notifications, when the pairing ends.
    fun off() { job?.cancel(); job = null; there = false; screen = null; runs = emptyList(); asks.forEach { Working.drop(app, key(it)) }; asks = emptyList(); rung.clear(); mine.clear(); if (::app.isInitialized) Working.stop(app) }
    /** The phone may sleep, but not in the middle of something: a question would then come minutes late. */
    private fun hold() { if (visible || !busy) return; val l = lock ?: app.getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "juno:working").apply { setReferenceCounted(false) }.also { lock = it }; l.acquire(40_000) }

    // Takes over what the laptop says goes on: rings for new questions, removes answered ones, and tells about finished chats.
    private fun seen(e: JSONObject) { val was = busy; val before = runs; screen = e.optJSONObject("screen"); runs = e.optJSONArray("runs")?.objects() ?: emptyList(); val old = asks; asks = e.getJSONArray("asks").objects(); val now = asks.map(::key)
        old.map(::key).filter { it !in now }.forEach { Working.drop(app, it); rung -= it }; if (!visible) asks.forEach(::ring)
        val left = runs.map { it.getString("id") }; before.filter { it.getString("id") !in left }.forEach { if (!visible && it.getString("id") in mine) done(it) }
        if (busy && !was) Working.start(app) else if (was && !busy) { lock?.let { if (it.isHeld) it.release() }; Model.live?.rest() ?: rest() }; if (was != busy) Desk.soon(app); show() }
    // What tells one question from another. The second of two questions counts as a new one.
    private fun key(x: JSONObject) = x.optJSONObject("ask")?.let { it.getString("id") + it.getString("title") } ?: x.getJSONObject("form").getString("id")
    // Shows a question as a notification with its answers as buttons. Each one only once.
    private fun ring(x: JSONObject) { if (!rung.add(key(x))) return; val a = x.optJSONObject("ask"); val send = { d: String -> JSONObject().put("op", "decide").put("ask", a!!.getString("id")).put("decision", d) }
        if (a != null) { val more = a.word("more", ""); Working.ask(app, key(x), a.getString("title") + "?", a.getString("what").take(500), listOfNotNull(if (a.optJSONObject("words")?.optBoolean("proof") == true) null else Working.Act(a.word("yes", "Allow"), send("once")), if (more.isEmpty()) null else Working.Act(more, send("full")), Working.Act(a.word("no", "Don't allow"), send("reject"))), true); return }
        val f = x.getJSONObject("form"); val l = f.getJSONArray("fields").objects().filter { !it.optBoolean("hidden") }; val q = l.singleOrNull(); val o = q?.optJSONArray("options")?.objects() ?: emptyList(); val kind = q?.optString("type") ?: ""  // one question with a few answers: straight from the notification. Anything else in the app
        val acts = if (q != null && kind != "multiselect" && o.size in 1..3) o.map { v -> Working.Act(v.optString("label").ifEmpty { v.optString("value") }.take(28), JSONObject().put("op", "answer").put("form", f.getString("id")).put("answer", JSONObject().put(q.getString("key"), v.get("value")))) } else emptyList()
        Working.ask(app, key(x), q?.optString("description")?.ifEmpty { null } ?: f.getString("title"), if (o.isEmpty()) "Open Juno to answer." else o.joinToString("\n") { "• " + it.optString("label").ifEmpty { it.optString("value") } }, acts, true) }
    /** The answer as a notification, with what you can pick on its card, or room to write back. */
    private fun done(x: JSONObject) { val i = x.getString("id"); val mode = x.optString("mode", "chat"); scope.launch {
        var l = listOf<JSONObject>(); var st: JSONObject? = null
        try { withTimeout(20_000) { link(app).call("follow", "mode" to mode, "id" to i).takeWhile { if (it.optString("t") == "all") l = it.getJSONArray("items").objects(); if (it.optString("t") == "state") st = it; st == null }.collect { } } } catch (e: Throwable) { if (e is CancellationException && e !is TimeoutCancellationException) throw e }
        if (visible || st?.optBoolean("busy") == true) return@launch; val turn = l.subList(l.indexOfLast { it.optString("k") == "user" } + 1, l.size); if (turn.lastOrNull()?.let { it.optString("k") == "note" && it.optString("text").startsWith("Stopped") } == true) return@launch
        val open = st != null && st?.optJSONArray("shut")?.strings()?.contains("private") != true  // of a private chat, only that it is done
        val t = turn.lastOrNull { it.optString("k") == "text" }?.optString("text")?.trim()?.takeIf { open } ?: ""; val card = turn.lastOrNull { open && it.optJSONObject("card")?.optString("kind") == "options" }?.getJSONObject("card"); val pick = card?.optJSONArray("items")?.objects()?.take(2)?.map { it.getString("title") } ?: emptyList()
        val say = { s: String -> JSONObject().put("op", "say").put("mode", mode).put("id", i).put("text", s).put("model", st?.optString("model") ?: "") }
        Working.ask(app, "done$i", x.optString("title").ifEmpty { "Juno" }, t.ifEmpty { if (open) "Juno has finished." else "Open Juno to read the answer." }.replace("**", "").take(600), if (st == null) emptyList() else pick.map { Working.Act(it.take(28), say("I'd like this one: $it")) } + Working.Act("Reply", say(""), true), false) } }
    // The app is out of sight: from now on questions come as notifications.
    fun away() { visible = false; if (!::app.isInitialized) return; asks.forEach(::ring); show() }  // also what was already on the screen and not answered yet
    // The app is open: removes the notifications, because everything is on its screen.
    fun back(c: Context) { visible = true; link(c); rung.clear(); Working.clear(app); listen(c); show() }
    /** Brings the notification up to date, at most once a second. */
    private fun show() { if (!Working.on) return; dirty = true; if (post?.isActive != true) post = scope.launch { while (dirty) { dirty = false; Working.show(app); delay(1000) } } }
}

/** Shows what Juno is doing as a live notification, and keeps the connection open meanwhile. */
class Working : Service() {
    // Nothing else may connect to this part.
    override fun onBind(i: Intent?): IBinder? = null
    // Android started this part: shows the notification right away, as Android demands, then ends if it is no longer wanted.
    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        try { startForeground(1, live(this), ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE); up = true } catch (e: Exception) { stopSelf(); return START_NOT_STICKY }
        if (!on || !Hub.paired(this)) { stopSelf(); return START_NOT_STICKY }  // stopped again before it had started
        if (i == null) Hub.listen(this); return START_STICKY
    }
    // Remembers whether it should run.
    override fun onCreate() { super.onCreate(); on = on || Hub.stay(this) }
    // It ended, so it can be started again.
    override fun onDestroy() { on = false; up = false; last = ""; super.onDestroy() }
    /** One button of a notification: what it says and what it sends to the laptop. With type, you write the answer there. */
    class Act(val label: String, val send: JSONObject, val type: Boolean = false) { val stops get() = send.optString("op") == "stop" || send.optString("op") == "bench" && send.optString("do") == "stop" }
    companion object {
        var on = false; private set; private var up = false; private var last = ""
        // Android's list of notifications.
        private fun all(c: Context) = c.getSystemService(NotificationManager::class.java)
        // The basis of every notification: its kind, words, icon, and what a tap opens.
        private fun build(c: Context, channel: String, title: String, text: String, quiet: Boolean): Notification.Builder {
            all(c).createNotificationChannel(when (channel) { "working" -> NotificationChannel(channel, "What Juno is doing", NotificationManager.IMPORTANCE_LOW); "still" -> NotificationChannel(channel, "Connected in the background", NotificationManager.IMPORTANCE_MIN); "asks" -> NotificationChannel(channel, "Questions from Juno", NotificationManager.IMPORTANCE_HIGH); else -> NotificationChannel(channel, "Job updates", NotificationManager.IMPORTANCE_HIGH) }.apply { if (channel == "working" || channel == "still") setShowBadge(false) })
            val open = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE)
            return Notification.Builder(c, channel).setSmallIcon(R.drawable.ic_note).setContentTitle(title).setContentText(text).setContentIntent(open).setAutoCancel(!quiet).setOngoing(quiet)
        }
        // A simple notification.
        private fun note(c: Context, channel: String, text: String, quiet: Boolean) = build(c, channel, "Juno", text, quiet).build()
        /** What Juno is doing now. While it works or waits for you, Android 16 and later show it as a live update: at the top, on the lock screen and as a chip in the status bar. */
        private fun live(c: Context): Notification = try { now(c) } catch (e: Exception) { note(c, "working", "Connected to your laptop", true) }  // a maker's own Android may refuse a part of it
        private val MAKER = Build.MANUFACTURER.lowercase()
        // The live notification: the step, the one before, the time and the progress, or the question that waits.
        private fun now(c: Context): Notification { val n = Hub.asks.size; val s = Hub.screen; val r = Hub.runs.firstOrNull { s != null && it.optString("id") == s.optString("id") } ?: Hub.runs.firstOrNull(); val doing = s?.optString("doing") ?: r?.optString("doing") ?: ""
            if (n == 0 && r == null && s == null) return build(c, "still", if (Hub.there) "Juno is ready" else "Juno is looking for your laptop", if (Hub.there) "Connected. You hear when it needs you." else "It has to be on, awake and online.", true).setShowWhen(false).build()
            val q = Hub.asks.firstOrNull(); val chat = q?.optString("chat") ?: s?.optString("title") ?: r?.optString("title") ?: ""; val others = Hub.runs.size - 1
            val b = if (n > 0) build(c, "working", if (n == 1) "Juno needs your answer" else "Juno has $n questions", q?.optJSONObject("ask")?.let { it.optString("title") + if (chat.isEmpty()) "" else ", in “${chat.take(40)}”" } ?: q?.optJSONObject("form")?.optString("title") ?: "", true)
                else { val part = r?.optDouble("part", 0.0) ?: 0.0; val last = r?.optString("last") ?: ""  // the step itself is the headline: it is all that a chip, an island or the Now Bar has room for
                    build(c, "working", doing.trimEnd('…').ifEmpty { "Working" }, if (part > 0) "${Math.round(part * 100)}% done" + if (doing.startsWith("Compacting") || doing.startsWith("Summing up")) ". Then it goes on where it was." else "" else if (last.isNotEmpty()) "Before: $last" else if (s != null) "Juno is using the screen" else "Juno is on it", true).apply {
                        if (Build.VERSION.SDK_INT >= 36) setStyle(Notification.ProgressStyle().apply { if (part > 0) { setProgressSegments(listOf(Notification.ProgressStyle.Segment(100))); setProgress(Math.round(part * 100).toInt()) } else setProgressIndeterminate(true) }.setProgressTrackerIcon(Icon.createWithResource(c, R.drawable.ic_note))) else setProgress(100, Math.round(part * 100).toInt(), part <= 0) } }
            b.setSubText(listOfNotNull((r?.optInt("step") ?: 0).takeIf { it > 0 && n == 0 }?.let { "step ${it + 1}" }, if (others > 0) "$others more" else null).joinToString(" · ").ifEmpty { null }); val since = r?.optLong("since") ?: 0
            if (since > 0) b.setWhen(since * 1000).setShowWhen(true).setUsesChronometer(true) else b.setShowWhen(false)
            if (Build.VERSION.SDK_INT >= 36) { if (n > 0) b.setShortCriticalText("Answer") else if (MAKER in setOf("xiaomi", "redmi", "poco", "oppo", "oneplus", "realme", "vivo", "iqoo")) b.setShortCriticalText(if ((r?.optDouble("part", 0.0) ?: 0.0) > 0) "${Math.round(r!!.optDouble("part") * 100)}%" else if ((r?.optInt("step") ?: 0) > 0) "Step ${r!!.optInt("step") + 1}" else "Working")  // their islands show this text and never the clock
                b.addExtras(android.os.Bundle().apply { putBoolean("android.requestPromotedOngoing", true); putBoolean("android.ongoingActivityNoti.automation", true) }) }  // the second one lets it into Samsung's Now Bar, which otherwise only takes apps from Samsung's own list. Others ignore it
            if (MAKER == "honor") c.getDrawable(R.drawable.ic_note)?.let { d -> val m = android.graphics.Bitmap.createBitmap(96, 96, android.graphics.Bitmap.Config.ARGB_8888); d.setBounds(0, 0, 96, 96); d.draw(android.graphics.Canvas(m)); b.setSmallIcon(Icon.createWithBitmap(m)) }  // its island turns other icons grey
            val id = s?.optString("id") ?: r?.optString("id") ?: ""; if (id.isNotEmpty()) b.addAction(act(c, "live", 0, Act("Stop", if (s?.optBoolean("test") == true) JSONObject().put("op", "bench").put("do", "stop") else JSONObject().put("op", "stop").put("mode", r?.optString("mode") ?: "chat").put("id", id))))
            return b.setColor(0xFFE2980C.toInt()).setOnlyAlertOnce(true).setVisibility(Notification.VISIBILITY_PRIVATE).setPublicVersion(build(c, "working", "Juno", if (n > 0) "Juno has a question for you" else "Working on your laptop", true).build()).setForegroundServiceBehavior31().build() }
        // Has newer Androids show the notification at once.
        private fun Notification.Builder.setForegroundServiceBehavior31() = apply { if (Build.VERSION.SDK_INT >= 31) setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE) }
        // Brings the notification up to date, if something changed.
        fun show(c: Context) { if (!on) return; val k = listOf(Hub.there, Hub.asks.toString(), Hub.runs.toString(), Hub.screen?.toString()).toString(); if (k == last) return; last = k; try { all(c).notify(1, live(c)) } catch (e: Exception) { } }
        // Starts listening in the background.
        fun start(c: Context) { if (on) return; on = true; try { c.startForegroundService(Intent(c, Working::class.java)) } catch (e: Exception) { on = false } }
        // Stops it, but only once it really runs. Android would end the whole app otherwise.
        fun stop(c: Context) { if (!on) return; on = false; if (up) c.stopService(Intent(c, Working::class.java)) }  // not before it really runs: Android ends the whole app then. It sees by itself that it is not wanted
        // Shows a short message as a notification.
        fun tell(c: Context, text: String) { all(c).notify(2, note(c, "updates", text, false)) }
        // One button of a notification, with room to write if it is for an answer. Works only on the unlocked phone, except Stop.
        private fun act(c: Context, key: String, n: Int, a: Act): Notification.Action { val i = Intent(c, Reply::class.java).setAction("reply.$key.$n").putExtra("key", key).putExtra("send", a.send.toString())
            val p = PendingIntent.getBroadcast(c, 0, i, PendingIntent.FLAG_UPDATE_CURRENT or if (a.type) { if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0 } else PendingIntent.FLAG_IMMUTABLE)
            val x = Notification.Action.Builder(null, a.label, p); if (a.type) x.addRemoteInput(RemoteInput.Builder("text").setLabel("Your answer").build()); if (Build.VERSION.SDK_INT >= 31) x.setAuthenticationRequired(!a.stops); return x.build() }
        /** A question or a result, with its answers as buttons. What it is about shows only on an unlocked phone, and the buttons need the unlocked phone too. */
        fun ask(c: Context, key: String, title: String, text: String, acts: List<Act>, asks: Boolean) {
            val b = build(c, if (asks) "asks" else "updates", title, text, false).setStyle(Notification.BigTextStyle().bigText(text)).setVisibility(Notification.VISIBILITY_PRIVATE).setPublicVersion(note(c, if (asks) "asks" else "updates", if (asks) "Juno has a question for you" else "Your laptop has finished", false)).setOnlyAlertOnce(!asks)
            if (asks) b.setCategory(Notification.CATEGORY_REMINDER); acts.take(3).forEachIndexed { n, a -> b.addAction(act(c, key, n, a)) }
            all(c).notify(key, 3, b.build())
        }
        // Removes a question that was answered.
        fun drop(c: Context, key: String) = all(c).cancel(key, 3)
        /** The app is open: everything is on its screen now. */
        fun clear(c: Context) { all(c).cancel(2); all(c).activeNotifications.filter { it.id == 3 }.forEach { all(c).cancel(it.tag, 3) } }
    }
}

/** A button on a notification was tapped. */
class Reply : BroadcastReceiver() {
    // A button of a notification was tapped: sends the answer to the laptop.
    override fun onReceive(c: Context, i: Intent) { val key = i.getStringExtra("key") ?: return; val q = JSONObject(i.getStringExtra("send") ?: return)
        if (c.getSystemService(KeyguardManager::class.java).isDeviceLocked && !(q.optString("op") == "stop" || q.optString("op") == "bench" && q.optString("do") == "stop")) { Working.tell(c, "Unlock your phone first, then answer in Juno"); return }
        val said = RemoteInput.getResultsFromIntent(i)?.getCharSequence("text")?.toString()?.trim(); if (said != null) { if (said.isEmpty()) return; q.put("text", said) }
        if (q.optString("op") == "say") { q.put("nonce", UUID.randomUUID().toString()); Hub.mine += q.optString("id") }; val op = q.remove("op") as String; Working.drop(c, key); val wait = goAsync(); val m = Model.live
        CoroutineScope(Dispatchers.Main).launch { try { withTimeout(9_000) { Hub.link(c).call(op, *q.keys().asSequence().map { it to q.get(it) }.toList().toTypedArray()).collect { } }; if (op == "say") m?.follow(q.optString("id")) }
            catch (e: Throwable) { Working.tell(c, (e as? LinkError)?.message ?: "Your answer did not reach the laptop. Open Juno and try again.") } finally { wait.finish() } } }
}

/** After the phone was restarted, or the app updated: goes on listening. */
class Boot : BroadcastReceiver() { override fun onReceive(c: Context, i: Intent) { if (i.action in setOf(Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED) && Hub.paired(c) && Hub.stay(c)) Hub.listen(c) } }
