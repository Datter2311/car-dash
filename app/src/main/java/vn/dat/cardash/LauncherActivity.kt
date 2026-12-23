package vn.dat.cardash

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.media.AudioManager
import android.os.Bundle
import android.os.Looper
import android.view.WindowManager
import android.webkit.WebView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import vn.dat.cardash.ui.CarTheme
import vn.dat.cardash.ui.LocalPalette
import vn.dat.cardash.ui.Palette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/** Launcher AutoDrive: dock + thanh trạng thái (âm lịch, thời tiết, nhạc) + chia đôi Bản đồ/YouTube + thanh dưới. */
class LauncherActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent { ManHinhChinh() }
    }

    override fun onResume() {
        super.onResume()
        if (Prefs.tuDonRam(this)) Thread { CarApps.donRam(this) }.start()
        Thread {
            val tt = ThoiTiet.doc(this)
            if (tt == null || System.currentTimeMillis() - tt.luc > 30 * 60_000L) ThoiTiet.capNhat(this)
        }.start()
        NhacState.docNgay(this)
    }

    override fun onBackPressed() { /* launcher: ở yên */ }
}

@Composable
private fun ManHinhChinh() {
    val ctx = LocalContext.current
    var toi by remember { mutableStateOf(Prefs.toi(ctx)) }
    var tyLe6040 by remember { mutableStateOf(Prefs.tyLe6040(ctx)) }
    var daoBen by remember { mutableStateOf(Prefs.daoBen(ctx)) }
    var nhung by remember { mutableStateOf(Prefs.nhungYouTube(ctx)) }

    val chu = LocalLifecycleOwner.current
    DisposableEffect(chu) {
        val obs = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_RESUME) {
                toi = Prefs.toi(ctx); tyLe6040 = Prefs.tyLe6040(ctx); daoBen = Prefs.daoBen(ctx); nhung = Prefs.nhungYouTube(ctx)
            }
        }
        chu.lifecycle.addObserver(obs)
        onDispose { chu.lifecycle.removeObserver(obs) }
    }
    LaunchedEffect(Unit) { while (true) { toi = Prefs.toi(ctx); kotlinx.coroutines.delay(60_000) } }

    CarTheme(toi) {
        val p = LocalPalette.current
        Column(Modifier.fillMaxSize().background(p.nen)) {
            Row(Modifier.fillMaxWidth().weight(1f)) {
                Dock()
                Column(Modifier.fillMaxHeight().weight(1f)) {
                    ThanhTrangThai()
                    Workspace(tyLe6040, daoBen, nhung,
                        doiTyLe = { tyLe6040 = !tyLe6040; Prefs.datTyLe6040(ctx, tyLe6040) },
                        doiBen = { daoBen = !daoBen; Prefs.datDaoBen(ctx, daoBen) })
                }
            }
            ThanhDuoi()
        }
    }
}

