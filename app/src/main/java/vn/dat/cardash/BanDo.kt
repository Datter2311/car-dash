package vn.dat.cardash

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.delay
import okhttp3.Dispatcher
import okhttp3.Dns
import okhttp3.OkHttpClient
import org.maplibre.android.MapLibre
import org.maplibre.android.gestures.StandardScaleGestureDetector
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.module.http.HttpRequestUtil
import org.maplibre.android.offline.OfflineManager
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import java.net.Inet4Address
import java.net.InetAddress
import java.util.concurrent.TimeUnit

/** Phóng chữ và nét đường như bản đồ trên điện thoại; để 1 thì chữ quá nhỏ khi nhìn từ ghế lái. */
private const val CO_CHU = 1.45f

/** Mức phóng anh tự chụm tay: giữ nguyên khi bản đồ quay lại bám xe, bấm "Về vị trí xe" thì về mặc định. */
object ChumZoom {
    var lech = 0.0
    var vuaChum = false
    fun datLai() { lech = 0.0; vuaChum = false }
}

private const val DEM_TOI_DA = 200L * 1024 * 1024   // 200 MB bản đồ đã xem, dùng lại khi mất mạng
const val KHONG_TEN = "Đường chưa có tên"
private const val KHUNG_HINH = 30                    // đủ mượt cho bản đồ, nhường GPU cho video

/**
 * Bản đồ OpenStreetMap chạy theo xe.
 * [theo] = camera bám xe; khi đó mũi tên xe do lớp Compose vẽ ở điểm cố định [xeY] (px) nên không giật.
 */
