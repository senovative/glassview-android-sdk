package io.senovative.glassview.sample

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.senovative.glassview.core.GlassStyle
import io.senovative.glassview.sdk.compose.GlassButton
import io.senovative.glassview.sdk.compose.GlassTheme
import io.senovative.glassview.sdk.compose.glassBackdropSource
import io.senovative.glassview.sdk.compose.rememberGlassBackdrop
import io.senovative.glassview.sample.compose.ComposeExamplesActivity
import io.senovative.glassview.sample.compose.glassDemoBackground
import io.senovative.glassview.sample.xml.XmlExamplesActivity

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GlassTheme {
                Landing(
                    onXml = { startActivity(Intent(this, XmlExamplesActivity::class.java)) },
                    onCompose = { startActivity(Intent(this, ComposeExamplesActivity::class.java)) },
                )
            }
        }
    }
}

@Composable
private fun Landing(onXml: () -> Unit, onCompose: () -> Unit) {
    val backdrop = rememberGlassBackdrop()
    val buttonStyle = GlassStyle.Compact.copy(borderWidthDp = 0f)
    Box(modifier = Modifier.fillMaxSize()) {
        // Shared demo backdrop (gradient + light/dark regions) so the frosted buttons have
        // something to blur — identical to the XML & Compose example pages.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .glassBackdropSource(backdrop)
                .glassDemoBackground(),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(28.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "Liquid Glass for Android",
                color = Color.White,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "Frosted, translucent UI — RenderEffect on API 31+, translucent fallback below.",
                color = Color(0xE6FFFFFF),
                fontSize = 15.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 12.dp, bottom = 40.dp),
            )
            GlassButton(
                text = "Example in XML",
                onClick = onXml,
                backdrop = backdrop,
                style = buttonStyle,
                icon = Icons.AutoMirrored.Filled.ViewList,
                modifier = Modifier.padding(bottom = 16.dp),
            )
            GlassButton(
                text = "Example in Compose",
                onClick = onCompose,
                backdrop = backdrop,
                style = buttonStyle,
                icon = Icons.Filled.Brush,
            )
        }
    }
}

/** Preview of the landing screen. The live blur only renders on a device/emulator. */
@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun LandingPreview() {
    GlassTheme {
        Landing(onXml = {}, onCompose = {})
    }
}
