package vn.dat.cardash

import android.annotation.SuppressLint
import android.content.Context
import android.view.View
import android.webkit.WebView
import android.widget.FrameLayout

/**
 * Khung chứa trang YouTube. Khi [rongThat] > 0, trang được dàn ở bề rộng đó rồi thu hình cho vừa khung:
 * trên xe, trình phát YouTube tự dừng khi khung quá nhỏ. Thu bằng View của Android để điểm chạm vẫn đúng chỗ.
 */
@SuppressLint("ViewConstructor")
class KhungThu(ctx: Context, private val web: WebView) : FrameLayout(ctx) {
    var rongThat = 0
        set(v) { if (field != v) { field = v; requestLayout() } }

    init { (web.parent as? android.view.ViewGroup)?.removeView(web); addView(web); clipChildren = true }

    override fun onMeasure(w: Int, h: Int) {
        val r = View.MeasureSpec.getSize(w); val c = View.MeasureSpec.getSize(h)
        val k = tyLe(r)
        fun dung(x: Float) = View.MeasureSpec.makeMeasureSpec(Math.round(x), View.MeasureSpec.EXACTLY)
        web.measure(dung(r / k), dung(c / k))
        setMeasuredDimension(r, c)
    }

    override fun onLayout(doi: Boolean, t: Int, tr: Int, p: Int, d: Int) {
        val k = tyLe(p - t)
        web.layout(0, 0, web.measuredWidth, web.measuredHeight)
        web.pivotX = 0f; web.pivotY = 0f; web.scaleX = k; web.scaleY = k
    }

    private fun tyLe(r: Int) = if (rongThat > r && r > 0) r / rongThat.toFloat() else 1f
}
