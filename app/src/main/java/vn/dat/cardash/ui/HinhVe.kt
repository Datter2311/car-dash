package vn.dat.cardash.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Bộ biểu tượng nét mảnh của AutoDrive (lưới 24×24), tô màu bằng tint của Icon. */
object HinhVe {
    private fun net(ten: String, d: String, day: Float = 1.8f, dac: Boolean = false): ImageVector {
        val b = ImageVector.Builder(ten, 24.dp, 24.dp, 24f, 24f)
        b.addPath(
            pathData = addPathNodes(d),
            fill = if (dac) SolidColor(Color.White) else null,
            stroke = SolidColor(Color.White),
            strokeLineWidth = day,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        )
        return b.build()
    }

    val ungDung = net("ung_dung", "M4 4h6v6h-6zM14 4h6v6h-6zM4 14h6v6h-6zM14 14h6v6h-6z")
    val caiDat = net("cai_dat", "M4 7h9M19 7h1M4 17h1M11 17h9M13.5 7a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0 -5 0M5.500 17a2.500 2.500 0 1 0 5 0a2.500 2.500 0 1 0 -5 0")
    val tiaSet = net("tia_set", "M13 3L5 13.500h6L10 21l8 -10.500h-6z")
    val cong = net("cong", "M12 5v14M5 12h14")
    val danDuong = net("dan_duong", "M20 4L4 11l7 2l2 7z")
    val phongTo = net("phong_to", "M4 9V4h5M15 4h5v5M20 15v5h-5M9 20H4v-5")
    val thuNho = net("thu_nho", "M9 4v5H4M20 9h-5V4M15 20v-5h5M4 15h5v5")
    val viTri = net("vi_tri", "M6 12a6 6 0 1 0 12 0a6 6 0 1 0 -12 0M12 2v4M12 18v4M2 12h4M18 12h4")
    val nha = net("nha", "M4 11l8 -7l8 7M6 9.500V20h12V9.500M10 20v-6h4v6")
    val congTy = net("cong_ty", "M4 8h16v11H4zM9 8V5h6v3M4 13h16")
    val taiNghe = net("tai_nghe", "M4 15v-3a8 8 0 0 1 16 0v3M3 14h4v6h-4zM17 14h4v6h-4z")
    val danhSach = net("danh_sach", "M4 6h16M4 12h10M4 18h10M17 12.500v6l4 -3z")
    val videoRong = net("video_rong", "M3 5h18v14H3zM9 5v14M13 12h5M16 10l2 2l-2 2")
    val videoVua = net("video_vua", "M3 5h18v14H3zM14 5v14M11 12H6M8 10l-2 2l2 2")
    val doiCho = net("doi_cho", "M8 4L4 8l4 4M4 8h16M16 12l4 4l-4 4M20 16H4")
    val taiKhoan = net("tai_khoan", "M8 8a4 4 0 1 0 8 0a4 4 0 1 0 -8 0M4 20.500a8 7 0 0 1 16 0")
    val loa = net("loa", "M4 9v6h4l5 4V5L8 9zM16.500 9a4 4 0 0 1 0 6M19 6.500a8 8 0 0 1 0 11")
    val loaTat = net("loa_tat", "M4 9v6h4l5 4V5L8 9zM17 10l4 4M21 10l-4 4")

    fun re(h: vn.dat.cardash.Huong): ImageVector = when (h) {
        vn.dat.cardash.Huong.THANG -> thang
        vn.dat.cardash.Huong.TRAI -> trai
        vn.dat.cardash.Huong.PHAI -> phai
        vn.dat.cardash.Huong.CHECH_TRAI -> chechTrai
        vn.dat.cardash.Huong.CHECH_PHAI -> chechPhai
        vn.dat.cardash.Huong.QUAY_DAU -> quayDau
        vn.dat.cardash.Huong.VONG_XUYEN -> vongXuyen
        vn.dat.cardash.Huong.TOI_NOI -> dich
    }
    private val thang = net("thang", "M12 20V4M6 10l6 -6l6 6", 2.6f)
    private val phai = net("phai", "M6 20v-7a4 4 0 0 1 4 -4h9M14 4l5 5l-5 5", 2.6f)
    private val trai = net("trai", "M18 20v-7a4 4 0 0 0 -4 -4H5M10 4l-5 5l5 5", 2.6f)
    private val chechPhai = net("chech_phai", "M8 20v-7l9 -8M10 5h7v7", 2.6f)
    private val chechTrai = net("chech_trai", "M16 20v-7l-9 -8M14 5H7v7", 2.6f)
    private val quayDau = net("quay_dau", "M17 20V9a5 5 0 0 0 -10 0v9M3 14l4 4l4 -4", 2.6f)
    private val vongXuyen = net("vong_xuyen", "M11 21v-5M6.500 11.500a4.500 4.500 0 1 0 9 0a4.500 4.500 0 1 0 -9 0M14.500 8l5 -5M15 3h4.500v4.500", 2.2f)
    private val dich = net("dich", "M12 21c-4 -4.500 -7 -8 -7 -11.500a7 7 0 0 1 14 0c0 3.500 -3 7 -7 11.500zM9.500 9.500a2.500 2.500 0 1 0 5 0a2.500 2.500 0 1 0 -5 0", 2.2f)
    val timKiem = net("tim_kiem", "M4 11a7 7 0 1 0 14 0a7 7 0 1 0 -14 0M16 16l4.500 4.500")
    val dong = net("dong", "M6 6l12 12M18 6L6 18")
    val quayLai = net("quay_lai", "M15 5l-7 7l7 7")
    val truoc = net("truoc", "M6 5v14M19 5v14L9 12z", dac = true)
    val sau = net("sau", "M18 5v14M5 5v14l10 -7z", dac = true)
    val phat = net("phat", "M8 5l11 7l-11 7z", dac = true)
    val dung = net("dung", "M8 6v12M16 6v12", day = 4f)
    val xe = net("xe", "M12 2.500L20.500 20.500L12 16L3.500 20.500Z", dac = true)

    private const val MAY = "M7 17h10a4 4 0 0 0 0.500 -8A6 6 0 0 0 6 10a3.500 3.500 0 0 0 1 7z"
    private val nang = net("nang", "M7.500 12a4.500 4.500 0 1 0 9 0a4.500 4.500 0 1 0 -9 0M12 2v2.500M12 19.500V22M2 12h2.500M19.500 12H22M5 5l1.700 1.700M17.300 17.300L19 19M5 19l1.700 -1.700M17.300 6.700L19 5")
    private val trang = net("trang", "M20 14.500A8.500 8.500 0 1 1 9.500 4a7 7 0 0 0 10.500 10.500z")
    private val may = net("may", MAY)
    private val mua = net("mua", "M7 14h10a4 4 0 0 0 0.500 -8A6 6 0 0 0 6 7a3.500 3.500 0 0 0 1 7zM8 17.500l-1 3M12.500 17.500l-1 3M17 17.500l-1 3")
    private val dongSet = net("dong_set", "M7 13h10a4 4 0 0 0 0.500 -8A6 6 0 0 0 6 6a3.500 3.500 0 0 0 1 7zM12.500 14.500l-2.500 4h3.500l-2 3.500")

    fun thoiTiet(ma: Int, ngay: Boolean): ImageVector = when (ma) {
        0, 1 -> if (ngay) nang else trang
        in 51..67, in 80..82 -> mua
        in 95..99 -> dongSet
        else -> may
    }
}
