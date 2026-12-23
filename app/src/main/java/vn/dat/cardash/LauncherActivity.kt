package vn.dat.cardash

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.dat.cardash.ui.CarTheme
import vn.dat.cardash.ui.LocalPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Launcher chính AutoDrive: Dock tài xế + màn chia đôi Bản đồ/YouTube + thanh dưới. */
class LauncherActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent { ManHinhChinh() }
    }

    override fun onResume() {
        super.onResume()
        if (Prefs.tuDonRam(this)) Thread { CarApps.donRam(this) }.start()
    }

    override fun onBackPressed() { /* launcher: ở yên */ }
}

@Composable
private fun ManHinhChinh() {
    val ctx = LocalContext.current
    var toi by remember { mutableStateOf(Prefs.toi(ctx)) }
    var tyLe6040 by remember { mutableStateOf(Prefs.tyLe6040(ctx)) }
    var daoBen by remember { mutableStateOf(Prefs.daoBen(ctx)) }

    // cập nhật ngày/đêm tự động mỗi phút
    LaunchedEffect(Unit) {
        while (true) { toi = Prefs.toi(ctx); kotlinx.coroutines.delay(60_000) }
    }

    CarTheme(toi) {
        val p = LocalPalette.current
        Column(Modifier.fillMaxSize().background(p.nen)) {
            Row(Modifier.fillMaxWidth().weight(1f)) {
                Dock(onApps = { ctx.startActivity(Intent(ctx, AppDrawerActivity::class.java)) },
                    onCaiDat = { ctx.startActivity(Intent(ctx, SettingsActivity::class.java)) })
                Workspace(
                    tyLe6040 = tyLe6040, daoBen = daoBen,
                    doiTyLe = { tyLe6040 = !tyLe6040; Prefs.datTyLe6040(ctx, tyLe6040) },
                    doiBen = { daoBen = !daoBen; Prefs.datDaoBen(ctx, daoBen) },
                )
            }
            ThanhDuoi()
        }
    }
}

