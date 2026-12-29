# Tarım Pazarı

Çiftçilerin ürünlerini ilan olarak yayınladığı, alıcıların arayıp satıcıya telefon ya da
WhatsApp ile ulaştığı bir Android uygulaması (Kotlin, Firebase).

## Özellikler

- E-posta ile kayıt / giriş, şifre sıfırlama, otomatik giriş
- Çiftçi paneli: ilan ver (en fazla 5 fotoğraf), ilanlarım, stok/fiyat güncelle, ilan sil
- Pazar yeri: Türkçe karakterlere duyarlı arama, kategori çipleri, aranabilir şehir seçici,
  fiyata/tarihe göre sıralama, aşağı çekerek yenileme
- İlan detayı: kaydırılabilir fotoğraf galerisi, satıcıyı ara, WhatsApp'tan yaz
- Favorilerim ve ilan şikâyeti
- **Yapay zeka denetimi:** ilan yayınlanmadan önce fotoğraflar ve yazılar Gemini ile kontrol
  edilir; müstehcen, şiddet içeren, tarımla alakasız fotoğraflar ve küfür/hakaret/dolandırıcılık
  içeren yazılar yayınlanmaz
- Firestore güvenlik kuralları ve emülatörde çalışan kural testleri

## Veri yapısı (Cloud Firestore)

| Yol | İçerik | Kim okur / yazar |
|---|---|---|
| `kullanicilar/{uid}` | ad soyad, telefon, e-posta, adres | sadece kendisi |
| `kullanicilar/{uid}/favoriler/{ilanId}` | favori ilanlar | sadece kendisi |
| `saticilar/{uid}` | alıcılara gösterilen ad soyad + telefon | giriş yapan herkes okur, sahibi yazar |
| `ilanlar/{ilanId}` | ilan bilgileri + küçük kapak önizlemesi | giriş yapan herkes okur, sahibi yazar |
| `ilanlar/{ilanId}/fotolar/{0..4}` | büyük fotoğraflar (Base64 JPEG) | giriş yapan herkes okur, sahibi yazar |
| `sikayetler/{id}` | kullanıcı şikâyetleri | herkes oluşturur, sadece konsoldan okunur |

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

## Kural testleri

```
cd kural-testleri
npm install
npm test
```

Node.js 20+ ve Java 21 gerekir. Testler gerçek projeye dokunmaz, yerel emülatörde çalışır.

## Birim testleri

Android Studio'da `app/src/test` klasörüne sağ tıklayıp *Run Tests* (Türkçe arama ve fiyat okuma testleri).

## Bilinen sınırlar ve sonraki adımlar

- Yapay zeka denetimi uygulamanın içinde çalışır. Uygulamayı değiştiren biri Firestore'a doğrudan
  yazmayı deneyebilir; tam koruma için aynı kontrol Cloud Functions ile sunucuda yapılmalıdır
  (Blaze planı gerekir). Şikâyet özelliği bunun için ikinci bir katmandır.
- Gemini Developer API'nin ücretsiz katmanında gönderilen içerik Google tarafından ürün geliştirme
  için kullanılabilir; ayrıntılar için Gemini API kullanım koşullarına bakın.
- Miktar ve fiyat Firestore'da metin olarak tutuluyor (eski ilanlarla uyumluluk için).
