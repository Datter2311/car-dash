package vn.dat.cardash

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import vn.dat.cardash.ui.CarTheme
import vn.dat.cardash.ui.HinhVe
import vn.dat.cardash.ui.LocalPalette
import vn.dat.cardash.ui.kinh
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Bố cục đang hiện: hai khung, bản đồ to, tìm video, video to. */
private enum class Che { THUONG, BAN_DO_TO, TIM_VIDEO, VIDEO_TO }

/** Màn hình chính: bản đồ sống bên trái, YouTube / nhạc bên phải, cột app mỏng ngoài cùng. */
class LauncherActivity : ComponentActivity() {
    private val bamHome = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        BootReceiver.datLich(this)
        setContent { ManHinhChinh(bamHome.intValue) }
    }

    /** Bấm Home khi đang ở màn chính: về bố cục hai khung. */
    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); bamHome.intValue++ }

    var phimVoLang: PhimVoLang? = null

    override fun dispatchKeyEvent(e: android.view.KeyEvent): Boolean {
        if (e.action == android.view.KeyEvent.ACTION_DOWN && e.repeatCount == 0) PhimVoLang.ghi(e.keyCode)
        return phimVoLang?.phim(e) == true || super.dispatchKeyEvent(e)
    }

    override fun dispatchTouchEvent(ev: android.view.MotionEvent): Boolean { CuaSo.lucMo = 0L; return super.dispatchTouchEvent(ev) }

    override fun onResume() {
        super.onResume()
        HanhTrinhService.chay(this)
        val app = applicationContext
        Thread {
            if (Prefs.tuDonRam(app)) CarApps.donRamNeuCan(app)
            val tt = ThoiTiet.doc(app)
            if (tt == null || System.currentTimeMillis() - tt.luc > 30 * 60_000L) ThoiTiet.capNhat(app)
        }.start()
        NhacState.docNgay(this)
    }
}

