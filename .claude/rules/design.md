---
paths:
  - "**/designsystem/**"
  - "**/ui/**"
  - "**/feature/**"
  - "**/widget/**"
  - "**/src/main/res/**"
---

# Design rules: very simple, modern

Goal: calm, content-first. Numbers and states are the focus; chrome is nearly invisible. Full rationale: `docs/AGENT_BRIEF.md` §4.

## Color
- Fixed neutral graphite seed palette from Material Theme Builder (light + dark × standard/medium/high contrast), kept in `:core:designsystem`.
- Dark mode is AMOLED: background/surface are pure black (#000000), containers sit just above black (`ColorScheme.amoled()`, also applied over dynamic color). Same for the widget background, the window/launch screen and the launcher icon's night layers.
- Dynamic color is opt-in (Settings, API 31+), off by default.
- Saturated color only for meaning: warning (≥ 80% usage), error (≥ 95%, expired, failed). Always with an icon and text.
- No service-specific colors.

## Type
- Inter variable font (OFL 1.1) bundled in `res/font`; OFL text in Settings → Licenses. Verify Turkish glyphs (ğ Ğ ş Ş ı İ ç Ç ö Ö ü Ü) with a test.
- Tabular figures (`tnum`) for all numbers and countdowns.
- Mostly `titleMedium`, `bodyMedium`, `labelLarge`; one large number on detail screens at most.

## Components
- Use: `Card`/`OutlinedCard`, `ListItem`, determinate `LinearProgressIndicator`, `SegmentedButton`, `FilterChip`, small `TopAppBar`, `NavigationSuiteScaffold`, `ModalBottomSheet`, `SecureTextField`, `Snackbar`.
- Motion: `MaterialTheme.motionScheme` standard, subtle; respect "remove animations".
- Avoid: Expressive shape-morphing, `MaterialShapes`, wavy progress in lists, morphing loading indicators, large FABs, gradients, illustrations, glass effects. Stable APIs only; anything experimental goes behind a designsystem wrapper.

## Layout
- Edge-to-edge, predictive back, no orientation/aspect locks; adaptive layouts for tablets/foldables.
- 8dp grid, 16dp screen margins, 12dp between cards.
- Usage card: nickname · category label · progress bar · "320 / 500 build" · "Sıfırlanma: 16 g 4 sa (1 Oca 03:00)" · source badge (API / Tahmin / Bilinmiyor) · overflow actions.
- Countdown: > 1 day "3 g 4 sa", < 1 day "4 sa 12 dk", < 1 h "12 dk"; update at most once a minute.
- Every screen has designed empty, loading (skeleton), offline (cached + "son güncelleme") and error states.

## Widget (Glance)
- `GlanceTheme`; fallback `ColorProviders` from our palette below API 31. Resizable incl. 2x1 + two larger sizes, system corner radius, 48dp targets, light/dark, in-widget errors, generated picker preview. Category labels and nicknames only.

## Accessibility
- Contrast ≥ 4.5:1 (3:1 large text); 48dp targets; font scale up to 200% without truncating key numbers.
- Progress exposes `progressBarRangeInfo`; section titles `heading()`; each card merges into one spoken unit. No live regions on countdowns.

## App icon
- Adaptive icon (108dp layers, art inside 66dp safe zone) + monochrome layer. Night variant: light graphite mark on a pure black background (`drawable-night`, `values-night`), checked by `LauncherIconTest`. Simple geometric "O" suggesting movement; must not resemble any existing brand mark.
