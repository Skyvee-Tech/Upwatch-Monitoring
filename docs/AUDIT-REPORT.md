# UpWatch v2 Implementation Audit — Pre-Next-Phase

**Date:** 1 January 2027
**Baseline:** git `HEAD` = `e8778ca` (v1.3.0, `versionName 1.3.0` / `versionCode 130`) **plus uncommitted working-tree changes**.
**Scope:** Audit A (custom wallpaper), Audit B (motion design, 11 animations), Audit C (Liquid Glass), Audit D (Stitch v2 consistency), Audit E (this report + `docs/PROGRESS.md`).
**Rules followed:** read-only audit of application source; no source files, dependencies or components were modified; no verification is claimed unless a check was executed. Status vocabulary: **IMPLEMENTED / PARTIALLY IMPLEMENTED / NOT IMPLEMENTED** based on code that actually exists in `ui/v2`, not docs.

> **Important baseline note.** The working tree contains significant uncommitted work that is **not documented in `docs/PROGRESS.md`**: custom photo background (`AppBackgroundStore.kt`, `AppBackground.kt`, `V2ThemeScreen.kt`, models/settings), `GlassSurface.kt`, `DevicePerformance.kt`, swipeable glass nav dock, skeleton changes, transition polish, and an unused Gradle plugin declaration (`dev.shayxo.liquidglass` in root `build.gradle.kts:7`). Conversely, `docs/PROGRESS.md` claims some things that are not in the code (e.g. "Preview Light/AMOLED semua layar lewat `@ThemePreviews`", and "shader AGSL API 34+" while code gates at API 33). This report distinguishes committed v1.3.0 from uncommitted work.

---

## 1. Executive Summary

| Area | Headline |
|---|---|
| **A. Custom Wallpaper** | Only **3 of 8** requested capabilities exist: gallery selection, file-manager import (through the same system picker), and persistence after restart. **Crop/reposition, blur, brightness and overlay opacity are absent** from both UI and data model. The five procedural backgrounds (`PLAIN/AURORA/GRID/WAVES/DOTS`) are not photo wallpapers. |
| **B. Motion Design** | **1 of 11 IMPLEMENTED** (`Skeleton Shimmer`), **1 PARTIAL** (`Indeterminate Progress Bar`: only Material3 circular spinners, no bar), **9 NOT IMPLEMENTED** (`Fade In Up`, `Press Scale`, `Shake`, `Stagger List`, `Count Up`, `Badge Crossfade`, `Shared Element Expand`, `Line Draw-in`, `Bars Grow`). Only ad-hoc nav/tab transitions exist. Legacy `ui/components/Motion.kt` is not imported by `ui/v2` and was not counted. |
| **C. Liquid Glass** | Real backdrop capture + AGSL `RuntimeShader` refraction + blur exists **only** on the bottom navigation pill (`GlassPill`, API 33+ and reduced-effects off). Cards/buttons/pills/modal use `Modifier.liquidGlass` = translucent gradient fill + sheen + 1 dp rim, **no blur/refraction**. API < 33 and reduced-effects fallbacks exist. No API 33+ device run: shader path is compile-only verified. Readability over arbitrary photos and GPU cost of full-screen backdrop re-recording are open risks. |
| **D. Stitch v2 Consistency** | All 22 target screens/components exist in v2 code (plus the four Tier-3 security screens). However: reference PNGs in `docs/design/` are the 29 Dec snapshot while several screens were aligned to a later 30 Dec remote not stored in repo; multiple interactive controls are **below the 48 dp minimum** (40 dp icon buttons, 36 dp chips/ghost buttons, 44 dp segments); **8 of 18 screen files have no `@ThemePreviews`**; modals deviate from the documented ModalSheet; Stitch's "strictly flat / zero blur / no looping animation" rules directly conflict with the glassmorphism + shimmer direction; honest placeholders remain (ICMP, PC agent metrics, WoL, Email/Discord, language packs, license claim). |
| **E. Deliverables** | This report + audit section appended to `docs/PROGRESS.md`. |

---

## 2. Audit A — Custom Wallpaper

### 2.1 Classification

| Capability | Status | Evidence |
|---|---|---|
| Gallery selection | **IMPLEMENTED** | `V2ThemeScreen.kt:123-125` uses `rememberLauncherForActivityResult(ActivityResultContracts.GetContent())` for `"image/*"`; CUSTOM card tap launches it (`V2ThemeScreen.kt:330-342`). Result calls `V2ThemeViewModel.pickBackgroundPhoto(uri)` (`V2SettingsViewModels.kt:377-391`) → `AppBackgroundStore.save(appContext, uri)`. Existing device screenshot `build/v14-picker.png` shows the system picker. |
| File-manager import | **IMPLEMENTED (shared picker path)** | There is no separate file-manager entry point or `OpenDocument` contract; `GetContent("image/*")` lets the system chooser route to Gallery/Photos or a Documents/File-manager provider. The returned content URI is copied immediately into internal storage, so no persistable URI permission is needed (`AppBackgroundStore.kt:21-58`). |
| Crop / reposition | **NOT IMPLEMENTED** | No crop UI, no crop/offset/zoom fields in `AppSettings` (`AppSettings.kt:30-70`) or `SettingsStore`. Custom photo is always rendered with `ContentScale.Crop` (`AppBackground.kt:174`); only one file `filesDir/backgrounds/custom.jpg` is stored (`AppBackgroundStore.kt:15-58`). |
| Blur adjustment | **NOT IMPLEMENTED** | No blur control, preference, or modifier applied to the custom photo (`AppBackground.kt:160-177`); only the nav pill uses `RenderEffect` blur. |
| Brightness adjustment | **NOT IMPLEMENTED** | No brightness/dim setting or rendering parameter. The photo is darkened only by a fixed three-stop vertical scrim in `AppBackground.kt:160-177`. |
| Overlay opacity adjustment | **NOT IMPLEMENTED** | Scrim alphas are hardcoded per theme (dark/light stops) inside `CustomPhotoBackground`; no setting, slider, or persisted value exists. |
| Persistence after restart | **IMPLEMENTED (code-level; not re-run on device in this audit)** | Photo copied atomically to internal `filesDir/backgrounds/custom.jpg` (`AppBackgroundStore.kt:15-58`), preferences `background_id` + `background_photo_at` stored via DataStore (`SettingsStore.kt:94-95, 150-151, 278-284`), wired `MainActivity.kt:63` → `V2NavApp.kt:149, 190, 342` → `AppBackground.kt:36-41`. Photo reload keyed on `updatedAt` via `produceState` on `Dispatchers.IO` (`AppBackground.kt:160-177`). |

