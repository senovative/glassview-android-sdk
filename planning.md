# GlassView — Implementation Status & Roadmap

Dokumen perencanaan SDK **GlassView** (Liquid Glass UI untuk Android). Berisi fitur yang **sudah
dikerjakan** dan **roadmap pengembangan berikutnya** (meniru fitur Liquid Glass iOS yang belum ada),
lengkap dengan penjelasan teknik, batas API, dan estimasi effort (S/M/L).

Arsitektur: `:core` (token & model, framework-agnostic) · `:glassview-sdk` (mode `view/` XML +
`compose/`) · `:sample` (demo). Pola kunci: **graceful degradation** — RenderEffect blur di API 31+,
fallback translucent di bawahnya.

Status saat ini: **Fase 1, 2, dan 3 selesai**. Baseline visual SDK bersifat netral, borderless,
dan hemat performa; seluruh efek lanjutan tetap opt-in.

---

## ✅ Sudah dikerjakan (current)

### Inti / cross-cutting
- **Backdrop blur asli** — Compose: `GraphicsLayer` direkam via `Modifier.glassBackdropSource`,
  lalu di-sample + `BlurEffect` di `Modifier.glass`. View: `RenderNode` + `RenderEffect` di
  `GlassBlurEngine`. Fallback translucent (lebih opaque) di < API 31.
- **`GlassStyle`** (di `:core`) — model gaya dipakai bersama kedua mode: `blurRadiusDp`,
  `tintColorArgb`, `cornerRadiusDp`, `borderColorArgb`, `borderWidthDp`, `frostAlpha*`, `sheen`.
  Preset: `Default`, `Compact`, `Floating`.
- **`GlassTokens`** — warna tema (primary sea blue, secondary white) + alpha frost.
- **`GlassCapabilities`** — tier eksplisit `BASIC` / `BLUR` / `SHADER`, deteksi RenderEffect dan
  RuntimeShader, pemilihan otomatis, serta override downgrade-only yang aman.
- **Frost netral tanpa border default** — tint putih dibuat sangat transparan (alpha rendah),
  `borderWidthDp = 0f`, dan **sheen off by default**. Border dan sheen tetap bisa di-opt-in.
- **Preview-safe** — Compose: guard `LocalInspectionMode` (skip GraphicsLayer/RenderEffect di
  preview). View: guard `isInEditMode()` (skip RenderNode + `runCatching` saat inflate menu).

### Komponen Compose (`io.senovative.glassview.sdk.compose`)
- `Modifier.glass(style, backdrop, shape)` — building block.
- `GlassSurface`, `GlassCard`, `GlassButton`, `GlassFloatingActionButton`, `GlassSearchBar`.
- `GlassBottomNav` + `GlassNavItem` — termasuk **raised center action** (5 item → item tengah jadi
  tombol bulat floating), validasi **2–5 item**.
- `GlassContainer` + `Modifier.glassMorphElement(key)` untuk morph/goo opt-in.
- `GlassTheme {}` (Material 3, sea blue / white).
- Parameter **`cornerRadius: Dp`** di tiap komponen (override radius tanpa bikin `GlassStyle`).
- `@Preview` untuk semua komponen + layar penuh.

### Komponen XML (`io.senovative.glassview.sdk.view`)
- `GlassLayout` (base), `GlassCardView`, `GlassButton`, `GlassFloatingActionButton`,
  `GlassSearchView`, `GlassBottomNavigationView` (raised center + validasi 2–5).
- Atribut XML: `glassPreset`, radius/warna/border, sheen, highlight, interactive, adaptive tint,
  vibrancy, refraction, touch ripple, render tier; **`glassMenu`** untuk bottom navigation.
- Properti runtime: `glassStyle`, `cornerRadiusDp`, `backdropView`.

### Distribusi
- Setup **JitPack**: `maven-publish` di `:core` & `:glassview-sdk` + `jitpack.yml` (JDK 17).
- README lengkap (install, tutorial Compose & XML, effects cookbook, atribut, testing, fallback,
  release GitHub/JitPack, dan lisensi).
- Lisensi **MIT**, copyright 2026 Seno Adji.

### Fitur Lanjutan (Fase 1)
- **Tilt specular highlight** — kaca "memantul cahaya" saat HP dimiringkan. Orientasi dibaca via `SensorManager` (`TYPE_GAME_ROTATION_VECTOR` → fallback `TYPE_ROTATION_VECTOR` → `TYPE_ACCELEROMETER`) oleh singleton `GlassSensorManager` (ref-count register/unregister, hemat baterai), lalu di-map ke offset `RadialGradient`. Jalan di semua API tanpa RenderEffect. Atribut: `highlightEnabled`, `highlightIntensity`.
- **Interactive press ("liquid" feedback)** — surface merespons sentuhan (ditekan) dengan animasi scale halus (0.97x) + kenaikan intensitas highlight. Atribut: `interactive`.

---

### Fitur Lanjutan (Fase 2)
- **Content-adaptive tint & legibility** — kaca otomatis terang/gelap & warna teks menyesuaikan konten di belakang dengan sampling luminance berkala (~200ms). Compose: `GraphicsLayer.toImageBitmap()`; View: `backdrop.draw()` ke bitmap kecil. Mode `DARK` → frost gelap + teks putih, `LIGHT` → frost terang + teks gelap.
- **Vibrancy konten** — teks & ikon membaur dengan background via blend mode (Compose `graphicsLayer` + `CompositingStrategy.Offscreen`; View `saveLayer`): `PLUS` saat bg gelap, `MULTIPLY` saat bg terang.