@Composable
fun BanDo(
    modifier: Modifier, toi: Boolean, nha3D: Boolean, tyLe: Float, rong: Int, cao: Int, xeY: Int,
    theo: Boolean, hien: Boolean, biChe: Boolean,
    khiKeo: () -> Unit, khiGiu: (Double, Double) -> Unit, khiCoTenDuong: (String) -> Unit,
) {
    val ctx = LocalContext.current
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var kieu by remember { mutableStateOf<Style?>(null) }
    val keo by rememberUpdatedState(khiKeo)
    val giu by rememberUpdatedState(khiGiu)
    val tenDuong by rememberUpdatedState(khiCoTenDuong)

    val view = remember {
        MapLibre.getInstance(ctx.applicationContext)
        HttpRequestUtil.setOkHttpClient(MangBanDo.khach)
        val (lat, lon) = ThoiTiet.viTriGanNhat(ctx)
        val o = MapLibreMapOptions.createFromAttributes(ctx)
            .camera(CameraPosition.Builder().target(LatLng(lat, lon)).zoom(16.0).tilt(50.0).build())
            .pixelRatio(tyLe * CO_CHU)
            .compassEnabled(false).logoEnabled(false).attributionEnabled(false)
            .foregroundLoadColor(KieuBanDo.mauDat(toi))
        MapView(ctx, o).apply {
            onCreate(null)
            setMaximumFps(KHUNG_HINH)
            getMapAsync { m ->
                m.addOnCameraMoveStartedListener { lyDo ->
                    if (lyDo == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE) keo()
                }
                m.addOnScaleListener(object : MapLibreMap.OnScaleListener {
                    override fun onScaleBegin(d: StandardScaleGestureDetector) {}
                    override fun onScale(d: StandardScaleGestureDetector) {}
                    override fun onScaleEnd(d: StandardScaleGestureDetector) { ChumZoom.vuaChum = true }
                })
                m.addOnMapLongClickListener { p -> giu(p.latitude, p.longitude); true }
                map = m
            }
        }
    }

    val chu = LocalLifecycleOwner.current
    DisposableEffect(chu) {
        val obs = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_START -> view.onStart()
                Lifecycle.Event.ON_RESUME -> view.onResume()
                Lifecycle.Event.ON_PAUSE -> view.onPause()
                Lifecycle.Event.ON_STOP -> view.onStop()
                Lifecycle.Event.ON_DESTROY -> view.onDestroy()
                else -> {}
            }
        }
        chu.lifecycle.addObserver(obs)
        onDispose { chu.lifecycle.removeObserver(obs) }
    }

    LaunchedEffect(map, toi, nha3D) {
        val m = map ?: return@LaunchedEffect
        kieu = null
        m.setStyle(Style.Builder().fromJson(KieuBanDo.json(toi, nha3D)).withImage("xe", anhXe(toi, tyLe))) { kieu = it }
    }

    // Video phóng to che kín thì ẩn hẳn, khỏi ghép lớp bản đồ. Không dùng [hien]: nó tắt cả khi rời launcher, lúc về sẽ nháy.
    AndroidView({ view }, modifier, update = { it.visibility = if (biChe) View.INVISIBLE else View.VISIBLE })

    // Bám xe: mỗi lần có GPS, trượt camera đều trong 1 giây tới vị trí mới
    val viTri = HanhTrinh.viTri
    LaunchedEffect(viTri, theo, hien, map, kieu, rong, cao) {
        val m = map ?: return@LaunchedEffect
        val s = kieu ?: return@LaunchedEffect
        val l = viTri ?: return@LaunchedEffect
        if (!hien || !s.isFullyLoaded) return@LaunchedEffect
        val xe = s.getSourceAs<GeoJsonSource>("xe")
        if (theo) {
            xe?.setGeoJson(FeatureCollection.fromFeatures(emptyList<Feature>()))
            val tuDong = when { HanhTrinh.kmh < 35 -> 16.8; HanhTrinh.kmh < 60 -> 16.2; HanhTrinh.kmh < 85 -> 15.6; else -> 15.0 }
            if (ChumZoom.vuaChum) { ChumZoom.vuaChum = false; ChumZoom.lech = (m.cameraPosition.zoom - tuDong).coerceIn(-6.0, 2.5) }
            val zoom = tuDong + ChumZoom.lech
            // đẩy tâm xuống để xe nằm ở xeY, nhìn được đường phía trước nhiều hơn
            val lech = (2 * xeY - cao).coerceAtLeast(0).toDouble()
            m.easeCamera(
                CameraUpdateFactory.newCameraPosition(
                    CameraPosition.Builder().target(LatLng(l.latitude, l.longitude)).zoom(zoom).tilt(50.0)
                        .bearing(HanhTrinh.huong.toDouble()).padding(0.0, lech, 0.0, 0.0).build(),
                ), 1000, false,
            )
        } else {
            val f = Feature.fromGeometry(Point.fromLngLat(l.longitude, l.latitude))
            f.addNumberProperty("huong", HanhTrinh.huong)
            xe?.setGeoJson(f)
        }
        // Vệt đã đi: bỏ điểm mới nhất vì camera còn đang trượt tới đó
        val diem = HanhTrinh.vet.dropLast(if (theo) 1 else 0).map { Point.fromLngLat(it.longitude, it.latitude) }
        if (diem.size > 1) s.getSourceAs<GeoJsonSource>("vet")?.setGeoJson(LineString.fromLngLats(diem))
    }

    // Tuyến chỉ đường: vẽ phần còn lại, bắt đầu từ xe
    val tuyen = ChiDuong.tuyen
    val dich = ChiDuong.dich
    LaunchedEffect(tuyen, dich, viTri, kieu, hien) {
        val s = kieu ?: return@LaunchedEffect
        if (!hien || !s.isFullyLoaded) return@LaunchedEffect
        val rong0 = FeatureCollection.fromFeatures(emptyList<Feature>())
        val nguon = s.getSourceAs<GeoJsonSource>("tuyen")
        if (tuyen == null) nguon?.setGeoJson(rong0)
        else {
            val tu = (ChiDuong.viTriTuyen + 1).coerceAtMost(tuyen.lon.size - 1)
            val ds = ArrayList<Point>(tuyen.lon.size - tu + 1)
            viTri?.let { ds.add(Point.fromLngLat(it.longitude, it.latitude)) }
            for (i in tu until tuyen.lon.size) ds.add(Point.fromLngLat(tuyen.lon[i], tuyen.lat[i]))
            if (ds.size > 1) nguon?.setGeoJson(LineString.fromLngLats(ds))
        }
        s.getSourceAs<GeoJsonSource>("dich")?.let { if (dich == null) it.setGeoJson(rong0) else it.setGeoJson(Point.fromLngLat(dich.lon, dich.lat)) }
    }

    // Nới bộ nhớ đệm sau khi bản đồ đã hiện, vì việc này chiếm luồng tải dữ liệu
    LaunchedEffect(Unit) {
        delay(60_000)
        OfflineManager.getInstance(ctx.applicationContext).setMaximumAmbientCacheSize(DEM_TOI_DA, null)
    }

    // Tên đường: đọc ngay từ dữ liệu bản đồ đã tải, không gọi mạng
    LaunchedEffect(map, kieu, hien) {
        val m = map ?: return@LaunchedEffect
        if (kieu == null || !hien) return@LaunchedEffect
        var hut = 0
        while (true) {
            HanhTrinh.viTri?.let { l ->
                val c = m.projection.toScreenLocation(LatLng(l.latitude, l.longitude))
                val r = 14f * tyLe
                val ten = m.queryRenderedFeatures(RectF(c.x - r, c.y - r, c.x + r, c.y + r), "duong_cham")
                    .firstNotNullOfOrNull { f -> if (f.hasNonNullValueForProperty("name")) f.getStringProperty("name") else null }
                // Ba lần liền không thấy tên thì bỏ tên cũ, khỏi hiện nhầm đường vừa đi qua
                if (ten != null) { hut = 0; tenDuong(ten) } else if (++hut == 3) tenDuong(KHONG_TEN)
            }
            delay(3000)
        }
    }
}