@Composable
private fun ManHinhChinh(bamHome: Int) {
    val ctx = LocalContext.current
    var toi by remember { mutableStateOf(Prefs.toi(ctx)) }
    var nha3D by remember { mutableStateOf(Prefs.nha3D(ctx)) }
    var dangMo by remember { mutableStateOf(true) }
    var lan by remember { mutableIntStateOf(0) }           // tăng mỗi lần quay lại màn chính
    var che by remember { mutableStateOf(Che.THUONG) }
    var theo by remember { mutableStateOf(true) }
    var chiTieng by remember { mutableStateOf(false) }
    var chonO by remember { mutableIntStateOf(-1) }
    var luuNoi by remember { mutableStateOf<Triple<String, Double, Double>?>(null) }
    var diemGiu by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    val appThat = remember { Prefs.appThat(ctx) && CuaSo.duoc(ctx) }
    var timDuong by remember { mutableStateOf(false) }
    val yt = remember { YouTube(ctx) }
    var videoRong by remember { mutableStateOf(Prefs.videoRong(ctx)) }
    val appYt = remember(lan) { CarApps.goiYouTube(ctx) }
    var banDoPhai by remember { mutableStateOf(Prefs.banDoPhai(ctx)) }
    val vl = remember { PhimVoLang(ctx, yt).also { (ctx as? LauncherActivity)?.phimVoLang = it } }
    LaunchedEffect(yt.trang) { vl.capNhat(yt.trang) }
    LaunchedEffect(che, videoRong, banDoPhai) { yt.doiCo() }
    yt.khiToanManHinh = { chiTieng = false; che = if (che == Che.VIDEO_TO) Che.THUONG else Che.VIDEO_TO }

    val chu = LocalLifecycleOwner.current
    DisposableEffect(chu) {
        val obs = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_RESUME -> {
                    // Đổi kiểu màn chính thì dựng lại từ đầu: bản đồ tạo giữa chừng có thể bị đen
                    if (appThat != (Prefs.appThat(ctx) && CuaSo.duoc(ctx))) (ctx as? ComponentActivity)?.recreate()
                    toi = Prefs.toi(ctx); nha3D = Prefs.nha3D(ctx); lan++; dangMo = true }
                Lifecycle.Event.ON_PAUSE -> dangMo = false
                Lifecycle.Event.ON_STOP -> if (appThat && CuaSo.hong()) {
                    // Không có chốt này thì mỗi lần bấm Home lại bị app che kín, không vào được launcher để tắt
                    CuaSo.lucMo = 0L; Prefs.datAppThat(ctx, false)
                    Toast.makeText(ctx, "Máy chưa chạy được cửa sổ, đã trả về màn chính cũ. Xem hướng dẫn trong Cài đặt.", Toast.LENGTH_LONG).show()
                    ctx.startActivity(Intent(ctx, LauncherActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
                Lifecycle.Event.ON_DESTROY -> { vl.dong(); yt.dongHan() }
                else -> {}
            }
        }
        chu.lifecycle.addObserver(obs)
        onDispose { chu.lifecycle.removeObserver(obs) }
    }
    LaunchedEffect(Unit) { while (true) { delay(60_000); toi = Prefs.toi(ctx) } }
    LaunchedEffect(bamHome) { if (bamHome > 0) { che = Che.THUONG; theo = true; timDuong = false; chonO = -1; diemGiu = null; luuNoi = null } }
    LaunchedEffect(theo) { if (!theo) { delay(8_000); theo = true } }   // kéo xem xung quanh xong tự về vị trí xe

    // Trạng thái video, đọc mỗi giây và chỉ khi có trang YouTube đang mở
    LaunchedEffect(yt.web, che, dangMo) {
        if (yt.web == null || !dangMo) return@LaunchedEffect
        while (true) {
            yt.capNhat(gon = che != Che.TIM_VIDEO)
            delay(if (che == Che.TIM_VIDEO) 500 else 1000)
        }
    }
    // Đang tìm mà chọn được video thì thu lại khung nhỏ, bản đồ và nút bấm hiện ra ngay
    var tenLucTim by remember { mutableStateOf("") }
    LaunchedEffect(yt.trang.dangXem, yt.trang.ten) {
        if (che == Che.TIM_VIDEO && yt.trang.dangXem && yt.trang.ten.isNotBlank() && yt.trang.ten != tenLucTim) che = Che.THUONG
    }
    val timVideo = {
        tenLucTim = yt.trang.ten
        if (yt.web == null) yt.mo()
        che = Che.TIM_VIDEO
    }

    val xinViTri = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { HanhTrinhService.chay(ctx); lan++ }

    BackHandler {
        when {
            chonO >= 0 || diemGiu != null || luuNoi != null -> { chonO = -1; diemGiu = null; luuNoi = null }
            timDuong -> timDuong = false
            che == Che.TIM_VIDEO && yt.web?.canGoBack() == true -> yt.web?.goBack()
            else -> che = Che.THUONG
        }
    }

    fun moAppNgoai() {
        yt.dung()
        if (!CarApps.danDuong(ctx, ChiDuong.dich?.let { it.lat to it.lon })) Toast.makeText(ctx, "Chưa cài Vietmap hoặc Google Maps", Toast.LENGTH_LONG).show()
    }

    CarTheme(toi) {
        val p = LocalPalette.current
        BoxWithConstraints(Modifier.fillMaxSize().background(p.nen).clipToBounds()) {
            // Vẽ theo khung thiết kế rộng 1280, không phụ thuộc mật độ điểm ảnh hãng đặt cho màn hình
            val tyLe = constraints.maxWidth / 1280f
            val caoDp = constraints.maxHeight / tyLe
            CompositionLocalProvider(LocalDensity provides Density(tyLe, 1f)) {
                val c = caoDp - 24f
                if (appThat) KhungAppThat(c, videoRong, banDoPhai, dangMo, lan, bamHome) else {
                // Hai khung chia nhau 1172 dp sau cột app: vừa (680 | 480) hoặc video rộng (380 | 780, video đúng 16:9)
                val khungBd = if (videoRong) 380f else 680f
                val khungVd = 1160f - khungBd
                val bdRong = if (che == Che.BAN_DO_TO) 1172f else khungBd
                val bdX = if (banDoPhai && che != Che.BAN_DO_TO) 96f + khungVd + 12f else 96f
                val phaiX = if (banDoPhai) 96f else 96f + khungBd + 12f
                val vdY = if (videoRong) 12f else 120f        // video rộng thì nhường chỗ của thẻ giờ, thanh trên cùng của máy đã có giờ
                val vdCao = khungVd * 9f / 16f
                val nutY = vdY + vdCao + 12f

                // ---- Bản đồ ----
                val xeY = c * 0.70f
                var tenDuong by remember { mutableStateOf("") }
                Box(Modifier.offset(bdX.dp, 12.dp).size(bdRong.dp, c.dp)) {
                    BanDo(
                        Modifier.fillMaxSize(), toi, nha3D, tyLe, (bdRong * tyLe).toInt(), (c * tyLe).toInt(), (xeY * tyLe).toInt(),
                        theo = theo, hien = dangMo && che != Che.VIDEO_TO, biChe = che == Che.VIDEO_TO,
                        khiKeo = { theo = false }, khiGiu = { a, b -> diemGiu = a to b }, khiCoTenDuong = { tenDuong = it },
                    )
                    GocBo(p.nen)
                    if (theo && HanhTrinh.viTri != null && che != Che.VIDEO_TO) {
                        Box(Modifier.offset((bdRong / 2 - 38).dp, (xeY - 38).dp).size(76.dp).clip(CircleShape).background(p.xanh.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                            Icon(HinhVe.xe, null, tint = Color.White, modifier = Modifier.size(52.dp))
                            Icon(HinhVe.xe, null, tint = p.xanh, modifier = Modifier.size(40.dp))
                        }
                    }
                    if (che != Che.VIDEO_TO) LopBanDo(
                        tenDuong, lan, che == Che.BAN_DO_TO, theo, hep = bdRong < 500f,
                        doiCho = { banDoPhai = !banDoPhai; Prefs.datBanDoPhai(ctx, banDoPhai) },
                        phongTo = { che = if (che == Che.BAN_DO_TO) Che.THUONG else Che.BAN_DO_TO },
                        veXe = { ChumZoom.datLai(); theo = true },
                        xinQuyen = { xinViTri.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)) },
                        noi = { ma -> Prefs.noi(ctx, ma)?.let { ChiDuong.di(ctx, Noi(tenNoi(ma), "", it.first, it.second)) } ?: moLuuNoi(ctx, ma) { luuNoi = it } },
                        doiNoi = { ma -> moLuuNoi(ctx, ma) { luuNoi = it } },
                        danDuong = { if (ChiDuong.dich != null) ChiDuong.dung() else timDuong = true },
                    )
                }

                // ---- Cột phải ----
                if (che != Che.BAN_DO_TO && che != Che.VIDEO_TO) {
                    if (!videoRong) TheGio(Modifier.offset(phaiX.dp, 12.dp).size(480.dp, 96.dp), lan)
                }
                if (che == Che.THUONG || che == Che.VIDEO_TO) {
                    val to = che == Che.VIDEO_TO
                    DieuKhien(
                        if (to) Modifier.offset(96.dp, (caoDp - 84f).dp).size(1172.dp, 72.dp)
                        else Modifier.offset(phaiX.dp, nutY.dp).size(khungVd.dp, (caoDp - 12f - nutY).dp),
                        yt, chiTieng, kieu = if (to) KieuNut.DAI else if (videoRong) KieuNut.NGANG else KieuNut.CAO,
                        doiChiTieng = { chiTieng = !chiTieng }, timVideo = timVideo,
                        doiRong = { videoRong = !videoRong; Prefs.datVideoRong(ctx, videoRong) },
                        phongTo = { chiTieng = false; che = if (to) Che.THUONG else Che.VIDEO_TO },
                    )
                }

                // ---- Video: một WebView duy nhất, chỉ đổi chỗ và cỡ nên video không bị ngắt ----
                val (vx, vy, vr, vc) = when (che) {
                    Che.THUONG -> listOf(phaiX, vdY, khungVd, vdCao)
                    Che.TIM_VIDEO -> listOf(phaiX, vdY, khungVd, caoDp - 12f - vdY)
                    Che.VIDEO_TO -> listOf(96f, 12f, 1172f, c - 84f)
                    Che.BAN_DO_TO -> listOf(1400f, 120f, khungVd, vdCao)   // ngoài màn hình, tiếng vẫn chạy
                }
                Box(Modifier.offset(vx.dp, vy.dp).size(vr.dp, vc.dp).background(if (yt.web != null) Color.Black else p.the)) {
                    val web = yt.web
                    if (che == Che.TIM_VIDEO) Row(
                        Modifier.fillMaxWidth().height(64.dp).background(p.the).padding(start = 22.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Chọn video", color = p.chu, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        // Google thường không cho đăng nhập trong khung web: app YouTube thật dùng sẵn tài khoản của máy
                        if (appYt != null) Box(
                            Modifier.height(48.dp).clip(RoundedCornerShape(16.dp)).background(p.mo)
                                .clickable { yt.dung(); CarApps.mo(ctx, appYt) }.padding(horizontal = 18.dp),
                            contentAlignment = Alignment.Center,
                        ) { Text("Mở app YouTube", color = p.chu, fontSize = 16.sp) }
                        Nut(HinhVe.dong, "Đóng danh sách") { che = Che.THUONG }
                    }
                    // Khung nhỏ: trang vẫn được dàn ở cỡ khung rộng rồi thu hình lại. Trên xe, trình phát YouTube tự dừng khi khung quá nhỏ.
                    val thu = !videoRong && (che == Che.THUONG || che == Che.BAN_DO_TO)
                    if (web != null) AndroidView(
                        { web },
                        if (thu) Modifier.wrapContentSize(Alignment.TopStart, unbounded = true).requiredSize(780.dp, (780f * 9f / 16f).dp)
                            .graphicsLayer { val k = khungVd / 780f; scaleX = k; scaleY = k; transformOrigin = TransformOrigin(0f, 0f) }
                        else Modifier.fillMaxSize().padding(top = if (che == Che.TIM_VIDEO) 64.dp else 0.dp),
                    )
                    else Box(Modifier.fillMaxSize().background(p.the)) { ChuaCoVideo(yt, appYt, timVideo) }
                    if (web != null && chiTieng && che != Che.TIM_VIDEO) {
                        Box(Modifier.fillMaxSize().background(p.the).clickable { chiTieng = false }, contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(HinhVe.taiNghe, null, tint = p.xanh, modifier = Modifier.size(56.dp))
                                Text("Đang nghe tiếng", color = p.chu, fontSize = 18.sp, modifier = Modifier.padding(top = 12.dp))
                                Text("Chạm để hiện hình", color = p.chuMo, fontSize = 15.sp)
                            }
                        }
                    }
                    GocBo(p.nen)
                }

                }

                CotApp(
                    Modifier.offset(12.dp, 12.dp).size(72.dp, c.dp), lan,
                    doiCho = if (appThat) ({ banDoPhai = !banDoPhai; Prefs.datBanDoPhai(ctx, banDoPhai); nhacDong(ctx) }) else null,
                    doiRong = if (appThat) ({ videoRong = !videoRong; Prefs.datVideoRong(ctx, videoRong); nhacDong(ctx) }) else null,
                ) { chonO = it }

                // ---- Nhập điểm đến: chỉ lúc gõ mới to, chọn xong về đúng ô bản đồ ----
                if (timDuong) BangTimDuong(
                    Modifier.offset(96.dp, 12.dp).size(1172.dp, c.dp), dong = { timDuong = false },
                    chon = { timDuong = false; che = Che.THUONG; theo = true; ChiDuong.di(ctx, it) },
                    moAppNgoai = { timDuong = false; moAppNgoai() },
                )

                // ---- Hộp nổi ----
                if (chonO >= 0) HopChonApp(chonO, dong = { chonO = -1; lan++ })
                diemGiu?.let { d ->
                    HopChon("Điểm vừa chọn trên bản đồ", { diemGiu = null }, listOf(
                        "Đi tới đây" to { diemGiu = null; ChiDuong.di(ctx, Noi("Điểm trên bản đồ", "", d.first, d.second)) },
                        "Lưu làm Nhà" to { Prefs.datNoi(ctx, "nha", d.first, d.second); diemGiu = null },
                        "Lưu làm Công ty" to { Prefs.datNoi(ctx, "cong_ty", d.first, d.second); diemGiu = null },
                    ))
                }
                luuNoi?.let { (ma, a, b) ->
                    HopChon("Lưu chỗ xe đang đứng làm ${tenNoi(ma)}?", { luuNoi = null }, listOf(
                        "Lưu" to { Prefs.datNoi(ctx, ma, a, b); luuNoi = null; Toast.makeText(ctx, "Đã lưu ${tenNoi(ma)}", Toast.LENGTH_SHORT).show() },
                    ), "Muốn chọn chỗ khác: nhấn giữ một điểm trên bản đồ.")
                }
            }
        }
    }
}

