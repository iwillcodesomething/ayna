# Durum

**Güncelleme:** 2026-12-15 · **Sürüm:** V1 Hızlı düello · **Dal:** `v1-hizli-duello` · **PR:** taslak, birleştirilmedi

## Yön

Ayna'nın çekirdeği sosyal medyadan bağımsızdır (K-22): uygulama içi modüller ve çapraz doğrulama. V0'daki Instagram dosya seçici uygulamadan kaldırıldı.

## Çalışan

- **Ana ekran:** tek cümlelik açıklama, her modülün bulguya ilerlemesi, çökme kaydı kartı.
- **Hızlı düello (M1):** 12 alan × 30 öğe, 40 düelloluk tek alanlı turlar, hızlı (0,8 sn) ve rahat mod, kare zamanından ölçülen tepki süresi, her seçim anında şifreli veritabanına yazılır. Sonuç ekranı: tur özeti, ön izleme sıralaması, hızlıda ve rahatta ilk 3, söylenen ilk 5 ile seçimlerin karşılaştırması; 150 düellodan sonra Bradley–Terry, karıştırma testi ve bootstrap ile sonuç kartları.
- **Telefon ritmi (M2, ilk adım):** kullanım erişimi izni, son 24 saatte kilit açma ve uygulama geçişi, telefonun tuttuğu geçmiş günü.
- **Testler:** 30 çekirdek testi (sahte kullanıcı simülasyonu dahil); emülatörde Android 14 ve 15'te açılış, onay, tur ve sonuç ekranı testi ile şifreli veritabanı testleri. Bunlar geçmeden APK yayınlanmaz.

## Doğrulanmayan

- Gerçek S25+ üzerinde V1 henüz açılmadı. V0'ın neden çalışmadığı Ekrem'den ayrıntı gelmeden kesin değil (bkz. S25-DENEME, kurulum adımları ve çökme kartı).
- Hızlı–rahat farkının gücü hedefin altında (K-21).
- Tepki süresi ölçümü emülatörde doğruluk açısından sınanamaz; gerçek telefonda kare zamanına göre ölçülür.

## Bekleyen

- Ekrem'den: S25+'ta V1 denemesi (S25-DENEME.md).
- Sıradaki sürüm: V2 Telefon ritmi.
- Onay bekleyen: Akış aynası (K-10).
