package io.senovative.glassview.sample.compose

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.senovative.glassview.core.GlassStyle
import io.senovative.glassview.core.GlassTokens
import io.senovative.glassview.sample.DemoItem
import io.senovative.glassview.sample.MockData
import io.senovative.glassview.sdk.compose.GlassBottomNav
import io.senovative.glassview.sdk.compose.GlassButton
import io.senovative.glassview.sdk.compose.GlassCard
import io.senovative.glassview.sdk.compose.GlassFloatingActionButton
import io.senovative.glassview.sdk.compose.GlassNavItem
import io.senovative.glassview.sdk.compose.GlassSearchBar
import io.senovative.glassview.sdk.compose.GlassSurface
import io.senovative.glassview.sdk.compose.GlassTheme
import io.senovative.glassview.sdk.compose.glassBackdropSource
import io.senovative.glassview.sdk.compose.rememberGlassBackdrop

/** Full Compose-based showcase of every GlassView component over a long, scrollable backdrop. */
class ComposeExamplesActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { GlassTheme { ComposeExamples() } }
    }
}

@Composable
private fun ComposeExamples() {
    val context = LocalContext.current
    val backdrop = rememberGlassBackdrop()
    var query by remember { mutableStateOf(TextFieldValue("")) }
    var selectedTab by remember { mutableIntStateOf(0) }

    // Filter the demo rows by the floating glass search field.
    val filteredItems = remember(query.text) {
        val q = query.text.trim()
        if (q.isEmpty()) {
            MockData.items
        } else {
            MockData.items.filter {
                it.title.contains(q, ignoreCase = true) || it.subtitle.contains(q, ignoreCase = true)
            }
        }
    }

    // Five items → the middle one ("Pay") becomes a raised, floating center action button.
    val navItems = listOf(
        GlassNavItem("Home", Icons.Filled.Home),
        GlassNavItem("Browse", Icons.Outlined.GridView),
        GlassNavItem("Pay", Icons.Filled.Payments),
        GlassNavItem("Search", Icons.Filled.Search),
        GlassNavItem("Profile", Icons.Filled.Person),
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // Scrolling content — recorded as the backdrop the glass surfaces blur.
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .glassBackdropSource(backdrop)
                .glassDemoBackground(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 96.dp, bottom = 170.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                // Plain glass layout + button row. NOTE: surfaces *inside* the backdrop source
                // must NOT sample the backdrop (that would recurse) — they render as translucent
                // frost. Only the floating overlays below sample & blur this scrolling content.
                GlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 28.dp, // per-component radius override
                    contentPadding = PaddingValues(20.dp),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Plain GlassSurface", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text(
                            "A frosted panel you can drop any content into.",
                            fontSize = 14.sp,
                            modifier = Modifier.padding(top = 6.dp, bottom = 14.dp),
                            color = Color(GlassTokens.ON_GLASS_MUTED)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            GlassButton(
                                text = "Primary",
                                onClick = {},
                                style = GlassStyle.Compact,
                            )
                            GlassButton(
                                text = "Secondary",
                                onClick = {},
                                style = GlassStyle.Compact,
                            )
                        }
                    }
                }
            }
            items(filteredItems) { item -> DemoCard(item) }
        }

        // Floating search field pinned on top.
        GlassSearchBar(
            value = query,
            onValueChange = { query = it },
            backdrop = backdrop,
            placeholder = "Search items",
            style = GlassStyle.Floating.copy(refraction = 0.65f),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        )

        // Floating action button above the nav.
        GlassFloatingActionButton(
            icon = Icons.Filled.Add,
            onClick = {},
            backdrop = backdrop,
            contentDescription = "Add",
            style = GlassStyle.Compact.copy(
                interactive = true,
                refraction = 0.8f,
                touchRipple = 0.9f,
            ),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 24.dp, bottom = 110.dp),
        )

        // Floating bottom navigation.
        GlassBottomNav(
            items = navItems,
            selectedIndex = selectedTab,
            onSelected = { index ->
                selectedTab = index
                Toast.makeText(context, "Tab: ${navItems[index].label}", Toast.LENGTH_SHORT).show()
            },
            backdrop = backdrop,
            style = GlassStyle.Floating.copy(
                refraction = 0.7f,
                touchRipple = 0.55f,
            ),
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun DemoCard(item: DemoItem) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        // List rows keep only the cheap interactive press. Heavy per-row effects (adaptiveTint /
        // highlight sampling) would run for every visible card — see the floating surfaces & header
        // for those instead.
        style = GlassStyle.Default.copy(interactive = true)
    ) {
        Column {
            Text(item.title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text(
                item.subtitle,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 4.dp),
                color = Color(GlassTokens.ON_GLASS_MUTED)
            )
        }
    }
}

/** Full-screen preview of the Compose showcase. The live blur only renders on a device/emulator. */
@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun ComposeExamplesPreview() {
    GlassTheme { ComposeExamples() }
}
