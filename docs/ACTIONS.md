# Ollin – GitHub Actions (v3)

**Proje:** Ollin · **Geliştirici:** Tuğra Çimen · **Güncelleme:** 15 Aralık 2026

Bu dosya, repodaki `.github/` klasörünün nasıl çalıştığını anlatır. Workflow'lar **zaten hazır ve Ollin için ayarlı**. Claude'un işi onları yeniden yazmak değil, reponun onlara uymasını sağlamaktır.

**Tek kural:** Bir iş burada bir workflow'a atanmışsa, Claude onu elle yapmaz.

---

## 1. Kim neyi yapar?

| İş | Kim | Dosya | Tetikleyici |
|---|---|---|---|
| Kalite kontrolleri, testler, marka kontrolü, debug APK | Action | `android-ci.yml` | Her push ve PR |
| Limit dosyasını test et → yayınla → canlıda test et → gerekirse geri al | Action | `data-publish.yml` ("Publish limits") | `limits/` değişip `main`'e girince |
| Haftalık limit denetimi (şema, eski tarihler, kırık linkler) → tek Issue | Action | `data-audit.yml` ("Limits audit") | Pazartesi 06:17 UTC + elle |
| İmzalı AAB + APK, etiket, GitHub Release | Action (sen onaylarsın) | `android-release.yml` | Elle: sürüm numarası yazılır |
| Bağımlılık güncelleme PR'ları | Dependabot | `dependabot.yml` | Haftalık (Gradle), aylık (Actions) |
| Patch güncellemeleri otomatik birleştirme | Action | `dependabot-automerge.yml` | Dependabot PR'ı, CI yeşilse |
| Emülatör testleri | Action | `android-emulator-tests.yml` | Çarşamba + elle |
| Ekran görüntüsü referanslarını yenileme | Action | `android-screenshots.yml` | Elle |
| Denetim/geri alma Issue'sundaki veriyi düzeltmek | Claude veya sen | `limits/limits.json` | Issue açılınca |
| Büyük sürüm geçişleri, yeni özellikler | Claude | — | Senin isteğinle |

---

## 2. Repodaki dosyalar

```
.github/
  actions/setup-android/action.yml      JDK 17 + Gradle (cache-provider: basic)
  actions/setup-data-tools/action.yml   Python 3.12 + jsonschema
  scripts/data_check.py                 validate | links | smoke  (dile bağımsız denetim betiği)
  workflows/android-ci.yml
  workflows/android-release.yml
  workflows/android-emulator-tests.yml
  workflows/android-screenshots.yml
  workflows/data-publish.yml
  workflows/data-audit.yml
  workflows/dependabot-automerge.yml
  dependabot.yml
  release.yml                           otomatik sürüm notu kategorileri
  CODEOWNERS
```

`data_check.py` bilerek Python'da: aynı paket Tuğra'nın Android dışındaki projelerinde de kullanılıyor. **Kotlin'e çevrilmez, Gradle'a taşınmaz.**

---

## 3. Reponun workflow'lara uyması için gerekenler (Claude, Phase 1)

| Workflow bunu bekliyor | Claude ne yapar |
|---|---|
| `android-ci.yml` → `GRADLE_TASKS: spotlessCheck detekt lintDebug brandCheck testDebugUnitTest verifyRoborazziDebug assembleDebug` | Bu görevlerin hepsi kökten çalışmalı. `brandCheck` özel bir Gradle görevi (bkz. bölüm 5). |
| `data-publish.yml` → `EXTRA_TEST_COMMAND: ./gradlew :core:limits:testDebugUnitTest` | `:core:limits` modülünde, repo kökündeki `limits/limits.json`'u gerçekten ayrıştıran bir birim testi. |
| `data-publish.yml` / `data-audit.yml` → `limits/limits.json`, `limits/schema.json` | Üst düzeyde tamsayı `version` (her değişiklikte +1), nesnelerde `verifiedOn` (ISO tarih) ve `sourceUrls` (https dizisi). Şema draft 2020-12. |
| `android-release.yml` → `APP_*` ortam değişkenleri | `app/build.gradle.kts` imza ve sürümü bunlardan okur (bölüm 6). |
| `android-screenshots.yml` → `recordRoborazziDebug`, `**/src/test/snapshots/**` | Roborazzi çıktı klasörü bu yola ayarlanır. |

Yerelde doğrulama:

```bash
./gradlew spotlessCheck detekt lintDebug brandCheck testDebugUnitTest verifyRoborazziDebug assembleDebug
pip install jsonschema
python3 .github/scripts/data_check.py validate --file limits/limits.json --schema limits/schema.json
python3 .github/scripts/data_check.py links --file limits/limits.json
```

---

## 4. Limit yayın hattı (`data-publish.yml`)

```
1. Test et          data_check.py validate (şema + sürüm artmış mı + verifiedOn) + :core:limits testi
        │ hata → dur, hiçbir şey yayınlanmaz
2. Yayınla          GitHub Pages → https://<kullanıcı>.github.io/<repo>/limits.json
3. Canlıda test et  data_check.py smoke (indir, şema, sürüm; 5 deneme)
        │ başarılı → 4a            │ hata → 4b
4a. Onayla          limits-live etiketi bu commit'e taşınır
4b. Geri al         limits-live'daki dosyalar yeniden yayınlanır, doğrulanır, Issue açılır
```