### 2.2 Implementation details / limitations

- Photo processing: downscale to max 1600 px (`AppBackgroundStore.kt:15, 29-35`), JPEG quality 88 (`:47`), atomic temp-file rename; load path samples to ≤ 1440 px (`:73`) on `Dispatchers.IO`.
- Failure handling: save/read failure sets user-visible message via `V2ThemeViewModel` (`V2SettingsViewModels.kt:377-391`); success sets `backgroundId = "custom"` + timestamp.
- Custom photo selection UI lives in the **Tema & Warna** screen under "Latar belakang aplikasi" (`V2ThemeScreen.kt:323-346`), with 6 cards: Polos, Aurora, Kisi, Ombak, Titik, Foto (`AppearanceOptions.kt`, `AppBackgroundOption`). Label/description for CUSTOM is "Foto" / "Pilih foto dari galeri".
- `AppBackgroundOption.CUSTOM` stores only `backgroundId`; there is no editable representation of crop/blur/brightness/overlay state anywhere in the app. Adding controls requires new persisted fields and render parameters, not just UI controls.
- No unit test covers `AppBackgroundStore` or custom-background persistence (test files only gained `DevicePerformanceTest` in the uncommitted tree). `FakeSettingsStore.kt` was updated for the new store API.
- Readability relies on a fixed scrim; `build/v14-bg-applied.png` shows the photo visible behind translucent cards/background. No contrast check is applied to text over user photos.

---

## 3. Audit B — Motion Design (11 requested animations)

There is **no motion module/library in `ui/v2`** (no `Motion.kt`, no shared animation tokens). The only Compose animation APIs referenced in `ui/v2` are in `V2NavApp.kt` (transitions, tab tint, pager), `Skeleton.kt` (shimmer, loading alpha), and Material3's own `CircularProgressIndicator`. Legacy v1 `ui/components/Motion.kt` exists but **zero** `ui/v2` files import it; none of its animations are credited here.

### 3.1 Feature-by-feature

