# Ollin – Build plan

**Status:** Draft for owner review. No Phase 1 code until the owner approves this plan.
**Written:** 2026-12-15 · **Basis:** `docs/AGENT_BRIEF.md` (v3), `docs/ACTIONS.md` (v3), `CLAUDE.md`, `.claude/rules/*`, `.github/` as of commit `831ae71`.

---

## 0. Where the repo is today

- Three commits on `main` (template import + Claude/CI setup). No Gradle build, no app code, no PRs, no issues.
- **`Android CI` is already red on `main`** (run on `831ae71`) because `GRADLE_TASKS` runs against a repo with no `gradlew`. Dependabot's Gradle update job fails for the same reason. Both are expected to turn green with Phase 1.
- `android/.github/` and `common/.github/` + `common/data/` are leftover template copies. They differ from the root `.github/` (older `GRADLE_TASKS`, sample `data.json`) and are inert (GitHub only reads the root `.github/`). Deleted in this PR as a separate `chore:` commit (decision D4).
- Repo is **public**; GitHub Pages is not enabled yet (owner TODO §11).

---

## 1. Verified stack (checked 2026-12-15)

Versions read from the official Maven repositories (Google Maven `dl.google.com`, Maven Central, Gradle Plugin Portal) and release notes on the same day. Stable releases only.

