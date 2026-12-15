---
name: add-connector
description: Add a new service connector to Ollin (limits data, setup guide, connector module, tests). Use when the owner asks to support a new service.
argument-hint: "<service name> <category>"
disable-model-invocation: true
---

Add a connector for: $ARGUMENTS

Follow `docs/AGENT_BRIEF.md` §5–§7 and `.claude/rules/brand.md`, `.claude/rules/limits-data.md`, `.claude/rules/security.md`.

1. **Research (official sources only).** Find the service's official API docs, auth/token docs and free-tier pricing page. Record each URL and today's date. If an endpoint or metric is not documented, mark it as an open question; do not guess.
2. **Branch:** `feat/connector-<id>`.
3. **Limits data:** add the connector to `limits/limits.json` (category, `displayName`, URLs, setup steps TR + EN, credential spec with minimal scopes, limits, reset rules, `verifiedOn`, `sourceUrls`), bump top-level `version`. Update `limits/schema.json` only if a genuinely new field is needed.
4. **Module:** create `:connector:<id>` implementing `Connector`. Map every response to `UsageMetric` with the correct `source` (`API` / `LOCAL_ESTIMATE` / `MANUAL` / `UNKNOWN`). Typed errors. Redact tokens in logs.
5. **Brand check:** the service name appears only via `displayName`; UI uses the category label and the user's nickname. No logo, no brand color.
6. **Tests:** response mapping with fixture JSON (fake tokens), reset-rule tests for this connector, credential validation flow.
7. **Verify:**
   ```bash
   python3 .github/scripts/data_check.py validate --file limits/limits.json --schema limits/schema.json
   python3 .github/scripts/data_check.py links --file limits/limits.json
   ./gradlew spotlessCheck detekt lintDebug brandCheck testDebugUnitTest verifyRoborazziDebug assembleDebug
   ```
8. **Finish:** update `CHANGELOG.md`, add any new gotcha to `CLAUDE.md`, commit with `feat(connector): add <id>`, and summarize for the owner: what works, what is estimated/unknown, which token scopes they must create.