private fun nhacDong(ctx: Context) =
    Toast.makeText(ctx, "Bấm X đóng hai cửa sổ, rồi chạm vào ô trống để mở theo chỗ mới", Toast.LENGTH_LONG).show()

private fun tenNoi(ma: String) = if (ma == "nha") "Nhà" else "Công ty"

private fun moLuuNoi(ctx: Context, ma: String, mo: (Triple<String, Double, Double>) -> Unit) {
    val l = HanhTrinh.viTri
    if (l == null) Toast.makeText(ctx, "Chưa có GPS. Nhấn giữ một điểm trên bản đồ để lưu ${tenNoi(ma)}", Toast.LENGTH_LONG).show()
    else mo(Triple(ma, l.latitude, l.longitude))
}

// ------------------------------------------------------------------ các mảnh nhỏ dùng chung

@Composable
private fun Nut(hinh: ImageVector, nhan: String, co: Dp = 56.dp, bo: Dp = 18.dp, nen: Color = Color.Transparent, mau: Color? = null, hinhCo: Dp = 26.dp, onClick: () -> Unit) {
    val p = LocalPalette.current
    Box(Modifier.size(co).clip(RoundedCornerShape(bo)).background(nen).clickable { onClick() }, contentAlignment = Alignment.Center) {
        Icon(hinh, nhan, tint = mau ?: p.chu, modifier = Modifier.size(hinhCo))
    }
}

