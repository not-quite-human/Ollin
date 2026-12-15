# CLAUDE.md – Ollin

## What this is

Ollin is a calm, minimal native Android app (100% Kotlin, Jetpack Compose) by **Tuğra Çimen**. It monitors and manages the free-tier developer services one person uses (static hosting, serverless, Postgres, AI APIs, GPU notebooks, dynamic DNS): usage vs. limits, reset countdowns, setup guides, alerts, a widget. No backend: the app calls each service's official API directly.

## Read first

- `docs/AGENT_BRIEF.md` – full product and engineering brief (source of truth for scope)
- `docs/ACTIONS.md` – what GitHub Actions already automates and what the repo must provide for it
- `docs/PLAN.md` – build plan, verified endpoints, owner decisions (§9a), open questions (§10)
- `docs/research/marka-tasarim-otomasyon.md` – research behind brand/design/automation choices (Turkish)

## Hard rules (never break)

1. **Brand neutrality.** No third-party logos, icons, brand colors, fonts or screenshots anywhere. No service name in the app name, package, store listing, icons, feature names, notifications or widget. Users see category labels and their own nicknames; service names appear only as plain text on connect/setup/credentials screens and only via `limits/limits.json`. Details: `.claude/rules/brand.md`.
2. **Secrets.** API tokens are encrypted with an Android Keystore-backed key. Never log, back up, export or screenshot them. Never put tokens, keystores or passwords in the repo, in `CLAUDE.md`, or in test fixtures. Details: `.claude/rules/security.md`.
3. **No guessing APIs.** Only documented official endpoints. Unknown → TODO + "not available" UI state + entry in `docs/PLAN.md` → Open questions.
4. **Automation owns releases and data publishing.** Never bump versions, build release artifacts for distribution, create tags, touch `limits-live`, or rewrite `.github/`. Details: `.claude/rules/workflows.md`.
5. **Limits data contract.** `limits/limits.json` keeps a top-level integer `version` (+1 on every change), `verifiedOn` ISO dates and `sourceUrls` arrays. Details: `.claude/rules/limits-data.md`.
6. **No account-multiplying features.** Nothing that helps evade per-account free-tier limits. No automated sign-up or captcha handling.

## Commands

<!-- TODO(Phase 1): confirm these once the build exists; add module-specific commands. -->

```bash
# Full local check (same as CI)
./gradlew spotlessCheck lintDebug brandCheck testDebugUnitTest verifyRoborazziDebug assembleDebug

# Fast loop
./gradlew :app:assembleDebug
./gradlew testDebugUnitTest
./gradlew spotlessApply                  # auto-format

# Limits data (needs: pip install jsonschema)
python3 .github/scripts/data_check.py validate --file limits/limits.json --schema limits/schema.json
python3 .github/scripts/data_check.py links --file limits/limits.json
./gradlew :core:limits:testDebugUnitTest

# Screenshots (only when the design changed on purpose)
./gradlew recordRoborazziDebug
```

## Stack (verify versions against official release notes before use)

Versions live in `gradle/libs.versions.toml` (Dependabot bumps them; never by hand). Kotlin 2.5 · AGP 9.5.3 (built-in Kotlin) · Gradle 9.9.4 · JDK 17 on CI · Compose BOM 2026.12.00 (Material 3 1.5.0) · Adaptive 1.3 · Navigation Compose (type-safe) · Hilt 2.61 · Room 2.8 · DataStore · WorkManager · Glance 1.2 · **Ktor 3 + OkHttp engine** · kotlinx.serialization · Tink + Android Keystore · Spotless/ktlint · Roborazzi. Detekt deferred (PLAN D1). minSdk 26, compileSdk 37.1, targetSdk 37.

## Module map

<!-- TODO(Phase 1): replace with the real map and one line per module. -->

