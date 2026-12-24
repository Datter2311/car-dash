package vn.dat.cardash.ui

import android.app.Activity
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import vn.dat.cardash.R

/** Bảng màu theo spec AutoDrive OS — ban ngày / ban đêm. */
data class Palette(
    val nen: Color,
    val the: Color,
    val the2: Color,
    val vien: Color,
    val chu: Color,
    val chuMo: Color,
    val xanh: Color,
    val doo: Color,
    val xanhLa: Color,
    val vang: Color,
    val toi: Boolean,
    // Kính: không làm mờ nền (Android 10 không hỗ trợ), chỉ dùng lớp trong + viền sáng
    val kinhTren: Color,
    val kinhDuoi: Color,
    val vienSang: Color,
    val vienKinh: Color,
    val mo: Color,        // nền nút phụ
    val dao: Color,       // chữ trên nền màu chữ (nút phát)
    val trenXanh: Color,  // chữ trên nền xanh
)

val DEM = Palette(
    nen = Color(0xFF0D1528),
    the = Color(0xFF16213A),
    the2 = Color(0xFF25324F),
    vien = Color(0x17FFFFFF),
    chu = Color(0xFFF4F7FD),
    chuMo = Color(0xFFB3BFD4),
    xanh = Color(0xFF4CC2FF),
    doo = Color(0xFFFF2B4A),
    xanhLa = Color(0xFF22C55E),
    vang = Color(0xFFF59E0B),
    toi = true,
    kinhTren = Color(0xEB425480),
    kinhDuoi = Color(0xEB1A243C),
    vienSang = Color(0x59FFFFFF),
    vienKinh = Color(0x26FFFFFF),
    mo = Color(0x1FFFFFFF),
    dao = Color(0xFF0D1528),
    trenXanh = Color(0xFF04213A),
)

val NGAY = Palette(
    nen = Color(0xFFDCE5F1),
    the = Color(0xFFFFFFFF),
    the2 = Color(0xFFF1F5FB),
    vien = Color(0x14000000),
    chu = Color(0xFF101B30),
    chuMo = Color(0xFF4B5A73),
    xanh = Color(0xFF0066CC),
    doo = Color(0xFFE11B1B),
    xanhLa = Color(0xFF15803D),
    vang = Color(0xFFB45309),
    toi = false,
    kinhTren = Color(0xF7FFFFFF),
    kinhDuoi = Color(0xF0EEF3FB),
    vienSang = Color(0xFFFFFFFF),
    vienKinh = Color(0x24101B30),
    mo = Color(0x14101B30),
    dao = Color(0xFFFFFFFF),
    trenXanh = Color(0xFFFFFFFF),
)

val LocalPalette = staticCompositionLocalOf { DEM }

@Composable
fun CarTheme(toi: Boolean, content: @Composable () -> Unit) {
    val w = (LocalContext.current as? Activity)?.window
    SideEffect {
        w?.statusBarColor = (if (toi) DEM else NGAY).nen.toArgb()
        @Suppress("DEPRECATION")
        w?.decorView?.systemUiVisibility = if (toi) 0 else View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
    }
    CompositionLocalProvider(
        LocalPalette provides if (toi) DEM else NGAY,
        LocalTextStyle provides TextStyle(fontFamily = BeVietnam),
        content = content,
    )
}

val BeVietnam = FontFamily(
    Font(R.font.bvp_regular, FontWeight.Normal),
    Font(R.font.bvp_medium, FontWeight.Medium),
    Font(R.font.bvp_semibold, FontWeight.SemiBold),
)

/** Mặt kính: chuyển sắc trong + viền sáng ở mép trên. Rất nhẹ, vẽ một lần. */
fun Modifier.kinh(p: Palette, bo: Dp): Modifier {
    val hinh = RoundedCornerShape(bo)
    return this
        .clip(hinh)
        .background(Brush.linearGradient(listOf(p.kinhTren, p.kinhDuoi)))
        .border(1.dp, Brush.verticalGradient(listOf(p.vienSang, p.vienKinh)), hinh)
}