- Sürüm artırılmamışsa yayın durur, çünkü uygulama eşit ya da küçük sürümü kabul etmez. Elle çalıştırmada (Run workflow) bu kontrol atlanır.
- Uygulama da dosyayı kendisi doğrular: geçersizse ya da sürümü mevcut olandan büyük değilse almaz.
- `limits-live` etiketine ve yayına elle dokunulmaz.

---

## 5. Gradle tarafında yalnızca iki özel görev

| Görev | Ne yapar |
|---|---|
| `brandCheck` | `**/src/main/res/**` altındaki string değerlerinde, kaynak dosya adlarında ve `fastlane/metadata/**` / `play/**` mağaza metinlerinde hizmet adı engel listesini (büyük/küçük harf duyarsız) arar; bulursa başarısız olur. Engel listesi `limits/limits.json`'daki `displayName` değerlerinden okunur, böylece yeni bir connector eklenince liste kendiliğinden güncellenir. |
| `copyLimitsToAssets` | `limits/limits.json`'u derleme sırasında uygulamanın assets klasörüne kopyalar; `preBuild`'e bağlıdır. |

Bu ikisi `build-logic/` içinde Kotlin ile yazılır. Limit doğrulama, link kontrolü ve canlı test **Gradle'da yazılmaz**; onlar `data_check.py`'nin işi.

---

## 6. İmza ve sürüm (Gradle kalıbı)

```kotlin
android {
    defaultConfig {
        versionCode = System.getenv("APP_VERSION_CODE")?.toInt() ?: 1
        versionName = System.getenv("APP_VERSION_NAME") ?: "0.0.0-dev"
    }
    signingConfigs {
        create("release") {
            System.getenv("APP_KEYSTORE_PATH")?.let { path ->
                storeFile = file(path)
                storePassword = System.getenv("APP_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("APP_KEY_ALIAS")
                keyPassword = System.getenv("APP_KEY_PASSWORD")
            }
        }
    }
    buildTypes {
        release {
            if (System.getenv("APP_KEYSTORE_PATH") != null) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }
}
```

Sürüm kodu workflow'da hesaplanır: `1.4.2` → `10402`.

---

## 7. Sahibinin bir kez yapacakları (Claude yapamaz)

1. Settings → Pages → Source: **GitHub Actions**.
2. Settings → Actions → General → Workflow permissions: **Read repository contents**.
3. `main` için branch protection: PR zorunlu, `Android CI / build` zorunlu kontrol, "Require review from Code Owners".
4. Settings → General → **Allow auto-merge**.
5. `.github/CODEOWNERS` içindeki `<kullanici-adin>` yerine GitHub kullanıcı adın.
6. Settings → Environments → `release` (Required reviewer: sen) + secret'lar: `UPLOAD_KEYSTORE_BASE64`, `UPLOAD_KEYSTORE_PASSWORD`, `UPLOAD_KEY_ALIAS`, `UPLOAD_KEY_PASSWORD`.
7. İsteğe bağlı: `OLLIN_BOT_TOKEN` (yalnızca bu repo, Contents + Pull requests yazma) — ekran görüntüsü PR'larında CI'ın kendiliğinden çalışması için.
8. Dependabot alerts + security updates, secret scanning, CodeQL default setup.

---

## 8. Claude için kurallar

1. `.github/` altındaki dosyaları yeniden yazma. Değişiklik gerçekten gerekiyorsa ayrı PR aç, açıklamaya nedenini yaz (CODEOWNERS sahibinin onayını ister).
2. Sürüm numarası artırma, release derleme, etiket oluşturma, bağımlılık yükseltme işlerini elle yapma.
3. Dependabot PR'ı CI'da kırmızıysa: yalnızca o dalda gereken kod değişikliğini yap.
4. `data-audit` etiketli Issue açıksa: `/fix-data-audit` becerisini kullan.
5. "Veri yayını geri alındı" Issue'su açıksa: çalışma loglarından nedeni bul, `limits/` altını düzelt, `version`'ı artır, PR aç. Yayına ve `limits-live`'a dokunma.
6. Secret'lara, environment'lara, repo ayarlarına dokunma; gerekeni "sahibinin yapacakları" listesine yaz.

---

## 9. Maliyet ve güvenlik özeti

- Herkese açık repoda standart Linux runner'lar ücretsiz; özel repoda ücretsiz plan ayda ~2.000 Linux dakikası. Dar boğaz 500 MB artifact alanı, bu yüzden artifact'ler 3–7 gün tutulur.
- Tüm workflow'lar varsayılan salt okunur; yazma izni yalnızca gereken job'da. `pull_request_target` yok. İmza anahtarları onaylı `release` environment'ında; keystore job sonunda silinir.
- Action'lar ana sürüm etiketleriyle sabit (`@v6`). Daha sıkı güvenlik için workflow lockfile (`gh extension install github/gh-actions-lock`) ya da SHA sabitleme; Dependabot ikisini de günceller.
- Özel repoda GitHub Pages ücretsiz planda kullanılamayabilir; o durumda yayın adımı bir statik barındırma hizmetinin resmi deploy action'ıyla değiştirilir, akışın geri kalanı aynı kalır.
