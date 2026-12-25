package vn.dat.cardash

import android.content.Context
import android.location.Location
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt

data class Noi(val ten: String, val phu: String, val lat: Double, val lon: Double)

enum class Huong { THANG, TRAI, PHAI, CHECH_TRAI, CHECH_PHAI, QUAY_DAU, VONG_XUYEN, TOI_NOI }

/** Một lần rẽ. [tai] = mét tính từ đầu tuyến. */
class Buoc(val tai: Float, val huong: Huong, val cau: String, val duong: String)

/** [diem] = [kinh độ, vĩ độ] nối tiếp; [dai] = mét cộng dồn tới từng điểm. */
class Tuyen(val lon: DoubleArray, val lat: DoubleArray, val dai: FloatArray, val buoc: List<Buoc>, val tongGiay: Float) {
    val tong get() = dai.last()
}

/**
 * Chỉ đường ngay trong ô bản đồ. Tìm địa điểm: Photon. Tính tuyến: OSRM. Cả hai dùng dữ liệu OpenStreetMap.
 * Không có tình trạng kẹt xe, không báo tốc độ giới hạn. Chỉ gọi từ luồng chính.
 */
object ChiDuong {
    private const val LECH_TUYEN = 45f       // cách tuyến quá chừng này mét, 3 lần liền thì tính lại
    private const val NGHI_TINH_LAI = 12_000L
    private const val UA = "AutoDrive car launcher (github.com/Datter2311/car-dash)"

    var dich by mutableStateOf<Noi?>(null); private set
    var tuyen by mutableStateOf<Tuyen?>(null); private set
    var ke by mutableStateOf<Buoc?>(null); private set          // lần rẽ sắp tới
    var toiKe by mutableFloatStateOf(0f); private set           // còn bao nhiêu mét tới lần rẽ đó
    var con by mutableFloatStateOf(0f); private set             // còn bao nhiêu mét tới nơi
    var baoLoi by mutableStateOf(""); private set
    var viTriTuyen = 0; private set                             // đoạn đang chạy trên tuyến

    private val h = Handler(Looper.getMainLooper())
    private var dangTinh = false
    private var lucTinh = 0L
    private var lech = 0
    private var lan = 0
    private val daNoi = HashSet<String>()

    val conGiay: Float get() = tuyen?.let { it.tongGiay * (con / it.tong.coerceAtLeast(1f)) } ?: 0f

    fun di(ctx: Context, noi: Noi) {
        lan++; dich = noi; tuyen = null; ke = null; baoLoi = ""; dangTinh = false; lucTinh = 0L; lech = 0; daNoi.clear()
        Prefs.themNoiGanDay(ctx, noi)
        GiongNoi.chuanBi(ctx)
        tinh(ctx)
    }

    fun dung() { lan++; dich = null; tuyen = null; ke = null; baoLoi = ""; dangTinh = false; daNoi.clear(); GiongNoi.im() }

    /** Gọi mỗi lần có GPS. */
    fun capNhat(ctx: Context, l: Location) {
        if (dich == null) return
        val t = tuyen
        if (t == null) { tinh(ctx); return }
        var tot = Float.MAX_VALUE; var doan = viTriTuyen; var met = 0f
        val kx = 111_320.0 * cos(Math.toRadians(l.latitude)); val ky = 110_540.0
        fun quet(tu: Int, den: Int) {
            for (i in tu until den) {
                val ax = (t.lon[i] - l.longitude) * kx; val ay = (t.lat[i] - l.latitude) * ky
                val bx = (t.lon[i + 1] - l.longitude) * kx; val by = (t.lat[i + 1] - l.latitude) * ky
                val dx = bx - ax; val dy = by - ay; val d2 = dx * dx + dy * dy
                val u = if (d2 == 0.0) 0.0 else (-(ax * dx + ay * dy) / d2).coerceIn(0.0, 1.0)
                val c = hypot(ax + u * dx, ay + u * dy).toFloat()
                if (c < tot) { tot = c; doan = i; met = t.dai[i] + (u * (t.dai[i + 1] - t.dai[i])).toFloat() }
            }
        }
        val cuoi = t.lon.size - 1
        quet((viTriTuyen - 3).coerceAtLeast(0), (viTriTuyen + 60).coerceAtMost(cuoi))
        if (tot > LECH_TUYEN) quet(0, cuoi)
        if (tot > LECH_TUYEN + (if (l.hasAccuracy()) l.accuracy else 0f)) {
            if (++lech >= 3) tinh(ctx)
            return
        }
        lech = 0; viTriTuyen = doan; con = (t.tong - met).coerceAtLeast(0f)
        if (con < 35f) {
            GiongNoi.noi(ctx, "Đã tới nơi")
            android.widget.Toast.makeText(ctx, "Đã tới ${dich?.ten}", android.widget.Toast.LENGTH_LONG).show()
            lan++; dich = null; tuyen = null; ke = null
            return
        }
        val b = t.buoc.firstOrNull { it.tai > met + 8f } ?: t.buoc.last()
        ke = b; toiKe = (b.tai - met).coerceAtLeast(0f)
        val xa = if (HanhTrinh.kmh > 45) 500f else 250f
        val i = t.buoc.indexOf(b)
        if (toiKe < 55f) { if (daNoi.add("$i-gan")) { daNoi.add("$i-xa"); GiongNoi.noi(ctx, b.cau) } }
        else if (toiKe < xa && toiKe > 90f && daNoi.add("$i-xa")) GiongNoi.noi(ctx, "Còn ${docMet(toiKe)}, ${b.cau}")
    }

