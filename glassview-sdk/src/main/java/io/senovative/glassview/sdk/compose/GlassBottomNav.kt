package io.senovative.glassview.sdk.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.senovative.glassview.core.AdaptiveMode
import io.senovative.glassview.core.GlassStyle

/** A bottom nav must have at least this many destinations. */
private const val MIN_NAV_ITEMS = 2

/** When a nav has exactly this many items, the middle one becomes a raised floating button. */
private const val RAISED_CENTER_COUNT = 5

/** A bottom nav supports at most this many destinations. */
private const val MAX_NAV_ITEMS = RAISED_CENTER_COUNT

/** A single destination in a [GlassBottomNav]. */
data class GlassNavItem(val label: String, val icon: ImageVector)

/**
 * A floating, frosted-glass bottom navigation bar (iOS-style): a rounded pill that hovers above
 * the content. Supply a [backdrop] (and mark the scrolling content with [glassBackdropSource])
 * to get a real backdrop blur on Android 12+, with a translucent fallback below.
 *
 * **Raised center action:** when there are exactly **5** items, the middle one (index 2) is
 * promoted to a larger circular button that floats above the bar — the classic center-action
 * pattern. With fewer than 5 items every destination is a regular cell.
 *
 * Overlay it on top of the content — do not reserve layout space — so there is something behind
 * it to blur. Use [LocalGlassNavInset] to pad the content's bottom so it can scroll fully clear.
 */
@Composable
fun GlassBottomNav(
    items: List<GlassNavItem>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    style: GlassStyle = GlassStyle.Floating,
    backdrop: GlassBackdrop? = null,
    cornerRadius: Dp = Dp.Unspecified,
) {
    require(items.size in MIN_NAV_ITEMS..MAX_NAV_ITEMS) {
        "GlassBottomNav supports $MIN_NAV_ITEMS..$MAX_NAV_ITEMS items, but got ${items.size}."
    }
    val effective = style.withCornerRadius(cornerRadius)
    val shape = RoundedCornerShape(effective.cornerRadiusDp.dp)
    val raised = items.size == RAISED_CENTER_COUNT
    val centerIndex = items.size / 2

    var adaptiveMode by remember { mutableStateOf(AdaptiveMode.UNKNOWN) }
    val vibrancyModifier = if (style.vibrancy) Modifier.graphicsLayer { 
        blendMode = if (adaptiveMode == AdaptiveMode.DARK) BlendMode.Plus else BlendMode.Multiply 
    } else Modifier

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .shadow(elevation = 18.dp, shape = shape, clip = false)
                .glass(style = effective, backdrop = backdrop, shape = shape, onAdaptiveModeChange = { adaptiveMode = it })
                .padding(horizontal = 8.dp, vertical = 8.dp)
                .then(vibrancyModifier),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEachIndexed { index, item ->
                if (raised && index == centerIndex) {
                    // Reserve the slot and align the label; the floating button sits above it.
                    CenterNavSlot(
                        item = item,
                        selected = index == selectedIndex,
                        onClick = { onSelected(index) },
                        adaptiveMode = if (style.adaptiveTint) adaptiveMode else AdaptiveMode.UNKNOWN,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    GlassNavButton(
                        item = item,
                        selected = index == selectedIndex,
                        onClick = { onSelected(index) },
                        adaptiveMode = if (style.adaptiveTint) adaptiveMode else AdaptiveMode.UNKNOWN,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        if (raised) {
            RaisedCenterButton(
                item = items[centerIndex],
                selected = selectedIndex == centerIndex,
                onClick = { onSelected(centerIndex) },
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }
    }
}

/** The label-only slot left in the bar for the raised center button to float over. */
@Composable
private fun CenterNavSlot(
    item: GlassNavItem,
    selected: Boolean,
    onClick: () -> Unit,
    adaptiveMode: AdaptiveMode = AdaptiveMode.UNKNOWN,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Spacer(Modifier.size(24.dp)) // placeholder matching a normal item's icon, keeps labels aligned
        val unselectedColor = if (adaptiveMode == AdaptiveMode.DARK) Color.White.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant
        val selectedColor = if (adaptiveMode == AdaptiveMode.DARK) Color.White else MaterialTheme.colorScheme.primary
        Text(
            text = item.label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) selectedColor else unselectedColor,
        )
    }
}

/** The large, primary-filled circular button that floats above the center of a 5-item bar. */
@Composable
private fun BoxScope.RaisedCenterButton(
    item: GlassNavItem,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val container = MaterialTheme.colorScheme.primary
    Box(
        modifier = modifier
            .offset(y = (-22).dp) // rise above the top edge of the bar
            .size(56.dp)
            .shadow(elevation = 14.dp, shape = CircleShape, clip = false)
            .clip(CircleShape)
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else container)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            item.icon,
            contentDescription = item.label,
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(28.dp),
        )
    }
}

@Composable
private fun GlassNavButton(
    item: GlassNavItem,
    selected: Boolean,
    onClick: () -> Unit,
    adaptiveMode: AdaptiveMode = AdaptiveMode.UNKNOWN,
    modifier: Modifier = Modifier,
) {
    val unselectedColor = if (adaptiveMode == AdaptiveMode.DARK) Color.White.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant
    val selectedColor = if (adaptiveMode == AdaptiveMode.DARK) Color.White else MaterialTheme.colorScheme.primary
    val tint = if (selected) selectedColor else unselectedColor
    val interaction = remember { MutableInteractionSource() }
    // Highlight wraps the whole item (icon + label), matching the XML GlassBottomNavigationView.
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else Color.Transparent)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(item.icon, contentDescription = item.label, tint = tint, modifier = Modifier.size(24.dp))
        Text(text = item.label, style = MaterialTheme.typography.labelMedium, color = tint)
    }
}
