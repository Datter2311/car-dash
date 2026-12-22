package vn.dat.cardash

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextClock
import android.widget.TextView
import android.widget.Toast
import vn.dat.cardash.GiaoDien.dp

/**
 * Màn hình chính Car Dash (toàn màn hình, KHÔNG thay launcher ICAR).
 * Thanh mỏng giờ/ngày/âm lịch/thời tiết + nút dọn RAM; hai ô lớn Bản đồ & YouTube;
 * nút chia đôi màn hình; hàng dưới một dòng: đang phát + app hay dùng.
 */
class DashboardActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var amLich: TextView
    private lateinit var thoiTiet: TextView
    private lateinit var ramNut: TextView
    private lateinit var nhacTen: TextView
    private lateinit var nutPhat: TextView
    private lateinit var hangApp: LinearLayout

    private val nhip = object : Runnable {
        override fun run() {
            capNhatNhac()
            ramNut.text = ramChu()
            handler.postDelayed(this, 4000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val goc = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xFF0B1220.toInt(), 0xFF111C30.toInt(), 0xFF0B1220.toInt()),
            )
            setPadding(dp(ctx(), 18), dp(ctx(), 14), dp(ctx(), 18), dp(ctx(), 16))
        }
        goc.addView(thanhTren())
        goc.addView(vungLon(), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply { topMargin = dp(ctx(), 12) })
        goc.addView(nutChiaDoi(), lpTop(12))
        goc.addView(hangDuoi(), lpTop(12))
        setContentView(goc)
    }

    override fun onResume() {
        super.onResume()
        capNhatThoiTiet()
        dungApp()
        handler.post(nhip)
        if (DashPrefs.tuDonRam(this)) Thread { Boost.don(this) }.start()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && DashPrefs.anThanhTrangThai(this)) {
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                )
        }
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(nhip)
    }

    // Khi làm launcher: nút Back không thoát màn hình chính
    override fun onBackPressed() {
        // ở yên màn chính
    }

    private fun ctx() = this
    private fun lpTop(top: Int) = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(ctx(), top) }
    private fun boGoc(mau: Int, r: Int) = GradientDrawable().apply { setColor(mau); cornerRadius = dp(ctx(), r).toFloat() }
    private fun ramChu() = "Dọn RAM · %.1fGB".format(Boost.ramTrong(this) / 1024f)

    // ---- Thanh mỏng trên ----
    private fun thanhTren(): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = boGoc(0xE60F172A.toInt(), 16)
            setPadding(dp(ctx(), 18), dp(ctx(), 10), dp(ctx(), 14), dp(ctx(), 10))
        }
        row.addView(TextClock(this).apply {
            format12Hour = "HH:mm"; format24Hour = "HH:mm"
            textSize = 30f; setTextColor(GiaoDien.CHU)
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
        })
        row.addView(vach())
        val ngayCot = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        ngayCot.addView(TextClock(this).apply {
            format12Hour = "EEEE, dd/MM/yyyy"; format24Hour = "EEEE, dd/MM/yyyy"
            textSize = 15f; setTextColor(0xFFE2E8F0.toInt())
        })
        amLich = GiaoDien.chu(this, AmLich.chuoiHomNay(), 14f, 0xFFFBBF24.toInt())
        ngayCot.addView(amLich)
        row.addView(ngayCot)
        row.addView(vach())
        thoiTiet = GiaoDien.chu(this, "🌤 Thời tiết…", 16f, 0xFFE2E8F0.toInt())
        row.addView(thoiTiet)

        // đẩy phần còn lại về phải
        row.addView(View(this), LinearLayout.LayoutParams(0, dp(ctx(), 1), 1f))

        ramNut = GiaoDien.chu(this, ramChu(), 15f, Color.WHITE, dam = true).apply {
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(GiaoDien.XANH, 0xFF0F766E.toInt())).apply { cornerRadius = dp(ctx(), 12).toFloat() }
            setPadding(dp(ctx(), 16), dp(ctx(), 10), dp(ctx(), 16), dp(ctx(), 10))
            setOnClickListener { donRam() }
        }
        row.addView(ramNut)
        row.addView(ImageView(this).apply {
            setImageResource(R.drawable.ic_apps)
            setPadding(dp(ctx(), 9), dp(ctx(), 9), dp(ctx(), 9), dp(ctx(), 9))
            setOnClickListener { startActivity(Intent(ctx(), AppDrawerActivity::class.java)) }
        }, LinearLayout.LayoutParams(dp(this, 44), dp(this, 44)).apply { leftMargin = dp(ctx(), 10) })
        row.addView(ImageView(this).apply {
            setImageResource(R.drawable.ic_gear)
            setPadding(dp(ctx(), 8), dp(ctx(), 8), dp(ctx(), 8), dp(ctx(), 8))
            setOnClickListener { startActivity(Intent(ctx(), MainActivity::class.java)) }
        }, LinearLayout.LayoutParams(dp(this, 44), dp(this, 44)).apply { leftMargin = dp(ctx(), 4) })
        return row
    }

    private fun vach(): View = View(this).apply {
        setBackgroundColor(0x24FFFFFF)
        layoutParams = LinearLayout.LayoutParams(dp(ctx(), 1), dp(ctx(), 32)).apply {
            leftMargin = dp(ctx(), 16); rightMargin = dp(ctx(), 16)
        }
    }

    // ---- Hai ô lớn ----
    private fun vungLon(): View {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(oLon("Bản đồ", "Dẫn đường · Vietmap / Maps", R.drawable.ic_map, 0xFF1E4FD6.toInt(), 0xFF13329C.toInt()) { moBanDo() },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply { rightMargin = dp(ctx(), 6) })
        row.addView(oLon("YouTube", "Giải trí · video, nhạc", R.drawable.ic_youtube, 0xFFE11B1B.toInt(), 0xFF9B0F0F.toInt()) { moYouTube() },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply { leftMargin = dp(ctx(), 6) })
        return row
    }

    private fun oLon(ten: String, phu: String, icon: Int, c1: Int, c2: Int, onClick: () -> Unit): View {
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(c1, c2)).apply { cornerRadius = dp(ctx(), 20).toFloat() }
            isClickable = true; isFocusable = true
            setOnClickListener { onClick() }
        }
        col.addView(ImageView(this).apply { setImageResource(icon) }, LinearLayout.LayoutParams(dp(this, 76), dp(this, 76)))
        col.addView(GiaoDien.chu(this, ten, 28f, Color.WHITE, dam = true).apply { setPadding(0, dp(ctx(), 10), 0, 0) })
        col.addView(GiaoDien.chu(this, phu, 15f, 0xFFDDE6FF.toInt()).apply { setPadding(0, dp(ctx(), 4), 0, 0) })
        return col
    }

    // ---- Nút chia đôi ----
    private fun nutChiaDoi(): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
        background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(0xFF2563EB.toInt(), 0xFF1D4ED8.toInt())).apply { cornerRadius = dp(ctx(), 14).toFloat() }
        minimumHeight = dp(ctx(), 52)
        isClickable = true
        setOnClickListener { chiaDoi() }
        addView(ImageView(ctx()).apply { setImageResource(R.drawable.ic_split) }, LinearLayout.LayoutParams(dp(ctx(), 22), dp(ctx(), 22)).apply { rightMargin = dp(ctx(), 10); gravity = Gravity.CENTER_VERTICAL })
        addView(GiaoDien.chu(ctx(), "Chia đôi màn hình · Bản đồ + YouTube", 18f, Color.WHITE, dam = true))
    }

    // ---- Hàng dưới ----
    private fun hangDuoi(): View {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(oDangPhat(), LinearLayout.LayoutParams(0, dp(this, 64), 1f).apply { rightMargin = dp(ctx(), 6) })
        row.addView(oApp(), LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(this, 64)).apply { leftMargin = dp(ctx(), 6) })
        return row
    }

    private fun oDangPhat(): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = boGoc(0xE60F172A.toInt(), 16)
            setPadding(dp(ctx(), 14), 0, dp(ctx(), 12), 0)
        }
        row.addView(ImageView(this).apply { setImageResource(R.drawable.ic_music) },
            LinearLayout.LayoutParams(dp(this, 30), dp(this, 30)).apply { rightMargin = dp(ctx(), 10) })
        nhacTen = GiaoDien.chu(this, "Chưa phát nhạc", 16f).apply { isSingleLine = true }
        row.addView(nhacTen, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(nutTron("⏮", 0xFF1E293B.toInt()) { guiNhac(MusicActionReceiver.TRUOC) }, nutLp(40))
        nutPhat = nutTron("⏸", GiaoDien.XANH) { guiNhac(MusicActionReceiver.PHAT) }
        row.addView(nutPhat, nutLp(46))
        row.addView(nutTron("⏭", 0xFF1E293B.toInt()) { guiNhac(MusicActionReceiver.SAU) }, nutLp(40))
        return row
    }

    private fun nutTron(s: String, mau: Int, onClick: () -> Unit): TextView = TextView(this).apply {
        text = s; textSize = 16f; setTextColor(Color.WHITE); gravity = Gravity.CENTER
        background = boGoc(mau, 50)
        setOnClickListener { onClick() }
    }

    private fun nutLp(sz: Int) = LinearLayout.LayoutParams(dp(this, sz), dp(this, sz)).apply { leftMargin = dp(ctx(), 8) }

    private fun oApp(): View {
        hangApp = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = boGoc(0xE60F172A.toInt(), 16)
            setPadding(dp(ctx(), 14), 0, dp(ctx(), 10), 0)
        }
        return hangApp
    }

    private fun dungApp() {
        hangApp.removeAllViews()
        val ds = DashPrefs.appDuoi(this)
        for (goi in ds) {
            val o = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                setOnClickListener { UngDung.moIntent(ctx(), goi)?.let { startActivity(it) } }
            }
            o.addView(ImageView(this).apply { UngDung.icon(ctx(), goi, 76)?.let { setImageBitmap(it) } },
                LinearLayout.LayoutParams(dp(this, 38), dp(this, 38)).apply { rightMargin = dp(ctx(), 8) })
            o.addView(GiaoDien.chu(this, UngDung.ten(this, goi), 15f, 0xFFE2E8F0.toInt()))
            hangApp.addView(o, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { rightMargin = dp(ctx(), 18) })
        }
        hangApp.addView(ImageView(this).apply {
            setImageResource(R.drawable.ic_more)
            setOnClickListener { startActivity(Intent(ctx(), DashAppsConfigActivity::class.java)) }
        }, LinearLayout.LayoutParams(dp(this, 24), dp(this, 36)))
    }

    // ---- Mở app ----
    private fun timGoi(vararg tuKhoa: String): String? {
        val ds = UngDung.coTheMo(this)
        for (tk in tuKhoa) ds.firstOrNull { it.goi.equals(tk, true) }?.let { return it.goi }
        for (tk in tuKhoa) ds.firstOrNull { it.goi.contains(tk, true) || it.ten.contains(tk, true) }?.let { return it.goi }
        return null
    }

    private fun intentBanDo(): Intent? = timGoi("vietmap", "com.google.android.apps.maps", "maps")?.let { UngDung.moIntent(this, it) }
    private fun intentYouTube(): Intent? = timGoi("com.google.android.youtube", "youtube")?.let { UngDung.moIntent(this, it) }

    private fun moBanDo() {
        intentBanDo()?.let { startActivity(it) } ?: Toast.makeText(this, "Chưa cài app bản đồ", Toast.LENGTH_SHORT).show()
    }

    private fun moYouTube() {
        intentYouTube()?.let { startActivity(it) } ?: Toast.makeText(this, "Chưa cài YouTube", Toast.LENGTH_SHORT).show()
    }

    private fun chiaDoi() {
        val map = intentBanDo()
        val yt = intentYouTube()
        if (map == null || yt == null) {
            Toast.makeText(this, "Cần cài cả Bản đồ và YouTube", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            startActivity(map)
            yt.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
            handler.postDelayed({ try { startActivity(yt) } catch (_: Exception) {} }, 700)
            Toast.makeText(this, "Nếu máy không tự chia đôi: bấm nút vuông (recent) rồi chọn chia đôi", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Màn hình này chưa hỗ trợ tự chia đôi", Toast.LENGTH_SHORT).show()
        }
    }

    // ---- Nhạc / RAM / thời tiết ----
    private fun guiNhac(hanhDong: String) {
        sendBroadcast(Intent(this, MusicActionReceiver::class.java).setAction(hanhDong))
        handler.postDelayed({ capNhatNhac() }, 500)
    }

    private fun capNhatNhac() {
        if (NhacState.coQuyen(this)) NhacState.phien(this)?.let { NhacState.docTu(this, it) }
        nhacTen.text = if (NhacState.ten.isNotBlank()) {
            val app = if (NhacState.goi.isNotBlank()) UngDung.ten(this, NhacState.goi) else ""
            listOf(NhacState.ten, NhacState.nghiSi, app).filter { it.isNotBlank() }.joinToString(" — ")
        } else if (NhacState.coQuyen(this)) "Chưa phát nhạc" else "Chạm để mở app nhạc (bật quyền ở Cài đặt)"
        nutPhat.text = if (NhacState.dangPhat) "⏸" else "▶"
    }

    private fun capNhatThoiTiet() {
        amLich.text = AmLich.chuoiHomNay()
        val tt = ThoiTiet.doc(this)
        thoiTiet.text = if (tt == null) "🌤 Thời tiết… (bật ở Cài đặt)"
        else "${ThoiTiet.bieuTuong(tt.ma, tt.laNgay)} ${tt.nhietDo}° · ${ThoiTiet.moTa(tt.ma)} · ${tt.thap}°–${tt.cao}°"
        if (tt == null || System.currentTimeMillis() - tt.luc > 30 * 60_000L) { HenGio.datLich(this); HenGio.taiNgay(this) }
    }

    private fun donRam() {
        Toast.makeText(this, "Đang dọn…", Toast.LENGTH_SHORT).show()
        Thread {
            val them = Boost.don(this)
            runOnUiThread { Toast.makeText(this, "Đã dọn · +${them}MB · còn ${Boost.ramTrong(this)}MB", Toast.LENGTH_LONG).show() }
        }.start()
    }
}
