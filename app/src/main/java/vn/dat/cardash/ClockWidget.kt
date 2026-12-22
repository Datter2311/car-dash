package vn.dat.cardash

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.widget.RemoteViews

/** Widget đồng hồ + ngày dương/âm lịch + thời tiết. */
class ClockWidget : AppWidgetProvider() {
    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
        ids.forEach { ve(ctx, mgr, it) }
        HenGio.datLich(ctx)
        // Lần đầu hoặc dữ liệu cũ hơn 30 phút thì tải lại
        val tt = ThoiTiet.doc(ctx)
        if (tt == null || System.currentTimeMillis() - tt.luc > 30 * 60_000L) HenGio.taiNgay(ctx)
    }

    override fun onEnabled(ctx: Context) {
        HenGio.datLich(ctx)
        HenGio.taiNgay(ctx)
    }

    companion object {
        fun capNhatTatCa(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx)
            mgr.getAppWidgetIds(ComponentName(ctx, ClockWidget::class.java)).forEach { ve(ctx, mgr, it) }
        }

        private fun ve(ctx: Context, mgr: AppWidgetManager, id: Int) {
            val v = RemoteViews(ctx.packageName, R.layout.w_clock)
            v.setTextViewText(R.id.am_lich, AmLich.chuoiHomNay())

            val tt = ThoiTiet.doc(ctx)
            if (tt != null) {
                v.setTextViewText(R.id.tt_bieu_tuong, ThoiTiet.bieuTuong(tt.ma, tt.laNgay))
                v.setTextViewText(R.id.tt_nhiet_do, "${tt.nhietDo}°")
                v.setTextViewText(R.id.tt_mo_ta, "${ThoiTiet.moTa(tt.ma)} · ${tt.thap}°–${tt.cao}°")
                v.setTextViewText(R.id.tt_chi_tiet, "Mưa ${tt.mua}% · Ẩm ${tt.doAm}% · ${ThoiTiet.gio(tt.luc)}")
            }

            // Chạm vùng giờ: mở app Car Dash. Chạm vùng thời tiết: tải lại ngay.
            val moApp = PendingIntent.getActivity(
                ctx, 100, Intent(ctx, DashboardActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            v.setOnClickPendingIntent(R.id.vung_gio, moApp)
            v.setOnClickPendingIntent(R.id.vung_thoi_tiet, HenGio.ySoTai(ctx))
            mgr.updateAppWidget(id, v)
        }
    }
}

/** Hẹn giờ cập nhật 30 phút một lần (thời tiết + âm lịch qua nửa đêm). */
object HenGio {
    private const val CHU_KY = 30 * 60_000L

    fun ySoTai(ctx: Context): PendingIntent = PendingIntent.getBroadcast(
        ctx, 200, Intent(ctx, TickReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    fun datLich(ctx: Context) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.setInexactRepeating(
            AlarmManager.ELAPSED_REALTIME, SystemClock.elapsedRealtime() + CHU_KY, CHU_KY, ySoTai(ctx),
        )
    }

    fun taiNgay(ctx: Context) {
        ctx.sendBroadcast(Intent(ctx, TickReceiver::class.java))
    }
}

class TickReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val ketQua = goAsync()
        val app = ctx.applicationContext
        ClockWidget.capNhatTatCa(app)
        Thread {
            try {
                ThoiTiet.capNhat(app)
                ClockWidget.capNhatTatCa(app)
            } finally {
                ketQua.finish()
            }
        }.start()
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        HenGio.datLich(ctx)
        HenGio.taiNgay(ctx)
        LaunchBarWidget.capNhatTatCa(ctx)
        MusicWidget.capNhatTatCa(ctx)
        BoostWidget().onUpdate(
            ctx, android.appwidget.AppWidgetManager.getInstance(ctx),
            android.appwidget.AppWidgetManager.getInstance(ctx).getAppWidgetIds(android.content.ComponentName(ctx, BoostWidget::class.java)),
        )
    }
}
