# Ayna 1.0

**İndir:** https://github.com/iwillcodesomething/ayna/releases/latest/download/ayna.apk · Kurulum ve deneme: [docs/S25-DENEME.md](https://github.com/iwillcodesomething/ayna/blob/v2-birlesik-model/docs/S25-DENEME.md)

Kendi tepkilerinle ve telefonunu kullanma biçiminle kendini tanı. Her şey telefonda kalır: uygulamanın **internet izni yok**, dış servis yok.

## İçinde ne var

- **Altı modül:** Hızlı düello, Telefon ritmi, Kendini tahmin, Galeri hafızası, Bir dakikalık serbest yazı, Ses enerjisi. Her biri sade bir anlatım ekranıyla açılır.
- **Tek kişisel model:** bütün modüller tek bir olay akışına yazar; telefonda eğitilen bir sıra modeli (GRU + iki kule + çok görevli) bu akıştan öğrenir ve sıradaki uygulamanı, seçimlerini tahmin eder. Sahte veride sıradaki uygulamada ilk tahmin isabeti %69–72, en iyi basit yöntem %58–63.
- **Fark etmediklerin:** davranışında olup büyük olasılıkla fark etmediğin düzenler, kanıtıyla; çapraz doğrulamadan geçer, sen "bilmiyordum ama doğru / biliyordum / yanlış" diye puanlarsın.
- **Gizlilik:** ses, yazı ve fotoğraf saklanmaz; yalnızca sayılar ve konu adları şifreli veritabanında kalır. Sağlık, din, siyaset, cinsel yönelim, etnik köken çıkarımı ve kişilik teşhisi yok.

## Sınandı / sınanmadı

- Sınandı: 61 çekirdek testi; Android 14 ve 15 emülatöründe açılış ve her modülün ana akışı, çökme yok.
- **Sınanmadı: gerçek bir telefonda (Galaxy S25+) henüz denenmedi.** Emülatörde mikrofon yok, ses testi üretilmiş sesle yapıldı.
- İmza: herkese açık geliştirme anahtarı (K-13). Kalıcı anahtara geçişte bir kez kaldırıp yeniden kurmak gerekecek.

Lisans: AGPL-3.0. Galeri modeli: MobileNet v1 (TensorFlow, Apache-2.0).
