package io.senovative.glassview.sdk.compose

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp
import io.senovative.glassview.core.GlassCapabilities
import io.senovative.glassview.core.GlassRenderTier
import io.senovative.glassview.core.GlassStyle
import io.senovative.glassview.sdk.core.GlassSensorManager
import io.senovative.glassview.sdk.core.GlassRuntimeShader

import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.graphics.asAndroidBitmap
import android.graphics.Bitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import io.senovative.glassview.core.AdaptiveMode

/**
 * Turns any composable into a Liquid Glass surface.
 *
 * When a [backdrop] is supplied, the modifier samples the content recorded behind it and applies
 * a **real Gaussian blur** on Android 12+ (via `RenderEffect`), or draws a translucent sample on
 * older versions, so what is behind the glass shows through. On top of that it lays a white frost
 * tint, an optional sheen, and an optional border — the classic frosted-glass stack.
 *
 * With no [backdrop] (e.g. below API 31, or when you don't want to wire one up) it degrades to a
 * more opaque translucent panel that stays legible over any content.
 *
 * @param style visual configuration; see [GlassStyle].
 * @param backdrop the recorded content to blur; obtain via [rememberGlassBackdrop].
 * @param shape the surface shape; defaults to a rounded rectangle using [GlassStyle.cornerRadiusDp].
 * @param onAdaptiveModeChange callback when adaptive mode changes (if style.adaptiveTint is true)
 */
