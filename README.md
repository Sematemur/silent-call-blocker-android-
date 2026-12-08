# Gizli Çağrı Engelleyici (Android)

Engellenen telefon numaralarından gelen aramaların anında reddedilmesini ve cihazın **Son Aramalar (Call Log)** listesi ile bildirimlerinde hiçbir iz bırakmamasını amaçlayan hafif bir Android uygulamasıdır.

> **Platform Notu:** Uygulama **Android 10 (API 29) ve üzeri** cihazlar için tasarlanmıştır (`RoleManager.ROLE_CALL_SCREENING` ve `setSkipCallLog` desteği gerektirir). iOS işletim sistemi üçüncü parti uygulamaların sistem arama kaydını bu şekilde yönetmesine izin vermediği için iOS desteği yoktur.

---

## Özellikler

- **Sessiz Çağrı Engelleme (`CallScreeningService`):** Gelen çağrı engelli listedeyse sistem tarafından anında reddedilir; zil çalmaz, bildirim/titreşim üretilmez ve `setSkipCallLog(true)` ile arama kaydına yazılmaması sağlanır.
- **Akıllı Numara Normalizasyonu:** `+90 532 123 45 67`, `00905321234567`, `0532-123-4567` ve `5321234567` gibi farklı yazım biçimlerini rakam dışındaki karakterlerden arındırıp son 10 hane üzerinden normalize ederek eşleştirir.
- **Yerel Engelleme Listesi:** Numaralar cihazda yerel olarak saklanır; internet izni gerektirmez.
- **Geçmiş Kayıt Eşleştirme:** Engellenen numaralara ait arama kaydı girdilerini farklı formatlarıyla eşleştirebilen yardımcı yapı (`CallLogMatcher`) içerir.
- **Varsayılan Telefon Uygulamasını Değiştirmez:** Günlük aramalar ve rehber için cihazın kendi Telefon uygulamasını kullanmaya devam edebilirsiniz.
- **Hafif APK:** Depo kökünde hazır derlenmiş `GizliEngelleyici.apk` (~44 KB) dosyası yer alır.

---

## Kurulum ve Kullanım

1. Depodaki `GizliEngelleyici.apk` dosyasını Android 10+ cihazınıza kurun (gerekirse *"Bilinmeyen uygulamalara izin ver"* onayını verin).
2. Uygulamayı açarak **Arayan Kimliği ve Spam Uygulaması** (`ROLE_CALL_SCREENING`) rolünü **Gizli Engelleyici** için etkinleştirin.
3. Engellemek istediğiniz telefon numaralarını listeye ekleyin.
4. **Samsung Cihazlar İçin Önemli Not:** Engellediğiniz bir numara hem Samsung Telefon uygulamasında hem de bu uygulamada engelliyse, Samsung'un kendi engellemesi önce devreye girip Son Aramalar'a kayıt düşebilir. Bu nedenle numarayı Samsung'un kendi Telefon uygulamasındaki engelleme listesinden kaldırıp yalnızca bu uygulamada engelli bırakın.

---

## Depo Yapısı

```text
.
├── GizliEngelleyici.apk                  # Derlenmiş Android APK dosyası
├── LICENSE                               # MIT Lisansı
├── build.gradle.kts                      # Kök Gradle yapılandırması (AGP 8.7.3, Kotlin 2.0.21)
├── settings.gradle.kts                   # Proje adı (GizliCagriEngelleyici) ve modüller
├── gradle.properties                     # Gradle ve AndroidX ayarları
├── app/
│   └── src/
│       └── test/java/com/gizliengelleyici/app/
│           ├── data/
│           │   ├── BlocklistRepositoryTest.kt
│           │   └── CallLogCleanerTest.kt
│           ├── domain/
│           │   └── PhoneNumberNormalizerTest.kt
│           └── service/
│               └── CallScreeningDecisionTest.kt
└── docs/
    └── superpowers/
        ├── specs/2026-12-08-cagri-engelleyici-design.md   # Tasarım dokümanı
        └── plans/2026-12-08-cagri-engelleyici.md          # Uygulama planı
```

---

## Dokümantasyon

Projenin mimari kararları, kapsam dışı bırakılan hedefler ve teknik tasarım detayları için:
- [Tasarım Dokümanı](docs/superpowers/specs/2026-12-08-cagri-engelleyici-design.md)
- [Uygulama Planı](docs/superpowers/plans/2026-12-08-cagri-engelleyici.md)

---

## Lisans

Bu proje [MIT Lisansı](LICENSE) altında lisanslanmıştır.
