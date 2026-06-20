package io.senovative.glassview.sdk.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp

/**
 * Backing store for real frosted-glass blur. The content that should show through the glass
 * records itself into a [GraphicsLayer]; overlay surfaces (a floating bar, FAB, search field…)
 * then sample that layer and blur it, producing the iOS-style look where what is behind the
 * glass shows through softly.
 *
 * Pure Compose — no third-party library. The actual blur is applied by the consuming surface
 * via [Modifier.glass]: `RenderEffect` on Android 12+, a translucent sample below that.
 */
class GlassBackdrop internal constructor(internal val layer: GraphicsLayer) {
    /** Position of the recorded content in the window, so a surface can offset its sample. */
    internal var origin: Offset = Offset.Zero

    /**
     * True while the layer is mid-recording. A glass surface that lives *inside* the recorded
     * content must not sample the layer then (it would recurse), so [Modifier.glass] skips the
     * sample and degrades to a translucent frost while this is set.
     */
    internal var recording: Boolean = false
}

/** Creates and remembers a [GlassBackdrop] tied to a recomposition scope. */
@Composable
fun rememberGlassBackdrop(): GlassBackdrop {
    val layer = rememberGraphicsLayer()
    return remember(layer) { GlassBackdrop(layer) }
}

/**
 * Apply to the content that should be visible (and blurred) behind glass surfaces. It records
 * the content into [backdrop] every frame and draws it to the screen as usual. Place this on
 * the scrollable area, then overlay glass surfaces (with the same [backdrop]) on top.
 */
fun Modifier.glassBackdropSource(backdrop: GlassBackdrop): Modifier = composed {
    // Skip GraphicsLayer recording in the IDE preview (layoutlib) — just draw the content.
    val inspecting = LocalInspectionMode.current
    this
        .onGloballyPositioned { backdrop.origin = it.positionInRoot() }
        .drawWithContent {
            if (inspecting) {
                drawContent()
            } else {
                backdrop.recording = true
                backdrop.layer.record { this@drawWithContent.drawContent() }
                backdrop.recording = false
                drawLayer(backdrop.layer)
            }
        }
}

/**
 * Bottom inset (height of the floating glass nav) that screens can add to their bottom content
 * padding so content scrolls fully clear of — and behind — the nav. Zero when no nav is shown.
 */
val LocalGlassNavInset = compositionLocalOf { 0.dp }
