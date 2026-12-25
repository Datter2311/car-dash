package vn.dat.cardash

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import android.util.LruCache

/** Tiện ích về ứng dụng trên máy + mở app, chia đôi màn hình, dọn RAM. */
object CarApps {
    data class AppInfo(val goi: String, val ten: String)

    fun danhSach(ctx: Context): List<AppInfo> {
        val pm = ctx.packageManager
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(i, 0)
            .map { AppInfo(it.activityInfo.packageName, it.loadLabel(pm).toString()) }
            .filter { it.goi != ctx.packageName }
            .distinctBy { it.goi }
            .sortedBy { it.ten.lowercase() }
    }

    fun ten(ctx: Context, goi: String): String = try {
        val pm = ctx.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(goi, 0)).toString()
    } catch (e: Exception) {
        goi
    }

    private val cacheIcon = LruCache<String, ImageBitmap>(256)

    fun iconBitmap(ctx: Context, goi: String, px: Int = 128): ImageBitmap? {
        val key = "$goi@$px"
        cacheIcon.get(key)?.let { return it }
        val img = taoIcon(ctx, goi, px) ?: return null
        cacheIcon.put(key, img)
        return img
    }

    private fun taoIcon(ctx: Context, goi: String, px: Int): ImageBitmap? = try {
        val d = ctx.packageManager.getApplicationIcon(goi)
        val bmp = if (d is BitmapDrawable && d.bitmap != null) {
            Bitmap.createScaledBitmap(d.bitmap, px, px, true)
        } else {
            val b = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
            d.setBounds(0, 0, px, px); d.draw(Canvas(b)); b
        }
        bmp.asImageBitmap()
    } catch (e: Exception) {
        null
    }

    fun intentMo(ctx: Context, goi: String): Intent? =
        ctx.packageManager.getLaunchIntentForPackage(goi)?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun mo(ctx: Context, goi: String): Boolean {
        val i = intentMo(ctx, goi) ?: return false
        return try { ctx.startActivity(i); true } catch (e: Exception) { false }
    }

    private fun timGoi(ctx: Context, vararg tuKhoa: String): String? {
        val ds = danhSach(ctx)
        for (tk in tuKhoa) ds.firstOrNull { it.goi.equals(tk, true) }?.let { return it.goi }
        for (tk in tuKhoa) ds.firstOrNull { it.goi.contains(tk, true) || it.ten.contains(tk, true) }?.let { return it.goi }
        return null
    }

    fun daCai(ctx: Context, goi: String): Boolean = ctx.packageManager.getLaunchIntentForPackage(goi) != null

    fun goiBanDo(ctx: Context): String? =
        Prefs.appDanDuong(ctx)?.takeIf { daCai(ctx, it) }
            ?: timGoi(ctx, "vietmap", "com.google.android.apps.maps", "maps")

    fun dsDanDuong(ctx: Context): List<AppInfo> =
        danhSach(ctx).filter { a -> listOf("vietmap", "apps.maps", "waze", "navitel", "goong").any { a.goi.contains(it, true) || a.ten.contains(it, true) } }.take(4)

    /** 4 ô app mặc định ở cột trái, đổi được bằng cách nhấn giữ. */
    fun macDinhO(ctx: Context, i: Int): String? = when (i) {
        0 -> timGoi(ctx, "bluetooth", "dialer", "điện thoại")
        1 -> timGoi(ctx, "com.zing.zalo", "zalo")
        2 -> timGoi(ctx, "com.spotify.music", "spotify")
        else -> timGoi(ctx, "360", "camera")
    }

    /** Mở app dẫn đường, kèm điểm đến nếu app đó nhận. Trả về false khi chưa cài app nào. */
    fun danDuong(ctx: Context, den: Pair<Double, Double>? = null): Boolean {
        val goi = goiBanDo(ctx) ?: return false
        if (den == null) {
            if (Prefs.danDuongChiaDoi(ctx)) {
                val yt = goiYouTube(ctx)
                val duoc = if (Prefs.banDoPhai(ctx)) chiaDoi(ctx, yt, goi) else chiaDoi(ctx, goi, yt)
                return duoc || mo(ctx, goi)
            }
            return mo(ctx, goi)
        }
        val (lat, lon) = den
        val thu = if (goi == "com.google.android.apps.maps") listOf("google.navigation:q=$lat,$lon") else listOf("geo:$lat,$lon?q=$lat,$lon")
        for (u in thu) {
            val i = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(u)).setPackage(goi).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (i.resolveActivity(ctx.packageManager) == null) continue
            try { ctx.startActivity(i); return true } catch (_: Exception) {}
        }
        android.widget.Toast.makeText(ctx, "${ten(ctx, goi)} không nhận điểm đến từ ngoài, anh chọn trong app nhé", android.widget.Toast.LENGTH_LONG).show()
        return mo(ctx, goi)
    }
    fun goiYouTube(ctx: Context): String? = timGoi(ctx, "com.google.android.youtube", "youtube")

    /** Chia đôi màn hình thật: mở app trái trước, ghép app phải kế bên (best-effort trên Android 10). */
    fun chiaDoi(ctx: Context, trai: String?, phai: String?): Boolean {
        val l = trai ?: return false
        val r = phai ?: return false
        val li = intentMo(ctx, l) ?: return false
        val ri = intentMo(ctx, r) ?: return false
        return try {
            ctx.startActivity(li)
            val h = android.os.Handler(android.os.Looper.getMainLooper())
            if (SplitService.daBat(ctx)) {
                // Cách đáng tin trên Android 10: trợ năng tự bật chia đôi, rồi mở app phải vào nửa kia
                h.postDelayed({ SplitService.chiaDoi() }, 700)
                ri.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
                h.postDelayed({ try { ctx.startActivity(ri) } catch (_: Exception) {} }, 1500)
            } else {
                ri.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
                h.postDelayed({ try { ctx.startActivity(ri) } catch (_: Exception) {} }, 700)
            }
            true
        } catch (e: Exception) {
            false
        }
    }

    // ---- Dọn RAM (quyền KILL_BACKGROUND_PROCESSES cấp sẵn khi cài, không hỏi) ----
    private val GIU = listOf("vn.dat.cardash", "android", "com.android.systemui", "com.android.bluetooth")
    private val TU_KHOA_GIU = listOf(
        "launcher", "icar", "camera", "360", "canbus", "mcu", "radio", "tpms", "dvr",
        "avin", "aux", "carlink", "autokit", "swc", "steering", "bt", "inputmethod",
        "ime", "settings", "systemui", "provider", "phone", "dialer",
        // app đang dẫn đường, nghe nhạc, nhắn tin: tắt đi là mất tuyến / mất nhạc / mất tin
        "vietmap", "maps", "navi", "spotify", "music", "zing", "webview",
    )

    fun ramTrongMb(ctx: Context): Long {
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo(); am.getMemoryInfo(mi)
        return mi.availMem / (1024 * 1024)
    }

    private const val RAM_THAP_MB = 500L

    /** Tự dọn chỉ khi RAM trống xuống thấp: dọn lúc còn dư chỉ làm app mở lại chậm hơn. */
    fun donRamNeuCan(ctx: Context) { if (ramTrongMb(ctx) < RAM_THAP_MB) donRam(ctx) }

    fun donRam(ctx: Context): Long {
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val truoc = ramTrongMb(ctx)
        for (app in ctx.packageManager.getInstalledApplications(0)) {
            val g = app.packageName.lowercase()
            if (app.packageName in GIU || TU_KHOA_GIU.any { g.contains(it) }) continue
            try { am.killBackgroundProcesses(app.packageName) } catch (_: Exception) {}
        }
        try { Thread.sleep(600) } catch (_: InterruptedException) {}
        return (ramTrongMb(ctx) - truoc).coerceAtLeast(0)
    }
}
