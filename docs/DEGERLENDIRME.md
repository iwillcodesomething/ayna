# Değerlendirme

Ayarlama yapılan veri ile doğrulama yapılan veri her zaman ayrıdır. Her sürümde ölçülen gerçek değer buraya yazılır; hedef tutmazsa bu da yazılır.

## Doğrulama yolları

1. **Sahte kullanıcılar:** `SahteDuelloKullanicisi` gibi simülasyonlar bilinen gizli değerlerle oynar; analiz bunları bulmalı, eklenmemiş örüntü bulmamalı. (V0'daki `SahteInstagramUreteci` rafta, K-22.)
2. **Karıştırma testi:** Zaman damgaları ya da seri karıştırılır; gerçek örüntü kaybolmalı.
3. **Geçmişte tutulan dönem:** Son 2 ay görülmeden profil çıkarılır, son 2 ayı ne kadar öngördüğü ölçülür.
4. **Kendi beyanın:** "Fark etmediklerin" ekranındaki "bilmiyordum ama doğru / biliyordum / yanlış" düğmeleri (cihazda kalır, K-28).

## Hedefler ve ölçülen değerler

| Hedef | Ölçüm | Hedef değer | Sürüm | Ölçülen |
|---|---|---|---|---|
| İnternet | APK'da INTERNET izni | Yok | Her sürüm | V0: yok (CI `aapt2`) |
| Üreteç biçimi | Sahte ZIP'teki JSON dosyalarının envanterde tanınma oranı | %100 | V0 | V0: %100 (üretecin bütün JSON dosyaları) |
| Eklenen örüntüyü bulma | Sahte veride eklenen gece payı değişimi | Oturum sayıları birebir; değişim haftası ±1 | V0 | V0: oturum ve gece sayıları 26 haftada birebir; değişim haftası 12 (beklenen 12); karıştırma p < 0,01 |
| Sahte bulgu | Örüntüsüz veride p < 0,05 çıkan değişim | ≤ %5 | V0–V7 | V0: 40 sahte veri setinde ≤ 4 (test geçti) |
| Koruma testleri | Hassas kelime, kişilik sıfatı, başkasının metni | 0 | Her sürüm | V0: liste ve `Olay` kısıtı testte |
| θ geri bulma (M1) | Spearman, 300 düello, 10 sahte kullanıcı | ≥ 0,85 | V1 | İki mod birlikte ort. 0,91 (en düşük 0,87); yalnız rahat ort. 0,85 (en düşük 0,78). 150 düelloda ort. 0,79 (K-21) |
| Hızlı–rahat farkı (M1) | 3/30 öğede +2 logit, 600 düello, 10 deneme | %90 bulunmalı | V1 | **Tutmadı:** 2–3/10. Kartlar 600 düellodan sonra ve temkinli dille (K-21) |
| Sahte fark (M1) | Fark eklenmemiş, 600 düello, 10 deneme | ≤ %5 | V1 | 0–1/10 genel; öğe düzeyinde 0–2/300 |
| Açılış (uygulama) | Emülatörde soğuk açılış, onay, tur, sonuç ekranı | Geçmeli | V1 | Android 14 ve 15 (CI) |
| Modüllerin ana akışı | Emülatörde: düello turu, Kendini tahmin (20 kilitli tahmin), ses ölçümü, serbest yazı, galeri taraması, Fark etmediklerin (sahte akışla bulgu + puan) | Geçmeli, çökme yok | V2 | Android 14 ve 15 (CI) |
| Canlı öğrenme | İlk eğitimden sonra parça parça öğrenirken sonraki uygulama isabeti | Taban çizgisinin altına düşmemeli | V2 | 0,672 / saatli Markov 0,603 |
| Sonraki uygulama (birleşik model) | İlk 1 isabet, en iyi taban çizgisine (saatli Markov) fark, 84 günlük yapılı sahte kişi | ≥ +5 puan | V2 | **+8,7 ve +10,8 puan** (0,717 / 0,630; 0,692 / 0,584) |
| Uydurma üstünlük (birleşik model) | Yapısız sahte kişide ilk 1 fark | −2 … +4 puan | V2 | 0,0 puan |
| Düello (birleşik model) | Log kayıp, en iyi taban çizgisine fark | ≤ +0,015 | V2 | +0,001 ve +0,010 (Bradley–Terry ile başa baş, K-27) |
| Süre tahmini (birleşik model) | Sonraki olaya log saniye hata, tür × saat ortancasına karşı | Daha düşük | V2 | 0,579 / 0,617; 0,573 / 0,609 |
| Zincir bulma (Fark etmediklerin) | Bulunan zincirlerin ekilmiş rutin adımı olması | %100 | V2 | %100 (6/6); yapısız kişide 0 zincir |
| Kayma ve gece bulguları | Ekilen değişim bulunur, ekilmeyen bulunmaz | Geçmeli | V2 | Geçti (gece p ≈ 0,004) |
| Döngü bulma (M2) | Eklenen döngülerden bulunan | ≥ %90 | V2 | Zincir bulgularıyla karşılandı |
| Otomatik pilot (M3) | Rastgele seçen kişide düello başarısı | Şans düzeyi | V2 | 0,507 |
| Konu doğruluğu (M4) | Etiketli sahte set | ≥ %80 | V3 | Ölçülmedi: etiketli gerçek fotoğraf seti repoya giremez. Ölçülen: etiket→konu sözlüğü testi, ekilen konu kaymasının bulunması, emülatörde çizilmiş 5 resmin incelenmesi |
| Tema bulma (M5) | Sahte günlük metinler | ≥ %80 | V4 | Örnek metinlerde konular bulundu; hassas kelimeler hiçbir konuya sayılmadı; ekilen konu kayması bulundu (13 yazıda 1 → 12 yazıda 8), yapısız kişide 6 tohumda ≤ 1 |
| F0 hatası (M6) | Sentetik ses | ≤ 3 Hz | V5 | 95, 140, 210, 300 Hz'de hata < 0,1 Hz; konuşma hızı 3 ve 6 hece/sn ayrılıyor; ses diske yazılmıyor (emülatör) |
| Çapraz katman | Yapısız kişide Güçlü bulgu (zincir, gece, kayma) | 8 tohumda ≤ 1 | V2 | Geçti; ekilen zincirlerin hepsi iki yarıda da tekrar ediyor (Güçlü) |
| Kullanıcı onayı | "Doğru" ya da "kısmen" oranı | ≥ %70 | V7 | — |
| Yeni bilgi (asıl kalite ölçüsü) | "Bilmiyordum ama doğru" payı | ≥ %30 | V2 sonrası, gerçek kullanımda | — |
| Hız | Düello sonuç ekranının S25+'ta hesaplanması (600 düello) | ≤ 5 saniye | V1 | Gerçek telefonda ölçülecek |
