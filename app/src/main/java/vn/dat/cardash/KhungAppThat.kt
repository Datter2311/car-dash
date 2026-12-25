package vn.dat.cardash

import android.graphics.Rect
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import vn.dat.cardash.ui.LocalPalette
import vn.dat.cardash.ui.kinh

/** Màn chính bằng app thật: app bản đồ một dải dọc, app YouTube phần rộng. Về Home là hai cửa sổ hiện lại đúng chỗ. */
@Composable
fun KhungAppThat(c: Float, rong: Boolean, banDoPhai: Boolean, dangMo: Boolean, lan: Int, bamHome: Int) {
    val ctx = LocalContext.current
    val view = LocalView.current
    val tyLe = LocalDensity.current.density
    val bd = remember(lan) { CarApps.goiBanDo(ctx) }
    val yt = remember(lan) { CarApps.goiYouTube(ctx) }
    val bdRong = if (rong) 380f else 580f
    val ytRong = 1160f - bdRong
    val bdX = if (banDoPhai) 96f + ytRong + 12f else 96f
    val ytX = if (banDoPhai) 96f else 96f + bdRong + 12f
    var moLai by remember { mutableStateOf(0) }
    var boCuc by remember { mutableStateOf("") }

    fun khung(x: Float, r: Float): Rect {
        val g = IntArray(2); view.getLocationOnScreen(g)
        return Rect((g[0] + x * tyLe).toInt(), (g[1] + 12 * tyLe).toInt(), (g[0] + (x + r) * tyLe).toInt(), (g[1] + (12 + c) * tyLe).toInt())
    }
    // Đợi một nhịp: nếu anh vừa chạm để mở app khác thì launcher đã tạm dừng và lần mở lại này bị hủy
    LaunchedEffect(dangMo, lan, bamHome, bdRong, banDoPhai, moLai, c) {
        if (!dangMo) return@LaunchedEffect
        val moi = "$bdRong-$banDoPhai"
        val datLai = boCuc.isNotEmpty() && boCuc != moi
        delay(500)
        boCuc = moi
        if (bd != null) CuaSo.mo(ctx, bd, khung(bdX, bdRong), datLai)
        delay(350)
        if (yt != null) CuaSo.mo(ctx, yt, khung(ytX, ytRong), datLai)
    }
    O(bdX, bdRong, c, bd, "Chưa cài app bản đồ") { moLai++ }
    O(ytX, ytRong, c, yt, "Chưa cài app YouTube") { moLai++ }
}

@Composable
private fun O(x: Float, r: Float, c: Float, goi: String?, thieu: String, bam: () -> Unit) {
    val ctx = LocalContext.current
    val p = LocalPalette.current
    Box(Modifier.offset(x.dp, 12.dp).size(r.dp, c.dp).kinh(p, 28.dp).clickable { bam() }, contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val hinh = remember(goi) { goi?.let { CarApps.iconBitmap(ctx, it, 132) } }
            if (hinh != null) Box(Modifier.size(72.dp)) { Image(hinh, null, Modifier.fillMaxSize()) }
            Text(if (goi == null) thieu else "Chạm để mở lại", color = p.chuMo, fontSize = 17.sp, modifier = Modifier.padding(horizontal = 16.dp))
        }
    }
}
