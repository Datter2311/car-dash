package vn.dat.cardash

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import vn.dat.cardash.GiaoDien.dp

/** Chọn tối đa 6 ứng dụng cho thanh mở nhanh, theo thứ tự chạm. */
class LaunchBarConfigActivity : Activity() {
    private var widgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private val chon = mutableListOf<String>()
    private lateinit var tieuDe: TextView
    private lateinit var ds: List<UngDung.Muc>
    private lateinit var adapter: BaseAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        widgetId = intent?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        // Thoát giữa chừng thì widget vẫn giữ bộ mặc định, không bị gỡ.
        setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))

        ds = UngDung.coTheMo(this)
        chon.addAll(LaunchBarWidget.docDanhSach(this, widgetId))

        val goc = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(GiaoDien.NEN)
            setPadding(dp(this@LaunchBarConfigActivity, 20), dp(this@LaunchBarConfigActivity, 16), dp(this@LaunchBarConfigActivity, 20), dp(this@LaunchBarConfigActivity, 16))
        }
        val hang = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        tieuDe = GiaoDien.chu(this, "", 20f, dam = true)
        hang.addView(tieuDe, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        hang.addView(GiaoDien.nut(this, "Xóa hết", 0xFF334155.toInt()) {
            chon.clear(); capNhat()
        })
        val luu = GiaoDien.nut(this, "Lưu") { luuVaThoat() }
        hang.addView(luu, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            leftMargin = dp(this@LaunchBarConfigActivity, 12)
        })
        goc.addView(hang)

        val list = ListView(this).apply {
            divider = null
            setOnItemClickListener { _, _, pos, _ ->
                val goi = ds[pos].goi
                if (goi in chon) chon.remove(goi) else if (chon.size < 6) chon.add(goi)
                capNhat()
            }
        }
        adapter = object : BaseAdapter() {
            override fun getCount() = ds.size
            override fun getItem(p: Int) = ds[p]
            override fun getItemId(p: Int) = p.toLong()
            override fun getView(p: Int, cv: View?, parent: ViewGroup?): View {
                val ctx = this@LaunchBarConfigActivity
                val row = (cv as? LinearLayout) ?: LinearLayout(ctx).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    minimumHeight = dp(ctx, 64)
                    setPadding(dp(ctx, 8), dp(ctx, 6), dp(ctx, 8), dp(ctx, 6))
                    addView(ImageView(ctx), LinearLayout.LayoutParams(dp(ctx, 48), dp(ctx, 48)))
                    addView(GiaoDien.chu(ctx, "", 18f), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                        leftMargin = dp(ctx, 16)
                    })
                    addView(GiaoDien.chu(ctx, "", 20f, GiaoDien.XANH, true))
                }
                val m = ds[p]
                (row.getChildAt(0) as ImageView).setImageBitmap(UngDung.icon(ctx, m.goi, 96))
                (row.getChildAt(1) as TextView).text = m.ten
                val so = chon.indexOf(m.goi)
                (row.getChildAt(2) as TextView).text = if (so >= 0) "✓ ${so + 1}" else ""
                row.setBackgroundColor(if (so >= 0) 0xFF0F2A24.toInt() else GiaoDien.NEN)
                return row
            }
        }
        list.adapter = adapter
        goc.addView(list, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply {
            topMargin = dp(this@LaunchBarConfigActivity, 12)
        })
        setContentView(goc)
        capNhat()
    }

    private fun capNhat() {
        tieuDe.text = "Chọn ứng dụng cho thanh mở nhanh (${chon.size}/6) · chạm theo thứ tự muốn hiện"
        adapter.notifyDataSetChanged()
    }

    private fun luuVaThoat() {
        LaunchBarWidget.luuDanhSach(this, widgetId, chon)
        LaunchBarWidget.ve(this, AppWidgetManager.getInstance(this), widgetId)
        finish()
    }
}
