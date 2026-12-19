# Analiz yöntemleri

> **Yön (K-22, K-25):** Ayna'nın çekirdeği sosyal medyadan bağımsızdır: uygulama içi modüller M1–M6 tek bir ortak olay akışına yazar, tek bir birleşik model bu akıştan öğrenir, çapraz doğrulama katmanı bulguları denetler. Aşağıdaki "Dışa aktarım modülleri" (D1–D7) rafa kaldırıldı; uygulamada yoktur, Ekrem isterse yalnızca isteğe bağlı ek olarak dönebilir.

Bu belge Ayna'nın **nasıl** analiz yaptığını tek yerde tutar. Bir modül yazılmadan önce buradaki bölümü okunur, yazıldıktan sonra gerçekte ne yapıldığı buraya işlenir. Belge ile kod ayrışırsa belge düzeltilir ve fark `docs/KARARLAR.md`'ye yazılır.

Temel ilke (K-11): Ayna platformların bize verdiği etiketleri göstermez, **kendi algoritmalarımızla** ham veriden kendi sonucumuzu çıkarır. Platformun etiketleri en fazla yan karşılaştırma olarak görünür. Yayımlanmış sistemlerden (makaleler ve açık lisanslı kodlar) tasarım fikri alınır; kod bizimdir. Sızdırılmış ya da lisanssız kod repoya girmez.

## İçindekiler