@Composable
private fun Dock() {
    val ctx = LocalContext.current
    val p = LocalPalette.current
    var gio by remember { mutableStateOf(gioBayGio()) }
    LaunchedEffect(Unit) { while (true) { gio = gioBayGio(); kotlinx.coroutines.delay(10_000) } }

    Column(
        Modifier.fillMaxHeight().width(84.dp).background(p.the).padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(gio, color = p.chu, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text("GPS", color = p.chuMo, fontSize = 11.sp)
        Spacer(Modifier.height(2.dp))
        NutDock("Bản đồ", painterResource(R.drawable.ic_map), p.xanh, Color.White) { CarApps.goiBanDo(ctx)?.let { CarApps.mo(ctx, it) } ?: thieu(ctx, "bản đồ") }
        NutDock("YouTube", painterResource(R.drawable.ic_youtube), p.doo, Color.White) { CarApps.goiYouTube(ctx)?.let { CarApps.mo(ctx, it) } ?: thieu(ctx, "YouTube") }
        NutDock("Ứng dụng", painterResource(R.drawable.ic_apps), p.the2, p.chu) { ctx.startActivity(Intent(ctx, AppDrawerActivity::class.java)) }
        Spacer(Modifier.weight(1f))
        NutDock("Cài đặt", painterResource(R.drawable.ic_gear), p.the2, p.chu) { ctx.startActivity(Intent(ctx, SettingsActivity::class.java)) }
    }
}

@Composable
private fun NutDock(nhan: String, icon: Painter, mau: Color, iconMau: Color, onClick: () -> Unit) {
    val p = LocalPalette.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)).background(mau).clickable { onClick() }, contentAlignment = Alignment.Center) {
            Icon(icon, nhan, tint = iconMau, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.height(3.dp))
        Text(nhan, color = p.chuMo, fontSize = 11.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun ThanhTrangThai() {
    val ctx = LocalContext.current
    val p = LocalPalette.current
    var amLich by remember { mutableStateOf(AmLich.homNay()) }
    var ttText by remember { mutableStateOf(chuoiThoiTiet(ctx)) }
    var nhacBan by remember { mutableIntStateOf(-1) }
    LaunchedEffect(Unit) {
        while (true) {
            amLich = AmLich.homNay(); ttText = chuoiThoiTiet(ctx)
            if (NhacState.ban.toInt() != nhacBan) nhacBan = NhacState.ban.toInt()
            kotlinx.coroutines.delay(2000)
        }
    }

    Row(Modifier.fillMaxWidth().height(46.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(ttText, color = p.chu, fontSize = 15.sp)
        Spacer(Modifier.width(14.dp))
        Text(amLich, color = p.vang, fontSize = 14.sp)
        Spacer(Modifier.weight(1f))
        Text(
            if (NhacState.ten.isNotBlank()) NhacState.ten else if (NhacState.coQuyen(ctx)) "Chưa phát nhạc" else "Nhạc: bật quyền ở Cài đặt",
            color = p.chuMo, fontSize = 14.sp, maxLines = 1,
            modifier = Modifier.width(260.dp), textAlign = TextAlign.End,
        )
        NutNhac("⏮", p) { guiNhac(ctx, MusicActionReceiver.TRUOC) }
        NutNhac(if (NhacState.dangPhat) "⏸" else "▶", p, nhan = true) { guiNhac(ctx, MusicActionReceiver.PHAT) }
        NutNhac("⏭", p) { guiNhac(ctx, MusicActionReceiver.SAU) }
    }
}

@Composable
private fun NutNhac(s: String, p: Palette, nhan: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier.padding(start = 8.dp).size(if (nhan) 40.dp else 36.dp).clip(RoundedCornerShape(50))
            .background(if (nhan) p.xanh else p.the2).clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) { Text(s, color = if (nhan) Color.White else p.chu, fontSize = 15.sp) }
}

@Composable
private fun Workspace(tyLe6040: Boolean, daoBen: Boolean, nhung: Boolean, doiTyLe: () -> Unit, doiBen: () -> Unit) {
    val ctx = LocalContext.current
    val p = LocalPalette.current
    val wBanDo = if (tyLe6040) 0.6f else 0.5f
    val wYt = 1f - wBanDo

    Box(Modifier.fillMaxSize().padding(10.dp)) {
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (daoBen) { KhungYouTube(wYt, nhung); KhungBanDo(wBanDo) } else { KhungBanDo(wBanDo); KhungYouTube(wYt, nhung) }
        }
        Row(Modifier.align(Alignment.TopEnd).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NutNho(if (tyLe6040) "60/40" else "50/50", doiTyLe)
            NutNho("Đảo bên", doiBen)
        }
        Box(
            Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp).clip(RoundedCornerShape(14.dp))
                .background(p.xanh).clickable {
                    val ok = CarApps.chiaDoi(ctx, CarApps.goiBanDo(ctx), CarApps.goiYouTube(ctx))
                    val msg = when {
                        !ok -> "Cần cài cả Bản đồ và YouTube"
                        SplitService.daBat(ctx) -> "Đang tự chia đôi…"
                        else -> "Bật 'Tự chia đôi' trong Cài đặt để chia tự động; giờ bấm nút vuông (recent) rồi chọn chia đôi"
                    }
                    Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()
                }.padding(horizontal = 20.dp, vertical = 10.dp),
        ) { Text("▣  Chia đôi màn hình thật · Bản đồ + YouTube", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold) }
    }
}

