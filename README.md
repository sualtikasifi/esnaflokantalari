# Gurme (Android)

Türkiye'nin 81 ilindeki esnaf lokantalarını **en yakından başlayarak** gösteren,
**ücretsiz ve internetsiz çalışan** Android uygulaması.

## Nasıl çalışıyor?

Uygulama hiçbir sunucuya bağlanmaz; internet izni bile istemez. Yaklaşık 36 bin
lokantanın adı, yemek türü, adresi, sabit telefonu ve konumu uygulamanın içine
gömülüdür (`app/src/main/assets/lokantalar.tsv`).

Sonuçları:

- **Sıfır maliyet**: API anahtarı, kota, fatura yok
- **İnternetsiz çalışır**: yolda, çekmeyen yerde liste, arama ve favoriler açılır
- **Gizlilik**: konum hiçbir yere gönderilmez

## Özellikler

- **Yakınımda** (ilk ekran): arama, dokuz yemek türü ve en yakındaki 100
  lokanta. Konum izni vermek istemeyen, il ve ilçesini elle seçer
- **Yemek türü sayfası**: yalnızca o türün en yakındakileri ("Çorba" gibi)
- **Şehirler**: 81 il, plakasıyla. Şehir sayfasında ilçe ve yemek türü seçilir
- **Arama**: lokanta adı, yemek, ilçe ya da il ("gebze kebap" gibi)
- **Lokanta sayfası**: yol tarifi, arama, paylaşma, hemen yakınındaki öteki
  lokantalar; yorum ve fotoğraflar için Google Haritalar'a bağlantı
- **Favoriler**: telefonda saklanır
- **Ana ekran widget'ı**: en yakın 3 lokanta ve yol tarifi. Arka planda konum
  okumaz; uygulama en son nereyi bulduysa onu, saatiyle gösterir
- **Lokanta öner**: kullanıcının bildiği yeri iletmesi için
- Karanlık tema, büyük yazı, yan çevrilmiş telefon ve tablet desteği

## Tasarım

Görünüm, esnafın emaye tabelasından gelir: her yemek türünün bir tabela rengi
vardır, yer adları mavi levhada, iller plakasıyla durur.

| Ne | Nerede (`app/src/main/`) |
|---|---|
| Renkler | `java/.../ui/theme/Theme.kt`; tabela renkleri de burada (`SignColor`) |
| Tabela, plaka, düğmeler | `java/.../ui/components/` |
| Yazılar | `java/.../ui/theme/Type.kt`, yazı tipi dosyaları `res/font/` |
| Yemek simgeleri | `res/drawable/ic_food_*.xml` |
| Uygulama işareti | `res/drawable/ic_brand_mark.xml` |

