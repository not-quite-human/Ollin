# Ollin: Build Brief for Claude Code (v3)

**Product:** Ollin
**Author / owner:** Tuğra Çimen
**Platform:** Native Android, 100% Kotlin (no Java sources; Gradle Kotlin DSL only)
**Companion files (read all before coding):**
- `CLAUDE.md` – project memory, commands and hard rules. Loaded automatically every session. You keep it up to date (section 12).
- `.claude/rules/*.md` – topic rules (brand, security, design, limits data, workflows). Some load only when you touch matching files.
- `docs/ACTIONS.md` – GitHub Actions automation. Defines which work is automated and must never be done by hand or by you.
- `docs/research/marka-tasarim-otomasyon.md` – research behind the brand, design and automation decisions (Turkish).
- `.github/` – the workflows already exist and are configured for this repo. Do not rewrite them; integrate with them.

You are a senior Android engineer. Build **Ollin**: a calm, minimal app that lets one person monitor, manage and learn to set up the free-tier developer services they use (static hosting, serverless functions, Postgres databases, AI APIs, GPU notebooks, dynamic DNS) from one device. The owner is an experienced Android developer. Write production-quality, idiomatic, modern code and keep comments for non-obvious decisions only.

Read this whole brief, `CLAUDE.md`, `.claude/rules/` and `docs/ACTIONS.md` before writing code. Then follow "Working method" (section 12). Stop and ask only if the brief is contradictory or something is impossible.

---

## 1. Product goals

1. **One dashboard** for every connected service: status, usage vs. free-tier limit, and a live countdown to the next quota reset in the user's time zone (default Europe/Istanbul).
2. **In-app setup guides**: step-by-step, checkable instructions to sign up to and configure each service, including how to create an API token with the narrowest permissions.
3. **Actions from the phone** where the service's official API allows it: redeploy, wake/suspend, restore a paused project, update a DNS record.
4. **Alerts** before something breaks: usage over a threshold, a resource about to expire, a project about to be paused for inactivity.
5. **No backend**: the app talks directly to each service's official API. No Ollin server, no analytics, no ads, no trackers.

Non-goals (never build):

- Anything that creates multiple accounts on one service, rotates accounts, or helps evade per-account free-tier limits.
- Automated sign-up, captcha solving or phone verification. Sign-up always happens on the service's own website; Ollin only opens it.
- Scraping dashboards. Official APIs only.

---

## 2. Brand-neutrality rules (hard requirements)

Ollin is an independent tool. It must never look endorsed by, affiliated with, or licensed from any third party. These rules come from the services' own trademark guidelines and Google Play's Impersonation, Intellectual Property and Metadata policies (summary in the research report). They are not optional.

**Never ship:**

- Any third-party **logo, icon, wordmark, mascot, screenshot, brand color or brand font**. No downloaded SVGs of service logos, no "brand icon" packs, no favicons fetched at runtime.
- A third-party name inside **Ollin's own name, package name, app title, store title, short description, icon, splash screen, feature names, notification titles, widget names, or file/module names visible to users**. Example of what not to do: a feature called "<Service> Monitor".
- Any wording that implies endorsement: "official", "partner", "certified", "powered by <Service>".

**How services are shown in the UI (two layers):**

1. **Category layer (everywhere by default):** the dashboard, widget, notifications and navigation use generic category labels only, e.g. "Statik barındırma / Static hosting", "Sunucusuz fonksiyonlar / Serverless functions", "Postgres veritabanı", "Yapay zekâ API'si / AI API", "GPU not defteri / GPU notebooks", "Dinamik DNS". Each connection also has a **user-defined nickname** (e.g. "Portfolyo sitem") that is shown instead of the service name.
2. **Identification layer (only where needed to connect):** on the "Add connection", setup-guide and credentials screens, the service may be identified by its **name as plain text only** (default system font, default text color, no logo, no special styling), because the user must know which account to connect. This is referential/nominative use and is the form the services' guidelines allow. Use the pattern "Ollin ile <Service> hesabını bağla" / "Connect your <Service> account", never "Ollin for <Service>" as a title.
3. Service display names live in the limits config (data), not in code or string resources, so they can be changed or removed without a release.

