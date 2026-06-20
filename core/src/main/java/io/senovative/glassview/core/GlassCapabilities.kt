package io.senovative.glassview.core

import android.os.Build
import androidx.annotation.ChecksSdkIntAtLeast

/**
 * Device capabilities relevant to rendering Liquid Glass.
 *
 * Real backdrop blur is driven by `RenderEffect`, available from Android 12 (API 31, [S]).
 * Below that, GlassView falls back to a more opaque translucent tint so surfaces stay legible.
 */
object GlassCapabilities {

    /** True when the platform can apply a real Gaussian blur via `RenderEffect`/`BlurEffect`. */
    @JvmStatic
    @get:ChecksSdkIntAtLeast(api = Build.VERSION_CODES.S)
    val supportsRenderEffect: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    /** True when the platform can compile AGSL and use it as a `RenderEffect` input. */
    @JvmStatic
    @get:ChecksSdkIntAtLeast(api = Build.VERSION_CODES.TIRAMISU)
    val supportsRuntimeShader: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    /** Highest rendering tier supported by the current device. */
    @JvmStatic
    val availableRenderTier: GlassRenderTier
        get() = when {
            supportsRuntimeShader -> GlassRenderTier.SHADER
            supportsRenderEffect -> GlassRenderTier.BLUR
            else -> GlassRenderTier.BASIC
        }

    /**
     * Resolves an optional user override without ever exceeding what the device supports.
     * Overrides are intentionally downgrade-only so forcing `SHADER` is safe on older devices.
     */
    @JvmStatic
    fun resolveRenderTier(override: GlassRenderTier?): GlassRenderTier =
        resolveRenderTier(availableRenderTier, override)

    internal fun resolveRenderTier(
        available: GlassRenderTier,
        override: GlassRenderTier?,
    ): GlassRenderTier = if (override == null || override.ordinal >= available.ordinal) {
        available
    } else {
        override
    }
}