- `:app` – single activity, Hilt app, `NavigationSuiteScaffold` + NavHost (`ui/OllinApp.kt`).
- `:core:model` – pure Kotlin (Category, ConnectorId, MetricSource, UsageLevel, UserSettings, Connection).
- `:core:limits` – limits.json model + `LimitsParser`, `ResetRule.nextReset`, `Countdown`.
- `:core:designsystem` – theme (graphite schemes, Inter, `tabular()`), `Spacing`, `OllinIcons`, `UsageCard`, label helpers, wrappers for experimental M3 APIs (`OllinTopBar`, `OllinSegmentedChoice`).
- `:core:database` – Room v2 (`connections`, `setup_progress`, `metrics`), auto-migrations, schemas in `core/database/schemas/`.
- `:core:security` – `CredentialStore` (Tink AES256-GCM, Android Keystore master key, encrypted blobs in DataStore `credentials`, connection id as associated data).
- `:core:network` – `Connector` contract, `ConnectorError`, `connectorCall` (status → typed error), `HttpClients` (HTTPS only, redacting debug logger), `NetworkModule`.
- `:core:data` – repositories (settings DataStore, limits: bundled + newer remote copy, connections, metrics cache), `buildUsageItems`, `ConnectorRegistry` (Hilt `Set<Connector>` multibinding), `UsageRefresher` (+ `Set<RefreshListener>`), `RefreshWorker` + `RefreshScheduler`, `RemoteLimitsUpdater`, alerts, `DataWiper`.
- `:connector:{cloudflare,render,neon,supabase,gemini,duckdns}` – connectors bound with `@IntoSet`: read-only usage, plus `resources()` / `perform()` for confirmed write actions; fixtures in `src/test/resources`.
- `:feature:{dashboard,setup,settings,credentials,actions}` – screens + ViewModels + `*Destination` routes and `*Graph()` builders.
- `:feature:alerts` – `NotificationAlertNotifier` (channel, TR/EN text). Rules and dedup live in `:core:data` (`AlertRules`, `AlertChecker`).
- `:widget` – Glance `UsageWidget` + receiver; redrawn by a `RefreshListener` after each refresh, never calls services itself.
- `build-logic/convention` – plugins `ollin.android.{application,library,compose,feature}`, `ollin.{hilt,room,jvm.library,roborazzi,brand}`; tasks `brandCheck`, `copyLimitsToAssets`.

## Conventions

- Architecture: MVVM + UDF; `ui` / `domain` / `data`; Room is the single source of truth for UI state.
- Strings in resources only: English `values/`, Turkish `values-tr/`. Uppercasing Turkish text uses `Locale.forLanguageTag("tr")`.
- Time: `java.time` with explicit `ZoneId`; never hard-coded offsets. Default zone Europe/Istanbul.
- Numbers and countdowns use tabular figures (`tnum`).
- Experimental Material APIs only behind `:core:designsystem` wrappers.
- Every destructive or billable action has a confirmation dialog.
- Comments only for non-obvious decisions.

## Git workflow

- One branch per phase (`phase-1-skeleton`, …) or per task (`feat/…`, `fix/…`); PR to `main`.
- Conventional Commits: `feat:`, `fix:`, `chore:`, `docs:`, `test:`, `refactor:`.
- Never push to `main`, never force-push, never rewrite published history. Ask before destructive git commands.
- Update `CHANGELOG.md` at the end of every phase.

## Definition of "done" for any task

Run the full local check above (and the limits commands if `limits/` changed), report the real output, and say what you could not verify.

## Gotchas

- Robolectric tests use `@Config(sdk = [34])`: SDK 35+ needs Java 21, CI runs JDK 17.
- Hilt 2.61 can't read Kotlin 2.5 metadata on its own; the hilt convention adds `kotlin-metadata-jvm` to `ksp` and `annotationProcessor`.
- Pure-Kotlin modules get a `testDebugUnitTest` alias so CI's task list runs their tests.
- Gradle fails on "no tests discovered" by default; Android test tasks set `failOnNoDiscoveredTests = false` because Hilt/KSP generate test sources.
- `compileSdk` must be 37.1+ for Compose 1.13; set through `compileSdk { version = release(37) { minorApiLevel = 1 } }`.
- Service names only in `limits/limits.json` (`displayName`) and connector code; `brandCheck` scans `src/main/res`.
- Secret store file names (`ollin_keyset.xml`, `datastore/credentials.preferences_pb`) are repeated in `app/src/main/res/xml/*rules.xml`; `BackupRulesTest` keeps them in sync.
- `MainActivity` is a `FragmentActivity` because `BiometricPrompt` needs one.
- Screenshots: change design on purpose → `./gradlew recordRoborazziDebug`, look at the PNGs, commit them.

<!-- TODO: add real gotchas here as you hit them (build quirks, flaky tests, API surprises). Keep each to one line. -->

## Maintaining this file

- Update after Phase 1 and whenever commands, modules or conventions change.
- Keep under ~200 lines. Move topic detail into `.claude/rules/<topic>.md` (add `paths:` frontmatter if it only matters for some files).
- Do not `@import` long docs here; reference them by path.
- Personal, uncommitted notes for the owner go in `CLAUDE.local.md` (gitignored).
