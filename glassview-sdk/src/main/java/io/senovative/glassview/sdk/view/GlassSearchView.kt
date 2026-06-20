package io.senovative.glassview.sdk.view

import android.content.Context
import android.text.Editable
import android.text.TextWatcher
import android.util.AttributeSet
import android.view.Gravity
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.core.content.withStyledAttributes
import io.senovative.glassview.core.GlassStyle
import io.senovative.glassview.core.GlassTokens
import io.senovative.glassview.sdk.R

/**
 * A floating frosted-glass search field. Place it overlaid at the top of a screen (above the
 * content) so the scrolling content blurs behind it on API 31+.
 */
class GlassSearchView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : GlassLayout(context, attrs, defStyleAttr) {

    private val editText = EditText(context).apply {
        background = null
        setTextColor(GlassTokens.ON_GLASS)
        setHintTextColor(GlassTokens.ON_GLASS_MUTED)
        isSingleLine = true
        textSize = 16f
        hint = "Search"
    }

    /** Current query text. */
    var text: CharSequence
        get() = editText.text
        set(value) {
            editText.setText(value)
        }

    /** Notified whenever the query changes. */
    fun doOnTextChanged(listener: (CharSequence) -> Unit) {
        editText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                listener(s ?: "")
            }

            override fun afterTextChanged(s: Editable?) = Unit
        })
    }

    init {
        val density = resources.displayMetrics.density
        val pad = (16 * density).toInt()
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(pad, (12 * density).toInt(), pad, (12 * density).toInt())
        }
        val iconSize = (22 * density).toInt()
        val icon = ImageView(context).apply {
            setImageResource(R.drawable.ic_glass_search)
            setColorFilter(GlassTokens.SEA_BLUE)
        }
        row.addView(icon, LinearLayout.LayoutParams(iconSize, iconSize).apply {
            marginEnd = (12 * density).toInt()
        })
        row.addView(
            editText,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f),
        )
        addView(row, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        context.withStyledAttributes(attrs, R.styleable.GlassText) {
            getText(R.styleable.GlassText_android_hint)?.let { editText.hint = it }
            getText(R.styleable.GlassText_android_text)?.let { editText.setText(it) }
        }
    }

    override fun defaultStyle(): GlassStyle = GlassStyle.Floating
}
