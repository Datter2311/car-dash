package vn.dat.cardash

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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

/** Dọn app: tick chọn nhiều app rồi gỡ LẦN LƯỢT TẤT CẢ (hàng đợi), tự reload sau khi gỡ xong. */
class CleanupActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ManHinh() }
    }
}

private data class Dong(val goi: String, val ten: String, val heThong: Boolean)

private fun quet(ctx: Context): List<Dong> {
    val pm = ctx.packageManager
    val coMo = CarApps.danhSach(ctx).map { it.goi }.toSet()
    return pm.getInstalledApplications(0)
        .filter { it.packageName in coMo }
        .map { Dong(it.packageName, pm.getApplicationLabel(it).toString(), (it.flags and ApplicationInfo.FLAG_SYSTEM) != 0) }
        .sortedWith(compareBy({ it.heThong }, { it.ten.lowercase() }))
}

@Composable
private fun ManHinh() {
    val ctx = LocalContext.current
    val ds = remember { mutableStateListOf<Dong>().apply { addAll(quet(ctx)) } }
    val chon = remember { mutableStateListOf<String>() }
    val hangDoi = remember { mutableStateListOf<String>() }

    // Mỗi lần hộp gỡ của Android đóng lại -> gỡ app kế tiếp trong hàng đợi, rồi reload.
    val goTiep = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (hangDoi.isNotEmpty()) hangDoi.removeAt(0)
        chon.clear()
        ds.clear(); ds.addAll(quet(ctx))
        if (hangDoi.isNotEmpty()) {
            // (đặt ở dưới qua LaunchedEffect)
        }
    }
    // khởi động gỡ app đầu hàng đợi
    androidx.compose.runtime.LaunchedEffect(hangDoi.size) {
        if (hangDoi.isNotEmpty()) {
            val goi = hangDoi.first()
            goTiep.launch(
                Intent(Intent.ACTION_UNINSTALL_PACKAGE, Uri.parse("package:$goi"))
                    .putExtra(Intent.EXTRA_RETURN_RESULT, true),
            )
        }
    }

    CarTheme(Prefs.toi(ctx)) {
        val p = LocalPalette.current
        Column(Modifier.fillMaxSize().background(p.nen).padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Dọn app · đã chọn ${chon.size}", color = p.chu, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Box(
                    Modifier.clip(RoundedCornerShape(12.dp)).background(if (chon.isEmpty()) p.the2 else p.xanh)
                        .clickable(enabled = chon.isNotEmpty()) { hangDoi.clear(); hangDoi.addAll(chon) }
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                ) { Text("Gỡ các app đã chọn", color = if (chon.isEmpty()) p.chuMo else p.trenXanh, fontSize = 16.sp) }
            }
            Text("App tự cài gỡ được ngay. App [HỆ THỐNG] thường chỉ 'Tắt' được; đừng tắt camera/vô lăng/Bluetooth.",
                color = p.chuMo, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))

            LazyColumn(Modifier.fillMaxSize().padding(top = 10.dp)) {
                items(ds, key = { it.goi }) { d ->
                    val daChon = d.goi in chon
                    Row(
                        Modifier.fillMaxWidth().height(64.dp).clickable { if (daChon) chon.remove(d.goi) else chon.add(d.goi) }
                            .background(if (daChon) Color(0x2238BDF8) else Color.Transparent).padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val icon = CarApps.iconBitmap(ctx, d.goi, 96)
                        if (icon != null) Image(icon, d.ten, modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)))
                        else Box(Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(p.the2))
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            Text(d.ten, color = p.chu, fontSize = 18.sp)
                            Text(d.goi, color = p.chuMo, fontSize = 12.sp)
                        }
                        if (d.heThong) Text("HỆ THỐNG", color = p.vang, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        else Text("TỰ CÀI", color = p.xanhLa, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(12.dp))
                        Text(if (daChon) "☑" else "☐", color = if (daChon) p.xanh else p.chuMo, fontSize = 22.sp)
                    }
                }
            }
        }
    }
}
