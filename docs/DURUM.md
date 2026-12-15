# Durum

**Güncelleme:** 2026-12-15 · **Sürüm:** V0 Temel · **Dal:** `v0-temel` · **PR:** taslak, birleştirilmedi

## Çalışan

- **Analiz çekirdeği (`core/`)**: ortak olay biçimi (`Olay`, şema sürümü 1), Meta'nın bozuk Türkçe karakterlerini düzeltme, ZIP envanteri (yalnızca dosya adları, sohbet adları maskeli), 5 dakikalık oturum bölme, haftalık gece payı, tek değişim noktası + karıştırma testi, korumalar listesi.
- **Sahte Instagram üreteci**: Meta biçiminde (ASCII kaçışlı JSON, bozuk Türkçe) 26 haftalık uydurma dışa aktarım; 12. haftada gece payını iki katına çıkarır ve cevap anahtarını (`beklenen.json`) yazar.
- **Testler**: 19 çekirdek testi (telefonsuz) ve 4 emülatör testi (şifreli veritabanı, tam silme, internet izni yok, yedekleme kapalı).
- **Android uygulaması**: 18+ onayı, gizlilik durumu, ZIP envanteri ekranı, kullanım geçmişi ölçümü, şifreli veritabanı sınaması, tam silme. İnternet izni yok.
- **CI**: her gönderimde çekirdek testleri, APK derleme, APK üzerinde izin denetimi, emülatör testleri; başarılı derleme Releases'a konur.

## Doğrulanmayan

- Uygulama gerçek bir telefonda henüz açılmadı; yalnızca CI emülatöründe sınandı.
- Instagram'ın gerçek dosya yolları ve alan adları Ekrem'in kendi dışa aktarımıyla henüz görülmedi.
- S25+ üzerinde kullanım geçmişinin ne kadar geriye gittiği henüz ölçülmedi.

## Bekleyen

- Ekrem'den: S25+'ta V0 denemesi ve ekran sonuçları (bkz. `S25-DENEME.md`).
- Sıradaki sürüm: V1 Hızlı düello, kendi dalında.
- Onay bekleyen: Akış aynası (K-10).
