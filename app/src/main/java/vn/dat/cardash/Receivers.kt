package vn.dat.cardash

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.SystemClock

/** Tự dọn RAM định kỳ 30 phút + ngay sau khi khởi động. */
class CleanReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        if (!Prefs.tuDonRam(ctx)) return
        val done = goAsync()
        val app = ctx.applicationContext
        Thread { try { CarApps.donRam(app) } finally { done.finish() } }.start()
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        datLich(ctx)
        ctx.sendBroadcast(Intent(ctx, CleanReceiver::class.java))
    }

    companion object {
        private const val CHU_KY = 30 * 60_000L
        fun datLich(ctx: Context) {
            val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val pi = android.app.PendingIntent.getBroadcast(
                ctx, 900, Intent(ctx, CleanReceiver::class.java),
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
            )
            am.setInexactRepeating(AlarmManager.ELAPSED_REALTIME, SystemClock.elapsedRealtime() + CHU_KY, CHU_KY, pi)
        }
    }
}
