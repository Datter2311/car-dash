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

    // Tự dọn RAM
    fun tuDonRam(c: Context): Boolean = sp(c).getBoolean("tu_don_ram", true)
    fun datTuDonRam(c: Context, v: Boolean) = sp(c).edit().putBoolean("tu_don_ram", v).apply()

    // Nhà 3D trên bản đồ (tắt cho nhẹ máy)
    fun nha3D(c: Context): Boolean = sp(c).getBoolean("nha_3d", true)
    fun datNha3D(c: Context, v: Boolean) = sp(c).edit().putBoolean("nha_3d", v).apply()

    // Nút Dẫn đường: false = mở toàn màn hình, true = chia đôi với YouTube
    fun danDuongChiaDoi(c: Context): Boolean = sp(c).getBoolean("dan_duong_chia_doi", false)
    fun datDanDuongChiaDoi(c: Context, v: Boolean) = sp(c).edit().putBoolean("dan_duong_chia_doi", v).apply()

    // Bố cục màn chính: video rộng (bản đồ thành dải dọc), bản đồ nằm bên phải
    fun videoRong(c: Context): Boolean = sp(c).getBoolean("video_rong", false)
    fun datVideoRong(c: Context, v: Boolean) = sp(c).edit().putBoolean("video_rong", v).apply()
    fun banDoPhai(c: Context): Boolean = sp(c).getBoolean("ban_do_phai", false)
    fun datBanDoPhai(c: Context, v: Boolean) = sp(c).edit().putBoolean("ban_do_phai", v).apply()

    // Màn chính dùng hai app thật (Google Maps / Vietmap + app YouTube) trong cửa sổ
    fun appThat(c: Context): Boolean = sp(c).getBoolean("app_that", false)
    fun datAppThat(c: Context, v: Boolean) = sp(c).edit().putBoolean("app_that", v).apply()

    // App dẫn đường đã chọn; null = tự tìm (Vietmap trước, rồi Google Maps)
    fun appDanDuong(c: Context): String? = sp(c).getString("app_dan_duong", null)
    fun datAppDanDuong(c: Context, goi: String) = sp(c).edit().putString("app_dan_duong", goi).apply()

    // 4 ô app ở cột trái. null = chưa chọn (dùng mặc định), "" = để trống
    fun oApp(c: Context, i: Int): String? = sp(c).getString("o_app_$i", null)
    fun datOApp(c: Context, i: Int, goi: String) = sp(c).edit().putString("o_app_$i", goi).apply()

    // Nơi lưu sẵn: "nha" | "cong_ty"
    fun noi(c: Context, ma: String): Pair<Double, Double>? {
        val s = sp(c).getString("noi_$ma", null)?.split(",") ?: return null
        val a = s.getOrNull(0)?.toDoubleOrNull() ?: return null
        val b = s.getOrNull(1)?.toDoubleOrNull() ?: return null
        return a to b
    }
    fun datNoi(c: Context, ma: String, lat: Double, lon: Double) = sp(c).edit().putString("noi_$ma", "$lat,$lon").apply()

    // 6 nơi vừa chỉ đường tới
    fun noiGanDay(c: Context): List<Noi> = docNoi(sp(c).getString("noi_gan_day", "[]") ?: "[]")
    fun themNoiGanDay(c: Context, n: Noi) {
        if (n.ten in setOf("Nhà", "Công ty", "Điểm trên bản đồ")) return
        val ds = (listOf(n) + noiGanDay(c).filter { it.ten != n.ten || it.phu != n.phu }).take(6)
        sp(c).edit().putString("noi_gan_day", org.json.JSONArray(ds.map { it.json() }).toString()).apply()
    }
    fun giongNoi(c: Context): Boolean = sp(c).getBoolean("giong_noi", true)
    fun datGiongNoi(c: Context, v: Boolean) = sp(c).edit().putBoolean("giong_noi", v).apply()

    // Video YouTube xem gần nhất: địa chỉ + tên
    fun videoCu(c: Context): Pair<String, String>? {
        val u = sp(c).getString("video_url", null) ?: return null
        return u to (sp(c).getString("video_ten", "") ?: "").takeIf { it != "YouTube" }.orEmpty()
    }
    fun datVideoCu(c: Context, url: String, ten: String) = sp(c).edit().putString("video_url", url).putString("video_ten", ten).apply()
}
