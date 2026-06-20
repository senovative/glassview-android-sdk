package io.senovative.glassview.sdk.view

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.view.Gravity
import android.view.MenuInflater
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.Space
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.withStyledAttributes
import io.senovative.glassview.core.GlassStyle
import io.senovative.glassview.core.GlassTokens
import io.senovative.glassview.sdk.R

/**
 * A floating, frosted-glass bottom navigation bar (iOS-style): a rounded pill of icon + label
 * destinations. Overlay it on top of the scrolling content and point [backdropView] at that
 * content for a real backdrop blur on API 31+.
 *
 * **Raised center action:** with exactly **5** items the middle one (index 2) becomes a larger
 * circular button that floats above the bar — the classic center-action pattern. With fewer items
 * every destination is a regular cell.
 *
 * Supports **2..5** items; [setItems] throws otherwise.
 */
class GlassBottomNavigationView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : FrameLayout(context, attrs, defStyleAttr) {

    /** A single destination. */
    data class Item(val label: String, val iconRes: Int)

    private val density = resources.displayMetrics.density

    /** The frosted pill itself; the raised button is a sibling so it isn't clipped. */
    private val bar = GlassLayout(context, attrs, defStyleAttr).apply {
        glassStyle = resolveGlassStyle(context, attrs, GlassStyle.Floating)
    }

