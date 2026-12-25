package vn.dat.cardash

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import vn.dat.cardash.ui.CarTheme
import vn.dat.cardash.ui.LocalPalette

/** Cài đặt launcher. */
class SettingsActivity : ComponentActivity() {
    override fun dispatchKeyEvent(e: android.view.KeyEvent): Boolean {
        if (e.action == android.view.KeyEvent.ACTION_DOWN && e.repeatCount == 0) PhimVoLang.ghi(e.keyCode)
        return super.dispatchKeyEvent(e)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ManHinh() }
    }
}

@Composable
private fun ManHinh() {
    val ctx = LocalContext.current
    var toi by remember { mutableStateOf(Prefs.toi(ctx)) }
    val xinViTri = androidx.activity.compose.rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {}
    CarTheme(toi) {
        val p = LocalPalette.current
        var cheDo by remember { mutableStateOf(Prefs.cheDo(ctx)) }
        var tuDon by remember { mutableStateOf(Prefs.tuDonRam(ctx)) }
        var appThat by remember { mutableStateOf(Prefs.appThat(ctx) && CuaSo.duoc(ctx)) }
        var canBat by remember { mutableStateOf(false) }
        var giong by remember { mutableStateOf(Prefs.giongNoi(ctx)) }
        var nha3D by remember { mutableStateOf(Prefs.nha3D(ctx)) }
        var chiaDoi by remember { mutableStateOf(Prefs.danDuongChiaDoi(ctx)) }
        var appDan by remember { mutableStateOf(CarApps.goiBanDo(ctx)) }
        val dsDan = remember { CarApps.dsDanDuong(ctx) }
        var splitBat by remember { mutableStateOf(SplitService.daBat(ctx)) }
        var nhacQuyen by remember { mutableStateOf(NhacState.coQuyen(ctx)) }
        val chu = LocalLifecycleOwner.current
        DisposableEffect(chu) {
            val obs = LifecycleEventObserver { _, e ->
                if (e == Lifecycle.Event.ON_RESUME) {
                    toi = Prefs.toi(ctx); splitBat = SplitService.daBat(ctx); nhacQuyen = NhacState.coQuyen(ctx)
                }
            }
            chu.lifecycle.addObserver(obs); onDispose { chu.lifecycle.removeObserver(obs) }
        }

        Column(Modifier.fillMaxSize().background(p.nen).verticalScroll(rememberScrollState()).padding(24.dp)) {
            Text("Cài đặt", color = p.chu, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(16.dp))

            Nhan("Giao diện")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (v in listOf("auto" to "Tự động", "dem" to "Ban đêm", "ngay" to "Ban ngày")) {
                    ChonNho(v.second, cheDo == v.first) { cheDo = v.first; Prefs.datCheDo(ctx, v.first); toi = Prefs.toi(ctx) }
                }
            }
            Spacer(Modifier.height(16.dp))

            Nhan("Màn hình chính hiện gì")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ChonNho("Bản đồ và video của AutoDrive", !appThat) { appThat = false; Prefs.datAppThat(ctx, false) }
                ChonNho("App bản đồ thật và app YouTube thật", appThat) {
                    if (CuaSo.duoc(ctx)) { appThat = true; Prefs.datAppThat(ctx, true); Prefs.datVideoRong(ctx, true) } else canBat = true
                }
            }
            if (canBat) {
                Spacer(Modifier.height(10.dp))
                Text(
                    "Cần bật một lần trong Tùy chọn nhà phát triển, gần cuối trang:\n1. Bật cửa sổ dạng tự do (Enable freeform windows)\n2. Buộc các hoạt động có thể thay đổi kích thước (Force activities to be resizable)\nSau đó khởi động lại màn hình rồi quay lại đây chọn.",
                    color = p.chu, fontSize = 16.sp, lineHeight = 24.sp,
                )
                Spacer(Modifier.height(10.dp))
                NutLon("Mở Tùy chọn nhà phát triển", p.xanh, p.trenXanh) {
                    try { ctx.startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)) }
                    catch (_: Exception) { ctx.startActivity(Intent(android.provider.Settings.ACTION_SETTINGS)) }
                }
            }
            Spacer(Modifier.height(16.dp))

            Nhan("Thử nút vô lăng")
            Text(
                if (PhimVoLang.cuoi.isBlank()) "Bấm một nút trên vô lăng. Không hiện gì nghĩa là nút chưa gửi tới app, cần gán nút trong cài đặt vô lăng của ICAR." else "Nút vừa nhận: ${PhimVoLang.cuoi}",
                color = p.chu, fontSize = 16.sp, lineHeight = 24.sp,
            )
            Spacer(Modifier.height(16.dp))

            Nhan("Màn hình chính")
            NutLon(if (giong) "Giọng đọc chỉ đường: BẬT" else "Giọng đọc chỉ đường: TẮT", p.the2, p.chu) {
                giong = !giong; Prefs.datGiongNoi(ctx, giong)
            }
            Spacer(Modifier.height(10.dp))
            NutLon(if (nha3D) "Nhà 3D trên bản đồ: BẬT (tắt nếu thấy giật)" else "Nhà 3D trên bản đồ: TẮT", p.the2, p.chu) {
                nha3D = !nha3D; Prefs.datNha3D(ctx, nha3D)
            }
            Spacer(Modifier.height(10.dp))
            NutLon("Mở ngăn ứng dụng", p.the2, p.chu) { ctx.startActivity(Intent(ctx, AppDrawerActivity::class.java)) }
            Spacer(Modifier.height(10.dp))
            NutLon("Đặt AutoDrive làm màn hình chính (đổi lại được)", p.xanh, p.trenXanh) {
                Toast.makeText(ctx, "Chọn AutoDrive làm Home. Đổi lại ICAR cũng ở đây.", Toast.LENGTH_LONG).show()
                try { ctx.startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) } catch (e: Exception) { ctx.startActivity(Intent(Settings.ACTION_SETTINGS)) }
            }
            Spacer(Modifier.height(16.dp))

            Nhan("App dẫn đường ngoài (mở từ bảng nhập điểm đến)")
            if (dsDan.isEmpty()) Text("Chưa cài Vietmap hoặc Google Maps", color = p.chuMo, fontSize = 15.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (a in dsDan) ChonNho(a.ten, appDan == a.goi) { appDan = a.goi; Prefs.datAppDanDuong(ctx, a.goi) }
            }
            Spacer(Modifier.height(16.dp))

            Nhan("Khi mở app dẫn đường ngoài")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ChonNho("Toàn màn hình", !chiaDoi) { chiaDoi = false; Prefs.datDanDuongChiaDoi(ctx, false) }
                ChonNho("Nửa màn, nửa kia là YouTube", chiaDoi) { chiaDoi = true; Prefs.datDanDuongChiaDoi(ctx, true) }
            }
            Spacer(Modifier.height(10.dp))
            NutLon(if (splitBat) "Quyền chia nửa màn hình: ĐÃ CẤP" else "Cấp quyền chia nửa màn hình (cần cho lựa chọn thứ hai)", p.the2, p.chu) {
                SplitService.moCaiDat(ctx)
                Toast.makeText(ctx, "Tìm 'AutoDrive' trong Trợ năng và bật lên", Toast.LENGTH_LONG).show()
            }
            Spacer(Modifier.height(16.dp))

            Nhan("Dọn dẹp")
            NutLon(if (tuDon) "Tự dọn khi RAM gần hết: BẬT" else "Tự dọn khi RAM gần hết: TẮT", p.the2, p.chu) { tuDon = !tuDon; Prefs.datTuDonRam(ctx, tuDon) }
            Spacer(Modifier.height(10.dp))
            NutLon("Dọn app (tick chọn để gỡ)", p.xanh, p.trenXanh) { ctx.startActivity(Intent(ctx, CleanupActivity::class.java)) }
            Spacer(Modifier.height(10.dp))
            NutLon("Dọn RAM ngay", p.the2, p.chu) {
                Toast.makeText(ctx, "Đang dọn…", Toast.LENGTH_SHORT).show()
                Thread {
                    val m = CarApps.donRam(ctx)
                    (ctx as? ComponentActivity)?.runOnUiThread { Toast.makeText(ctx, "Đã dọn · +${m}MB · còn ${CarApps.ramTrongMb(ctx)}MB", Toast.LENGTH_LONG).show() }
                }.start()
            }
            Spacer(Modifier.height(16.dp))

            Nhan("Quyền")
            NutLon("Cấp quyền vị trí (bản đồ, tốc độ, thời tiết)", p.the2, p.chu) {
                xinViTri.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
            }
            Spacer(Modifier.height(10.dp))
            NutLon(if (nhacQuyen) "Hiện tên bài nhạc: ĐÃ CẤP" else "Cấp quyền hiện tên bài nhạc", p.the2, p.chu) {
                try { ctx.startActivity(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")) }
                catch (e: Exception) { Toast.makeText(ctx, "Màn này ẩn mục đó, cần cấp bằng ADB", Toast.LENGTH_LONG).show() }
            }
            Spacer(Modifier.height(20.dp))
            Text("Máy báo CAN không xác định nên không đọc được áp suất lốp, A/C, điện áp. Tốc độ hiển thị lấy từ GPS.",
                color = p.chuMo, fontSize = 13.sp)
        }
    }
}

@Composable
private fun Nhan(s: String) {
    val p = LocalPalette.current
    Text(s, color = p.chuMo, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
}

@Composable
private fun NutLon(s: String, mau: Color, chuMau: Color, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(mau).clickable { onClick() }.padding(vertical = 14.dp, horizontal = 18.dp)) {
        Text(s, color = chuMau, fontSize = 17.sp)
    }
}

@Composable
private fun ChonNho(s: String, chon: Boolean, onClick: () -> Unit) {
    val p = LocalPalette.current
    Box(Modifier.clip(RoundedCornerShape(12.dp)).background(if (chon) p.xanh else p.the2).clickable { onClick() }.padding(horizontal = 18.dp, vertical = 12.dp)) {
        Text(s, color = if (chon) p.trenXanh else p.chu, fontSize = 15.sp)
    }
}
