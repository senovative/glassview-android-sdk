package io.senovative.glassview.core

import org.junit.Assert.assertEquals
import org.junit.Test

class GlassCapabilitiesTest {

    @Test
    fun overrideCanDowngradeAvailableTier() {
        assertEquals(
            GlassRenderTier.BASIC,
            GlassCapabilities.resolveRenderTier(GlassRenderTier.SHADER, GlassRenderTier.BASIC),
        )
        assertEquals(
            GlassRenderTier.BLUR,
            GlassCapabilities.resolveRenderTier(GlassRenderTier.SHADER, GlassRenderTier.BLUR),
        )
    }

    @Test
    fun overrideCannotExceedAvailableTier() {
        assertEquals(
            GlassRenderTier.BASIC,
            GlassCapabilities.resolveRenderTier(GlassRenderTier.BASIC, GlassRenderTier.SHADER),
        )
        assertEquals(
            GlassRenderTier.BLUR,
            GlassCapabilities.resolveRenderTier(GlassRenderTier.BLUR, GlassRenderTier.SHADER),
        )
    }

    @Test
    fun nullOverrideUsesAvailableTier() {
        GlassRenderTier.entries.forEach { available ->
            assertEquals(available, GlassCapabilities.resolveRenderTier(available, null))
        }
    }
}