/** Bo góc bằng cách tô màu nền lên bốn góc: rẻ hơn nhiều so với cắt lớp bản đồ / video thật. */
@Composable
private fun GocBo(nen: Color, bo: Dp = 28.dp) {
    androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
        val r = Rect(0f, 0f, size.width, size.height)
        val d = Path().apply {
            fillType = PathFillType.EvenOdd
            addRect(r)
            addRoundRect(RoundRect(r, CornerRadius(bo.toPx())))
        }
        drawPath(d, nen)
    }
}

// ------------------------------------------------------------------ lớp nổi trên bản đồ

@Composable
private fun LopBanDo(
    tenDuong: String, lan: Int, to: Boolean, theo: Boolean, hep: Boolean,
    doiCho: () -> Unit, phongTo: () -> Unit, veXe: () -> Unit, xinQuyen: () -> Unit,
    noi: (String) -> Unit, doiNoi: (String) -> Unit, danDuong: () -> Unit,
) {
    val ctx = LocalContext.current
    val p = LocalPalette.current
    val coQuyen = remember(lan) { HanhTrinh.coQuyen(ctx) }
    var bayGio by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { bayGio = System.currentTimeMillis(); delay(3000) } }
    val coGps = HanhTrinh.viTri != null && bayGio - HanhTrinh.lucNhan < 8000

    Box(Modifier.fillMaxSize()) {
        val dich = ChiDuong.dich
        if (dich != null) BangRe(Modifier.align(Alignment.TopStart).padding(16.dp), dich, hep)
        else Column(
            Modifier.align(Alignment.TopStart).padding(16.dp).kinh(p, 22.dp)
                .clickable(enabled = !coQuyen) { xinQuyen() }.padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            val chinh = when { !coQuyen -> "Chạm để bật vị trí"; tenDuong.isNotBlank() -> tenDuong; coGps -> "Đang tìm tên đường"; else -> "Đang chờ GPS" }
            Text(chinh, color = p.chu, fontSize = if (hep) 19.sp else 22.sp, lineHeight = 29.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = if (hep) 224.dp else 400.dp))
            val phu = if (!coQuyen) "Cần để hiện xe trên bản đồ" else HanhTrinh.khuVuc
            if (phu.isNotBlank()) Text(phu, color = p.chuMo, fontSize = 15.sp, lineHeight = 21.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = if (hep) 224.dp else 400.dp))
        }
        Column(Modifier.align(Alignment.TopEnd).padding(16.dp).kinh(p, 20.dp)) {
            Nut(if (to) HinhVe.thuNho else HinhVe.phongTo, if (to) "Thu nhỏ bản đồ" else "Phóng to bản đồ", onClick = phongTo)
            if (!to) Nut(HinhVe.doiCho, "Đổi chỗ bản đồ và video", onClick = doiCho)
        }

        Row(
            Modifier.align(Alignment.BottomStart).padding(16.dp).kinh(p, 26.dp).height(if (hep) 64.dp else 88.dp).padding(horizontal = if (hep) 16.dp else 24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(if (coGps) "${HanhTrinh.kmh}" else "--", color = p.chu, fontSize = if (hep) 46.sp else 60.sp, lineHeight = if (hep) 50.sp else 64.sp, letterSpacing = (-2).sp, fontWeight = FontWeight.SemiBold)
            Text("km/h", color = p.chuMo, fontSize = 17.sp, modifier = Modifier.padding(start = 8.dp, top = if (hep) 14.dp else 20.dp))
            if (!hep) Box(Modifier.padding(horizontal = 20.dp).size(1.dp, 48.dp).background(p.vienKinh))
            if (!hep) Column {
                // Đang chỉ đường thì hiện phần còn lại, không thì hiện chuyến đang chạy
                val di = ChiDuong.tuyen != null
                Text(if (di) "Còn ${phutGio(ChiDuong.conGiay)}" else HanhTrinh.thoiGian(), color = p.chu, fontSize = 17.sp, lineHeight = 25.sp)
                Text(if (di) ChiDuong.ghiMet(ChiDuong.con) else HanhTrinh.quangDuong(), color = p.chuMo, fontSize = 17.sp, lineHeight = 25.sp)
            }
        }

        Column(Modifier.align(Alignment.BottomEnd).padding(16.dp), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (!theo) Box(Modifier.kinh(p, 20.dp)) { Nut(HinhVe.viTri, "Về vị trí xe", onClick = veXe) }
            Column(Modifier.kinh(p, 20.dp)) {
                NutNoi(HinhVe.nha, "Đi về Nhà, giữ để đổi", { noi("nha") }, { doiNoi("nha") })
                NutNoi(HinhVe.congTy, "Đi tới Công ty, giữ để đổi", { noi("cong_ty") }, { doiNoi("cong_ty") })
            }
            Row(
                Modifier.height(64.dp).clip(RoundedCornerShape(24.dp)).background(if (dich != null) p.chu else p.xanh).clickable { danDuong() }.padding(horizontal = if (hep) 18.dp else 26.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(if (dich != null) HinhVe.dong else HinhVe.danDuong, null, tint = if (dich != null) p.dao else p.trenXanh, modifier = Modifier.size(26.dp))
                Text(if (dich != null) "Dừng" else "Dẫn đường", color = if (dich != null) p.dao else p.trenXanh, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 12.dp))
            }
        }
        Text("© OpenMapTiles © OpenStreetMap", color = p.chuMo, fontSize = 10.sp, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 2.dp))
    }
}

