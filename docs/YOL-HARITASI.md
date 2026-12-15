# Yol haritası

Tek numaralandırma budur. Her sürüm kendi dalında ve taslak PR'da gelir; Ekrem "birleştir" demeden `main`'e hiçbir şey girmez. Her sürümün sonunda `docs/DURUM.md` ve `docs/S25-DENEME.md` güncellenir. Bir sürüm hedefini tutturamazsa bu açıkça yazılır.

Yöntemlerin ayrıntısı: [`ANALIZ-YONTEMLERI.md`](ANALIZ-YONTEMLERI.md). Kararlar: [`KARARLAR.md`](KARARLAR.md).

## İlke

Ayna, **sosyal medyadan bağımsız**, kişinin bu telefonda ürettiği veriyi **bizim algoritmalarımızla** analiz eder (K-11, K-22). Çekirdek altı uygulama içi modül (M1–M6) ve onların birbirini denetlediği **çapraz doğrulama katmanıdır**. Hiçbir bulgu tek başına "kesin" diye gösterilmez.

Instagram ve benzeri dışa aktarımların okunması (eski D1–D7) **rafa kaldırıldı** (K-22). Ekrem isterse ileride yalnızca isteğe bağlı bir ek olarak dönebilir.

Uygulama açılınca ilk görülen şey oynanabilir bir modül ve her modülün bulguya ne kadar kaldığıdır, dosya seçici değil.

## Sürümler

| Sürüm | Kapsam | Çıkış testi | Başlıca risk |
|---|---|---|---|
| **V0 Temel** ✓ | Repo, belgeler, şifreli veritabanı, INTERNET izni olmayan APK, CI, kullanım geçmişi ölçümü, korumalar | CI yeşil; APK'da INTERNET yok | — |
| **V1 Hızlı düello (M1)** ← şimdi | Ana ekran, oynanabilir düello turları, tepki süresi, Bradley–Terry, hızlı–rahat karşılaştırması, söylenen ilk 5 ile örtük sıranın karşılaştırması, çökme kaydı | Sahte kullanıcıda sıralama geri bulma Spearman ≥ 0,85 (300 düello); emülatörde açılış ve tur testi (Android 14 ve 15) | Hızlı–rahat farkının gücü düşük (K-21); düellolar sıkıcı gelirse veri birikmez |
| **V2 Telefon ritmi (M2)** | UsageStats günlük kayıt (WorkManager), kilit açma ve gece ritmi, döngü bulma (PrefixSpan + Markov), ritim kartları | Sahte veride eklenen döngülerin ve ritim örüntülerinin %90'ı bulunuyor; sahte bulgu ≤ %5 | Samsung'un olay kaydı eksikleri |
| **V3 Kendini tahmin (M3)** | Tahmin kilidi, FTRL çevrimiçi lojistik regresyon, otomatik pilot ölçüsü, kalibrasyon; M1 ve M2 verisiyle | Rastgele seçen sahte kullanıcıda başarı şans düzeyinde; kalibrasyon hatası ≤ 0,1 | Kullanıcının oyunu yenmeye çalışması |
| **V4 Galeri hafızası (M4)** | Cihaz içi görüntü gömmesi, sıfır atışlı konu adları, HDBSCAN, dönemsel kayma; yüz tanıma yok | Konu doğruluğu ≥ %80; APK ≤ 200 MB | Model boyutu ve lisansı (K-05) |
| **V5 Serbest yazı (M5)** | Günlük 60 saniye yazı, tempo, cümle gömmesi, tema kümeleri | Tema bulma ≥ %80; koruma testleri 0 ihlal | Kısa metinlerde gürültü |
| **V6 Ses enerjisi (M6)** | 20 saniye kayıt, bellekte işleme, RMS, YIN ile F0, tempo; ses diske yazılmaz | F0 hatası ≤ 3 Hz; ses diske yazılmıyor (test) | Ortam gürültüsü |
| **V7 Çapraz doğrulama ve rapor** | Tutarlılık kuralları, Fisher birleştirme, Benjamini–Hochberg, "doğru / kısmen / yanlış" düğmeleri, aylık rapor | Rastgele 50 boyutta Güçlü kart ≤ %5; kullanıcı onayı ≥ %70 | Az kişiyle ölçüm gürültülü |
| **V8 Yayın** | Kalıcı imza anahtarı, Türkçe ve İngilizce arayüz, erişilebilirlik, Play Store hazırlığı, SQLCipher yükseltmesi | Tüm testler yeşil | Yayına gönderme Ekrem'in adımı |
| *Dışa aktarımlar* | Instagram, TikTok vb. (eski D1–D7) | — | **Rafta** (K-22) |
| *Akış aynası* | İsteğe bağlı ekran kaydı oturumu | — | **Ekrem'in ayrı onayı olmadan başlamaz** (K-10) |
