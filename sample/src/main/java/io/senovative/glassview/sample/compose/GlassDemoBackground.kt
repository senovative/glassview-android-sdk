package io.senovative.glassview.sample.compose

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Sea-blue gradient shared across every demo page. */
val GlassDemoGradient = listOf(Color(0xFF0A6EBD), Color(0xFF1593C9), Color(0xFF3FC1C9))

/**
 * The shared demo backdrop: a sea-blue gradient with a **light** region (top-left) and a **dark**
 * region (bottom-right). Used by `MainActivity`, the Compose examples, and mirrored by the XML
 * `bg_glass_demo` drawable — so the light/dark areas (and thus the glass look + adaptive tint)
 * are identical on every page.
 */
fun Modifier.glassDemoBackground(): Modifier = drawBehind {
    // Diagonal sea-blue gradient (top-left → bottom-right) to match the XML drawable's 135° angle.
    drawRect(
        Brush.linearGradient(
            GlassDemoGradient,
            start = Offset.Zero,
            end = Offset(size.width, size.height),
        ),
    )
    // Light region — a 300dp circle anchored to the top-left corner (mirrors bg_glass_demo.xml,
    // whose 300dp oval has gravity top|start, i.e. its centre is one radius in from the corner).
    val lightRadius = 150.dp.toPx()
    drawCircle(
        color = Color(0x55FFFFFF),
        radius = lightRadius,
        center = Offset(lightRadius, lightRadius),
    )
    // Dark region — a 260dp circle anchored to the bottom-right corner.
    val darkRadius = 130.dp.toPx()
    drawCircle(
        color = Color(0x4408507D),
        radius = darkRadius,
        center = Offset(size.width - darkRadius, size.height - darkRadius),
    )
}