    private fun tinh(ctx: Context) {
        val d = dich ?: return
        val l = HanhTrinh.viTri ?: run { baoLoi = "Đang chờ GPS"; return }
        val bayGio = System.currentTimeMillis()
        if (dangTinh || bayGio - lucTinh < NGHI_TINH_LAI) return
        dangTinh = true; lucTinh = bayGio
        val cua = lan; val app = ctx.applicationContext
        // Kèm hướng xe đang chạy để tuyến không bắt quay đầu vô lý
        val huong = if (HanhTrinh.kmh > 10) "&bearings=${HanhTrinh.huong.roundToInt() % 360},60;" else ""
        val a = "${l.longitude},${l.latitude};${d.lon},${d.lat}"
        Thread {
            val duoi = "?steps=true&overview=full&geometries=geojson"
            val goc = listOf("https://routing.openstreetmap.de/routed-car/route/v1/driving/", "https://router.project-osrm.org/route/v1/driving/")
            var kq: Tuyen? = null
            for (g in goc) {
                kq = doc("$g$a$duoi$huong") ?: if (huong.isNotEmpty()) doc("$g$a$duoi") else null
                if (kq != null) break
            }
            val moiTinh = kq
            h.post {
                if (cua != lan) return@post
                dangTinh = false
                if (moiTinh == null) { if (tuyen == null) baoLoi = "Chưa tính được đường, đang thử lại"; return@post }
                val moi = tuyen == null
                baoLoi = ""; lech = 0; viTriTuyen = 0; daNoi.clear(); con = moiTinh.tong; tuyen = moiTinh
                ke = moiTinh.buoc.first(); toiKe = moiTinh.buoc.first().tai
                if (moi) GiongNoi.noi(app, "Bắt đầu đi, quãng đường ${docMet(moiTinh.tong)}")
                HanhTrinh.viTri?.let { capNhat(app, it) }
            }
        }.start()
    }

    private fun tai(url: String): String? = try {
        MangBanDo.khach.newCall(Request.Builder().url(url).header("User-Agent", UA).build()).execute().use { if (it.isSuccessful) it.body?.string() else null }
    } catch (_: Exception) { null }

    private fun doc(url: String): Tuyen? = try {
        val r = JSONObject(tai(url)!!).getJSONArray("routes").getJSONObject(0)
        val c = r.getJSONObject("geometry").getJSONArray("coordinates")
        val n = c.length(); require(n > 1)
        val lon = DoubleArray(n); val lat = DoubleArray(n); val dai = FloatArray(n)
        for (i in 0 until n) {
            lon[i] = c.getJSONArray(i).getDouble(0); lat[i] = c.getJSONArray(i).getDouble(1)
            if (i > 0) dai[i] = dai[i - 1] + hypot((lon[i] - lon[i - 1]) * 111_320.0 * cos(Math.toRadians(lat[i])), (lat[i] - lat[i - 1]) * 110_540.0).toFloat()
        }
        val tyLe = dai[n - 1] / r.getDouble("distance").toFloat().coerceAtLeast(1f)
        val buoc = ArrayList<Buoc>()
        var qua = 0f
        val st = r.getJSONArray("legs").getJSONObject(0).getJSONArray("steps")
        for (i in 0 until st.length()) {
            val s = st.getJSONObject(i)
            buocTu(s, qua * tyLe)?.let { buoc.add(it) }
            qua += s.getDouble("distance").toFloat()
        }
        if (buoc.lastOrNull()?.huong != Huong.TOI_NOI) buoc.add(Buoc(dai[n - 1], Huong.TOI_NOI, "tới nơi", ""))
        Tuyen(lon, lat, dai, buoc, r.getDouble("duration").toFloat())
    } catch (_: Exception) { null }

