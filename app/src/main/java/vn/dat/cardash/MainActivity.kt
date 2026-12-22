package vn.dat.cardash

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import vn.dat.cardash.GiaoDien.dp

/** Màn hình cài đặt: cấp quyền, tải thời tiết, hướng dẫn thêm widget, dọn ứng dụng. */
class MainActivity : Activity() {
    private lateinit var trangThai: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val cot = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(this@MainActivity, 28), dp(this@MainActivity, 20), dp(this@MainActivity, 28), dp(this@MainActivity, 28))
        }
        cot.addView(GiaoDien.chu(this, "Car Dash", 30f, dam = true))
        cot.addView(GiaoDien.chu(this, "Widget đồng hồ · thời tiết · âm lịch, thanh mở nhanh và điều khiển nhạc", 16f, GiaoDien.CHU_PHU))

        trangThai = GiaoDien.chu(this, "", 17f)
        val theTT = GiaoDien.the(this).apply { addView(trangThai) }
        cot.addView(theTT, GiaoDien.lp(this, 18))

        val hang1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        fun themNut(hang: LinearLayout, nut: android.view.View) {
            hang.addView(nut, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                rightMargin = dp(this@MainActivity, 12)
            })
        }
        themNut(hang1, GiaoDien.nut(this, "1. Cấp quyền vị trí") {
            requestPermissions(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION), 1)
        })
        themNut(hang1, GiaoDien.nut(this, "2. Cấp quyền hiện tên bài nhạc", GiaoDien.XANH_TROI) { moQuyenNhac() })
        themNut(hang1, GiaoDien.nut(this, "Tải thời tiết ngay", 0xFF334155.toInt()) {
            HenGio.datLich(this); HenGio.taiNgay(this)
            Toast.makeText(this, "Đang tải thời tiết…", Toast.LENGTH_SHORT).show()
            trangThai.postDelayed({ capNhatTrangThai() }, 4000)
        })
        cot.addView(hang1, GiaoDien.lp(this, 16))

        val hang2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        themNut(hang2, GiaoDien.nut(this, "Dọn dẹp: danh sách ứng dụng", 0xFF7C3AED.toInt()) {
            startActivity(Intent(this, AppListActivity::class.java))
        })
        themNut(hang2, GiaoDien.nut(this, "Mở cài đặt ứng dụng Android", 0xFF334155.toInt()) {
            moAnToan(Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS))
        })
        cot.addView(hang2, GiaoDien.lp(this, 12))

        val hd = GiaoDien.the(this)
        hd.addView(GiaoDien.chu(this, "Thêm widget ra màn hình chính", 19f, dam = true))
        hd.addView(GiaoDien.chu(this,
            "• Ở màn hình chính, nhấn giữ vào chỗ trống → chọn Widget (Tiện ích).\n" +
                "• Kéo trang tới mục Car Dash, nhấn giữ widget và thả ra màn hình.\n" +
                "• Đồng hồ · Thời tiết · Âm lịch: chạm vùng thời tiết để tải lại.\n" +
                "• Thanh mở nhanh: chạm dấu ⋮ để chọn lại 6 ứng dụng.\n" +
                "• Điều khiển nhạc: dùng được với Spotify, YouTube, Radio… Cấp quyền ở nút 2 để hiện tên bài.",
            16f, GiaoDien.CHU_PHU), GiaoDien.lp(this, 8))
        cot.addView(hd, GiaoDien.lp(this, 18))

        val phienBan = try { packageManager.getPackageInfo(packageName, 0).versionName } catch (e: Exception) { "" }
        cot.addView(GiaoDien.chu(this, "Phiên bản $phienBan", 13f, GiaoDien.CHU_PHU), GiaoDien.lp(this, 18))

        setContentView(ScrollView(this).apply { setBackgroundColor(GiaoDien.NEN); addView(cot) })
    }

    override fun onResume() {
        super.onResume()
        capNhatTrangThai()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        HenGio.taiNgay(this)
        trangThai.postDelayed({ capNhatTrangThai() }, 4000)
    }

    private fun moQuyenNhac() {
        val ok = moAnToan(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"))
        if (!ok) {
            Toast.makeText(this, "Màn hình này ẩn mục cấp quyền. Cần cấp bằng máy tính (ADB), xem hướng dẫn.", Toast.LENGTH_LONG).show()
        }
    }

    private fun moAnToan(i: Intent): Boolean = try {
        startActivity(i); true
    } catch (e: Exception) {
        false
    }

    private fun capNhatTrangThai() {
        val viTri = checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val nhac = NhacState.coQuyen(this)
        val tt = ThoiTiet.doc(this)
        val ttChu = if (tt == null) "chưa tải được (kiểm tra 4G)" else
            "${ThoiTiet.bieuTuong(tt.ma, tt.laNgay)} ${tt.nhietDo}° ${ThoiTiet.moTa(tt.ma)}, cập nhật ${ThoiTiet.gio(tt.luc)}"
        trangThai.text =
            "${if (viTri) "✅" else "⚠️"} Vị trí: ${if (viTri) "đã cấp" else "chưa cấp (đang dùng TP.HCM)"}\n" +
            "${if (nhac) "✅" else "⚠️"} Tên bài nhạc: ${if (nhac) "đã cấp" else "chưa cấp (nút nhạc vẫn bấm được)"}\n" +
            "🌤 Thời tiết: $ttChu\n" +
            "🌙 ${AmLich.chuoiHomNay()}"
    }
}
