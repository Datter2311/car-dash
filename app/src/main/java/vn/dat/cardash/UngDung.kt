package vn.dat.cardash

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable

/** Tiện ích về danh sách ứng dụng cài trên máy. */
object UngDung {
    data class Muc(val goi: String, val ten: String)

    fun coTheMo(ctx: Context): List<Muc> {
        val pm = ctx.packageManager
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(i, 0)
            .map { Muc(it.activityInfo.packageName, it.loadLabel(pm).toString()) }
            .filter { it.goi != ctx.packageName }
            .distinctBy { it.goi }
            .sortedBy { it.ten.lowercase() }
    }

    /** Bộ mặc định cho thanh mở nhanh khi chưa chọn. */
    fun macDinh(ctx: Context): List<String> {
        val ds = coTheMo(ctx)
        val kq = mutableListOf<String>()
        fun them(dk: (Muc) -> Boolean) {
            ds.firstOrNull { dk(it) && it.goi !in kq }?.let { kq.add(it.goi) }
        }
        them { it.goi.contains("vietmap", true) || it.ten.contains("vietmap", true) }
        them { it.goi == "com.google.android.apps.maps" }
        them { it.goi == "com.zing.zalo" }
        them { it.goi == "com.spotify.music" }
        them { it.ten.contains("360") }
        them { it.goi == "com.google.android.youtube" }
        return kq.take(6)
    }

    fun ten(ctx: Context, goi: String): String = try {
        val pm = ctx.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(goi, 0)).toString()
    } catch (e: PackageManager.NameNotFoundException) {
        goi
    }

    fun icon(ctx: Context, goi: String, px: Int = 112): Bitmap? = try {
        val d = ctx.packageManager.getApplicationIcon(goi)
        if (d is BitmapDrawable && d.bitmap != null) {
            Bitmap.createScaledBitmap(d.bitmap, px, px, true)
        } else {
            val b = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
            val c = Canvas(b)
            d.setBounds(0, 0, px, px)
            d.draw(c)
            b
        }
    } catch (e: Exception) {
        null
    }

    fun moIntent(ctx: Context, goi: String): Intent? =
        ctx.packageManager.getLaunchIntentForPackage(goi)?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}