private fun phutGio(giay: Float): String {
    val m = (giay / 60).toInt().coerceAtLeast(1)
    return if (m < 60) "$m phút" else "${m / 60} giờ %02d".format(m % 60)
}

/** Băng báo rẽ: mũi tên to, còn bao xa, rẽ vào đường nào. Chạm vào loa để tắt / bật giọng đọc. */
@Composable
private fun BangRe(modifier: Modifier, dich: Noi, hep: Boolean) {
    val ctx = LocalContext.current
    val p = LocalPalette.current
    var giong by remember { mutableStateOf(Prefs.giongNoi(ctx)) }
    val b = ChiDuong.ke
    Row(modifier.width(if (hep) 280.dp else 560.dp).kinh(p, 22.dp).padding(start = 16.dp, top = 10.dp, bottom = 10.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        if (b != null) Icon(HinhVe.re(b.huong), null, tint = p.xanh, modifier = Modifier.size(if (hep) 44.dp else 56.dp))
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(if (b != null) ChiDuong.ghiMet(ChiDuong.toiKe) else "Đang tính đường", color = p.chu, fontSize = if (b != null) 28.sp else 20.sp, lineHeight = 34.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            val dong2 = when { b != null -> b.cau.replaceFirstChar { it.uppercase() }; ChiDuong.baoLoi.isNotBlank() -> ChiDuong.baoLoi; else -> dich.ten }
            Text(dong2, color = p.chuMo, fontSize = if (hep) 16.sp else 18.sp, lineHeight = 23.sp, maxLines = if (hep) 2 else 1, overflow = TextOverflow.Ellipsis)
            if (hep && ChiDuong.tuyen != null) Text("Còn ${phutGio(ChiDuong.conGiay)}, ${ChiDuong.ghiMet(ChiDuong.con)}", color = p.chu, fontSize = 15.sp, lineHeight = 22.sp, maxLines = 1)
        }
        Nut(if (giong) HinhVe.loa else HinhVe.loaTat, if (giong) "Tắt giọng đọc" else "Bật giọng đọc", 48.dp, 16.dp, hinhCo = 22.dp) { giong = !giong; Prefs.datGiongNoi(ctx, giong) }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NutNoi(hinh: ImageVector, nhan: String, bam: () -> Unit, giu: () -> Unit) {
    val p = LocalPalette.current
    Box(Modifier.size(56.dp).combinedClickable(onClick = bam, onLongClick = giu), contentAlignment = Alignment.Center) {
        Icon(hinh, nhan, tint = p.chu, modifier = Modifier.size(26.dp))
    }
}

// ------------------------------------------------------------------ cột app bên trái

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CotApp(modifier: Modifier, lan: Int, doiCho: (() -> Unit)?, doiRong: (() -> Unit)?, doiO: (Int) -> Unit) {
    val ctx = LocalContext.current
    val p = LocalPalette.current
    val o by produceState(List<Triple<String, String, ImageBitmap?>?>(4) { null }, lan) {
        value = withContext(Dispatchers.IO) {
            (0..3).map { i ->
                val goi = Prefs.oApp(ctx, i) ?: CarApps.macDinhO(ctx, i)
                if (goi.isNullOrBlank() || !CarApps.daCai(ctx, goi)) null
                else Triple(goi, CarApps.ten(ctx, goi), CarApps.iconBitmap(ctx, goi, 132))
            }
        }
    }
    Column(modifier.kinh(p, 28.dp).padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Nut(HinhVe.ungDung, "Tất cả ứng dụng") { ctx.startActivity(Intent(ctx, AppDrawerActivity::class.java)) }
        o.forEachIndexed { i, a ->
            Box(
                Modifier.size(56.dp).clip(RoundedCornerShape(18.dp)).combinedClickable(
                    onClick = { if (a == null) doiO(i) else CarApps.mo(ctx, a.first) },
                    onLongClick = { doiO(i) },
                ),
                contentAlignment = Alignment.Center,
            ) {
                val hinh = a?.third
                if (a != null && hinh != null) Image(hinh, a.second + ", giữ để đổi", Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)))
                else Icon(HinhVe.cong, "Thêm ứng dụng", tint = p.chuMo, modifier = Modifier.size(26.dp))
            }
        }
        Spacer(Modifier.weight(1f))
        if (doiRong != null) Nut(HinhVe.videoRong, "Đổi độ rộng hai app", onClick = doiRong)
        if (doiCho != null) Nut(HinhVe.doiCho, "Đổi chỗ hai app", onClick = doiCho)
        else Nut(HinhVe.tiaSet, "Dọn RAM") {
            Toast.makeText(ctx, "Đang dọn", Toast.LENGTH_SHORT).show()
            val app = ctx.applicationContext
            Thread {
                val m = CarApps.donRam(app); val con = CarApps.ramTrongMb(app)
                (ctx as? ComponentActivity)?.runOnUiThread { Toast.makeText(app, "Đã dọn $m MB, còn trống $con MB", Toast.LENGTH_LONG).show() }
            }.start()
        }
        Nut(HinhVe.caiDat, "Cài đặt") { ctx.startActivity(Intent(ctx, SettingsActivity::class.java)) }
    }
}

// ------------------------------------------------------------------ giờ, ngày, thời tiết

@Composable
private fun TheGio(modifier: Modifier, lan: Int) {
    val ctx = LocalContext.current
    val p = LocalPalette.current
    var luc by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) { while (true) { luc = Date(); delay(1000L * (60 - Calendar.getInstance().get(Calendar.SECOND)) + 50) } }
    var tt by remember { mutableStateOf(ThoiTiet.doc(ctx)) }
    LaunchedEffect(lan, luc) { tt = ThoiTiet.doc(ctx); delay(8000); tt = ThoiTiet.doc(ctx) }

    Row(modifier.kinh(p, 28.dp).padding(horizontal = 22.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(SimpleDateFormat("HH:mm", Locale.US).format(luc), color = p.chu, fontSize = 52.sp, letterSpacing = (-2).sp, fontWeight = FontWeight.SemiBold)
        Column(Modifier.weight(1f).padding(start = 18.dp)) {
            Text(ngayDuong(luc), color = p.chu, fontSize = 16.sp, lineHeight = 24.sp, maxLines = 1)
            val c = Calendar.getInstance()
            val a = AmLich.tu(c.get(Calendar.DAY_OF_MONTH), c.get(Calendar.MONTH) + 1, c.get(Calendar.YEAR))
            Text("${a.ngay}/${a.thang}${if (a.nhuan) " nhuận" else ""} âm lịch", color = p.chuMo, fontSize = 16.sp, lineHeight = 24.sp, maxLines = 1)
        }
        tt?.let {
            Icon(HinhVe.thoiTiet(it.ma, it.laNgay), ThoiTiet.moTa(it.ma), tint = p.chu, modifier = Modifier.size(32.dp))
            Text("${it.nhietDo}°", color = p.chu, fontSize = 28.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 8.dp))
        }
    }
}