    private fun buocTu(s: JSONObject, tai: Float): Buoc? {
        val m = s.getJSONObject("maneuver")
        val loai = m.optString("type"); val mod = m.optString("modifier")
        val duong = s.optString("name").ifBlank { s.optString("ref") }
        val vao = if (duong.isBlank()) "" else " vào $duong"
        return when {
            loai == "depart" -> null
            loai == "arrive" -> Buoc(tai, Huong.TOI_NOI, "tới nơi", "")
            loai == "exit roundabout" || loai == "exit rotary" -> null
            loai == "roundabout" || loai == "rotary" || loai == "roundabout turn" -> {
                val e = m.optInt("exit", 0)
                Buoc(tai, Huong.VONG_XUYEN, if (e > 0) "vào vòng xoay, ra lối thứ $e$vao" else "vào vòng xoay$vao", duong)
            }
            mod == "uturn" -> Buoc(tai, Huong.QUAY_DAU, "quay đầu", duong)
            loai in setOf("new name", "continue", "notification") && (mod == "straight" || mod.startsWith("slight") || mod.isBlank()) -> null
            mod == "left" || mod == "sharp left" -> Buoc(tai, Huong.TRAI, "rẽ trái$vao", duong)
            mod == "right" || mod == "sharp right" -> Buoc(tai, Huong.PHAI, "rẽ phải$vao", duong)
            mod == "slight left" -> Buoc(tai, Huong.CHECH_TRAI, "đi chếch trái$vao", duong)
            mod == "slight right" -> Buoc(tai, Huong.CHECH_PHAI, "đi chếch phải$vao", duong)
            else -> Buoc(tai, Huong.THANG, "đi thẳng$vao", duong)
        }
    }

    /** Tìm địa điểm ở Việt Nam, ưu tiên gần xe. null = lỗi mạng. Gọi ở luồng nền. */
    fun tim(q: String): List<Noi>? {
        val u = "https://photon.komoot.io/api/".toHttpUrl().newBuilder()
            .addQueryParameter("q", q).addQueryParameter("limit", "8").addQueryParameter("bbox", "102,8,110,23.5")
        HanhTrinh.viTri?.let { u.addQueryParameter("lat", "%.3f".format(Locale.US, it.latitude)).addQueryParameter("lon", "%.3f".format(Locale.US, it.longitude)) }
        return try {
            val f = JSONObject(tai(u.build().toString())!!).getJSONArray("features")
            (0 until f.length()).mapNotNull { i ->
                val p = f.getJSONObject(i).getJSONObject("properties")
                val c = f.getJSONObject(i).getJSONObject("geometry").getJSONArray("coordinates")
                fun s(k: String) = p.optString(k)
                val soNha = listOf(s("housenumber"), s("street")).filter { it.isNotBlank() }.joinToString(" ")
                val ten = s("name").ifBlank { soNha }
                if (ten.isBlank()) return@mapNotNull null
                val phu = listOf(if (ten == soNha) "" else soNha, s("district"), s("city"), s("state")).filter { it.isNotBlank() }.distinct().joinToString(", ")
                Noi(ten, phu, c.getDouble(1), c.getDouble(0))
            }.distinctBy { it.ten + it.phu }
        } catch (_: Exception) { null }
    }

    fun ghiMet(m: Float): String = when {
        m < 1000 -> "${((m / 10).roundToInt() * 10).coerceAtLeast(10)} m"
        m < 100_000 -> "%.1f km".format(Locale("vi"), m / 1000)
        else -> "${(m / 1000).roundToInt()} km"
    }
    private fun docMet(m: Float): String = when {
        m < 1000 -> "${((m / 50).roundToInt() * 50).coerceAtLeast(50)} mét"
        else -> "%.1f".format(Locale("vi"), m / 1000).removeSuffix(",0").replace(",", " phẩy ") + " ki lô mét"
    }
}

/** Đọc lời chỉ đường bằng giọng có sẵn của máy; máy không có giọng Việt thì im lặng. */
private object GiongNoi {
    private var tts: TextToSpeech? = null
    private var duoc = false
    private var am: AudioManager? = null
    private var xin: AudioFocusRequest? = null

    fun chuanBi(ctx: Context) {
        if (tts != null) return
        val app = ctx.applicationContext
        am = app.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val aa = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
        if (Build.VERSION.SDK_INT >= 26) xin = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK).setAudioAttributes(aa).build()
        tts = TextToSpeech(app) { kq ->
            if (kq != TextToSpeech.SUCCESS) return@TextToSpeech
            tts?.let { t ->
                duoc = t.setLanguage(Locale("vi", "VN")) >= TextToSpeech.LANG_AVAILABLE
                t.setAudioAttributes(aa)
                t.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(id: String?) {}
                    override fun onDone(id: String?) = traAm()
                    @Deprecated("Android 10 vẫn gọi") override fun onError(id: String?) = traAm()
                })
            }
        }
    }

    fun noi(ctx: Context, cau: String) {
        if (!duoc || !Prefs.giongNoi(ctx)) return
        if (Build.VERSION.SDK_INT >= 26) xin?.let { am?.requestAudioFocus(it) }
        tts?.speak(cau, TextToSpeech.QUEUE_FLUSH, Bundle(), "duong")
    }

    fun im() { tts?.stop(); traAm() }
    private fun traAm() { if (Build.VERSION.SDK_INT >= 26) xin?.let { am?.abandonAudioFocusRequest(it) } }
}

internal fun Noi.json(): JSONObject = JSONObject().put("t", ten).put("p", phu).put("a", lat).put("o", lon)
internal fun docNoi(s: String): List<Noi> = try {
    val a = JSONArray(s)
    (0 until a.length()).map { a.getJSONObject(it).run { Noi(getString("t"), getString("p"), getDouble("a"), getDouble("o")) } }
} catch (_: Exception) { emptyList() }
