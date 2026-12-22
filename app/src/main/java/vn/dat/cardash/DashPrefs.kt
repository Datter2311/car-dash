package vn.dat.cardash

import android.content.Context

/** Cài đặt riêng cho màn hình chính Car Dash. */
object DashPrefs {
    private const val PREF = "dashboard"

    fun appDuoi(ctx: Context): List<String> {
        val s = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString("app_duoi", null)
        if (s.isNullOrBlank()) {
            return UngDung.macDinh(ctx).filter {
                val t = it.lowercase(); !t.contains("maps") && !t.contains("youtube") && !t.contains("vietmap")
            }.ifEmpty { UngDung.macDinh(ctx) }.take(4)
        }
        return s.split(",").filter { it.isNotBlank() && UngDung.moIntent(ctx, it) != null }.take(4)
    }

    fun luuAppDuoi(ctx: Context, ds: List<String>) {
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString("app_duoi", ds.joinToString(",")).apply()
    }

    fun anThanhTrangThai(ctx: Context): Boolean =
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getBoolean("an_status", false)

    fun datAnThanhTrangThai(ctx: Context, v: Boolean) =
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putBoolean("an_status", v).apply()

    fun tuDonRam(ctx: Context): Boolean =
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getBoolean("tu_don_ram", false)

    fun datTuDonRam(ctx: Context, v: Boolean) =
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putBoolean("tu_don_ram", v).apply()
}
