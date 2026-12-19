# Durum

**Güncelleme:** 2026-12-19 · **Sürüm:** Ayna 1.0 · **Dal:** `v2-birlesik-model` · **PR:** taslak, birleştirilmedi

## Yön

Sosyal medyadan bağımsız (K-22). Altı modül tek bir olay akışına yazar, tek bir kişisel model bu akıştan telefonda öğrenir (K-25), "Fark etmediklerin" ekranı kanıtlı davranış bulgularını çapraz doğrulamadan geçirip gösterir (K-28, K-31). Modüller eklentidir (K-29).

## Çalışan (emülatörde sınandı)

- **Hızlı düello (M1):** turlar, hızlı/rahat, tepki süresi, Bradley–Terry, söylenen ilk 5.
- **Telefon ritmi (M2):** açılışta kullanım olaylarını akışa ekler, model öğrenir, sıradaki uygulama tahmini ve canlı isabet.
- **Kendini tahmin (M3):** SHA-256 ile kilitli tahmin, 20 soruluk oyun, modelin ve basit yöntemin isabeti.
- **Galeri hafızası (M4):** MobileNet ile cihaz içi konu, son 120 gün, konu kayması.
- **Serbest yazı (M5):** 60 saniye, konu sözlüğü, yazma hızı; metin saklanmaz.
- **Ses enerjisi (M6):** 20 saniye, enerji, YIN perde, konuşma hızı, duraklama; ses saklanmaz.
- **Fark etmediklerin:** otomatik zincir, saat alışkanlığı, söylenen/yapılan, acele/karar, kayma, gece–ertesi gün (telefon, ses, yazı); puanlama ve kalite ölçüsü.
- **Testler:** 61 çekirdek testi; Android 14 ve 15 emülatöründe açılış, düello turu, Kendini tahmin oyunu, ses ölçümü, serbest yazı, galeri taraması, Fark etmediklerin (sahte akışla bulgu ve puan), şifreli veritabanı.

## Doğrulanmayan

- **Gerçek S25+ üzerinde hiçbir modül denenmedi.** Emülatörde mikrofon yok (ses testi üretilmiş sesle), galeri testi çizilmiş resimlerle.
- Samsung'un kullanım olaylarını eksiksiz kaydedip kaydetmediği.
- Galeri konu doğruluğu gerçek fotoğraflarda ölçülmedi.
- Düelloda bağlam etkisi henüz öğrenilemiyor (K-27).

## Bekleyen

- Ekrem'den: S25+ denemesi (S25-DENEME.md) ve kalıcı imza anahtarı için GitHub'a gizli anahtar eklemek (V7).
- Sıradaki: Fisher birleştirmesi, otomatik pilot / beklenmedik anlar bulguları, aylık rapor (V6).
- Onay bekleyen: Akış aynası (K-10).
