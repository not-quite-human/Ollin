---
name: phase-report
description: Close out an Ollin build phase - run all checks, update CHANGELOG.md and CLAUDE.md, and write the end-of-phase report for the owner.
argument-hint: "<phase number>"
disable-model-invocation: true
---

Close out Phase $ARGUMENTS.

1. Run and capture the real results:
   ```bash
   ./gradlew spotlessCheck detekt lintDebug brandCheck testDebugUnitTest verifyRoborazziDebug assembleDebug
   python3 .github/scripts/data_check.py validate --file limits/limits.json --schema limits/schema.json
   ```
   If anything fails, fix it first. Never disable a check to get green.
2. Update `CHANGELOG.md` (Keep a Changelog style, section `Unreleased`).
3. Update `CLAUDE.md`: real commands, module map, new conventions and gotchas. Keep it under ~200 lines; move detail to `.claude/rules/`. Remove any `TODO(Phase N)` that is now done.
4. Update `docs/PLAN.md`: mark the phase done, refresh "Open questions".
5. Commit (`docs: close phase $ARGUMENTS`) and, with the owner's OK, open the phase PR.
6. Write the report for the owner in Turkish, in this order:
   - **Yapılanlar** – what was built
   - **Doğrulananlar** – which docs/APIs were verified, with links and dates
   - **Taslak / eksik** – what is stubbed or estimated, and why
   - **Senin yapman gerekenler** – tokens (with exact scopes), secrets, GitHub settings, trademark search
   - **Kontrol sonuçları** – the actual command output summary
