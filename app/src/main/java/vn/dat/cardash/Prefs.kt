package vn.dat.cardash

import android.content.Context

/** Cài đặt launcher. */
object Prefs {
    private const val P = "autodrive"
    private fun sp(c: Context) = c.getSharedPreferences(P, Context.MODE_PRIVATE)

    // Chế độ ngày/đêm: "auto" | "dem" | "ngay"
    fun cheDo(c: Context): String = sp(c).getString("che_do", "auto") ?: "auto"
    fun datCheDo(c: Context, v: String) = sp(c).edit().putString("che_do", v).apply()

    fun toi(c: Context): Boolean = when (cheDo(c)) {
        "dem" -> true
        "ngay" -> false
        else -> {
            val h = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
            h < 6 || h >= 18
        }
    }

    // Tỷ lệ chia: true = 60/40, false = 50/50
    fun tyLe6040(c: Context): Boolean = sp(c).getBoolean("ty_le_6040", true)
    fun datTyLe6040(c: Context, v: Boolean) = sp(c).edit().putBoolean("ty_le_6040", v).apply()

    // Đảo bên (YouTube trái, Bản đồ phải)
    fun daoBen(c: Context): Boolean = sp(c).getBoolean("dao_ben", false)
    fun datDaoBen(c: Context, v: Boolean) = sp(c).edit().putBoolean("dao_ben", v).apply()

    // Tự dọn RAM
    fun tuDonRam(c: Context): Boolean = sp(c).getBoolean("tu_don_ram", true)
    fun datTuDonRam(c: Context, v: Boolean) = sp(c).edit().putBoolean("tu_don_ram", v).apply()

    // Nhúng YouTube (WebView) ngay trong khung phải thay vì mở app
    fun nhungYouTube(c: Context): Boolean = sp(c).getBoolean("nhung_yt", false)
    fun datNhungYouTube(c: Context, v: Boolean) = sp(c).edit().putBoolean("nhung_yt", v).apply()
}