| # | Animation | Status | Implementation & trigger | Duration / easing | Reduced motion | Notes / spec match |
|---|---|---|---|---|---|---|
| 1 | **Fade In Up** | **NOT IMPLEMENTED** | None. Screen navigation uses fade + **horizontal** slide (`V2NavApp.kt:156-175`), not a vertical fade-up; list/content entry has no fade-up. Splash is static for 700 ms then jumps (`V2SplashHomeScreens.kt:85-120`). | — | Nav transitions disabled via `reduceEffects`; no fade-up exists to gate. | Does not match requested Fade In Up. |
| 2 | **Press Scale** | **NOT IMPLEMENTED** | No `collectIsPressedAsState`, `graphicsLayer` scale, or `interactionSource` press handling in any v2 component. Buttons/cards use plain `.clickable` (`V2Kit.kt`, `V2Common.kt`). | — | — | Stitch spec asks for press scale 0.98; absent. |
| 3 | **Shake** | **NOT IMPLEMENTED** | No `keyframes`, `animateOffset`, or shake modifier anywhere in `ui/v2`. Validation errors use snackbar/text color only (e.g. `V2AddEditMonitorScreen.kt`, `V2DnsScreen.kt`). | — | — | Absent. |
| 4 | **Stagger List** | **NOT IMPLEMENTED** | Lists (`LazyColumn`/`Column`) render without item enter transitions or `animateItem`/`AnimatedVisibility`; no stagger delay utilities. | — | — | Stitch `animateItem` guidance also unimplemented. |
| 5 | **Skeleton Shimmer** | **IMPLEMENTED** | `SkeletonBlock` in `Skeleton.kt:46-79`: `rememberInfiniteTransition` per block, `animateFloat(-300..900)` used as gradient offset; wrapped by `LoadingCrossfade` (`Skeleton.kt:83-95`) in Home, Notifications, Grup, Statistik (`LoadingCrossfade` imports/uses). | Infinite repeat, `tween(1300ms, LinearEasing, Restart)` (`Skeleton.kt:57-63`). | `LocalReduceEffects` → static block (animation not created/used; `Skeleton.kt:52`); provided by `V2NavApp.kt:147` from `settings.reduceEffects`. | Implemented but conflicts with Stitch design-system note that skeletons are static and "no looping decorative animation"; also each block owns its own infinite transition (see perf). |
| 6 | **Indeterminate Progress Bar** | **PARTIALLY IMPLEMENTED** | No linear indeterminate progress bar exists. `V2ProgressBar` (`V2Charts.kt:321-345`) is a **static determinate** bar. Material3 `CircularProgressIndicator` spinners are used in 11 screen files: `V2TrafficAnalysisScreen.kt:131`, `V2TracerouteScreen.kt:134,234`, `V2SecurityServerScreen.kt:142`, `V2SecurityIntegrationScreen.kt:132`, `V2GlobalScreen.kt:232`, `V2DnsScreen.kt:154`, `V2AttackLogScreen.kt:171`, `V2AddEditMonitorScreen.kt:123` (+ imports in Stats/Home/Group/MonitorDetail). | Material3 default (size 16–24 dp, stroke 2 dp). | Not gated by app `reduceEffects`; Material3 indicator follows Compose/system animation scale. | Only a circular spinner, not a progress bar; no custom component. |
| 7 | **Count Up** | **NOT IMPLEMENTED** | No `Animatable`, `animateIntAsState`, `animateFloatAsState` for numeric text. Stats/uptime/response numbers are static formatted values (`V2StatsScreen.kt`, `V2Charts.kt`, `V2Kit.kt`). | — | — | Stitch spec (~600 ms count-up) not implemented. |
| 8 | **Badge Crossfade** | **NOT IMPLEMENTED** | Notification badge is a plain `Box`/`Text` (`V2Kit.kt:572-590`); no `Crossfade`/`AnimatedContent`/alpha animation on count change. | — | — | Absent. |
| 9 | **Shared Element Expand** | **NOT IMPLEMENTED** | No `SharedTransitionLayout`/`sharedElement`/`sharedBounds` in v2. `V2Modal` is a centered `Dialog` (`V2Kit.kt:1329-1376`) that appears without shared-element or container transform; NavHost uses standard enter/exit. | — | — | Absent. |
| 10 | **Line Draw-in** | **NOT IMPLEMENTED** | `ResponseChart` (Canvas in `V2Charts.kt:88-144`) draws final `Path`/fill immediately; no trimmed path animation. `TrafficGlobe`/charts in `V2SecurityCharts.kt` are static draws. | — | — | Absent; spec mentions ~600 ms chart draw-in. |
| 11 | **Bars Grow** | **NOT IMPLEMENTED** | `DayBars` (`V2Charts.kt`), `TrafficLiveChart`/`TrafficProportionBar` (`V2SecurityCharts.kt:95-212`), heatmap (`V2Charts.kt:260-316`), and `V2ProgressBar` (`V2Charts.kt:321-345`) render final heights/widths with no animation. | — | — | Absent. |

**Result: 1 IMPLEMENTED (`Skeleton Shimmer`), 1 PARTIALLY IMPLEMENTED (`Indeterminate Progress Bar`), 9 NOT IMPLEMENTED.**

### 3.2 Other motion actually present in `ui/v2` (not part of the 11, for context)

- **NavHost transitions** (`V2NavApp.kt:120-175`): enter `fadeIn(tween(260)) + slideInHorizontally(tween(340, EnterEasing))` with `EnterEasing = CubicBezierEasing(0.05, 0.7, 0.1, 1)`; exit `fadeOut(tween(240, delay 40)) + slideOutHorizontally(tween(300, ExitEasing))`; pop variants reverse direction. `reduceEffects` → `EnterTransition.None`/`ExitTransition.None`. Notes: enter is **340 ms**, exceeding Stitch's ≤ 300 ms guideline; exit slide uses `ENTER_MS - 40` (300 ms) while declared `EXIT_MS` is 240 ms — inconsistent constant use (`V2NavApp.kt:164,173`).
- **Bottom dock / pager** (`V2NavApp.kt:393-470`): drag with `VelocityTracker`, fling threshold 450 dp, spring `dampingRatio = 0.9f, StiffnessMediumLow`; click uses `animateScrollToPage` or `scrollToPage` when `reduceEffects`; active tab tint `animateColorAsState(tween(if (reduceEffects) 0 else 220))`.
- **LoadingCrossfade** (`Skeleton.kt:83-95`): alpha `animateFloatAsState(tween(if reduce 0 else 220))`.
- **Reduced motion**: app-local `reduceEffects` (DataStore → `MainActivity.kt:64` → `V2NavApp.kt:147` → `LocalReduceEffects`) gates the items above, skeleton shimmer, glass shader and `liquidGlass` gradients. It does not auto-enable from `DevicePerformance`; the Theme screen only shows a hint for low-spec devices (`V2ThemeScreen.kt:356-365`; heuristic `DevicePerformance.kt`, tested by `DevicePerformanceTest.kt`).

---

## 4. Audit C — Liquid Glass

### 4.1 What is actually glass vs translucent

