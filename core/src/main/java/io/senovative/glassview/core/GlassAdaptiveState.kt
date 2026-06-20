package io.senovative.glassview.core

/**
 * Represents the current adaptive mode of the glass surface based on the backdrop's luminance.
 */
enum class AdaptiveMode {
    /** Backdrop is **bright** → use a light frost with dark content for legibility. */
    LIGHT,

    /** Backdrop is **dark** → use a dark frost with light (white) content for legibility. */
    DARK,

    /** Adaptive tint is disabled or hasn't been calculated yet. */
    UNKNOWN
}
