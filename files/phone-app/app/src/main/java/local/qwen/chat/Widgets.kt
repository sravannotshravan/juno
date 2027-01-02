package local.qwen.chat

import android.app.PendingIntent
import android.appwidget.*
import android.content.*
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.net.Uri
import android.os.*
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.json.*

// ---------- the widgets for the home screen. They are drawn by the launcher, so they are made of plain parts, in the colours the user chose ----------
const val GO = "local.qwen.GO"
/** The colours for the day and for the night, also when the app itself isn't open. From Android 12 on the launcher gets both and switches by itself. */
private class Paints(c: Context) { init { Mine.start(c.getSharedPreferences("choices", 0)) }
    private val day = Mine.four(false); private val night = Mine.four(true); private val dark = c.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
    // Gives a picture or a text one of the colours.
    private fun on(v: RemoteViews, id: Int, how: String, c: (Paint4) -> Color) = if (Build.VERSION.SDK_INT >= 31) v.setColorInt(id, how, c(day).toArgb(), c(night).toArgb()) else v.setInt(id, how, c(if (dark) night else day).toArgb())
    // A picture in one colour.
    fun tint(v: RemoteViews, id: Int, c: (Paint4) -> Color) = on(v, id, "setColorFilter", c)
    // A text in one colour.
    fun text(v: RemoteViews, id: Int, c: (Paint4) -> Color) = on(v, id, "setTextColor", c)
    // The bar of a reading, and what is behind it. Older phones keep the colours of the layout.
    fun bar(v: RemoteViews, id: Int, c: (Paint4) -> Color) { if (Build.VERSION.SDK_INT >= 31) { val l = { x: Color -> ColorStateList.valueOf(x.toArgb()) }; v.setColorStateList(id, "setProgressTintList", l(c(day)), l(c(night))); v.setColorStateList(id, "setProgressBackgroundTintList", l(day.line), l(night.line)) } } }
// Opens the app at a certain place.
private fun open(c: Context, where: String) = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java).setAction(GO).setData(Uri.parse("juno:$where")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
// The same widget in several sizes. The launcher takes the biggest that fits, and older ones get the middle one.
private fun sizes(c: Context, m: AppWidgetManager, ids: IntArray, l: List<Triple<Float, Float, Int>>, old: Int, fill: RemoteViews.() -> Unit) { val make = { r: Int -> RemoteViews(c.packageName, r).apply(fill) }
    val v = if (Build.VERSION.SDK_INT >= 31) RemoteViews(l.associate { (w, h, r) -> SizeF(w, h) to make(r) }) else make(old); ids.forEach { m.updateAppWidget(it, v) } }
// Which of these widgets are on the home screen.
private fun ids(c: Context, k: Class<*>): IntArray = AppWidgetManager.getInstance(c).getAppWidgetIds(ComponentName(c, k))
/** Draws both widgets anew, such as after another theme was picked. */
fun widgets(c: Context) { AskWidget.draw(c); Desk.draw(c) }
/** Asks the launcher to put a widget on the home screen. The user says yes there. */
fun pin(c: Context, k: Class<*>) { val m = AppWidgetManager.getInstance(c); if (!m.isRequestPinAppWidgetSupported || !m.requestPinAppWidget(ComponentName(c, k), null, null)) android.widget.Toast.makeText(c, "Hold an empty place on your home screen, then pick Widgets, Juno", android.widget.Toast.LENGTH_LONG).show() }

/** The box to ask something, the microphone, and buttons for the rest. Typing itself happens in the app: a widget can't have a text field. */
class AskWidget : AppWidgetProvider() {
    // The launcher wants it drawn.
    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) = draw(c)
    companion object { private val B = listOf(Triple("photo", R.id.b_photo, R.id.i_photo) to R.id.t_photo, Triple("files", R.id.b_files, R.id.i_files) to R.id.t_files, Triple("code", R.id.b_code, R.id.i_code) to R.id.t_code, Triple("mail", R.id.b_mail, R.id.i_mail) to R.id.t_mail, Triple("laptop", R.id.b_laptop, R.id.i_laptop) to R.id.t_laptop,
            Triple("picture", R.id.b_picture, R.id.i_picture) to R.id.t_picture, Triple("shot", R.id.b_shot, R.id.i_shot) to R.id.t_shot, Triple("shell", R.id.b_shell, R.id.i_shell) to R.id.t_shell, Triple("skills", R.id.b_skills, R.id.i_skills) to R.id.t_skills, Triple("settings", R.id.b_settings, R.id.i_settings) to R.id.t_settings)
        // Draws it in all its sizes.
        fun draw(c: Context) { val l = ids(c, AskWidget::class.java); if (l.isEmpty()) return; val p = Paints(c)
            sizes(c, AppWidgetManager.getInstance(c), l, listOf(Triple(150f, 40f, R.layout.w_ask_1), Triple(220f, 118f, R.layout.w_ask_2), Triple(220f, 190f, R.layout.w_ask_3)), R.layout.w_ask_2) {
                p.tint(this, R.id.back) { it.bg }; p.tint(this, R.id.box) { it.up }; p.tint(this, R.id.star) { it.gold }; p.text(this, R.id.hint) { it.soft }; p.tint(this, R.id.talk) { it.ink }; setOnClickPendingIntent(R.id.ask, open(c, "ask")); setOnClickPendingIntent(R.id.talk, open(c, "talk"))
                B.forEach { (b, t) -> p.tint(this, b.third) { it.ink }; p.text(this, t) { it.soft }; setOnClickPendingIntent(b.second, open(c, b.first)) } } } }
}

