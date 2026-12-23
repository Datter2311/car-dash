package vn.dat.cardash

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.roundToInt

/** Thời tiết Open-Meteo (miễn phí, không khóa API), lưu lại cho màn chính. */
object ThoiTiet {
    private const val PREF = "thoi_tiet"
    private const val LAT_MD = 10.7769
    private const val LON_MD = 106.7009

    data class DuLieu(val nhietDo: Int, val ma: Int, val laNgay: Boolean, val cao: Int, val thap: Int, val mua: Int, val luc: Long)

    fun doc(ctx: Context): DuLieu? {
        val p = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        if (!p.contains("luc")) return null
        return DuLieu(p.getInt("nhiet",0), p.getInt("ma",0), p.getBoolean("ngay",true),
            p.getInt("cao",0), p.getInt("thap",0), p.getInt("mua",0), p.getLong("luc",0))
    }

    private fun viTri(ctx: Context): Pair<Double, Double> {
        val p = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        val co = ctx.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ctx.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (co) try {
            val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            var tot: Location? = null
            for (n in lm.getProviders(true)) { val l = lm.getLastKnownLocation(n) ?: continue; if (tot==null||l.time>tot.time) tot=l }
            if (tot != null) { p.edit().putFloat("lat",tot.latitude.toFloat()).putFloat("lon",tot.longitude.toFloat()).apply(); return tot.latitude to tot.longitude }
        } catch (_: SecurityException) {}
        if (p.contains("lat")) return p.getFloat("lat",0f).toDouble() to p.getFloat("lon",0f).toDouble()
        return LAT_MD to LON_MD
    }

    fun capNhat(ctx: Context): Boolean {
        val (lat, lon) = viTri(ctx)
        val url = URL("https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,weather_code,is_day&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max&timezone=auto&forecast_days=1")
        return try {
            val con = url.openConnection() as HttpURLConnection
            con.connectTimeout = 10000; con.readTimeout = 10000
            val text = con.inputStream.bufferedReader().use { it.readText() }; con.disconnect()
            val j = JSONObject(text); val cur = j.getJSONObject("current"); val daily = j.getJSONObject("daily")
            ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
                .putInt("nhiet", cur.getDouble("temperature_2m").roundToInt())
                .putInt("ma", cur.getInt("weather_code"))
                .putBoolean("ngay", cur.optInt("is_day",1)==1)
                .putInt("cao", daily.getJSONArray("temperature_2m_max").getDouble(0).roundToInt())
                .putInt("thap", daily.getJSONArray("temperature_2m_min").getDouble(0).roundToInt())
                .putInt("mua", daily.getJSONArray("precipitation_probability_max").optInt(0,0))
                .putLong("luc", System.currentTimeMillis()).apply()
            true
        } catch (e: Exception) { false }
    }

    fun bieuTuong(ma: Int, ngay: Boolean) = when (ma) {
        0 -> if (ngay) "☀️" else "🌙"; 1,2 -> if (ngay) "⛅" else "☁️"; 3 -> "☁️"
        45,48 -> "🌫️"; in 51..57 -> "🌦️"; in 61..67,in 80..82 -> "🌧️"
        in 71..77,85,86 -> "❄️"; in 95..99 -> "⛈️"; else -> "☁️"
    }
    fun moTa(ma: Int) = when (ma) {
        0 -> "Trời quang"; 1 -> "Ít mây"; 2 -> "Mây rải rác"; 3 -> "Nhiều mây"; 45,48 -> "Sương mù"
        in 51..57 -> "Mưa phùn"; in 61..65 -> "Mưa"; 66,67 -> "Mưa lạnh"; in 80..82 -> "Mưa rào"; in 95..99 -> "Dông"; else -> "Có mây"
    }
}
