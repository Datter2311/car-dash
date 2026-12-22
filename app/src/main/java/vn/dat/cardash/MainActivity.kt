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

        // Đặt làm màn hình chính (launcher)
        val nutHome = GiaoDien.nut(this, "🏠 Đặt Car Dash làm màn hình chính (đổi lại được)", 0xFF2563EB.toInt()) {
            Toast.makeText(this, "Chọn Car Dash làm Home. Muốn quay lại ICAR: vào đây đổi lại.", Toast.LENGTH_LONG).show()
            val i = try {
                Intent(Settings.ACTION_HOME_SETTINGS)
            } catch (e: Exception) {
                Intent(Settings.ACTION_SETTINGS)
            }
            moAnToan(i)
        }
        cot.addView(nutHome, GiaoDien.lp(this, 16))

        // Dọn RAM ngay + cho camera lùi nhẹ hơn
        val nutBoost = GiaoDien.nut(this, "⚡ Dọn RAM ngay (cho cam lùi nhanh)", GiaoDien.XANH) {
            Toast.makeText(this, "Đang dọn…", Toast.LENGTH_SHORT).show()
            Thread {
                val them = Boost.don(this)
                runOnUiThread {
                    Toast.makeText(this, "Đã dọn · trống thêm ${them}MB · còn ${Boost.ramTrong(this)}MB", Toast.LENGTH_LONG).show()
                    capNhatTrangThai()
                }
            }.start()
        }
        cot.addView(nutBoost, GiaoDien.lp(this, 12))

        val hd = GiaoDien.the(this)
        hd.addView(GiaoDien.chu(this, "Thêm widget ra màn hình chính", 19f, dam = true))
        hd.addView(GiaoDien.chu(this,
            "• Ở màn hình chính, nhấn giữ vào chỗ trống → chọn Widget (Tiện ích).\n" +
                "• Kéo trang tới mục Car Dash, nhấn giữ widget và thả ra màn hình.\n" +
                "• Đồng hồ · Thời tiết · Âm lịch: chạm vùng thời tiết để tải lại.\n" +
                "• Thanh mở nhanh: chạm dấu ⋮ để chọn lại 6 ứng dụng.\n" +
                "• Điều khiển nhạc: dùng được với Spotify, YouTube, Radio… Cấp quyền ở nút 2 để hiện tên bài.\n" +
                "• Dọn RAM: thêm widget ô vuông ra màn hình, chạm là dọn.",
            16f, GiaoDien.CHU_PHU), GiaoDien.lp(this, 8))
        cot.addView(hd, GiaoDien.lp(this, 18))

        // Thông tin nối ADB qua wifi
        val adb = GiaoDien.the(this)
        adb.addView(GiaoDien.chu(this, "Nối máy tính qua wifi (để dọn app rác)", 19f, dam = true))
        adb.addView(GiaoDien.chu(this,
            "Máy tính và màn hình cùng mạng wifi (hoặc hotspot điện thoại), rồi trên máy tính gõ:\n" +
                "adb connect ${Boost.diaChiIp(this)}:5555\n" +
                "Cần bật 'ADB qua mạng' trong Tùy chọn nhà phát triển; nếu không có, cắm cáp USB một lần.",
            16f, GiaoDien.CHU_PHU), GiaoDien.lp(this, 8))
        cot.addView(adb, GiaoDien.lp(this, 14))

        // Tùy chỉnh màn hình chính
        val tc = GiaoDien.the(this)
        tc.addView(GiaoDien.chu(this, "Tùy chỉnh màn hình chính", 19f, dam = true))
        val h3 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        lateinit var nutStatus: android.widget.Button
        lateinit var nutRam: android.widget.Button
        fun nhanStatus() = "Ẩn thanh trạng thái: " + if (DashPrefs.anThanhTrangThai(this)) "BẬT" else "TẮT"
        fun nhanRam() = "Tự dọn RAM khi về màn chính: " + if (DashPrefs.tuDonRam(this)) "BẬT" else "TẮT"
        nutStatus = GiaoDien.nut(this, nhanStatus(), 0xFF334155.toInt()) {
            DashPrefs.datAnThanhTrangThai(this, !DashPrefs.anThanhTrangThai(this)); nutStatus.text = nhanStatus()
        }
        nutRam = GiaoDien.nut(this, nhanRam(), 0xFF334155.toInt()) {
            DashPrefs.datTuDonRam(this, !DashPrefs.tuDonRam(this)); nutRam.text = nhanRam()
        }
        h3.addView(nutStatus, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = dp(this@MainActivity, 12) })
        h3.addView(nutRam, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        tc.addView(h3, GiaoDien.lp(this, 10))
        val h4 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        h4.addView(GiaoDien.nut(this, "Chọn 4 app ở thanh dưới", GiaoDien.XANH_TROI) {
            startActivity(Intent(this, DashAppsConfigActivity::class.java))
        }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = dp(this@MainActivity, 12) })
        h4.addView(GiaoDien.nut(this, "Mở ngăn ứng dụng", 0xFF334155.toInt()) {
            startActivity(Intent(this, AppDrawerActivity::class.java))
        }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        tc.addView(h4, GiaoDien.lp(this, 10))
        cot.addView(tc, GiaoDien.lp(this, 18))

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
            "🌙 ${AmLich.chuoiHomNay()}\n" +
            "⚡ RAM trống: ${Boost.ramTrong(this)}MB"
    }
}
