package vn.dat.cardash.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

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
)

val DEM = Palette(
    nen = Color(0xFF0B0F17),
    the = Color(0xFF131A26),
    the2 = Color(0xFF1B2434),
    vien = Color(0x17FFFFFF),
    chu = Color(0xFFF3F6FC),
    chuMo = Color(0xFF8E9CB5),
    xanh = Color(0xFF38BDF8),
    doo = Color(0xFFFF2B4A),
    xanhLa = Color(0xFF22C55E),
    vang = Color(0xFFF59E0B),
    toi = true,
)

val NGAY = Palette(
    nen = Color(0xFFE6ECF5),
    the = Color(0xFFFFFFFF),
    the2 = Color(0xFFF1F5FB),
    vien = Color(0x14000000),
    chu = Color(0xFF0F172A),
    chuMo = Color(0xFF475569),
    xanh = Color(0xFF0284C7),
    doo = Color(0xFFE11B1B),
    xanhLa = Color(0xFF16A34A),
    vang = Color(0xFFD97706),
    toi = false,
)

val LocalPalette = staticCompositionLocalOf { DEM }

@Composable
fun CarTheme(toi: Boolean, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalPalette provides if (toi) DEM else NGAY, content = content)
}
