# GlassView — Liquid Glass UI for Android

[![](https://jitpack.io/v/senovative/glassview.svg)](https://jitpack.io/#senovative/glassview)
[![API](https://img.shields.io/badge/API-24%2B-blue.svg)](https://android-arsenal.com/api?level=24)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

iOS-style **Liquid Glass** — frosted, translucent, blurred-backdrop UI components for Android, in
**both XML/View and Jetpack Compose** flavours, from a single SDK.

- **API 31+** → real Gaussian blur via `RenderEffect`; the content behind the glass shows through.
- **API 33+** → optional AGSL edge refraction and touch-ripple displacement.
- **Below API 31** → a more opaque translucent fallback, so surfaces stay legible everywhere.
- **No third-party rendering engine** — Android framework, AndroidX, Material, and Compose only.
- **Tilt Highlight & Interactive Press** — responds to device orientation and touch for a true liquid feel.
- **Adaptive Tint & Vibrancy** — glass surfaces and text colors automatically adapt to the lightness/darkness of the backdrop.
- **Theme:** primary = sea blue, secondary = white (fully customizable via `GlassStyle`).

> Components: button, card, floating search bar, floating action button, floating bottom
> navigation, plain glass layout, and a Compose morph container.

**Current status:** phases 1–3 are implemented. The SDK is borderless and neutral by default;
highlight, adaptive tint, vibrancy, refraction, ripple, and morphing are explicit opt-ins.

---

## Table of contents

- [Install (JitPack)](#install-jitpack)
- [Quick start](#quick-start)
- [Compose tutorial](#compose-tutorial)
- [XML / View tutorial](#xml--view-tutorial)
- [Styling with `GlassStyle`](#styling-with-glassstyle)
- [Effects cookbook](#effects-cookbook)
- [How the blur works (and one rule to remember)](#how-the-blur-works)
- [Sample app](#sample-app)
- [Testing](#testing)
- [Requirements](#requirements)
- [Contributing and security](#contributing-and-security)
- [Releasing (for maintainers)](#releasing-for-maintainers)
- [License](#license)

---

## Install (JitPack)

**1. Add the JitPack repository** in `settings.gradle.kts`:

```kotlin
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://jitpack.io") } // <- add this
    }
}
```

**2. Add the dependency** in your app/module `build.gradle.kts`. Replace `version` with a released
version (for example `1.0.0`) or a commit hash:

```kotlin
dependencies {
    implementation("com.github.senovative.glassview-android-sdk:glassview-sdk:<version>")
}
```

> This is a multi-module project, so JitPack serves each module separately. `glassview-sdk` pulls in
> `core` transitively — you don't need to add `core` yourself. (If you only want the tokens/styles,
> you *can* depend on `com.github.senovative.glassview:core:TAG` alone.)

`glassview-sdk` exposes the Compose BOM and Compose libraries used by its public API. Its XML/View
components use Android framework views, so they do not force AppCompat, Material View, RecyclerView,
or ConstraintLayout onto consuming applications.

### Or use it as a local module

Clone the repo and include the modules directly:

```bash
git clone https://github.com/senovative/glassview-android-sdk.git
```

```kotlin
// settings.gradle.kts
include(":core", ":glassview-sdk")

// app/build.gradle.kts
implementation(project(":glassview-sdk"))
```

Common Compose imports:

```kotlin
import io.senovative.glassview.core.GlassRenderTier
import io.senovative.glassview.core.GlassStyle
import io.senovative.glassview.sdk.compose.*
```

---

## Quick start

The whole idea: mark the **content you want to see through the glass** as the *backdrop source*,
then overlay **glass surfaces** that sample and blur it.

```kotlin
// Compose
val backdrop = rememberGlassBackdrop()
Box(Modifier.fillMaxSize()) {
    LazyColumn(Modifier.glassBackdropSource(backdrop)) { /* your content */ }
    GlassBottomNav(items, selected, onSelected = { selected = it },
        backdrop = backdrop, modifier = Modifier.align(Alignment.BottomCenter))
}
```

```kotlin
// XML / View
bottomNav.backdropView = recyclerView // point the floating bar at the content behind it
```

---

## Compose tutorial

### 1. Theme (optional)

Wrap your UI in `GlassTheme { }` to get the sea-blue / white Material 3 color scheme that the
components use for their accents:

```kotlin
setContent {
    GlassTheme {
        MyScreen()
    }
}
```

### 2. Set up the backdrop

A `GlassBackdrop` records the content that should appear blurred behind your glass surfaces.

```kotlin
val backdrop = rememberGlassBackdrop()

Box(Modifier.fillMaxSize()) {
    // The scrolling content — recorded so the glass can blur it.
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .glassBackdropSource(backdrop)
            .background(Brush.verticalGradient(listOf(Color(0xFF0A6EBD), Color(0xFF3FC1C9)))),
        contentPadding = PaddingValues(top = 96.dp, bottom = 170.dp), // clear the floating bars
    ) {
        items(items) { item -> GlassCard(Modifier.fillMaxWidth()) { /* row content */ } }
    }

    // ... floating glass surfaces overlaid here (see below) ...
}
```

### 3. Add glass surfaces

All of these accept `style` and `backdrop`. Pass `backdrop` only on surfaces that sit **outside**
the recorded content (see [the rule](#how-the-blur-works)).

```kotlin
// Floating search field, pinned to the top
var query by remember { mutableStateOf(TextFieldValue("")) }
GlassSearchBar(
    value = query,
    onValueChange = { query = it },
    placeholder = "Search items",
    backdrop = backdrop,
    modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().fillMaxWidth().padding(16.dp),
)

// Floating action button
GlassFloatingActionButton(
    icon = Icons.Filled.Add,
    onClick = { /* … */ },
    backdrop = backdrop,
    modifier = Modifier.align(Alignment.BottomEnd).padding(end = 24.dp, bottom = 110.dp),
)

// Floating bottom navigation
var selected by remember { mutableIntStateOf(0) }
GlassBottomNav(
    items = listOf(
        GlassNavItem("Home", Icons.Filled.Home),
        GlassNavItem("Search", Icons.Filled.Search),
        GlassNavItem("Profile", Icons.Filled.Person),
    ),
    selectedIndex = selected,
    onSelected = { selected = it },
    backdrop = backdrop,
    modifier = Modifier.align(Alignment.BottomCenter),
)

// A plain frosted panel and a button (these live inside content → no backdrop)
GlassSurface(Modifier.fillMaxWidth(), contentPadding = PaddingValues(20.dp)) {
    Column {
        Text("Hello glass")
        GlassButton(text = "Tap me", onClick = { /* … */ })
    }
}
```

### Per-component corner radius

Every radius-bearing component takes an optional `cornerRadius: Dp` that overrides the style's
corner radius — handy for making things dynamic without building a whole `GlassStyle`:

```kotlin
GlassCard(cornerRadius = 20.dp) { /* … */ }
GlassButton(text = "Rounded", onClick = {}, cornerRadius = 28.dp)
GlassSearchBar(value = query, onValueChange = { query = it }, cornerRadius = 18.dp)
GlassBottomNav(items, selected, onSelected = {}, cornerRadius = 32.dp)
GlassSurface(cornerRadius = 24.dp) { /* … */ }
```

(`GlassFloatingActionButton` is always circular, so it has no `cornerRadius`.)

### Shader effects and morphing

Shader effects are opt-in and automatically fall back to normal blur below API 33:

```kotlin
val liquidStyle = GlassStyle.Floating.copy(
    refraction = 0.7f,  // edge lensing, 0..1
    touchRipple = 0.6f, // animated touch displacement, 0..1
)

GlassButton(
    text = "Liquid",
    onClick = {},
    style = liquidStyle,
    backdrop = backdrop,
)
```

Use `GlassContainer` to merge nearby Compose surfaces. Register each direct child with a stable,
unique key; the container keeps child content sharp while rendering the metaball field behind it.
API 31+ uses blur + alpha threshold, while older devices use a geometric bridge.
`GlassContainer` intentionally creates a shared visual field; omit it when you want independent
buttons like the XML example.

```kotlin
GlassContainer(connectionDistance = 36.dp) {
    val first = Modifier.glassMorphElement("first")
    val second = Modifier.glassMorphElement("second")
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        GlassButton("First", onClick = {}, modifier = first)
        GlassButton("Second", onClick = {}, modifier = second)
    }
}
```

Tilt highlight is a separate, optional effect. When enabled, a white radial highlight follows the
device orientation; it is disabled in the sample UI to keep the frost neutral:

```kotlin
val reflective = GlassStyle.Floating.copy(
    highlightEnabled = true,
    highlightIntensity = 0.6f,
)
```

### Bottom navigation & the raised center action

The bottom navigation supports **2–5 items** (passing fewer or more throws
`IllegalArgumentException`). When you provide **exactly 5** items, the middle one (index 2) is
automatically promoted to a larger, primary-filled **circular button that floats above the bar** —
the classic center-action pattern (e.g. a "Pay" button). With 2–4 items every destination is a
normal cell. This applies to both the Compose `GlassBottomNav` and the XML
`GlassBottomNavigationView`; no extra flag is needed.

```kotlin
// 5 items → "Pay" (index 2) becomes the raised floating center button
GlassBottomNav(
    items = listOf(
        GlassNavItem("Home", Icons.Filled.Home),
        GlassNavItem("Browse", Icons.Outlined.GridView),
        GlassNavItem("Pay", Icons.Filled.Payments),   // ← raised center
        GlassNavItem("Search", Icons.Filled.Search),
        GlassNavItem("Profile", Icons.Filled.Person),
    ),
    selectedIndex = selected,
    onSelected = { selected = it },
    backdrop = backdrop,
)
```

Tapping the center button reports its index (2) through `onSelected` / `onItemSelected` just like
any other destination.

### Compose components

| Composable | What it is |
|---|---|
| `Modifier.glass(style, backdrop, shape)` | Turn any composable into a glass surface (the building block) |
| `GlassSurface` | Plain frosted container |
| `GlassCard` | Frosted card with default padding |
| `GlassButton` | Frosted pill button |
| `GlassFloatingActionButton` | Circular frosted FAB |
| `GlassSearchBar` | Frosted search field (`TextFieldValue` based) |
| `GlassBottomNav` + `GlassNavItem` | Floating frosted bottom navigation |
| `GlassContainer` + `Modifier.glassMorphElement()` | Morph/goo field connecting nearby Compose surfaces |
| `rememberGlassBackdrop()` / `Modifier.glassBackdropSource()` | Backdrop plumbing |
| `GlassTheme { }` | Sea-blue / white Material 3 theme |

---

## XML / View tutorial

### Layout

Drop the widgets into your XML. Overlay the floating ones (search, FAB, bottom nav) on top of a
`RecyclerView` in a `FrameLayout`:

```xml
<FrameLayout
    xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@drawable/your_background">

    <androidx.recyclerview.widget.RecyclerView
        android:id="@+id/list"
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        android:clipToPadding="false"
        android:paddingTop="96dp"
        android:paddingBottom="170dp" />

    <io.senovative.glassview.sdk.view.GlassSearchView
        android:id="@+id/search"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:layout_gravity="top"
        android:hint="Search items"
        app:glassPreset="floating" />

    <io.senovative.glassview.sdk.view.GlassFloatingActionButton
        android:id="@+id/fab"
        android:layout_width="56dp"
        android:layout_height="56dp"
        android:layout_gravity="bottom|end"
        android:layout_margin="24dp"
        android:src="@drawable/ic_add"
        app:glassRefraction="0.8"
        app:glassTouchRipple="0.9"
        app:glassPreset="compact" />

    <io.senovative.glassview.sdk.view.GlassBottomNavigationView
        android:id="@+id/bottomNav"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:layout_gravity="bottom"
        app:glassMenu="@menu/bottom_nav"
        app:glassRefraction="0.7"
        app:glassTouchRipple="0.55"
        app:glassPreset="floating" />
</FrameLayout>
```

Other widgets: `GlassLayout` (plain container), `GlassCardView`, `GlassButton`.

#### Bottom nav items in XML (`app:glassMenu`)

Declare the destinations with a normal menu resource — each item's `android:title` and
`android:icon` becomes a tab (2–5 items; with 5 the middle one is the raised center button):

```xml
<!-- res/menu/bottom_nav.xml -->
<menu xmlns:android="http://schemas.android.com/apk/res/android">
    <item android:id="@+id/nav_home"    android:icon="@drawable/ic_home"   android:title="Home" />
    <item android:id="@+id/nav_browse"  android:icon="@drawable/ic_grid"   android:title="Browse" />
    <item android:id="@+id/nav_pay"     android:icon="@drawable/ic_pay"    android:title="Pay" />
    <item android:id="@+id/nav_search"  android:icon="@drawable/ic_search" android:title="Search" />
    <item android:id="@+id/nav_profile" android:icon="@drawable/ic_person" android:title="Profile" />
</menu>
```

Then you only handle selection in code — no `setItems` needed:

```kotlin
bottomNav.onItemSelected = { index -> /* 0..n; index 2 = the raised "Pay" */ }
```

`app:glassMenu` and `setItems(...)` are interchangeable; pick whichever you prefer. You can also
inflate a menu in code via `bottomNav.setMenu(R.menu.bottom_nav)`.

### Wire it up

```kotlin
val list = findViewById<RecyclerView>(R.id.list)
val search = findViewById<GlassSearchView>(R.id.search)
val bottomNav = findViewById<GlassBottomNavigationView>(R.id.bottomNav)

list.layoutManager = LinearLayoutManager(this)
list.adapter = myAdapter

// 2–5 items. With exactly 5, the middle one ("Pay") becomes the raised floating center button.
bottomNav.setItems(
    listOf(
        GlassBottomNavigationView.Item("Home", R.drawable.ic_home),
        GlassBottomNavigationView.Item("Browse", R.drawable.ic_grid),
        GlassBottomNavigationView.Item("Pay", R.drawable.ic_pay),     // ← raised center
        GlassBottomNavigationView.Item("Search", R.drawable.ic_search),
        GlassBottomNavigationView.Item("Profile", R.drawable.ic_person),
    ),
)
bottomNav.onItemSelected = { index -> /* … */ }

// Point each floating surface at the content scrolling behind it → real backdrop blur (API 31+).
search.backdropView = list
bottomNav.backdropView = list
```

### Search example

`GlassSearchView` exposes `text` and `doOnTextChanged { }`:

```kotlin
search.doOnTextChanged { query ->
    val q = query.trim()
    myAdapter.submit(if (q.isEmpty()) allItems else allItems.filter { it.contains(q, true) })
}
```

### XML attributes

All glass widgets share these (namespace `app:`):

| Attribute | Type | Notes |
|---|---|---|
| `glassPreset` | enum | `standard` \| `compact` \| `floating` — seeds the defaults |
| `glassBlurRadius` | dimension | blur radius (API 31+) |
| `glassCornerRadius` | dimension | corner radius |
| `glassTint` | color | frost tint (default white) |
| `glassBorderColor` | color | optional edge color |
| `glassBorderWidth` | dimension | edge thickness; `0dp` by default |
| `glassSheen` | boolean | top white sheen — **off by default** (neutral, uniform frost) |
| `glassHighlightEnabled` | boolean | tilt specular highlight (reads device orientation via sensors) |
| `glassHighlightIntensity` | float | intensity of the tilt highlight |
| `glassInteractive` | boolean | scale + highlight feedback on press |
| `glassAdaptiveTint` | boolean | auto light/dark frost + content color based on the backdrop's luminance |
| `glassVibrancy` | boolean | blend text/icons with the backdrop for a realistic glass look |
| `glassRefraction` | float | AGSL edge lensing strength, `0..1`; API 33+, off by default |
| `glassTouchRipple` | float | AGSL touch displacement strength, `0..1`; API 33+, off by default |
| `glassRenderTier` | enum | `auto` \| `basic` \| `blur` \| `shader`; downgrade-only override |
| `glassMenu` | reference | `GlassBottomNavigationView` only — menu resource for the items |

> **Effects notes:** the frost is intentionally near-transparent (neutral) by default.
> `glassHighlightEnabled` needs device orientation sensors, while `glassAdaptiveTint` needs a
> backdrop and samples it
> periodically — use it on a **few** surfaces (cards, panels), not on every row of a long scrolling
> list or on constantly-rescrolling floating bars, where it adds overhead and can flicker. Shader
> effects are also intended for a few prominent surfaces, not every list row.

Full example — a card configured entirely from the layout XML:

```xml
<io.senovative.glassview.sdk.view.GlassCardView
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    app:glassPreset="standard"
    app:glassCornerRadius="20dp"
    app:glassBlurRadius="26dp"
    app:glassTint="#FFFFFF"
    app:glassBorderWidth="0dp"
    app:glassSheen="false">

    <TextView
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:padding="16dp"
        android:text="Frosted card"
        android:textColor="@color/glass_on_glass" />
</io.senovative.glassview.sdk.view.GlassCardView>
```

The same attributes work on every View widget (`GlassLayout`, `GlassCardView`, `GlassButton`,
`GlassSearchView`, `GlassBottomNavigationView`). You can also set things in code — for corner radius
there's a dedicated, dynamic property:

```kotlin
glassView.cornerRadiusDp = 32f                 // convenient, re-clips immediately
// or change the whole style at once:
glassView.glassStyle = glassView.glassStyle.copy(cornerRadiusDp = 32f, blurRadiusDp = 30f)
```

---

## Styling with `GlassStyle`

`GlassStyle` (in `:core`) is shared by both modes, so a style looks identical in XML and Compose.

```kotlin
val style = GlassStyle(
    blurRadiusDp = 28f,
    tintColorArgb = GlassTokens.WHITE,
    cornerRadiusDp = 24f,
    borderWidthDp = 0f,       // borderless by default; set > 0 to opt in
    sheen = false,            // set true for a subtle top white sheen
    highlightEnabled = false, // set true for a sensor-driven radial highlight
    highlightIntensity = 1f,
    interactive = true,
    adaptiveTint = true,
    vibrancy = true,
    refraction = 0.7f,       // opt-in, API 33+; normal blur below
    touchRipple = 0.6f,      // opt-in, API 33+; ignored below
    renderTierOverride = null, // auto-select BASIC / BLUR / SHADER
)
```

All effect flags (`sheen`, `highlightEnabled`, `interactive`, `adaptiveTint`, `vibrancy`) default to
`false`, shader strengths and border width default to `0f`, so the base look is a clean,
near-transparent neutral frost without a white outline; opt into each effect as needed.

`GlassCapabilities.availableRenderTier` reports `BASIC` (all devices), `BLUR` (API 31+), or
`SHADER` (API 33+). `renderTierOverride` can deliberately lower the tier for performance testing;
requesting a tier above the device capability is safely capped to the available tier.

Presets: `GlassStyle.Default`, `GlassStyle.Compact` (small controls), `GlassStyle.Floating`
(bars/search). Theme color tokens live in `GlassTokens` (`SEA_BLUE`, `WHITE`, `ON_GLASS`, …) and as
XML resources (`@color/glass_sea_blue`, `@color/glass_white`, …).

---

## Effects cookbook

Every advanced effect is optional. Start with the default style, then enable only what the surface
needs:

| Feature | Compose | XML / View | Platform and backdrop |
|---|---|---|---|
| Backdrop blur | Pass `backdrop` to a glass component | Set `backdropView` | API 31+; translucent fallback below |
| Border | `borderWidthDp` | `glassBorderWidth` | All APIs; off by default |
| Sheen | `sheen` | `glassSheen` | All APIs; no backdrop required |
| Tilt highlight | `highlightEnabled`, `highlightIntensity` | `glassHighlightEnabled`, `glassHighlightIntensity` | All APIs; orientation sensor required |
| Press feedback | `interactive` | `glassInteractive` | All APIs |
| Adaptive tint | `adaptiveTint` | `glassAdaptiveTint` | Backdrop required; samples every ~200 ms |
| Vibrancy | `vibrancy` | `glassVibrancy` | Best with adaptive tint and a backdrop |
| Edge refraction | `refraction` (`0..1`) | `glassRefraction` | API 33+ and backdrop required |
| Touch ripple | `touchRipple` (`0..1`) | `glassTouchRipple` | API 33+ and backdrop required |
| Morph / goo | `GlassContainer` | Not available | Compose; blur/threshold on API 31+ |
| Tier override | `renderTierOverride` | `glassRenderTier` | Optional downgrade; never exceeds device capability |

### Floating surface recipe

Floating overlays are the best place for blur, refraction, and ripple because they sit outside the
recorded backdrop:

```kotlin
val floatingStyle = GlassStyle.Floating.copy(
    refraction = 0.7f,
    touchRipple = 0.55f,
    interactive = true,
)

GlassBottomNav(
    items = navItems,
    selectedIndex = selected,
    onSelected = { selected = it },
    backdrop = backdrop,
    style = floatingStyle,
)
```

Equivalent XML configuration:

```xml
<io.senovative.glassview.sdk.view.GlassBottomNavigationView
    android:id="@+id/bottomNav"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    app:glassMenu="@menu/bottom_nav"
    app:glassPreset="floating"
    app:glassInteractive="true"
    app:glassRefraction="0.7"
    app:glassTouchRipple="0.55" />
```

```kotlin
bottomNav.backdropView = recyclerView
```

### Adaptive content recipe

Use adaptive tint on a small number of overlay panels, not every row in a long list:

```kotlin
GlassSurface(
    backdrop = backdrop,
    style = GlassStyle.Default.copy(
        adaptiveTint = true,
        vibrancy = true,
    ),
) {
    Text("Readable over light and dark content")
}
```

For View:

```kotlin
panel.backdropView = contentBehindPanel
panel.glassStyle = panel.glassStyle.copy(adaptiveTint = true, vibrancy = true)
```

### Independent list items

Items inside `glassBackdropSource` or inside a `RecyclerView` must remain independent and must not
sample their own parent backdrop:

```kotlin
LazyColumn(Modifier.glassBackdropSource(backdrop)) {
    items(rows) {
        GlassCard(style = GlassStyle.Default.copy(interactive = true)) {
            RowContent(it)
        }
    }
}
```

Do not pass `backdrop` to those cards. Use `GlassContainer` only when a deliberately shared morph
field is desired; ordinary Primary/Secondary buttons should simply be placed in a `Row`.

### Border and highlight opt-in

The default is borderless and has no tilt highlight. Enable either explicitly when the design calls
for it:

```kotlin
val accented = GlassStyle.Compact.copy(
    borderWidthDp = 1f,
    borderColorArgb = GlassTokens.WHITE,
    highlightEnabled = true,
    highlightIntensity = 0.5f,
)
```

```xml
app:glassBorderWidth="1dp"
app:glassBorderColor="#FFFFFF"
app:glassHighlightEnabled="true"
app:glassHighlightIntensity="0.5"
```

### Capability override

Automatic tier selection is recommended. Override it only for testing, performance controls, or a
deliberately simpler visual:

```kotlin
val basic = GlassStyle.Default.copy(renderTierOverride = GlassRenderTier.BASIC)
val blurOnly = GlassStyle.Default.copy(renderTierOverride = GlassRenderTier.BLUR)
val shaderWhenAvailable = GlassStyle.Default.copy(renderTierOverride = GlassRenderTier.SHADER)
```

Requesting `SHADER` on an older device safely resolves to `BLUR` or `BASIC`.

---

## How the blur works

Both modes use the same idea, mirrored per framework:

- **Compose** records the backdrop content into a `GraphicsLayer` (`Modifier.glassBackdropSource`);
  each glass surface samples that layer and applies a `BlurEffect` (API 31+) via `Modifier.glass`.
- **View** records the backdrop `View` into a `RenderNode`, applies a `RenderEffect` blur, and draws
  it clipped to the surface's rounded bounds.
- **Shader tier** chains that blur into a shared AGSL pass which displaces samples near rounded
  edges and around an animated touch wave, then adds a restrained rim highlight.

Below API 31 there is no `RenderEffect`, so both fall back to a more opaque translucent tint.

### ⚠️ One rule to remember

> **A glass surface that lives *inside* the recorded backdrop must not sample that backdrop.**

In Compose, only pass `backdrop` to surfaces overlaid **outside** the `glassBackdropSource` content
(the floating search/FAB/bottom-nav). Surfaces *inside* the scrolling content (e.g. `GlassCard`
rows) should omit `backdrop` and render as translucent frost — otherwise the layer would sample
itself. (The SDK guards against this to avoid crashing, but you won't get a blur there anyway.)

In the View system the same holds: set `backdropView` only on the floating overlays, not on items
inside the `RecyclerView`.

---

## Sample app

The `:sample` module is a full showcase. Its landing screen has two buttons — **Example in XML** and
**Example in Compose** — each opening a screen that demonstrates every component (button, floating
bottom navigation over a long scrollable list, card, floating search field, floating action button,
plain layout), including working search filtering. Both screens intentionally use independent,
borderless Primary/Secondary buttons. Refraction and ripple are enabled only on prominent floating
surfaces; tilt highlight is disabled in the examples.

```bash
./gradlew :sample:installDebug
```

---

## Testing

Run the complete local verification suite:

```bash
./gradlew test lint :core:assembleRelease :glassview-sdk:assembleRelease :sample:assembleDebug
```

For visual testing, install the sample on an API 33+ device and compare the render tiers:

```kotlin
GlassStyle.Floating.copy(
    refraction = 0.8f,
    touchRipple = 0.8f,
    renderTierOverride = GlassRenderTier.SHADER, // compare with BLUR and BASIC
)
```

- **Refraction:** scroll content behind the search bar, FAB, and bottom navigation; inspect edge
  displacement over light/dark backdrop boundaries.
- **Ripple:** tap the FAB or bottom navigation and check that the wave starts at the touch point.
- **Morph:** use the dedicated `GlassContainer` preview and verify that nearby registered elements
  merge without making their labels opaque.
- **Fallback:** API 31–32 must retain blur without AGSL; API 24–30 must retain translucent frost.
- **Stability:** confirm there are no `AndroidRuntime` errors after scrolling and repeated taps.

---

## Requirements

- **minSdk 24**, real blur on **API 31+**, optional AGSL effects on **API 33+**.
- **JDK 17** to build. Don't hardcode a JDK path in the committed `gradle.properties`; set it
  per-machine instead, e.g. in `~/.gradle/gradle.properties`:
  ```properties
  org.gradle.java.home=/path/to/jdk-17
  ```
  or via `JAVA_HOME` / Android Studio's *Gradle JDK* setting.

---

## Contributing and security

Contributions are welcome. Read [CONTRIBUTING.md](CONTRIBUTING.md) and the
[Code of Conduct](CODE_OF_CONDUCT.md) before opening a pull request. Please report vulnerabilities
privately as described in [SECURITY.md](SECURITY.md).

---

## License

Released under the [MIT License](LICENSE). Copyright (c) 2026 Senovative.
