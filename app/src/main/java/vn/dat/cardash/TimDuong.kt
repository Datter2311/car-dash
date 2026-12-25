package vn.dat.cardash

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import vn.dat.cardash.ui.BeVietnam
import vn.dat.cardash.ui.HinhVe
import vn.dat.cardash.ui.LocalPalette

/** Bảng nhập điểm đến: mở to để gõ, chọn xong là đóng, chỉ đường tiếp trong ô bản đồ. */
@Composable
fun BangTimDuong(modifier: Modifier, dong: () -> Unit, chon: (Noi) -> Unit, moAppNgoai: () -> Unit) {
    val ctx = LocalContext.current
    val p = LocalPalette.current
    var chu by remember { mutableStateOf("") }
    var kq by remember { mutableStateOf<List<Noi>>(emptyList()) }
    var bao by remember { mutableStateOf("") }
    val ganDay = remember { Prefs.noiGanDay(ctx) }
    val appNgoai = remember { CarApps.goiBanDo(ctx)?.let { CarApps.ten(ctx, it) } }
    val o = remember { FocusRequester() }
    val phim = LocalSoftwareKeyboardController.current
    val fm = LocalFocusManager.current
    LaunchedEffect(Unit) { delay(150); o.requestFocus(); phim?.show() }
    DisposableEffect(Unit) { onDispose { phim?.hide(); fm.clearFocus() } }

    LaunchedEffect(chu) {
        val q = chu.trim()
        if (q.length < 3) { kq = emptyList(); bao = ""; return@LaunchedEffect }
        delay(600)      // chờ ngưng gõ rồi mới hỏi, đỡ tốn mạng
        bao = "Đang tìm"
        val r = withContext(Dispatchers.IO) { ChiDuong.tim(q) }
        kq = r ?: emptyList()
        bao = when { r == null -> "Không tìm được, kiểm tra mạng"; r.isEmpty() -> "Không thấy địa điểm này, thử gõ tên đường và quận"; else -> "" }
    }

    Box(modifier.clip(RoundedCornerShape(28.dp)).background(p.the).pointerInput(Unit) { detectTapGestures { } }) {   // chặn chạm lọt xuống bản đồ; không dùng clickable vì nó khóa luôn con trỏ của ô chữ
        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f).height(60.dp).clip(RoundedCornerShape(20.dp)).background(p.the2).padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(HinhVe.timKiem, null, tint = p.chuMo, modifier = Modifier.size(24.dp))
                    Box(Modifier.weight(1f).padding(start = 12.dp), contentAlignment = Alignment.CenterStart) {
                        if (chu.isEmpty()) Text("Nhập nơi cần tới", color = p.chuMo, fontSize = 20.sp)
                        BasicTextField(
                            chu, { chu = it }, Modifier.fillMaxWidth().focusRequester(o), singleLine = true,
                            textStyle = TextStyle(color = p.chu, fontSize = 20.sp, fontFamily = BeVietnam), cursorBrush = SolidColor(p.xanh),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { phim?.hide() }),
                        )
                    }
                    if (chu.isNotEmpty()) O(HinhVe.dong, "Xóa chữ") { chu = "" }
                }
                for ((ma, ten, hinh) in listOf(Triple("nha", "Nhà", HinhVe.nha), Triple("cong_ty", "Công ty", HinhVe.congTy)))
                    Prefs.noi(ctx, ma)?.let { (a, b) -> The(hinh, ten) { chon(Noi(ten, "", a, b)) } }
                if (appNgoai != null) The(HinhVe.danDuong, "Mở $appNgoai", moAppNgoai)
                O(HinhVe.dong, "Đóng", dong)
            }
            if (bao.isNotBlank()) Text(bao, color = p.chuMo, fontSize = 17.sp)
            val ds = if (chu.trim().length < 3) ganDay else kq
            if (chu.trim().length < 3 && ds.isNotEmpty()) Text("Gần đây", color = p.chuMo, fontSize = 16.sp)
            LazyVerticalGrid(GridCells.Fixed(2), Modifier.fillMaxWidth().fillMaxHeight(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(ds) { n ->
                    Column(Modifier.clip(RoundedCornerShape(18.dp)).background(p.mo).clickable { chon(n) }.fillMaxWidth().height(70.dp).padding(horizontal = 18.dp), verticalArrangement = Arrangement.Center) {
                        Text(n.ten, color = p.chu, fontSize = 18.sp, lineHeight = 25.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (n.phu.isNotBlank()) Text(n.phu, color = p.chuMo, fontSize = 14.sp, lineHeight = 20.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun O(hinh: ImageVector, nhan: String, bam: () -> Unit) {
    val p = LocalPalette.current
    Box(Modifier.size(56.dp).clip(RoundedCornerShape(18.dp)).clickable { bam() }, contentAlignment = Alignment.Center) {
        Icon(hinh, nhan, tint = p.chu, modifier = Modifier.size(24.dp))
    }
}

@Composable
private fun The(hinh: ImageVector, chu: String, bam: () -> Unit) {
    val p = LocalPalette.current
    Row(Modifier.height(60.dp).clip(RoundedCornerShape(20.dp)).background(p.mo).clickable { bam() }.padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(hinh, null, tint = p.chu, modifier = Modifier.size(22.dp))
        Text(chu, color = p.chu, fontSize = 17.sp, maxLines = 1, modifier = Modifier.padding(start = 10.dp))
    }
}