### Catatan hasil review & perbaikan (Fase 1–2)
- Hapus debug log `SENSOR_TEST` di `GlassSensorManager`.
- Compose adaptive: bitmap layer sering **HARDWARE** → `getPixel` gagal; di-fix dengan copy ke `ARGB_8888` + crunch pixel di `Dispatchers.Default` (bukan main thread).
- Vibrancy Compose: tambah `CompositingStrategy.Offscreen` agar blend mode benar-benar berefek.
- `adaptiveTint` **tidak dipakai pada bar floating** (search/FAB/bottom-nav) di demo — frost bar harus stabil, tidak ikut berubah saat konten di belakang bergeser. Kartu list cukup `interactive` (hindari sampling per-baris yang berat).
- Default `GlassStyle.sheen = false` + alpha frost diturunkan (blur 0.12 / sample 0.16 / fallback 0.22) → tampilan netral-transparan.
- Background `MainActivity`, demo XML, demo Compose **diseragamkan** (gradient + area terang/gelap): Compose `Modifier.glassDemoBackground()`, XML `@drawable/bg_glass_demo`.
- Highlight tilt tetap tersedia tetapi dinonaktifkan pada semua contoh agar tampilan demo netral.
- Border putih dihapus dari baseline (`borderWidthDp = 0f`) dan dari raised center action; border
  tetap bisa diaktifkan eksplisit oleh consumer.

### Fitur Lanjutan (Fase 3)
- **Edge refraction / lensing AGSL** — satu shader bersama untuk Compose dan View men-sample hasil
  blur dengan displacement di tepi rounded rect dan menambah rim specular. API:
  `GlassStyle.refraction` / `glassRefraction` (`0..1`). API 33+; fallback blur biasa di API 31–32.
- **Touch ripple displacement** — gelombang berpusat pada koordinat sentuh, dianimasikan 550 ms dan
  mengecil seiring waktu. API: `GlassStyle.touchRipple` / `glassTouchRipple` (`0..1`). API 33+;
  diabaikan dengan aman di bawahnya.
- **Morph / goo Compose** — `GlassContainer` + `Modifier.glassMorphElement(key)` melacak bounds dalam
  `LookaheadScope`, menggambar layer metaball terpisah, dan memakai blur → alpha threshold via
  `RenderNode` pada API 31+. Fallback lama memakai jembatan geometris.
- **Tier rendering eksplisit** — `GlassRenderTier.BASIC`, `BLUR`, `SHADER`, auto-select dan
  `renderTierOverride` downgrade-only; XML memakai `glassRenderTier`.
- **Budget performa** — refraction/ripple default `0f`, morph hanya memproses layer latar, dan
  displacement dibatasi 12dp. Preview serta device lama tidak mengeksekusi shader.
- **Validasi** — unit test resolver tier, preview khusus morph, dan refraction/ripple aktif pada
  overlay utama demo Compose serta XML.

### Catatan hasil review & perbaikan (Fase 3)
- Pipeline morph diperbaiki menjadi **blur → threshold → opacity**. Threshold dan opacity tidak
  boleh digabung dalam satu `ColorMatrix`, karena pusat blob menjadi ~72% opaque alih-alih 16%.
- Header Compose dan XML memakai dua tombol `Compact` independen agar hasil visual kedua framework
  konsisten. `GlassContainer` tidak dipasang pada header karena memang menghasilkan field gabungan.
- Refraction/ripple hanya dipakai pada search/FAB/bottom-nav yang memiliki backdrop. List item di
  dalam backdrop source tidak melakukan self-sampling dan tetap memakai frost ringan.
- `GlassLayout.dispatchTouchEvent` mengamati touch ripple tanpa mengambil event klik child.
- Shader dan morph diverifikasi pada perangkat API 36; FAB dan bottom-nav dapat ditekan berulang
  tanpa error `AndroidRuntime`.

---

## 🔭 Next development (roadmap)

### Sebelum rilis publik pertama
- Buat repository GitHub `anvipus/glassview`, push source, lalu ganti remote utama bila diperlukan.
- Jalankan `test`, `lint`, AAR release, dan sample debug dari clean checkout dengan JDK 17.
- Uji visual minimal pada API 24/30, 31/32, 33, dan API terbaru; sertakan satu perangkat kelas
  menengah untuk profiling GPU.
- Tambahkan screenshot/GIF yang membandingkan `BASIC`, `BLUR`, dan `SHADER` ke README.
- Buat tag semantik pertama dan verifikasi koordinat JitPack kedua modul.

### Kandidat fase berikutnya
- Benchmark frame time untuk shader, adaptive sampling, dan morph dengan Macrobenchmark.
- Instrumentation test untuk fallback tier serta lifecycle sensor.
- API reference/Dokka dan changelog per rilis.
- Opsi motion/animation demo khusus untuk memperlihatkan morph tanpa mengubah showcase utama.

## Definition of done

```bash
./gradlew test lint :core:assembleRelease :glassview-sdk:assembleRelease :sample:assembleDebug
```

- Tidak ada error lint atau unit test.
- API 24–30 tidak crash dan menampilkan frost fallback.
- API 31–32 menampilkan blur tanpa shader.
- API 33+ menampilkan refraction/ripple saat opt-in.
- Default visual tetap borderless, tanpa highlight tilt, dan tanpa efek berat.

## Hindari / tunda
- Meniru transisi **sistem-wide** iOS (animasi antar-layar level OS) — itu ranah window/transition
  framework Android, di luar scope SDK level-view.
