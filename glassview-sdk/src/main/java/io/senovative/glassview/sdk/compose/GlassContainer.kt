package io.senovative.glassview.sdk.compose

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.RenderEffect
import android.graphics.RenderNode
import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.LookaheadScope
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.annotation.RequiresApi
import io.senovative.glassview.core.GlassCapabilities
import io.senovative.glassview.core.GlassRenderTier
import io.senovative.glassview.core.GlassStyle
import kotlin.math.hypot
import kotlin.math.min

/** Scope used by [GlassContainer] to identify surfaces that should visually merge. */
@Stable
interface GlassContainerScope : BoxScope {
    /**
     * Registers this element as a morphing blob. Keys must be stable and unique inside a container.
     * The modifier works best on direct children, while nested children must report parent-relative
     * bounds that match the container.
     */
    fun Modifier.glassMorphElement(key: Any): Modifier
}

/**
 * Hosts glass elements that visually merge as they move near each other.
 *
 * The metaball field is rendered independently behind [content], so labels and icons stay sharp.
 * API 31+ uses blur followed by an alpha threshold; older devices draw a lightweight geometric
 * bridge. [LookaheadScope] keeps the container compatible with lookahead-driven child animations.
 */
@Composable
fun GlassContainer(
    modifier: Modifier = Modifier,
    style: GlassStyle = GlassStyle.Default,
    connectionDistance: Dp = 32.dp,
    morphBlurRadius: Dp = 10.dp,
    content: @Composable GlassContainerScope.() -> Unit,
) {
    val registry = remember { MorphRegistry() }
    val density = LocalDensity.current
    val inspecting = LocalInspectionMode.current
    val connectionPx = with(density) { connectionDistance.toPx() }
    val blurPx = with(density) { morphBlurRadius.toPx() }
    val renderTier = GlassCapabilities.resolveRenderTier(style.renderTierOverride)
    val useThreshold = !inspecting && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        renderTier.ordinal >= GlassRenderTier.BLUR.ordinal
    val morphRenderer = if (useThreshold) {
        remember { MorphRenderer() }
    } else {
        null
    }

    LookaheadScope {
        Box(
            modifier = modifier.drawBehind {
                val bounds = registry.bounds.values.toList()
                if (bounds.isEmpty()) return@drawBehind

                val nativeCanvas = drawContext.canvas.nativeCanvas
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && morphRenderer != null) {
                    morphRenderer.draw(
                        canvas = nativeCanvas,
                        bounds = bounds,
                        width = size.width.toInt(),
                        height = size.height.toInt(),
                        color = style.tintColorArgb,
                        alpha = style.frostAlphaSample,
                        blurRadius = blurPx,
                        connectionDistance = connectionPx,
                    )
                    return@drawBehind
                }
                val blobColor = Color(style.tintColorArgb).copy(alpha = style.frostAlphaSample)

                for (firstIndex in 0 until bounds.lastIndex) {
                    for (secondIndex in firstIndex + 1 until bounds.size) {
                        val first = bounds[firstIndex]
                        val second = bounds[secondIndex]
                        val firstRadius = min(first.width, first.height) / 2f
                        val secondRadius = min(second.width, second.height) / 2f
                        val dx = second.center.x - first.center.x
                        val dy = second.center.y - first.center.y
                        val centerDistance = hypot(dx, dy)
                        val gap = centerDistance - firstRadius - secondRadius
                        if (gap <= connectionPx) {
                            val strength = (1f - gap.coerceAtLeast(0f) / connectionPx.coerceAtLeast(1f))
                                .coerceIn(0f, 1f)
                            drawLine(
                                color = blobColor,
                                start = first.center,
                                end = second.center,
                                strokeWidth = min(firstRadius, secondRadius) * 1.35f * strength,
                            )
                        }
                    }
                }

                bounds.forEach { rect ->
                    val radius = min(rect.width, rect.height) / 2f
                    drawRoundRect(
                        color = blobColor,
                        topLeft = rect.topLeft,
                        size = rect.size,
                        cornerRadius = CornerRadius(radius, radius),
                    )
                }
            },
        ) {
            val scope = remember(this, registry) { GlassContainerScopeImpl(this, registry) }
            scope.content()
        }
    }
}

