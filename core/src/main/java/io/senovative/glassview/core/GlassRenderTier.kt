package io.senovative.glassview.core

/** Rendering capability used by GlassView, ordered from cheapest to most capable. */
enum class GlassRenderTier {
    /** Translucent frost with no platform blur. Available on every supported API. */
    BASIC,

    /** Gaussian backdrop blur through `RenderEffect`. Available on API 31+. */
    BLUR,

    /** AGSL refraction and ripple displacement. Available on API 33+. */
    SHADER,
}