Simgeler ve işaret bu uygulama için çizildi. Yazı tipi
[Barlow](https://github.com/jpt/barlow)'dur; lisansı (SIL Open Font License 1.1)
ticari kullanıma izin verir, metni "Hakkında" ekranında gösterilir.

## Veri nereden geliyor?

Liste, ticari kullanıma izin veren **açık veriden** üretilir:

| Kaynak | Lisans | Ne için |
|---|---|---|
| [Overture Maps](https://overturemaps.org) (Meta, Microsoft, Uberall kayıtları) | CDLA-Permissive-2.0 | Lokantalar |
| Foursquare (Overture içinden) | Apache License 2.0 | Lokantalar |
| [GeoNames](https://www.geonames.org) | CC BY 4.0 | İlçe adları ve merkezleri (`tools/data/ilceler.csv`, yazımları düzeltildi) |

Bu kaynaklar uygulamada **Hakkında** ekranında gösterilir; lisanslar bunu şart
koşar, o bölümü kaldırma. Lisans metinleri `app/src/main/assets/licenses/`
klasöründedir.

⚠️ **Google Haritalar'dan veri alma.** Google'ın şartları ad, adres, puan ve
yorumların kopyalanıp saklanmasını yasaklar. Uygulama Google Haritalar'a yalnızca
bağlantı verir.

### Listeye kim girer?

Kuralların tamamı `tools/build_dataset.py` içindedir. Özeti:

- Adından ne sattığı anlaşılmalı: kebap, çorba, pide, lokanta, ev yemekleri...
- Kaydın güven puanı yeterli olmalı, kapanmış görünmemeli
- Adresi ya da sabit hattı başka bir yeri gösteren kayıt alınmaz, konumu yanlış
  olabilir
- Oteller, barlar, büyük fast food zincirleri, tatlıcılar alınmaz
- Aynı yer iki kez yazılmaz
- Cep telefonu numarası yazılmaz (KVKK), yalnızca sabit hat
- Türkçe harfsiz ya da yanlış yazılmış adlar düzeltilir ("Cicek" → "Çiçek",
  "Restourant" → "Restaurant"). Kelimeler `tools/data/yazimlar.txt`
  dosyasındadır; yanlış yazılmış bir kelime görürsen doğrusunu oraya ekle

### Bilmen gereken sınırlar

- Açık veride **puan yoktur**. Uygulama "en iyi" değil, "en yakın" sıralaması yapar.
- Kapanmış, taşınmış ya da adı değişmiş yerler çıkabilir.
- Lokantaların yaklaşık %60'ının sabit telefonu vardır.

## Listeyi güncelleme

Overture her ay yeni sürüm yayınlar. İki üç ayda bir yenilemek yeterlidir:

```bash
pip install duckdb                          # yalnızca ilk seferde
python3 tools/build_dataset.py              # en yeni sürümü indirir (~100 MB), listeyi yazar
python3 -m unittest discover -s tools       # veri kurallarının testi
./gradlew testDebugUnitTest                 # üretilen listenin testi
```

Testler geçerse `versionCode` değerini artırıp yeni sürümü yayınla. Testler
tanınmayan bir veri kaynağı bulursa durur: önce o kaynağın lisansına bak, sonra
`DataSource.kt` dosyasına ekle.

### Elle ekleme, düzeltme ve çıkarma

`tools/data/duzeltmeler.csv` dosyasını Excel, Numbers ya da Google E-Tablolar ile
aç, satır ekle, CSV (UTF-8) olarak kaydet ve `build_dataset.py` betiğini yeniden
çalıştır. Bu satırlar her güncellemede yeniden uygulanır.

| islem | il | ilce | ad | turler | adres | telefon | enlem | boylam | not |
|---|---|---|---|---|---|---|---|---|---|
| ekle | Kocaeli | Gebze | Örnek Lokantası | lokanta\|corba | Örnek Cad. No:5 | 0262 123 45 67 | 40.80276 | 29.43068 | kullanıcı önerdi |
| çıkar | Kocaeli | Gebze | Kapanan Kebapçı | | | | | | kapandı |

- **ekle**: yeni bir yer ekler. Aynı yer listede varsa bilgilerini bu satırla değiştirir.
- **çıkar**: o ilçede bu adı taşıyan yeri listeden siler. Listeden çıkarılmak
  isteyen işletme için de bunu kullan.
- `turler`: `manti`, `corba`, `balik`, `kofte`, `pide`, `doner`, `kebap`,
  `kahvalti`, `lokanta`; birden çoksa `|` ile ayır. İlki tabelanın
  rengini ve simgesini belirler.
- `telefon`: yalnızca sabit hat ya da 444'lü numara.
- Bilgileri işletmenin kendisinden ya da yerinde öğren, Google Haritalar'dan
  kopyalama. Koordinatı lokantadayken telefonunun pusula ya da GPS uygulamasından
  okuyabilirsin.

## Kullanıcı önerileri ve destek adresi

Şehir sayfasının sonundaki **Lokanta öner** düğmesiyle kullanıcı lokanta
önerebilir. Öneri onun telefonunda saklanır; gönder düğmesine basınca sana
ulaşması için bir destek adresi gerekir:

`app/src/main/res/values/strings.xml` → `support_email`

- **Doluysa** öneri bu adrese e-posta taslağı olarak açılır, "Hakkında" ekranında
  iletişim bölümü görünür.
- **Boşsa** (şu an böyle) kullanıcı önerisini yalnızca kendi seçtiği kişiyle
  paylaşabilir, sana ulaşmaz. Yayından önce doldur.

## Konum neden yaklaşık?

Uygulama yalnızca **yaklaşık konum** izni ister. Bu yüzden konumdan ölçülen
uzaklıklar "yaklaşık 2 km" diye yazılır ve birbirine çok yakın lokantaların sırası
şaşabilir. Kesin konum istenirse Google Play'e gerekçe bildirmek gerekir.
Kullanıcı ilçesini elle seçerse uzaklıklar o ilçenin merkezinden ölçülür.

## Geliştirme

```bash
# Testler
./gradlew testDebugUnitTest
python3 -m unittest discover -s tools

# Kurulabilir dosya üret
./gradlew assembleDebug      # test sürümü
./gradlew assembleRelease    # yayın sürümü (~3 MB); imza dosyası yoksa imzasız çıkar, telefona kurulmaz
```

Android Studio ile açmak için: klasörü "Open" ile aç, ▶️ butonuna bas.
`local.properties` içinde sadece `sdk.dir` satırı yeterlidir.

## Teknik

- Kotlin + Jetpack Compose (Material 3)
- Veri: gömülü TSV dosyası, `RestaurantParser` okur; `Dataset` sorgular
- Kalıcı depolama: Jetpack DataStore (favoriler, öneriler, seçilen ilçe)
- Konum: Google Play Hizmetleri; yoksa Android'in kendi konum kaydı
- Min Android 7.0 (API 24) · Hedef Android 16 (API 36)
- Gradle 8.14.3 (sarmalayıcıyla gelir) · Android Gradle Plugin 8.13.2 · Java 17
- Yayın sürümü R8 ile küçültülür

## Google Play'e yayınlama

### 1. İmza anahtarını oluştur (bir kez)

⚠️ **Bu anahtarı kaybedersen uygulamayı bir daha güncelleyemezsin.** Yedeğini
güvenli bir yerde (parola yöneticisi, bulut yedeği) sakla.

```bash
keytool -genkeypair -v \
  -keystore esnaflokantalari-release.keystore \
  -alias esnaflokantalari \
  -keyalg RSA -keysize 2048 -validity 10000
```

Komut sana bir parola soracak ve birkaç bilgi isteyecek. Ardından
`keystore.properties.example` dosyasını `keystore.properties` olarak kopyalayıp
parolaları yaz. Bu dosya `.gitignore`'da, GitHub'a gitmez.

### 2. Yükleme paketini üret

```bash
./gradlew bundleRelease
```

Çıktı: `app/build/outputs/bundle/release/app-release.aab` — Play Console'a
yüklenecek dosya budur (APK değil).

### 3. Play Console'da yapılacaklar

`store/` klasöründe hazır olanlar:

| Dosya | Ne için |
|---|---|
| `icon-512.png` | Uygulama simgesi (zorunlu) |
| `feature-graphic.png` | Öne çıkan görsel (zorunlu) |
| `magaza-metinleri.md` | Başlık, açıklamalar, form cevapları |
| `gizlilik-politikasi.md` | Gizlilik politikası metni |
| `kaynak/` | Logo, simge ve öne çıkan görselin düzenlenebilir hâlleri (SVG) |
| `eski-cizimler/` | Eski logo ve yemek çizimleri; uygulama artık kullanmıyor, silinebilir |

Senin yapman gerekenler:

1. [Play Console](https://play.google.com/console) hesabı aç (tek seferlik 25 USD)
2. Uygulamanın adını ve kimliğini (`applicationId`) kesinleştir. Kimlik ilk
   yüklemeden sonra bir daha değiştirilemez
3. Gizlilik politikasını bir web adresinde yayımla (yöntem `magaza-metinleri.md` içinde)
4. Telefonundan en az 2 ekran görüntüsü al
5. `magaza-metinleri.md` içindeki metinleri ve form cevaplarını kopyala
6. `.aab` dosyasını yükle

### Sürüm numarası

Her yeni yüklemede `app/build.gradle.kts` içindeki `versionCode` bir artmalı
(1, 2, 3...). `versionName` kullanıcıya görünen sürümdür ("1.0.0", "1.1.0").
