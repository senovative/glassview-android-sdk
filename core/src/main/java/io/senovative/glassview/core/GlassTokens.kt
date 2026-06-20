package io.senovative.glassview.core

import androidx.annotation.ColorInt

/**
 * Design tokens shared by both the View and Compose layers so GlassView looks identical
 * regardless of which mode a consumer uses.
 *
 * Theme: primary = sea blue, secondary = white.
 * Colors are plain ARGB ints (the framework-agnostic representation); the Compose layer wraps
 * them in `Color`, the View layer uses them directly.
 */
object GlassTokens {

    /** Primary — sea blue. */
    @ColorInt const val SEA_BLUE: Int = 0xFF0A6EBD.toInt()

    /** Darker sea blue, for pressed/selected accents. */
    @ColorInt const val SEA_BLUE_DARK: Int = 0xFF08507D.toInt()

    /** Secondary — white. */
    @ColorInt const val WHITE: Int = 0xFFFFFFFF.toInt()

    /** Readable text/icon color on a light frosted surface. */
    @ColorInt const val ON_GLASS: Int = 0xFF0E2A3A.toInt()

    /** Muted text/icon color on a light frosted surface. */
    @ColorInt const val ON_GLASS_MUTED: Int = 0xFF5B7180.toInt()

    // Frost tint opacities — kept low for a neutral, see-through glass (minimal white wash).
    /** Tint applied over a real blur (API 31+). Lower alpha keeps the blur visible. */
    const val FROST_ALPHA_BLUR: Float = 0.12f

    /** Tint applied when only a translucent sample is available (still some backdrop showing). */
    const val FROST_ALPHA_SAMPLE: Float = 0.16f

    /** Tint applied when there is no backdrop at all (below API 31, flat surface). */
    const val FROST_ALPHA_FALLBACK: Float = 0.22f
}
