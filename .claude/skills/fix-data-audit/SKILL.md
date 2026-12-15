---
name: fix-data-audit
description: Resolve an open "data-audit" GitHub Issue (stale verifiedOn dates, broken sourceUrls, schema errors, or a rolled-back limits publish) by re-verifying limits on official sources and updating limits/limits.json.
argument-hint: "[issue number]"
disable-model-invocation: true
---

Resolve the data-audit issue: $ARGUMENTS (if empty, find it with `gh issue list --label data-audit --state open`).

1. Read the issue and all its comments (`gh issue view <n> --comments`). List every item it reports.
2. If the issue says a publish was **rolled back**: open the linked workflow run, find which step failed (`validate`, `verify`), and fix the cause in `limits/`. Do not touch `limits-live`, Pages or the workflow.
3. For each stale or broken item: open the service's **official** docs/pricing page, confirm the current limit and reset rule, and update `limits/limits.json` (value, `verifiedOn` = today, `sourceUrls`). If a source page moved, replace the URL with the new official one. If a page only returns 403/429 to bots, note it as "checked manually" in the PR.
4. Bump the top-level `version` by 1.
5. Verify:
   ```bash
   python3 .github/scripts/data_check.py validate --file limits/limits.json --schema limits/schema.json
   python3 .github/scripts/data_check.py links --file limits/limits.json
   ./gradlew :core:limits:testDebugUnitTest
   ```
6. Branch `fix/limits-<yyyy-mm-dd>`, commit `fix(limits): re-verify <items>`, open a PR whose body lists old → new values with sources and ends with `Closes #<n>`.
7. Tell the owner which limits actually changed. After merge, `data-publish.yml` publishes and verifies automatically.