| Layer / component | Technology | Where | API gate | Real backdrop blur / refraction? |
|---|---|---|---|---|
| Bottom navigation pill (`GlassPill`) | Backdrop captured via `rememberGlassBackdropState()` + `Modifier.glassBackdropSource(state)`; AGSL `RuntimeShader` (`PillGlassShaderSource`) with SDF pill bevel/refraction/aberration/rim; `RenderEffect` chain = runtime shader + blur; 1 dp edge stroke | `GlassPill.kt:143, 174-203, 244-301`; called from `V2NavApp.kt:379`; backdrop wraps background + pager at `V2NavApp.kt:336-342` | `Build.VERSION.SDK_INT >= 33 && !reduceEffects` (`GlassPill.kt:175, 178, 203`); backdrop layer no-op below 33 (`GlassPill.kt:143`) | **Yes** — the breakdown port of MaterialGlass (MIT, see `THIRD_PARTY_NOTICES.md`) — only on this one pill. |
| Navigation pill fallback | `liquidGlass` gradient fill + rim, tint alpha ~0.90 AMOLED / 0.84 dark / 0.86 light (`GlassPill.kt:174-203`); also used when `reduceEffects` | same | API 26–32 or reduced effects | No — solid-ish translucent fallback. |
| Cards, icon buttons, secondary buttons, filter/choice pills, segmented containers, modal | `Modifier.liquidGlass(shape, tint, border, alpha)` (`GlassSurface.kt:25-88`): fills with translucent theme token (`alpha`: 0.82 AMOLED / 0.74 dark / 0.80 light, or explicit override), adds linear top-glow gradient, radial sheen, 1 dp gradient rim; `reduceEffects` → flat fill + 1 dp outline | Call sites in `V2Kit.kt`: `IconBoxButton` (:560), `IconTile` default (:701), `V2Card` default (:729), `SecondaryButton` (:783), unselected `FilterPill` (:845), unselected `ChoicePill` (:883), `RangeTabs` container (:911), `AccentSegmented` container (:951), `V2Modal` (:1365, alpha 0.92 dark / 0.95 light) | All APIs (26+) | **No** — semi-transparent gradient surface + specular sheen + rim; no capture, blur or refraction. |
| Transparent/opaque surfaces (opt out of glass) | Explicit token backgrounds | `V2MonitorCard` passes `background = errorContainer/surfaceContainer` (`V2Common.kt:62-68`); `V2ListCard` solid `surfaceContainer` + border (`V2Common.kt:114-124`); `PrimaryButton` accent fill (:754); selected `FilterPill/ChoicePill`/segment pills solid `onSurface`/`primary`; `V2Switch`; `V2DropdownMenu` solid (:1459); `V2Modal` scrim hardcoded `Color.Black.copy(alpha = 0.72f)` (:1346) | — | No | Not glass at all. |
| Active tab bubble inside dock | Solid `primary.copy(alpha 0.24/0.13)` + border inside `GlassPill` (`V2NavApp.kt` TabsHost) | `V2NavApp.kt` | All | Not glass. |

**Edge highlights:** implemented via `liquidGlass` top glow/radial sheen/gradient rim (`GlassSurface.kt:56-87`) and AGSL bevel/rim + 1 dp stroke in `GlassPill`.

### 4.2 Wallpaper interaction & contrast/readability

- Custom/procedural background is drawn under the whole app (`V2NavApp.kt:149, 342`); the glass dock refracts it on API 33+, while cards/pills let it show through only as translucent tint (26% background show-through in dark `liquidGlass`, 18% AMOLED, 20% light).
- Screenshot `build/v14-bg-applied.png` confirms the chosen photo is visible around/through cards on Tema & Warna.
- **Contrast risk:** `onSurface` text is rendered over translucent card fills whose resulting luminance depends entirely on the user's photo. The fixed scrim in `AppBackground.kt` is not a per-card contrast guarantee; there is no automated contrast check or runtime scrim adjustment over custom photos. The nav pill tint (AGSL 0.42 AMOLED / 0.50 dark / 0.62 light; fallback 0.84–0.90) and its active bubble (primary at 13–24% alpha with a hairline border) can also lose label/icon contrast over bright wallpapers. Project rule "Text contrast >= 4.5:1 in every theme" is verified only for pure token combinations in `ThemeBuilder`, not for glass over photos.
- No runtime verification exists for light or AMOLED glass over a custom photo in the working tree (existing screenshots are dark only).

### 4.3 Performance risks

1. **Full-screen backdrop re-record:** `glassBackdropSource` records the entire background + pager content into a `GraphicsLayer` for the dock's live backdrop (`GlassPill.kt:143`; `V2NavApp.kt:336-342`). Every scrolling/pager/shimmer frame can invalidate and re-record that layer, on top of running the blur+shader chain. This is the single largest GPU cost and is active on all API 33+ devices with effects on.
2. **Per-component gradient draws:** every default `V2Card`, `IconTile`, `IconBoxButton`, unselected pill, and `RangeTabs`/`AccentSegmented` runs `clip` + up to 3 full-size `drawRect` gradient fills + outline stroke per frame in `drawBehind`. A scrollable screen with ~10 cards/pills pays dozens of draw passes; mitigated only when `reduceEffects` is enabled (flat fill + outline).
3. **Skeleton spawns one infinite transition per block:** `SkeletonBlock` (`Skeleton.kt:46-79`) creates its own `rememberInfiniteTransition` per block; `HomeSkeleton`/`NotificationsSkeleton` instantiate 10+ blocks → 10+ independent frame callbacks. Should share one transition/offset state.
4. **Fallback blur/shimmer conflict with system reduced motion:** app `reduceEffects` is manual and default off even on low-spec devices (`DevicePerformance.kt` only drives a hint text in Tema & Warna, not auto-enable).
5. Photo decode/save is IO-bound and downsampled (max 1600 px save, ≤ 1440 px load), ~≤ 8 MB decoded bitmap for a square image; acceptable but a persistent ARGB bitmap for the session.

### 4.4 Android compatibility