| Item | Brief says | Latest stable found | Plan | Source |
|---|---|---|---|---|
| Android Gradle Plugin | 9.5.x | **9.5.3** | 9.5.3 | Google Maven; [AGP 9.5.0 notes](https://developer.android.com/build/releases/agp-9-5-0-release-notes) |
| Gradle | 9.6+ | **9.9.4** (current); AGP 9.5 needs ≥ 9.6.0 | 9.9.4 wrapper (fallback 9.6.0 if a plugin breaks) | services.gradle.org; AGP notes |
| JDK | 17 | AGP 9.5 min 17 | 17 (CI `setup-android` uses 17) | AGP notes |
| compileSdk / targetSdk | latest stable (≥ 36) | AGP 9.5 max supported API = **37** | 37 / 37 | AGP notes |
| minSdk | 26 | — | 26 | brief |
| Kotlin | latest stable | **2.5.0** | 2.5.0 (via AGP built-in Kotlin) | Maven Central |
| KSP | — | 2.3.15 | 2.3.15 (Room, Hilt) | Maven Central |
| Coroutines | — | 1.11.0 | 1.11.0 | Maven Central |
| kotlinx.serialization | — | 1.13.0 | 1.13.0 | Maven Central |
| Compose BOM | — | **2026.12.00** (maps material3 **1.5.0**, ui 1.13.1, nav-suite 1.5.0) | 2026.12.00 | Google Maven (BOM pom) |
| Material 3 | 1.5.x stable | **1.5.0** | via BOM | Google Maven |
| Material 3 Adaptive | 1.3.x | **1.3.0** | 1.3.0 | Google Maven |
| Navigation Compose | type-safe | 2.10.2 | 2.10.2 | Google Maven |
| Activity Compose | — | 1.13.0 | 1.13.0 | Google Maven |
| Lifecycle | — | 2.11.1 | 2.11.1 | Google Maven |
| Hilt / AndroidX Hilt | — | Dagger Hilt 2.61 / androidx.hilt 1.4.0 | same | Maven Central / Google Maven |
| Room | — | 2.8.5 | 2.8.5 | Google Maven |
| DataStore | — | 1.3.0 | 1.3.0 | Google Maven |
| WorkManager | — | 2.12.0 | 2.12.0 | Google Maven |
| Glance | 1.2.x | **1.2.0** | 1.2.0 | Google Maven |
| Biometric | — | 1.4.0 | 1.4.0 | Google Maven |
| Browser (Custom Tabs) | — | 1.10.0 | 1.10.0 | Google Maven |
| Ktor client | one of Ktor / Retrofit | 3.6.2 | **Ktor 3.6.2 + OkHttp engine** (see §2) | Maven Central |
| Tink (Android) | Tink + Keystore | 1.24.0 | 1.24.0 | Maven Central |
| Spotless | — | 8.12.0 (ktlint 1.8.0) | same | Gradle Plugin Portal / Maven Central |
| Detekt | — | **1.23.8** stable (tested with Kotlin 2.0.21 / AGP 8.8.1); only 2.0.0-alpha.8 lists Kotlin 2.5.0 / AGP 9.5.3, and it needs JDK 25 | **Deferred** (decision D1) | Maven Central / Plugin Portal; [detekt compatibility](https://detekt.dev/docs/introduction/compatibility) |
| Roborazzi | JVM screenshots | 1.82.0 (+ Robolectric 4.18.1) | same | Maven Central |

`androidx.security:security-crypto` is deprecated and is **not** used.

## 2. Deviations and choices (need owner OK)

1. **Networking: Ktor client 3.x with the OkHttp engine.** Kotlin-first, works directly with kotlinx.serialization, and `MockEngine` makes connector tests cheap. Cloudflare's analytics is GraphQL; a plain POST with a serialized body is enough, no GraphQL client library.
2. **Secrets: Tink `AndroidKeysetManager` with an Android Keystore master key** (AEAD AES256-GCM), keyset in its own preferences file excluded from backup. Encrypted credential blobs stored in a dedicated DataStore file that is also excluded.
3. **Detekt is deferred** (decision D1). Spotless/ktlint and Android Lint still run.
4. **Branch naming.** Cloud sessions push to an assigned `claude/…` branch; CLAUDE.md asks for `phase-1-skeleton`. Where the session allows, phase branches follow CLAUDE.md.

---

## 3. Module graph

```
:app ─┬─ :feature:{dashboard,setup,credentials,alerts,settings}
      ├─ :widget
      ├─ :connector:{cf-pages,cf-workers,cf-workers-ai,render,neon,supabase,gemini,kaggle,duckdns}
      └─ :core:designsystem, :core:data

:feature:*      → :core:designsystem, :core:data, :core:model
:widget         → :core:data, :core:model, :core:designsystem (colors only)
:connector:*    → :core:network, :core:model, :core:limits (ids/specs only)
:core:data      → :core:database, :core:network, :core:security, :core:limits, :core:model
:core:limits    → :core:model            (parser, validation, reset calculator)
:core:network   → :core:model            (Ktor client, redacting logger, typed errors)
:core:database  → :core:model            (Room)
:core:security  → (Tink, Keystore, BiometricPrompt glue)
:core:designsystem → (Compose, Material 3, Inter, tokens, experimental-API wrappers)
:core:model     → (pure Kotlin, no Android)
build-logic/    convention plugins: android-library, android-feature, compose, hilt, room,
                jvm-library, quality (spotless; detekt later, D1), roborazzi; tasks brandCheck, copyLimitsToAssets
```

Connectors are bound into a `Set<Connector>` with Hilt multibindings (`@IntoSet`), so adding one never touches core code. Module names with service names are internal only; nothing user-visible derives from them.

## 4. Data model (`:core:model`)

- `ConnectorId` (value class, e.g. `static-hosting.cf-pages`), `Category` enum (`STATIC_HOSTING`, `SERVERLESS`, `WEB_SERVICE`, `POSTGRES`, `AI_API`, `GPU_NOTEBOOK`, `DYNAMIC_DNS`, `CLOUD_CREDITS`). Labels come from string resources, never from service names.
- `Connection` (Room): `id`, `connectorId`, `nickname`, `createdAt`, `lastRefreshAt`, `lastError?`.
- `ManagedResource` (Room cache): `connectionId`, `externalId`, `kind`, `displayLabel` (user nickname or resource name from the API), `state`, `createdAt?`, `expiresAt?`, `lastActivityAt?`.
- `UsageMetric` (Room cache): `connectionId`, `resourceId?`, `metricKey`, `value: Double?`, `limit: Double?`, `unit`, `source` (`API` / `LOCAL_ESTIMATE` / `MANUAL` / `UNKNOWN`), `resetRule`, `fetchedAt`.
- `ManualEntry` (Room): user-logged hours etc., always labelled MANUAL.
- `SetupProgress` (Room): `connectorId`, `stepId`, `done`.
- `AlertRule` / `AlertEvent` (Room): threshold, expiry, inactivity, reset reminder.
- `Credentials` never in Room: `CredentialStore` in `:core:security` keyed by `connectionId`.
- Settings (DataStore): zone (default `Europe/Istanbul`), refresh interval (6 h), dynamic color, contrast, biometric lock, language, remote limits URL.

## 5. Reset-rule model (`:core:limits`)

```kotlin
sealed interface ResetRule {
    data class Daily(val zone: ZoneId, val time: LocalTime) : ResetRule
    data class Weekly(val zone: ZoneId, val day: DayOfWeek, val time: LocalTime) : ResetRule
    data class MonthlyCalendar(val zone: ZoneId) : ResetRule          // 1st, 00:00
    data class Rolling(val duration: Duration) : ResetRule            // from lastActivity
    data class ExpiresAt(val instant: Instant?) : ResetRule           // null → from resource.expiresAt
    data object None : ResetRule
}
fun ResetRule.nextReset(now: Instant, lastActivity: Instant? = null, expiresAt: Instant? = null): Instant?
```

- Computed in the rule's own zone, displayed in the user's zone (default Europe/Istanbul). Only IANA ids.
- Tests: Los Angeles DST spring-forward/fall-back for the Gemini midnight reset, 28/29/30/31-day months, leap day, Sunday-00:00-UTC weekly, rolling inactivity, expiry in the past.
- Countdown formatter (`3 g 4 sa`, `4 sa 12 dk`, `12 dk`) is a pure function, tested in TR and EN.

## 6. Limits data (`limits/`)

Schema draft 2020-12, at repo root, with the automation contract: top-level `version` (int ≥ 1), `generatedAt`, and on every connector object `verifiedOn` + `sourceUrls` (https only).

```jsonc
{
  "version": 1, "generatedAt": "2026-12-15",
  "connectors": [{
    "id": "static-hosting.cf-pages", "category": "STATIC_HOSTING", "displayName": "Cloudflare Pages",
    "urls": { "signUp": "…", "dashboard": "…", "docs": "…", "usage": "…" },
    "credential": { "fields": [...], "scopes": ["Pages Read"], "createTokenUrl": "…" },
    "setup": [{ "id": "…", "title": {"tr": "…", "en": "…"}, "body": {...}, "link": "…" }],
    "limits": [{ "key": "builds", "limit": 500, "unit": "build", "reset": { "type": "MonthlyCalendar", "zone": "UTC" } }],
    "verifiedOn": "2026-12-15", "sourceUrls": ["https://developers.cloudflare.com/pages/platform/limits/"]
  }]
}
```

- `:core:limits` test parses the **real** `../../limits/limits.json` (path from `rootProject`) and asserts every connector id has a registered `Connector`, every reset rule parses, every `sourceUrls` is https.
- Remote update: `BuildConfig.LIMITS_URL` from `gradle.properties`, default `https://not-quite-human.github.io/Ollin/limits.json`. Accept only if it parses, validates and `version` > current. Conditional GET (ETag / If-Modified-Since).
- Note: `data_check.py validate` treats `verifiedOn` older than 90 days as a warning (error only with `--stale-is-error`). The in-app "verified on" warning uses the same 90 days.

## 7. Connectors: verified endpoints (all checked 2026-12-15)

User-visible text never contains these names except `displayName` on connect/setup/credential screens.

### Cloudflare Pages (static hosting)
- Limits: 500 builds/month, 1 concurrent build, 100 projects/account, 25 MiB per asset, 20,000 files/site. [Pages limits](https://developers.cloudflare.com/pages/platform/limits/)
- `GET /client/v4/accounts/{account_id}/pages/projects/{project}/deployments` — Pages Read (or Metadata Read). Fields: `latest_stage.status`, `latest_stage.name`, `created_on`. [List deployments](https://developers.cloudflare.com/api/pages/deployments/methods/list/)
- `POST …/deployments/{deployment_id}/retry` — Pages Write (Phase 4, confirmed). [Retry](https://developers.cloudflare.com/api/pages/deployments/methods/retry/)
- Projects list: `GET …/pages/projects`. [List projects](https://developers.cloudflare.com/api/resources/pages/subresources/projects/methods/list/)
- **Builds used this month:** no counter endpoint found. Estimate = deployments with `created_on` in the current month → `LOCAL_ESTIMATE`, always shown with the "Tahmin / Estimate" badge (decision D2).

### Cloudflare Workers (serverless)
- 100,000 requests/day, resets 00:00 UTC; over limit → error 1027 (fail open/closed per route). [Workers limits](https://developers.cloudflare.com/workers/platform/limits/)
- `POST /client/v4/graphql`, dataset `workersInvocationsAdaptive`, `sum { requests errors subrequests }`, filter `datetime_geq/leq`, var `accountTag`. Token: Account → Account Analytics → Read. [Querying Workers metrics](https://developers.cloudflare.com/analytics/graphql-api/tutorials/querying-workers-metrics/), [Analytics token](https://developers.cloudflare.com/analytics/graphql-api/getting-started/authentication/api-token-auth/)

### Cloudflare Workers AI (AI API)
- 10,000 Neurons/day, resets 00:00 UTC. [Workers AI pricing](https://developers.cloudflare.com/workers-ai/platform/pricing/)
- No documented usage API found (dashboard only) → limit + countdown + `UNKNOWN` + link (Q4).

### Render (web services + free Postgres)
- 750 free instance hours per workspace per calendar month, no rollover; idle spin-down after 15 min; when exhausted all free web services are suspended until next month. Free Postgres expires 30 days after creation, then 14-day grace, then deleted. No usage API mentioned (Billing page only). [Render free](https://render.com/docs/free)
- Base `https://api.render.com/v1`, Bearer API key.
- `GET /services`; `POST /services/{id}/deploys` (body `clearCache`); `POST /services/{id}/suspend`; `POST /services/{id}/resume` (both 202). [Create deploy](https://api-docs.render.com/reference/create-deploy), [Suspend](https://api-docs.render.com/reference/suspend-service-1), [Resume](https://api-docs.render.com/reference/resume-service-1)
- `GET /postgres`, `GET /postgres/{id}` — response has `plan`, `createdAt`, **`expiresAt` ("applies to free tier databases only")** → `ExpiresAt` rule from API. [Retrieve Postgres](https://api-docs.render.com/reference/retrieve-postgres)
- Instance hours → `UNKNOWN`: limit (750 h) and month-end countdown from config, value "Hizmetin API'si bu veriyi sağlamıyor", button to the Billing page. No estimate (decision D3).

### Neon (Postgres)
- Free: 100 projects, 1 GB storage/project (20 GB total), 100 CU-hours/project/month, scale-to-zero after 5 min (cannot disable). [Neon plans](https://neon.com/docs/introduction/plans)
- Base `https://console.neon.tech/api/v2`, `Authorization: Bearer <API key>`. `GET /projects`, `GET /projects/{project_id}`.
- From the OpenAPI spec ([v2.json](https://neon.com/api_spec/release/v2.json)): `Project` has `compute_time_seconds` (CPU seconds, lagged, reset per billing period), `active_time_seconds` ("not intended for billing"), `consumption_period_start/end`. `synthetic_storage_size` and `data_storage_bytes_hour` are **deprecated, always 0**.
- `consumption_history/v2/*` returns **403 on Free**. [Consumption metrics](https://neon.com/docs/guides/consumption-metrics)
- So: compute → `LOCAL_ESTIMATE` from `compute_time_seconds` (label "Tahmin"), reset at `consumption_period_end`; storage → `UNKNOWN` + link (Q6).

### Supabase (Postgres + auth)
- Free: 2 active projects, 500 MB DB/project, paused after 1 week of inactivity. Paused projects restorable for up to 1 year. [Pricing](https://supabase.com/pricing), [Project pausing](https://supabase.com/docs/guides/platform/free-project-pausing)
- Management API, personal access token. `GET /v1/projects` (scope `projects:read`; `status` enum incl. `ACTIVE_HEALTHY`, `INACTIVE`, `PAUSING`, `RESTORING`…). [List projects](https://supabase.com/docs/reference/api/v1-list-all-projects)
- `POST /v1/projects/{ref}/restore` (scope `projects:write` / `project_admin_write`; can return 402). [Restore](https://supabase.com/docs/reference/api/v1-restore-a-project)
- Base URL not stated on those pages; confirm before Phase 3 (Q7). Inactivity countdown: `Rolling(7 d)` needs a last-activity source (Q8).

### Gemini API (AI API)
- Limits per **project**, not per key: RPM, TPM, RPD; RPD resets midnight Pacific → `Daily(America/Los_Angeles, 00:00)`. No remaining-quota API; limits viewable in AI Studio. [Rate limits](https://ai.google.dev/gemini-api/docs/rate-limits)
- Validate on "Test" only: `GET https://generativelanguage.googleapis.com/v1beta/models` (`models.list`). [Models API](https://ai.google.dev/api/models). Never send prompts. Key in a header, not in the URL, so it can't be logged with the URL (Q9).

### Kaggle (GPU notebooks)
- Weekly GPU/TPU quota, session caps. **Not confirmed from an official page yet** (docs page renders client-side, unreadable here) (Q10).
- No official API for accelerator quota found → limit + countdown + manual hour logging (`MANUAL`).

### DuckDNS (dynamic DNS)
- `https://www.duckdns.org/update?domains=…&token=…[&ip=][&ipv6=][&verbose=true][&clear=true]` → `OK` / `KO` (verbose adds IPs and `UPDATED`/`NOCHANGE`). HTTPS only in Ollin. [Spec](https://www.duckdns.org/spec.jsp)
- The token is in the query string: the redacting logger strips the whole query for this host; unit test proves it.
- Subdomain limit not on the spec page (Q11).

### AWS Free Tier (optional, later)
- Out of scope until Phases 1–5 are done; read-only, no billable calls in background.

## 8. Gradle tasks (`build-logic/`)

- **`copyLimitsToAssets`** (per app/library variant that needs it): copies `rootProject/limits/limits.json` into a generated assets dir registered via the AGP Variant API (`variant.sources.assets.addGeneratedSourceDirectory`), so it is wired to the build without manual `preBuild` dependencies and stays configuration-cache friendly.
- **`brandCheck`** (root, aggregated into `check`): reads every `displayName` from `limits/limits.json`; scans `**/src/main/res/**` (string values and file names) and `fastlane/metadata/**`, `play/**` case-insensitively; fails with file:line. Has its own unit test with a temp project. No allowlist without owner approval.
- CI's `GRADLE_TASKS` must all resolve from the root (minus `detekt` once the D1 `ci:` PR lands). Roborazzi output dir → `src/test/snapshots/`.
- `app/build.gradle.kts` signing/version exactly per `docs/ACTIONS.md` §6 (env vars only).

## 9. Phases and acceptance

| Phase | Scope | Done when |
|---|---|---|
| 1 Skeleton + automation fit | build-logic, version catalog, all core modules, designsystem (graphite palette, Inter, tokens, wrappers), nav shell, settings (zone, language, dynamic color, About + disclaimer, Licenses), `limits/` + schema + parser test, reset calculator + tests, `brandCheck`, `copyLimitsToAssets`, offline dashboard + setup guides from config, CHANGELOG, CLAUDE.md refresh | Full local check + `data_check.py validate` pass; Android CI green on the PR |
| 2 Secure credentials | Tink/Keystore store, credential screens (`FLAG_SECURE`, masked, biometric reveal), validate flow, backup rules, token-in-logs test, "Tüm verileri sil" | security checklist items 1, 4, 6, 7 pass |
| 3 Read-only connectors | §7 connectors with MockEngine fixtures, WorkManager refresh, Room cache, typed errors | each connector maps fixtures; dashboard shows live/estimate/unknown correctly |
| 4 Actions | redeploy, suspend/resume, restore, DNS update; confirmation dialogs | actions tested against fixtures; every action confirmed |
| 5 Alerts + widget | threshold/expiry/inactivity rules, notifications, Glance widget | alert rules fire in tests; widget screenshots |
| 6 Polish | a11y pass, localization, R8 + keep rules, README | brief §13 |

Each phase: one PR, CHANGELOG updated, `/phase-report`.

## 9a. Owner decisions (2026-12-15)

- **D1 Detekt: deferred.** No stable Detekt release is listed as compatible with Kotlin 2.5 / AGP 9.5; the only one that is (2.0.0-alpha.8) is an alpha and needs JDK 25 while CI runs JDK 17. Detekt comes back when a stable release supports the project's Kotlin. Because `detekt` is in CI's `GRADLE_TASKS`, Phase 1 includes a separate `ci:` PR that removes it from that line (CODEOWNERS review). No placeholder or no-op `detekt` task, which would fake a passing check.
- **D2 Pages build count: estimate.** Counted from the deployments list and always labelled "Tahmin / Estimate".
- **D3 Render instance hours: unknown.** No estimate; limit + countdown + link to the service's Billing page.
- **D4 Template folders: delete.** `android/` and `common/` removed in a separate `chore:` commit on the plan PR.

## 10. Open questions

1. ~~Detekt vs Kotlin 2.5~~ → decided, D1.
2. **targetSdk 38.** SDK repository lists `android-38`; AGP 9.5 supports up to 37. Stay on 37 until a stable AGP supports 38.
3. ~~Pages build counter~~ → decided, D2.
4. **Workers AI neurons.** No documented usage query found; ship as limit + countdown + link unless one appears.
5. ~~Render instance hours~~ → decided, D3.
6. **Neon CU-hours.** `compute_time_seconds` is CPU-seconds, not CU-hours; treat as estimate. Storage has no non-deprecated Free source.
7. ~~Supabase base URL~~ → `https://api.supabase.com`, `Authorization: Bearer <token>`, HTTPS only ([API intro](https://supabase.com/docs/reference/api/introduction), checked 2026-12-15).
8. **Supabase last activity.** No documented "last activity" field found; inactivity alert may need to start from the last time Ollin saw the project active.
9. ~~Gemini key transport~~ → the official REST examples send the key in the `x-goog-api-key` header ([Using Gemini API keys](https://ai.google.dev/gemini-api/docs/api-key), checked 2026-12-15); Ollin never puts it in a URL.
10. **Kaggle limits.** GPU/TPU hours, session caps and reset day/time need an official source; until then the config entry stays out (or marked unverified) so `verifiedOn` stays honest.
11. **DuckDNS subdomain cap.** Not on the spec page; omit the limit unless an official page states it.
12. ~~Leftover template folders~~ → decided, D4.

## 11. Owner TODOs (Claude can't do these)

1. **Trademark clearance search** for "Ollin": TÜRKPATENT, TMview, WIPO Global Brand Database, USPTO; Nice classes 9 and 42. Before any store publishing.
2. GitHub settings from `docs/ACTIONS.md` §7: Pages source = GitHub Actions; workflow permissions = read; branch protection on `main` (PR required, `Android CI / build` required, Code Owners review); allow auto-merge.
3. Replace `<kullanici-adin>` in `.github/CODEOWNERS` with your GitHub username.
4. Before the first release: `release` environment with you as required reviewer + `UPLOAD_KEYSTORE_BASE64`, `UPLOAD_KEYSTORE_PASSWORD`, `UPLOAD_KEY_ALIAS`, `UPLOAD_KEY_PASSWORD`.
5. Optional `OLLIN_BOT_TOKEN` (this repo only; Contents + Pull requests write) for screenshot PRs.
6. Turn on Dependabot alerts/security updates, secret scanning, CodeQL default setup.
7. Phase 3: create test accounts/tokens yourself with the scopes listed in §7; never paste them into the repo or chat.
8. Answer the remaining open questions in §10 when the related phase starts.
