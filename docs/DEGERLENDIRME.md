# Değerlendirme

Ayarlama yapılan veri ile doğrulama yapılan veri her zaman ayrıdır. Her sürümde ölçülen gerçek değer buraya yazılır; hedef tutmazsa bu da yazılır.

## Doğrulama yolları

1. **Sahte dışa aktarımlar:** `SahteInstagramUreteci` bilinen örüntüler ekler; analiz bunları bulmalı, eklenmemiş örüntü bulmamalı.
2. **Karıştırma testi:** Zaman damgaları ya da seri karıştırılır; gerçek örüntü kaybolmalı.
3. **Geçmişte tutulan dönem:** Son 2 ay görülmeden profil çıkarılır, son 2 ayı ne kadar öngördüğü ölçülür.
4. **Kendi beyanın:** Kartlardaki "doğru / kısmen / yanlış / bilmiyordum" düğmeleri (cihazda kalır).

## Hedefler ve ölçülen değerler

| Hedef | Ölçüm | Hedef değer | Sürüm | Ölçülen |
|---|---|---|---|---|
| İnternet | APK'da INTERNET izni | Yok | Her sürüm | V0: yok (CI `aapt2`) |
| Üreteç biçimi | Sahte ZIP'teki JSON dosyalarının envanterde tanınma oranı | %100 | V0 | V0: %100 (üretecin bütün JSON dosyaları) |
| Eklenen örüntüyü bulma | Sahte veride eklenen gece payı değişimi | Oturum sayıları birebir; değişim haftası ±1 | V0 | V0: oturum ve gece sayıları 26 haftada birebir; değişim haftası 12 (beklenen 12); karıştırma p < 0,01 |
| Sahte bulgu | Örüntüsüz veride p < 0,05 çıkan değişim | ≤ %5 | V0–V8 | V0: 40 sahte veri setinde ≤ 4 (test geçti) |
| Koruma testleri | Hassas kelime, kişilik sıfatı, başkasının metni | 0 | Her sürüm | V0: liste ve `Olay` kısıtı testte |
| Ayrıştırma kapsamı | Gerçek dışa aktarımdaki tanınan JSON oranı | ≥ %95 | V2 | V0 envanteriyle Ekrem'in telefonunda ölçülecek |
| θ geri bulma (M1) | Spearman | ≥ 0,85 | V1 | — |
| Döngü bulma (M2) | Eklenen döngülerden bulunan | ≥ %90 | V2 | — |
| Otomatik pilot (M3) | Rastgele kullanıcıda başarı | Şans düzeyi | V3 | — |
| Konu doğruluğu (M4) | Etiketli sahte set | ≥ %80 | V4 | — |
| Tema bulma (M5) | Sahte günlük metinler | ≥ %80 | V5 | — |
| F0 hatası (M6) | Sentetik ses | ≤ 3 Hz | V6 | — |
| İlgi öngörüsü (D2) | Tutulan 2 ay, ilk 5 konu | ≥ 3/5 | V7 | — |
| Çapraz katman | Rastgele 50 boyutta Güçlü kart | ≤ %5 | V8 | — |
| Kullanıcı onayı | "Doğru" ya da "kısmen" oranı | ≥ %70 | V8 | — |
| Yeni bilgi | "Bunu bilmiyordum" oranı | ≥ %30 | V8 | — |
| Hız | 3 yıllık Instagram dışa aktarımının S25+'ta modelsiz analizi | ≤ 2 dakika | V2 | — |
