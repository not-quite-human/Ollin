---
paths:
  - "**/src/main/res/**"
  - "**/ui/**"
  - "**/feature/**"
  - "**/widget/**"
  - "**/designsystem/**"
  - "fastlane/**"
  - "play/**"
  - "limits/**"
  - "README.md"
---

# Brand neutrality rules

Ollin is independent and must never look endorsed by, affiliated with or licensed from any service it connects to. Basis: the services' own trademark guidelines and Google Play's Impersonation, Intellectual Property and Metadata policies (see `docs/research/marka-tasarim-otomasyon.md`).

## Never

- Third-party logos, icons, wordmarks, mascots, screenshots, brand colors or brand fonts. No downloaded logo SVGs, no brand icon packs, no favicons fetched at runtime.
- A service name in: app name, package name, store title/short description, launcher icon, splash, feature names, screen titles, notification titles/text, widget name/content, user-visible file or module names.
- "Official", "partner", "certified", "powered by <service>", "<service> app", "Ollin for <service>" as a title.
- "All-in-one" / "all in" in store title or marketing copy (name-proximity risk with an existing cloud consultancy). Lean on *ollin* = movement.

## Allowed

- Generic category labels everywhere: Statik barındırma / Static hosting · Sunucusuz fonksiyonlar / Serverless functions · Postgres veritabanı · Yapay zekâ API'si / AI API · GPU not defteri / GPU notebooks · Dinamik DNS.
- User-defined nicknames for each connection (shown instead of service names).
- Service name as **plain text only** (default font and color, no logo) on: Add connection, setup guide, credentials screens. Pattern: "Ollin ile <Service> hesabını bağla" / "Connect your <Service> account".
- Service display names live only in `limits/limits.json` (`displayName`), never in string resources.
- Category icons: Material Symbols (Apache 2.0) generic glyphs: `language`, `bolt`, `database`, `smart_toy`/`auto_awesome`, `memory`, `dns`. Never styled to resemble a service logo.

## Required disclaimer (About screen + README)

> Ollin, Tuğra Çimen tarafından geliştirilen bağımsız bir uygulamadır. Bahsedilen hiçbir hizmetle bağlantılı değildir; bu hizmetler tarafından onaylanmamış veya desteklenmemektedir. Tüm ticari markalar sahiplerine aittir.
>
> Ollin is an independent app by Tuğra Çimen. It is not affiliated with, endorsed or sponsored by any service it connects to. All trademarks belong to their respective owners.

## Enforcement

`./gradlew brandCheck` fails the build if a `displayName` from `limits/limits.json` appears in resources or store-listing files. If it fails, fix the content; never weaken the task or add exceptions without the owner's approval.
