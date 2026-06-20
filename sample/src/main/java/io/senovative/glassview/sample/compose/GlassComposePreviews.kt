package io.senovative.glassview.sample.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.senovative.glassview.sdk.compose.GlassBottomNav
import io.senovative.glassview.sdk.compose.GlassButton
import io.senovative.glassview.sdk.compose.GlassCard
import io.senovative.glassview.sdk.compose.GlassContainer
import io.senovative.glassview.sdk.compose.GlassFloatingActionButton
import io.senovative.glassview.sdk.compose.GlassNavItem
import io.senovative.glassview.sdk.compose.GlassSearchBar
import io.senovative.glassview.sdk.compose.GlassSurface
import io.senovative.glassview.sdk.compose.GlassTheme

/**
 * `@Preview`s for the GlassView Compose components.
 *
 * Note: the real `RenderEffect` blur only renders on a device/emulator (API 31+). In the IDE
 * preview the surfaces fall back to a translucent frost (no live blur), which is expected.
 */

/** Sea-blue gradient backdrop so the frosted surfaces are visible in the preview. */
@Composable
private fun PreviewStage(content: @Composable BoxScope.() -> Unit) {
    GlassTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(Color(0xFF0A6EBD), Color(0xFF1593C9), Color(0xFF3FC1C9))))
                .padding(20.dp),
            contentAlignment = Alignment.Center,
            content = content,
        )
    }
}

@Preview(name = "Button", showBackground = true)
@Composable
private fun GlassButtonPreview() = PreviewStage {
    GlassButton(text = "Glass Button", onClick = {}, icon = Icons.Filled.Add)
}

@Preview(name = "Card", showBackground = true)
@Composable
private fun GlassCardPreview() = PreviewStage {
    GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
        Column {
            Text("Glass card", color = Color(0xFF0E2A3A), fontWeight = FontWeight.SemiBold)
            Text("Frosted surface with rounded corners.", color = Color(0xFF5B7180))
        }
    }
}

@Preview(name = "Surface", showBackground = true)
@Composable
private fun GlassSurfacePreview() = PreviewStage {
    GlassSurface(modifier = Modifier.fillMaxWidth(), cornerRadius = 28.dp) {
        Text("Plain GlassSurface", color = Color(0xFF0E2A3A), fontWeight = FontWeight.SemiBold)
    }
}

@Preview(name = "Search bar", showBackground = true)
@Composable
private fun GlassSearchBarPreview() = PreviewStage {
    GlassSearchBar(
        value = TextFieldValue("Search items"),
        onValueChange = {},
        modifier = Modifier.fillMaxWidth(),
    )
}

@Preview(name = "FAB", showBackground = true)
@Composable
private fun GlassFabPreview() = PreviewStage {
    GlassFloatingActionButton(icon = Icons.Filled.Add, onClick = {})
}

@Preview(name = "Morph container", showBackground = true, widthDp = 380)
@Composable
private fun GlassContainerPreview() = PreviewStage {
    GlassContainer(connectionDistance = 36.dp) {
        val first = Modifier.glassMorphElement("first")
        val second = Modifier.glassMorphElement("second")
        androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GlassButton(text = "Move", onClick = {}, modifier = first)
            GlassButton(text = "Together", onClick = {}, modifier = second)
        }
    }
}

@Preview(name = "Bottom nav (4 items)", showBackground = true, widthDp = 380)
@Composable
private fun GlassBottomNav4Preview() = PreviewStage {
    GlassBottomNav(
        items = listOf(
            GlassNavItem("Home", Icons.Filled.Home),
            GlassNavItem("Browse", Icons.Outlined.GridView),
            GlassNavItem("Search", Icons.Filled.Search),
            GlassNavItem("Profile", Icons.Filled.Person),
        ),
        selectedIndex = 0,
        onSelected = {},
    )
}

@Preview(name = "Bottom nav (5 items, raised center)", showBackground = true, widthDp = 380)
@Composable
private fun GlassBottomNav5Preview() = PreviewStage {
    GlassBottomNav(
        items = listOf(
            GlassNavItem("Home", Icons.Filled.Home),
            GlassNavItem("Browse", Icons.Outlined.GridView),
            GlassNavItem("Pay", Icons.Filled.Payments),
            GlassNavItem("Search", Icons.Filled.Search),
            GlassNavItem("Profile", Icons.Filled.Person),
        ),
        selectedIndex = 2,
        onSelected = {},
    )
}

@Preview(name = "Stacked components", showBackground = true, widthDp = 380, heightDp = 420)
@Composable
private fun GlassShowcasePreview() = PreviewStage {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        GlassSearchBar(value = TextFieldValue("Search"), onValueChange = {}, modifier = Modifier.fillMaxWidth())
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Glass card", color = Color(0xFF0E2A3A), fontWeight = FontWeight.SemiBold)
        }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            GlassButton(text = "Primary", onClick = {})
        }
    }
}
