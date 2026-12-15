---
paths:
  - "limits/**"
  - "**/core/limits/**"
  - "**/connector/**"
---

# Limits data rules

`limits/limits.json` + `limits/schema.json` (JSON Schema draft 2020-12) are the single source of truth for every connector's display name, category, URLs, setup-guide text (TR + EN), credential spec, limits and reset rules.

## Contract with the automation (do not break)

- Top-level integer `version` ≥ 1. **Increment it by 1 on every change** to `limits/`, or the publish workflow stops (apps never accept an equal or lower version).
- Every connector object has `verifiedOn` (ISO date, `YYYY-MM-DD`) and `sourceUrls` (array of `https://` URLs to the official docs/pricing pages you checked).
- File-level `generatedAt` (ISO date).
- Keep these exact field names: `.github/scripts/data_check.py` reads them.

## When you change a limit

1. Verify it on the service's **official** docs or pricing page today. Never from memory, blogs or forums.
2. Update the value, `verifiedOn` (today), `sourceUrls`, and bump `version`.
3. Run:
   ```bash
   python3 .github/scripts/data_check.py validate --file limits/limits.json --schema limits/schema.json
   python3 .github/scripts/data_check.py links --file limits/limits.json
   ./gradlew :core:limits:testDebugUnitTest
   ```
4. Note the change (old → new, source) in `CHANGELOG.md` and in the PR description.

## Reset rules

Model: `Daily(zone, time)`, `Weekly(zone, dayOfWeek, time)`, `MonthlyCalendar(zone)`, `Rolling(duration, from = lastActivity)`, `ExpiresAt(instant)`, `None`. Zones are IANA IDs (`UTC`, `America/Los_Angeles`, `Europe/Istanbul`), never offsets. Tests cover DST in Los Angeles, month ends, leap years and the Sunday weekly reset.

## Never

- Never publish, deploy, tag or touch `limits-live` yourself; `data-publish.yml` does it after merge.
- Never weaken `schema.json` to make a bad file pass.
