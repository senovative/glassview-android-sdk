package io.senovative.glassview.sdk.compose

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.animation.animateColorAsState
import io.senovative.glassview.core.AdaptiveMode
import io.senovative.glassview.core.GlassTokens
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.senovative.glassview.core.GlassStyle

/**
 * Returns this style with its corner radius overridden by [cornerRadius] when it is specified;
 * otherwise the style is returned unchanged. Lets components expose a convenient `cornerRadius`
 * parameter without forcing callers to build a whole [GlassStyle].
 */
internal fun GlassStyle.withCornerRadius(cornerRadius: Dp): GlassStyle =
    if (cornerRadius == Dp.Unspecified) this else copy(cornerRadiusDp = cornerRadius.value)

/**
 * A plain Liquid Glass container — the "layout view biasa" of the Compose API. Use it to wrap
 * arbitrary content on a frosted surface.
 *
 * @param cornerRadius optional corner radius; overrides [GlassStyle.cornerRadiusDp] when set.
 * @param shape custom outline; when provided it takes precedence over [cornerRadius].
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    style: GlassStyle = GlassStyle.Default,
    backdrop: GlassBackdrop? = null,
    cornerRadius: Dp = Dp.Unspecified,
    shape: Shape = RoundedCornerShape(style.withCornerRadius(cornerRadius).cornerRadiusDp.dp),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable () -> Unit,
) {
    var adaptiveMode by remember { mutableStateOf(AdaptiveMode.UNKNOWN) }
    val contentColor by animateColorAsState(
        targetValue = when {
            !style.adaptiveTint -> Color(GlassTokens.ON_GLASS)
            adaptiveMode == AdaptiveMode.DARK -> Color.White
            else -> Color(GlassTokens.ON_GLASS)
        },
        label = "glass_content_color"
    )

    Box(
        modifier = modifier
            .glass(
                style = style.withCornerRadius(cornerRadius), 
                backdrop = backdrop, 
                shape = shape,
                onAdaptiveModeChange = { adaptiveMode = it }
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
    ) { 
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            val vibrancyModifier = if (style.vibrancy) Modifier.graphicsLayer {
                compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
                blendMode = if (adaptiveMode == AdaptiveMode.DARK) BlendMode.Plus else BlendMode.Multiply 
            } else Modifier
            Box(modifier = vibrancyModifier) {
                content()
            }
        }
    }
}

/**
 * A frosted-glass card. Same as [GlassSurface] but with comfortable default padding.
 *
 * @param cornerRadius optional corner radius; overrides [GlassStyle.cornerRadiusDp] when set.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    style: GlassStyle = GlassStyle.Default,
    backdrop: GlassBackdrop? = null,
    cornerRadius: Dp = Dp.Unspecified,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable () -> Unit,
) {
    val effective = style.withCornerRadius(cornerRadius)
    var adaptiveMode by remember { mutableStateOf(AdaptiveMode.UNKNOWN) }
    val contentColor by animateColorAsState(
        targetValue = when {
            !style.adaptiveTint -> Color(GlassTokens.ON_GLASS)
            adaptiveMode == AdaptiveMode.DARK -> Color.White
            else -> Color(GlassTokens.ON_GLASS)
        },
        label = "glass_content_color"
    )

    Box(
        modifier = modifier.glass(
            style = effective,
            backdrop = backdrop,
            shape = RoundedCornerShape(effective.cornerRadiusDp.dp),
            onAdaptiveModeChange = { adaptiveMode = it }
        ),
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            val vibrancyModifier = if (style.vibrancy) Modifier.graphicsLayer {
                compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
                blendMode = if (adaptiveMode == AdaptiveMode.DARK) BlendMode.Plus else BlendMode.Multiply 
            } else Modifier
            Box(Modifier.padding(contentPadding).then(vibrancyModifier)) { content() }
        }
    }
}

/**
 * A frosted-glass button: a rounded pill that shows the content behind it through the blur.
 * Text and the optional leading [icon] use the theme primary (sea blue) so they stay legible.
 *
 * @param cornerRadius optional corner radius; overrides [GlassStyle.cornerRadiusDp] when set.
 */