**Required disclaimer** in Settings → About and in the README:

> Ollin, Tuğra Çimen tarafından geliştirilen bağımsız bir uygulamadır. Bahsedilen hiçbir hizmetle bağlantılı değildir; bu hizmetler tarafından onaylanmamış veya desteklenmemektedir. Tüm ticari markalar sahiplerine aittir. / Ollin is an independent app by Tuğra Çimen. It is not affiliated with, endorsed or sponsored by any service it connects to. All trademarks belong to their respective owners.

**Icons for categories:** use Material Symbols (Apache 2.0) generic glyphs only: e.g. `language` (hosting), `bolt` (serverless), `database`, `smart_toy` or `auto_awesome` (AI API), `memory` (GPU), `dns`. Never style them to resemble a service's logo.

**Naming note:** avoid "all-in-one" / "all in" wording in store title and marketing copy (a cloud consultancy named "Ollion" plays on "all-in"). Lean on the meaning of *ollin* (Nahuatl: movement). Suggested tagline: "Projelerin, tek akışta." / "Your projects, in one flow." The owner should run a trademark clearance search (TÜRKPATENT, TMview, WIPO Global Brand Database, USPTO; Nice classes 9 and 42) before publishing; add this as a TODO in `docs/PLAN.md`.

---

## 3. Tech stack

Use these unless a hard technical reason forces otherwise; document any deviation in `docs/PLAN.md`. **Verify every version below against official release notes when you start; versions were checked in December 2026.**

- Kotlin (latest stable), Coroutines + Flow, kotlinx.serialization
- Android Gradle Plugin 9.5.x, Gradle 9.6+, JDK 17 (AGP 9.5 minimum), compileSdk/targetSdk = latest stable (36 or newer), minSdk 26
- Gradle Kotlin DSL, version catalog `gradle/libs.versions.toml`, convention plugins in `build-logic/`
- Jetpack Compose with `androidx.compose.material3` **1.5.x stable** (1.5.0 stable on 18 Nov 2026). Do not depend on alpha APIs. Anything marked `@ExperimentalMaterial3...Api` must be isolated behind our design-system wrappers.
- `androidx.compose.material3.adaptive` 1.3.x (NavigationSuiteScaffold, ListDetailPaneScaffold) for phones, foldables and tablets
- Single activity, Navigation Compose with type-safe routes
- Architecture: MVVM + unidirectional data flow; layers `ui` / `domain` / `data`
- Modules: `:app`, `:core:model`, `:core:data`, `:core:network`, `:core:database`, `:core:security`, `:core:designsystem`, `:core:limits`, `:feature:dashboard`, `:feature:setup`, `:feature:credentials`, `:feature:alerts`, `:feature:settings`, `:widget`, and one `:connector:<category-or-service>` module per integration. Module names that users never see may contain service names; anything user-visible may not.
- Hilt (DI), Room (cache, checklist state, alert history), DataStore (settings), WorkManager (background refresh, alerts), Jetpack Glance 1.2.x (widget)
- Networking: Ktor client **or** Retrofit + OkHttp (pick one, be consistent)
- Secrets: API tokens encrypted with an Android Keystore-backed key (Tink with Keystore master key, or an equivalent current non-deprecated approach). Never in plain DataStore, Room, logs, crash reports or backups.
- Optional biometric lock (BiometricPrompt)
- Quality: Spotless + ktlint, Detekt, Android Lint, Roborazzi screenshot tests (JVM, runs on Linux CI)
- Release signing and versioning come only from environment variables set by `.github/workflows/android-release.yml`: `APP_VERSION_CODE`, `APP_VERSION_NAME`, `APP_KEYSTORE_PATH`, `APP_KEYSTORE_PASSWORD`, `APP_KEY_ALIAS`, `APP_KEY_PASSWORD`. Without them the release build is unsigned and uses dev version values (pattern in `docs/ACTIONS.md`).
- Strings: English in `values/`, Turkish in `values-tr/`. Default app language Turkish when the device locale is Turkish.

