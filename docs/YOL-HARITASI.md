# Yol haritası

Tek numaralandırma budur. Her sürüm kendi dalında ve taslak PR'da gelir; Ekrem "birleştir" demeden `main`'e hiçbir şey girmez. Her sürümün sonunda `docs/DURUM.md` ve `docs/S25-DENEME.md` güncellenir. Bir sürüm hedefini tutturamazsa bu açıkça yazılır ve bir sonrakine geçilmez.

Yöntemlerin ayrıntısı: [`ANALIZ-YONTEMLERI.md`](ANALIZ-YONTEMLERI.md). Kararlar: [`KARARLAR.md`](KARARLAR.md).

## İlke

Ayna kişinin verisini **bizim algoritmalarımızla** telefonda analiz eder (K-11). İki veri ailesi var:

- **Uygulama içi modüller (M1–M6):** dışa aktarım gerektirmez, veriyi uygulama kendisi toplar (K-12).
- **Dışa aktarım modülleri (D1–D7):** kişinin platformdan indirdiği kendi verisi.

Hiçbir bulgu tek başına gösterilmez; **çapraz doğrulama katmanı** modüller birbirini desteklediğinde kart açar.

## Sürümler

| Sürüm | Kapsam | Çıkış testi | Başlıca risk |
|---|---|---|---|
| **V0 Temel** | Repo, Türkçe belgeler, ortak olay biçimi, sahte Instagram üreteci, şifreli veritabanı, INTERNET izni olmayan APK, CI, ZIP envanteri, kullanım geçmişi ölçümü, korumalar listesi | CI yeşil; APK'da INTERNET yok; üreteç Instagram biçiminde ZIP üretiyor ve eklenen gece örüntüsü bulunuyor | Instagram'ın gerçek dosya yolları farklı olabilir (envanter bunu gösterecek) |
| **V1 Hızlı düello (M1)** | Düello ekranı, öğe seti, tepki süresi ölçümü, Bradley–Terry, hızlı–rahat karşılaştırması, haftalık beyan | Sahte kullanıcıda θ geri bulma Spearman ≥ 0,85; eklenen hızlı–rahat farkının %90'ı bulunuyor; karıştırmada sahte fark ≤ %5 | Düellolar sıkıcı gelirse veri birikmez; tur 2 dakikada tutulur |
| **V2 Telefon ritmi (M2) + Instagram ayrıştırıcı (D1)** | UsageStats günlük kayıt (WorkManager), döngü bulma (PrefixSpan + Markov), Instagram JSON ayrıştırıcı, ritim kartları, tam silme | Ekrem'in gerçek dışa aktarımı %95 okunuyor; sahte veride eklenen döngülerin ve ritim örüntülerinin %90'ı bulunuyor; sahte bulgu ≤ %5 | Samsung'un olay kaydı eksikleri; Instagram biçim farkları |
| **V3 Kendini tahmin (M3)** | Tahmin kilidi (SHA-256 özet), FTRL çevrimiçi lojistik regresyon, otomatik pilot ölçüsü, kalibrasyon | Rastgele seçen sahte kullanıcıda başarı şans düzeyinde; bilinen otomatik alanları bulma ≥ %90; kalibrasyon hatası ≤ 0,1 | Kullanıcının oyunu yenmeye çalışması |
| **V4 Galeri hafızası (M4)** | Fotoğraf seçici, cihaz içi görüntü gömmesi (ONNX Runtime), sıfır atışlı konu adları, HDBSCAN, dönemsel kayma; yüz tanıma yok | Konu doğruluğu ≥ %80; sahte kayma bulma ≥ %90; APK ≤ 200 MB | Model boyutu ve lisansı (K-05) |
| **V5 Serbest yazı (M5)** | Günlük 60 saniye yazı, tempo ölçümü, cümle gömmesi, tema kümeleri, anahtar kelime çıkarıcı | Tema bulma ≥ %80; koruma testleri 0 ihlal | Kısa metinlerde gürültü |
| **V6 Ses enerjisi (M6)** | 20 saniye kayıt, bellekte işleme, RMS, YIN ile F0, hece temposu, duraklama, kişisel taban çizgisi, M2 ile yan yana | Sentetik seste F0 hatası ≤ 3 Hz, tempo hatası ≤ %10; ses diske hiç yazılmıyor (test) | Ortam gürültüsü |
| **V7 Dışa aktarım analizleri (D2–D7)** | Hesap gömmesi (item2vec), etkileşim ağırlıkları, söylediğin ve yaptığın, sosyal çevre (yalnızca sayım), yazı tonu, TikTok ve WhatsApp ayrıştırıcıları, platform etiketleri yan karşılaştırma | İlgi öngörüsü ≥ 3/5; koruma testleri 0 ihlal; başkasının metni hiçbir modele girmiyor | Instagram'da içerik metni az |
| **V8 Çapraz doğrulama ve rapor** | İddia biçimi, tutarlılık kuralları K1–K8, Fisher birleştirme, Benjamini–Hochberg, "doğru / kısmen / yanlış / bilmiyordum" düğmeleri, aylık şablon rapor, YouTube, Spotify, Facebook | Rastgele 50 boyutta Güçlü kart ≤ %5; kullanıcı onayı ≥ %70; yeni bilgi ≥ %30 | Az kişiyle ölçüm gürültülü |
| **V9 Yayın** | Kalıcı imza anahtarı, Türkçe ve İngilizce arayüz, erişilebilirlik, gizlilik politikası, Play Store hazırlığı, SQLCipher yükseltmesi (16 KB sayfa) | Tüm testler yeşil; Play ön kontrolü temiz | Play incelemesi; yayına gönderme Ekrem'in adımı |
| *Akış aynası* | İsteğe bağlı ekran kaydı oturumu | — | **Ekrem'in ayrı onayı olmadan başlamaz** (K-10) |

## İlk yol haritasından eşleme

İlk Claude Doc'taki sürümler (V0–V8) bu tabloya şöyle taşındı (K-20): eski V1 Ritim → V2; eski V2 İlgi → V7 (D2) ve V5 (gömme altyapısı); eski V3 Ayna → V1/V3 ve V8; eski V4 Çevre ve ton → V7; eski V5 Ek kaynaklar → V7 ve V8; eski V6 Akış aynası → onay bekliyor; eski V7 Anlatı → V8 (şablon rapor, K-16); eski V8 Yayın → V9.