- `minSdk 26`, `compileSdk 37`, `targetSdk 37` (`app/build.gradle.kts:11-24`).
- Runtime shader is gated at API 33+ (`Build.VERSION_CODES.TIRAMISU`); `RenderEffect` blur is only constructed inside that path (`GlassPill.kt:178, 203, 287-301`), so API 26–32 never touch shader/RenderEffect APIs. Fallback path is pure Compose.
- **Not device-verified:** Tinydroid is API 30 (fallback path only). The AGSL shader string is parsed by `RuntimeShader` at runtime on API 33+, so compile success does **not** prove runtime correctness; it must be tested on API 33/34+ hardware/emulator.
- **Unused dependency declaration:** root `build.gradle.kts:7` (uncommitted) adds `id("dev.shayxo.liquidglass") version "1.0.0" apply false`, but it is not applied in `app/build.gradle.kts` and referenced nowhere else. It is dead build config (or an abandoned integration attempt).
- Minor: "Ikuti warna wallpaper" (`dynamicColor`) is shown on all APIs but only takes effect on API 31+ (`Theme.kt:34`); on API 26–30 the toggle can be enabled with no effect.
- `V2Modal` hardcodes `Color.Black.copy(alpha = 0.72f)` (`V2Kit.kt:1346`) — violates the no-hardcoded-colors convention and does not adapt to AMOLED/light.

---

## 5. Audit D — Stitch v2 Consistency

### 5.1 Screen coverage

- `docs/design/` contains **66 PNGs = 22 screens × 3 themes** matching the Stitch v2 screen map (Splash, Home, Notifikasi, Tambah/Ubah Monitor, Grup + 3 detail grup, 3 detail monitor, Cek DNS, Traceroute, Cek Status Website, Statistik, Pengaturan, Tema & Warna, Saluran Peringatan, Interval Default, Ekspor Data, Tentang UpWatch, Pembaruan Aplikasi).
- Native v2 implementation covers all of them via: `V2SplashHomeScreens.kt` (Splash/Home/Notifications), `V2AddEditMonitorScreen.kt`, `V2GroupScreens.kt`, `V2MonitorDetailScreen.kt`, `V2DnsScreen.kt`, `V2TracerouteScreen.kt`, `V2GlobalScreen.kt`, `V2StatsScreen.kt`, `V2ThemeScreen.kt`, `V2SettingsScreen.kt`, `V2ChannelsScreen.kt`, `V2SettingsModals.kt` (interval/export), `V2AboutUpdateModals.kt` (about/update), plus shared `V2Common.kt`/`V2Kit.kt`.
- The four Tier-3 screens from the Stitch project exist in code (`V2SecurityServerScreen.kt`, `V2SecurityIntegrationScreen.kt`, `V2TrafficAnalysisScreen.kt`, `V2AttackLogScreen.kt`) even though `upwatch_design_system.md:214` says Tier 3 was "tidak dibangun, tidak diekspor ke `docs/design/`". They have no `docs/design` PNG reference, so consistency can only be judged by code/copy, not image comparison.
- **Reference staleness:** `docs/design/` matches the 29 Dec snapshot. `docs/PROGRESS.md:430-456` records a later alignment to a 30 Dec remote that changed Home, Grup, Grup detail, Monitor detail, Statistik, Tambah Monitor, Tema, Notifikasi, Splash, DNS, Traceroute, Status Website. Those newer references (`remote_all/*.png`/HTML) are **not in the repository**, so current screens cannot be re-compared against them. Example: `build/screen-home.png` now shows the newer "Ringkasan Kesehatan" card + 3 filter pills (Semua/Bermasalah/Normal), whereas `docs/design/02-home-dark.png` shows the older 2×2 stat grid + 4 filter pills (Semua/Down/Lambat/Normal) and no "Cek Link Website" card.

### 5.2 Missing / inconsistent components and layout

