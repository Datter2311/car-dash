package vn.dat.cardash

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.GridView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import vn.dat.cardash.GiaoDien.dp

/** Ngăn ứng dụng: lưới mọi app mở được. Chạm để mở, giữ để xem thông tin app (gỡ/tắt). */
class AppDrawerActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val ds = UngDung.coTheMo(this)
        val goc = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(GiaoDien.NEN)
            setPadding(dp(this@AppDrawerActivity, 20), dp(this@AppDrawerActivity, 16), dp(this@AppDrawerActivity, 20), dp(this@AppDrawerActivity, 12))
        }
        goc.addView(GiaoDien.chu(this, "Tất cả ứng dụng (${ds.size}) · chạm để mở, giữ để gỡ/tắt", 18f, dam = true))

        val grid = GridView(this).apply {
            numColumns = 6
            verticalSpacing = dp(this@AppDrawerActivity, 14)
            horizontalSpacing = dp(this@AppDrawerActivity, 8)
            setPadding(0, dp(this@AppDrawerActivity, 12), 0, 0)
            clipToPadding = false
            setOnItemClickListener { _, _, pos, _ ->
                UngDung.moIntent(this@AppDrawerActivity, ds[pos].goi)?.let { startActivity(it) }
            }
            setOnItemLongClickListener { _, _, pos, _ ->
                try {
                    startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + ds[pos].goi)))
                } catch (_: Exception) {}
                true
            }
        }
        grid.adapter = object : BaseAdapter() {
            override fun getCount() = ds.size
            override fun getItem(p: Int) = ds[p]
            override fun getItemId(p: Int) = p.toLong()
            override fun getView(p: Int, cv: View?, parent: ViewGroup?): View {
                val ctx = this@AppDrawerActivity
                val cell = (cv as? LinearLayout) ?: LinearLayout(ctx).apply {
                    orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                    setPadding(0, dp(ctx, 8), 0, dp(ctx, 8))
                    addView(ImageView(ctx), LinearLayout.LayoutParams(dp(ctx, 64), dp(ctx, 64)))
                    addView(GiaoDien.chu(ctx, "", 13f, GiaoDien.CHU).apply {
                        gravity = Gravity.CENTER; maxLines = 2
                    }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(ctx, 6) })
                }
                (cell.getChildAt(0) as ImageView).setImageBitmap(UngDung.icon(ctx, ds[p].goi, 128))
                (cell.getChildAt(1) as TextView).text = ds[p].ten
                return cell
            }
        }
        goc.addView(grid, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(goc)
    }
}
