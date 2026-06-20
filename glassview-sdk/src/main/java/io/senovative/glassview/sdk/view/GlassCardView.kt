package io.senovative.glassview.sdk.view

import android.content.Context
import android.util.AttributeSet
import io.senovative.glassview.core.GlassStyle

/**
 * A frosted-glass card — a [GlassLayout] with card-like defaults. Put any content inside it the
 * same way you would a `CardView`/`FrameLayout`.
 */
class GlassCardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : GlassLayout(context, attrs, defStyleAttr) {

    override fun defaultStyle(): GlassStyle = GlassStyle.Default
}
