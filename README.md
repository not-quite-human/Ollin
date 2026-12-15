# Ollin

Projelerin, tek akışta. / Your projects, in one flow.

Ollin is a calm, minimal Android app by **Tuğra Çimen** for keeping track of the free-tier developer services you use: usage vs. limits, reset countdowns, setup guides, confirmed actions, alerts and a home-screen widget. Everything stays on your device — there is no Ollin backend, no analytics, no ads and no tracker.

## Features

- **Offline-first dashboard:** each connection is a card with the nickname, generic category label, usage vs. limit, reset countdown in your time zone, source badge (`API`, estimate, manual or unknown) and any refresh error. Cached data stays visible offline.
- **Setup guides:** step-by-step checklists with checked-off progress, least-privilege token scopes and links that open in Custom Tabs. Service names appear only as plain text on connect, setup and credentials screens.
- **Encrypted credentials:** tokens are encrypted at rest with Tink AES-256-GCM under a non-exportable Android Keystore key. The credentials screen uses `FLAG_SECURE`, masks fields by default and can require biometrics to reveal them.
- **Confirmed actions:** redeploy, suspend/resume, restore or update DNS only after a dialog that explains the effect. Nothing runs in the background.
- **Alerts and widget:** usage thresholds, expiry, inactivity and rejected credentials notify through a dedicated channel; the Glance widget shows the connections closest to their limits. Notification/widget text uses nicknames and category labels only.
- **Limits data, not code:** supported connectors, setup text, credential specs, limits and reset rules live in `limits/limits.json`. The app bundles it and can fetch a newer, validated copy over HTTPS.
- **English and Turkish:** all strings live in `values/` and `values-tr/`; the app follows the system language (Android 13+ per-app language settings).

## Requirements and setup

- JDK 17 (Android CI runs on Temurin 17)
- Android SDK with API 37.1+ (`compileSdk 37.1`, `targetSdk 37`, `minSdk 26`)
- Python 3.12 + `jsonschema` only for the limits validation scripts

```bash
git clone <repo-url> Ollin
cd Ollin

# Point Gradle at your Android SDK if ANDROID_HOME is not set:
#   echo "sdk.dir=/path/to/Android/Sdk" > local.properties

./gradlew :app:assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/`. Versions, signing and release artifacts are handled by GitHub Actions; see `.github/workflows/android-release.yml` and `docs/ACTIONS.md`.

Run the same checks as CI locally:

```bash
./gradlew spotlessCheck lintDebug brandCheck testDebugUnitTest verifyRoborazziDebug assembleDebug

# Limits data (needs `pip install jsonschema`)
python3 .github/scripts/data_check.py validate --file limits/limits.json --schema limits/schema.json
python3 .github/scripts/data_check.py links --file limits/limits.json
./gradlew :core:limits:testDebugUnitTest

# Minified release build (R8 + resource shrinking; unsigned without release env vars)
./gradlew :app:assembleRelease

# Auto-format Kotlin
./gradlew spotlessApply

# Update Roborazzi screenshots only when the design changed on purpose, then inspect the PNGs
./gradlew recordRoborazziDebug
```

## Architecture

Single-activity Jetpack Compose app, MVVM with unidirectional data flow. Room is the single source of truth for what the screens render; network refreshes write to Room. Hilt wires everything; the connectors are a Hilt `Set<Connector>` multibinding.

| Module | Responsibility |
|---|---|
| `:app` | `MainActivity` (`FragmentActivity` for `BiometricPrompt`), `OllinApplication`, Hilt entry points, `NavigationSuiteScaffold` + type-safe `NavHost` (`ui/OllinApp.kt`), R8 rules. |
| `:core:model` | Pure Kotlin domain types: `Category`, `ConnectorId`, `MetricSource`, `UsageLevel`, `UserSettings`, `Connection`. |
| `:core:limits` | `limits.json` model, `LimitsParser`, `ResetRule.nextReset`, `Countdown` (TR/EN), reset calculator. |
| `:core:designsystem` | Graphite theme (light/dark × standard/medium/high contrast), Inter typography, `tabular()` figures, spacing, icons, `UsageCard`, `SectionHeader`, M3 experimental wrappers. |
| `:core:database` | Room v2 (`connections`, `setup_progress`, `metrics`) with exported schemas and auto-migrations. |
| `:core:security` | `CredentialStore`: Tink AES-256-GCM with an Android Keystore master key; encrypted blobs in a separate DataStore file, connection id as associated data. |
| `:core:network` | `Connector` contract, typed `ConnectorError`, HTTP status mapping, Ktor/OkHttp client with HTTPS-only check and redacting debug logger. |
| `:core:data` | Repositories (settings DataStore, limits bundled/remote, connections, metrics cache), `buildUsageItems`, connector registry, `UsageRefresher` + `RefreshWorker`, alert rules/checker, `DataWiper`. |
| `:connector:*` | One module per integration: read-only usage mapping with fixtures, `resources()` and `perform()` for confirmed actions. |
| `:feature:dashboard` | Usage cards, pull-to-refresh + refresh button, remove confirmation, other-connections section. |
| `:feature:setup` | Add-connection categories, setup checklist, nickname and connection creation. |
| `:feature:credentials` | Masked credential fields, reveal gate, Test/Save/Delete, `FLAG_SECURE`. |
| `:feature:actions` | Resource list, confirmation dialog, result snackbars. |
| `:feature:settings` | Appearance, time zone picker, refresh interval, alerts, language, limits URL, biometric lock, wipe-all, About, Licenses. |
| `:feature:alerts` | Notification channel and localized alert text. |
| `:widget` | Glance widget and refresh listener (redrawn after each refresh; never calls services itself). |

