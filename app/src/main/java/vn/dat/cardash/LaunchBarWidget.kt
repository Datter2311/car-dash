package vn.dat.cardash

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews

/** Thanh mở nhanh tối đa 6 ứng dụng. Nút ⋮ để chọn lại. */
class LaunchBarWidget : AppWidgetProvider() {
    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
        ids.forEach { ve(ctx, mgr, it) }
    }

    override fun onDeleted(ctx: Context, ids: IntArray) {
        val e = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
        ids.forEach { e.remove("ds_$it") }
        e.apply()
    }

    companion object {
        const val PREF = "thanh_mo_nhanh"
        private val O = intArrayOf(R.id.o0, R.id.o1, R.id.o2, R.id.o3, R.id.o4, R.id.o5)
        private val ICON = intArrayOf(R.id.icon0, R.id.icon1, R.id.icon2, R.id.icon3, R.id.icon4, R.id.icon5)
        private val TEN = intArrayOf(R.id.ten0, R.id.ten1, R.id.ten2, R.id.ten3, R.id.ten4, R.id.ten5)

        fun docDanhSach(ctx: Context, id: Int): List<String> {
            val s = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString("ds_$id", null)
            return if (s.isNullOrBlank()) UngDung.macDinh(ctx) else s.split(",").filter { it.isNotBlank() }
        }

        fun luuDanhSach(ctx: Context, id: Int, ds: List<String>) {
            ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString("ds_$id", ds.joinToString(",")).apply()
        }

        fun capNhatTatCa(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx)
            mgr.getAppWidgetIds(ComponentName(ctx, LaunchBarWidget::class.java)).forEach { ve(ctx, mgr, it) }
        }

        fun ve(ctx: Context, mgr: AppWidgetManager, id: Int) {
            val v = RemoteViews(ctx.packageName, R.layout.w_launch)
            val ds = docDanhSach(ctx, id).filter { UngDung.moIntent(ctx, it) != null }
            for (i in 0 until 6) {
                val goi = ds.getOrNull(i)
                if (goi == null) {
                    v.setViewVisibility(O[i], View.GONE)
                    continue
                }
                v.setViewVisibility(O[i], View.VISIBLE)
                UngDung.icon(ctx, goi)?.let { v.setImageViewBitmap(ICON[i], it) }
                v.setTextViewText(TEN[i], UngDung.ten(ctx, goi))
                val pi = PendingIntent.getActivity(
                    ctx, id * 10 + i, UngDung.moIntent(ctx, goi)!!,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                v.setOnClickPendingIntent(O[i], pi)
            }
            val sua = Intent(ctx, LaunchBarConfigActivity::class.java)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            v.setOnClickPendingIntent(
                R.id.nut_sua,
                PendingIntent.getActivity(ctx, 5000 + id, sua, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE),
            )
            mgr.updateAppWidget(id, v)
        }
    }
}