---

## 4. Design direction: very simple, modern

Goal: calm, quiet, content-first. Numbers and states are the visual focus; chrome is nearly invisible.

**Color**
- Fixed **neutral graphite seed** palette generated with Material Theme Builder (export Compose code): light + dark, each in standard, medium and high contrast. Keep the export in `:core:designsystem`.
- Dynamic color (Material You) is **opt-in** in Settings (API 31+), off by default, so the default look is consistent and brand-neutral.
- Saturated color only for meaning: warning (≥ 80% usage) and error (≥ 95%, expired, failed). Always pair color with an icon and text; never rely on color alone.
- No service-specific colors anywhere.

**Typography**
- **Inter** variable font (SIL OFL 1.1), bundled in `res/font` (Compose downloadable fonts cannot load variable fonts). Include the OFL license text in Settings → Licenses.
- Before shipping, verify Turkish glyph coverage (ğ Ğ ş Ş ı İ ç Ç ö Ö ü Ü) with fontTools in a unit test or a CI script.
- Use tabular figures (`fontFeatureSettings = "tnum"`) for all numbers, usage values and countdowns so digits don't jump.
- Uppercase/lowercase with `Locale.forLanguageTag("tr")` when the app language is Turkish ("i" → "İ").
- Map the Material type scale to Inter; mostly `titleMedium`, `bodyMedium`, `labelLarge`. Avoid display sizes except one large number on detail screens.

**Components (use)**
- `Card` / `OutlinedCard`, `ListItem`, standard `LinearProgressIndicator` (determinate) for usage, `SegmentedButton`, `FilterChip`, `TopAppBar` (small), `NavigationSuiteScaffold`, `ModalBottomSheet`, `SecureTextField` for tokens, `Snackbar`.
- Motion: `MaterialTheme.motionScheme` **standard** (not expressive). Short, subtle transitions; respect "remove animations" system setting.

**Components (avoid or limit)**
- Material 3 Expressive shape-morphing buttons, `MaterialShapes`, wavy progress indicators in lists, morphing `LoadingIndicator`, large FABs, heavy gradients, illustrations, glassmorphism. A single subtle `LoadingIndicator` on full-screen loading is acceptable only if stable.

**Layout**
- Edge-to-edge and predictive back (mandatory when targeting API 36). No orientation or aspect-ratio locks.
- 8dp spacing grid, 16dp screen margins, 12dp between cards.
- **Usage card anatomy:** nickname (titleMedium) · category label (bodySmall, onSurfaceVariant) · determinate progress bar · "320 / 500 build" (tnum) · "Sıfırlanma: 16 gün 4 sa (1 Oca 03:00)" · source badge (API / Tahmin / Bilinmiyor) · overflow menu for actions.
- Countdown format: > 1 day → "3 g 4 sa"; < 1 day → "4 sa 12 dk"; < 1 h → "12 dk". Update at most once per minute.
- Designed empty, loading (skeleton), offline (cached data + "son güncelleme" time) and error states for every screen.

**App icon**
- Adaptive icon (both layers 108dp, artwork inside the 66dp safe zone) plus a **monochrome layer** for themed icons (Android 13+).
- Simple geometric "O" monogram suggesting movement (e.g., a ring with a small gap or an orbiting dot), single neutral color on a light background; in dark mode a light graphite mark on pure black (AMOLED). Must not resemble any existing brand's mark; check against well-known cloud/dev-tool logos.

