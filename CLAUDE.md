# Ayna için çalışma kuralları

Bu repoda çalışan her geliştirici (insan ya da yapay zekâ) bu kurallara uyar.

## Değişmez kurallar

1. **INTERNET izni yok.** Manifestte INTERNET ve ACCESS_NETWORK_STATE `tools:node="remove"` ile kilitli. İzin ekleyen bir bağımlılık eklenmez; CI APK'yı tarar.
2. **Dış API yok.** Çalışma anında hiçbir ağ çağrısı, hesap girişi, kazıma, resmi olmayan API yok. Modeller APK'nın içinde gelir.
3. **Gerçek kişisel veri repoya girmez.** Testlerde yalnızca sahte kullanıcı simülasyonları (`SahteDuelloKullanicisi` vb.) ya da içeriği tamamen uydurulmuş örnekler kullanılır. `.zip` dosyaları `.gitignore`'da.
4. **Kendi algoritmalarımız (K-11).** Yayımlanmış sistemlerden tasarım fikri alınır; sızdırılmış ya da lisanssız kod kopyalanmaz. Kaynaklar `docs/ANALIZ-YONTEMLERI.md`'de atıfla anılır. Model ya da kütüphane eklemeden önce lisansı KARARLAR'a yazılır.
5. **Korumalar.** Sağlık, din, siyaset, cinsel yönelim, etnik köken çıkarımı ve kişilik teşhisi yok. Kart metinleri `Korumalar.gecerMi`'den geçer. Başkasının mesaj metni hiçbir analize girmez (`Olay` bunu reddeder). Yüz tanıma yok.
6. **Kanıt ve güven.** Her bulgu kanıt sayısı ve güven düzeyiyle gelir; zayıf bulgu gösterilmez; zaman serisi bulguları karıştırma testinden geçer (K-19); kartlar çapraz doğrulama katmanından geçer.
7. **Ham ses, ham görüntü saklanmaz** (M4, M6).

## Dal ve PR düzeni

- Her sürüm kendi dalında (`v0-temel`, `v1-hizli-duello`, …) ve **taslak PR** olarak gelir.
- Ekrem açıkça "birleştir" demeden `main`'e hiçbir şey girmez.
- Akış aynası (ekran kaydı) Ekrem'in ayrı onayı olmadan yapılmaz (K-10).

## Belgeler

Belgeler Türkçe. Her sürüm sonunda `docs/DURUM.md`, `docs/DEGERLENDIRME.md` ve `docs/S25-DENEME.md` güncellenir; her karar `docs/KARARLAR.md`'ye numarayla yazılır. Yöntem değişirse önce `docs/ANALIZ-YONTEMLERI.md` güncellenir.

## Derleme

- APK GitHub Actions'ta derlenir (`.github/workflows/derle.yml`) ve Releases'a konur: `releases/latest/download/ayna.apk`.
- Emülatör testleri (`app/src/androidTest`) şifreli veritabanını, tam silmeyi ve izinleri sınar.