| Finding | Severity | Evidence |
|---|---|---|
| **Touch targets below 48 dp** on primary interactive controls | High (project convention + Stitch §Accessibility) | `IconBoxButton` default 40 dp (`V2Kit.kt:550`); `GhostIconButton` 36 dp (`:805`); `FilterPill` height 36 dp (`:849`); `ChoicePill` default height 36 dp (`:875`); `RangeTabs`/`AccentSegmented` pills 44 dp (`:920, :966`); search field `minHeight = 44.dp` (`V2GroupScreens.kt:476`). No `minimumInteractiveComponentSize()`/expanded hit area anywhere (`rg` found only `sizeIn` min heights on TextField 48 dp). Stitch spec requires 48×48 dp and "Chip 48px height". |
| **No `@ThemePreviews` on 8 of 18 screen files** | Medium (theme verification gap) | Missing: `V2AddEditMonitorScreen.kt`, `V2ChannelsScreen.kt`, `V2DnsScreen.kt`, `V2GlobalScreen.kt`, `V2MonitorDetailScreen.kt`, `V2StatsScreen.kt`, `V2ThemeScreen.kt`, `V2TracerouteScreen.kt`. This contradicts `docs/PROGRESS.md:469` ("Preview Light/AMOLED semua layar ... lewat `@ThemePreviews`"). |
| **Modal presentation differs from design system** | Medium | `upwatch_design_system.md:179` specifies ModalSheet bottom sheet with scrim, radius 20 px, drag handle, 48 px close button. `V2Modal` (`V2Kit.kt:1329-1376`) is a centered `Dialog` window with custom full-screen dim, 20 dp radius glass card, 24 dp drop shadow, no drag handle/bottom-sheet behavior; close control (`ModalHeader`) uses `IconBoxButton` 40 dp. (Stitch PNGs call them "flying cards", so centered card may match visuals; the documented spec and implementation still disagree.) |
| **Shadows / glow / blur vs Stitch "strictly flat"** | High (spec conflict) | `upwatch_design_system.md:138`: "Strictly flat: zero drop shadows, zero blur, zero glow"; `:154`: "No pulse, blink, or looping decorative animation"; `:219`: no glow/decorative gradients. Implementation has `V2Modal` 24 dp shadow (`V2Kit.kt:1359-1364`), `GlassPill` shadows (10/18 dp per GlassPill code), AGSL blur/refraction, `liquidGlass` sheen gradients, and infinite skeleton shimmer (`Skeleton.kt:57-63`). This is a deliberate conflict with the newer user brief (glassmorphism/motion) but the design system doc was not updated → conflicting sources of truth. |
| **Animated skeleton vs static design** | Low/Medium | Stitch says shimmer placeholder is static in static designs and forbids looping decorative animation; app animates 1300 ms loop (respects `reduceEffects`). |
| **Custom wallpaper additions absent from Stitch** | Info | Tema & Warna working tree adds "Latar belakang aplikasi" (6 options incl. Foto), "Kurangi efek visual" + low-spec warning, and "Ikon launcher" (5 options) (`V2ThemeScreen.kt:323-400`). Not in `docs/design/17-tema-warna-*.png`; they render after the Stitch sections. |
| **Floating glass nav dock not in Stitch references** | Info/Medium layout risk | Stitch reference bottom bar is flat edge-to-edge. Current `TabsHost` floats a 64 dp `GlassPill` over content with bottom padding 112 dp. In `build/screen-home.png` (360×640) the dock overlaps the bottom "Uji semua" banner visible beneath/behind it on the initial viewport; short screens will show content under the pill. |
| **Home filter simplification** | Info | Only 3 pills (`Semua/Bermasalah/Normal`) vs Stitch reference's 4 (`Semua/Down/Lambat/Normal`), per 30 Dec remote decision documented in `PROGRESS.md:436`. |
| **Hardcoded scrim color** | Low | `V2Kit.kt:1346` `Color.Black.copy(alpha = 0.72f)` (see Audit C). HSV picker whites/blacks (`V2ThemeScreen.kt:680-729`) are algorithmic and acceptable. |
| **Type faces** | OK | Inter + JetBrains Mono wired in `ui/theme/Type.kt:14-23` and used via `V2Type.kt`. |
| **Dynamic color toggle on API < 31** | Low | Toggle shown on all APIs; no effect below Android 12 (`Theme.kt:34`). |

### 5.3 Placeholders / honest substitutions and gaps

| Item | Status in UI / code | Reference |
|---|---|---|
| ICMP Ping monitor type | Tab shown with honest note "belum didukung di build ini"; not implemented | `V2AddEditMonitorScreen.kt`; `PROGRESS.md:440` |
| Router ICMP metrics (loss/jitter/hop/TTL) | Not displayed; replaced with TCP metrics + note | `PROGRESS.md:451` |
| PC agent metrics (CPU/temp/memory/storage) | "Tidak tersedia" (needs UpWatch agent) | `V2MonitorDetailScreen.kt:817` area; `PROGRESS.md:452` |
| Wake-on-LAN | "Belum tersedia" | `V2MonitorDetailScreen.kt:817` |
| Email & Discord channels | Rows shown disabled / "Belum didukung di build ini"; header "+" omitted | `V2ChannelsScreen.kt`; `PROGRESS.md:453` |
| Language packs (English, 日本語) | Listed as "Tersedia" with Unduh button → snackbar "belum tersedia di build ini"; only Indonesian exists | `V2SettingsScreen.kt:209`; `PROGRESS.md:404` |
| DNS resolvers | 2 real resolvers (Cloudflare, Google) + custom presets manager, not 5-resolver visual; "N / N Resolver Sinkron" | `V2DnsScreen.kt:335`; `PROGRESS.md:450` |
| Traffic / GeoIP / Bot-AI / Security demo | Real provider integration limited to Cloudflare test/fetch; demo snapshots only when debug "Isi data demo" active; otherwise honest empty states "Belum ada data trafik. Hubungkan Cloudflare…" | `V2StatsScreen.kt:244`, `V2SecurityServerScreen.kt:267`, `V2SecurityViewModels.kt`, `DemoDataController.kt` |
| Traceroute | Requires device `ping` binary; device test showed "Perangkat ini belum mendukung traceroute" | `V2TracerouteScreen.kt`; `PROGRESS.md:454` |
| Lisensi claim in About | `AboutInfoCell("Lisensi", "MIT · Open Source")` | `V2AboutUpdateModals.kt:206` — repo has **no LICENSE file** and project convention forbids LICENSE/claims for UpWatch itself; this cell should be corrected/removed. |
| Update check | `UPDATE_REPO = "Skyvee-Tech/Upwatch-Monitoring"` configured (`app/build.gradle.kts:29`); update available modal exists; trigger requires a newer GitHub release than installed. | `UpdateChecker.kt`, `V2AboutUpdateModals.kt` |
| Release signing | Still debug keystore | `app/build.gradle.kts:37-39` |

### 5.4 Theme behavior

- Palette/theme derivation via `ThemeBuilder` with Light/Dark/AMOLED parity tokens (`Color.kt`, `ThemeBuilder.kt`, `Theme.kt`); `liquidGlass` and `GlassPill` derive all colors from tokens.
- No fake data in release: security demo data is gated to `BuildConfig.DEBUG` ("Isi data demo" button in `V2SettingsScreen.kt:553`); sample/preview data only in `@ThemePreviews`/unit tests.
- Theme parity of new features (glass, wallpaper, launcher icons) is **not verified in light/AMOLED on device** in this audit; no new screenshots exist beyond the dark ones in `build/`.

