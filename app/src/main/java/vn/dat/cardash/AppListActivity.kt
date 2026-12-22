package vn.dat.cardash

import android.app.Activity
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import vn.dat.cardash.GiaoDien.dp

/**
 * Danh sách ứng dụng có biểu tượng, để dọn dẹp:
 * chạm một dòng để mở trang thông tin ứng dụng (Gỡ cài đặt / Tắt / Buộc dừng).
 * Nút Chia sẻ gửi danh sách tên gói qua Zalo để làm lệnh ADB.
 */
class AppListActivity : Activity() {
    data class Dong(val goi: String, val ten: String, val heThong: Boolean)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pm = packageManager
        val coTheMo = UngDung.coTheMo(this).map { it.goi }.toSet()
        val ds = pm.getInstalledApplications(0)
            .filter { it.packageName in coTheMo }
            .map { Dong(it.packageName, pm.getApplicationLabel(it).toString(), (it.flags and ApplicationInfo.FLAG_SYSTEM) != 0) }
            .sortedWith(compareBy<Dong>({ it.heThong }, { it.ten.lowercase() }))

        val goc = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(GiaoDien.NEN)
            setPadding(dp(this@AppListActivity, 20), dp(this@AppListActivity, 16), dp(this@AppListActivity, 20), dp(this@AppListActivity, 16))
        }
        val hang = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        hang.addView(GiaoDien.chu(this, "${ds.size} ứng dụng · chạm để Gỡ hoặc Tắt", 20f, dam = true),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        hang.addView(GiaoDien.nut(this, "Chia sẻ danh sách", GiaoDien.XANH_TROI) {
            val chu = ds.joinToString("\n") { "${if (it.heThong) "[HT]" else "[CN]"} ${it.ten} | ${it.goi}" }
            val i = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, chu)
            try { startActivity(Intent.createChooser(i, "Gửi danh sách ứng dụng")) } catch (_: Exception) {}
        })
        goc.addView(hang)
        goc.addView(GiaoDien.chu(this, "[CN] app tự cài: gỡ được ngay. [HT] app hệ thống: thường chỉ Tắt được; không tắt app camera, vô lăng, Bluetooth, radio.", 15f, GiaoDien.CHU_PHU), GiaoDien.lp(this, 6))

        val list = ListView(this).apply {
            divider = null
            setOnItemClickListener { _, _, pos, _ ->
                try {
                    startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + ds[pos].goi)))
                } catch (_: Exception) {}
            }
        }
        list.adapter = object : BaseAdapter() {
            override fun getCount() = ds.size
            override fun getItem(p: Int) = ds[p]
            override fun getItemId(p: Int) = p.toLong()
            override fun getView(p: Int, cv: View?, parent: ViewGroup?): View {
                val ctx = this@AppListActivity
                val row = (cv as? LinearLayout) ?: LinearLayout(ctx).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    minimumHeight = dp(ctx, 64)
                    setPadding(dp(ctx, 8), dp(ctx, 6), dp(ctx, 8), dp(ctx, 6))
                    addView(ImageView(ctx), LinearLayout.LayoutParams(dp(ctx, 44), dp(ctx, 44)))
                    addView(LinearLayout(ctx).apply {
                        orientation = LinearLayout.VERTICAL
                        addView(GiaoDien.chu(ctx, "", 18f))
                        addView(GiaoDien.chu(ctx, "", 13f, GiaoDien.CHU_PHU))
                    }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { leftMargin = dp(ctx, 16) })
                    addView(GiaoDien.chu(ctx, "", 14f, GiaoDien.CHU_PHU, true))
                }
                val d = ds[p]
                (row.getChildAt(0) as ImageView).setImageBitmap(UngDung.icon(ctx, d.goi, 88))
                val chu = row.getChildAt(1) as LinearLayout
                (chu.getChildAt(0) as TextView).text = d.ten
                (chu.getChildAt(1) as TextView).text = d.goi
                (row.getChildAt(2) as TextView).text = if (d.heThong) "HỆ THỐNG" else "TỰ CÀI"
                return row
            }
        }
        goc.addView(list, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply { topMargin = dp(this@AppListActivity, 10) })
        setContentView(goc)
    }
}
