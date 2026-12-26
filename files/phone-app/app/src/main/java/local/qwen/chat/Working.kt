package local.qwen.chat

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder

/** Keeps the connection open while a job runs on the laptop, so the app can tell you when it is done. Shows nothing about the job itself. */
class Working : Service() {
    override fun onBind(i: Intent?): IBinder? = null
    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        startForeground(1, note(this, "working", "Working on your laptop", true), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC); return START_NOT_STICKY
    }
    override fun onTimeout(id: Int, type: Int) { stopSelf() }
    companion object {
        private fun note(c: Context, channel: String, text: String, quiet: Boolean): Notification {
            c.getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel(channel, if (quiet) "Job running" else "Job updates", if (quiet) NotificationManager.IMPORTANCE_LOW else NotificationManager.IMPORTANCE_HIGH))
            val open = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE)
            return Notification.Builder(c, channel).setSmallIcon(R.drawable.ic_note).setContentTitle("Chitti").setContentText(text).setContentIntent(open).setAutoCancel(!quiet).setOngoing(quiet).build()
        }
        fun start(c: Context) { try { c.startForegroundService(Intent(c, Working::class.java)) } catch (e: Exception) { } }
        fun stop(c: Context) { c.stopService(Intent(c, Working::class.java)) }
        fun tell(c: Context, text: String) { c.getSystemService(NotificationManager::class.java).notify(2, note(c, "updates", text, false)) }
        fun clear(c: Context) { c.getSystemService(NotificationManager::class.java).cancel(2) }
    }
}
