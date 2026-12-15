# CLAUDE.md – Ollin

> Seed version written before any code exists. Claude: replace the `TODO(Phase 1)` parts with real facts at the end of Phase 1 and keep this file under ~200 lines. Detail goes in `.claude/rules/`.

## What this is

Ollin is a calm, minimal native Android app (100% Kotlin, Jetpack Compose) by **Tuğra Çimen**. It monitors and manages the free-tier developer services one person uses (static hosting, serverless, Postgres, AI APIs, GPU notebooks, dynamic DNS): usage vs. limits, reset countdowns, setup guides, alerts, a widget. No backend: the app calls each service's official API directly.

## Read first

- `docs/AGENT_BRIEF.md` – full product and engineering brief (source of truth for scope)
- `docs/ACTIONS.md` – what GitHub Actions already automates and what the repo must provide for it
- `docs/PLAN.md` – your plan; create it first (TODO(Phase 1))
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
./gradlew spotlessCheck detekt lintDebug brandCheck testDebugUnitTest verifyRoborazziDebug assembleDebug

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

Kotlin + Coroutines/Flow · AGP 9.5.x / Gradle 9.6+ / JDK 17 · Compose Material 3 1.5.x (stable only) · Material 3 Adaptive 1.3.x · Navigation Compose (type-safe) · Hilt · Room · DataStore · WorkManager · Glance 1.2.x · Ktor or Retrofit+OkHttp (one) · kotlinx.serialization · Tink + Android Keystore · Spotless/ktlint · Detekt · Roborazzi. minSdk 26, target/compile = latest stable.

## Module map

<!-- TODO(Phase 1): replace with the real map and one line per module. -->

`:app` · `:core:{model,data,network,database,security,designsystem,limits}` · `:feature:{dashboard,setup,credentials,alerts,settings}` · `:widget` · `:connector:<name>` · `build-logic/` (convention plugins + `brandCheck`, `copyLimitsToAssets`)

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

<!-- TODO: add real gotchas here as you hit them (build quirks, flaky tests, API surprises). Keep each to one line. -->

## Maintaining this file

- Update after Phase 1 and whenever commands, modules or conventions change.
- Keep under ~200 lines. Move topic detail into `.claude/rules/<topic>.md` (add `paths:` frontmatter if it only matters for some files).
- Do not `@import` long docs here; reference them by path.
- Personal, uncommitted notes for the owner go in `CLAUDE.local.md` (gitignored).
