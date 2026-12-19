# Yol haritası (ROADMAP)

Ayna'nın **tek** yol haritası budur. Eski numaralandırmalar (ilk plandaki V1–V8, K-20'deki V0–V9, `docs/YOL-HARITASI.md`) buraya taşındı ve geçersizdir (K-30).

Her sürüm kendi dalında ve taslak PR'da gelir; Ekrem "birleştir" demeden `main`'e hiçbir şey girmez. Her sürümün sonunda `docs/DURUM.md`, `docs/DEGERLENDIRME.md` ve `docs/S25-DENEME.md` güncellenir. Bir sürüm hedefini tutturamazsa bu açıkça yazılır.

Yöntemlerin ayrıntısı: [`docs/ANALIZ-YONTEMLERI.md`](docs/ANALIZ-YONTEMLERI.md). Kararlar: [`docs/KARARLAR.md`](docs/KARARLAR.md). Katkı: [`CONTRIBUTING.md`](CONTRIBUTING.md).

## İlke

Ayna, **sosyal medyadan bağımsız**, kişinin bu telefonda ürettiği veriyi **bizim algoritmalarımızla** analiz eder (K-11, K-22). Mimari dört katmandır:

```
 Modüller (eklentiler, K-29)          M1 Hızlı düello · M2 Telefon ritmi · M3 Kendini tahmin
   anlatım + izin + olay türleri       M4 Galeri · M5 Serbest yazı · M6 Ses enerjisi
            │ olay yazar
            ▼
 Ortak olay akışı (K-25)               AkisOlayi(zaman, tür, öğe, karşı öğe, hızlı, sayı)
            │
            ▼
 Birleşik model (K-25..K-27)           GRU + iki kule + çok görevli başlıklar, telefonda çevrimiçi öğrenir
            │ tahmin + temsil
            ▼
 Fark etmediklerin + çapraz doğrulama  kanıtlı bulgular, "bilmiyordum ama doğru" puanı (K-28)
```

Kuzey yıldızı: kişinin **söylemediği, fark etmediği** davranış düzenlerini kanıtıyla göstermek; asıl kalite ölçüsü "bilmiyordum ama doğru" payı. Platformlarla nerede yarışıp nerede yarışamayacağımız ANALIZ-YONTEMLERI'nde "Dürüst sınırlar" bölümünde.

Değişmez kurallar: internet izni yok, dış API yok, hassas kategori çıkarımı ve kişilik teşhisi yok, başkasını profillemek yok, sızdırılmış ya da lisanssız kod yok, repoda gerçek kişisel veri yok.

## V0 kapsamı (tamamlandı)

V0 yalnızca **temeldir**; analiz içermez. Kapsam:

| Var | Yok (bilerek) |
|---|---|
| Repo, Türkçe belgeler, karar günlüğü | Hiçbir analiz modülü |
| Android uygulama iskeleti (Kotlin + Compose), INTERNET izni olmayan manifest | İnternet, hesap, sunucu |
| SQLCipher ile şifreli veritabanı, anahtar Android Keystore'da, "her şeyi sil" | Bulut yedeği (yedekleme kapalı) |
| CI: çekirdek testleri, APK, `aapt2` ile izin denetimi, Release'e APK | Play Store |
| Kullanım geçmişinin telefonda ne kadar geriye tutulduğunun ölçümü | Kullanım verisinin kaydı |
| Korumalar (yasak kategori taraması) ve sahte veri üreteci | Gerçek veriyle test |

V0'daki Instagram dosya seçici K-22 ile kaldırıldı.

## Sürümler

| Sürüm | Kapsam | Çıkış testi | Durum |
|---|---|---|---|
| **V0 Temel** | Yukarıdaki tablo | CI yeşil; APK'da INTERNET yok | ✓ |
| **V1 Hızlı düello (M1)** | Ana ekran, sade anlatım, oynanabilir turlar, tepki süresi, Bradley–Terry, hızlı–rahat karşılaştırması, söylenen ilk 5 ile seçimler, çökme kaydı | θ geri bulma Spearman ≥ 0,85 (300 düello); emülatörde açılış ve tur testi (Android 14, 15) | ✓ (hızlı–rahat gücü hedefin altında, K-21) |
| **V2 Çekirdek: eklenti arayüzü + ortak akış + birleşik model + M2 + M3 + Fark etmediklerin** | `AynaModulu` arayüzü ve kayıt; ortak olay akışı; birleşik model ve canlı öğrenme; UsageStats'tan akışa aktarım; Kendini tahmin oyunu (kilitli tahmin, canlı isabet); Fark etmediklerin ekranı ve puanlama | Sonraki uygulamada en iyi taban çizgisine ≥ +5 puan; yapısız kişide uydurma üstünlük yok; ekilmemiş zincir 0; her olay türünün tek sahibi (K-26, K-29) | ✓ (emülatörde) |
| **V3 Galeri hafızası (M4)** | Cihaz içi görüntü gömmesi, sıfır atışlı konu adları, kümeleme, konu kayması; FOTO olayları akışa; yüz ve konum yok | Konu doğruluğu ≥ %80; APK ≤ 200 MB | ✓ MobileNet + kaba konu sözlüğü (K-34) |
| **V4 Serbest yazı (M5)** | Günlük 60 saniye, tempo, cümle gömmesi, tema kümeleri; YAZI olayları akışa; metin saklanmaz | Tema bulma ≥ %80; koruma ihlali 0 | ✓ konu sözlüğüyle (K-32) |
| **V5 Ses enerjisi (M6)** | 20 saniye, bellekte işleme, RMS, YIN F0, hece temposu; SES olayları akışa; ses diske yazılmaz | F0 hatası ≤ 3 Hz; ses diske yazılmıyor (test) | ✓ |
| **V6 Çapraz doğrulama ve rapor** | Bulgu iddiaları, tutarlılık kuralları, Fisher + BH, otomatik pilot ve beklenmedik anlar bulguları, aylık rapor | Rastgele 50 boyutta Güçlü kart ≤ %5; "bilmiyordum ama doğru" ≥ %30 | Kısmen: haftaları bölme, bağımsız destek, çelişki (K-31); Fisher, otomatik pilot bulguları ve aylık rapor sırada |
| **V7 Yayın** | Kalıcı imza anahtarı, Türkçe ve İngilizce arayüz, erişilebilirlik, Play Store hazırlığı | Tüm testler yeşil | Yayına gönderme Ekrem'in adımı |
| *Dışa aktarımlar* | Instagram, TikTok vb. (eski D1–D7) | — | **Rafta** (K-22) |
| *Akış aynası* | İsteğe bağlı ekran kaydı oturumu | — | **Ekrem'in ayrı onayı olmadan başlamaz** (K-10) |

**Ayna 1.0** (V0–V5 ve V6'nın ilk kısmı) ön sürüm olmayan bir GitHub sürümü olarak aynı APK bağlantısında yayınlandı. Android 14 ve 15 emülatörlerinde her modülün ana akışı sınandı; S25+ üzerinde doğrulanmadı. Kalıcı imza anahtarı (V7) Ekrem'in GitHub'a gizli anahtar eklemesini bekliyor; o zamana kadar geliştirme anahtarı (K-13).
