# Ollin Actions Kit

Tuğra Çimen'in projeleri için hazır GitHub Actions paketi. Rutin işleri (test, yayın, geri alma, sürüm çıkarma, bağımlılık güncelleme) otomatik yapar; ajan yalnızca büyük işlerde gerekir.

Paket iki parçadan oluşur:

| Klasör | Ne için | Hangi projelerde |
|---|---|---|
| `common/` | **Veri hattı:** test et → yayınla → canlıda test et → sorun varsa son sağlam sürüme dön. Haftalık veri denetimi. Dependabot ve otomatik birleştirme. | **Her projede** (Android, iOS, web, fark etmez) |
| `android/` | Android CI, imzalı sürüm, emülatör testleri, ekran görüntüsü testleri. | Sadece Android projelerinde |

---

## Kurulum

1. `common/` klasörünün **içindekileri** projenin köküne kopyala (`.github/` ve `data/`).
2. Android projesiyse `android/` klasörünün içindekileri de köke kopyala. İki klasördeki `.github/` içerikleri çakışmaz, birleşir.
3. Aşağıdaki "Projeye uyarlama" bölümündeki satırları düzenle.
4. "GitHub ayarları" bölümündeki adımları bir kez yap.
5. Commit + push. Actions sekmesinden çalışmaları izle.

Sonuçta projende şu yapı olur:

```
.github/
  actions/setup-data-tools/action.yml
  actions/setup-android/action.yml          (Android)
  scripts/data_check.py
  workflows/data-publish.yml
  workflows/data-audit.yml
  workflows/dependabot-automerge.yml
  workflows/android-ci.yml                  (Android)
  workflows/android-release.yml             (Android)
  workflows/android-emulator-tests.yml      (Android)
  workflows/android-screenshots.yml         (Android)
  dependabot.yml
  release.yml
  CODEOWNERS
data/
  data.json      ← örnek; kendi verinle değiştir
  schema.json    ← örnek; kendi şemanla değiştir
```

---

## Veri hattı nasıl çalışır?

`data/` klasöründe bir değişiklik `main`'e girdiğinde `data-publish.yml` çalışır:

```
1. Test et         Şema + sürüm artırılmış mı + verifiedOn tarihleri + (isteğe bağlı) senin ek testin
       │ hata → dur, hiçbir şey yayınlanmaz
2. Yayınla         GitHub Pages
3. Canlıda test et Yayındaki dosyayı indir, şemaya uyuyor mu, sürüm doğru mu (5 deneme, önbellek gecikmesine karşı)
       │ başarılı → 4a          │ hata → 4b
4a. Onayla         "data-live" etiketini bu commit'e taşı (= son sağlam sürüm)
4b. Geri al        data-live'daki dosyaları yeniden yayınla, tekrar doğrula, Issue aç
```

Yayınlanan adres: `https://<kullanıcı-adın>.github.io/<repo>/data.json`. Uygulaman bu adresten çeker.

**Sürüm kuralı:** Veri dosyasının üst düzeyinde tamsayı bir `version` alanı olmalı ve her değişiklikte artırılmalı. Hat, yayındaki sürümden büyük değilse yayını durdurur (uygulamalar eşit ya da küçük sürümü almamalı). Elle çalıştırmada (Run workflow) bu kontrol atlanır, böylece aynı sürümü yeniden yayınlayabilirsin.

**Haftalık denetim** (`data-audit.yml`): Her pazartesi şemayı, 90 günden eski `verifiedOn` tarihlerini ve `sourceUrls` linklerini kontrol eder. Sorun varsa `data-audit` etiketli **tek bir** Issue açar, sonraki haftalarda ona yorum ekler.

**Arkadaşının hattından farkı:** Test yayından *önce* yapılır, yani bozuk dosya normalde hiç yayına çıkmaz. Yayın sonrası canlı test yalnızca yayın sırasında oluşan sorunları yakalar. Bir de veri uygulamaya gömülmek zorunda değil: uygulama dosyayı bu adresten kendisi çekerse yeni veri için sürüm çıkarman gerekmez.

**Veriyi uygulamaya da gömmek istersen** (arkadaşının tar örneği gibi): Android'de derleme sırasında `data/` klasörünü assets'e kopyalayan bir Gradle görevi yeter, iOS'ta da bir "Run Script" build phase'i. Böylece hem uygulamanın içinde son sağlam veri olur hem de internetten güncellenir.

---

## Projeye uyarlama

### `data-publish.yml` ve `data-audit.yml`

Dosyaların en üstündeki `env` bloğunu ve `data-publish.yml`'daki `paths` satırını düzenle:

| Ayar | Varsayılan | Açıklama |
|---|---|---|
| `paths` (sadece publish) | `['data/**']` | Hangi klasör değişince yayın yapılsın |
| `DATA_DIR` | `data` | Yayınlanacak klasör, içindeki her dosya yayınlanır |
| `DATA_FILE` | `data/data.json` | Ana veri dosyası (sürüm ve canlı test buna göre) |
| `DATA_SCHEMA` | `data/schema.json` | JSON Schema (draft 2020-12 önerilir) |
| `VERSION_FIELD` | `version` | Üst düzeydeki sürüm alanının adı |
| `MAX_AGE_DAYS` | `90` | `verifiedOn` bundan eskiyse uyarı |
| `LIVE_TAG` | `data-live` | Son sağlam sürüm etiketi |
| `EXTRA_TEST_COMMAND` | boş | Yayından önce çalışacak ek komut (ör. uygulamanın parser testi) |
| `EXTRA_TEST_NEEDS_JAVA` | `false` | Ek komut Gradle ise `true` |
| `LINK_FIELD` (sadece audit) | `sourceUrls` | Kaynak linklerinin alan adı |