1. [Ortak kurallar](#ortak-kurallar)
2. [Birleşik model](#birleşik-model)
3. [Fark etmediklerin](#fark-etmediklerin)
4. [Uygulama içi modüller](#uygulama-içi-modüller)
   - [M1 Hızlı düello](#m1-hızlı-düello)
   - [M2 Telefon ritmi](#m2-telefon-ritmi)
   - [M3 Kendini tahmin oyunu](#m3-kendini-tahmin-oyunu)
   - [M4 Galeri hafızası](#m4-galeri-hafızası)
   - [M5 Bir dakikalık serbest yazı](#m5-bir-dakikalık-serbest-yazı)
   - [M6 Ses enerjisi](#m6-ses-enerjisi)
5. [Dışa aktarım modülleri](#dışa-aktarım-modülleri)
   - [D1 Ritim ve döngüler](#d1-ritim-ve-döngüler)
   - [D2 Hesap gömmesi ve ilgi kümeleri](#d2-hesap-gömmesi-ve-ilgi-kümeleri)
   - [D3 Etkileşim ağırlıkları](#d3-etkileşim-ağırlıkları)
   - [D4 Söylediğin ve yaptığın](#d4-söylediğin-ve-yaptığın)
   - [D5 Sosyal çevre](#d5-sosyal-çevre)
   - [D6 Yazı tonu](#d6-yazı-tonu)
   - [D7 Platformun etiketleri (yan karşılaştırma)](#d7-platformun-etiketleri-yan-karşılaştırma)
6. [Çapraz doğrulama katmanı](#çapraz-doğrulama-katmanı)
7. [Modeller ve boyut bütçesi](#modeller-ve-boyut-bütçesi)
8. [Yararlanılan yayımlanmış sistemler](#yararlanılan-yayımlanmış-sistemler)

---

## Ortak kurallar

Her modül bu kurallara uyar. Kural testle denetlenmiyorsa yazılmış sayılmaz.

| Kural | Kodda nasıl | Test |
|---|---|---|
| Veri telefondan çıkmaz | Manifestte INTERNET izni yok, `tools:node="remove"` ile kilitli | CI APK'yı `aapt2` ile tarar; emülatör testi `internetIzniYok` |
| Ham ses, ham görüntü, ham metin saklanmaz (M4, M5, M6) | Ham girdi bellekte işlenir, yalnızca özellik vektörü ve sayılar yazılır | Modül testi: veritabanında ham alan yok |
| Başkasını profillemek yok | `Olay` gelen mesaj metnini reddeder; kişiler yalnızca sayılır | `OlayTest`, D5 testleri |
| Hassas kategori çıkarımı yok | Konu sözlüğünde sağlık, din, siyaset, cinsel yönelim, etnik köken yok; kart metinleri `Korumalar` süzgecinden geçer | `KorumalarTest`, her modülde kart taraması |
| Kişilik teşhisi yok | Kart şablonları davranış cümlesi kurar, sıfat kurmaz | Yasak kelime taraması |
| Kanıtsız kart yok | Her kart kanıt sayısı, örnekler ve güven düzeyi taşır | Kart oluşturucu kanıtsız kartı reddeder |
| Zaman | Hepsi UTC saklanır, Türkiye saatiyle (Europe/Istanbul) gösterilir | Saat dilimi testleri |

**Bulgu kartı biçimi:** tek cümlelik bulgu, sayı ve tarih, kanıt sayısı, verinden en çok 3 örnek, küçük grafik, "bu sonuç neden yanlış olabilir" satırı, güven düzeyi, kartı üreten modüller.

**Güven düzeyleri (başlangıç değerleri, ayarlama verisi ile doğrulama verisi ayrı tutularak ayarlanır):**

| Düzey | Koşul | Gösterim |
|---|---|---|
| Güçlü | Modülün en az veri eşiği aşılmış; etki bootstrap %95 güven aralığında sıfırı içermiyor; karıştırma testinde p < 0,01; verinin iki yarısında (tek ve çift haftalar) aynı yönde | Normal |
| Orta | En az veri eşiği aşılmış ve üç koşuldan ikisi sağlanıyor | "Olası" etiketiyle |
| Zayıf | Diğer her durum | Gösterilmez, "daha fazla veri gerekiyor" listesine girer |

**Karıştırma testi** her zaman serisi bulgusunda zorunludur. V0'da sahte veriyle görüldü ki seriyi ikiye bölen en iyi nokta, örüntü yokken bile uçlarda büyük bir fark gösterebiliyor; bu yüzden ham farka değil, karıştırılmış serilere göre p-değerine bakılır (`DegisimNoktasi.karistirmaP`, K-19).

---

## Birleşik model

> **Yön (K-25):** Ayna birbirinden kopuk birkaç basit analizden oluşmaz. Bütün modüller tek bir zaman çizelgesine (ortak olay akışı) yazar; tek bir kişisel model bu akıştan öğrenir ve bütün tahminleri ve "Fark etmediklerin" bulgularını o üretir. Modüller bu modelin duyu organlarıdır.

### Ortak olay akışı

Her olay `AkisOlayi(zaman, tür, öğe, karşı öğe, hızlı mı, sayı)` biçimindedir (`core/.../birlesik/AkisOlayi.kt`). Türler: kilit açma, ekran kapanması, uygulama açılışı (M2), düello seçimi (M1; kazanan ve kaybeden), fotoğraf konusu (M4), yazı konusu (M5), ses enerjisi (M6). Yeni bir modül yalnızca yeni bir olay türü ekler; modelin yapısı değişmez.

### Mimari

Platformların öneri sistemlerindeki yayımlanmış fikirler tek kişilik, cihaz üstü bir modele uyarlandı. Kod bizim; her parçanın dayandığı yayın yanında.

| Parça | Ne yapar | Dayandığı yayın |
|---|---|---|
| Öğe gömmeleri | Her uygulama, düello seçeneği, fotoğraf ve yazı konusu 24 boyutlu bir vektör. Sözlük büyüyebilir; seyrek öğeler "nadir" kovasında toplanır | Monolith (Liu ve ark. 2022), çakışmasız gömme tablosu |
| Sıra modeli | GRU, olay dizisini okuyup 48 boyutlu bir "şu anki durum" vektörü taşır. Girdi: öğe + tür + saat ve gün (sin/cos) + önceki olaydan geçen süre + hızlı mod + sayı | GRU (Cho ve ark. 2014), GRU4Rec (Hidasi ve ark. 2016) |
| Uzun bellek | İki ayrı özet: düello dışı olayların üstel ortalaması (uzun dönem alışkanlık) ve "bugün" ortalaması (yerel 04:00'ten beri) | MIMN (Pi ve ark. 2019), SIM (Pi ve ark. 2020) |
| İki kule puanlama | Kullanıcı kulesi = durum + bellekler + sıradaki an; öğe kulesi = öğe gömmesi. Puan, ikisinin iç çarpımı + öğe yanlılığı | YouTube (Covington ve ark. 2016), iki kule (Yi ve ark. 2019) |
| Çok görevli başlıklar | Aynı temsilden dört tahmin: sonraki uygulama, sonraki düello seçimi, sonraki olaya kalan süre, enerji | Çok görevli öğrenme (Caruana 1997); Instagram Explore ağırlıklı çok görev (Meta 2023) |
| Düello başlığı (geniş ve derin) | Geniş kısım: Bradley–Terry puanları (her 40 seçimde yeniden). Derin kısım: o anki bağlamın öğe başına küçük bir vektörle çarpımı; güçlü ağırlık sönümüyle | Wide & Deep (Cheng ve ark. 2016), çarpanlama makinesi (Rendle 2010), AdamW (Loshchilov ve Hutter 2019) |
| Çevrimiçi öğrenme | Her olay önce tahmin edilir, sonra öğrenilir. 32 olaylık pencerede kesik geri yayılım, Adam (yalnızca dokunulan satırlar), gradyan kırpma 5 | Monolith; Adam (Kingma ve Ba 2015) |
| Kayıt | Model durumu tek bir ikili blob olarak şifreli veritabanına yazılır; uygulama her açıldığında kaldığı yerden devam eder | — |

Telefonda maliyet: 22 bin olaylık bir geçmişte 6 tur eğitim masaüstü JVM'de yaklaşık 3–4 saniye sürer; günlük güncelleme birkaç yüz olaydır ve anlık biter. Model dosyası birkaç yüz KB'dir.

### Nasıl ölçülüyor

Önce tahmin et, sonra öğren (prequential) değerlendirme, zaman sırasıyla: ilk %70 eğitim, son %30 sınama. Sınamada da model her olayı görmeden önce tahmin eder, sonra öğrenir; taban çizgileri de aynı şekilde güncellenir. Ölçüler: sonraki uygulamada ilk 1 isabet, ilk 3 isabet, ortalama 1/sıra; düelloda doğruluk ve log kayıp; süre tahmininde log saniye ortalama mutlak hata.

Taban çizgileri (güçlü olanlar seçildi, saman adam değil): son kullanılan, sıklık, **saatli Markov** (önceki olay × 4 saatlik dilim, geri çekilmeli); düelloda kazanma oranı, Bradley–Terry, modları ayrı Bradley–Terry; sürede tür × saat ortancası.

Sahte veri `SahteHayat`: 20 uygulama, 9 rutin (sabah, iş, kaçış döngüsü, akşam vb.), gizli "yorgun gün" durumu (geç geceden sonra olasılığı artar; uyanış gecikir, kaçış döngüsü uzar, acele seçimlerde rahatlatıcı seçenekler öne çıkar), haftalar boyunca kayan düello tercihleri, günlerin %60'ında akşam 40 seçimlik bir tur. Hiçbir gerçek kişiden veri yoktur.

### Ölçülen sonuçlar (84 gün, `BirlesikModelTest`)

| Sahte kişi | Sonraki uygulama ilk 1: model / en iyi taban | İlk 3 | Düello log kayıp: model / en iyi taban | Süre hatası: model / taban |
|---|---|---|---|---|
| Yapılı, tohum 3 | **0,717** / 0,630 (saatli Markov) | 0,834 / 0,810 | 0,523 / 0,522 (Bradley–Terry) | 0,579 / 0,617 |
| Yapılı, tohum 11 | **0,692** / 0,584 | 0,805 / 0,786 | 0,537 / 0,527 (kazanma oranı) | 0,573 / 0,609 |
| Yapısız (zincir yok) | 0,175 / 0,175 | 0,337 / 0,323 | 0,517 / 0,515 | 0,548 / 0,572 |
| Rastgele seçen | 0,685 / 0,589 | 0,800 / 0,791 | doğruluk 0,507 (şans) | 0,567 / 0,591 |

Hedefler (K-26) ve testleri: yapılı kişide sonraki uygulamada ilk 1 isabet en iyi taban çizgisinden **en az 5 puan** yüksek; düelloda log kayıp en iyi taban çizgisinden en fazla 0,015 kötü; süre hatası tabandan düşük. Yapısız kişide model ±2–4 puan içinde kalmalı (uydurma üstünlük yok); rastgele seçen kişide düello doğruluğu %42–58 arasında kalmalı. Kayıt/yükleme sonrası tahminler birebir aynı olmalı.

### Dürüst sınırlar

- **Platformlarla nerede yarışır, nerede yarışamaz.** Meta ve TikTok milyonlarca kişiden birlikte öğrenir: senin hiç görmediğin bir videoyu sana benzeyenlerin davranışından tahmin edebilirler. Tek kişilik, internetsiz bir model bunu yapamaz ve Ayna bunu iddia etmez. Ayna'nın üstünlüğü başka yerde: hiçbir platformun tek başına görmediği verileri (telefonun tamamındaki geçişler, düello seçimleri, tepki süreleri, söylediklerin, galeri, yazı, ses) **tek modelde** birleştirir ve bunların hepsi telefonda kalır.
- **Düello seçiminde model şimdilik Bradley–Terry kadar iyi, daha iyi değil.** Sahte kişiye "yorgun günlerde acele seçimlerde şunları seçer" etkisi bilerek eklendi. Akışta bu durumun izi var (yorgun günlerde düellodan önceki kaçış payı %50, normal günlerde %22), ama günde tek turla bu etkinin öğrenilmesi 84–200 günde mümkün olmadı; gizli durumu tam bilen bir model bile log kayıpta yalnızca ~0,02 kazanıyor. Model bu yüzden düelloda Bradley–Terry'yi bozmayacak şekilde kuruldu (K-27). Veri biriktikçe derin kısım kendiliğinden devreye girer.
- **Rakamlar sahte kişilerden.** Gerçek kişide sayılar farklı olacaktır; uygulama aynı ölçümü telefonda canlı yapar ve "Kendini tahmin" ekranında gösterir (model ve saatli Markov yan yana).

---

## Fark etmediklerin

> **Yön (K-28):** "Bilinçaltını bile bilsin" hedefi ölçülebilir hale getirildi: Ayna'nın aradığı şey, **senin davranışında olup senin söylemediğin, büyük olasılıkla fark etmediğin düzenlerdir.** Gizli duygu, kişilik, tanı ya da hassas özellik iddiası değildir.

### Neyi arıyor

| Bulgu türü | Ne demek | Nasıl hesaplanıyor | Örnek cümle |
|---|---|---|---|
| Otomatik zincir | Bir şeyi yaptıktan sonra neredeyse her seferinde aynı şeyi yapıyorsun | Oturum içinde 1 ve 2 adımlık bağlam → sonraki uygulama. Destek ≥ 20 (2 adımda ≥ 15), Wilson %95 alt sınırı ≥ 0,55 (2 adımda ≥ 0,6). 2 adımlık zincir yalnızca 1 adımın açıklamadığı durumda (fark ≥ 20 puan) | "'Kısa video' açtıktan sonra neredeyse her seferinde 'sosyal' geliyor. (1658 kezden 1518)" |
| Saat alışkanlığı | Bir uygulama belli bir saate bağlanmış | Uygulamanın en yoğun 3 saatlik penceresi; pay ≥ %30 ve Wilson alt sınırı, telefonun o saatlerdeki genel payının ≥ 1,8 katı | "'Hava' çoğunlukla 07:00–10:00 arasında açılıyor (açılışlarının %40 kadarı)." |
| Söylediğin ve yaptığın | Söylediğin ilk 5 ile seçimlerin ayrışıyor | Beyan edilen ilk 5'in Bradley–Terry sırasındaki yeri; ilk 3'te söyleyip seçimlerde 12. sıradan aşağıda olanlar; seçimlerde ilk 3'te olup ilk 5'te hiç söylenmeyenler. En az 150 seçim | "Yemek konusunda 'Suşi' için 1. sıradaki favorim dedin; seçimlerinde 14. sırada." |
| Acele ve karar | Acele ettiğinde başka, düşündüğünde başka seçiyorsun | M1'in öğe başına hızlı–rahat farkı, karıştırma sınaması ve BH düzeltmesiyle. Örtük ölçümlerin (Greenwald ve ark. 1998) tek tek güvenilirliği düşüktür; bu yüzden yalnızca turlar boyunca tekrar eden düzen gösterilir ve bu açıkça yazılır | "'Pizza' seçeneğini acele ettiğinde daha çok, düşündüğünde daha az seçiyorsun." |
| Fark etmediğin değişim | Haftalar içinde yavaşça değişen kullanım | Son 14 gün ile önceki 14 günün uygulama payları; iki oran z sınaması, BH %5, fark ≥ 3 puan | "Son 14 günde 'podcast' kullanımın arttı (payı: önce %3, şimdi %13)." |
| Gece ve ertesi gün | Gece geç kullanımın ertesi güne izi | 01:00–04:00 arası kilit açılan geceler ile diğerleri; ertesi gün ilk açılış saati, hafta içi ve hafta sonu ayrı ortancalardan sapma olarak; gün türü içinde karıştırma sınaması (1999 kez), p ≤ 0,05 ve fark ≥ 15 dakika; her grupta en az 5 gece | "Gece 01:00'den sonra telefonu kullandığın günlerin ertesinde telefonu ilk açışın ortalama 30 dakika daha geç." |

Sonraki adımda birleşik modelden iki tür daha gelir: **otomatik pilot** (modelin ≥ %80 güvenle önceden bildiği ve tuttuğu davranışların payı, kalibrasyon koşuluyla) ve **beklenmedik anlar** (modelin güvenle yanıldığı durumlar). Galeri, yazı ve ses modülleri geldikçe kayma ve zincir bulguları bu kaynaklarda da aranır.

### Puanlama ve kalite ölçüsü

Her bulgu kanıt satırları ve güven düzeyiyle gelir. Altında üç düğme vardır: **Bilmiyordum ama doğru**, **Biliyordum**, **Yanlış**.

- Uygulamanın asıl kalite ölçüsü: puanlanan bulgular içinde **"bilmiyordum ama doğru" payı**. Ana ekranda ve `docs/DEGERLENDIRME.md`'de takip edilir.
- "Biliyordum" ve "Yanlış" denen bulgu bir daha gösterilmez. Puanlar bulgu türü başına Beta(1 + bilmiyordum ama doğru, 1 + diğerleri) ortalamasına çevrilir; sıralama = tür puanı × bulgunun güveni. Böylece sana yeni bir şey söyleyen bulgu türleri öne çıkar.
- Bulgu kimliği içerikten türetilir (SHA-256), yeniden hesaplamada puan kaybolmaz.

### Korumalar

Bulgular davranış tarifidir: ne zaman, ne kadar, neyin ardından. "Şunu hissediyorsun", "şöyle birisin", "şu hastalık" gibi cümleler kurulmaz. Her metin ve kanıt satırı `Korumalar.gecerMi`'den geçer; geçmeyen bulgu düşer. Kişilik etiketi, tanı, sağlık, din, siyaset, cinsel yönelim, etnik köken çıkarımı yoktur.

### Doğrulama (`BulgularTest`)

- Yapılı sahte kişide bulunan her zincir, ona ekilmiş bir rutinin ardışık iki adımıdır (uydurma zincir 0).
- Yapısız sahte kişide (3 tohum) zincir bulgusu 0.
- Sahte veriye son 14 günde eklenen kullanım artışı bulunur; eklenmemiş hâlinde o uygulama için kayma bulgusu yok.
- Geç gece → ertesi gün gecikmesi ekilmiş kişide bulunur (p ≈ 0,004), yapısız kişide bulunmaz.
- Tahmin kilidi: özet doğrulanır, başka tahminle tutmaz.

---

## Uygulama içi modüller

Bu altı modül platform dışa aktarımı gerektirmez. Veri uygulama içinde üretilir ve telefonda kalır.

### M1 Hızlı düello

**Amaç:** Hızlı (sezgisel) seçimlerle yavaş (düşünülmüş) seçimler arasındaki farkı göstermek; ilan ettiğin tercih ile anlık tercihini karşılaştırmak.

**Girdi:** İki seçenek (kelime ya da emoji ve kelime) ekranda yan yana; kullanıcı birine dokunur. Seçim ve tepki süresi (dokunma anı ile seçeneklerin ekrana çizildiği kare arasındaki fark, `Choreographer` kare zamanıyla) kaydedilir.

**İzinler:** Yok.

**Öğe seti:** Uygulamaya gömülü, bizim yazdığımız Türkçe kelime çiftleri. Görsel yerine sistemin emoji yazı tipi kullanılır (telefon çizer, lisans gerekmez). 12 alan (yemek, müzik, mekân, etkinlik, tatil, iş biçimi, sosyal ortam, hafta sonu, öğrenme biçimi, sanat, spor izleme, zaman kullanımı), alan başına 30 öğe. Hassas kategori öğesi yok. Görsel set (CC0) V1 sonrası ayrıca değerlendirilir; lisansı kayıt altına alınmadan eklenmez.

**Akış:** Bir tur 40 düello, yaklaşık 2 dakika; istenirse arka arkaya birkaç tur. Tur tek alandadır ve hedefe (300 düello) ulaşmamış alanlardan verisi en çok olan seçilir; böylece ilk alanın bulgusu dört turda çıkar (K-23). Turun yarısı "hızlı" (seçenekler 0,8 saniye sonra kaybolur, bilerek düşünme payı bırakılmaz), yarısı "rahat" (süre sınırı yok). Hangi düellonun hangi modda olacağı rastgele ama dengeli atanır. Aynı çift farklı günlerde iki modda da sorulur.

**Algoritma:**

1. **Güç tahmini (Bradley–Terry):** Her öğe *i* için gizli bir değer *θᵢ*. P(i, j'ye tercih edilir) = σ(θᵢ − θⱼ). Hızlı ve rahat seçimler için ayrı θ (θʰ, θʳ) tahmin edilir. Tahmin: L2 düzenlemeli en büyük olabilirlik, MM algoritması (Hunter 2004) ya da Newton adımı; öğe sayısı küçük olduğu için telefonda milisaniyeler sürer.
2. **Hızlı–rahat farkı:** Alan başına sıra korelasyonu (Spearman ρ) θʰ ile θʳ arasında. Tek öğe düzeyinde fark: Δᵢ = θʰᵢ − θʳᵢ, güven aralığı bootstrap (düelloları yeniden örnekleyerek, 1000 tekrar).
3. **Beyan karşılaştırması:** Haftada bir, alan başına "en sevdiğin 5" sıralaması istenir. Beyan sırası ile θʳ ve θʰ sıraları karşılaştırılır.
4. **Tepki süresi:** Log-normal modellenir; çok hızlı (< 200 ms, istemsiz) ve çok yavaş (> 8 s, dikkat dağınıklığı) yanıtlar ayıklanır. Kararsızlık göstergesi: |θᵢ − θⱼ| küçükken süre uzun mu (beklenen), büyükken de uzun mu (beklenmeyen)?
5. **Tutarlılık:** Geçişsizlik sayımı (A>B, B>C, C>A üçlüleri) toplam üçlülere oranla.

**Çıktı:** "Hızlı seçimlerinde 'ev yemeği' ilk 3'te, rahat seçimlerinde 9. sırada" gibi kartlar; alan başına hızlı–rahat korelasyonu.

**En az veri (K-21):** Bir alanda en az 150 geçerli düello ve her öğe en az 8 kez; altında sıralama "ön izleme" diye gösterilir. 300 düelloda sıralama güvenilir kabul edilir. Öğe öğe hızlı–rahat farkı 600 düellodan önce aranmaz.

**Hızlı–rahat farkının testi:** Her öğe için ölçeklenmiş fark |θʰᵢ − θʳᵢ| / √(4/nʰᵢ + 4/nʳᵢ); genel istatistik bunların en büyüğü. Mod etiketleri karıştırılarak (199 kez) p-değeri bulunur. Öğe düzeyindeki bootstrap aralıkları yalnızca genel test p < 0,05 iken yorumlanır; böylece 30 öğe arasında tesadüfen sıfırı dışlayan aralıklar "fark" diye gösterilmez. Kareler toplamı istatistiği denendi, daha zayıf çıktı.

**Doğrulama:** Bilinen θ değerleriyle sahte kullanıcı simülasyonu (`SahteDuelloKullanicisi`, `DuelloTest`). Ölçülen: 300 düelloda iki mod birlikte Spearman ortalama 0,91 (en düşük 0,87), yalnız rahat mod 0,85 (en düşük 0,78); hedef (0,85) tutuyor. Hızlı–rahat farkı (30 öğeden 3'ünde +2 logit, 600 düello): 10 denemede 2–3 bulundu, yanlış alarm 10'da 0–1. **Güç hedefi (%90) tutmuyor**; bu yüzden fark kartları temkinli dille ve yalnızca 600 düellodan sonra çıkar (K-21).

**Nasıl yanlış olabilir:** Yorgunluk, ekranın sol/sağ yanlılığı (seçenek yerleri rastgele, sol seçme oranı ayrıca ölçülür ve %60'ı aşarsa uyarı), alışkanlıkla hep aynı tarafa basma.

### M2 Telefon ritmi

> **Uygulanan (V2):** Uygulama her açıldığında `AkisAktarimi` son okumadan bu yana `ACTIVITY_RESUMED` (uygulama açılışı; ana ekran ve sistem arayüzü hariç, art arda aynı uygulama tek sayılır), `KEYGUARD_HIDDEN` (kilit açma) ve `SCREEN_NON_INTERACTIVE` (ekran kapanma) olaylarını ortak akışa yazar; ilk okumada son 10 gün. WorkManager yerine açılışta okuma seçildi (K-33). Döngü bulma PrefixSpan yerine "otomatik zincir" bulgusuyla yapılır (1 ve 2 adımlık bağlam, Wilson alt sınırı); saat alışkanlığı, kayma ve gece–ertesi gün bulguları [Fark etmediklerin](#fark-etmediklerin) bölümünde. Uygulama adları paket adından telefonda çevrilir (`<queries>` ile yalnızca başlatıcıdaki uygulamalar).


**Amaç:** Telefonu nasıl kullandığını, uygulamalar arası döngüleri ve gün içi ritmi görmek.

**Girdi:** Android `UsageStatsManager.queryEvents`: `ACTIVITY_RESUMED`, `ACTIVITY_PAUSED`, `KEYGUARD_HIDDEN` (kilit açma), `SCREEN_INTERACTIVE` / `SCREEN_NON_INTERACTIVE`. Android geçmişi kısa tutar (V0'da S25+ üzerinde ölçülecek), bu yüzden Ayna kurulduktan sonra günde bir kez `WorkManager` ile kendi şifreli kaydını tutar. WorkManager ağ gerektirmez.

**İzinler:** `PACKAGE_USAGE_STATS` (kullanıcı Ayarlar'dan açar).

**Algoritma:**

1. **Oturumlar:** Ekran açılıştan kapanışa bir "telefon oturumu"; içinde uygulama ziyaretleri dizisi. Aynı uygulamaya 30 saniyeden kısa dönüşler birleştirilir.
2. **Gün içi ritim:** 7 × 24 ısı haritası (dakika); gece payı (00:00–04:00); değişim noktası (`DegisimNoktasi` + karıştırma testi, sonra birden çok değişim için PELT).
3. **Döngü bulma, sıralı örüntü madenciliği:** Uygulama dizilerinde sık alt diziler PrefixSpan (Pei ve ark. 2001) ile bulunur; destek eşiği oturumların %5'i, en çok 5 adım. Ek olarak **geri dönüş döngüsü**: uygulama kapatıldıktan sonra 3 dakika içinde aynı uygulamaya dönülme oranı.
4. **Geçiş grafiği:** Uygulamadan uygulamaya birinci dereceden Markov geçiş olasılıkları; en yüksek olasılıklı kapalı yollar (A→B→A) "döngü" adayıdır. Rastgele beklenene göre fazlalık: gözlenen / (aynı uygulama frekanslarıyla karıştırılmış dizilerde beklenen).
5. **Kilit açma ritmi:** Saat başına kilit açma, açtıktan sonraki ilk uygulama dağılımı.

**Çıktı:** "Kilidi açtıktan sonra 3 kez de Instagram → WhatsApp → Instagram döngüsüne giriyorsun; bu döngü oturumlarının %14'ünde var." Uygulama adları yalnızca cihazda, paylaşımda kategoriye çevrilir.

**En az veri:** 14 gün kayıt, en az 300 telefon oturumu.

**Doğrulama:** Bilinen döngüler eklenmiş sahte kullanım günlükleri; döngü bulma ≥ %90, karıştırılmış dizilerde sahte döngü ≤ %5.

**Nasıl yanlış olabilir:** Android'in olayları eksik kaydetmesi (bazı Samsung sürümleri), arka planda çalan uygulamalar, ekran açıkken telefonun başkası tarafından kullanılması.

### M3 Kendini tahmin oyunu

**Amaç:** Hangi seçimlerinin otomatik pilotta, hangilerinin gerçek karar olduğunu ayırmak.

**Girdi:** M1 düelloları (ve sonra M2'den "bir sonraki uygulama"). Uygulama, kullanıcı seçmeden **önce** tahminini kilitler.

**İzinler:** Yok.

**Tahmin kilidi:** Tahmin, rastgele bir tuz ile birlikte SHA-256 özetine çevrilir ve seçimden önce ekranda özetin ilk 6 karakteri gösterilir. Seçimden sonra tahmin ve tuz açılır; kullanıcı özeti kendisi doğrulayabilir. Böylece uygulamanın sonradan "ben zaten bilmiştim" demesi imkânsızdır.

**Algoritma:**

1. **Tahmin modeli:** Birleşik model (K-25). Düelloda geniş kısım Bradley–Terry, derin kısım o anki bağlam; sonraki uygulamada GRU + iki kule. Her olaydan sonra çevrimiçi güncellenir. Ekranda modelin canlı isabeti, aynı anda güncellenen saatli Markov ile yan yana gösterilir. (İlk plandaki FTRL lojistik regresyon yerine geçti.)
2. **Otomatik pilot ölçüsü:** Modelin güvenle (p ≥ 0,8) doğru tahmin ettiği seçimlerin oranı. Kalibrasyon eğrisi (güvenilirlik diyagramı) ve Brier skoru tutulur; model kalibre değilse (beklenen kalibrasyon hatası > 0,1) kart gösterilmez.
3. **Gerçek karar:** Modelin güvenle yanıldığı seçimler (p ≥ 0,8 ama tersi seçildi). Bunlar alan ve bağlama göre gruplanır.

**Çıktı:** "Yemek düellolarında seçimlerinin %81'ini önceden bildim; tatil düellolarında yalnızca %54. Tatilde gerçekten karar veriyorsun."

**En az veri:** 300 kilitli tahmin, alan başına 60.

**Doğrulama:** Sahte kullanıcıda bilinen "otomatik" alanlar; doğru alanı bulma ≥ %90. Rastgele seçim yapan sahte kullanıcıda tahmin başarısı şans düzeyinde kalmalı (%50 ± güven aralığı), aksi hata sayılır.

**Nasıl yanlış olabilir:** Kullanıcının oyunu yenmek için bilerek ters seçmesi (bu ayrıca ölçülür: tahmin açıklandıktan sonraki seçimlerde ters gitme oranı).

### M4 Galeri hafızası

> **Uygulanan (V2, K-34):** Görüntü modeli MobileNet v1 1.0 224, 8 bit (TensorFlow, Apache-2.0), TensorFlow Lite ile telefonda çalışır; model CI'da TensorFlow'un resmi adresinden indirilip APK'nın içine konur, uygulama internete çıkmaz. Fotoğrafın 224 × 224 önizlemesi bellekte modele verilir; en olası ImageNet etiketi (olasılık ≥ 0,2) sabit bir sözlükle 8 kaba konuya çevrilir: Hayvanlar, Yemek ve içecek, Doğa ve manzara, Taşıtlar, Ekran görüntüsü ve yazı, Mekân ve eşya, Giyim ve aksesuar, Diğer. ImageNet'te kişi sınıfı yoktur; yüz ve kişi tanıma, konum okuma yoktur. Son 120 günden en çok 3000 fotoğraf; incelenen fotoğrafın yalnızca MediaStore kimliği, çekim zamanı ve konusu kaydedilir. Bulgu: son 60 gün ile önceki 60 gün arasında konu payı farkı (iki oran z, BH %5, en az 15 puan, her dönemde en az 40 çekim). SigLIP ve HDBSCAN planı ileri sürüme kaldı: APK boyutu ve lisans doğrulaması.


**Amaç:** Kendi fotoğraflarının yıllar içinde hangi konularda yoğunlaştığını ve nasıl kaydığını görmek.

**Girdi:** Kullanıcının seçtiği albümler (Android fotoğraf seçicisi ya da `READ_MEDIA_IMAGES` ile yalnızca izin verilen öğeler) ve EXIF tarihi. Konum bilgisi kullanılmaz.

**İzinler:** `READ_MEDIA_IMAGES` ya da Android 14 kısmi erişim (`READ_MEDIA_VISUAL_USER_SELECTED`).

**Algoritma:**

1. **Gömme:** Her fotoğraf 224 × 224'e küçültülüp cihaz içi görüntü gömme modelinden geçer (Modeller bölümü). Vektör saklanır, fotoğraf kopyalanmaz.
2. **Yüz tanıma yok:** Yüz algılama, yüz eşleştirme ve kişi kümelemesi yapılmaz. Konu adlandırmada "insan, kişi, yüz" gibi etiketler tek bir "insanlar" konusunda toplanır; kim olduğu sorulmaz.
3. **Konu adlandırma:** Sıfır atışlı sınıflandırma; bizim yazdığımız yaklaşık 150 Türkçe konu adı (hassas kategori yok) metin kulesinden geçirilip vektörler APK'ya önceden hesaplanmış olarak gömülür. Kosinüs benzerliği en yüksek konu, eşik altıysa "diğer".
4. **Kümeleme:** HDBSCAN (en az küme boyutu 15) ile konu sözlüğünde olmayan kendi temalarını bulma; kümeye en yakın 5 fotoğraf yalnızca cihazda örnek gösterilir.
5. **Kayma:** Yıl ya da çeyrek başına konu dağılımı; ardışık dönemler arasında Jensen–Shannon uzaklığı; yükselen ve sönen konular (oran farkı + bootstrap güven aralığı).

**Çıktı:** "2022'de fotoğraflarının %31'i doğa, 2025'te %9. Aynı dönemde 'sahne ve konser' %4'ten %22'ye çıktı."

**En az veri:** 500 fotoğraf, en az 2 dönem ve dönem başına 100 fotoğraf.

**Doğrulama:** Etiketli, açık lisanslı sahte fotoğraf seti (CI'da yalnızca gömme vektörleriyle) üzerinde konu doğruluğu ≥ %80; dönemler arası sahte kayma bulma ≥ %90.

**Nasıl yanlış olabilir:** Ekran görüntüleri ve indirilen görseller (dosya adı ve EXIF kamerasız görseller ayrı tutulur, varsayılan olarak dışarıda), aynı anın onlarca karesi (algısal özetle kopyalar tek sayılır).

**KareSeç ile ilişki:** KareSeç'teki cihaz içi görüntü analizi fikirleri yeniden kullanılabilir; kod taşınırsa lisansı ve kaynağı KARARLAR'a yazılır.

### M5 Bir dakikalık serbest yazı

> **Uygulanan (V2, K-32):** Süre ilk harfle başlar, 60 saniyede ya da "Bitir"le biter. Metin yalnızca bellekte işlenir ve hemen silinir. Ölçülen: kelime sayısı, dakikadaki karakter (yazma hızı), 13 konuluk sabit Türkçe kök sözlüğünden geçen konular (İş, Okul ve ders, Arkadaşlar, Aile, Spor, Müzik, Yemek, Seyahat, Film ve dizi, Teknoloji, Ev, Doğa, Alışveriş; hassas kategori yok, o konulardaki kelimeler hiçbir konuya sayılmaz). YAKE'den esinlenen "öne çıkan kelimeler" yalnızca sonuç ekranında gösterilir, kaydedilmez. Akışa her konu için bir YAZI olayı yazılır; sayı = yazma hızının kişisel sağlam z değeri (5 yazıdan sonra). Bulgular: konu kayması (son 14 gün / önceki 14 gün, her dönemde en az 7 yazı) ve geç gece–ertesi gün yazma hızı. Cümle gömmesi modeli bu sürümde yok; konu sözlüğü daha az yakalar ama metin ve model telefonda kalır.


**Amaç:** Her gün bir dakika aklından geçeni yazdığında, zamanla tekrar eden temaları, hiç yazmadığın konuları ve yazma temposunu görmek.

**Girdi:** Günlük 60 saniyelik yazma ekranı. Metin ve tuş olayları (karakter ekleme ve silme zamanları; tuşun kendisi değil). Klavye önerileri kapatılmaz, ama yapıştırma algılanır ve o gün işaretlenir.

**İzinler:** Yok.

**Saklama:** Metin şifreli veritabanında durur, çünkü temaları yeniden hesaplamak için gerekir; kullanıcı isterse "metni sakla" kapatılır ve yalnızca vektör ile sayılar kalır.

**Algoritma:**

1. **Tempo:** Dakikadaki karakter, duraklama dağılımı (2 saniyeden uzun aralıklar), silme oranı (silinen / yazılan karakter), ilk karaktere kadar geçen süre.
2. **Tema vektörü:** Cümle gömmesi (Modeller bölümü: multilingual-e5-small, kırpılmış sözlük). Günlük metin bir vektör.
3. **Tekrar eden temalar:** Günlük vektörlerin HDBSCAN kümeleri; kümenin adı, kümedeki metinlerden **bizim** anahtar kelime çıkarıcımızla (YAKE benzeri istatistiksel yöntem, Campos ve ark. 2020; Türkçe durak kelime listesi bizim) bulunan 3 kelime.
4. **Kaçınılan konular:** Kullanıcının haftalık "aklımı meşgul eden konular" listesindeki (kendi beyanı) konuların serbest yazıda ne sıklıkla geçtiği. Beyan edilmiş ama hiç yazılmamış konu = "yazmadığın konu". Uygulama kendisi konu uydurmaz.
5. **Neden üretken dil modeli yok:** Telefonda çalışan küçük dil modelleri bile yüzlerce MB'tır ve uydurma riski taşır (K-16). Temalar gömme ve istatistikle bulunur; özet cümle şablonla kurulur.

**Çıktı:** "Son 30 günün 11'inde 'prova, nota, bas' teması var." "Yazmaya başlamadan önce ortalama 9 saniye bekliyorsun; pazartesileri 21 saniye."

**Korumalar:** Konu adları `Korumalar` süzgecinden geçer; hassas kelime içeren küme "kişisel" diye adlandırılır ve içeriği özetlenmez. Ruh hali ya da sağlık yorumu yapılmaz.

**En az veri:** 14 yazı; tema kartı için kümede en az 5 yazı.

**Doğrulama:** Bilinen temalar eklenmiş sahte günlük metinler (bizim yazdığımız şablonlarla üretilir); tema bulma ≥ %80; anahtar kelime doğruluğu elle etiketli 100 sahte metinde ≥ %70.

**Nasıl yanlış olabilir:** Kısa metinlerde gömme gürültülüdür; yapıştırılan metin; aynı günün tekrar yazılması.

### M6 Ses enerjisi

> **Uygulanan (V2):** 20 saniye, 16 kHz tek kanal, ses yalnızca bellekte; analizden sonra dizi sıfırlanıp atılır, diske yazılmaz (emülatör testi uygulama klasöründe ses dosyası olmadığını denetler). Ölçülen: konuşulan çerçevelerin ortanca enerjisi (dBFS), YIN ile ses perdesi (sentetik seste hata < 0,1 Hz), şiddet tepelerinden konuşma hızı (saniyede hece, yaklaşık), 200 ms ve üstü duraklamaların payı. Konuşma 3 saniyeden kısaysa ölçüm sayılmaz. Akışa SES olayı yazılır; sayı = enerjinin kişisel sağlam z değeri (son 30 ölçüm, en az 5). Bulgu: geç gecelerin ertesinde enerji farkı (karıştırma sınaması); telefon ritminin aynı yöndeki gece bulgusuyla bağımsız destek olarak birleşir. Sağlık, duygu, kimlik çıkarımı yok; perde yalnızca sayı olarak gösterilir, yorumlanmaz.


**Amaç:** Günlük 20 saniyelik ses kaydından yalnızca **enerji, tempo ve ses perdesi** ölçüp M2 telefon ritmiyle yan yana koymak: yorucu günleri görmek.

**Girdi:** 20 saniye mikrofon kaydı, 16 kHz mono PCM. Kullanıcıya her gün aynı nötr metin okutulur (örnek: hava durumu benzeri bir paragraf) ya da serbest konuşma seçilir; karşılaştırılabilirlik için varsayılan sabit metindir.

**İzinler:** `RECORD_AUDIO` (yalnızca kayıt sırasında, ön planda).

**Saklama:** Ses bellekte işlenir ve hemen silinir; diske hiç yazılmaz. Yazıya dökülmez, konuşma tanıma yoktur. Yalnızca 12 sayı saklanır.

**Algoritma (hepsi bizim kodumuz, model yok):**

1. **Enerji:** 25 ms pencere, 10 ms adım; RMS enerji (dBFS), medyan ve 90. yüzdelik.
2. **Ses perdesi (F0):** YIN algoritması (de Cheveigné ve Kawahara 2002), 60–400 Hz; sesli karelerde medyan F0 ve yarı-ton cinsinden yayılım.
3. **Tempo:** Sesli bölümlerde enerji zarfının tepe sayısı ile hece çekirdeği tahmini (de Jong ve Wempe 2009 yöntemi); saniyede hece.
4. **Duraklama oranı:** Enerji eşiğinin (gürültü tabanı + 10 dB) altında kalan sürenin payı.
5. **Kayıt kalitesi:** Kırpılma oranı, gürültü tabanı. Kalite düşükse ölçüm "geçersiz" sayılır.
6. **Kişisel taban çizgisi:** İlk 10 geçerli günün medyanı ve MAD'i; sonraki günler sağlam z-skor (medyan / MAD) olarak gösterilir.

**M2 ile yan yana:** Günlük enerji z-skoru ile aynı günün telefon ritmi (gece payı, kilit açma sayısı, ekran süresi) arasında Spearman korelasyonu ve gecikmeli korelasyon (önceki gecenin kullanımı → bugünün enerjisi).

**Çıktı:** "Gece 01:00'den sonra telefon kullandığın günlerin ertesinde konuşma temposun kendi ortalamanın altında (14 günün 10'unda)." Yalnızca enerji ve tempo dili; yorgunluk ötesinde sağlık iddiası yok.

**Korumalar:** "Depresyon, hastalık, stres bozukluğu" gibi her türlü tanı dili yasak; kartlar `Korumalar`dan geçer. Ses kimliği, duygu tanıma, yaş veya cinsiyet tahmini yapılmaz.

**En az veri:** Taban çizgisi için 10 geçerli gün; korelasyon kartı için 21 gün.

**Doğrulama:** Bilinen F0, tempo ve enerjiyle sentezlenmiş sesler (CI'da üretilir): F0 hatası ≤ 3 Hz, tempo hatası ≤ %10. Karıştırılmış günlerle korelasyon testi sahte bulgu ≤ %5.

**Nasıl yanlış olabilir:** Ortam gürültüsü, telefonun ağıza uzaklığı (kayıt öncesi 2 saniye seviye ölçümü yapılır), soğuk algınlığı gibi geçici durumlar (bunu uygulama yorumlamaz; kullanıcı günü "sayma" diye işaretleyebilir).

---

## Dışa aktarım modülleri (rafta, K-22)

Bu bölüm yalnızca kayıt için duruyor; uygulamada kullanılmaz.

Kaynak: kişinin platformdan kendi indirdiği resmi dışa aktarım (Instagram, TikTok, sonra WhatsApp, YouTube, Spotify, Facebook). Ortak olay biçimine çevrilir: `Olay(zaman, kaynak, tür, hedef, metin?, süre?)`. Ayrıştırıcılar şema sürümü tutar, bilinmeyen alanı atlar ve kapsam raporu verir (V0'daki `ZipEnvanteri` bunun ilk adımıdır).

### D1 Ritim ve döngüler

Görülen gönderi, izlenen video, beğeni, yorum, arama ve mesaj zamanlarından M2 ile aynı yöntemler: 5 dakikalık boşlukla oturum (`Oturumlar.bol`), saat × gün ısı haritası, gece payı, geri dönüş oranı, değişim noktası + karıştırma testi. V0'da sahte veride gece payının 12. haftada iki katına çıkışı birebir bulundu (`SahteUreteciTest`).

**Çapraz kontrol:** Aynı dönem için M2 kaydı varsa Instagram oturumlarının telefon kaydındaki Instagram ön plan süreleriyle örtüşmesi ölçülür (örtüşme < %60 ise dışa aktarım zamanları güvenilmez sayılır).

### D2 Hesap gömmesi ve ilgi kümeleri

Instagram dışa aktarımı görülen gönderi için yalnızca hesap adı ve zaman verir. İçerik olmadan ilgi çıkarmak için **hesap gömmesi** kullanılır:

1. Her oturum bir "cümle", içindeki hesap adları "kelime" sayılır.
2. Skip-gram negatif örneklemeli word2vec (Mikolov ve ark. 2013) ile hesap vektörleri eğitilir; öneri sistemlerindeki karşılığı item2vec'tir (Barkan ve Koenigstein 2016). Boyut 32, pencere 5, en az 5 görülme. Eğitim telefonda, saf Kotlin, birkaç bin hesap için saniyeler.
3. HDBSCAN ile hesap kümeleri = ilgi grupları.
4. Küme adı: aynı oturumlarda geçen **kendi aramaların** ve kendi yorum metinlerin cümle gömmesine en yakın Türkçe konu sözlüğü girdisi. Ad bulunamazsa küme "Grup 3" diye kalır ve en çok görülen 3 hesap örnek gösterilir.
5. Kayma: aylık küme payları, Jensen–Shannon uzaklığı.

Bu yaklaşım platformların iki kuleli modellerinin (Covington ve ark. 2016; Yi ve ark. 2019) "içerik kulesi" yerine birlikte görülme yapısını kullanır; başkasının verisi gerekmez.

### D3 Etkileşim ağırlıkları

Platformlar her içerik için tıklama, beğeni, kaydetme, yorum olasılıklarını ağırlıklı toplar (Meta Engineering 2023'te Explore için açıklanan "beklenen değer" formülü). Ayna aynı fikri **sana uygular**: her hesap ve küme için kendi davranışından bir ilgi skoru.

- Örtük geri bildirim güven ağırlığı (Hu, Koren ve Volinsky 2008): c = 1 + α · log(1 + sayı/ε).
- Sinyal ağırlıkları: görme 1, izleme 2, beğeni 4, kaydetme 8, yorum 8, arama 6, paylaşım 10. Bu başlangıç değerleri bizimdir; M3 ve D4 sonuçlarıyla (kullanıcının "doğru / yanlış" geri bildirimi) yerel olarak ayarlanır ve ayarlama KARARLAR'a yazılır.
- Zaman sönümü: yarı ömür 30 gün.

**Çıktı:** "Platformun sana en çok gösterdiği 10 hesaptan yalnızca 3'ü senin etkileşim skorunda ilk 10'da."

### D4 Söylediğin ve yaptığın

İki dağılım: beyan (beğeni, kaydetme, M1 rahat seçimleri, haftalık beyan) ve davranış (görme, izleme, M1 hızlı seçimleri). Küme başına pay farkı, KL ıraksaması, Spearman sıra korelasyonu; bootstrap güven aralıkları.

### D5 Sosyal çevre

Yalnızca sayım ve zaman: kişi başına mesaj, kim başlatıyor (6 saatten uzun sessizlikten sonraki ilk mesaj), medyan cevap süresi, aylık çevre değişimi (Jaccard). Karşı tarafın mesaj metni okunmaz, gömmeye ve tona girmez (`Olay` bunu reddeder). Kişi adları yalnızca cihazda; paylaşımda takma ad.

### D6 Yazı tonu

Yalnızca kendi yazdığın metinler (yorum, gönderdiğin mesaj, kendi gönderi açıklaman, M5): uzunluk, emoji oranı, kelime çeşitliliği (MTLD), olumlu ve olumsuz kelime oranı. Önce Türkçe duygu sözlüğü (lisansı uygun bulunursa) ya da bizim derlediğimiz sözlük; izinli lisanslı model bulunursa sonra model (K-06). Kart her zaman "dil ölçümü" diye adlandırılır, ruh hali tanısı değildir.

### D7 Platformun etiketleri (yan karşılaştırma)

Reklam ilgileri, önerilen konular ve reklamveren listesi **doğrudan gösterilmez**; yalnızca kendi analizimizin yanında "platform da bunu söylüyor / söylemiyor" karşılaştırması olarak görünür (K-11). Platformun hassas bir etiketi varsa yalnızca dışa aktarımda yazıldığı gibi, "platformun etiketi, bizim çıkarımımız değil" ibaresiyle ve varsayılan olarak kapalı bölümde gösterilir.

---

## Çapraz doğrulama katmanı

> **Uygulanan (V2, K-31, `CaprazDogrulama`):** Her bulgu bir boyut (örnek `gece`, `saat:<uygulama>`, `konu:foto:doga`), yön ve ham kaynak (kullanım, düello, beyan, galeri, yazı, ses) taşır. (1) **Kararlılık:** telefon kullanımından gelen bulgular verinin tek ve çift haftalarında ayrı ayrı yeniden hesaplanır; iki yarıda çıkarsa Güçlü, birinde Olası, hiçbirinde çıkmazsa gösterilmez. (2) **Bağımsız destek:** aynı boyutta, aynı yönde, ortak ham kaynağı olmayan başka bir bulgu varsa Güçlü (örnek: geç gecelerin ertesinde telefonu geç açma + sesin enerjisinin düşük olması). (3) **Çelişki:** aynı boyutta ters yönlü bulgular gösterilmez. Yarılara bölünemeyen bulgular (kayma, düello) kendi sınamalarıyla gelir: güven ≥ 0,9 ise Güçlü, değilse Olası. Fisher birleştirmesi ve 50 rastgele boyut testi sonraki adım; şimdilik yapısız sahte kişilerde (8 tohum) zincir, gece ve kayma türünden Güçlü bulgu en çok 1.


Tek bir modülün bulgusu kartı **açmaz**; kart, modüller birbirini desteklediğinde ya da en azından çelişmediğinde gösterilir. Bu katman her modülden bağımsız çalışır ve `docs/DEGERLENDIRME.md`'deki sahte bulgu hedefini (≤ %5) tutturmanın ana aracıdır.

### Bulgu iddiaları

Her modül bulgusunu ortak bir **iddia** biçimine çevirir:

`İddia(boyut, yön, büyüklük, dönem, güven, kanıt_sayısı, modül)`

Boyutlar ortak bir sözlükten gelir: `gece_kullanimi`, `ilgi:<küme>`, `tempo`, `enerji`, `otomatik_secim:<alan>`, `dongu:<uygulama_grubu>`, `sosyal_yogunluk` vb. Yön: artış / azalış / yüksek / düşük / fark.

### Tutarlılık kuralları

| Kural | Açıklama |
|---|---|
| K1 Bağımsız destek | "Güçlü" kart için aynı boyutta en az **iki bağımsız kaynak** aynı yönü göstermeli (örnek: M2 gece ekran süresi artışı ve M1'de gece turlarında tepki süresinin uzaması). Tek kaynak en fazla "Orta" olur. |
| K2 Çelişki | Aynı boyut ve dönemde iki kaynak ters yönde ve ikisi de en az "Orta" ise kart gösterilmez; "verilerin çelişiyor" notu ve iki kanıt "daha fazla veri" listesine yazılır. |
| K3 Zaman örtüşmesi | Kaynaklar aynı dönemi en az %50 örtüşmeyle kapsamalı. Kapsamıyorsa birbirini destekleyemez. |
| K4 Bağımsızlık | Aynı ham veriden türeyen iki iddia (örnek: M1 hızlı–rahat farkı ve M3 tahmin başarısı, ikisi de aynı düello kayıtlarından) bağımsız sayılmaz. Her iddia hangi ham tablolardan beslendiğini taşır; ortak tablo varsa tek kaynak sayılır. |
| K5 En az veri | Her modülün bu belgedeki en az veri eşiği aşılmadan iddia üretilmez. |
| K6 Çoklu karşılaştırma | Bir analiz turunda test edilen bütün iddialar için Benjamini–Hochberg düzeltmesi (yanlış keşif oranı %10). Çok sayıda boyut tarandığı için tek tek p < 0,05 yeterli değildir. |
| K7 Kararlılık | İddia, verinin tek ve çift haftalarında ayrı ayrı hesaplandığında aynı yönde olmalı. |
| K8 Korumalar | Kart metni `Korumalar.gecerMi` ile taranır; geçmezse kart düşer ve bu bir hata olarak kaydedilir (koruma testi hedefi 0). |

### Güven birleştirme

İddiaların p-değerleri bağımsız kaynaklar için Fisher yöntemiyle birleştirilir; ardından K6 düzeltmesi uygulanır. Etki büyüklükleri ortak ölçeğe (standart sapma birimi ya da oran farkı) çevrilir; kartta en küçük destekleyen etki gösterilir (iyimser değil, temkinli olan).

### Kullanıcı geri bildirimi

Her kartta "bilmiyordum ama doğru / biliyordum / yanlış" düğmeleri (K-28; ayrıntı [Fark etmediklerin](#fark-etmediklerin)). "Yanlış" işaretlenen boyutlarda eşik bir düzey yükselir (Orta → Güçlü gerekir). Bu ayar cihazda kalır.

### Test

Çapraz katmanın kendi sahte senaryoları vardır: (a) iki kaynak aynı örüntüyü taşıyor → Güçlü kart; (b) yalnızca bir kaynak → en çok Orta; (c) iki kaynak çelişiyor → kart yok; (d) 50 boyut tamamen rastgele → Güçlü kart sayısı ≤ %5.

---

## Modeller ve boyut bütçesi

APK telefona doğrudan kurulur; internet olmadığı için model sonradan indirilemez. Hedef: toplam APK ≤ 200 MB.

| Modül | Model | Lisans | Boyut (hedef) | Yedek seçenek |
|---|---|---|---|---|
| M1, M2, M3, M6, D1, D3, D5 | Hazır model yok; birleşik model telefonda sıfırdan eğitilir (bizim kodumuz) | — | 0 (kayıt birkaç yüz KB) | — |
| M4 | Görüntü gömme: SigLIP küçük (görüntü + metin kulesi), 8 bit | Apache-2.0 (V4 başında model kartından doğrulanır) | ≤ 100 MB | MobileNetV3 özellik çıkarıcı (Apache-2.0, ~5 MB) + yalnızca kümeleme; konu adları kullanıcıya örnek fotoğraflarla sorulur |
| M5, D2 adlandırma, D6 | multilingual-e5-small, 8 bit, Türkçe ve İngilizce dışındaki sözlük girdileri kırpılmış | MIT | ≤ 40 MB (kırpılmamış hâli ~120 MB) | Sözlük kırpma başarısızsa paraphrase-multilingual-MiniLM (Apache-2.0) ya da yalnızca istatistiksel anahtar kelime |
| D2 hesap gömmesi | Bizim word2vec'imiz, cihazda eğitilir | — | 0 | — |

Çalıştırma: ONNX Runtime Android (MIT). Lisansı repoya uymayan (ticari kullanımı ya da türev yayını yasaklayan, lisansı belirsiz) model kullanılmaz; seçilen ve reddedilen her model nedeniyle KARARLAR'a yazılır.

---

## Yararlanılan yayımlanmış sistemler

Bunlardan tasarım fikri alınır; kod kopyalanmaz. Açık lisanslı kod incelenirse lisansı burada belirtilir.

| Kaynak | Ne aldık |
|---|---|
| X (Twitter), "the-algorithm" deposu, 2023'te Apache-2.0 ile açıldı | Aday üretme + sıralama ayrımı, SimClusters'taki topluluk temelli ilgi temsili fikri |
| TwHIN, El-Kishky ve ark., KDD 2022 | Heterojen etkileşim grafından gömme; D2'de hesap–oturum yapısı |
| Meta DLRM, Naumov ve ark. 2019 (MIT lisanslı açık kod) | Seyrek özellik gömmeleri + etkileşim; D3'te sinyal ağırlıklandırma fikri |
| Meta Engineering, "Scaling the Instagram Explore recommendations system", 2023 | Çok görevli olasılıkların ağırlıklı toplamı; D3 |
| ByteDance Monolith, Liu ve ark. 2022 | Çevrimiçi güncellenen, büyüyebilen gömme tablosu; birleşik modelin öğrenme döngüsü |
| Cho ve ark. 2014 (GRU); Hidasi ve ark., ICLR 2016 (GRU4Rec) | Birleşik modelin sıra kısmı |
| Pi ve ark., KDD 2019 (MIMN); Pi ve ark., CIKM 2020 (SIM) | Uzun dönem davranış belleğinin kısa dönemden ayrı tutulması |
| Cheng ve ark., 2016 (Wide & Deep); Rendle, ICDM 2010 (FM) | Düello başlığı: Bradley–Terry geniş kısım, bağlam × öğe derin kısım |
| Caruana, 1997 (çok görevli öğrenme) | Tek temsilden dört tahmin |
| Greenwald, McGhee, Schwartz, 1998 (IAT) ve sonraki güvenilirlik eleştirileri | Acele seçimlerin örtük tercih olarak okunması ve sınırları |
| Wilson, 1927 | Zincir ve saat bulgularında oranın alt sınırı |
| YouTube, Covington ve ark., RecSys 2016; Yi ve ark., RecSys 2019 (iki kule) | Kullanıcı ve öğe kulelerinin ayrılması; birleşik modelin puanlaması |
| Hu, Koren, Volinsky, ICDM 2008 | Örtük geri bildirim güven ağırlığı; D3 |
| Mikolov ve ark. 2013; Barkan ve Koenigstein 2016 (item2vec) | D2 hesap gömmesi |
| Bradley ve Terry 1952; Hunter 2004 (MM algoritması) | M1 |
| McMahan ve ark., KDD 2013 (FTRL-Proximal) | M3 |
| Pei ve ark., ICDE 2001 (PrefixSpan) | M2 |
| Killick ve ark., JASA 2012 (PELT) | D1, M2 değişim noktaları |
| de Cheveigné ve Kawahara, JASA 2002 (YIN) | M6 ses perdesi |
| de Jong ve Wempe, 2009 | M6 hece tempo tahmini |
| Campos ve ark., 2020 (YAKE) | M5 anahtar kelime |
| McInnes ve ark., 2017 (HDBSCAN) | M4, M5, D2 kümeleme |
| Benjamini ve Hochberg, 1995 | Çapraz katman, çoklu karşılaştırma |
| Kosinski, Stillwell, Graepel, PNAS 2013 | Neyi **yapmamamız** gerektiğinin kanıtı: beğenilerden hassas özellik tahmini |
