# Gizli Çağrı Engelleyici (Android) — Tasarım Dokümanı

**Tarih:** 2026-12-08  
**Durum:** Onay Bekliyor  
**Hedef Platform:** Samsung Android (Android 10 / API 29 ve üzeri)

---

## 1. Amaç ve Neden

Kullanıcı, Samsung Android telefonunda engellediği bir numaranın aramaları reddedilse bile **Son Aramalar** listesinde görünmeye devam etmesini istememektedir. Amaç, engellenen numaralardan gelen aramaların hem anında reddedilmesini hem de sistemin arama kaydına ve bildirimlerine hiç düşmeden **tamamen iz bırakmadan** yok olmasını sağlayan hafif bir Android uygulaması yapmaktır.

---

## 2. Hedefler, Kapsam Dışı ve Anti-Hedefler

### Hedefler
- Uygulama içinden engellenecek telefon numaralarını kolayca ekleyip çıkarabilmek.
- Android'in resmi `CallScreeningService` altyapısını kullanarak engelli numaralardan gelen çağrıları anında reddetmek.
- Engellenen çağrının **Son Aramalar** (Call Log) listesine hiç yazılmamasını ve hiçbir bildirim/titreşim/zil üretmemesini sağlamak.
- Günlük aramalar ve rehber için Samsung'un kendi Telefon uygulamasını kullanmaya devam edebilmek.
- Numaraları `+90 5xx...`, `05xx...` veya boşluk/tire içeren farklı yazımlarda bile doğru eşleştirmek.

### Kapsam Dışı (Non-Goals)
- Uygulama içinde gizli bir engellenen arama geçmişi/log tutmak (kullanıcı aramanın hiçbir yerde iz bırakmamasını istemektedir).
- SMS veya MMS engelleme.
- Varsayılan Telefon uygulaması (Default Dialer) olmak.
- Bulut senkronizasyonu veya Google Play Store dağıtım politikalarına özel ek uyarlamalar (kişisel cihaz kullanımı önceliklidir).

### Anti-Hedefler (Anti-Goals)
- Engellenen aramanın Son Aramalar listesinde anlık da olsa görünüp sonradan silinmesi.
- Arka planda sürekli çalışarak pil tüketen bir servis kullanmak.

---

## 3. Değerlendirilen Yaklaşımlar

1. **Android `CallScreeningService` (Seçilen Yaklaşım):**  
   Uygulama `RoleManager.ROLE_CALL_SCREENING` (Arayan Kimliği ve Spam Uygulaması) rolünü alır. Gelen çağrıda sistem yalnızca o an uygulamayı uyandırır; numara listedeyse `setDisallowCall(true)`, `setRejectCall(true)`, `setSkipCallLog(true)` ve `setSkipNotification(true)` yanıtı verilir.  
   - *Artısı:* Resmi API, sıfır pil tüketimi, kayıt Son Aramalar'a hiç yazılmaz, `WRITE_CALL_LOG` gibi ağır izinler gerekmez.  
   - *Ödünleşimi:* Engellenen numaranın Samsung'un kendi Telefon uygulamasındaki engelleme listesinden çıkarılması gerekir.

2. **Arka Plan Servisi + `CallLog` Silici (Elendi):**  
   Arama geldikten sonra `WRITE_CALL_LOG` ile kaydı siler. Kayıt anlık olarak görünebilir, bildirim tetikleyebilir ve Samsung pil optimizasyonu arka plan dinleyicisini durdurabilir.

3. **Varsayılan Telefon Uygulaması Olmak (Elendi):**  
   Tüm arama/rehber/son aramalar arayüzünü sıfırdan yazmayı gerektirir ve Samsung'un kendi Telefon uygulamasını devre dışı bırakır.

---

## 4. Kısıtlar

- **Minimum Android Sürümü:** Android 10 (API 29) ve üzeri (`ROLE_CALL_SCREENING` ve `setSkipCallLog` desteği için).
- **Samsung Çakışması:** Aynı numara hem Samsung Telefon uygulamasında hem bu uygulamada engelli olursa, Samsung'un kendi engellemesi önce çalışıp Son Aramalar'a kayıt yazabilir. Bu nedenle kullanıcıya ilk ekranda bu konuda açık bir uyarı gösterilecektir.

---

## 5. Teknik Tasarım ve Mimari Kararlar

*(Not: Teknoloji yığını ve veri saklama seçimleri geliştirme kolaylığı için öneri olarak belirlenmiştir.)*

- **Dil ve Arayüz:** Native Android — Kotlin + Jetpack Compose (Material 3), tek ekranlı sade tasarım.
- **Veri Saklama:** Engelli numaralar cihazda yerel olarak `SharedPreferences` (veya `DataStore`) içinde saklanır; internet izni istenmez.
- **Ana Ekran Bileşenleri:**
  1. **Durum Kartı:** `RoleManager` üzerinden `ROLE_CALL_SCREENING` rolünün aktif olup olmadığını gösterir; aktif değilse tek dokunuşla sistem izin penceresini açan **"Korumayı Etkinleştir"** butonu sunar.
  2. **Numara Ekleme Alanı:** Telefon numarası giriş kutusu ve **"Engelle"** butonu.
  3. **Engelli Numaralar Listesi:** Eklenen numaraların listesi ve her satırda **"Kaldır"** butonu.
  4. **Kısa Hatırlatma Notu:** Numaraların Son Aramalar'da görünmemesi için Samsung Telefon uygulamasındaki engellemenin kaldırılması gerektiğini belirten kısa not.
- **Numara Eşleştirme Mantığı:**
  - Gelen çağrıdaki numara (`callDetails.handle.schemeSpecificPart`) ve listedeki numaralar karşılaştırılmadan önce rakam dışındaki tüm karakterlerden temizlenir.
  - Başındaki `0` veya ülke kodu (`+90` / `90`) farklılıklarını aşmak için normalize edilmiş son 10 hane (veya 10 haneden kısaysa tam rakam dizisi) üzerinden eşleştirme yapılır.

---

## 6. Geliştiriciye Bırakılan Detaylar

- Android Gradle proje kurulumu (`minSdk = 29`, `targetSdk = 35`), paket adı ve uygulama ikonu.
- Numara normalizasyonu ve eşleştirme mantığı için birim testleri.
- Cihaza yükleme (APK / Android Studio) adımlarının hazırlanması.
