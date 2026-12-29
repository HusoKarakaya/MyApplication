# Tarım Pazarı

Çiftçilerin ürünlerini ilan olarak yayınladığı, alıcıların arayıp fiyat teklif ettiği ve satıcıya
mesaj, telefon ya da WhatsApp ile ulaştığı bir Android uygulaması (Kotlin, Firebase, MVVM).
Satış ve teslimat uygulama dışında, iki tarafın anlaşmasıyla yapılır.

## Özellikler

- E-posta ile kayıt / giriş, şifre sıfırlama, otomatik giriş
- Çiftçi paneli: ilan ver (en fazla 5 fotoğraf), ilanlarım, stok/fiyat güncelle, ilan sil
- Pazar yeri: Türkçe karakterlere duyarlı arama, kategori çipleri, aranabilir şehir seçici,
  fiyata/tarihe göre sıralama, aşağı çekerek yenileme
- İlan detayı: kaydırılabilir fotoğraf galerisi, satıcıyı ara, WhatsApp'tan yaz
- **Fiyat teklifi:** alıcı ilana kendi fiyatını (isteğe bağlı miktar ve notla) önerir; satıcı
  kabul eder ya da reddeder; alıcı bekleyen teklifini geri çekebilir, reddedilen teklife yeni
  fiyat verebilir. Teklif ve yanıt iki taraf arasındaki sohbete de yazılır. "Gelen Teklifler"
  (satıcı) ve "Tekliflerim" (alıcı) ekranları anlık güncellenir.
- **Satıcı istatistikleri:** ilan başına görüntülenme (kişi başı günde bir), favoriye ekleme,
  teklif ve mesajlaşan alıcı sayıları; son 14 günün çubuk grafiği, tekliflerin durum halkası,
  en çok bakılan ilanlar ve teklife dönüşme oranı. Grafikler kütüphane kullanmadan Canvas ile
  çizilir.
- **Profil fotoğrafı:** Profilim'den galeriden seçilir, kare kırpılıp küçültülür, yapay zekayla
  denetlenir; satıcı profilinde, ilan detayında ve Mesajlarım listesinde görünür.
- Favorilerim ve ilan şikâyeti
- Satıcı profili: 1-5 yıldız puan ve yorumlar (yorumlar da yapay zekayla denetlenir)
- Uygulama içi mesajlaşma: telefon numarası paylaşmadan alıcı ile satıcı yazışır (anlık)
- Yakındaki ilanlar: OpenStreetMap haritasında il başına ilan sayısı, "Konumum" ve
  "Bana en yakın" sıralaması (API anahtarı ve kart gerekmez)
- Hal fiyatları: İzmir Hali'nin günlük fiyatları, ilan detayında hal ortalamasıyla
  karşılaştırma, ilan verirken fiyat önerisi
- Yönetici paneli: şikâyetleri inceleme, kapatma ve ilanı kaldırma
- **Yapay zeka denetimi:** ilan yayınlanmadan önce fotoğraflar ve yazılar Gemini ile kontrol
  edilir; müstehcen, şiddet içeren, tarımla alakasız fotoğraflar ve küfür/hakaret/dolandırıcılık
  içeren yazılar yayınlanmaz
- Material 3 tasarım: tarla yeşili, buğday sarısı ve toprak kiremidi paleti, açık ve **koyu
  tema** (telefonun ayarını izler), ortak üst çubuk, kartlar ve simgeler
- Firestore güvenlik kuralları ve emülatörde çalışan kural testleri

## Mimari

Uygulama **MVVM** (Model-View-ViewModel) ve **depo (repository)** düzeniyle yazıldı; kod
özelliklere göre paketlere ayrıldı:

```
com.example.tarimpazari
├── veri            Model sınıfları ve iş kuralları (Urun, Teklif, IlanFiltresi,
│                   TeklifKurallari, IstatistikHesaplayici). Android'e bağlı değil, birim testli.
├── veri.depo       Firestore ve dış servislerle konuşan depolar (IlanDeposu, TeklifDeposu,
│                   IstatistikDeposu, MesajDeposu, FavoriDeposu, HalFiyatlari, Moderasyon ...)
├── ortak           Ortak yardımcılar ve TemelActivity, EkranDurumu, ortak.grafik (çizimler)
└── ui.<özellik>    Ekranlar: giris, anamenu, pazar, satici, teklif, istatistik, mesaj,
                    profil, hal, yonetici
```