    private val row = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER
        val pad = (8 * density).toInt()
        setPadding(pad, pad, pad, pad)
    }

    private class Entry(val label: String, val icon: Drawable?)

    private var entries: List<Entry> = emptyList()
    private var centerActionIndex: Int = -1
    private var raisedButton: View? = null

    /** Invoked when a destination is tapped. */
    var onItemSelected: ((Int) -> Unit)? = null

    /** Currently selected destination index. */
    var selectedIndex: Int = 0
        set(value) {
            field = value
            updateSelection()
        }

    /** Visual configuration of the frosted bar; see [GlassStyle]. */
    var glassStyle: GlassStyle
        get() = bar.glassStyle
        set(value) {
            bar.glassStyle = value
        }

    /** Corner radius of the bar (in dp); see [GlassLayout.cornerRadiusDp]. */
    var cornerRadiusDp: Float
        get() = bar.cornerRadiusDp
        set(value) {
            bar.cornerRadiusDp = value
        }

    /** Content drawn behind the bar to be sampled and blurred (API 31+). */
    var backdropView: View?
        get() = bar.backdropView
        set(value) {
            bar.backdropView = value
        }

    init {
        clipChildren = false
        clipToPadding = false
        bar.addView(row, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        addView(bar, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.BOTTOM))

        // Items may also be declared in XML via app:glassMenu="@menu/…".
        context.withStyledAttributes(attrs, R.styleable.GlassBottomNav) {
            val menuRes = getResourceId(R.styleable.GlassBottomNav_glassMenu, 0)
            if (menuRes != 0) setMenu(menuRes)
        }
    }

    /** Replace the destinations shown in the bar. Requires 2..5 items. */
    fun setItems(newItems: List<Item>) {
        setEntries(newItems.map { Entry(it.label, ContextCompat.getDrawable(context, it.iconRes)) })
    }

    /**
     * Build the destinations from a menu resource — each menu item's `title` and `icon` become a
     * navigation entry. This is what `app:glassMenu` uses. Requires 2..5 items.
     */
    fun setMenu(menuRes: Int) {
        // PopupMenu needs a real window, which the layout preview (layoutlib) lacks — guard so the
        // component still renders in Android Studio's preview instead of erroring out.
        val inflated = runCatching {
            val menu = PopupMenu(context, this).menu
            MenuInflater(context).inflate(menuRes, menu)
            (0 until menu.size()).map { i ->
                val item = menu.getItem(i)
                Entry(item.title?.toString().orEmpty(), item.icon)
            }
        }.getOrNull()

        when {
            !inflated.isNullOrEmpty() -> setEntries(inflated)
            // Fallback so the bar still shows a representative shape in the IDE preview.
            isInEditMode -> setEntries(List(MAX_ITEMS) { Entry("Item", null) })
        }
    }

    private fun setEntries(newEntries: List<Entry>) {
        require(newEntries.size in MIN_ITEMS..MAX_ITEMS) {
            "GlassBottomNavigationView supports $MIN_ITEMS..$MAX_ITEMS items, but got ${newEntries.size}."
        }
        entries = newEntries
        val raised = newEntries.size == MAX_ITEMS
        centerActionIndex = if (raised) newEntries.size / 2 else -1

        row.removeAllViews()
        raisedButton?.let { removeView(it) }
        raisedButton = null

        val raise = (RAISE_DP * density).toInt()
        setPadding(0, if (raised) raise else 0, 0, 0)

        newEntries.forEachIndexed { index, entry ->
            val cell = if (index == centerActionIndex) buildCenterSlot(entry, index) else buildItemView(entry, index)
            row.addView(cell, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        }

        if (raised) {
            val size = (RAISED_SIZE_DP * density).toInt()
            val button = buildRaisedButton(newEntries[centerActionIndex], centerActionIndex)
            raisedButton = button
            addView(
                button,
                LayoutParams(size, size, Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply { topMargin = -raise },
            )
        }
        updateSelection()
    }

    private fun buildItemView(entry: Entry, index: Int): LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        val padV = (8 * density).toInt()
        setPadding(0, padV, 0, padV)
        background = GradientDrawable().apply {
            cornerRadius = 16 * density
            setColor(Color.TRANSPARENT)
        }
        val iconSize = (24 * density).toInt()
        addView(ImageView(context).apply {
            setImageDrawable(entry.icon)
            tag = TAG_ICON
        }, LinearLayout.LayoutParams(iconSize, iconSize))
        addView(TextView(context).apply {
            text = entry.label
            textSize = 12f
            gravity = Gravity.CENTER
            tag = TAG_LABEL
        })
        isClickable = true
        setOnClickListener {
            selectedIndex = index
            onItemSelected?.invoke(index)
        }
    }

    /** Label-only slot left in the bar for the raised center button to float over. */
    private fun buildCenterSlot(entry: Entry, index: Int): LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        val padV = (8 * density).toInt()
        setPadding(0, padV, 0, padV)
        val iconSize = (24 * density).toInt()
        addView(Space(context), LinearLayout.LayoutParams(iconSize, iconSize)) // keeps labels aligned
        addView(TextView(context).apply {
            text = entry.label
            textSize = 12f
            gravity = Gravity.CENTER
            tag = TAG_LABEL
        })
        isClickable = true
        setOnClickListener {
            selectedIndex = index
            onItemSelected?.invoke(index)
        }
    }

    private fun buildRaisedButton(entry: Entry, index: Int): View {
        val container = FrameLayout(context).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(GlassTokens.SEA_BLUE)
                setStroke((2 * density).toInt(), RING_COLOR)
            }
            elevation = 10 * density
            isClickable = true
            setOnClickListener {
                selectedIndex = index
                onItemSelected?.invoke(index)
            }
        }
        val iconSize = (28 * density).toInt()
        container.addView(ImageView(context).apply {
            setImageDrawable(entry.icon)
            setColorFilter(GlassTokens.WHITE)
        }, LayoutParams(iconSize, iconSize, Gravity.CENTER))
        return container
    }

    private fun updateSelection() {
        for (i in 0 until row.childCount) {
            val cell = row.getChildAt(i) as? LinearLayout ?: continue
            val selected = i == selectedIndex
            val tint = if (selected) GlassTokens.SEA_BLUE else GlassTokens.ON_GLASS_MUTED
            cell.findViewWithTag<ImageView>(TAG_ICON)?.setColorFilter(tint)
            cell.findViewWithTag<TextView>(TAG_LABEL)?.setTextColor(tint)
            (cell.background as? GradientDrawable)?.setColor(
                if (selected) (0x24000000 or (GlassTokens.SEA_BLUE and 0x00FFFFFF)) else Color.TRANSPARENT,
            )
        }
        // The raised button stays emphasized; deepen its fill when it is the selected destination.
        (raisedButton?.background as? GradientDrawable)?.setColor(
            if (selectedIndex == centerActionIndex) GlassTokens.SEA_BLUE_DARK else GlassTokens.SEA_BLUE,
        )
    }

    private companion object {
        const val TAG_ICON = "glass_nav_icon"
        const val TAG_LABEL = "glass_nav_label"
        const val MIN_ITEMS = 2
        const val MAX_ITEMS = 5
        const val RAISE_DP = 22f
        const val RAISED_SIZE_DP = 56f
        const val RING_COLOR = 0x8CFFFFFF.toInt() // white @ ~55% for a subtle rim
    }
}