@Composable
private fun Dock(onApps: () -> Unit, onCaiDat: () -> Unit) {
    val ctx = LocalContext.current
    val p = LocalPalette.current
    var gio by remember { mutableStateOf(dinhDangGio()) }
    LaunchedEffect(Unit) { while (true) { gio = dinhDangGio(); kotlinx.coroutines.delay(10_000) } }

    Column(
        Modifier.fillMaxHeight().width(84.dp).background(p.the).padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(gio, color = p.chu, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text("GPS", color = p.chuMo, fontSize = 11.sp)
        Spacer(Modifier.height(4.dp))
        NutDock("Bản đồ", p.xanh) { CarApps.goiBanDo(ctx)?.let { CarApps.mo(ctx, it) } ?: thieu(ctx, "bản đồ") }
        NutDock("YouTube", p.doo) { CarApps.goiYouTube(ctx)?.let { CarApps.mo(ctx, it) } ?: thieu(ctx, "YouTube") }
        NutDock("Ứng dụng", p.the2, onClick = onApps)
        Spacer(Modifier.weight(1f))
        NutDock("Cài đặt", p.the2, onClick = onCaiDat)
    }
}

@Composable
private fun NutDock(nhan: String, mau: Color, onClick: () -> Unit) {
    val p = LocalPalette.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)).background(mau).clickable { onClick() },
        )
        Spacer(Modifier.height(3.dp))
        Text(nhan, color = p.chuMo, fontSize = 11.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun Workspace(tyLe6040: Boolean, daoBen: Boolean, doiTyLe: () -> Unit, doiBen: () -> Unit) {
    val ctx = LocalContext.current
    val p = LocalPalette.current
    val wBanDo = if (tyLe6040) 0.6f else 0.5f
    val wYt = 1f - wBanDo

    Box(Modifier.fillMaxSize().padding(10.dp)) {
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (daoBen) {
                Khung(wYt, "YouTube", "Giải trí · video, nhạc", p.doo, Color(0xFF9B0F0F), CarApps.goiYouTube(ctx)) {
                    CarApps.goiYouTube(ctx)?.let { CarApps.mo(ctx, it) } ?: thieu(ctx, "YouTube")
                }
                Khung(wBanDo, "Bản đồ", "Dẫn đường · Vietmap / Maps", p.xanh, Color(0xFF13329C), CarApps.goiBanDo(ctx)) {
                    CarApps.goiBanDo(ctx)?.let { CarApps.mo(ctx, it) } ?: thieu(ctx, "bản đồ")
                }
            } else {
                Khung(wBanDo, "Bản đồ", "Dẫn đường · Vietmap / Maps", p.xanh, Color(0xFF13329C), CarApps.goiBanDo(ctx)) {
                    CarApps.goiBanDo(ctx)?.let { CarApps.mo(ctx, it) } ?: thieu(ctx, "bản đồ")
                }
                Khung(wYt, "YouTube", "Giải trí · video, nhạc", p.doo, Color(0xFF9B0F0F), CarApps.goiYouTube(ctx)) {
                    CarApps.goiYouTube(ctx)?.let { CarApps.mo(ctx, it) } ?: thieu(ctx, "YouTube")
                }
            }
        }

        // nút điều khiển góc trên phải
        Row(
            Modifier.align(Alignment.TopEnd).padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            NutNho(if (tyLe6040) "60/40" else "50/50", doiTyLe)
            NutNho("Đảo bên", doiBen)
        }

        // nút chia đôi thật, đáy giữa
        Box(
            Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp)
                .clip(RoundedCornerShape(14.dp)).background(p.xanh)
                .clickable {
                    val ok = CarApps.chiaDoi(ctx, CarApps.goiBanDo(ctx), CarApps.goiYouTube(ctx))
                    Toast.makeText(
                        ctx,
                        if (ok) "Nếu máy không tự chia: bấm nút vuông (recent) rồi chọn chia đôi"
                        else "Cần cài cả Bản đồ và YouTube",
                        Toast.LENGTH_LONG,
                    ).show()
                }
                .padding(horizontal = 20.dp, vertical = 10.dp),
        ) {
            Text("▣  Chia đôi màn hình thật · Bản đồ + YouTube", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.Khung(
    w: Float, ten: String, phu: String, c1: Color, c2: Color, goi: String?, onClick: () -> Unit,
) {
    val ctx = LocalContext.current
    Column(
        Modifier.fillMaxHeight().weight(w).clip(RoundedCornerShape(16.dp))
            .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(c1, c2)))
            .clickable { onClick() }
            .padding(18.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val icon = goi?.let { CarApps.iconBitmap(ctx, it, 160) }
        if (icon != null) {
            Image(icon, contentDescription = ten, modifier = Modifier.size(72.dp).clip(RoundedCornerShape(16.dp)))
        } else {
            Box(Modifier.size(72.dp).clip(RoundedCornerShape(16.dp)).background(Color(0x33FFFFFF)))
        }
        Spacer(Modifier.height(10.dp))
        Text(ten, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(phu, color = Color(0xFFE6ECF5), fontSize = 14.sp)
    }
}

@Composable
private fun NutNho(nhan: String, onClick: () -> Unit) {
    val p = LocalPalette.current
    Box(
        Modifier.clip(RoundedCornerShape(10.dp)).background(p.the2.copy(alpha = 0.92f))
            .border(1.dp, p.vien, RoundedCornerShape(10.dp))
            .clickable { onClick() }.padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(nhan, color = p.chu, fontSize = 14.sp)
    }
}

@Composable
private fun ThanhDuoi() {
    val ctx = LocalContext.current
    val p = LocalPalette.current
    val am = remember { ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVol = remember { am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var vol by remember { mutableStateOf(am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat()) }

    Row(
        Modifier.fillMaxWidth().height(52.dp).background(p.the).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Đang chạy song song: Bản đồ + YouTube", color = p.chuMo, fontSize = 13.sp)
        Spacer(Modifier.weight(1f))
        Text("🔊", fontSize = 16.sp)
        Spacer(Modifier.width(8.dp))
        Slider(
            value = vol, valueRange = 0f..maxVol.toFloat(),
            onValueChange = {
                vol = it
                am.setStreamVolume(AudioManager.STREAM_MUSIC, it.toInt(), 0)
            },
            colors = SliderDefaults.colors(thumbColor = p.xanh, activeTrackColor = p.xanh),
            modifier = Modifier.width(220.dp),
        )
    }
}

private fun dinhDangGio(): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
private fun thieu(ctx: Context, ten: String) = Toast.makeText(ctx, "Chưa cài app $ten", Toast.LENGTH_SHORT).show()