**Widget (Glance)**
- `GlanceTheme` with dynamic colors on API 31+, fallback `ColorProviders` from our palette below 31.
- Sizes: resizable, supports 2x1 plus at least two larger sizes; system corner radius; no custom outer padding; 48dp touch targets; light and dark; errors shown inside the widget; generated preview in the widget picker.
- Content: the 3–4 metrics closest to their limits (nickname + bar + %), plus the nearest reset time. Category labels only, no service names.

**Accessibility**
- Text contrast ≥ 4.5:1 (≥ 3:1 for large text); 48dp touch targets; supports font scaling to 200% without truncating key numbers.
- Progress bars expose `progressBarRangeInfo`; section titles use `heading()`; each card merges into one spoken unit ("Portfolyo sitem, statik barındırma, yüzde 64, sıfırlanmaya 16 gün").
- Do not put countdowns in live regions.

---

## 5. Connector architecture

Each integration is a plugin implementing a common interface, so adding one never touches core code:

```kotlin
interface Connector {
    val id: ConnectorId                      // stable internal id, e.g. "static-hosting.cf-pages"
    val category: Category                   // used for all user-visible labeling
    val metadata: ConnectorMetadata          // display name (from config), website, dashboard URL, sign-up URL, requiresCard
    val setupGuide: SetupGuide               // from config: ordered steps, deep links, "done" flags
    val credentialSpec: CredentialSpec?      // fields, minimal scopes, where to create the token
    suspend fun validate(creds: Credentials): Result<AccountInfo>
    suspend fun fetchResources(creds: Credentials): Result<List<ManagedResource>>
    suspend fun fetchUsage(creds: Credentials): Result<List<UsageMetric>>
    fun availableActions(resource: ManagedResource): List<ResourceAction>
    suspend fun perform(action: ResourceAction, creds: Credentials): Result<ActionOutcome>
}
```

`UsageMetric` carries: name, current value (nullable), limit (nullable), unit, **source** (`API`, `LOCAL_ESTIMATE`, `MANUAL`, `UNKNOWN`), reset rule, fetchedAt.

**Unknown data:** if a service has no API for a metric, never invent one. Show the limit and reset countdown from config, mark the value "Hizmetin API'si bu veriyi sağlamıyor", and offer a button that opens the service's own usage page. Manual entries or local estimates are allowed only when clearly labeled.

---

## 6. Initial integrations and known limits

Compiled 14 December 2026 from public sources. **Re-verify every limit, reset rule and endpoint against the official docs before implementing each connector; record doc URL + check date in the config.** If docs differ, trust the docs and note it in `CHANGELOG.md`. Service names here are for your implementation only; see section 2 for what users see.

| Category (user-visible) | Service (internal) | Card at sign-up | Key free limits | Reset rule |
|---|---|---|---|---|
| Static hosting | Cloudflare Pages | No | 500 builds/month, 1 concurrent build, 100 projects/account, unlimited bandwidth & static requests, 25 MiB max file | Monthly |
| Serverless functions | Cloudflare Workers | No | 100,000 requests/day; over limit: Workers stop until reset, static assets still served, nothing billed | Daily 00:00 UTC |
| AI API | Cloudflare Workers AI | No | 10,000 Neurons/day; some models paid-only | Daily 00:00 UTC |
| Web services | Render | No | 750 free instance hours per workspace per calendar month; spin down after 15 min idle, ~1 min wake; suspended until next month if exhausted; no rollover | Monthly (calendar) |
| Postgres database | Render Postgres (free) | No | Expires 30 days after creation | Hard expiry: alert at 7 d and 1 d |
| Postgres database | Neon | No | Up to 100 projects, 1 GB storage/project, 100 CU-hours/project/month, scale-to-zero after 5 min | Compute monthly; storage cap |
| Postgres + auth | Supabase | No | 2 active free projects, 500 MB DB/project; pauses after ~1 week inactivity | Storage cap; rolling inactivity |
| AI API | Google AI Studio / Gemini API | No | Per-project RPM, TPM and RPD; vary by model | RPD: midnight America/Los_Angeles (DST aware) |
| GPU notebooks | Kaggle | No (phone verification for accelerators) | ~30 GPU h/week, ~20 TPU h/week, 12 h max GPU/CPU session, 9 h TPU | Weekly, Sunday 00:00 UTC |
| Dynamic DNS | DuckDNS | No | A few subdomains/account (commonly 5) | None |
| Cloud credits (optional) | AWS Free Tier | Sometimes | Up to $200 credits; Free plan ends after 6 months or when credits run out | Hard expiry |

