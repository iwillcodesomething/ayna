# Ayna

**Kendi verinle kendini tanı.** Ayna, kişinin kendi verisini (Instagram gibi platformlardan resmi yolla indirdiği dışa aktarımlar ve uygulamanın kendi içinde topladığı veriler) **yalnızca telefonda**, bizim yazdığımız algoritmalarla analiz eden bir Android uygulamasıdır.

- **İnternet izni yok.** Uygulama veriyi hiçbir yere gönderemez; bu, manifestte ve her derlemede denetlenir.
- **Dış API yok.** Hesaba giriş yok, kazıma yok, sunucu yok.
- **Kendi algoritmalarımız.** Platformun sana taktığı etiketleri göstermek değil, ham verinden kendi sonucunu çıkarmak (docs/KARARLAR.md, K-11).
- **Korumalar.** Sağlık, din, siyaset, cinsel yönelim, etnik köken çıkarımı ve kişilik teşhisi yok; başkasının mesaj metni analiz edilmez.

## İndir

En son APK: **https://github.com/iwillcodesomething/ayna/releases/latest/download/ayna.apk**

Denemek için tamamen uydurma bir Instagram dışa aktarımı: [ornek-instagram-sahte.zip](https://github.com/iwillcodesomething/ayna/releases/latest/download/ornek-instagram-sahte.zip)

Telefonda deneme adımları: [docs/S25-DENEME.md](docs/S25-DENEME.md)

## Durum

Şu an **V0 (temel)**. Ayrıntı: [docs/DURUM.md](docs/DURUM.md).

## Belgeler

| Belge | İçerik |
|---|---|
| [docs/YOL-HARITASI.md](docs/YOL-HARITASI.md) | Sürümler V0–V9 |
| [docs/ANALIZ-YONTEMLERI.md](docs/ANALIZ-YONTEMLERI.md) | Her modülün girdisi, algoritması, modeli, doğrulaması; çapraz doğrulama katmanı |
| [docs/KARARLAR.md](docs/KARARLAR.md) | Numaralı karar günlüğü |
| [docs/GIZLILIK.md](docs/GIZLILIK.md) | Güvenlik modeli ve korumalar, her kuralın testi |
| [docs/VERI-KAYNAKLARI.md](docs/VERI-KAYNAKLARI.md) | Dışa aktarımların nasıl isteneceği ve alanları |
| [docs/DEGERLENDIRME.md](docs/DEGERLENDIRME.md) | Hedefler ve ölçülen değerler |
| [docs/S25-DENEME.md](docs/S25-DENEME.md) | Telefonda deneme adımları |

## Geliştirme

```
./gradlew :core:test            # analiz çekirdeği, telefon gerekmez
./gradlew :core:sahteVeriUret   # sahte Instagram dışa aktarımı üretir (core/build/sahte)
./gradlew :app:assembleRelease  # APK (Android SDK gerekir)
```

Android SDK'sı olmayan makinede yalnızca çekirdek: `AYNA_SADECE_CEKIRDEK=1 gradle :core:test`.

Yapı:

- `core/` saf Kotlin/JVM analiz çekirdeği: ortak olay biçimi, Meta metin düzeltme, ZIP envanteri, oturumlar, değişim noktası, korumalar, sahte veri üreteci.
- `app/` Android uygulaması (Kotlin + Jetpack Compose, SQLCipher).

Gerçek kişisel veri **asla** repoya girmez; testlerde yalnızca sahte üreteç kullanılır.

## Lisans

AGPL-3.0. Bkz. [LICENSE](LICENSE).
