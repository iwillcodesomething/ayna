# Ayna

**Kendi tepkilerinle kendini tanı.** Ayna, kısa oyunlardaki seçimlerinden ve telefonu kullanma ritminden, **yalnızca telefonda** ve **bizim yazdığımız algoritmalarla** seni sana gösteren bir Android uygulamasıdır. Sosyal medya hesabı, dışa aktarım dosyası ya da dış servis gerekmez (K-22).

- **İnternet izni yok.** Uygulama veriyi hiçbir yere gönderemez; bu, manifestte ve her derlemede denetlenir.
- **Dış API yok.** Hesaba giriş yok, kazıma yok, sunucu yok. Galeri modeli (MobileNet, Apache-2.0) APK'nın içindedir.
- **Kendi algoritmalarımız.** Bütün modüller tek bir olay akışına yazar; telefonda eğitilen tek bir kişisel model (GRU sıra modeli, iki kule, çok görevli) bu akıştan öğrenir. Yöntemler ve ölçülen sonuçlar: docs/ANALIZ-YONTEMLERI.md.
- **Korumalar.** Sağlık, din, siyaset, cinsel yönelim, etnik köken çıkarımı ve kişilik teşhisi yok.

## İndir

En son APK: **https://github.com/iwillcodesomething/ayna/releases/latest/download/ayna.apk**

Telefonda kurma ve deneme adımları: [docs/S25-DENEME.md](docs/S25-DENEME.md)

## Uygulamayı açınca

Altı modül ve hepsinin beslediği tek bir kişisel model:

1. **Hızlı düello:** iki seçenekten birine dokun; içgüdü (hızlı) ve karar (rahat) seçimleri, söylediğin ilk 5 ile karşılaştırma.
2. **Telefon ritmi:** Android kullanım kayıtlarından uygulama açılışları, kilit açma, ekran kapanma; model sıradaki uygulamanı tahmin eder.
3. **Kendini tahmin:** Ayna seçimini sen seçmeden önce tahmin edip kilitler; seni ne kadar önceden bildiğini canlı gösterir.
4. **Galeri hafızası:** fotoğraflarının konuları telefondaki küçük bir görüntü modeliyle; yüz ve konum yok.
5. **Bir dakikalık serbest yazı:** konular ve yazma hızı; metin saklanmaz.
6. **Ses enerjisi:** 20 saniyede enerji, perde, konuşma hızı; ses saklanmaz.

**Fark etmediklerin:** bütün modüllerden, kanıtıyla, fark etmediğin davranış düzenleri; çapraz doğrulamadan geçer, sen puanlarsın.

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
