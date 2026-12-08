# Gizli Engelleyici (Android)

Sizi rahatsız eden kişilerin telefonunuzda engellenmesine rağmen **Son Aramalar (Arama Kaydı)** listesinde görünmeye devam etmesini engellemek için geliştirilmiş, **yalnızca Android** kullanıcılarına yönelik ultra hafif bir çağrı engelleme uygulamasıdır.

> **Platform Notu:** Bu proje **yalnızca Android 10 (API 29) ve üzeri** cihazlar için yapılmıştır. iOS (iPhone) işletim sistemi üçüncü parti uygulamaların sistem arama kaydına erişmesine veya kayıt gizlemesine izin vermediği için iOS desteği yoktur.
>
> **Geliştirme Durumu:** Arayüz geliştirmesi devam etmektedir.

---

## Özellikler

- **Sessiz Çağrı Engelleme (`CallScreeningService`):** Engellenen numara aradığında çağrı anında reddedilir; zil çalmaz, bildirim çıkmaz ve sisteme arama kaydına yazılmaması (`setSkipCallLog(true)`) bildirilir.
- **OEM / Samsung Uyumluluğu (`CallLogCleanupJobService`):** Samsung One UI gibi `setSkipCallLog(true)` bayrağını yok sayıp yine de arama kaydı oluşturan cihazlar için, çağrı reddedildikten hemen sonra `JobScheduler` üzerinden arama kaydını otomatik olarak temizler.
- **Geçmiş Kayıtları Anında Temizleme:** Bir numarayı engelleme listesine eklediğiniz anda o numaraya ait geçmişteki tüm arama kayıtları da telefonun arama geçmişinden silinir.
- **Akıllı Numara Eşleştirme:** `+90 532 123 45 67`, `00905321234567`, `0532-123-4567` ve `5321234567` gibi farklı formatları normalize ederek aynı numara olarak tanır.
- **Sıfır İz ve Tam Gizlilik:** Uygulama içinde ayrı/gizli bir arama geçmişi tutulmaz ve **internet izni istenmez**; tüm veriler yalnızca cihazınızda yerel olarak saklanır.
- **Ultra Hafif Boyut (~44 KB):** Harici arayüz kütüphaneleri olmadan doğrudan Android'in yerleşik bileşenleriyle geliştirilmiştir.
- **Günlük Kullanımı Bozmaz:** Varsayılan Telefon uygulamanızı değiştirmeniz gerekmez; normal aramalarınız için telefonunuzun kendi arama uygulamasını kullanmaya devam edersiniz.

---

## Kurulum ve Kullanım (Son Kullanıcı)

1. Derlenen `.apk` dosyasını Android telefonunuza kurun (WhatsApp veya dosya yöneticisi üzerinden kurulumda *"Bilinmeyen uygulamalara izin ver"* onayını verin).
2. Uygulamayı açıp **"Korumayı Etkinleştir"** butonuna dokunun ve **Arayan kimliği ve spam uygulaması** olarak **Gizli Engelleyici**'yi seçin.
3. Engellemek istediğiniz numarayı yazıp **"OK / Engelle"** butonuna basın.
   - *Android 13+ Notu:* APK mağaza dışından kurulduğu için "Arama Kaydı" izni kilitli görünürse **Ayarlar > Uygulamalar > Gizli Engelleyici > sağ üst 3 nokta > Kısıtlı ayarlara izin ver** yolunu izleyin.
4. **Önemli (Samsung):** Numaranın Son Aramalar'da görünmemesi için o numarayı Samsung'un kendi Telefon uygulamasındaki engelleme listesinden kaldırın; yalnızca bu uygulamada engelli bırakın.

---

## Geliştiriciler İçin Derleme ve Test

### Gereksinimler
- **JDK 17**
- **Android SDK (API 35)** (`local.properties` içinde `sdk.dir` tanımlı olmalı)
- **Gradle 8.9+**

### Komutlar

```bash
# Birim testlerini çalıştır
gradle testDebugUnitTest

# Küçültülmüş (R8) APK derle
gradle assembleRelease
```

---

## Proje Yapısı

```text
app/src/main/java/com/gizliengelleyici/app/
├── MainActivity.kt                      # Tek ekranlı arayüz, RoleManager ve izin yönetimi
├── domain/PhoneNumberNormalizer.kt      # Numara normalizasyonu ve eşleştirme
├── data/
│   ├── KeyValueStore.kt                 # SharedPreferences tabanlı yerel depolama
│   ├── BlocklistRepository.kt           # Engelleme listesi ekle/sil/kontrol işlemleri
│   └── CallLogCleaner.kt                # Geçmiş arama kayıtlarını temizleme
└── service/
    ├── CallScreeningDecision.kt         # Gelen çağrı engelleme karar mantığı
    ├── SilentCallScreeningService.kt    # Android CallScreeningService implementasyonu
    └── CallLogCleanupJobService.kt      # Çağrı sonrası gecikmeli CallLog temizleyici
```