private fun ngayDuong(d: Date): String {
    val c = Calendar.getInstance().apply { time = d }
    val thu = arrayOf("Chủ nhật", "Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy")[c.get(Calendar.DAY_OF_WEEK) - 1]
    return "$thu, ${c.get(Calendar.DAY_OF_MONTH)}/${c.get(Calendar.MONTH) + 1}"
}

// ------------------------------------------------------------------ video + điều khiển

/** Khung phải khi chưa mở YouTube: ảnh bài đang nghe (Spotify…) hoặc mời chọn video. */
@Composable
private fun ChuaCoVideo(yt: YouTube, appYt: String?, timVideo: () -> Unit) {
    val ctx = LocalContext.current
    val p = LocalPalette.current
    val cu = remember { Prefs.videoCu(ctx) }
    var anh by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(Unit) {
        var ban = -1L
        while (true) { if (NhacState.ban != ban) { ban = NhacState.ban; anh = NhacState.anh?.asImageBitmap() }; delay(1000) }
    }
    Box(Modifier.fillMaxSize()) {
        anh?.let {
            Image(it, "Ảnh bìa bài đang phát", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(Color(0x99000000)))
        }
        val mau = if (anh != null) Color.White else p.chu
        Column(Modifier.fillMaxSize().padding(28.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                NutChu(HinhVe.timKiem, "Tìm video", p.xanh, p.trenXanh, timVideo)
                if (cu != null) NutChu(HinhVe.phat, "Xem tiếp", if (anh != null) Color(0x40FFFFFF) else p.mo, mau) { yt.mo(cu.first) }
            }
            if (cu != null && cu.second.isNotBlank()) Text(cu.second, color = mau, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 16.dp))
            // App YouTube thật: đăng nhập, đổi tài khoản, xem danh sách riêng đều ở đó
            if (appYt != null) Box(Modifier.padding(top = 16.dp)) {
                NutChu(HinhVe.taiKhoan, "App YouTube, có tài khoản", if (anh != null) Color(0x40FFFFFF) else p.mo, mau) { CarApps.mo(ctx, appYt) }
            }
        }
    }
}