```mermaid
flowchart LR
    A[Activity<br/>ekranı çizer] -- dokunuşlar --> V[ViewModel<br/>ekran durumu]
    V -- StateFlow --> A
    V --> D[Depo<br/>veri.depo]
    D --> F[(Cloud Firestore)]
    V --> K[İş kuralları<br/>veri]
```

- **Activity** sadece ekranı çizer ve dokunuşları ViewModel'e iletir.
- **ViewModel** ekran durumunu `StateFlow` ile yayınlar; ekran döndürülünce veri yeniden
  indirilmez. Örnekler: `AnaSayfaViewModel`, `UrunDetayViewModel`, `TekliflerViewModel`,
  `IstatistikViewModel`.
- **Depolar** Firestore erişimini tek yerde toplar; anlık listeler `Flow` olarak gelir
  (ör. `TeklifDeposu.gelenTeklifler()`).
- **İş kuralları** (arama/sıralama, teklif doğrulama, istatistik hesaplama) saf Kotlin'dir ve
  `app/src/test` altındaki birim testleriyle denetlenir.

Eski ekranların bir kısmı hâlâ depoları doğrudan çağırıyor; yeni ekranlar ve en çok kullanılan
ekranlar (pazar, ilan detayı, teklifler, istatistikler) ViewModel'e taşındı.

## Veri yapısı (Cloud Firestore)

| Yol | İçerik | Kim okur / yazar |
|---|---|---|
| `kullanicilar/{uid}` | ad soyad, telefon, e-posta, adres | sadece kendisi |
| `kullanicilar/{uid}/favoriler/{ilanId}` | favori ilanlar | sadece kendisi |
| `profilFotolari/{uid}` | küçük profil fotoğrafı (Base64 JPEG, ~45 KB) | giriş yapan herkes okur, sahibi yazar |
| `saticilar/{uid}` | alıcılara gösterilen ad soyad + telefon | giriş yapan herkes okur, sahibi yazar |
| `ilanlar/{ilanId}` | ilan bilgileri + küçük kapak önizlemesi | giriş yapan herkes okur, sahibi yazar |
| `ilanlar/{ilanId}/fotolar/{0..4}` | büyük fotoğraflar (Base64 JPEG) | giriş yapan herkes okur, sahibi yazar |
| `degerlendirmeler/{saticiId}_{puanlayanId}` | puan ve yorum | giriş yapan herkes okur, yazan kendisi |
| `sohbetler/{ilanId}_{aliciId}` | sohbet özeti | sadece iki taraf |
| `sohbetler/{id}/mesajlar/{id}` | mesajlar | sadece iki taraf; değiştirilemez |
| `teklifler/{ilanId}_{aliciId}` | fiyat teklifi (fiyat, miktar, not, durum) | sadece alıcı ve satıcı; alıcı verir/geri çeker, satıcı yanıtlar |
| `ilanIstatistikleri/{ilanId}` | görüntülenme ve favori sayaçları | sadece ilan sahibi okur; diğerleri sadece +1/-1 yazar |
| `ilanIstatistikleri/{ilanId}/gunler/{yyyyMMdd}` | günlük görüntülenme | sadece ilan sahibi okur; diğerleri sadece +1 yazar |
| `sikayetler/{id}` | kullanıcı şikâyetleri | herkes oluşturur, sadece yöneticiler okur/kapatır |
| `yoneticiler/{uid}` | yönetici listesi | sadece Firebase konsolundan eklenir |

Fotoğraflar Firebase Storage yerine Firestore'da tutuluyor, çünkü Storage Şubat 2026'dan beri
Blaze (kartlı) plan istiyor. Her fotoğraf en fazla 1280 px ve ~500 KB'a sıkıştırılır; listelerde
yalnızca ~60 KB'lık önizleme indirilir.

## Kurulum (Firebase konsolu)

1. **Güvenlik kuralları:** Firestore Database > Kurallar sekmesine `firestore.rules` dosyasının
   içeriğini yapıştırıp *Yayınla*. (Ya da Firebase CLI ile `firebase deploy --only firestore:rules`.)