/** The laptop: the model with Load or Unload, and how busy everything is. */
class DeskWidget : AppWidgetProvider() {
    // The launcher wants it drawn: first with what is known, then with new readings.
    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) { Desk.draw(c); later(c) { Desk.read(c) } }
    // A button was tapped.
    override fun onReceive(c: Context, i: Intent) { when (i.action) { "again" -> later(c) { Desk.live(c, 30_000) }; "prev" -> Desk.turn(c, -1); "next" -> Desk.turn(c, 1); "load", "unload" -> later(c) { Desk.change(c, i.action!!) }; else -> super.onReceive(c, i) } }
    // Does something that takes longer. Android gives a tap about ten seconds; after that it goes on as long as the app is alive, which it is while it listens for questions.
    private fun later(c: Context, f: suspend () -> Unit) { val p = goAsync(); val job = Desk.go(f); Desk.scope.launch { withTimeoutOrNull(9000) { job.join() }; try { p.finish() } catch (e: IllegalStateException) { } } }
}
/** What the laptop widget knows, and how it finds out. Only the last readings are kept on the phone. */
object Desk {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default + Trouble.net); private var job: Job? = null; private var hearing: BroadcastReceiver? = null; private var beat: Job? = null
    // The last readings, as they were saved.
    private fun set(c: Context) = c.getSharedPreferences("widget", 0)
    // What the laptop said last, or nothing yet.
    private fun last(c: Context) = try { JSONObject(set(c).getString("last", "{}")!!) } catch (e: JSONException) { JSONObject() }
    // Changes some of it, and draws it.
    private fun keep(c: Context, vararg q: Pair<String, Any?>) { set(c).edit().putString("last", last(c).apply { q.forEach { (k, v) -> put(k, v ?: JSONObject.NULL) } }.toString()).apply(); draw(c) }
    // Whether there is such a widget, and somebody could see it.
    private fun seen(c: Context) = ids(c, DeskWidget::class.java).isNotEmpty() && c.getSystemService(PowerManager::class.java).isInteractive
    // Starts something new, and stops what was still going on.
    fun go(f: suspend () -> Unit): Job { job?.cancel(); return scope.launch { f() }.also { job = it } }
    /** While the app listens in the background: new readings once a minute and when the screen goes on, and only if the widget is there. */
    fun watch(c: Context) { val a = c.applicationContext; if (beat?.isActive == true) return
        if (hearing == null) hearing = object : BroadcastReceiver() {
            // The screen went on.
            override fun onReceive(x: Context, i: Intent) { soon(a) } }.also { a.registerReceiver(it, IntentFilter(Intent.ACTION_SCREEN_ON)) }
        beat = scope.launch { while (true) { delay(60_000); if (seen(a) && job?.isActive != true) go { read(a) } } } }
    /** Something has changed on the laptop, so the model may have, too. */
    fun soon(c: Context) { if (seen(c) && job?.isActive != true) go { delay(1500); read(c) } }
    /** Asks the laptop once. Says so if it can't be reached, and keeps the old readings. */
    suspend fun read(c: Context) { val l = Hub.link(c); if (l.laptop == null) { keep(c, "note" to "Pair with your laptop first"); return }
        try { withTimeout(25_000) { val m = l.call("models").last(); val s = l.call("stats").first(); val card = s.getJSONArray("cards").objects().associateBy { it.getString("id") }
            // One line of a card.
            fun row(id: String, n: String) = card[id]?.getJSONArray("rows")?.let { a -> (0 until a.length()).map { a.getJSONArray(it) }.find { it.getString(0) == n } }
            val nv = card.keys.filter { it.startsWith("nv") }.minOrNull() ?: "nv0"; val sleeps = card[nv]?.optString("value") == "Asleep"; val mem = row(nv, "Memory")
            val more = listOfNotNull(row("cpu", "Temperature")?.getString(1)?.let { "CPU $it" }, row(nv, "Temperature")?.getString(1)?.let { "GPU $it" }, card["bat"]?.optString("value")?.let { "Battery $it" }, row("disk", "Free")?.getString(1)?.let { "$it free" }).filter { "--" !in it }.joinToString(" · ")
            keep(c, "at" to System.currentTimeMillis(), "note" to "", "now" to m.word("now"), "loaded" to m.word("loaded"), "loading" to m.word("loading"), "trouble" to m.word("trouble"), "models" to JSONArray(m.getJSONArray("models").objects().map { JSONObject().put("id", it.getString("id")).put("name", it.getString("name")) }),
                "cpu" to card["cpu"]?.optString("value"), "ram" to card["ram"]?.optString("value"), "gpu" to if (sleeps) "Asleep" else card[nv]?.optString("value"), "vram" to if (sleeps) "Asleep" else mem?.getString(1)?.replace(" GB", "")?.replace(" of ", "/")?.plus(" GB"), "full" to (mem?.optDouble(2, .0) ?: .0), "more" to more) } }
        catch (e: Throwable) { if (e is CancellationException && e !is TimeoutCancellationException) throw e; keep(c, "note" to if (e is LinkError && e.unpaired) "Pair with your laptop first" else "Not reachable") } }
    /** Reads again and again for a while, so that one can watch. */
    suspend fun live(c: Context, ms: Long) { val end = SystemClock.elapsedRealtime() + ms; keep(c, "live" to true); try { do { read(c); delay(900) } while (SystemClock.elapsedRealtime() < end && last(c).optString("note").isEmpty() && seen(c)) } finally { keep(c, "live" to false) } }
    // Loads the model that is shown, or unloads, and watches until it is done. The laptop says no while a model works.
    suspend fun change(c: Context, what: String) { val d = last(c); val m = pick(d); val now = d.optString("now"); if (now != "idle" && now != "none" && now.isNotEmpty() || what == "load" && m == null) return; keep(c, "now" to if (what == "load") "loading" else "unloading", "loading" to if (what == "load") m!!.getString("id") else "")
        try { withTimeout(60_000) { Hub.link(c).call("model_do", *(if (what == "load") arrayOf("do" to what, "model" to m!!.getString("id")) else arrayOf<Pair<String, Any?>>("do" to what))).collect { } } } catch (e: Throwable) { if (e is CancellationException && e !is TimeoutCancellationException) throw e; read(c); if (last(c).optString("note").isEmpty()) keep(c, "trouble" to (e.message?.takeIf { e is LinkError } ?: "That didn't work. Try again.")); return }
        val end = SystemClock.elapsedRealtime() + 180_000; do { delay(700); read(c) } while (last(c).optString("now") in setOf("loading", "unloading") && SystemClock.elapsedRealtime() < end && last(c).optString("note").isEmpty()) }
    // The model that is shown: the one the user turned to, or the loaded one, or the one used last.
    private fun pick(d: JSONObject): JSONObject? { val l = d.optJSONArray("models")?.objects() ?: return null; val w = d.word("loading").ifEmpty { d.optString("pick").ifEmpty { d.word("loaded").ifEmpty { d.optString("was") } } }; return l.find { it.getString("id") == w } ?: l.firstOrNull() }
    // Turns to the next model, or the one before. Nothing is loaded by that.
    fun turn(c: Context, by: Int) { val d = last(c); val l = d.optJSONArray("models")?.objects() ?: return; if (l.isEmpty() || d.optString("now") in setOf("loading", "unloading")) return; val at = l.indexOfFirst { it.getString("id") == pick(d)?.getString("id") }; keep(c, "pick" to l[(at + by + l.size) % l.size].getString("id"), "trouble" to "") }
    // Draws it in all its sizes, from what is known.
    fun draw(c: Context) { val l = ids(c, DeskWidget::class.java); if (l.isEmpty()) return; val p = Paints(c); var d = last(c); val up = d.word("loaded"); val now = d.optString("now"); val note = d.optString("note")
        if (up.isNotEmpty() && up != d.optString("was")) { d = d.put("was", up).put("pick", ""); set(c).edit().putString("last", d.toString()).apply() }
        val m = pick(d); val on = m != null && m.getString("id") == up; val busy = now in setOf("loading", "unloading", "working", "picture"); val at = d.optLong("at").let { if (it == 0L) "" else java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date(it)) }
        val other = if (!on && up.isNotEmpty()) d.optJSONArray("models")?.objects()?.find { it.getString("id") == up }?.getString("name")?.let { "$it is loaded" } else null
        val say = note.ifEmpty { d.optString("trouble").ifEmpty { when (now) { "loading" -> "Loading, up to a minute"; "unloading" -> "Unloading"; "working" -> "Working on an answer"; "picture" -> "Making a picture or video"; "idle" -> other ?: "Loaded and ready"; "none" -> "Not loaded"; else -> "Reading your laptop…" } } } + if (at.isEmpty() || now.isEmpty()) "" else if (note.isNotEmpty()) " · last $at" else if (d.optBoolean("live")) " · live" else " · $at"
        val bad = note.isNotEmpty() || d.optString("trouble").isNotEmpty(); val able = m != null && !busy && note.isEmpty(); val live = d.optBoolean("live"); val act = { a: String -> PendingIntent.getBroadcast(c, 0, Intent(c, DeskWidget::class.java).setAction(a), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT) }
        sizes(c, AppWidgetManager.getInstance(c), l, listOf(Triple(130f, 100f, R.layout.w_desk_1), Triple(240f, 140f, R.layout.w_desk_2), Triple(240f, 215f, R.layout.w_desk_3)), R.layout.w_desk_2) {
            p.tint(this, R.id.back) { it.bg }; p.tint(this, R.id.star) { if (up.isEmpty()) it.soft else it.gold }; setTextViewText(R.id.name, m?.getString("name") ?: "My laptop"); p.text(this, R.id.name) { it.ink }; setTextViewText(R.id.state, say); p.text(this, R.id.state) { if (bad) it.scheme().error else it.soft }; p.tint(this, R.id.again) { if (live) it.gold else it.soft }
            val text = when (now) { "loading" -> "Loading…"; "unloading" -> "Unloading…"; else -> if (on) "Unload" else if (up.isNotEmpty()) "Load instead" else "Load" }; p.tint(this, R.id.pill) { if (!able) it.up2 else if (on) it.up else it.fill }; setTextViewText(R.id.word, text); p.text(this, R.id.word) { if (!able) it.soft else if (on) it.ink else it.on }; setOnClickPendingIntent(R.id.act, if (able) act(if (on) "unload" else "load") else act("again"))
            for ((i, a) in listOf(R.id.prev to "prev", R.id.next to "next", R.id.again to "again")) { setOnClickPendingIntent(i, act(a)); if (i != R.id.again) p.tint(this, i) { if (busy) it.soft else it.ink } }; setOnClickPendingIntent(R.id.open, open(c, "laptop")); setViewVisibility(R.id.more, if (d.optString("more").isEmpty()) View.GONE else View.VISIBLE); setTextViewText(R.id.more, d.optString("more")); p.text(this, R.id.more) { it.soft }
            val share = { k: String -> d.word(k).removeSuffix("%").toFloatOrNull()?.toInt() ?: 0 }
            for ((g, n) in listOf(Triple(R.id.l_cpu, R.id.v_cpu, R.id.p_cpu) to ("cpu" to share("cpu")), Triple(R.id.l_ram, R.id.v_ram, R.id.p_ram) to ("ram" to share("ram")), Triple(R.id.l_gpu, R.id.v_gpu, R.id.p_gpu) to ("gpu" to share("gpu")), Triple(R.id.l_vram, R.id.v_vram, R.id.p_vram) to ("vram" to (d.optDouble("full", .0) * 100).toInt()))) {
                p.text(this, g.first) { it.soft }; setTextViewText(g.second, d.word(n.first).ifEmpty { "–" }); p.text(this, g.second) { if (note.isEmpty()) it.ink else it.soft }; setProgressBar(g.third, 100, n.second, false)
                p.bar(this, g.third) { if (note.isNotEmpty()) it.soft else if (n.second >= 90) it.scheme().error else it.fill } } } }
}
