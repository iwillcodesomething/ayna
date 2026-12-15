# Gizlilik ve korumalar

Ayna kişinin kendisini, yalnızca kendi verisi üzerinden ve yalnızca kendi telefonunda analiz eder. Aşağıdaki her kural kodda zorunludur ve bir testle denetlenir. Testi olmayan kural "yapılacak" diye işaretlidir.

## Güvenlik modeli

| Özellik | Nasıl | Test | Durum |
|---|---|---|---|
| İnternet yok | Manifestte INTERNET ve ACCESS_NETWORK_STATE `tools:node="remove"` ile silinir | CI: `aapt2 dump permissions`; emülatör: `internetIzniYok` | V0 ✓ |
| Yedekleme kapalı | `allowBackup=false`, `fullBackupContent=false`, veri çıkarma kurallarında her alan hariç | Emülatör: `yedeklemeKapali` | V0 ✓ |
| Şifreli veritabanı | SQLCipher; 32 baytlık rastgele parola Android Keystore'daki AES-256-GCM anahtarıyla sarılır, `noBackupFilesDir`'de durur | Emülatör: `yazOkuVeSifreliDur` (dosya başlığı düz SQLite değil) | V0 ✓ |
| Tam silme | Veritabanı, sarılmış parola ve Keystore anahtarı silinir; kurtarılamaz | Emülatör: `hepsiniSilAnahtariVeVeriyiYokEder` | V0 ✓ |
| Telemetri yok | Çökme raporu dahil hiçbir izleme kütüphanesi yok | İzin denetimi + bağımlılık listesi incelemesi | V0 ✓ |
| Paylaşım yalnızca kullanıcıyla | Sonuç dışarı yalnızca "paylaş" düğmesiyle, seçilen tek kart olarak çıkar | — | V8 |
| Ham ses diske yazılmaz | Ses bellekte işlenir | M6 testi | V6 |

## İçerik korumaları

| Kural | Kodda nasıl | Test | Durum |
|---|---|---|---|
| Başkasını profillemek yok | `Olay`, gelen mesajın (MESAJ_ALMA) metnini reddeder; kişiler yalnızca sayılır | `OlayTest` | V0 ✓ |
| Sohbet adları gösterilmez | ZIP envanterinde sohbet klasörü adları `<sohbet>` diye maskelenir | `ZipEnvanteriTest` | V0 ✓ |
| Hassas kategori çıkarımı yok | `Korumalar` yasak kelime listesi: sağlık, cinsel yönelim, din, siyaset, etnik köken | `KorumalarTest` | V0 ✓ (liste); kart taraması V1'den itibaren |
| Kişilik teşhisi yok | Aynı listede kişilik etiketleri (MBTI, "içe dönük", "bağımlısın") | `KorumalarTest` | V0 ✓ |
| Kanıtsız kart yok | Kart oluşturucu kanıt sayısı ve güven düzeyi olmadan kart üretmez | — | V1 |
| Yüz tanıma yok | M4'te yüz algılama ve eşleştirme kodu yok | Kod taraması | V4 |
| Ruh sağlığı çerçevesi | Tanı dili yok; ayarlarda genel "destek kaynakları" sayfası | `Korumalar` | V8 |
| 18+ | İlk açılışta kullanıcının kendi onayı | — | V0 ✓ |
| Başkasının dışa aktarımı | Dışa aktarımdaki hesap adı gösterilir, kullanıcı "bu benim hesabım" onayı verir | — | V2 |

## Repoya ne girer, ne girmez

- Gerçek kişisel veri **asla** repoya girmez. `.gitignore` bütün `.zip` dosyalarını dışarıda tutar.
- Testlerde yalnızca `SahteInstagramUreteci` çıktısı kullanılır; içindeki her hesap, metin ve zaman uydurmadır.
- Geliştirme imza anahtarı bilerek herkese açıktır (K-13); kalıcı yayın anahtarı repoya girmez.
