# Ollin – Başlangıç (Tuğra için)

Bu klasör, Claude Code'un Ollin'i geliştirmeye başlaması için hazır bir repo başlangıcıdır.

## İçindekiler

| Dosya | Ne işe yarar |
|---|---|
| `CLAUDE.md` | Claude Code her oturumda bunu otomatik okur. Kısa proje hafızası, komutlar ve değişmez kurallar. Claude, Phase 1 sonunda gerçek bilgilerle günceller ve sonra da güncel tutar. |
| `.claude/rules/` | Konu bazlı kurallar: marka, güvenlik, tasarım, limit verisi, workflow'lar. Bazıları sadece ilgili dosyalara dokunulunca yüklenir, böylece bağlam şişmez. |
| `.claude/skills/` | Hazır komutlar: `/add-connector`, `/fix-data-audit`, `/phase-report`. |
| `.claude/settings.json` | İzinler: Gradle ve denetim betiği sorsuz çalışır; push ve PR öncesi sorar; force-push, etiket, release ve gizli dosyaları okumak yasak. |
| `docs/AGENT_BRIEF.md` | Ürünün ve mühendisliğin tam tarifi (İngilizce, ajan için). |
| `docs/ACTIONS.md` | GitHub Actions'ın nasıl çalıştığı ve reponun ona nasıl uyacağı (Türkçe). |
| `docs/research/` | Marka, tasarım ve otomasyon araştırma raporu. |
| `.github/` | Ollin için ayarlanmış workflow'lar ve denetim betiği. |

## Başlatma

1. Yeni bir GitHub reposu aç ve bu klasörün içeriğini köke koy (gizli dosyalar `.claude/` ve `.github/` dahil). İlk commit'i at.
2. `docs/ACTIONS.md` → bölüm 7'deki GitHub ayarlarını yap (Pages, izinler, branch protection, `CODEOWNERS` kullanıcı adı). Keystore secret'larını ilk sürümden önce eklemen yeterli.
3. Repo klasöründe Claude Code'u başlat: `claude`
4. İlk oturumda **plan modunu** aç (Shift+Tab ile modlar arasında geçilir) ve aşağıdaki mesajı yapıştır.

## İlk mesaj (Claude Code'a yapıştır)

```text
You are building Ollin. Before writing any code:

1. Read CLAUDE.md, every file in .claude/rules/, docs/AGENT_BRIEF.md and docs/ACTIONS.md completely. Skim docs/research/marka-tasarim-otomasyon.md.
2. Look at .github/ to understand exactly what the existing workflows expect from the repo. Do not change anything there.
3. Verify the versions listed in the brief (AGP, Gradle, Compose Material 3, Adaptive, Glance, Roborazzi, Detekt, Spotless) against their official release notes and note the results.
4. Write docs/PLAN.md as described in AGENT_BRIEF.md section 12, including Open questions and a "Owner TODOs" list.
5. Stop and show me the plan. Do not start Phase 1 until I approve it.

Rules for the whole project: follow CLAUDE.md hard rules, keep CLAUDE.md current and under ~200 lines, one branch and one PR per phase, never push to main, never do what a workflow already does, and always report the real output of the checks before saying something is done.
```

## Sonraki oturumlar

- Faz onayı: `Plan looks good. Start Phase 1 on branch phase-1-skeleton.`
- Faz kapanışı: `/phase-report 1`
- Yeni hizmet eklemek: `/add-connector <hizmet adı> <kategori>`
- Haftalık denetim Issue'su açıldığında: `/fix-data-audit <issue numarası>`
- Animasyon gibi büyük işler: işi tarif eden normal bir mesaj; Claude kurallara göre ayrı dalda çalışır.

## Kişisel notlar

Sadece sana ait, repoya girmemesi gereken notları `CLAUDE.local.md` dosyasına yaz (zaten `.gitignore`'da). Claude onu da okur.
