package vn.dat.cardash

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.roundToInt

/** Vị trí, tốc độ GPS và chuyến đi hiện tại. Chỉ ghi từ luồng chính. */
object HanhTrinh {
    private const val NGHI_MOI_CHUYEN = 30 * 60_000L   // đứng yên quá 30 phút thì tính chuyến mới
    private const val PREF = "hanh_trinh"
    private const val VET_TOI_DA = 240

    var viTri by mutableStateOf<Location?>(null); private set
    var lucNhan by mutableLongStateOf(0L); private set      // đồng hồ máy lúc nhận GPS
    var kmh by mutableIntStateOf(0); private set
    var huong by mutableFloatStateOf(0f); private set
    var met by mutableFloatStateOf(0f); private set
    var batDau by mutableLongStateOf(0L); private set
    var khuVuc by mutableStateOf(""); private set           // "Phường ..., TP..."
    val vet = ArrayDeque<Location>()

    private var truoc: Location? = null
    private var lucChay = 0L
    private var lucLuu = 0L
    private var daNap = false

    fun nap(ctx: Context) {
        if (daNap) return
        daNap = true
        val p = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        lucChay = p.getLong("luc_chay", 0L)
        if (System.currentTimeMillis() - lucChay < NGHI_MOI_CHUYEN) {
            met = p.getFloat("met", 0f); batDau = p.getLong("bat_dau", 0L)
        }
    }

    fun nhan(ctx: Context, l: Location) {
        if (l.hasAccuracy() && l.accuracy > 60f) return
        val bayGio = System.currentTimeMillis()
        val cu = truoc
        val dichChuyen = cu?.distanceTo(l) ?: 0f
        val v = if (l.hasSpeed()) l.speed
        else if (cu != null && l.time > cu.time) dichChuyen / ((l.time - cu.time) / 1000f) else 0f
        // Điểm GPS nhảy vọt (vừa bắt sóng, ra khỏi hầm): không cộng vào quãng đường
        val giay = if (cu != null) ((l.time - cu.time) / 1000f).coerceAtLeast(1f) else 1f
        val nhayXa = dichChuyen / giay > 70f
        val dangChay = v > 0.8f && v < 70f            // dưới 3 km/h coi như đứng yên, GPS hay trôi
        kmh = if (dangChay) (v * 3.6f).roundToInt() else 0
        if (dangChay) {
            if (batDau == 0L || bayGio - lucChay > NGHI_MOI_CHUYEN) { batDau = bayGio; met = 0f; vet.clear() }
            else if (cu != null && !nhayXa) met += dichChuyen
            lucChay = bayGio
            if (nhayXa) vet.clear()
            if (l.hasBearing() && l.bearing != 0f && v > 1.4f) huong = l.bearing
            else if (cu != null && dichChuyen > 5f) huong = (cu.bearingTo(l) + 360f) % 360f   // GPS không báo hướng
            vet.addLast(l)
            while (vet.size > VET_TOI_DA) vet.removeFirst()
        }
        // Đứng yên thì giữ mốc cũ để sai số GPS không cộng dồn thành quãng đường
        if (dangChay || cu == null) truoc = l
        lucNhan = bayGio
        viTri = l
        if (bayGio - lucLuu > 30_000L) {
            lucLuu = bayGio
            ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
                .putFloat("met", met).putLong("bat_dau", batDau).putLong("luc_chay", lucChay).apply()
        }
        ChiDuong.capNhat(ctx, l)
        DiaChi.hoiNeuCan(l) { khuVuc = it }
    }

    fun coQuyen(ctx: Context) =
        ctx.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    fun thoiGian(): String {
        val phut = if (batDau == 0L) 0 else ((lucChay - batDau).coerceAtLeast(0L) / 60_000L).toInt()
        return if (phut < 60) "$phut phút" else "${phut / 60} giờ %02d".format(phut % 60)
    }