Implementation notes (verify each against current official docs):

- **Cloudflare:** REST API v4 with a scoped API token; list Pages projects/deployments, retry/trigger deployment, latest status. Workers request counts via the GraphQL Analytics API. Document minimal token permissions in the setup guide.
- **Render:** public REST API with API key; list services, suspended/running, deploy, suspend/resume. If instance hours aren't exposed, estimate from uptime and label "Tahmin".
- **Neon:** API key; projects, storage and compute consumption where exposed.
- **Supabase:** Management API with personal access token; projects, status, restore paused project if supported.
- **Gemini:** probably no remaining-quota API. Validate the key only when the user taps "Test"; never send background test prompts (they consume quota).
- **Kaggle:** if the official API doesn't expose GPU quota, show limit + countdown + link, and allow manual hour logging.
- **DuckDNS:** domain + token; action "update IP" (optional explicit IP); show last result OK/KO. The update URL contains the token: never log it.
- **AWS (optional, behind a toggle, read-only):** never call billed APIs (e.g. Cost Explorer) in the background. Any call that can cost money is manual and confirmed with its cost stated.

---

## 7. Limits config (data, not code)

- Source of truth: `limits/limits.json` + `limits/schema.json` (JSON Schema draft 2020-12) at the **repo root** (outside app modules), copied into app assets at build time by a Gradle task (`copyLimitsToAssets`, wired to `preBuild`).
- **Contract with the automation (do not break):** `.github/scripts/data_check.py` validates this file in CI. It requires a top-level integer `version` (≥ 1, incremented on every change), reads every object's `verifiedOn` (ISO date) for staleness, and checks every `sourceUrls` array for broken links. Keep these exact field names.
- Contains, per connector: display name, category, URLs (sign-up, dashboard, docs, usage page), setup-guide steps (TR + EN), credential spec, limits, reset rules, `verifiedOn`, `sourceUrls`.
- File-level fields: `version` (integer), `generatedAt`.
- Remote update: the app fetches a newer copy from a user-configurable HTTPS URL. Default: `https://<owner>.github.io/<repo>/limits.json`, published by `.github/workflows/data-publish.yml` (put the real URL in a `BuildConfig` field set from `gradle.properties`). Accept the remote file only if it parses, passes the app's own validation, and its `version` is **greater** than the version currently in use; otherwise keep the current copy. Use conditional requests (ETag / If-Modified-Since).
- Ship a unit test in `:core:limits` that parses the real `limits/limits.json` from the repo root. The publish workflow runs `./gradlew :core:limits:testDebugUnitTest` before anything goes live, so a file the app cannot read is never published.
- Show "Limitler <tarih> tarihinde doğrulandı" on each connector screen; warn gently if older than 90 days.
- Reset rule model: `Daily(zone, time)`, `Weekly(zone, dayOfWeek, time)`, `MonthlyCalendar(zone)`, `Rolling(duration, from = lastActivity)`, `ExpiresAt(instant)`, `None`. Use `java.time` with explicit `ZoneId`s, never hard-coded offsets. Unit-test DST transitions (Los Angeles), month ends, leap years and the Sunday reset.
- Publishing, live verification, rollback and the weekly audit of this file are done by GitHub Actions (`docs/ACTIONS.md`), never by you.

---

