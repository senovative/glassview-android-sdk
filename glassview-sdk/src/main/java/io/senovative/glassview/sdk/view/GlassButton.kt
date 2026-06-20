package io.senovative.glassview.sdk.view

import android.content.Context
import android.util.AttributeSet
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.TextView
import io.senovative.glassview.core.GlassStyle
import io.senovative.glassview.core.GlassTokens
import io.senovative.glassview.sdk.R

/**
 * A frosted-glass button: a rounded glass pill with a centered label. Set the text via
 * `android:text` in XML or [text], and handle taps with the usual [setOnClickListener].
 */
class GlassButton @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : GlassLayout(context, attrs, defStyleAttr) {

    private val label = TextView(context).apply {
        gravity = Gravity.CENTER
        setTextColor(GlassTokens.SEA_BLUE)
        textSize = 16f
        isAllCaps = false
    }

    /** Button label. */
    var text: CharSequence
        get() = label.text
        set(value) {
            label.text = value
        }

    init {
        val padH = (24 * resources.displayMetrics.density).toInt()
        val padV = (14 * resources.displayMetrics.density).toInt()
        label.setPadding(padH, padV, padH, padV)
        addView(
            label,
            LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER),
        )
        isClickable = true
        isFocusable = true

        val ta = context.obtainStyledAttributes(attrs, R.styleable.GlassText)
        ta.getText(R.styleable.GlassText_android_text)?.let { label.text = it }
        ta.recycle()
    }

    override fun defaultStyle(): GlassStyle = GlassStyle.Compact
}
