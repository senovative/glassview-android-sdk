package io.senovative.glassview.sdk.view

import android.content.Context
import android.util.AttributeSet
import android.view.Gravity
import android.widget.ImageView
import androidx.core.content.withStyledAttributes
import io.senovative.glassview.core.GlassStyle
import io.senovative.glassview.core.GlassTokens
import io.senovative.glassview.sdk.R

/**
 * A circular frosted-glass floating action button. Give it a square size (e.g. 56dp) and an icon
 * via `android:src` or [setIconResource].
 */
class GlassFloatingActionButton @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : GlassLayout(context, attrs, defStyleAttr) {

    private val iconView = ImageView(context).apply {
        setColorFilter(GlassTokens.SEA_BLUE)
    }

    fun setIconResource(resId: Int) = iconView.setImageResource(resId)

    init {
        val size = (26 * resources.displayMetrics.density).toInt()
        addView(iconView, LayoutParams(size, size, Gravity.CENTER))
        isClickable = true
        isFocusable = true
        context.withStyledAttributes(attrs, R.styleable.GlassText) {
            val src = getResourceId(R.styleable.GlassText_android_src, 0)
            if (src != 0) iconView.setImageResource(src)
        }
    }

    // A FAB is a circle: keep the corner radius at half its (square) height.
    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val radiusDp = (minOf(w, h) / 2f) / resources.displayMetrics.density
        glassStyle = glassStyle.copy(cornerRadiusDp = radiusDp)
    }

    override fun defaultStyle(): GlassStyle = GlassStyle.Compact
}
