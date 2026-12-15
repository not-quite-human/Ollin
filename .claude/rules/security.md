# Security and privacy rules

Applies to all code. Loaded every session.

- Tokens: encrypt at rest with an Android Keystore-backed key (Tink with Keystore master key or an equivalent current, non-deprecated approach). Never in plain DataStore, Room, `SharedPreferences`, logs, crash reports, backups, exports, notifications or screenshots.
- `FLAG_SECURE` on the credentials screen. Tokens masked by default; reveal requires BiometricPrompt when the lock is on.
- Backup / data-extraction rules exclude every secret store.
- Network: HTTPS only. Logging interceptor redacts `Authorization` headers and any URL that carries a token (e.g. the dynamic-DNS update URL). No HTTP body logging in release builds.
- No analytics, ads, crash-reporting SDKs or third-party calls other than the services' official APIs and the limits URL.
- Least-privilege token scopes; document the exact scopes in each connector's setup guide.
- Billable calls (e.g. cloud cost APIs) are never made in the background; manual only, behind a confirmation that states the cost.
- "Tüm verileri sil" wipes Room, DataStore and the Keystore key.
- Tests: fixtures use obviously fake tokens (`test-token-0000`). A debug-only test scans log output for token-like patterns and fails if found.
- Never write secrets, real tokens, keystore passwords or personal data into the repo, `CLAUDE.md`, rules, skills, PR descriptions or commit messages.
- Never read or print `*.jks`, `*.keystore`, `*.b64`, `.env*` or `local.properties` contents.
