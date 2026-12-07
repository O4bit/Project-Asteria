# Project Asteria — Material 3 Expressive Design System

This document is the single source of truth for Project Asteria's visual language, motion system, and shared UI primitives. **Every new screen, sheet, dialog, or component update must follow these rules.**

## 1. Core Surface, Color & Shape Tokens

- **Theme**: Material You follows the system palette, Default uses Asteria's blue and midnight tones, and Monochrome removes hue. The AMOLED switch uses a black base in dark mode.
- **Card & Container Hierarchy**:
  - Featured cards use `surfaceContainerHigh`. Standard cards use `surfaceContainer`. `asteriaCardColors` supplies the translucent fill and `onSurface` text, with rounded corners and a subtle outline on the card.
  - Pinned headers use 22 dp bottom corners. Settings and reader details blur the content that scrolls under the header when Frosted surfaces is on.
  - Inner thumbnails & stat tiles: `RoundedCornerShape(14.dp)` to `16.dp`.
  - Floating navigation dock: 60 dp tall, at most 440 dp wide, with 20 dp side margins, 10 dp above the system navigation inset, and 28 dp corners. Use a 20 dp Haze backdrop blur with a `surfaceContainerHigh` tint at 60% on light surfaces and 70% on dark surfaces, a 1 dp `outlineVariant` border at 58%, and an 8 dp shadow.
  - Filter chips: morphing squircle/pill (`12.dp` corner radius when selected, `20.dp` when unselected).
- **Status Colors** (always paired with `PulsingBeaconDot` when live/active):
  - Nominal / Go / Sunlit: `#10B981` (emerald) or `Color.Primary`.
  - Live Flight / Orbit Telemetry: `#38BDF8` (cyan).
  - Tentative / TBC / TBD / Caution: `#F59E0B` (amber).
  - Hold / Failure / Error: `#EF4444` or `MaterialTheme.colorScheme.error`.

## 2. Mandatory Shared Components (Never Re-invent Locally)

Shared primitives live in [AsteriaDesignSystem.kt](app/src/main/java/space/o4bit/projectasteria/ui/components/AsteriaDesignSystem.kt), [AsteriaScreenChrome.kt](app/src/main/java/space/o4bit/projectasteria/ui/components/AsteriaScreenChrome.kt), [SpaceAnimations.kt](app/src/main/java/space/o4bit/projectasteria/ui/components/SpaceAnimations.kt), and [AsteriaSettingComponents.kt](app/src/main/java/space/o4bit/projectasteria/ui/components/settings/AsteriaSettingComponents.kt).

| Need | ALWAYS Use | NEVER Use |
|---|---|---|
| Top app bars | `AsteriaHeader` with `AsteriaTopBarTitle` and `AsteriaBackButton` where a route can go back | Inconsistent title weights or back icons |
| Fixed 3–4 sub-tab selectors | `AsteriaSegmentedBar(...)` (full-width non-scrolling pill track) | Micro-scrolling `LazyRow` of `FilterChip`s |
| Full-screen or inline loading indicator | `AsteriaLoadingIndicator(...)` uses Material 3 Expressive `ContainedLoadingIndicator` with its default circular container for screen loading and `LoadingIndicator` in compact layouts | Hand-drawn motion and shapes |
| Pull-to-refresh wrapper | `AsteriaPullToRefreshBox(...)` uses `PullToRefreshDefaults.LoadingIndicator` | A custom progress animation |
| Filter & category chips across tabs | `AsteriaFilterChip(...)` | Mixing raw `FilterChip`, `InputChip`, and custom chips |
| Sort direction toggle | `AsteriaSortDirectionButton(...)` | Static arrow icon buttons |
| Top bar Settings action | `AsteriaSettingsIconButton(...)` (reads `LocalSettingsReturnNonce` and spins on return from Settings) | Plain `IconButton(Icons.Default.Settings)` |
| Floating bottom navigation dock | `AsteriaBottomNavigation` in the main pager and Settings | Separate custom nav bars or pill docks |
| Positive toggle actions (Pin / Reminder / Favorite) | `StarburstIconButton(...)` | Static un-animated toggle `IconButton` |
| Live telemetry / status indicator | `PulsingBeaconDot(...)` | Static dot |
| Expandable full-resolution image viewer | `FullscreenImageDialog(...)` | Non-clickable static hero images |