---

## 6. Consolidated Performance Risks

| Risk | Where | Effect | Mitigation direction |
|---|---|---|---|
| Full-screen glass backdrop layer re-recorded per frame | `V2NavApp.kt:336-342`, `GlassPill.kt:143` | GPU/bandwidth cost on API 33+ while scrolling/pager/skeleton runs; jank risk on mid/low-end | Capture only visible region or throttle/skip re-record when dock idle; keep blur radius small; test on API 33+ device |
| Blur + AGSL chain on nav pill | `GlassPill.kt:287-301` | Per-frame RenderEffect cost | Keep pill-sized layer; benchmark; profile on device |
| Per-card `liquidGlass` gradient draws (3 fills + stroke) | `GlassSurface.kt:45-88`, all `V2Card`/pills/buttons | Many overdraws per scrollable screen | Consider single gradient/solid layering for lists; `reduceEffects` already flattens |
| One infinite transition per skeleton block | `Skeleton.kt:46-79` | 10+ frame callbacks per loading screen; battery | Share one `InfiniteTransition`/animated offset across blocks |
| Low-spec devices don't auto-enable reduced effects | `DevicePerformance.kt`, `V2ThemeScreen.kt:356-365` | Low-end users may get glass/shimmer/backdrop cost by default | Auto-enable or default reduced effects for low-spec |
| 1440 px ARGB background bitmap | `AppBackgroundStore.kt:73`, `AppBackground.kt:160-177` | Up to ~8 MB decoded bitmap kept during composition | Acceptable; consider RGB_565 if memory-critical (quality trade-off) |

---

## 7. Recommended Implementation Order

**P0 — Correctness, trust and accessibility (before next feature phase)**
1. **Runtime-verify the GlassPill AGSL path on API 33+** (real shader parsing, `RuntimeShader`/`RenderEffect` chaining, blur, fallback on `reduceEffects`) and remove or properly wire the unused `dev.shayxo.liquidglass` plugin (`build.gradle.kts:7`).
2. **Fix minimum touch targets** to ≥ 48 dp hit area (`IconBoxButton`, `GhostIconButton`, `FilterPill`, `ChoicePill`, `RangeTabs`/`AccentSegmented` items, Grup search field) without necessarily changing visual sizes; replace hardcoded modal scrim with a theme token.
3. **Wallpaper completeness:** add persisted crop/reposition (normalized rect/offset/zoom), blur radius, brightness, and overlay-opacity controls, thread them through `AppSettings`/`SettingsStore`/`V2ThemeScreen`/`AppBackground`/`AppBackgroundStore`; verify contrast over arbitrary photos and restart persistence on device. Add unit tests for defaults/migration/settings.
4. **Contrast guarantee for glass over photos:** clamp/fill alpha or increase scrim behind glass surfaces; verify 4.5:1 text contrast on light/dark/AMOLED with a bright custom photo; include nav pill/active bubble.

**P1 — Motion Design System**
5. Create a small v2 motion primitives module (tokens + reduce-motion resolver aware of both `reduceEffects` and system scale) and implement the 9 missing animations: Press Scale (0.98), Fade In Up, Stagger List (`animateItem`/staggered enter), Shake (validation errors), Count Up, Badge Crossfade, Shared Element Expand (detail/hero/modal), Line Draw-in and Bars Grow (~600 ms), plus a linear Indeterminate Progress Bar. Align screen transitions to ≤ 300 ms and fix the `EXIT_MS`/`ENTER_MS` mismatch.
6. Optimize motion/glass performance: shared skeleton transition, backdrop re-record throttling, low-spec default reductions; profile on API 30 and API 33+ devices.

**P2 — Stitch v2 consistency & documentation**
7. Re-export or add the 30 Dec Stitch references to `docs/design/` so the code can be checked against its actual source-of-truth; update `upwatch_design_system.md` to reconcile "strictly flat / no blur / no looping animation" with the approved glassmorphism + motion direction.
8. Add missing `@ThemePreviews` for the 8 screen files; align modal presentation (bottom-sheet/drag handle/48 dp close) or update the design-system description; capture Light/AMOLED verification.
9. Correct content issues: remove/replace "Lisensi: MIT · Open Source" claim; keep honest placeholder messaging for ICMP/PC agent/WoL/Email/Discord/language packs; document the v1.3.x uncommitted features in `docs/PROGRESS.md` and bump version when ready.

**P3 — Release hygiene**
10. Replace debug signing with a release keystore before distribution; run full `testDebugUnitTest assembleDebug assembleRelease lintDebug` and device verification (API 26/30/33+; font scale 1.3; TalkBack) before the next release tag.

---

## 8. Verification & Limitations

