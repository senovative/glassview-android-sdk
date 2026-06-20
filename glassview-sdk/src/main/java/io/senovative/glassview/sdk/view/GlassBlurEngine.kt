package io.senovative.glassview.sdk.view

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RenderEffect
import android.graphics.RenderNode
import android.graphics.Shader
import android.os.Build
import android.view.View
import androidx.annotation.RequiresApi
import io.senovative.glassview.core.GlassStyle
import io.senovative.glassview.sdk.core.GlassSensorManager
import io.senovative.glassview.core.AdaptiveMode
import android.animation.ArgbEvaluator
import android.animation.ValueAnimator
import android.view.animation.DecelerateInterpolator
import io.senovative.glassview.core.GlassCapabilities
import io.senovative.glassview.core.GlassRenderTier
import io.senovative.glassview.sdk.core.GlassRuntimeShader
import kotlin.math.max

/**
 * Drawing engine shared by every XML/View glass component. It mirrors the Compose backdrop
 * technique for the classic View system:
 *
 * - On **API 31+**, when a [backdropView] is set, it records the slice of that view sitting behind
 *   the host into a [RenderNode], applies a real `RenderEffect` Gaussian blur, and draws it clipped
 *   to the host's rounded bounds — true frosted glass.
 * - On **older versions** (or with no backdrop) it simply paints a more opaque translucent tint so
 *   the surface stays "tembus" (see-through) yet legible.
 *
 * On top of the (optional) blur it paints the frost tint, an optional sheen, and an optional border.
 *
 * Whatever drives the backdrop (a scrolling list, an animation) should call [View.invalidate] on
 * the host so the blurred sample stays in sync; [attachInvalidationTo] wires that up for you.
 */
class GlassBlurEngine(private val host: View) {

    var style: GlassStyle = GlassStyle.Default
        set(value) {
            field = value
            host.invalidate()
        }

    var adaptiveMode: AdaptiveMode = AdaptiveMode.UNKNOWN
        private set

    private var lastSampleTime = 0L
    private var sampleCanvas: Canvas? = null
    private var sampleBitmap: android.graphics.Bitmap? = null
    private var currentAnimatedTint: Int? = null
    private var tintAnimator: ValueAnimator? = null
    private var rippleAnimator: ValueAnimator? = null
    private var rippleProgress = 1f
    private var touchX = 0f
    private var touchY = 0f