## 8. Screens

1. **Onboarding:** what Ollin is, privacy (no backend; tokens encrypted on device), pick categories to track, the independence disclaimer.
2. **Dashboard:** cards (section 4 anatomy), pull-to-refresh, last refreshed time, offline cached state, sort by "closest to limit".
3. **Connection detail:** resources, metrics, actions, links to the service's dashboard/docs (opened in Custom Tabs), "limits verified on".
4. **Add connection / setup guide:** choose category → choose service (plain-text name) → nickname → checklist steps with deep links and copyable values → token entry → validate.
5. **Credentials:** add, test, rotate, delete; masked by default; biometric to reveal; `FLAG_SECURE` on this screen.
6. **Alerts:** rules + history. Defaults: usage ≥ 80% and ≥ 95%; Render free Postgres expiry 7 d and 1 d before; Supabase inactive 5 d; optional reset reminders. Notification titles use nicknames/categories, never service names.
7. **Settings:** time zone, refresh interval, dynamic color toggle, contrast, biometric lock, language, remote limits URL, export/import of non-secret settings, Licenses (OFL for Inter, Apache 2.0 for Material Symbols, all libraries), About (author: Tuğra Çimen, version, disclaimer), "Tüm verileri sil".
8. **Glance widget:** section 4.

Every destructive or billable action needs a confirmation dialog stating exactly what will happen.

---

## 9. Background work and networking

- WorkManager periodic refresh, default every 6 h, configurable, network constraint, exponential backoff; respect each service's rate limits.
- Room is the single source of truth for the UI; network refreshes it.
- HTTPS only; sensible timeouts; logging interceptor redacts `Authorization` headers and token-bearing URLs; no body logging in release.
- Typed domain errors: auth expired, rate limited, not found, service down, network. Actionable messages in TR/EN.
- Notifications: request `POST_NOTIFICATIONS` on Android 13+ only when the user enables alerts.

---

## 10. Security and privacy checklist (all must pass)

- [ ] Tokens encrypted at rest with a Keystore-backed key; never in logs, crash reports, backups, exports or screenshots (`FLAG_SECURE` on credentials).
- [ ] Least-privilege token scopes documented per connector.
- [ ] No analytics, ads or third-party network calls except official service APIs and the limits URL.
- [ ] Backup / data-extraction rules exclude secrets.
- [ ] R8 minified release; serialization keep rules verified.
- [ ] "Tüm verileri sil" wipes Room, DataStore and the Keystore key.
- [ ] A debug-only test scans log output for token-like patterns and fails if found.
- [ ] Brand check: the `brandCheck` Gradle task (see `docs/ACTIONS.md` §5) scans `**/src/main/res/**` and store-listing files (`fastlane/metadata/**`, `play/**`) for service names taken from `displayName` in `limits/limits.json` and fails if any appear. Service names may only live in `limits/limits.json` and connector code.

---

## 11. Testing

- Unit: reset calculator (DST, month ends, leap years, weekly), usage %/alert thresholds, config parsing + schema validation, every connector's response mapping.
- API clients: MockWebServer or Ktor MockEngine with fixture JSON shaped like the documented responses.
- Compose UI tests: dashboard, setup checklist, credential masking.
- Roborazzi screenshot tests: light/dark × TR/EN × font scale 1.0/2.0 for dashboard card, setup step and widget preview.
- All of these run in CI as described in `docs/ACTIONS.md`.

---

## 12. Working method (Claude Code)

