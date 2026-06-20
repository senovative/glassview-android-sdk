package io.senovative.glassview.sdk.compose

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import io.senovative.glassview.core.GlassTokens

/** Sea-blue / white Material 3 color scheme used across the GlassView Compose demos. */
val GlassColorScheme = lightColorScheme(
    primary = Color(GlassTokens.SEA_BLUE),
    onPrimary = Color(GlassTokens.WHITE),
    primaryContainer = Color(GlassTokens.SEA_BLUE_DARK),
    secondary = Color(GlassTokens.WHITE),
    onSecondary = Color(GlassTokens.SEA_BLUE),
    background = Color(GlassTokens.SEA_BLUE),
    surface = Color(GlassTokens.WHITE),
    onSurface = Color(GlassTokens.ON_GLASS),
    onSurfaceVariant = Color(GlassTokens.ON_GLASS_MUTED),
)

/**
 * Applies the GlassView Material 3 theme (sea blue primary, white secondary). Wrap your glass
 * UI in this so components such as [GlassButton] and [GlassBottomNav] pick up the right accents.
 */
@Composable
fun GlassTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = GlassColorScheme, content = content)
}
