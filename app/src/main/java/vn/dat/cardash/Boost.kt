package vn.dat.cardash

import android.app.ActivityManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.wifi.WifiManager
import android.widget.RemoteViews
import android.widget.Toast

/**
 * Dọn RAM: tắt tiến trình nền của các ứng dụng không thiết yếu để máy nhẹ hơn,
 * giúp camera lùi và các thao tác khác phản hồi nhanh.
 * Dùng quyền KILL_BACKGROUND_PROCESSES (quyền thường). Chỉ tắt tiến trình NỀN,
 * không tắt ứng dụng đang chạy trước mắt, không đụng app chức năng xe.
 */
object Boost {
    // Không dọn: app của mình, launcher, hệ thống, và app chức năng xe.
    private val GIU_KHOA = listOf(
        "vn.dat.cardash", "android", "com.android.systemui", "com.android.bluetooth",
    )
    // Giữ bất kỳ gói nào chứa các từ khóa chức năng xe này.
    private val TU_KHOA_GIU = listOf(
        "launcher", "icar", "camera", "360", "canbus", "mcu", "radio", "tpms",
        "dvr", "avin", "aux", "carlink", "autokit", "swc", "steering", "bt",
        "inputmethod", "ime", "settings", "systemui", "provider", "phone", "dialer",
    )

    private fun amRam(ctx: Context): Long {
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        return mi.availMem / (1024 * 1024) // MB
    }

    private fun nenGiuLai(ctx: Context, goi: String): Boolean {
        if (goi in GIU_KHOA) return true
        val g = goi.lowercase()
        return TU_KHOA_GIU.any { g.contains(it) }
    }

    /** Trả về số MB RAM trống thêm được (có thể 0). */
    fun don(ctx: Context): Long {
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val pm = ctx.packageManager
        val truoc = amRam(ctx)
        val ds = pm.getInstalledApplications(0)
        for (app in ds) {
            val goi = app.packageName
            if (nenGiuLai(ctx, goi)) continue
            try {
                am.killBackgroundProcesses(goi)
            } catch (_: Exception) {
            }
        }
        // Chờ hệ thống thu hồi bộ nhớ
        try { Thread.sleep(700) } catch (_: InterruptedException) {}
        val sau = amRam(ctx)
        BoostWidget.capNhatTatCa(ctx, (sau - truoc).coerceAtLeast(0), sau)
        return (sau - truoc).coerceAtLeast(0)
    }

    fun ramTrong(ctx: Context): Long = amRam(ctx)

    /** Địa chỉ IP wifi của màn hình, để nối ADB qua mạng. */
    fun diaChiIp(ctx: Context): String {
        return try {
            val wm = ctx.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            val ip = wm.connectionInfo.ipAddress
            if (ip == 0) "chưa nối wifi" else
                "%d.%d.%d.%d".format(ip and 0xff, ip shr 8 and 0xff, ip shr 16 and 0xff, ip shr 24 and 0xff)
        } catch (e: Exception) {
            "không đọc được"
        }
    }
}

class BoostActionReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val ketQua = goAsync()
        val app = ctx.applicationContext
        Thread {
            try {
                val them = Boost.don(app)
                Toast.makeText(app, "Đã dọn RAM · trống thêm ${them}MB · còn trống ${Boost.ramTrong(app)}MB", Toast.LENGTH_LONG).show()
            } finally {
                ketQua.finish()
            }
        }.start()
    }
}

/** Widget 1 ô: chạm để dọn RAM. */
class BoostWidget : AppWidgetProvider() {
    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
        ids.forEach { ve(ctx, mgr, it, -1, Boost.ramTrong(ctx)) }
    }

    companion object {
        fun capNhatTatCa(ctx: Context, them: Long, con: Long) {
            val mgr = AppWidgetManager.getInstance(ctx)
            mgr.getAppWidgetIds(ComponentName(ctx, BoostWidget::class.java)).forEach { ve(ctx, mgr, it, them, con) }
        }

        private fun ve(ctx: Context, mgr: AppWidgetManager, id: Int, them: Long, con: Long) {
            val v = RemoteViews(ctx.packageName, R.layout.w_boost)
            v.setTextViewText(R.id.boost_con, "${con}MB trống")
            v.setTextViewText(R.id.boost_phu, if (them >= 0) "vừa dọn +${them}MB" else "Chạm để dọn RAM")
            val pi = PendingIntent.getBroadcast(
                ctx, 700, Intent(ctx, BoostActionReceiver::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            v.setOnClickPendingIntent(R.id.boost_goc, pi)
            mgr.updateAppWidget(id, v)
        }
    }
}
