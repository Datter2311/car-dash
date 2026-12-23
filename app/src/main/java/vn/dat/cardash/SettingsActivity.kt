package vn.dat.cardash

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.dat.cardash.ui.CarTheme
import vn.dat.cardash.ui.LocalPalette

/** Cài đặt launcher. */
class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ManHinh() }
    }
}

@Composable
private fun ManHinh() {
    val ctx = LocalContext.current
    var toi by remember { mutableStateOf(Prefs.toi(ctx)) }
    CarTheme(toi) {
        val p = LocalPalette.current
        var cheDo by remember { mutableStateOf(Prefs.cheDo(ctx)) }
        var tuDon by remember { mutableStateOf(Prefs.tuDonRam(ctx)) }

        Column(Modifier.fillMaxSize().background(p.nen).verticalScroll(rememberScrollState()).padding(24.dp)) {
            Text("AutoDrive — Cài đặt", color = p.chu, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(16.dp))

            Nhan("Giao diện")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (v in listOf("auto" to "Tự động", "dem" to "Ban đêm", "ngay" to "Ban ngày")) {
                    ChonNho(v.second, cheDo == v.first) {
                        cheDo = v.first; Prefs.datCheDo(ctx, v.first); toi = Prefs.toi(ctx)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))

            Nhan("Dọn dẹp")
            NutLon(if (tuDon) "Tự dọn RAM khi về màn chính: BẬT" else "Tự dọn RAM khi về màn chính: TẮT", p.the2) {
                tuDon = !tuDon; Prefs.datTuDonRam(ctx, tuDon)
            }
            Spacer(Modifier.height(10.dp))
            NutLon("Dọn app (tick chọn để gỡ)", p.xanh) { ctx.startActivity(Intent(ctx, CleanupActivity::class.java)) }
            Spacer(Modifier.height(10.dp))
            NutLon("Dọn RAM ngay", p.the2) {
                Toast.makeText(ctx, "Đang dọn…", Toast.LENGTH_SHORT).show()
                Thread {
                    val m = CarApps.donRam(ctx)
                    (ctx as? ComponentActivity)?.runOnUiThread {
                        Toast.makeText(ctx, "Đã dọn · +${m}MB · còn ${CarApps.ramTrongMb(ctx)}MB", Toast.LENGTH_LONG).show()
                    }
                }.start()
            }
            Spacer(Modifier.height(16.dp))

            Nhan("Màn hình chính")
            NutLon("Mở ngăn ứng dụng", p.the2) { ctx.startActivity(Intent(ctx, AppDrawerActivity::class.java)) }
            Spacer(Modifier.height(10.dp))
            NutLon("🏠 Đặt AutoDrive làm màn hình chính (đổi lại được)", Color(0xFF2563EB)) {
                Toast.makeText(ctx, "Chọn AutoDrive làm Home. Đổi lại ICAR cũng ở đây.", Toast.LENGTH_LONG).show()
                try { ctx.startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) }
                catch (e: Exception) { ctx.startActivity(Intent(Settings.ACTION_SETTINGS)) }
            }
            Spacer(Modifier.height(20.dp))
            Text("GPS/CANBUS: màn này báo CAN không xác định nên không đọc được áp suất lốp, A/C, điện áp.",
                color = p.chuMo, fontSize = 13.sp)
        }
    }
}

@Composable
private fun Nhan(s: String) {
    val p = LocalPalette.current
    Text(s, color = p.chuMo, fontSize = 14.sp, fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(bottom = 8.dp))
}

@Composable
private fun NutLon(s: String, mau: Color, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(mau)
            .clickable { onClick() }.padding(vertical = 14.dp, horizontal = 18.dp),
    ) { Text(s, color = Color.White, fontSize = 17.sp) }
}

@Composable
private fun ChonNho(s: String, chon: Boolean, onClick: () -> Unit) {
    val p = LocalPalette.current
    Box(
        Modifier.clip(RoundedCornerShape(12.dp)).background(if (chon) p.xanh else p.the2)
            .clickable { onClick() }.padding(horizontal = 18.dp, vertical = 12.dp),
    ) { Text(s, color = if (chon) Color.White else p.chu, fontSize = 15.sp) }
}