**Ollin için:**

```yaml
paths: ['limits/**']
DATA_DIR: limits
DATA_FILE: limits/limits.json
DATA_SCHEMA: limits/schema.json
LIVE_TAG: limits-live
EXTRA_TEST_COMMAND: './gradlew :core:limits:testDebugUnitTest'
EXTRA_TEST_NEEDS_JAVA: 'true'
```

**JSON olmayan veri** (ör. SQLite, tar): Hat, `DATA_DIR` içindeki her dosyayı yayınlar ama yalnızca `DATA_FILE`'ı doğrular. Bu yüzden klasöre küçük bir `manifest.json` koy (`version`, dosya adları, SHA-256 özetleri) ve `DATA_FILE` olarak onu göster. Asıl dosyayı doğrulamak için `EXTRA_TEST_COMMAND`'a bir komut ekle (ör. `sqlite3 data/words.db "PRAGMA integrity_check"` ya da `tar -tzf data/rules.tar.gz`).

### `android-ci.yml` / `android-release.yml`

- `GRADLE_TASKS`: CI'da çalışacak Gradle görevleri.
- `APP_MODULE`: uygulama modülünün adı (genelde `app`).

İmzalama için `app/build.gradle.kts`'te şu kalıbı kullan. Ortam değişkenleri yoksa (senin bilgisayarında) release imzasız derlenir, secret'lar repoya hiç girmez:

```kotlin
android {
    defaultConfig {
        versionCode = System.getenv("APP_VERSION_CODE")?.toInt() ?: 1
        versionName = System.getenv("APP_VERSION_NAME") ?: "0.0.0-dev"
    }
    signingConfigs {
        create("release") {
            val path = System.getenv("APP_KEYSTORE_PATH")
            if (path != null) {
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

Sürüm kodu, sürüm numarasından hesaplanır: `1.4.2` → `10402`. Ara ve yama numaraları en fazla 99 olabilir.

---

## GitHub ayarları (her repo için bir kez)

1. **Pages:** Settings → Pages → Source: **GitHub Actions**.
2. **Actions izinleri:** Settings → Actions → General → Workflow permissions: **Read repository contents**.
3. **Branch protection** (`main`): "Require a pull request before merging", "Require status checks" (Android'de `Android CI / build`), "Require review from Code Owners".
4. **Auto-merge:** Settings → General → "Allow auto-merge".
5. **CODEOWNERS:** `.github/CODEOWNERS` içindeki `<kullanici-adin>` kısmını kendi kullanıcı adınla değiştir.
6. **Android sürümü için:** Settings → Environments → `release` oluştur → Required reviewers: kendin. İçine 4 secret ekle:
   - `UPLOAD_KEYSTORE_BASE64`: `base64 -w0 upload.jks` çıktısı (macOS: `base64 -i upload.jks`)
   - `UPLOAD_KEYSTORE_PASSWORD`, `UPLOAD_KEY_ALIAS`, `UPLOAD_KEY_PASSWORD`

   Keystore yoksa: `keytool -genkeypair -v -keystore upload.jks -alias upload -keyalg RSA -keysize 4096 -validity 10000`. Dosyayı repoya koyma, güvenli bir yerde yedekle.
7. **Dependabot:** Settings → Code security → Dependabot alerts ve security updates'i aç. Android projesinde `.github/dependabot.yml` içindeki Gradle bloğunun yorumunu kaldır.

**Özel repo uyarısı:** GitHub'ın ücretsiz planında Pages özel repolarda kullanılamayabilir. O durumda yayın adımını bir statik barındırma hizmetinin resmi deploy action'ıyla değiştir; geri kalan akış aynı kalır.

---

## Kim neyi yapar?

| İş | Kim |
|---|---|
| Veri yayını, canlı test, geri alma | Action |
| Haftalık veri denetimi ve Issue | Action |
| Patch bağımlılık güncellemeleri | Dependabot + Action |
| Testler ve debug APK | Action |
| İmzalı sürüm ve GitHub Release | Action (sen butona basıp onay verirsin) |
| Denetim Issue'sundaki verileri düzeltmek | Sen veya ajan |
| Büyük sürüm geçişleri, yeni özellikler, animasyonlar | Ajan |

---

## Güvenlik notları

- Tüm workflow'lar varsayılan olarak salt okunur; yazma izni yalnızca gereken job'da.
- `pull_request_target` kullanılmaz; kullanıcı girdileri `run:` içine doğrudan değil, ortam değişkeniyle aktarılır.
- İmzalama anahtarları onay gerektiren `release` environment'ında durur; job bitince keystore silinir.
- Action'lar şu an ana sürüm etiketleriyle (`@v6` gibi) kullanılıyor. Daha sıkı güvenlik için GitHub'ın workflow lockfile özelliğini kullan (`gh extension install github/gh-actions-lock`) ya da her `uses:` satırını tam commit SHA'sıyla sabitle. Dependabot ikisini de günceller.

## Kullanılan action sürümleri (Aralık 2026)

`actions/checkout@v6`, `actions/setup-python@v6`, `actions/setup-java@v6`, `gradle/actions/setup-gradle@v6`, `actions/upload-artifact@v7`, `actions/upload-pages-artifact@v5`, `actions/deploy-pages@v5`, `dependabot/fetch-metadata@v2`, `peter-evans/create-pull-request@v8`, `reactivecircus/android-emulator-runner@v2`.

## Yerelde test

```bash
pip install jsonschema
python .github/scripts/data_check.py validate --file data/data.json --schema data/schema.json
python .github/scripts/data_check.py links --file data/data.json
python .github/scripts/data_check.py smoke --url https://<kullanıcı>.github.io/<repo>/data.json --schema data/schema.json --expected-version 1
```
