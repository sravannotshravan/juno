package local.qwen.chat

import android.app.*
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import java.util.UUID
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.collect
import org.json.JSONObject

/** Keeps the connection open while a job runs on the laptop, so the app can tell you when it is done or needs an answer. */
class Working : Service() {
    override fun onBind(i: Intent?): IBinder? = null
    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        startForeground(1, note(this, "working", "Working on your laptop", true), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC); return START_NOT_STICKY
    }
    override fun onTimeout(id: Int, type: Int) { stopSelf() }
    /** One button of a notification: what it says and what it sends to the laptop. With type, you write the answer there. */
    class Act(val label: String, val send: JSONObject, val type: Boolean = false)
    companion object {
        private fun all(c: Context) = c.getSystemService(NotificationManager::class.java)
        private fun build(c: Context, channel: String, title: String, text: String, quiet: Boolean): Notification.Builder {
            all(c).createNotificationChannel(when (channel) { "working" -> NotificationChannel(channel, "Job running", NotificationManager.IMPORTANCE_LOW); "asks" -> NotificationChannel(channel, "Questions from Juno", NotificationManager.IMPORTANCE_HIGH); else -> NotificationChannel(channel, "Job updates", NotificationManager.IMPORTANCE_HIGH) })
            val open = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE)
            return Notification.Builder(c, channel).setSmallIcon(R.drawable.ic_note).setContentTitle(title).setContentText(text).setContentIntent(open).setAutoCancel(!quiet).setOngoing(quiet)
        }
        private fun note(c: Context, channel: String, text: String, quiet: Boolean) = build(c, channel, "Juno", text, quiet).build()
        fun start(c: Context) { try { c.startForegroundService(Intent(c, Working::class.java)) } catch (e: Exception) { } }
        fun stop(c: Context) { c.stopService(Intent(c, Working::class.java)) }
        fun tell(c: Context, text: String) { all(c).notify(2, note(c, "updates", text, false)) }
        /** A question or a result, with its answers as buttons. What it is about shows only on an unlocked phone, and the buttons need the unlocked phone too. */
        fun ask(c: Context, key: String, title: String, text: String, acts: List<Act>, asks: Boolean) {
            val b = build(c, if (asks) "asks" else "updates", title, text, false).setStyle(Notification.BigTextStyle().bigText(text)).setVisibility(Notification.VISIBILITY_PRIVATE).setPublicVersion(note(c, if (asks) "asks" else "updates", if (asks) "Juno has a question for you" else "Your laptop has finished", false)).setOnlyAlertOnce(!asks)
            acts.take(3).forEachIndexed { n, a -> val i = Intent(c, Reply::class.java).setAction("reply.$key.$n").putExtra("key", key).putExtra("send", a.send.toString())
                val p = PendingIntent.getBroadcast(c, 0, i, PendingIntent.FLAG_UPDATE_CURRENT or if (a.type) { if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0 } else PendingIntent.FLAG_IMMUTABLE)
                val x = Notification.Action.Builder(null, a.label, p); if (a.type) x.addRemoteInput(RemoteInput.Builder("text").setLabel("Your answer").build()); if (Build.VERSION.SDK_INT >= 31) x.setAuthenticationRequired(true); b.addAction(x.build()) }
            all(c).notify(key, 3, b.build())
        }
        fun drop(c: Context, key: String) = all(c).cancel(key, 3)
        /** The app is open: everything is on its screen now. */
        fun clear(c: Context) { all(c).cancel(2); all(c).activeNotifications.filter { it.id == 3 }.forEach { all(c).cancel(it.tag, 3) } }
    }
}

/** A button on a notification was tapped. */
class Reply : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) { val key = i.getStringExtra("key") ?: return; val q = JSONObject(i.getStringExtra("send") ?: return)
        if (c.getSystemService(KeyguardManager::class.java).isDeviceLocked) { Working.tell(c, "Unlock your phone first, then answer in Juno"); return }
        val said = RemoteInput.getResultsFromIntent(i)?.getCharSequence("text")?.toString()?.trim(); if (said != null) { if (said.isEmpty()) return; q.put("text", said) }
        if (q.optString("op") == "say") q.put("nonce", UUID.randomUUID().toString()); val op = q.remove("op") as String; Working.drop(c, key); val wait = goAsync(); val m = Model.live
        CoroutineScope(Dispatchers.Main).launch { try { withTimeout(9_000) { (m?.link ?: Link(c, Store(c))).call(op, *q.keys().asSequence().map { it to q.get(it) }.toList().toTypedArray()).collect { } }; if (op == "say") m?.follow(q.optString("id")) }
            catch (e: Throwable) { Working.tell(c, (e as? LinkError)?.message ?: "Your answer did not reach the laptop. Open Juno and try again.") } finally { wait.finish() } } }
}