@Composable
private fun RowScope.KhungBanDo(w: Float) {
    val ctx = LocalContext.current
    var kmh by remember { mutableIntStateOf(-1) }
    DisposableEffect(Unit) {
        val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val co = ctx.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ctx.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val listener = object : LocationListener {
            override fun onLocationChanged(loc: Location) { kmh = (loc.speed * 3.6f).roundToInt() }
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}
        }
        if (co) try { lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 2f, listener, Looper.getMainLooper()) } catch (_: SecurityException) {}
        onDispose { try { lm.removeUpdates(listener) } catch (_: Exception) {} }
    }
    Box(
        Modifier.fillMaxHeight().weight(w).clip(RoundedCornerShape(16.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF1E4FD6), Color(0xFF13329C))))
            .clickable { CarApps.goiBanDo(ctx)?.let { CarApps.mo(ctx, it) } ?: thieu(ctx, "bản đồ") },
    ) {
        Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(painterResource(R.drawable.ic_map), "Bản đồ", tint = Color.White, modifier = Modifier.size(64.dp))
            Spacer(Modifier.height(10.dp))
            Text("Bản đồ", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Text("Chạm để mở Vietmap / Maps", color = Color(0xFFE6ECF5), fontSize = 14.sp)
        }
        Box(Modifier.align(Alignment.BottomStart).padding(14.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xCC0B0F17)).padding(horizontal = 14.dp, vertical = 8.dp)) {
            Text(if (kmh >= 0) "$kmh km/h" else "-- km/h", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun RowScope.KhungYouTube(w: Float, nhung: Boolean) {
    val ctx = LocalContext.current
    var chiTieng by remember { mutableStateOf(false) }

    Box(
        Modifier.fillMaxHeight().weight(w).clip(RoundedCornerShape(16.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFFE11B1B), Color(0xFF9B0F0F)))),
    ) {
        if (nhung) {
            AndroidView(factory = { c ->
                WebView(c).apply {
                    webViewClient = android.webkit.WebViewClient()
                    webChromeClient = android.webkit.WebChromeClient()
                    settings.javaScriptEnabled = true
                    settings.mediaPlaybackRequiresUserGesture = false
                    settings.domStorageEnabled = true
                    loadUrl("https://m.youtube.com")
                }
            }, modifier = Modifier.fillMaxSize())
            if (chiTieng) {
                Box(Modifier.fillMaxSize().background(Color(0xFF0B0F17)), contentAlignment = Alignment.Center) {
                    Text("🎧 Đang phát — chỉ tiếng (an toàn khi lái)", color = Color.White, fontSize = 16.sp)
                }
            }
            Box(
                Modifier.align(Alignment.TopStart).padding(8.dp).clip(RoundedCornerShape(10.dp))
                    .background(Color(0xCC0B0F17)).clickable { chiTieng = !chiTieng }.padding(horizontal = 12.dp, vertical = 8.dp),
            ) { Text(if (chiTieng) "🎧 Chỉ tiếng: BẬT" else "🎧 Chỉ tiếng", color = Color.White, fontSize = 13.sp) }
        } else {
            Column(
                Modifier.fillMaxSize().clickable { CarApps.goiYouTube(ctx)?.let { CarApps.mo(ctx, it) } ?: thieu(ctx, "YouTube") }.padding(18.dp),
                verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(painterResource(R.drawable.ic_youtube), "YouTube", tint = Color.White, modifier = Modifier.size(64.dp))
                Spacer(Modifier.height(10.dp))
                Text("YouTube", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Text("Giải trí · video, nhạc", color = Color(0xFFFFE0E0), fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun NutNho(nhan: String, onClick: () -> Unit) {
    val p = LocalPalette.current
    Box(
        Modifier.clip(RoundedCornerShape(10.dp)).background(p.the2.copy(alpha = 0.92f))
            .border(1.dp, p.vien, RoundedCornerShape(10.dp)).clickable { onClick() }.padding(horizontal = 12.dp, vertical = 8.dp),
    ) { Text(nhan, color = p.chu, fontSize = 14.sp) }
}

@Composable
private fun ThanhDuoi() {
    val ctx = LocalContext.current
    val p = LocalPalette.current
    val am = remember { ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVol = remember { am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var vol by remember { mutableStateOf(am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat()) }
    val chu = LocalLifecycleOwner.current
    DisposableEffect(chu) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) vol = am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() }
        chu.lifecycle.addObserver(obs); onDispose { chu.lifecycle.removeObserver(obs) }
    }

    Row(Modifier.fillMaxWidth().height(52.dp).background(p.the).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Đang chạy song song: Bản đồ + YouTube", color = p.chuMo, fontSize = 13.sp)
        Spacer(Modifier.weight(1f))
        Text("🔊", fontSize = 16.sp)
        Spacer(Modifier.width(8.dp))
        Slider(
            value = vol, valueRange = 0f..maxVol.toFloat(),
            onValueChange = { vol = it; am.setStreamVolume(AudioManager.STREAM_MUSIC, it.toInt(), 0) },
            colors = SliderDefaults.colors(thumbColor = p.xanh, activeTrackColor = p.xanh),
            modifier = Modifier.width(220.dp),
        )
    }
}

private fun gioBayGio(): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
private fun thieu(ctx: Context, ten: String) { Toast.makeText(ctx, "Chưa cài app $ten", Toast.LENGTH_SHORT).show() }
private fun guiNhac(ctx: Context, hanhDong: String) { ctx.sendBroadcast(Intent(ctx, MusicActionReceiver::class.java).setAction(hanhDong)) }
private fun chuoiThoiTiet(ctx: Context): String {
    val tt = ThoiTiet.doc(ctx) ?: return "🌤 Thời tiết…"
    return "${ThoiTiet.bieuTuong(tt.ma, tt.laNgay)} ${tt.nhietDo}° · ${ThoiTiet.moTa(tt.ma)} · ${tt.thap}°–${tt.cao}°"
}
