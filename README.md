# Ayna

**Kendi tepkilerinle kendini tanı.** Ayna, kısa oyunlardaki seçimlerinden ve telefonu kullanma ritminden, **yalnızca telefonda** ve **bizim yazdığımız algoritmalarla** seni sana gösteren bir Android uygulamasıdır. Sosyal medya hesabı, dışa aktarım dosyası ya da dış servis gerekmez (K-22).

- **İnternet izni yok.** Uygulama veriyi hiçbir yere gönderemez; bu, manifestte ve her derlemede denetlenir.
- **Dış API yok.** Hesaba giriş yok, kazıma yok, sunucu yok.
- **Kendi algoritmalarımız.** Bütün modüller tek bir olay akışına yazar; telefonda eğitilen tek bir kişisel model (GRU sıra modeli, iki kule, çok görevli) bu akıştan öğrenir. Yöntemler ve ölçülen sonuçlar: docs/ANALIZ-YONTEMLERI.md.
- **Korumalar.** Sağlık, din, siyaset, cinsel yönelim, etnik köken çıkarımı ve kişilik teşhisi yok.

## İndir

En son APK: **https://github.com/iwillcodesomething/ayna/releases/latest/download/ayna.apk**

Telefonda kurma ve deneme adımları: [docs/S25-DENEME.md](docs/S25-DENEME.md)

## Uygulamayı açınca

Ana ekranda tek cümlelik açıklama ve altı modülün kartı var; her kart bir bulguya ne kadar kaldığını gösterir.

1. **Hızlı düello** (oynanabilir): 40 düelloluk turlar; hızlı ve rahat seçimler, tepki süresi, söylediğin ilk 5 ile seçimlerinin karşılaştırması.
2. **Telefon ritmi** (izin ve ilk ölçüm hazır; ritim analizi sıradaki sürümde).
3. Kendini tahmin, 4. Galeri hafızası, 5. Serbest yazı, 6. Ses enerjisi (sırada).

## Durum

Ayrıntı: [docs/DURUM.md](docs/DURUM.md).

## Belgeler

| Belge | İçerik |
|---|---|
| [ROADMAP.md](ROADMAP.md) | Tek yol haritası, mimari, V0 kapsamı |
| [CONTRIBUTING.md](CONTRIBUTING.md) | Katkı rehberi: gizlilik kuralları, yeni modül eklemek |
| [docs/ANALIZ-YONTEMLERI.md](docs/ANALIZ-YONTEMLERI.md) | Her modülün girdisi, algoritması, doğrulaması; çapraz doğrulama katmanı |
| [docs/KARARLAR.md](docs/KARARLAR.md) | Numaralı karar günlüğü |
| [docs/GIZLILIK.md](docs/GIZLILIK.md) | Güvenlik modeli ve korumalar |
| [docs/DEGERLENDIRME.md](docs/DEGERLENDIRME.md) | Hedefler ve ölçülen değerler |
| [docs/S25-DENEME.md](docs/S25-DENEME.md) | Telefonda deneme adımları |
| [docs/VERI-KAYNAKLARI.md](docs/VERI-KAYNAKLARI.md) | Rafa kaldırılan dışa aktarım çalışmasının notları (K-22) |

## Geliştirme

```
./gradlew :core:test            # analiz çekirdeği, telefon gerekmez
./gradlew :app:assembleRelease  # APK (Android SDK gerekir)
```

Android SDK'sı olmayan makinede yalnızca çekirdek: `AYNA_SADECE_CEKIRDEK=1 gradle :core:test`.

Yapı:

- `core/` saf Kotlin/JVM analiz çekirdeği: `modul/` eklenti arayüzü ve kayıtlı modüller, `birlesik/` ortak olay akışı, birleşik model, taban çizgileri, canlı öğrenme ve Fark etmediklerin bulguları, `duello/` Hızlı düello, `uretec/` sahte kişiler, `koruma/` korumalar. (Dışa aktarım kodu `zip/` ve `uretec/SahteInstagramUreteci` rafta durur, uygulamada kullanılmaz.)
- `app/` Android uygulaması (Kotlin + Jetpack Compose, SQLCipher).

Gerçek kişisel veri **asla** repoya girmez; testlerde yalnızca sahte kullanıcı simülasyonu kullanılır.

## Lisans

AGPL-3.0. Bkz. [LICENSE](LICENSE).
