package vn.dat.cardash

import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Rect
import android.provider.Settings

/** Mở app thật trong cửa sổ đặt đúng chỗ (chế độ cửa sổ tự do của Android 10). */
object CuaSo {
    private const val TU_DO = 5   // WindowConfiguration.WINDOWING_MODE_FREEFORM

    /** Lúc launcher vừa tự mở cửa sổ; về 0 khi người dùng chạm vào launcher. */
    @Volatile var lucMo = 0L

    /** Launcher vừa mở cửa sổ mà đã bị che kín: máy mở toàn màn hình, tức là chế độ cửa sổ chưa chạy. */
    fun hong(): Boolean = lucMo > 0 && android.os.SystemClock.elapsedRealtime() - lucMo < 15_000

    /** Máy đã bật "cửa sổ dạng tự do" trong Tùy chọn nhà phát triển (và đã khởi động lại) chưa. */
    fun duoc(ctx: Context): Boolean =
        ctx.packageManager.hasSystemFeature(PackageManager.FEATURE_FREEFORM_WINDOW_MANAGEMENT) ||
            Settings.Global.getInt(ctx.contentResolver, "enable_freeform_support", 0) == 1

    /** [datLai] = cửa sổ đang mở phải nhận chỗ mới: Android chỉ đổi chỗ khi app được mở lại từ đầu. */
    fun mo(ctx: Context, goi: String, khung: Rect, datLai: Boolean): Boolean {
        val i = CarApps.intentMo(ctx, goi) ?: return false
        i.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION)
        if (datLai) i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK)
        val o = ActivityOptions.makeBasic()
        try { ActivityOptions::class.java.getMethod("setLaunchWindowingMode", Int::class.javaPrimitiveType).invoke(o, TU_DO) }
        catch (e: Exception) { android.util.Log.w("AutoDrive", "Không đặt được chế độ cửa sổ", e) }
        o.launchBounds = khung
        lucMo = android.os.SystemClock.elapsedRealtime()
        return try { ctx.startActivity(i, o.toBundle()); true } catch (e: Exception) { android.util.Log.w("AutoDrive", "Không mở được $goi", e); false }
    }
}