1. **Plan first, in plan mode.** Read everything listed at the top, then write `docs/PLAN.md`: module graph, data model, reset-rule model, each connector's verified endpoints with doc links and check dates, the Gradle tasks you will add (`brandCheck`, `copyLimitsToAssets`), open questions (APIs you could not confirm), and the owner's TODOs (trademark clearance search, GitHub settings, secrets). Stop and show the plan to the owner before Phase 1 code.
2. **Keep `CLAUDE.md` alive.** The repo has a seed `CLAUDE.md`. At the end of Phase 1, and whenever something changes, update it: real build/test commands, the actual module map, conventions you established, gotchas you hit. Rules:
   - Keep `CLAUDE.md` under ~200 lines; it loads in every session.
   - Put topic-specific detail in `.claude/rules/<topic>.md`, with `paths:` frontmatter when it only matters for certain files.
   - Never paste secrets, tokens or personal data into any of these files.
   - Personal, uncommitted notes for the owner belong in `CLAUDE.local.md` (gitignored), not in `CLAUDE.md`.
   - Do not import long docs with `@path` from `CLAUDE.md` (imports load in full every session); reference them by path in backticks instead.
3. **Use the automation, never replace it.** `.github/` already contains working, configured workflows (see `docs/ACTIONS.md`). Do not rewrite them in another language or move their logic into Gradle. Your job in Phase 1 is to make the repo satisfy them: the Gradle tasks in `GRADLE_TASKS` must exist, `limits/` must validate, `:core:limits:testDebugUnitTest` must exist. Workflow changes go in a separate PR with a reason.
4. **Never do by hand what a workflow does:** no manual version bumps, no release builds for distribution, no tag creation, no dependency bumps (unless a Dependabot PR fails and needs code changes), no touching `limits-live`.
5. **Git:** work on a branch per phase (`phase-1-skeleton`, …), Conventional Commits (`feat:`, `fix:`, `chore:`, `docs:`, `test:`), open a PR to `main` at the end of each phase. Never push to `main`, never force-push, never rewrite published history. Ask before any destructive git command.
6. **Phases**, each ending with green CI and an updated `CHANGELOG.md`:
   - **Phase 1 – Skeleton + automation fit:** multi-module build, design system (theme, Inter, tokens), navigation, settings, `limits/` data + schema + reset calculator + parser test, `brandCheck` and `copyLimitsToAssets` tasks, dashboard and setup guides working offline from config, updated `CLAUDE.md`.
   - **Phase 2 – Secure credentials:** Keystore encryption, credential screens, biometric lock, validate flow.
   - **Phase 3 – Connectors (read-only):** Cloudflare, Render, Neon, Supabase, DuckDNS; Gemini and Kaggle with limits/countdown/manual.
   - **Phase 4 – Actions:** redeploy, suspend/resume, restore, DNS update, with confirmations.
   - **Phase 5 – Alerts + widget.**
   - **Phase 6 – Polish:** accessibility pass, localization review, brand check, R8 release, README (setup, architecture, adding a connector, updating limits, disclaimer, author).
7. **Verify before you claim.** Before saying a phase is done, run `./gradlew spotlessCheck detekt lintDebug brandCheck testDebugUnitTest verifyRoborazziDebug assembleDebug` locally and `python3 .github/scripts/data_check.py validate --file limits/limits.json --schema limits/schema.json`, and report the actual results.
8. **Do not guess APIs.** Undocumented → TODO + unknown-data fallback + entry in "Open questions".
9. **End-of-phase report** (use the `/phase-report` skill): what was built, what was verified against which docs, what is stubbed, what the owner must do manually (tokens to create, secrets to add, settings to switch on).

## 13. Definition of done

- Installs and opens offline; every connector from config shows correct reset countdowns in Europe/Istanbul time.
- With valid tokens, Cloudflare, Render, Neon, Supabase and DuckDNS show live data and their actions work.
- Gemini and Kaggle show limits, countdowns and API data or a clearly labeled estimate / "not available".
- Alerts fire in tests for threshold, expiry and inactivity rules.
- Security and brand checklists pass; `Android CI`, `Publish limits`, `Limits audit`, Dependabot and `Android release` all run green.
- `CLAUDE.md` reflects the real project and stays under ~200 lines.
- README credits **Tuğra Çimen** as author and includes the independence disclaimer.