- **Audit method:** static source inspection of the working tree (`git status`/`git diff`, `rg`, file reads), cross-checked against `docs/PROGRESS.md`, `docs/PRD-UpWatch-v2.md`/`docs/PRD.md`, `stitch_upwatch_project/upwatch_design_system.md`, `docs/design/*.png`, and existing debug screenshots in `build/` (`screen-home.png`, `v14-bg-applied.png`, `v14-theme-mid.png`, `v14-picker.png`).
- **Build/test/lint run (executed against the working tree):** `.\gradlew.bat testDebugUnitTest assembleDebug lintDebug --console=plain` → **BUILD SUCCESSFUL** (exit 0) in 27 m 52 s, 61 tasks executed; full output in `build/audit-gradle.log`.
  - `testDebugUnitTest`: **42 test suites, 304 tests, 0 failures, 0 errors, 0 skipped** (XML reports in `app/build/test-results/testDebugUnitTest`; up from 41 classes / 302 tests recorded for v1.3.0 in `PROGRESS.md:491`, the addition being the uncommitted `DevicePerformanceTest.kt`).
  - `assembleDebug`: OK; `app/build/outputs/apk/debug/app-debug.apk` = 26,905,542 bytes (01 Jan 2027 10:31).
  - `lintDebug`: **0 errors, 15 warnings** (`app/build/reports/lint-results-debug.xml`; warnings include `ModifierParameter` ×4, `GradleDependency` ×2, `UseKtx` ×2, plus `AndroidGradlePluginVersion`, `CustomX509TrustManager`, `DataExtractionRules`, `InsecureBaseConfiguration`, `NewerVersionAvailable`, `ObsoleteSdkInt`, `UnusedAttribute`).
- **No application source was modified.** Only `docs/AUDIT-REPORT.md` (new) and `docs/PROGRESS.md` (audit section appended) were changed.
- **Not verified / limitations:**
  - No API 33+ device/emulator available for this audit → AGSL shader, RenderEffect blur and visual glass rendering are **code/compile-level only**.
  - Tinydroid (API 30) **was re-run for a follow-up device test** (see §8.1): fallback glass, picker/apply/persistence, Light/Dark switching, reduced-effects toggle and tab smoke test passed; AGSL path remains untested because the device is API 30.
  - No Cloudflare credentials / live provider test; Cloudflare/WAF, traffic, GeoIP, Bot/AI and security demo data are code-inspected only.
  - `docs/design` reference PNGs are a stale 29 Dec snapshot relative to the 30 Dec remote alignment; exact visual diff against the newest Stitch renders is not possible from the repo contents.
  - Test count now: 42 suites / 304 tests (vs 41 / 302 for v1.3.0 in `PROGRESS.md:491`; the added uncommitted `DevicePerformanceTest.kt` is the only new test class). No tests exist for `AppBackgroundStore`, `liquidGlass`/`GlassPill`, or skeleton/animations.

### 8.1 Tinydroid follow-up device test (API 30, 360×640 mdpi, 1 Jan 2027)

Executed against the audit debug APK (`app/build/outputs/apk/debug/app-debug.apk`, 26,905,542 bytes) on Tinydroid v0.11.4 via `adb -s localhost:5555`; screenshots saved in `build/tinydroid-*.png`.

| Check | Result | Evidence |
|---|---|---|
| Install + cold launch | Pass, no crash (`AndroidRuntime:E` empty; PID alive after all tests) | `build/tinydroid-home.png` |
| API 30 glass fallback (`liquidGlass` surfaces, `GlassPill` dock without AGSL) | Pass: translucent gradient cards/buttons with rim; dock renders glass-look fallback; no blur expected/observed | `tinydroid-theme-top.png`, `tinydroid-theme-s1.png`, `tinydroid-tab-grup.png` |
| Gallery/document picker for custom wallpaper | Pass: `GetContent("image/*")` opened DocumentsUI "Choose a picture"; picked `Pictures/upwatch-test.jpg` (bright yellow/blue/white test image) | `tinydroid-picker.png` |
| Apply custom photo + downscale/store | Pass: `files/backgrounds/custom.jpg` rewritten (49,401 bytes, 10:47), DataStore `background_id = custom` | `tinydroid-bg-applied.png` |
| Persistence after force-stop + relaunch | **Pass**: Home after restart still showed the custom photo; `background_id = custom` in `settings.preferences_pb` | `tinydroid-home-custom.png`, `settings-after.pb` |
| Light/Dark theme with custom photo | Pass functionally (theme_mode switched LIGHT → DARK and restored); **contrast issue confirmed**: labels/subtitles rendered directly on the photo (e.g. "Pratinjau langsung", "Ikon bawaan; launcher…", "Diperbarui 10.48") become low-contrast over the bright photo in both themes, while cards remain readable | `tinydroid-theme-light.png`, `tinydroid-home-custom.png` |
| "Kurangi efek visual" toggle | Pass: toggle persists (`reduce_effects` true observed), low-spec warning hides when on, cards switch from gradient sheen to flat fill + outline | `tinydroid-reduce-after2.png` |
| Launcher icon selection | Pass: selecting "Merah" persisted `launcher_icon_id = merah`; restored to `default` | `tinydroid-reduce-after.png`, `settings-restore2.pb` |
| Tab smoke test (Home, Grup, Statistik, Pengaturan) + Detail Monitor | Pass: all render with API 30 fallback; active dock bubble/tint settle on selected tab; no crash | `tinydroid-tab-home.png`, `tinydroid-tab-grup.png`, `tinydroid-tab-stats.png`, `tinydroid-detail.png` |
| Missing wallpaper controls (crop, blur, brightness, overlay opacity) | Confirmed absent on device: only the 6 background cards + "Kurangi efek visual" exist | `tinydroid-theme-bg.png` |
| AGSL shader path (API 33+) | **Still not verified** — Tinydroid is API 30 | — |

Device state was restored after testing to Dark + AMOLED, accent red, plain background, default launcher icon, `reduceEffects` off. Note: dragging vertically while the pointer starts on the HSV color picker/sliders was captured by the picker's drag handler instead of scrolling (draft picker color changed without saving; stored accent unchanged) — a minor scroll-gesture conflict on the Tema & Warna screen.