fun Modifier.glass(
    style: GlassStyle = GlassStyle.Default,
    backdrop: GlassBackdrop? = null,
    shape: Shape = RoundedCornerShape(style.cornerRadiusDp.dp),
    onAdaptiveModeChange: ((AdaptiveMode) -> Unit)? = null
): Modifier = composed {
    val blurLayer = rememberGraphicsLayer()
    var origin by remember { mutableStateOf(Offset.Zero) }
    var size by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
    val renderTier = GlassCapabilities.resolveRenderTier(style.renderTierOverride)
    val supportsBlur = renderTier.ordinal >= GlassRenderTier.BLUR.ordinal
    val supportsShader = renderTier == GlassRenderTier.SHADER
    
    // The IDE preview (layoutlib) can't run the GraphicsLayer/RenderEffect sampling, so fall back
    // to a translucent frost there instead of erroring out.
    val inspecting = LocalInspectionMode.current
    val context = LocalContext.current

    var isPressed by remember { mutableStateOf(false) }
    var touchPoint by remember { mutableStateOf(Offset.Zero) }
    var rippleSequence by remember { mutableIntStateOf(0) }
    val rippleProgress = remember { Animatable(1f) }
    val runtimeShader = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        remember { GlassRuntimeShader() }
    } else {
        null
    }
    val scale by animateFloatAsState(targetValue = if (isPressed && style.interactive) 0.97f else 1f, label = "glass_scale")
    val interactiveAlpha by animateFloatAsState(targetValue = if (isPressed && style.interactive) 0.15f else 0f, label = "glass_alpha")
    val interactiveHighlightIntensity by animateFloatAsState(targetValue = if (isPressed && style.interactive) 1.5f else 1f, label = "glass_intensity")

    LaunchedEffect(rippleSequence) {
        if (rippleSequence == 0) return@LaunchedEffect
        rippleProgress.snapTo(0f)
        rippleProgress.animateTo(1f, animationSpec = tween(durationMillis = 550))
    }

    // Keep the sampled backdrop live. The XML engine registers an OnPreDrawListener that calls
    // invalidate() on every frame, so its glass continuously re-samples and re-blurs the content
    // behind it. Compose only re-runs drawWithContent when a state it reads changes, so without a
    // per-frame nudge an overlay with no other trigger (e.g. a FAB) freezes on its first sample and
    // never tracks the scrolling backdrop. Tick a counter each frame while a backdrop is attached
    // (only the floating overlays pass a backdrop — exactly the surfaces XML invalidates) and read
    // it in the draw below so the surface redraws in lockstep with the backdrop.
    var backdropTick by remember { mutableIntStateOf(0) }
    if (backdrop != null && supportsBlur && !inspecting) {
        LaunchedEffect(backdrop) {
            while (true) {
                withFrameNanos { }
                backdropTick++
            }
        }
    }

    var adaptiveMode by remember { mutableStateOf(AdaptiveMode.UNKNOWN) }
    val animatedTint by animateColorAsState(
        targetValue = when {
            !style.adaptiveTint -> Color(style.tintColorArgb)
            adaptiveMode == AdaptiveMode.DARK -> Color(0xFF1A1A1A) // Dark frost
            else -> Color(style.tintColorArgb) // Light frost
        },
        label = "glass_tint"
    )

    val tilt by if (style.highlightEnabled && !inspecting) {
        GlassSensorManager.tiltFlow.collectAsState()
    } else {
        remember { mutableStateOf(Pair(0f, 0f)) }
    }

    if (style.highlightEnabled && !inspecting) {
        DisposableEffect(Unit) {
            GlassSensorManager.register(context)
            onDispose {
                GlassSensorManager.unregister()
            }
        }
    }

    if (style.adaptiveTint && backdrop != null && !inspecting) {
        LaunchedEffect(origin, size) {
            if (size.width == 0 || size.height == 0) return@LaunchedEffect
            while (true) {
                kotlinx.coroutines.delay(200)
                if (backdrop.recording) continue
                // Snapshot the backdrop on the composition thread, then crunch pixels off the main
                // thread. The layer bitmap is often HARDWARE-backed, so copy to ARGB_8888 first —
                // getPixel() is unsupported on hardware bitmaps.
                val androidBitmap = runCatching { backdrop.layer.toImageBitmap().asAndroidBitmap() }.getOrNull()
                    ?: continue
                val newMode = withContext(Dispatchers.Default) {
                    val bitmap = if (
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                        androidBitmap.config == Bitmap.Config.HARDWARE
                    ) {
                        androidBitmap.copy(Bitmap.Config.ARGB_8888, false)
                    } else {
                        androidBitmap
                    } ?: return@withContext null

                    val dx = (origin.x - backdrop.origin.x).toInt()
                    val dy = (origin.y - backdrop.origin.y).toInt()
                    val startX = dx.coerceIn(0, bitmap.width - 1)
                    val startY = dy.coerceIn(0, bitmap.height - 1)
                    val w = size.width.coerceAtMost(bitmap.width - startX)
                    val h = size.height.coerceAtMost(bitmap.height - startY)
                    if (w <= 0 || h <= 0) return@withContext null

                    var totalLuminance = 0f
                    var count = 0
                    val stepX = (w / 5).coerceAtLeast(1)
                    val stepY = (h / 5).coerceAtLeast(1)
                    for (y in startY until (startY + h) step stepY) {
                        for (x in startX until (startX + w) step stepX) {
                            val color = bitmap.getPixel(x, y)
                            val lum = 0.2126f * android.graphics.Color.red(color) +
                                0.7152f * android.graphics.Color.green(color) +
                                0.0722f * android.graphics.Color.blue(color)
                            totalLuminance += (lum / 255f)
                            count++
                        }
                    }
                    val avgLum = if (count > 0) totalLuminance / count else 0.5f
                    if (avgLum > 0.5f) AdaptiveMode.LIGHT else AdaptiveMode.DARK
                }
                if (newMode != null && adaptiveMode != newMode) {
                    adaptiveMode = newMode
                    onAdaptiveModeChange?.invoke(newMode)
                }
            }
        }
    }

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(style.interactive, style.touchRipple) {
            if (!style.interactive && style.touchRipple <= 0f) return@pointerInput
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val anyPressed = event.changes.any { it.pressed }
                    if (!isPressed && anyPressed && style.touchRipple > 0f) {
                        touchPoint = event.changes.first { it.pressed }.position
                        rippleSequence++
                    }
                    if (isPressed != anyPressed) {
                        isPressed = anyPressed
                    }
                }
            }
        }
        .clip(shape)
        .onGloballyPositioned { 
            origin = it.positionInRoot() 
            size = it.size
        }
        .drawWithContent {
            // Read the per-frame tick so this draw is invalidated every frame while a backdrop is
            // attached — the Compose equivalent of the XML engine's per-frame invalidate(). Without
            // it the sampled backdrop freezes on its first frame.
            backdropTick
            val sampled = backdrop?.takeIf { !inspecting && !it.recording }?.let { bd ->
                val dx = bd.origin.x - origin.x
                val dy = bd.origin.y - origin.y
                if (supportsBlur) {
                    val blurRadius = style.blurRadiusDp.dp.toPx()
                    blurLayer.renderEffect = if (
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        supportsShader && runtimeShader != null &&
                        (style.refraction > 0f || style.touchRipple > 0f)
                    ) {
                        runtimeShader.renderEffect(
                            width = size.width.toFloat(),
                            height = size.height.toFloat(),
                            cornerRadius = style.cornerRadiusDp.dp.toPx(),
                            blurRadius = blurRadius,
                            refraction = style.refraction,
                            touchX = touchPoint.x.takeIf { it > 0f } ?: size.width / 2f,
                            touchY = touchPoint.y.takeIf { it > 0f } ?: size.height / 2f,
                            rippleProgress = rippleProgress.value,
                            rippleStrength = style.touchRipple,
                            maxDisplacement = 12.dp.toPx(),
                        ).asComposeRenderEffect()
                    } else {
                        // CLAMP, not Decal: the sampled backdrop layer is exactly the surface
                        // size, so a Decal blur fades against transparent at the edges and leaves
                        // a dark fringe. CLAMP repeats the edge pixel so the blur stays even.
                        BlurEffect(blurRadius, blurRadius, TileMode.Clamp)
                    }
                    blurLayer.record { translate(dx, dy) { drawLayer(bd.layer) } }
                    drawLayer(blurLayer)
                } else {
                    translate(dx, dy) { drawLayer(bd.layer) }
                }
                true
            } ?: false

            val baseAlpha = when {
                sampled && supportsBlur -> style.frostAlphaBlur
                sampled -> style.frostAlphaSample
                else -> style.frostAlphaFallback
            }
            drawRect(animatedTint.copy(alpha = (baseAlpha + interactiveAlpha).coerceIn(0f, 1f)))
            
            if (style.sheen) {
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.5f), Color.White.copy(alpha = 0f)),
                    ),
                )
            }
            
            if (style.highlightEnabled) {
                val maxDim = size.width.coerceAtLeast(size.height).toFloat()
                val dx = tilt.second * maxDim * 0.5f
                val dy = tilt.first * maxDim * 0.5f
                
                val center = Offset(size.width / 2f + dx, size.height / 2f + dy)
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = (style.highlightIntensity * interactiveHighlightIntensity * 0.4f).coerceIn(0f, 1f)),
                            Color.White.copy(alpha = 0f)
                        ),
                        center = center,
                        radius = maxDim * 0.8f
                    )
                )
            }
            
            drawContent()
        }
        .then(
            if (style.borderWidthDp > 0f) {
                Modifier.border(style.borderWidthDp.dp, Color(style.borderColorArgb).copy(alpha = 0.7f), shape)
            } else {
                Modifier
            },
        )
}