    var isPressed: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                host.invalidate()
            }
        }

    /** The content drawn behind this glass surface, to be sampled and blurred (API 31+). */
    var backdropView: View? = null
        set(value) {
            field?.viewTreeObserver?.removeOnPreDrawListener(preDrawListener)
            field = value
            value?.viewTreeObserver?.addOnPreDrawListener(preDrawListener)
            host.invalidate()
        }

    private val preDrawListener = android.view.ViewTreeObserver.OnPreDrawListener {
        // Keep the blurred sample in sync with the (often scrolling) backdrop.
        host.invalidate()
        true
    }

    private val tintPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

    private val renderNode: RenderNode? =
        if (!host.isInEditMode && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) RenderNode("glassBackdrop") else null
    private var runtimeShader: GlassRuntimeShader? = null

    private val hostLocation = IntArray(2)
    private val backdropLocation = IntArray(2)

    private val density: Float get() = host.resources.displayMetrics.density
    private fun dp(value: Float): Float = value * density

    /** Corner radius in px for the host's rounded outline. */
    val cornerRadiusPx: Float get() = dp(style.cornerRadiusDp)

    /** Draw the frosted background (blurred backdrop + tint + sheen). Call before drawing children. */
    fun drawBackground(canvas: Canvas) {
        val radius = cornerRadiusPx
        val w = host.width.toFloat()
        val h = host.height.toFloat()
        if (w <= 0f || h <= 0f) return

        var blurred = false
        val backdrop = backdropView
        val renderTier = GlassCapabilities.resolveRenderTier(style.renderTierOverride)
        if (renderTier.ordinal >= GlassRenderTier.BLUR.ordinal &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            renderNode != null && backdrop != null && canvas.isHardwareAccelerated
        ) {
            blurred = drawBlurredBackdrop(canvas, backdrop, w, h, renderTier)
        }

        val baseAlpha = when {
            blurred -> style.frostAlphaBlur
            backdrop != null && renderNode != null -> style.frostAlphaSample
            else -> style.frostAlphaFallback
        }

        if (style.adaptiveTint && backdrop != null) {
            sampleLuminance(backdrop, w, h)
        } else {
            currentAnimatedTint = null
            tintAnimator?.cancel()
        }

        val targetTint = if (style.adaptiveTint && adaptiveMode == AdaptiveMode.DARK) {
            0xFF1A1A1A.toInt()
        } else {
            style.tintColorArgb
        }

        val actualTint = currentAnimatedTint ?: targetTint
        if (currentAnimatedTint == null && style.adaptiveTint) {
            currentAnimatedTint = actualTint
        }

        val interactiveAlpha = if (isPressed && style.interactive) 0.15f else 0f
        tintPaint.color = withAlpha(actualTint, (baseAlpha + interactiveAlpha).coerceIn(0f, 1f))
        canvas.drawRoundRect(0f, 0f, w, h, radius, radius, tintPaint)

        if (style.sheen) {
            sheenPaint.shader = LinearGradient(
                0f, 0f, 0f, h,
                withAlpha(Color.WHITE, 0.5f), withAlpha(Color.WHITE, 0f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawRoundRect(0f, 0f, w, h, radius, radius, sheenPaint)
        }

        if (style.highlightEnabled) {
            val maxOffset = max(w, h)
            val dx = GlassSensorManager.currentRoll * maxOffset * 0.5f
            val dy = GlassSensorManager.currentPitch * maxOffset * 0.5f

            val interactiveHighlightIntensity = if (isPressed && style.interactive) 1.5f else 1f
            val alpha = (style.highlightIntensity * interactiveHighlightIntensity * 0.4f).coerceIn(0f, 1f)

            val cx = w / 2f + dx
            val cy = h / 2f + dy

            highlightPaint.shader = android.graphics.RadialGradient(
                cx, cy, maxOffset * 0.8f,
                intArrayOf(withAlpha(Color.WHITE, alpha), withAlpha(Color.WHITE, 0f)),
                null,
                Shader.TileMode.CLAMP
            )
            canvas.drawRoundRect(0f, 0f, w, h, radius, radius, highlightPaint)
        }
    }

    private fun sampleLuminance(backdrop: View, w: Float, h: Float) {
        val now = System.currentTimeMillis()
        if (now - lastSampleTime < 200) return
        lastSampleTime = now

        if (sampleBitmap == null) {
            sampleBitmap = android.graphics.Bitmap.createBitmap(4, 4, android.graphics.Bitmap.Config.ARGB_8888)
            sampleCanvas = Canvas(sampleBitmap!!)
        }

        host.getLocationInWindow(hostLocation)
        backdrop.getLocationInWindow(backdropLocation)
        val dx = (backdropLocation[0] - hostLocation[0]).toFloat()
        val dy = (backdropLocation[1] - hostLocation[1]).toFloat()

        val canvas = sampleCanvas!!
        val bmp = sampleBitmap!!

        canvas.save()
        canvas.scale(4f / w, 4f / h)
        canvas.translate(dx, dy)
        backdrop.draw(canvas)
        canvas.restore()

        var totalLum = 0f
        for (y in 0 until 4) {
            for (x in 0 until 4) {
                val color = bmp.getPixel(x, y)
                val r = Color.red(color)
                val g = Color.green(color)
                val b = Color.blue(color)
                totalLum += (0.2126f * r + 0.7152f * g + 0.0722f * b) / 255f
            }
        }
        val avgLum = totalLum / 16f
        val newMode = if (avgLum > 0.5f) AdaptiveMode.LIGHT else AdaptiveMode.DARK
        
        if (adaptiveMode != newMode) {
            adaptiveMode = newMode
            val targetColor = if (newMode == AdaptiveMode.DARK) 0xFF1A1A1A.toInt() else style.tintColorArgb
            val startColor = currentAnimatedTint ?: style.tintColorArgb

            tintAnimator?.cancel()
            tintAnimator = ValueAnimator.ofObject(ArgbEvaluator(), startColor, targetColor).apply {
                duration = 300
                addUpdateListener { animator ->
                    currentAnimatedTint = animator.animatedValue as Int
                    host.invalidate()
                }
                start()
            }
            
            // Notify host if it implements the listener pattern
            (host as? GlassLayout)?.onAdaptiveModeChanged(newMode)
        }
    }

    /** Starts the opt-in shader ripple at a point in host-local coordinates. */
    fun startTouchRipple(x: Float, y: Float) {
        if (style.touchRipple <= 0f ||
            GlassCapabilities.resolveRenderTier(style.renderTierOverride) != GlassRenderTier.SHADER
        ) return

        touchX = x
        touchY = y
        rippleAnimator?.cancel()
        rippleAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 550L
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                rippleProgress = it.animatedValue as Float
                host.invalidate()
            }
            start()
        }
    }

    @RequiresApi(31)
    private fun drawBlurredBackdrop(
        canvas: Canvas,
        backdrop: View,
        w: Float,
        h: Float,
        renderTier: GlassRenderTier,
    ): Boolean {
        val node = renderNode ?: return false
        host.getLocationInWindow(hostLocation)
        backdrop.getLocationInWindow(backdropLocation)
        val dx = (backdropLocation[0] - hostLocation[0]).toFloat()
        val dy = (backdropLocation[1] - hostLocation[1]).toFloat()

        node.setPosition(0, 0, w.toInt(), h.toInt())
        val radius = dp(style.blurRadiusDp).coerceAtLeast(1f)
        val useShader = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            renderTier == GlassRenderTier.SHADER &&
            (style.refraction > 0f || style.touchRipple > 0f)
        if (useShader) {
            node.setRenderEffect(shaderEffect(w, h, radius))
        } else {
            // CLAMP, not DECAL: the render node is sized to the host, so a DECAL blur fades to
            // transparent at the edges and leaves a dark fringe. CLAMP repeats the edge pixel.
            node.setRenderEffect(RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP))
        }
        val recording = node.beginRecording()
        try {
            recording.translate(dx, dy)
            backdrop.draw(recording)
        } finally {
            node.endRecording()
        }

        val saved = canvas.save()
        canvas.clipRoundRect(0f, 0f, w, h, cornerRadiusPx)
        canvas.drawRenderNode(node)
        canvas.restoreToCount(saved)
        return true
    }

    @RequiresApi(33)
    private fun shaderEffect(w: Float, h: Float, blurRadius: Float): RenderEffect {
        val renderer = runtimeShader ?: GlassRuntimeShader().also { runtimeShader = it }
        return renderer.renderEffect(
            width = w,
            height = h,
            cornerRadius = cornerRadiusPx,
            blurRadius = blurRadius,
            refraction = style.refraction,
            touchX = touchX.takeIf { it > 0f } ?: w / 2f,
            touchY = touchY.takeIf { it > 0f } ?: h / 2f,
            rippleProgress = rippleProgress,
            rippleStrength = style.touchRipple,
            maxDisplacement = dp(MAX_SHADER_DISPLACEMENT_DP),
        )
    }

    /** Draw the optional border. Call after drawing children. */
    fun drawBorder(canvas: Canvas) {
        val w = host.width.toFloat()
        val h = host.height.toFloat()
        if (w <= 0f || h <= 0f) return
        val stroke = dp(style.borderWidthDp)
        if (stroke <= 0f) return
        borderPaint.strokeWidth = stroke
        borderPaint.color = withAlpha(style.borderColorArgb, 0.7f)
        val inset = stroke / 2f
        val radius = cornerRadiusPx
        canvas.drawRoundRect(inset, inset, w - inset, h - inset, radius, radius, borderPaint)
    }

    private fun withAlpha(argb: Int, alpha: Float): Int {
        val a = (alpha.coerceIn(0f, 1f) * 255f).toInt()
        return (a shl 24) or (argb and 0x00FFFFFF)
    }

    private companion object {
        const val MAX_SHADER_DISPLACEMENT_DP = 12f
    }
}

private fun Canvas.clipRoundRect(left: Float, top: Float, right: Float, bottom: Float, radius: Float) {
    val path = android.graphics.Path().apply {
        addRoundRect(left, top, right, bottom, radius, radius, android.graphics.Path.Direction.CW)
    }
    clipPath(path)
}
