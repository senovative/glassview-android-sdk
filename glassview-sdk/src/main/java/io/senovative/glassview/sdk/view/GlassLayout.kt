package io.senovative.glassview.sdk.view

import android.content.Context
import android.graphics.Canvas
import android.graphics.Outline
import android.util.AttributeSet
import android.view.View
import android.view.ViewOutlineProvider
import android.view.MotionEvent
import android.widget.FrameLayout
import io.senovative.glassview.core.GlassStyle
import io.senovative.glassview.sdk.core.GlassSensorManager

/**
 * The core XML/View Liquid Glass surface — a [FrameLayout] that renders a frosted-glass background
 * behind whatever children you put in it. This is the "layout view biasa" of the View API and the
 * base class for the other glass widgets.
 *
 * Usage:
 * ```
 * <io.senovative.glassview.sdk.view.GlassLayout
 *     android:layout_width="match_parent"
 *     android:layout_height="wrap_content"
 *     app:glassPreset="floating" />
 * ```
 * Then, for a real backdrop blur on API 31+, point it at the content scrolling behind it:
 * ```
 * glassLayout.backdropView = recyclerView
 * ```
 */
open class GlassLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : FrameLayout(context, attrs, defStyleAttr) {

    protected val engine = GlassBlurEngine(this)
    private val sensorListener = { invalidate() }
    private var isSensorAttached = false

    /** Visual configuration; see [GlassStyle]. */
    var glassStyle: GlassStyle
        get() = engine.style
        set(value) {
            val oldHighlight = engine.style.highlightEnabled
            engine.style = value
            invalidateOutline()
            if (isAttachedToWindow) {
                if (value.highlightEnabled && !oldHighlight) {
                    GlassSensorManager.addViewListener(context, sensorListener)
                    isSensorAttached = true
                } else if (!value.highlightEnabled && oldHighlight) {
                    GlassSensorManager.removeViewListener(sensorListener)
                    isSensorAttached = false
                }
            }
        }

    /** Content drawn behind this surface to be sampled and blurred (API 31+). */
    var backdropView: View?
        get() = engine.backdropView
        set(value) {
            engine.backdropView = value
        }

    /**
     * Convenience for the corner radius (in dp). Updates [glassStyle] and re-clips the outline,
     * so it can be changed dynamically at runtime (e.g. `card.cornerRadiusDp = 32f`).
     */
    var cornerRadiusDp: Float
        get() = engine.style.cornerRadiusDp
        set(value) {
            glassStyle = engine.style.copy(cornerRadiusDp = value)
        }

    init {
        setWillNotDraw(false)
        engine.style = resolveGlassStyle(context, attrs, defaultStyle())
        clipToOutline = true
        outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                outline.setRoundRect(0, 0, view.width, view.height, engine.cornerRadiusPx)
            }
        }
    }

    /** Overridden by subclasses to seed a different preset (e.g. compact for buttons). */
    protected open fun defaultStyle(): GlassStyle = GlassStyle.Default

    /** Listener for when the adaptive tint mode changes (e.g. background becomes dark). */
    var onAdaptiveModeChangeListener: ((io.senovative.glassview.core.AdaptiveMode) -> Unit)? = null

    /** If true, standard TextViews inside this layout will automatically flip their text color to maintain legibility. */
    var autoUpdateChildTextColors: Boolean = true

    internal fun onAdaptiveModeChanged(mode: io.senovative.glassview.core.AdaptiveMode) {
        onAdaptiveModeChangeListener?.invoke(mode)
        if (autoUpdateChildTextColors) {
            updateChildTextColors(this, mode)
        }
    }

    private fun updateChildTextColors(view: View, mode: io.senovative.glassview.core.AdaptiveMode) {
        if (view is android.widget.TextView) {
            val color = if (mode == io.senovative.glassview.core.AdaptiveMode.DARK) android.graphics.Color.WHITE else io.senovative.glassview.core.GlassTokens.ON_GLASS
            view.setTextColor(color)
        } else if (view is android.view.ViewGroup) {
            for (i in 0 until view.childCount) {
                updateChildTextColors(view.getChildAt(i), mode)
            }
        }
    }

    private val vibrancyPaint = android.graphics.Paint()

    override fun dispatchDraw(canvas: Canvas) {
        engine.drawBackground(canvas)
        
        if (glassStyle.vibrancy && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            vibrancyPaint.blendMode = if (engine.adaptiveMode == io.senovative.glassview.core.AdaptiveMode.DARK) {
                android.graphics.BlendMode.PLUS
            } else {
                android.graphics.BlendMode.MULTIPLY
            }
            val saved = canvas.saveLayer(0f, 0f, width.toFloat(), height.toFloat(), vibrancyPaint)
            super.dispatchDraw(canvas)
            canvas.restoreToCount(saved)
        } else {
            super.dispatchDraw(canvas)
        }
        
        engine.drawBorder(canvas)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (glassStyle.highlightEnabled) {
            GlassSensorManager.addViewListener(context, sensorListener)
            isSensorAttached = true
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        if (isSensorAttached) {
            GlassSensorManager.removeViewListener(sensorListener)
            isSensorAttached = false
        }
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        val handlesTouch = glassStyle.interactive || glassStyle.touchRipple > 0f
        if (handlesTouch) {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    engine.startTouchRipple(event.x, event.y)
                    if (glassStyle.interactive) {
                        engine.isPressed = true
                        animate().scaleX(0.97f).scaleY(0.97f).setDuration(150).start()
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (glassStyle.interactive) {
                        engine.isPressed = false
                        animate().scaleX(1f).scaleY(1f).setDuration(150).start()
                    }
                }
            }
        }
        return super.dispatchTouchEvent(event)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val handled = super.onTouchEvent(event)
        val handlesTouch = glassStyle.interactive || glassStyle.touchRipple > 0f
        if (handlesTouch && event.actionMasked == MotionEvent.ACTION_UP) performClick()
        // Keep receiving the gesture when this is a plain GlassLayout with no clickable child.
        return handled || handlesTouch
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }
}
