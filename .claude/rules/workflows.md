---
paths:
  - ".github/**"
  - "build-logic/**"
  - "**/build.gradle.kts"
  - "gradle/**"
  - "CHANGELOG.md"
---

# GitHub Actions rules

Full description: `docs/ACTIONS.md`.

- `.github/` is pre-built and configured for this repo. Do not rewrite workflows, do not port `data_check.py` to Kotlin or Gradle, do not add new workflows without the owner asking.
- If a workflow change is truly needed: separate PR, title starts with `ci:`, explain why. CODEOWNERS requires the owner's review.
- The repo must satisfy the workflows: every task in `android-ci.yml` → `GRADLE_TASKS` must exist; `:core:limits:testDebugUnitTest` must exist and parse the real `limits/limits.json`; Roborazzi snapshots live under `**/src/test/snapshots/**`.
- Release signing/versioning only via `APP_VERSION_CODE`, `APP_VERSION_NAME`, `APP_KEYSTORE_PATH`, `APP_KEYSTORE_PASSWORD`, `APP_KEY_ALIAS`, `APP_KEY_PASSWORD` (pattern in `docs/ACTIONS.md` §6). Without them, release builds are unsigned with dev versions.
- Never: bump versions by hand, create tags, create GitHub Releases, build release artifacts for distribution, bump dependencies by hand (except fixing code on a failing Dependabot PR's branch), touch secrets/environments/repo settings.
- When CI fails, read the job log and the uploaded `reports` artifact before changing code. Fix the cause; never disable a check, skip tests or lower Detekt/Lint thresholds without the owner's approval.