@Composable
private fun NutChu(hinh: ImageVector, chu: String, nen: Color, mau: Color, onClick: () -> Unit) {
    Row(Modifier.height(60.dp).clip(RoundedCornerShape(22.dp)).background(nen).clickable { onClick() }.padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(hinh, null, tint = mau, modifier = Modifier.size(24.dp))
        Text(chu, color = mau, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 10.dp))
    }
}

/** CAO: thẻ đứng dưới video vừa. NGANG: thẻ thấp dưới video rộng. DAI: một hàng dưới video phóng to. */
private enum class KieuNut { CAO, NGANG, DAI }

/** Một bộ nút cho cả hai nguồn: video YouTube trong khung, hoặc app nhạc đang phát (Spotify…). */
@Composable
private fun DieuKhien(
    modifier: Modifier, yt: YouTube, chiTieng: Boolean, kieu: KieuNut,
    doiChiTieng: () -> Unit, timVideo: () -> Unit, doiRong: () -> Unit, phongTo: () -> Unit,
) {
    val ctx = LocalContext.current
    val p = LocalPalette.current
    var nhip by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { while (true) { delay(1000); nhip++ } }

    val t = yt.trang
    val laVideo = t.dangXem && (t.dangPhat || !NhacState.dangPhat)
    val ten: String; val phu: String; val giay: Float; val dai: Float; val phat: Boolean
    if (laVideo) { ten = t.ten.ifBlank { "Đang tải video" }; phu = t.kenh.ifBlank { "YouTube" }; giay = t.giay; dai = t.dai; phat = t.dangPhat }
    else {
        nhip   // đọc để vẽ lại mỗi giây
        val co = NhacState.ten.isNotBlank()
        ten = if (co) NhacState.ten else "Chưa phát gì"
        phu = when { co -> NhacState.nghiSi; NhacState.coQuyen(ctx) -> "Chọn video hoặc mở app nhạc"; else -> "Bật quyền đọc tên bài trong Cài đặt" }
        giay = NhacState.dangO() / 1000f; dai = NhacState.dai / 1000f; phat = NhacState.dangPhat
    }
    fun nhac(lenh: String) = ctx.sendBroadcast(Intent(ctx, MusicActionReceiver::class.java).setAction(lenh))


    @Composable fun TenBai(m: Modifier, coPhu: Boolean) = Column(m) {
        Text(ten, color = p.chu, fontSize = if (kieu == KieuNut.CAO) 21.sp else 19.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (coPhu) Text(phu, color = p.chuMo, fontSize = 16.sp, lineHeight = 23.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    @Composable fun ThanhTua(m: Modifier) = Row(m, verticalAlignment = Alignment.CenterVertically) {
        val ti = if (dai > 0) (giay / dai).coerceIn(0f, 1f) else 0f
        Text(if (dai > 0) phutGiay(giay) else "--:--", color = p.chuMo, fontSize = 14.sp)
        Box(
            Modifier.weight(1f).height(44.dp).padding(horizontal = 12.dp).semantics { contentDescription = "Chạm để tua" }
                .pointerInput(laVideo) {
                    detectTapGestures { d ->
                        val x = (d.x / size.width).coerceIn(0f, 1f)
                        if (laVideo) yt.tua(x) else if (NhacState.dai > 0) NhacState.tua(ctx, (NhacState.dai * x).toLong())
                    }
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(p.mo))
            if (ti > 0f) Box(Modifier.fillMaxWidth(ti).height(6.dp).clip(CircleShape).background(p.xanh))
        }
        Text(if (dai > 0) phutGiay(dai) else "--:--", color = p.chuMo, fontSize = 14.sp)
    }
    @Composable fun NutTaiNghe() = Nut(HinhVe.taiNghe, if (chiTieng) "Hiện lại hình" else "Chỉ nghe tiếng", 60.dp, 20.dp, if (chiTieng) p.xanh else p.mo, if (chiTieng) p.trenXanh else null, onClick = doiChiTieng)
    @Composable fun NutTruoc() = Nut(HinhVe.truoc, "Bài trước", 60.dp, 20.dp) { if (laVideo) yt.truoc() else nhac(MusicActionReceiver.TRUOC) }
    @Composable fun NutPhat(co: Dp) = Nut(if (phat) HinhVe.dung else HinhVe.phat, if (phat) "Tạm dừng" else "Phát", co, co / 2, p.chu, p.dao, 28.dp) { if (laVideo) yt.phatDung() else nhac(MusicActionReceiver.PHAT) }
    @Composable fun NutSau() = Nut(HinhVe.sau, "Bài tiếp", 60.dp, 20.dp) { if (laVideo) yt.sau() else nhac(MusicActionReceiver.SAU) }
    @Composable fun NutTim() = Nut(HinhVe.danhSach, "Tìm video", 60.dp, 20.dp, p.mo, onClick = timVideo)
    @Composable fun NutRong() = Nut(if (kieu == KieuNut.NGANG) HinhVe.videoVua else HinhVe.videoRong, if (kieu == KieuNut.NGANG) "Thu video, nới bản đồ" else "Nới rộng video, thu bản đồ", onClick = doiRong)
    @Composable fun NutTo() = Nut(if (kieu == KieuNut.DAI) HinhVe.thuNho else HinhVe.phongTo, if (kieu == KieuNut.DAI) "Thu nhỏ video" else "Phóng to video", onClick = phongTo)

    when (kieu) {
        KieuNut.CAO -> Column(modifier.kinh(p, 28.dp).padding(horizontal = 22.dp, vertical = 16.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TenBai(Modifier.weight(1f), true)
                NutRong(); if (yt.web != null) NutTo()
            }
            ThanhTua(Modifier.fillMaxWidth())
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                NutTaiNghe(); NutTruoc(); NutPhat(72.dp); NutSau(); NutTim()
            }
        }
        KieuNut.NGANG -> Column(modifier.kinh(p, 28.dp).padding(horizontal = 22.dp, vertical = 12.dp), verticalArrangement = Arrangement.SpaceBetween) {
            TenBai(Modifier.fillMaxWidth(), false)
            ThanhTua(Modifier.fillMaxWidth())
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                NutTaiNghe(); NutTim(); NutTruoc(); NutPhat(64.dp); NutSau(); NutRong()
                if (yt.web != null) NutTo() else Spacer(Modifier.size(56.dp))
            }
        }
        KieuNut.DAI -> Row(modifier.kinh(p, 28.dp).padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            NutTruoc(); NutPhat(60.dp); NutSau()
            TenBai(Modifier.weight(1f).padding(start = 8.dp), false)
            ThanhTua(Modifier.weight(1f))
            NutTo()
        }
    }
}

private fun phutGiay(s: Float): String {
    val t = s.toInt()
    return if (t >= 3600) "%d:%02d:%02d".format(t / 3600, t / 60 % 60, t % 60) else "%d:%02d".format(t / 60, t % 60)
}

// ------------------------------------------------------------------ hộp nổi

@Composable
private fun NenHop(dong: () -> Unit, noiDung: @Composable () -> Unit) {
    val p = LocalPalette.current
    Box(Modifier.fillMaxSize().background(Color(0x8C000000)).clickable { dong() }, contentAlignment = Alignment.Center) {
        Box(Modifier.clip(RoundedCornerShape(28.dp)).background(p.the).clickable(enabled = false) {}.padding(24.dp)) { noiDung() }
    }
}

@Composable
private fun HopChon(tieuDe: String, dong: () -> Unit, nut: List<Pair<String, () -> Unit>>, ghiChu: String? = null) {
    val p = LocalPalette.current
    NenHop(dong) {
        Column(Modifier.width(460.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(tieuDe, color = p.chu, fontSize = 21.sp, lineHeight = 29.sp, fontWeight = FontWeight.SemiBold)
            if (ghiChu != null) Text(ghiChu, color = p.chuMo, fontSize = 16.sp, lineHeight = 23.sp)
            nut.forEachIndexed { i, (chu, lam) ->
                Box(Modifier.fillMaxWidth().height(60.dp).clip(RoundedCornerShape(20.dp)).background(if (i == 0) p.xanh else p.mo).clickable { lam() }, contentAlignment = Alignment.Center) {
                    Text(chu, color = if (i == 0) p.trenXanh else p.chu, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                }
            }
            Box(Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(20.dp)).clickable { dong() }, contentAlignment = Alignment.Center) {
                Text("Đóng", color = p.chuMo, fontSize = 18.sp)
            }
        }
    }
}

@Composable
private fun HopChonApp(o: Int, dong: () -> Unit) {
    val ctx = LocalContext.current
    val p = LocalPalette.current
    val ds by produceState(emptyList<CarApps.AppInfo>()) { value = withContext(Dispatchers.IO) { CarApps.danhSach(ctx) } }
    NenHop(dong) {
        Column(Modifier.size(900.dp, 520.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Chọn app cho ô này", color = p.chu, fontSize = 21.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Box(Modifier.height(56.dp).clip(RoundedCornerShape(18.dp)).background(p.mo).clickable { Prefs.datOApp(ctx, o, ""); dong() }.padding(horizontal = 20.dp), contentAlignment = Alignment.Center) {
                    Text("Để trống", color = p.chu, fontSize = 17.sp)
                }
                Nut(HinhVe.dong, "Đóng", onClick = dong)
            }
            LazyVerticalGrid(GridCells.Fixed(6), Modifier.fillMaxSize().padding(top = 12.dp)) {
                items(ds, key = { it.goi }) { a ->
                    val hinh by produceState<ImageBitmap?>(null, a.goi) { value = withContext(Dispatchers.IO) { CarApps.iconBitmap(ctx, a.goi, 132) } }
                    Column(Modifier.clip(RoundedCornerShape(16.dp)).clickable { Prefs.datOApp(ctx, o, a.goi); dong() }.padding(8.dp).fillMaxWidth().height(100.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(56.dp)) { hinh?.let { Image(it, null, Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp))) } }
                        Text(a.ten, color = p.chu, fontSize = 14.sp, lineHeight = 18.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp))
                    }
                }
            }
        }
    }
}
