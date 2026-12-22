# Kimlik & İz

Atomik Alışkanlıklar ilkelerine dayanan, tamamen çevrimdışı çalışan kişisel alışkanlık ve kimlik takip uygulaması (Android).

Soru "ne elde etmek istiyorsun?" değil, **"kim olmak istiyorsun?"**. Her işaret, olmak istediğin kişiye verilen bir oydur: alışkanlıklar 5 seviyede (Tohum → Kimlik), kimlik ise 7 evrede ilerler.

**Son deneme sürümü:** [KimlikIz-Sade.apk](https://github.com/yunuskyya-sudo/kimlik/releases/download/sade-son/KimlikIz-Sade.apk)

| Bugün | Gün akışı | Halkalar | Görünüm |
|---|---|---|---|
| ![Bugün](https://raw.githubusercontent.com/yunuskyya-sudo/kimlik/screenshots/01_bugun_koyu.png) | ![Gün akışı](https://raw.githubusercontent.com/yunuskyya-sudo/kimlik/screenshots/21_bugun_akis_koyu.png) | ![Halkalar](https://raw.githubusercontent.com/yunuskyya-sudo/kimlik/screenshots/23_bugun_halkalar_koyu.png) | ![Görünüm](https://raw.githubusercontent.com/yunuskyya-sudo/kimlik/screenshots/35_gorunum_akis_koyu.png) |

Görüntüler `screenshots` dalında durur ve her gönderimde uygulamanın gerçek bileşenlerinden yeniden üretilir.

## Neler var

- **Bugün:** 10 farklı liste görünümü, tek dokunuşla işaretleme, günün yaptıkların, sayaç ve süre girişi, geçmiş gün düzenleme
- **Alışkanlık detayı:** seviye, seri, grafikler, dört yasa, günlük notlar
- **Notlar, plan, hedefler ve farkındalık kaydı**
- **Hatırlatmalar ve ana ekran widget'ları**
- **Yedek:** telefon yedeği (JSON) ve Excel ile uyumlu CSV

## Mimari

```mermaid
flowchart TD
    UI["Ekranlar (Compose)<br/>ui/*"] -->|olay| VM["ViewModel + UiState"]
    VM -->|StateFlow| UI
    VM --> REPO["Repository<br/>data/repository"]
    REPO --> ROOM[("Room<br/>data/local")]
    REPO --> PREFS[("DataStore<br/>data/preferences")]
    REPO --> ENGINE["Puanlama motorları<br/>domain/model"]
    BG["Hatırlatma, widget<br/>notification, widget"] --> REPO
    IO["Yedek ve CSV<br/>domain/backup, domain/export"] --> ROOM
```

Değişmez kurallar:

1. `IdentityEvolutionEngine` ve `HabitMasteryEngine` puan kuralları değişmez. `ScoringGoldenTest` bugünkü çıktıyı sabitler.
2. CSV biçimi (8 sütun, `;` ayraç) değişmez. Yeni alanlar yalnızca JSON yedeğe eklenir.
3. Her şema değişikliği `KimlikIzDatabase.ALL_MIGRATIONS` listesine bir geçiş ekler. `MigrationTest` tüm eski sürümlerden güncellemeyi dener; şema geçmişi `app/schemas` altındadır.

## Derleme

Gerekenler: JDK 21, Android SDK 36, Gradle 9.3.1. Depoda `debug.keystore` yoktur, bir kez oluştur:

```bash
keytool -genkeypair -keystore debug.keystore -storepass android -keypass android \
  -alias androiddebugkey -keyalg RSA -validity 10000 -dname "CN=Android Debug,O=Android,C=US"

gradle assembleDebug        # telefona kurulacak deneme APK'sı
gradle testDebugUnitTest    # testler
```

| Derleme | Paket adı | Uygulama adı |
|---|---|---|
| Yayın (release) | `com.aistudio.kimlikiz.vktmpr` | Kimlik & İz |
| Debug | `….debug` | Kimlik & İz Deneme |
| `claude/` dallarının CI APK'sı | `….sade` | Kimlik & İz Sade |

Üçü aynı telefonda yan yana durabilir; her birinin verisi ayrıdır.

**Sürüm:** ad `gradle.properties` içindeki `kimlikiz.versionName` değeridir (1.x.y). Derleme numarası CI'da kendiliğinden artar. İkisi de Ayarlar > Hakkında'da görünür.

### Kod kalitesi

CI her gönderimde sırayla şunları çalıştırır; biri kırılırsa APK üretilmez:

1. detekt (`config/detekt/detekt.yml`) ve Android Lint
2. Tüm testler ve veritabanı şeması denetimi
3. Debug APK ve ağ izni denetimi
4. R8 ile küçültülmüş release APK ve emülatörde açılış denemesi

### Yayın imzası

Anahtar depoya yazılmaz. Bir kez üret, güvenli bir yerde sakla (kaybolursa Play Store'daki uygulama güncellenemez):

```bash
keytool -genkeypair -v -keystore my-upload-key.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000
base64 -w0 my-upload-key.jks
```

Sonra GitHub > Settings > Secrets and variables > Actions altında üç değer tanımla: `KEYSTORE_BASE64` (ikinci komutun çıktısı), `STORE_PASSWORD`, `KEY_PASSWORD`. Bir sonraki derlemede imzalı APK, **KimlikIz-release** adıyla yüklenir.

## Gizlilik

- Uygulamanın internet izni yoktur; hesap, reklam veya izleme içermez. CI bunu her APK'da denetler.
- Veriler telefonda tutulur. Dosya yalnızca sen dışa aktarır veya paylaşırsan çıkar.
- Android'in kendi yedeği açıksa, uygulama verisi telefonunun Google yedeğine dahil olur.