@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: GlassStyle = GlassStyle.Compact,
    backdrop: GlassBackdrop? = null,
    cornerRadius: Dp = Dp.Unspecified,
    icon: ImageVector? = null,
) {
    val effective = style.withCornerRadius(cornerRadius)
    val shape = RoundedCornerShape(effective.cornerRadiusDp.dp)
    val interaction = remember { MutableInteractionSource() }
    
    var adaptiveMode by remember { mutableStateOf(AdaptiveMode.UNKNOWN) }
    val accent = MaterialTheme.colorScheme.primary
    val contentColor by animateColorAsState(
        targetValue = when {
            !style.adaptiveTint -> accent
            adaptiveMode == AdaptiveMode.DARK -> Color.White
            else -> accent
        },
        label = "glass_content_color"
    )

    val vibrancyModifier = if (style.vibrancy) Modifier.graphicsLayer {
        compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
        blendMode = if (adaptiveMode == AdaptiveMode.DARK) BlendMode.Plus else BlendMode.Multiply 
    } else Modifier

    Row(
        modifier = modifier
            .clip(shape)
            .glass(style = effective, backdrop = backdrop, shape = shape, onAdaptiveModeChange = { adaptiveMode = it })
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 14.dp)
            .then(vibrancyModifier),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(20.dp))
        }
        Text(text = text, style = MaterialTheme.typography.labelLarge, color = contentColor)
    }
}

/** A circular frosted-glass floating action button. */
@Composable
fun GlassFloatingActionButton(
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: GlassStyle = GlassStyle.Compact,
    backdrop: GlassBackdrop? = null,
    contentDescription: String? = null,
) {
    // A FAB is a circle: pin the corner radius to half its (square) size so the refraction/ripple
    // shader's rounded-rect SDF matches the circular clip. This mirrors the XML FAB, which does the
    // same in onSizeChanged — without it the shader uses the preset's 18dp radius and draws a
    // mismatched rim, making the Compose FAB look different from the XML one.
    val fabSize = 56.dp
    val circleStyle = style.copy(cornerRadiusDp = fabSize.value / 2f)
    val interaction = remember { MutableInteractionSource() }
    var adaptiveMode by remember { mutableStateOf(AdaptiveMode.UNKNOWN) }
    val accent = MaterialTheme.colorScheme.primary
    val contentColor by animateColorAsState(
        targetValue = when {
            !style.adaptiveTint -> accent
            adaptiveMode == AdaptiveMode.DARK -> Color.White
            else -> accent
        },
        label = "glass_content_color"
    )
    val vibrancyModifier = if (style.vibrancy) Modifier.graphicsLayer {
        compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
        blendMode = if (adaptiveMode == AdaptiveMode.DARK) BlendMode.Plus else BlendMode.Multiply
    } else Modifier

    Box(
        modifier = modifier
            .size(fabSize)
            .clip(CircleShape)
            .glass(style = circleStyle, backdrop = backdrop, shape = CircleShape, onAdaptiveModeChange = { adaptiveMode = it })
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = contentDescription,
            tint = contentColor,
            modifier = Modifier.size(26.dp).then(vibrancyModifier),
        )
    }
}

/**
 * A floating frosted-glass search field. Intended to be overlaid at the top of a screen so the
 * scrolling content blurs behind it.
 */
@Composable
fun GlassSearchBar(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search",
    style: GlassStyle = GlassStyle.Floating,
    backdrop: GlassBackdrop? = null,
    cornerRadius: Dp = Dp.Unspecified,
) {
    val effective = style.withCornerRadius(cornerRadius)
    val shape = RoundedCornerShape(effective.cornerRadiusDp.dp)
    
    var adaptiveMode by remember { mutableStateOf(AdaptiveMode.UNKNOWN) }
    val primaryAccent = MaterialTheme.colorScheme.primary
    val textVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val textMain = MaterialTheme.colorScheme.onSurface
    
    val contentColorPrimary by animateColorAsState(
        targetValue = if (style.adaptiveTint && adaptiveMode == AdaptiveMode.DARK) Color.White else primaryAccent,
        label = "glass_content_primary"
    )
    val contentColorVariant by animateColorAsState(
        targetValue = if (style.adaptiveTint && adaptiveMode == AdaptiveMode.DARK) Color.White.copy(alpha = 0.7f) else textVariant,
        label = "glass_content_variant"
    )
    val contentColorText by animateColorAsState(
        targetValue = if (style.adaptiveTint && adaptiveMode == AdaptiveMode.DARK) Color.White else textMain,
        label = "glass_content_text"
    )
    val vibrancyModifier = if (style.vibrancy) Modifier.graphicsLayer {
        compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
        blendMode = if (adaptiveMode == AdaptiveMode.DARK) BlendMode.Plus else BlendMode.Multiply 
    } else Modifier

    Row(
        modifier = modifier
            .clip(shape)
            .glass(style = effective, backdrop = backdrop, shape = shape, onAdaptiveModeChange = { adaptiveMode = it })
            .padding(horizontal = 18.dp, vertical = 14.dp)
            .then(vibrancyModifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            Icons.Default.Search,
            contentDescription = null,
            tint = contentColorPrimary,
            modifier = Modifier.size(22.dp),
        )
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.text.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyLarge,
                    color = contentColorVariant,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = LocalTextStyle.current.copy(color = contentColorText),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(contentColorPrimary),
            )
        }
    }
}
