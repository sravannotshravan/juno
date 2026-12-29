package local.qwen.chat

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.os.Build
import java.io.File
import kotlinx.coroutines.CoroutineExceptionHandler

/** When the app crashes, it writes down where, and tells the laptop the next time it is open. Only the place in the program and the kind of error, never a chat. It goes nowhere else. */
object Trouble {
    private var on = false
    // Where a crash is written down until the laptop has heard of it.
    private fun file(c: Context) = File(c.filesDir, "crash.txt")
    // The version of the app and of Android, the phone and the time.
    private fun head() = "Juno ${BuildConfigs.version}, Android ${Build.VERSION.RELEASE}, ${Build.MANUFACTURER} ${Build.MODEL}, ${java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US).format(java.util.Date())}"
    // The error and the places in the program that led to it, without anything from a chat.
    private fun trace(e: Throwable): String { val o = StringBuilder(); var x: Throwable? = e; var n = 0
        while (x != null && n++ < 4) { o.append(if (n > 1) "caused by " else "").append(x.javaClass.name).append(": ").append((x.message ?: "").replace('\n', ' ').take(200)).append('\n'); x.stackTrace.take(28).forEach { o.append("  ").append(it).append('\n') }; x = x.cause }
        return o.toString() }
    // From now on every crash is written down before the app ends.
    fun watch(c: Context) { if (on) return; on = true; val a = c.applicationContext; BuildConfigs.version = try { a.packageManager.getPackageInfo(a.packageName, 0).versionName ?: "" } catch (e: Exception) { "" }
        val before = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e -> try { file(a).writeText(head() + ", " + t.name + "\n" + trace(e)) } catch (x: Throwable) { }; before?.uncaughtException(t, e) } }
    /** For what may fail without anybody missing it. */
    val net = CoroutineExceptionHandler { _, _ -> }
    /** Also what Android itself wrote down about earlier ends of the app, such as a crash inside a library or a freeze. */
    suspend fun tell(c: Context, send: suspend (String) -> Unit) { try {
        val f = file(c); if (f.exists()) { send(f.readText().take(12_000)); f.delete() }
        if (Build.VERSION.SDK_INT >= 30) { val set = c.getSharedPreferences("choices", 0); val seen = set.getLong("ends", 0)
            val l = c.getSystemService(ActivityManager::class.java).getHistoricalProcessExitReasons(c.packageName, 0, 8).filter { it.timestamp > seen && it.reason in setOf(ApplicationExitInfo.REASON_CRASH, ApplicationExitInfo.REASON_CRASH_NATIVE, ApplicationExitInfo.REASON_ANR, ApplicationExitInfo.REASON_INITIALIZATION_FAILURE, ApplicationExitInfo.REASON_LOW_MEMORY, ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE) }
            if (l.isNotEmpty()) { send(head() + "\n" + l.joinToString("\n") { x -> val more = if (x.reason == ApplicationExitInfo.REASON_ANR) try { x.traceInputStream?.bufferedReader()?.use { r -> r.lineSequence().dropWhile { "\"main\"" !in it }.take(40).joinToString("\n") } ?: "" } catch (e: Exception) { "" } else ""
                "ended ${java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US).format(java.util.Date(x.timestamp))}: reason ${x.reason}, status ${x.status}, importance ${x.importance}, memory ${x.pss / 1024} MB, ${(x.description ?: "").take(400)}\n$more" }.take(12_000)); set.edit().putLong("ends", l.maxOf { it.timestamp }).apply() } }
    } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Throwable) { } }  // an older laptop doesn't know it: it is kept for the next time
}
object BuildConfigs { var version = "" }
