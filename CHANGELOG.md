# Changelog

All notable changes to Ollin. Releases are created by `.github/workflows/android-release.yml`; this file is updated at the end of every phase.

## [Unreleased]

### AMOLED dark theme (2026-12-15)

- Dark mode uses pure black (#000000) backgrounds and surfaces in every contrast level, with a container ladder just above black so cards and sheets keep an edge; the same applies over dynamic color.
- Launcher icon: night variant with a light graphite mark on a black background; the dark window and launch screen are black too. `LauncherIconTest` checks ≥ 3:1 contrast by day and night.
- Widget background is pure black at night.

### Phase 6 – Polish (2026-12-15)

- Accessibility pass: `AccessibilityScanTest` scans every screen for labelled controls, 48 dp touch targets, headings, toggle/radio roles, merged usage-card semantics, progress ranges and absence of live regions; `ContrastTest` verifies ≥ 4.5:1 text contrast across all light/dark × standard/medium/high fixed palettes.
- Accessibility fixes: setup-step checkboxes keep their toggle state/role/action, zone picker exposes selected radio state, clickable settings/add rows have button roles, usage cards expose `stateDescription`, About has a heading.
- R8 keep rules for kotlinx.serialization, Hilt/Dagger, Room, WorkManager/Hilt workers, Glance, Tink and Ktor/OkHttp; verify with `./gradlew :app:assembleRelease`.
- README: setup, architecture/module map, adding a connector, updating limits, accessibility/quality/security notes, disclaimer and author.

### Phase 5 – Alerts and widget (2026-12-15)

- Alert rules: 80% and 95% of a limit, expiry within 3 days, inactivity pause within 2 days, rejected credentials. Each condition notifies once while it holds and again only after it clears and comes back.
- Notifications: own channel, nickname + category label only (tested against every `displayName`), tap opens the app. Off by default; the Settings switch asks for the notification permission on Android 13+.
- Home-screen widget (Glance): connections closest to their limits with percent or countdown, warning/error colors, empty and refresh-failed states, responsive from 2×1 up; system colors on Android 12+, the graphite palette below. Redrawn after each refresh.
- "Tüm verileri sil" also clears the alert history.

### Phase 4 – Confirmed actions (2026-12-15)

- Connector contract: `resources()` (read-only list of what can be acted on, with the actions possible in its current state) and `perform()`.
- Actions: redeploy a static site (retries the production deployment), redeploy / suspend / resume a web service, restore a paused Postgres project, point a dynamic-DNS subdomain at this device's IP. Each runs only after a dialog that says what will happen; nothing runs in the background.
- Dynamic DNS connector: no "Test" call (the only API call changes the record); the token travels only in the HTTPS query string, which the logger never prints.
- Actions screen per connection (overflow menu → Actions) with result snackbars and actionable errors (missing write permission, plan limit, rate limit). Connections without tracked limits get an "Other connections" section on the dashboard.
- `limits.json` v2: optional write permissions listed in the setup guides; action endpoints added to `sourceUrls`.

### Phase 3 – Read-only connectors and background refresh (2026-12-15)

- `:core:network`: Ktor client (OkHttp engine) that refuses non-HTTPS requests, timeouts, and a debug-only logger that prints method, host, path and status only (no headers, bodies or query strings). HTTP status → typed `ConnectorError` mapping.
- Connectors (`:connector:*`, read-only, MockEngine fixture tests): static hosting projects and this month's builds (estimate), serverless requests today (GraphQL analytics), free Postgres expiry from the API's `expiresAt`, Postgres project count and busiest-project compute (estimate), active project count, and an AI API key check that never sends a prompt. Instance hours, AI neurons, storage and inactivity stay "not available" (PLAN D3, Q4, Q6, Q8).
- Room v2 (auto-migration): `metrics` cache; the dashboard reads only from it. Last refresh time and per-connection error with an actionable message; pull to refresh plus a refresh button.
- WorkManager periodic refresh at the interval from Settings, network constraint, exponential backoff on rate limits.
- Remote limits file: conditional GET (ETag), taken only when it parses and its `version` is higher; the bundled copy stays the fallback.
- Removing a connection now also deletes its encrypted credentials and cached readings.
- PLAN Q7 (Supabase base URL) and Q9 (Gemini key header) answered from the official docs.

### Phase 2 – Secure credentials (2026-12-15)

- `:core:security`: credentials encrypted with Tink AES256-GCM; the keyset is wrapped by a non-exportable Android Keystore key. Blobs live in their own DataStore file, bound to the connection id as associated data. Both files are excluded from cloud backup and device transfer.
- Credentials screen: `FLAG_SECURE`, masked fields, reveal behind BiometricPrompt / device credential when the biometric lock is on, save, Test (only on tap), delete with confirmation.
- Settings: biometric lock toggle and "Tüm verileri sil" (Room, DataStore, credentials and the Keystore key) with confirmation.
- Typed connector errors and the `Connector` / `ConnectorRegistry` contract; Test shows "not available" until connectors land.
- Tests: encryption round trip, nothing readable at rest, no replay across connections, wipe, no token in log output, backup rules, masked UI.

### Phase 1 – Skeleton and automation fit (2026-12-15)

- Gradle 9.9.4, AGP 9.5.3, Kotlin 2.5.0, `build-logic/` convention plugins, version catalog.
- `brandCheck` (service names from `limits/limits.json` must not appear in resources or store text) with its own tests; `copyLimitsToAssets` via the AGP Variant API.
- `limits/schema.json` (draft 2020-12) and `limits/limits.json` v1: 9 connectors verified on 2026-12-15 against the official pages listed in each `sourceUrls`. Not included yet: Kaggle (no official source for GPU/TPU quotas), DuckDNS subdomain cap (not on the spec page).
- `:core:limits` parser + app-side validation; test that parses the real file (used by `Publish limits`).
- Reset-rule calculator (Daily, Weekly, MonthlyCalendar, Rolling, ExpiresAt, None) with DST, month-end, leap-year and Sunday tests; TR/EN countdown text.
- Design system: graphite palette (3 contrast levels × light/dark), opt-in dynamic color, Inter variable font, tabular figures, Material Symbols, usage card with merged accessibility semantics; Roborazzi screenshots.
- Navigation shell (adaptive navigation suite), settings (time zone, refresh interval, dynamic color, contrast, language, limits URL), About with the independence disclaimer, Licenses.
- Offline dashboard (cards per limit, closest to the limit first, minute countdowns in the user's zone, remove with confirmation) and add-connection flow with setup guides from config and saved checklist progress.
- CI: `detekt` removed from `GRADLE_TASKS` (owner decision D1) until a stable Detekt supports Kotlin 2.5.

### Deviations from docs

- `compileSdk` 37.1 (Compose BOM 2026.12.00 requires it); `targetSdk` 37.
- Robolectric screenshot tests run on SDK 34 because SDK 35+ needs Java 21 and CI uses JDK 17.