private class MorphRegistry {
    val bounds = mutableStateMapOf<Any, Rect>()
}

private class GlassContainerScopeImpl(
    boxScope: BoxScope,
    private val registry: MorphRegistry,
) : GlassContainerScope, BoxScope by boxScope {
    override fun Modifier.glassMorphElement(key: Any): Modifier = composed {
        DisposableEffect(key) {
            onDispose { registry.bounds.remove(key) }
        }
        onGloballyPositioned { registry.bounds[key] = it.boundsInParent() }
    }
}

@RequiresApi(31)
private class MorphRenderer {
    private val node = RenderNode("glassMorph")
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var effectKey: Pair<Float, Float>? = null

    fun draw(
        canvas: android.graphics.Canvas,
        bounds: List<Rect>,
        width: Int,
        height: Int,
        color: Int,
        alpha: Float,
        blurRadius: Float,
        connectionDistance: Float,
    ) {
        if (width <= 0 || height <= 0) return
        node.setPosition(0, 0, width, height)
        val key = blurRadius to alpha
        if (effectKey != key) {
            val threshold = ColorMatrix(
                floatArrayOf(
                    1f, 0f, 0f, 0f, 0f,
                    0f, 1f, 0f, 0f, 0f,
                    0f, 0f, 1f, 0f, 0f,
                    0f, 0f, 0f, 8f, -3.5f,
                ),
            )
            val opacity = ColorMatrix(
                floatArrayOf(
                    1f, 0f, 0f, 0f, 0f,
                    0f, 1f, 0f, 0f, 0f,
                    0f, 0f, 1f, 0f, 0f,
                    0f, 0f, 0f, alpha.coerceIn(0f, 1f), 0f,
                ),
            )
            val thresholdEffect = RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(threshold))
            val opacityEffect = RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(opacity))
            val blurEffect = RenderEffect.createBlurEffect(
                blurRadius.coerceAtLeast(1f),
                blurRadius.coerceAtLeast(1f),
                Shader.TileMode.CLAMP,
            )
            val metaballEffect = RenderEffect.createChainEffect(thresholdEffect, blurEffect)
            node.setRenderEffect(RenderEffect.createChainEffect(opacityEffect, metaballEffect))
            effectKey = key
        }

        paint.color = color
        val recording = node.beginRecording()
        try {
            for (firstIndex in 0 until bounds.lastIndex) {
                for (secondIndex in firstIndex + 1 until bounds.size) {
                    val first = bounds[firstIndex]
                    val second = bounds[secondIndex]
                    val firstRadius = min(first.width, first.height) / 2f
                    val secondRadius = min(second.width, second.height) / 2f
                    val centerDistance = hypot(
                        second.center.x - first.center.x,
                        second.center.y - first.center.y,
                    )
                    val gap = centerDistance - firstRadius - secondRadius
                    if (gap <= connectionDistance) {
                        val strength = (1f - gap.coerceAtLeast(0f) / connectionDistance.coerceAtLeast(1f))
                            .coerceIn(0f, 1f)
                        paint.strokeWidth = min(firstRadius, secondRadius) * 1.35f * strength
                        recording.drawLine(
                            first.center.x,
                            first.center.y,
                            second.center.x,
                            second.center.y,
                            paint,
                        )
                    }
                }
            }
            bounds.forEach { rect ->
                val radius = min(rect.width, rect.height) / 2f
                recording.drawRoundRect(
                    rect.left,
                    rect.top,
                    rect.right,
                    rect.bottom,
                    radius,
                    radius,
                    paint,
                )
            }
        } finally {
            node.endRecording()
        }
        canvas.drawRenderNode(node)
    }
}