/** Mạng cho bản đồ: thử IPv4 trước, vì mạng có IPv6 chập chờn làm lần tải đầu phải chờ hết giờ từng địa chỉ. */
internal object MangBanDo {
    val khach: OkHttpClient = OkHttpClient.Builder()
        .dns(object : Dns {
            override fun lookup(hostname: String): List<InetAddress> = Dns.SYSTEM.lookup(hostname).sortedBy { it !is Inet4Address }
        })
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .dispatcher(Dispatcher().apply { maxRequestsPerHost = 12 })
        .build()
}

private fun anhXe(toi: Boolean, tyLe: Float): Bitmap {
    val c = (52 * tyLe).toInt().coerceAtLeast(24)
    val b = Bitmap.createBitmap(c, c, Bitmap.Config.ARGB_8888)
    b.density = (160 * tyLe * CO_CHU).toInt().coerceAtLeast(1)   // để mũi tên xe giữ đúng cỡ, không phóng theo chữ
    val k = c / 52f
    val d = Path().apply { moveTo(26 * k, 5 * k); lineTo(45 * k, 46 * k); lineTo(26 * k, 36 * k); lineTo(7 * k, 46 * k); close() }
    val cv = Canvas(b)
    cv.drawPath(d, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (toi) 0xFF4CC2FF.toInt() else 0xFF0066CC.toInt() })
    cv.drawPath(d, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = -1; style = Paint.Style.STROKE; strokeWidth = 3.5f * k; strokeJoin = Paint.Join.ROUND })
    return b
}

/** Kiểu bản đồ tự viết: chỉ hơn chục lớp (kiểu có sẵn 50–100 lớp) để nhẹ cho chip trên xe. */
object KieuBanDo {
    fun mauDat(toi: Boolean): Int = if (toi) 0xFF141D30.toInt() else 0xFFE9EDF1.toInt()