2. **Yapay zeka (Firebase AI Logic):** Konsolda *AI Logic* bölümünü açıp *Gemini Developer API*'yi
   seçin. Bu seçenek kart istemez ve ücretsiz kotası vardır. Kullanılan model
   `Moderasyon.MODEL_ADI` sabitinde yazılıdır.
3. **App Check:** AI Logic kurulumu App Check'i zorunlu kılar.
   - Geliştirirken uygulamayı bir kez çalıştırın, Logcat'te
     `DebugAppCheckProvider: Enter this debug secret ...` satırındaki kodu kopyalayın ve
     *App Check > Uygulamalar > Debug token'larını yönet* kısmına ekleyin. Bu kodu paylaşmayın.
   - Yayın sürümü için *App Check > Uygulamalar* altında uygulamayı **Play Integrity** ile kaydedin.
4. **API anahtarı:** `google-services.json` herkese açık depoda olduğu için Google Cloud konsolu >
   *API'ler ve Hizmetler > Kimlik bilgileri* altındaki Android anahtarına "Android uygulamaları"
   kısıtlaması (paket adı `com.example.tarimpazari` + SHA-1) eklenmesi önerilir.
   SHA-1'i Android Studio'da Gradle panelinden `signingReport` ile alabilirsiniz.

5. **Yönetici hesabı:** Authentication > Users'tan kendi hesabınızın *User UID*'sini kopyalayın.
   Firestore > Veri'de `yoneticiler` adlı koleksiyon oluşturup belge kimliği olarak bu UID'yi
   yazın (alan eklemeden ya da `ad: "..."` gibi bir alanla kaydedin). Uygulamayı yeniden
   açınca ana menüde "Yönetici Paneli" görünür.

## Kullanılan ücretsiz servisler

- **Harita:** OpenStreetMap (osmdroid). Anahtar gerekmez; haritanın altında
  "© OpenStreetMap katkıcıları" yazısı lisans gereğidir.
- **Hal fiyatları:** İzmir Büyükşehir Belediyesi Açık Veri Portalı, "Sebze ve Meyve Hal
  Fiyatları" servisi. Anahtar gerekmez. Türkiye geneli için ücretsiz ve güvenilir bir servis
  bulunmadığından İzmir Hali referans alınır.
- **Yapay zeka:** Firebase AI Logic, Gemini Developer API (ücretsiz katman).

## Kural testleri

```
cd kural-testleri
npm install
npm test
```

Node.js 20+ ve Java 21 gerekir. Testler gerçek projeye dokunmaz, yerel emülatörde çalışır.

## Birim testleri

Android Studio'da `app/src/test` klasörüne sağ tıklayıp *Run Tests*: Türkçe arama ve fiyat
okuma, ilan filtresi ve sıralama, teklif doğrulama, istatistik hesaplama.

## Bilinen sınırlar ve sonraki adımlar

- Yapay zeka denetimi uygulamanın içinde çalışır. Uygulamayı değiştiren biri Firestore'a doğrudan
  yazmayı deneyebilir; tam koruma için aynı kontrol Cloud Functions ile sunucuda yapılmalıdır
  (Blaze planı gerekir). Şikâyet özelliği bunun için ikinci bir katmandır.
- Gemini Developer API'nin ücretsiz katmanında gönderilen içerik Google tarafından ürün geliştirme
  için kullanılabilir; ayrıntılar için Gemini API kullanım koşullarına bakın.
- Miktar ve fiyat Firestore'da metin olarak tutuluyor (eski ilanlarla uyumluluk için).
- Anlık bildirimler (yeni mesaj, favori ilanın fiyatı düştü) Cloud Functions + Cloud Messaging
  ister; Cloud Functions Blaze planı gerektirdiği için eklenmedi. Mesajlar uygulama açıkken
  anlık güncellenir.
- Değerlendirme yapan kişinin gerçekten alışveriş yaptığı doğrulanmıyor (bunun için sipariş
  sistemi gerekir).
- İstatistik sayaçlarını kurallar sadece birer birer artmaya izin verecek şekilde korur, ama
  uygulamayı değiştiren biri sayacı tekrar tekrar artırabilir; kesin sayım için Cloud Functions
  gerekir. Görüntülenme ve favori sayımı bu sürümle başladı; önceki favoriler sayılmaz.
