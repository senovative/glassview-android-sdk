package io.senovative.glassview.core

import androidx.annotation.ColorInt

/**
 * Immutable description of a Liquid Glass surface, shared by the View and Compose layers.
 *
 * The same [GlassStyle] produces a consistent look in both SDK modes. Dimension fields are
 * expressed in density-independent pixels (dp); each layer converts to its own unit.
 *
 * @param blurRadiusDp Gaussian blur radius applied to the backdrop on API 31+.
 * @param tintColorArgb Frost tint color (ARGB). Defaults to white per the secondary theme color.
 * @param cornerRadiusDp Corner radius of the rounded glass surface.
 * @param borderColorArgb Optional border color (ARGB).
 * @param borderWidthDp Border thickness. Defaults to zero for a borderless surface.
 * @param frostAlphaBlur Tint opacity when a real blur is present (API 31+).
 * @param frostAlphaSample Tint opacity when only a translucent backdrop sample is available.
 * @param frostAlphaFallback Tint opacity when there is no backdrop to sample (below API 31).
 * @param sheen Whether to draw a subtle top-to-bottom white sheen. Off by default for a neutral,
 *   uniform frost; enable it for extra depth.
 * @param refraction Edge lensing strength in the `0..1` range. Requires the shader tier (API 33+).
 * @param touchRipple Touch displacement strength in the `0..1` range. Requires the shader tier.
 * @param renderTierOverride Optional downgrade for performance testing or constrained surfaces.
 */
data class GlassStyle(
    val blurRadiusDp: Float = 24f,
    @param:ColorInt val tintColorArgb: Int = GlassTokens.WHITE,
    val cornerRadiusDp: Float = 24f,
    @param:ColorInt val borderColorArgb: Int = GlassTokens.WHITE,
    val borderWidthDp: Float = 0f,
    val frostAlphaBlur: Float = GlassTokens.FROST_ALPHA_BLUR,
    val frostAlphaSample: Float = GlassTokens.FROST_ALPHA_SAMPLE,
    val frostAlphaFallback: Float = GlassTokens.FROST_ALPHA_FALLBACK,
    val sheen: Boolean = false,
    val highlightEnabled: Boolean = false,
    val highlightIntensity: Float = 1.0f,
    val interactive: Boolean = false,
    val adaptiveTint: Boolean = false,
    val vibrancy: Boolean = false,
    val refraction: Float = 0f,
    val touchRipple: Float = 0f,
    val renderTierOverride: GlassRenderTier? = null,
) {
    companion object {
        /** Balanced frosted glass suitable for most surfaces. */
        val Default = GlassStyle()

        /** Tighter radius / lighter blur for small controls such as buttons and FABs. */
        val Compact = GlassStyle(blurRadiusDp = 18f, cornerRadiusDp = 18f)

        /** Pill-shaped, heavier blur for floating bars (bottom nav, search). */
        val Floating = GlassStyle(blurRadiusDp = 28f, cornerRadiusDp = 28f)
    }
}