    fun quangDuong(): String {
        val km = met / 1000f
        return if (km < 100) "%.1f km".format(java.util.Locale("vi"), km) else "${km.roundToInt()} km"
    }
}

/** Tên phường / thành phố từ OpenStreetMap (Nominatim). Hỏi thưa: đi quá 700 m và cách ít nhất 60 giây. */
private object DiaChi {
    private var cuoi: Location? = null
    private var luc = 0L

    fun hoiNeuCan(l: Location, xong: (String) -> Unit) {
        val bayGio = System.currentTimeMillis()
        if (bayGio - luc < 60_000L) return
        cuoi?.let { if (it.distanceTo(l) < 700f) return }
        luc = bayGio
        val h = android.os.Handler(Looper.getMainLooper())
        Thread {
            val s = hoi(l.latitude, l.longitude) ?: return@Thread
            h.post { cuoi = l; xong(s) }
        }.start()
    }

    private fun hoi(lat: Double, lon: Double): String? = try {
        val con = URL("https://nominatim.openstreetmap.org/reverse?format=jsonv2&zoom=14&accept-language=vi&lat=$lat&lon=$lon").openConnection() as HttpURLConnection
        con.connectTimeout = 8000; con.readTimeout = 8000
        con.setRequestProperty("User-Agent", "AutoDrive car launcher (github.com/Datter2311/car-dash)")
        val a = JSONObject(con.inputStream.bufferedReader().use { it.readText() }).getJSONObject("address")
        con.disconnect()
        fun lay(vararg k: String) = k.firstNotNullOfOrNull { a.optString(it).ifBlank { null } }
        listOfNotNull(
            lay("suburb", "quarter", "village", "town", "city_district", "neighbourhood"),
            lay("city", "state", "province")?.replace("Thành phố Hồ Chí Minh", "TP.HCM")?.replace("Thành phố ", "TP. "),
        ).distinct().joinToString(", ").ifBlank { null }
    } catch (e: Exception) { null }
}

/** Dịch vụ nền trước: đọc GPS mỗi giây, vẫn chạy khi app dẫn đường đang mở toàn màn hình. */
class HanhTrinhService : Service(), LocationListener {
    private var dangNghe = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(7, thongBao())
        if (!dangNghe) {
            HanhTrinh.nap(this)
            val lm = getSystemService(Context.LOCATION_SERVICE) as LocationManager
            try {
                lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, this, Looper.getMainLooper())
                dangNghe = true
            } catch (_: Exception) { stopSelf() }
        }
        return START_NOT_STICKY
    }

    override fun onLocationChanged(l: Location) = HanhTrinh.nhan(this, l)
    @Deprecated("Android 10 vẫn gọi")
    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
    override fun onProviderEnabled(provider: String) {}
    override fun onProviderDisabled(provider: String) {}

    override fun onDestroy() {
        try { (getSystemService(Context.LOCATION_SERVICE) as LocationManager).removeUpdates(this) } catch (_: Exception) {}
        super.onDestroy()
    }

    private fun thongBao(): Notification {
        val b = if (Build.VERSION.SDK_INT >= 26) {
            (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
                .createNotificationChannel(NotificationChannel("gps", "Tốc độ và quãng đường", NotificationManager.IMPORTANCE_MIN))
            Notification.Builder(this, "gps")
        } else @Suppress("DEPRECATION") Notification.Builder(this)
        return b.setSmallIcon(R.drawable.ic_map).setContentTitle("AutoDrive đang đo tốc độ và quãng đường").setOngoing(true).build()
    }

    companion object {
        fun chay(ctx: Context) {
            if (!HanhTrinh.coQuyen(ctx)) return
            val i = Intent(ctx, HanhTrinhService::class.java)
            try { if (Build.VERSION.SDK_INT >= 26) ctx.startForegroundService(i) else ctx.startService(i) } catch (_: Exception) {}
        }
    }
}