## 3. Consistent Motion & Navigation Contract

- **Screen Transitions (`AsteriaNavGraph.kt`)**:
  - Push and button back use a 300 ms depth transition, with a 90 ms fade-out and a 210 ms fade-in. Predictive back follows the gesture with a 0.9 scale on the departing screen and reveals the previous destination.
  - Fullscreen & Detail Sheets (`fullscreen`, `explanation`): Shared-Axis-Y + Scale (`slideInVertically` / `slideOutVertically` + `scaleIn(0.94f)` / `scaleOut(0.94f)`).
  - Always respect `Settings.Global.TRANSITION_ANIMATION_SCALE`.
- **Settings Gear Feedback**:
  - `AsteriaNavGraph` increments `LocalSettingsReturnNonce` whenever navigating back from `"settings"` to `"main"` (both button back and system predictive swipe-back), causing `AsteriaSettingsIconButton` to play a crisp counter-clockwise `-360f` spin on return.
- **Per-Tab Bottom Nav Animations**:
  - Each tab icon plays a brief domain-matched entrance on selection (twinkle pop, tilt, rocket liftoff nudge, orbital wobble, planetary spin) inside `Modifier.graphicsLayer`.
  - Dock taps slide across one page. For farther destinations the pager first moves beside the target. Horizontal swipes follow the Compose pager gesture.
- **Performance Rule**:
  - Drive continuous/frame-rate animations in `Canvas`, `Modifier.drawBehind`, or `Modifier.graphicsLayer` so layout/composition is not invalidated per frame.

## 4. Tab Ordering & Visual Cleanliness

- Main bottom navigation order: `APOD` -> `News` -> `Satellites` -> `Launches` -> `Planets`.
- Settings navigation order: `Appearance` -> `General` -> `About`. Use a 2 dp gap between connected Appearance rows, with 20 dp outer corners and 4 dp joining corners.
- **Floating Glass Dock**: `AsteriaBottomNavigation` and `LandscapeNavPanel` float over the content. Use `hazeSource` on the tab pagers and apply `hazeEffect` at one-third input resolution. Draw the animated app background separately from the blur, pace ambient animation at about 30 fps, and pause it during scrolling and tab changes. Mount the dock as an overlay so every scrolling tab can use `LocalFloatingNavBarHeight.current` as trailing content padding. Tab scaffolds use `WindowInsets.statusBars`.
- **Title Consistency**: Secondary main tabs (`Space News`, `Satellites`, `Launches`, `Solar System`) use text-only `AsteriaTopBarTitle(...)`. The Home `Project Asteria` bar carries the brand icon. Destination titles use `onSurface`, and detail screens use auto-mirrored back arrows. The dock uses an icon and label for each destination, with a pill marking the selection.
- **No Badge Clutter**: Keep at most 1 status pill and 1 primary metric badge per card; move auxiliary labels (provider, rocket vehicle, category) inline into clean eyebrow typography.
- **Planet Database Simulated Views**: Only show the `"Simulated View"` / `"Show Photo"` toggle pill when `CelestialBodyImageProvider.resolveDirectPhotoUrl(body)` is non-null. Objects without a direct photograph render the procedural `CelestialBodyArtwork` simulation directly.

## 5. Code Hygiene Rules

- Zero code comments (`//`, `/* */`, KDoc) and zero emojis in `.kt` files.
- Keep `foss` flavor 100% free of Firebase/GMS references.
