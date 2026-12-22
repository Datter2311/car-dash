package vn.dat.cardash

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

/** Vài hàm dựng giao diện bằng code, màu tối dễ nhìn trên xe. */
object GiaoDien {
    const val NEN = 0xFF0B1220.toInt()
    const val THE = 0xFF111827.toInt()
    const val CHU = 0xFFF8FAFC.toInt()
    const val CHU_PHU = 0xFF94A3B8.toInt()
    const val XANH = 0xFF10B981.toInt()
    const val XANH_TROI = 0xFF45B4F2.toInt()

    fun dp(ctx: Context, v: Int): Int = (v * ctx.resources.displayMetrics.density).toInt()

    fun chu(ctx: Context, s: String, size: Float = 18f, mau: Int = CHU, dam: Boolean = false): TextView =
        TextView(ctx).apply {
            text = s
            textSize = size
            setTextColor(mau)
            if (dam) typeface = Typeface.DEFAULT_BOLD
        }

    fun nut(ctx: Context, s: String, mau: Int = XANH, onClick: () -> Unit): Button =
        Button(ctx).apply {
            text = s
            textSize = 18f
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                setColor(mau)
                cornerRadius = dp(ctx, 14).toFloat()
            }
            minHeight = dp(ctx, 56)
            setPadding(dp(ctx, 20), 0, dp(ctx, 20), 0)
            setOnClickListener { onClick() }
        }

    fun the(ctx: Context): LinearLayout = LinearLayout(ctx).apply {
        orientation = LinearLayout.VERTICAL
        background = GradientDrawable().apply {
            setColor(THE)
            cornerRadius = dp(ctx, 18).toFloat()
        }
        setPadding(dp(ctx, 18), dp(ctx, 14), dp(ctx, 18), dp(ctx, 14))
        gravity = Gravity.START
    }

    fun lp(ctx: Context, top: Int = 12): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            .apply { topMargin = dp(ctx, top) }
}