    fun json(toi: Boolean, nha3D: Boolean): String {
        val dat = if (toi) "#141d30" else "#e9edf1"
        val nuoc = if (toi) "#17395a" else "#a8d0ec"
        val cay = if (toi) "#1a3a38" else "#c5e3c4"
        val duong = if (toi) "#2f3e5f" else "#ffffff"
        val duongLon = if (toi) "#4d5f83" else "#ffe1a1"
        val nha = if (toi) "#2a3854" else "#d3d9e2"
        val chu = if (toi) "#d5deee" else "#33415a"
        val vienChu = if (toi) "#141d30" else "#ffffff"
        val xanh = if (toi) "#4cc2ff" else "#0066cc"
        val ten = """["coalesce",["get","name:vi"],["get","name"]]"""

        fun net(id: String, lop: String, mau: String, r14: Double, r18: Double, min: Int) =
            """{"id":"$id","type":"line","source":"omt","source-layer":"transportation","minzoom":$min,
            "filter":["match",["get","class"],[$lop],true,false],
            "layout":{"line-cap":"round","line-join":"round"},
            "paint":{"line-color":"$mau","line-width":["interpolate",["exponential",1.5],["zoom"],8,0.6,14,$r14,18,$r18]}}"""

        val lopNha = if (nha3D)
            """{"id":"nha","type":"fill-extrusion","source":"omt","source-layer":"building","minzoom":15,
            "paint":{"fill-extrusion-color":"$nha","fill-extrusion-height":["coalesce",["get","render_height"],6],
            "fill-extrusion-base":["coalesce",["get","render_min_height"],0],"fill-extrusion-opacity":0.85}}"""
        else
            """{"id":"nha","type":"fill","source":"omt","source-layer":"building","minzoom":15,"paint":{"fill-color":"$nha","fill-opacity":0.6}}"""

        return """{"version":8,"name":"AutoDrive",
        "glyphs":"https://tiles.openfreemap.org/fonts/{fontstack}/{range}.pbf",
        "light":{"anchor":"viewport","intensity":0.3},
        "sources":{
          "omt":{"type":"vector","url":"https://tiles.openfreemap.org/planet"},
          "vet":{"type":"geojson","data":{"type":"FeatureCollection","features":[]}},
          "tuyen":{"type":"geojson","data":{"type":"FeatureCollection","features":[]}},
          "dich":{"type":"geojson","data":{"type":"FeatureCollection","features":[]}},
          "xe":{"type":"geojson","data":{"type":"FeatureCollection","features":[]}}},
        "layers":[
        {"id":"dat","type":"background","paint":{"background-color":"$dat"}},
        {"id":"rung","type":"fill","source":"omt","source-layer":"landcover","filter":["match",["get","class"],["wood","grass"],true,false],"paint":{"fill-color":"$cay","fill-opacity":0.6}},
        {"id":"cong_vien","type":"fill","source":"omt","source-layer":"park","paint":{"fill-color":"$cay","fill-opacity":0.6}},
        {"id":"nuoc","type":"fill","source":"omt","source-layer":"water","paint":{"fill-color":"$nuoc"}},
        {"id":"kenh","type":"line","source":"omt","source-layer":"waterway","minzoom":12,"paint":{"line-color":"$nuoc","line-width":2}},
        ${net("duong_nho", "\"minor\",\"service\",\"track\"", duong, 1.5, 14.0, 13)},
        ${net("duong_vua", "\"secondary\",\"tertiary\"", duong, 4.0, 24.0, 10)},
        ${net("duong_lon", "\"primary\",\"trunk\",\"motorway\"", duongLon, 5.0, 32.0, 6)},
        {"id":"vet","type":"line","source":"vet","layout":{"line-cap":"round","line-join":"round"},"paint":{"line-color":"$chu","line-width":7,"line-opacity":0.35}},
        {"id":"tuyen","type":"line","source":"tuyen","layout":{"line-cap":"round","line-join":"round"},"paint":{"line-color":"$xanh","line-width":["interpolate",["linear"],["zoom"],12,6,17,14],"line-opacity":0.9}},
        {"id":"duong_cham","type":"line","source":"omt","source-layer":"transportation_name","minzoom":14,"paint":{"line-color":"$dat","line-width":10,"line-opacity":0.01}},
        $lopNha,
        {"id":"ten_duong","type":"symbol","source":"omt","source-layer":"transportation_name","minzoom":13,
         "layout":{"symbol-placement":"line","symbol-spacing":320,"text-field":$ten,"text-font":["Noto Sans Regular"],"text-size":["interpolate",["linear"],["zoom"],13,11,17,16]},
         "paint":{"text-color":"$chu","text-halo-color":"$vienChu","text-halo-width":2}},
        {"id":"ten_noi","type":"symbol","source":"omt","source-layer":"place","maxzoom":15,
         "filter":["match",["get","class"],["city","town","village","suburb","quarter"],true,false],
         "layout":{"text-field":$ten,"text-font":["Noto Sans Regular"],"text-size":15},
         "paint":{"text-color":"$chu","text-halo-color":"$vienChu","text-halo-width":2}},
        {"id":"dich","type":"circle","source":"dich","paint":{"circle-radius":11,"circle-color":"#f0503c","circle-stroke-color":"#ffffff","circle-stroke-width":4}},
        {"id":"xe","type":"symbol","source":"xe","layout":{"icon-image":"xe","icon-rotate":["get","huong"],"icon-rotation-alignment":"map","icon-allow-overlap":true,"icon-ignore-placement":true}}
        ]}"""
    }

}
