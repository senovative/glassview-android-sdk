package io.senovative.glassview.sdk.view

import android.content.Context
import android.util.AttributeSet
import io.senovative.glassview.core.GlassStyle
import io.senovative.glassview.core.GlassRenderTier
import io.senovative.glassview.sdk.R

/**
 * Resolves the shared `app:glass*` XML attributes into a [GlassStyle], starting from the preset
 * named by `app:glassPreset` (or [fallback]) and overriding any explicitly supplied value.
 */
internal fun resolveGlassStyle(
    context: Context,
    attrs: AttributeSet?,
    fallback: GlassStyle = GlassStyle.Default,
): GlassStyle {
    val ta = context.obtainStyledAttributes(attrs, R.styleable.GlassView)
    val density = context.resources.displayMetrics.density
    try {
        var style = when (ta.getInt(R.styleable.GlassView_glassPreset, -1)) {
            1 -> GlassStyle.Compact
            2 -> GlassStyle.Floating
            0 -> GlassStyle.Default
            else -> fallback
        }
        if (ta.hasValue(R.styleable.GlassView_glassBlurRadius)) {
            style = style.copy(blurRadiusDp = ta.getDimension(R.styleable.GlassView_glassBlurRadius, 0f) / density)
        }
        if (ta.hasValue(R.styleable.GlassView_glassCornerRadius)) {
            style = style.copy(cornerRadiusDp = ta.getDimension(R.styleable.GlassView_glassCornerRadius, 0f) / density)
        }
        if (ta.hasValue(R.styleable.GlassView_glassTint)) {
            style = style.copy(tintColorArgb = ta.getColor(R.styleable.GlassView_glassTint, style.tintColorArgb))
        }
        if (ta.hasValue(R.styleable.GlassView_glassBorderColor)) {
            style = style.copy(borderColorArgb = ta.getColor(R.styleable.GlassView_glassBorderColor, style.borderColorArgb))
        }
        if (ta.hasValue(R.styleable.GlassView_glassBorderWidth)) {
            style = style.copy(borderWidthDp = ta.getDimension(R.styleable.GlassView_glassBorderWidth, 0f) / density)
        }
        if (ta.hasValue(R.styleable.GlassView_glassSheen)) {
            style = style.copy(sheen = ta.getBoolean(R.styleable.GlassView_glassSheen, style.sheen))
        }
        if (ta.hasValue(R.styleable.GlassView_glassHighlightEnabled)) {
            style = style.copy(highlightEnabled = ta.getBoolean(R.styleable.GlassView_glassHighlightEnabled, style.highlightEnabled))
        }
        if (ta.hasValue(R.styleable.GlassView_glassHighlightIntensity)) {
            style = style.copy(highlightIntensity = ta.getFloat(R.styleable.GlassView_glassHighlightIntensity, style.highlightIntensity))
        }
        if (ta.hasValue(R.styleable.GlassView_glassInteractive)) {
            style = style.copy(interactive = ta.getBoolean(R.styleable.GlassView_glassInteractive, style.interactive))
        }
        if (ta.hasValue(R.styleable.GlassView_glassAdaptiveTint)) {
            style = style.copy(adaptiveTint = ta.getBoolean(R.styleable.GlassView_glassAdaptiveTint, style.adaptiveTint))
        }
        if (ta.hasValue(R.styleable.GlassView_glassVibrancy)) {
            style = style.copy(vibrancy = ta.getBoolean(R.styleable.GlassView_glassVibrancy, style.vibrancy))
        }
        if (ta.hasValue(R.styleable.GlassView_glassRefraction)) {
            style = style.copy(refraction = ta.getFloat(R.styleable.GlassView_glassRefraction, style.refraction).coerceIn(0f, 1f))
        }
        if (ta.hasValue(R.styleable.GlassView_glassTouchRipple)) {
            style = style.copy(touchRipple = ta.getFloat(R.styleable.GlassView_glassTouchRipple, style.touchRipple).coerceIn(0f, 1f))
        }
        if (ta.hasValue(R.styleable.GlassView_glassRenderTier)) {
            val override = when (ta.getInt(R.styleable.GlassView_glassRenderTier, 0)) {
                1 -> GlassRenderTier.BASIC
                2 -> GlassRenderTier.BLUR
                3 -> GlassRenderTier.SHADER
                else -> null
            }
            style = style.copy(renderTierOverride = override)
        }
        return style
    } finally {
        ta.recycle()
    }
}