Data flow: `Connector` → `UsageRefresher` → Room `metrics` → repositories/`buildUsageItems` → ViewModels → screens; `RefreshWorker` schedules periodic read-only refreshes with a network constraint and exponential backoff. Alerts are checked after each refresh; the widget is told to redraw after each refresh.

## Adding a connector

1. Verify the service's official API, auth/token docs and free-tier pricing page. Record every URL and today's date. If an endpoint or metric is not documented, add an open question instead of guessing.
2. Add the connector to `limits/limits.json`: `id`, `category`, `displayName`, URLs, `setup` steps in TR + EN, `credential` fields/scopes/create-token URL, `limits` and reset rules, `verifiedOn` and `sourceUrls`. Bump the top-level `version`. Update `limits/schema.json` only for a genuinely new field.
3. Create `:connector:<id>` implementing `:core:network`'s `Connector`; bind it with `@IntoSet` in a Hilt module. Map responses to `MetricReading` with the correct `MetricSource`; map errors to `ConnectorError`.
4. Add MockEngine tests with fixture JSON in `src/test/resources` and fake tokens (`test-token-0000`). Test reset rules for that connector.
5. Keep brand neutrality: the service name comes only from `displayName`; UI, notifications and widget use category labels and nicknames. No logos or brand colors.
6. Run the checks above and update `CHANGELOG.md`.

## Updating limits

`limits/limits.json` + `limits/schema.json` are the single source of truth. Verify changes on official docs, then:

1. Update the limit/reset rule, set `verifiedOn` to today and refresh `sourceUrls`.
2. **Increment the top-level `version` by 1** on every change; the publish workflow refuses equal or lower versions.
3. Run:
   ```bash
   python3 .github/scripts/data_check.py validate --file limits/limits.json --schema limits/schema.json
   python3 .github/scripts/data_check.py links --file limits/limits.json
   ./gradlew :core:limits:testDebugUnitTest
   ```
4. Note old → new values and sources in the PR. Never edit `limits-live`, tags or the live Pages site by hand.

`Publish limits` validates, publishes to GitHub Pages, smoke-tests the live file and rolls back to the last good version on failure. `Limits audit` opens an issue when dates are stale or source URLs break.

## Quality, accessibility and security

- **Accessibility:** `AccessibilityScanTest` renders every screen and checks labeled controls, 48 dp touch targets, headings, toggle/radio semantics, merged usage-card summaries, progress ranges and no live regions. `ContrastTest` checks every fixed palette for ≥ 4.5:1 text contrast. Usage cards use tabular figures and 200% font-scale screenshots live under `src/test/snapshots/`.
- **R8:** release builds shrink code and resources (`app/proguard-rules.pro` keeps kotlinx.serialization serializers, Hilt, Room, WorkManager, Glance and Tink entry points). Verify with `./gradlew :app:assembleRelease`.
- **Secrets:** tokens never appear in logs, backups, exports, notifications or screenshots; backup/data-extraction rules exclude the keyset and credentials store. "Delete all data" wipes Room, DataStore, credentials and the Keystore key.
- **Network:** HTTPS only; no third-party calls other than the connected services' official APIs and the limits URL. The debug logger prints method, host, path and status only.
- **Brand check:** `./gradlew brandCheck` fails if a service display name from `limits.json` appears in Android resources or store-listing text.

## Disclaimer

Ollin, Tuğra Çimen tarafından geliştirilen bağımsız bir uygulamadır. Bahsedilen hiçbir hizmetle bağlantılı değildir; bu hizmetler tarafından onaylanmamış veya desteklenmemektedir. Tüm ticari markalar sahiplerine aittir.

Ollin is an independent app by Tuğra Çimen. It is not affiliated with, endorsed or sponsored by any service it connects to. All trademarks belong to their respective owners.

## Author and licenses

Built by **Tuğra Çimen**.

Bundled assets: Inter typeface (SIL Open Font License 1.1) and Material Symbols icons (Apache License 2.0); full texts are available in Settings → Licenses and in `core/designsystem/src/main/res/raw/`. Third-party libraries are listed in Settings → Licenses.
