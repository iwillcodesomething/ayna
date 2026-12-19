# Karar günlüğü

Her karar numaralıdır ve silinmez. Bir karar değişirse yeni numarayla yazılır ve eskisine "yerine K-xx geçti" notu düşülür.

Biçim: **tarih, karar, neden, reddedilen seçenekler, kimin kararı.**

---

### K-01 Ad: Ayna
- **Tarih:** 2026-12-15
- **Karar:** Uygulamanın ve reponun adı Ayna (`iwillcodesomething/ayna`).
- **Neden:** Ne yaptığını tek kelimede söylüyor. Play Store'da aynı adlı uygulamalar olabilir; V9'da gerekirse "Ayna: Kendini Tanı" gibi alt başlık eklenir.
- **Kimin:** Claude önerdi, Ekrem repoyu bu adla açtı.

### K-02 Platform sırası
- **Tarih:** 2026-12-15
- **Karar:** Dışa aktarımlarda Instagram, sonra TikTok, sonra WhatsApp, sonra YouTube, Spotify ve Facebook.
- **Neden:** Instagram en çok kullanılan ve Deleter'da biçimi tanınan platform.
- **Kimin:** Claude.

### K-03 İlk analiz modelsiz
- **Tarih:** 2026-12-15
- **Karar:** İlk analizler sayım ve istatistikle yapılır, model gerektirmez.
- **Neden:** Model ve lisans riski olmadan ilk gerçek bulgu.
- **Kimin:** Claude.

### K-04 Metin modeli: multilingual-e5-small, 8 bit
- **Tarih:** 2026-12-15
- **Karar:** Metin gömmesi için multilingual-e5-small (MIT). Boyutu düşürmek için Türkçe ve İngilizce dışındaki sözlük girdileri kırpılır (bkz. ANALIZ-YONTEMLERI, Modeller).
- **Neden:** MIT lisans, Türkçe dahil 94 dil, telefona sığar.
- **Reddedilen:** Daha büyük çok dilli modeller (APK bütçesini aşar).
- **Kimin:** Claude.

### K-05 Görüntü modeli: SigLIP küçük modeli
- **Tarih:** 2026-12-15
- **Karar:** Kendi fotoğrafların için SigLIP küçük modeli; lisans ve boyut V4 başında model kartından doğrulanır. Sığmazsa MobileNetV3 özellik çıkarıcı + kümeleme.
- **Kimin:** Claude.

### K-06 Ton ölçümü
- **Tarih:** 2026-12-15
- **Karar:** Önce Türkçe duygu sözlüğü (lisansı uygunsa) ya da bizim derlediğimiz sözlük; izinli lisanslı model bulunursa model.
- **Neden:** Lisansı belirsiz model kullanmamak.
- **Kimin:** Claude.

### K-07 Yaş sınırı 18+
- **Tarih:** 2026-12-15
- **Karar:** İlk açılışta kullanıcı kendisi 18 yaş onayı verir. V0'da bu ekran var.
- **Neden:** Hassaslık ve KVKK/GDPR'de çocuk verisinin ek yükü.
- **Kimin:** Claude.

### K-08 Lisans: AGPL-3.0
- **Tarih:** 2026-12-15
- **Karar:** Kod AGPL-3.0 ile yayımlanır. `LICENSE` dosyası SPDX'in resmi AGPL-3.0-only metnidir.
- **Neden:** Uygulamayı alıp veriyi sunucuya yükleyen kapalı bir sürüm yapan, kodunu açmak zorunda kalır. Mozaik'le aynı.
- **Kimin:** Claude önerdi; Ekrem değiştirebilir.

### K-09 Repo görünürlüğü: herkese açık
- **Tarih:** 2026-12-15
- **Karar:** Repo herkese açık.
- **Neden:** Gizlilik uygulamasında açık kod güven verir; herkese açık repoda Actions derlemesi ücretsiz. Repoda kişisel veri hiç olmaz.
- **Kimin:** Ekrem (repoyu herkese açık olarak açtı).

### K-10 Akış aynası (ekran kaydı) onay bekliyor
- **Tarih:** 2026-12-15
- **Karar:** İsteğe bağlı ekran kaydı oturumu yol haritasında durur ama **Ekrem ayrıca onaylamadan yapılmaz**.
- **Neden:** Ekranda başkalarının içeriği görünür.
- **Kimin:** Ekrem'in onayı bekleniyor.

### K-11 Kendi algoritmalarımız; platform etiketleri yalnızca yan karşılaştırma
- **Tarih:** 2026-12-15
- **Karar:** Ayna'nın çekirdeği, ham veriden (beğeni, izleme geçmişi, yorum, zaman damgası, arama) **bizim yazdığımız** analiz algoritmalarıdır. Meta'nın ve diğer platformların reklam ilgi etiketleri en fazla yan karşılaştırma olarak gösterilir (ANALIZ-YONTEMLERI, D7). Yayımlanmış sistemler (X'in Apache-2.0 ile açtığı öneri kodu, Meta DLRM, TikTok Monolith makalesi, YouTube iki kule makaleleri, TwHIN) tasarım için incelenir; kod bizim yazdığımızdır.
- **Neden:** Ekrem'in sözü: "amacımız kendi algoritmamızın analiz yapabilmesi … bizim olmalı".
- **Reddedilen:** Sızdırılmış ya da lisanssız özel kodun repoya kopyalanması (herkese açık repoda telif riski). Kaynaklar belgede atıfla anılır.
- **Kimin:** Ekrem.

### K-12 Altı uygulama içi modül ve sırası
- **Tarih:** 2026-12-15
- **Karar:** Dışa aktarım gerektirmeyen, tamamen APK içinde çalışan altı modül eklenir ve bu sırayla, her biri kendi dalında ve taslak PR'da yapılır: M1 Hızlı düello, M2 Telefon ritmi, M3 Kendini tahmin oyunu, M4 Galeri hafızası, M5 Bir dakikalık serbest yazı, M6 Ses enerjisi. Dışa aktarım analizi (D1–D7) de planda kalır. Bulgular çapraz doğrulama katmanından geçmeden gösterilmez. Nasıl yapılacağı `docs/ANALIZ-YONTEMLERI.md`'de.
- **Neden:** Ekrem: "Hepsini ekleyeceğiz, şimdi NASIL yapılacağını da bi dosyaya not et ki unutmasın ve kontrol ederek tutarlı bi sonuç oluşturulsun."
- **Kimin:** Ekrem.

### K-13 V0 imzası: herkese açık geliştirme anahtarı
- **Tarih:** 2026-12-15
- **Karar:** V0 APK'ları repodaki `app/imza/gelistirme.p12` ile imzalanır. Kalıcı yayın anahtarı repoya girmez; Ekrem `AYNA_KEYSTORE_B64` ve `AYNA_KEYSTORE_PAROLA` gizli değişkenlerini eklediğinde CI onu kullanır.
- **Neden:** Yol haritası, şifreli anahtarın parolasını Ekrem'in ekleyeceği gizli değişkende tutmayı öngörüyordu. Bu oturumdan GitHub gizli değişkenleri ayarlanamadı. Sabit bir geliştirme anahtarı, sonraki sürümlerin eskisinin üstüne kurulmasını sağlar.
- **Bedeli:** Geliştirme anahtarı herkese açık olduğu için başkası da aynı imzalı bir APK yapabilir. APK yalnızca bu reponun Releases sayfasından kurulmalı. Kalıcı anahtara geçildiğinde uygulama bir kez kaldırılıp yeniden kurulur (veriler telefonda olduğu için yeniden yüklenir). Play Store öncesinde (V9) kalıcı anahtar şarttır.
- **Kimin:** Claude.

### K-14 Boş repoya başlangıç kaydı
- **Tarih:** 2026-12-15
- **Karar:** Repo boştu; taslak PR açılabilmesi için `main`'e yalnızca kısa bir README ve `.gitignore` içeren tek bir başlangıç kaydı kondu. Bütün V0 işi `v0-temel` dalında.
- **Kimin:** Claude.

### K-15 Araç sürümleri
- **Tarih:** 2026-12-15
- **Karar:** Gradle 8.11.1, Android Gradle eklentisi 8.7.3, Kotlin 2.0.21, Compose BOM 2024.12.01, compileSdk ve targetSdk 35, minSdk 29, Java 17. SQLCipher for Android 4.6.1.
- **Neden:** Birbiriyle uyumlu olduğu bilinen kararlı sürümler. V0'da hız değil, çalışan bir temel önemli.
- **Açık iş:** SQLCipher'ın daha yeni sürümleri (4.10+) 16 KB bellek sayfası uyumu getiriyor olabilir; Play Store için bu gerekecek. V9'dan önce yükseltilir ve bu karara not düşülür.
- **Kimin:** Claude.

### K-16 M5'te üretken dil modeli yok
- **Tarih:** 2026-12-15
- **Karar:** Serbest yazı modülünde "küçük dil modeli" yerine cümle gömmesi (K-04) + bizim istatistiksel anahtar kelime çıkarıcımız + şablon cümleler kullanılır.
- **Neden:** Telefonda çalışan üretken modeller en küçüğünde bile yüzlerce MB'tır, APK bütçesini (≤ 200 MB) aşar, internet olmadığı için sonradan indirilemez ve uydurma riski taşır. Tema bulmak için üretken model gerekmez.
- **Reddedilen:** 0,5–1B parametreli yerel dil modelleri (boyut ve uydurma).
- **Kimin:** Claude (Ekrem'in "uymuyorsa en uygun alternatifi seç ve nedenini yaz" yönergesiyle).

### K-17 V0'da dışa aktarım envanteri
- **Tarih:** 2026-12-15
- **Karar:** V0'a, seçilen ZIP'in içindeki dosya adlarını sayan bir envanter eklendi. İçerik açılmaz; sohbet klasörü adları (kişi adı taşır) maskelenir.
- **Neden:** Instagram biçimi belgelendiğinden farklı olabilir. Ekrem kendi dışa aktarımını V0'da denediğinde hangi dosyaların tanındığını görür; V2'deki ayrıştırıcı gerçek biçime göre yazılır.
- **Kimin:** Claude.

### K-18 V0'da kullanım geçmişi ölçümü
- **Tarih:** 2026-12-15
- **Karar:** V0 uygulaması, Android'in S25+ üzerinde kullanım geçmişini ne kadar geriye tuttuğunu ölçen bir düğme içerir. Hiçbir şey kaydedilmez.
- **Neden:** Yol haritası saklama sürelerinin V0'da ölçülmesini istiyordu; M2'nin tasarımı buna bağlı.
- **Kimin:** Claude.

### K-19 Değişim noktasında karıştırma testi zorunlu
- **Tarih:** 2026-12-15
- **Karar:** Değişim noktası bulgusu ham farkla değil, karıştırma (permütasyon) testinin p-değeriyle değerlendirilir.
- **Neden:** V0 testinde örüntü eklenmemiş sahte veride en iyi bölme noktası serinin sonunda %13'ten %21'e bir "değişim" gösterdi. Karıştırma testiyle 40 örüntüsüz veri setinde sahte bulgu oranı hedefin (≤ %5) içinde kaldı.
- **Kimin:** Claude.

### K-20 Sürüm sırası yeniden düzenlendi
- **Tarih:** 2026-12-15
- **Karar:** K-11 ve K-12'den sonra sürümler: V0 Temel, V1 Hızlı düello, V2 Telefon ritmi + Instagram ayrıştırıcı, V3 Kendini tahmin, V4 Galeri hafızası, V5 Serbest yazı, V6 Ses enerjisi, V7 Dışa aktarım analizleri, V8 Çapraz doğrulama ve rapor, V9 Yayın. İlk yol haritasındaki V1–V8 bu düzene taşındı (bkz. ROADMAP.md; K-30 ile yeniden düzenlendi).
- **Neden:** Ekrem'in istediği sıra (M1→M6) korunurken Instagram ayrıştırıcısı ritim modülüyle birlikte geliyor; ikisi aynı ritim analizini kullanıyor ve birbirini çapraz doğruluyor.
- **Kimin:** Claude.

### K-21 Düello eşikleri ölçülen değerlere göre
- **Tarih:** 2026-12-15
- **Karar:** Bir alanda 150 geçerli düellodan önce sonuç gösterilmez (yalnızca "ön izleme" sırası), 300 düelloda sıralama güvenilir sayılır, öğe öğe hızlı–rahat farkı 600 düellodan önce aranmaz. Hızlı–rahat testi en büyük ölçeklenmiş öğe farkının karıştırma testidir; öğe aralıkları ancak genel test anlamlıysa yorumlanır.
- **Neden:** Simülasyonda 150 düelloda sıralama geri bulma Spearman ortalama 0,79'da kaldı, 300'de 0,90'a çıktı. Hızlı–rahat farkı 600 düelloda bile 10 denemede 2–3 kez bulunuyor; %90 güç hedefi tutmadı. Yanlış alarm 10'da 0–1. Göstermek yerine eşiği yükseltmek ve dili temkinli tutmak seçildi.
- **Reddedilen:** Kareler toplamı istatistiği (daha zayıf); öğe başına Benjamini–Hochberg (999 karıştırmayla bile daha zayıf ve telefonda yavaş).
- **Kimin:** Claude.

### K-22 Sosyal medyadan bağımsız çekirdek; dışa aktarım rafta
- **Tarih:** 2026-12-15
- **Karar:** Ayna'nın çekirdeği uygulama içi modüller (M1–M6) ve çapraz doğrulama katmanıdır. Instagram ve diğer platform dışa aktarımlarının okunması (eski D1–D7, V0'daki ZIP seçici) uygulamadan kaldırıldı. Çekirdekteki `zip/` ve sahte Instagram üreteci kodu rafta durur, uygulamada kullanılmaz. Ekrem isterse ileride yalnızca isteğe bağlı bir ek olarak dönebilir.
- **Neden:** Ekrem: "demedim mi ben sana sosyal medyadan bağımsız bi algoritma fikri bul diye". V0 ana ekranının merkezi dosya seçiciydi; bu istenen ürün değildi.
- **Kimin:** Ekrem (yön), Claude (ayrıntı).

### K-23 Tek alanlı turlar
- **Tarih:** 2026-12-15
- **Karar:** Bir düello turu tek alandadır; hedefe ulaşmamış alanlardan verisi en çok olan seçilir.
- **Neden:** İki alana bölünen turlarda ilk bulgu için 8 tur gerekiyordu; tek alanda her öğe bir turda ortalama 2,7 kez görünür ve ilk bulgu 4 turda çıkar.
- **Kimin:** Claude.

### K-24 Çökme kaydı ve emülatörde açılış testi
- **Tarih:** 2026-12-15
- **Karar:** Uygulama çökerse hatanın teknik ayrıntısı telefonun içinde, yedeklenmeyen bir dosyaya yazılır ve bir sonraki açılışta ana ekranda gösterilir (kişisel veri yok; internet olmadığı için kendiliğinden hiçbir yere gitmez). CI'da uygulama Android 14 ve 15 emülatöründe soğuk açılır, ilk onay geçilir, bir tur oynanır, sonuç ekranı açılır. Bu testler geçmeden APK yayınlanmaz.
- **Neden:** Ekrem V0'ın S25+ üzerinde "çalışmadığını" söyledi; V0'da yalnızca veritabanı test ediliyordu, ekranlar hiç açılmamıştı.
- **Kimin:** Claude.

### K-25 Tek ortak olay akışı ve tek birleşik model
- **Tarih:** 2026-12-15
- **Karar:** Bütün modüller (düello, telefon ritmi, galeri, yazı, ses) aynı zaman çizelgesine olay yazar. Tek bir kişisel model (GRU sıra modeli + iki kule puanlama + çok görevli başlıklar + çevrimiçi öğrenme) bu akıştan öğrenir; Kendini tahmin oyunu ve Fark etmediklerin bulguları bu modelden beslenir. Kod bizim; dayandığı yayınlar ANALIZ-YONTEMLERI'nde.
- **Neden:** Ekrem: "algoritmayı bi kaç basit analiz yapıcı parçadan ibaret yapma. meta veya tiktok ile yarışabilsin". Kopuk analizler birbirinin verisini kullanamaz; tek model bütün kaynakları birlikte okur.
- **Kimin:** Ekrem (yön), Claude (mimari).

### K-26 Ölçülebilir hedef: güçlü taban çizgilerini geçmek
- **Tarih:** 2026-12-15
- **Karar:** Model önce-tahmin-sonra-öğren değerlendirmesiyle, zaman sıralı %70/%30 bölmede ölçülür. Hedefler testle bağlıdır: yapılı sahte kişide sonraki uygulamada ilk 1 isabet en iyi taban çizgisinden (saatli Markov dahil) en az 5 puan yüksek; düelloda log kayıp en iyi taban çizgisinden en fazla 0,015 kötü; süre tahmini tabandan iyi. Yapısız kişide uydurma üstünlük yok (±2–4 puan), rastgele seçen kişide düello doğruluğu şans düzeyinde. Ölçülen: ilk 1 isabet 0,717 ve 0,692 (taban 0,630 ve 0,584).
- **Neden:** "Yarışabilsin" iddiası ancak ölçülerek savunulabilir; zayıf taban çizgisini geçmek bir şey göstermez.
- **Kimin:** Claude.

### K-27 Düello başlığı geniş ve derin; bağlam etkisi henüz öğrenilemiyor
- **Tarih:** 2026-12-15
- **Karar:** Düello tahmini = Bradley–Terry (geniş) + merkezlenmiş bağlam × öğe başına 4 boyutlu vektör (derin), güçlü ağırlık sönümüyle; bağlam yalnızca "bugün" belleği ve sıradaki an. Böylece model düelloda Bradley–Terry'yi bozmaz.
- **Neden:** Sahte kişiye eklenen "yorgun günlerde acele seçim" etkisi, günde tek turla 84–200 günde öğrenilemedi (gizli durumu bilen model bile yalnızca ~0,02 log kayıp kazanıyor). Daha serbest denemeler aşırı öğrenip taban çizgisinin altına düştü. Dürüst sonuç: düelloda model şimdilik Bradley–Terry kadar iyi; uygulama ve zaman tahmininde belirgin olarak daha iyi.
- **Kimin:** Claude.

### K-28 "Bilinçaltı" = söylemediğin davranış düzenleri; kalite ölçüsü "bilmiyordum ama doğru"
- **Tarih:** 2026-12-15
- **Karar:** "Bilinçaltını bile bilsin" hedefi şöyle ölçülür: söylenen ile yapılan arasındaki fark, otomatik davranış (zincirler, saat alışkanlıkları, acele–karar farkı, ileride modelin önceden bildiği davranışlar), fark edilmeyen kayma, gece ve ertesi gün bağı. "Fark etmediklerin" ekranında her bulgu kanıtıyla gelir ve kişi "bilmiyordum ama doğru / biliyordum / yanlış" diye puanlar. Asıl kalite ölçüsü "bilmiyordum ama doğru" payıdır; puanlar bulgu türlerinin sırasını belirler, "biliyordum" ve "yanlış" denenler tekrar gösterilmez.
- **Sınır:** Bulgular davranış tarifidir; gizli duygu, kişilik etiketi, tanı, sağlık, din, siyaset, cinsel yönelim, etnik köken iddiası kurulmaz. Acele seçimlerin örtük tercih olarak güvenilirliği sınırlıdır ve bu ekranda yazılır.
- **Neden:** Ekrem: "günün sonunda bilinçaltını bile biliyor olmalı bu app". Ölçülemeyen bir hedef doğrulanamaz; kişinin kendi puanı, "bunu gerçekten bilmiyor muydu" sorusunun tek dürüst cevabıdır.
- **Kimin:** Ekrem (yön), Claude (tanım).

### K-29 Modüller eklentidir; ortak şema ortak olay akışıdır
- **Tarih:** 2026-12-15
- **Karar:** Her modül `AynaModulu` arayüzünü uygulayan bir eklentidir: anlatımını, izinlerini, ortak akışa yazdığı ve okuduğu olay türlerini ve isteğe bağlı kendi bulgularını bildirir. Modüller kendi modelini kurmaz; ortak çekirdek şema `AkisOlayi` ve tek birleşik modeldir. `ModullerTest` kuralları denetler (her olay türünün tek sahibi, yasak izin yok, anlatımlar korumalardan geçer). Bulgu motoru (`Bulgular.hesapla`) kayıtlı modüllerin bulgularını toplar.
- **Neden:** Ekrem: altı modülün ortak bir çekirdek veri şeması üzerinde çalışmasını sağlayacak eklenti mimarisi. Yeni bir modül çekirdeği değiştirmeden eklenebilmeli ve birleşik modeli kendiliğinden beslemeli.
- **Kimin:** Ekrem (yön), Claude (arayüz).

### K-30 Tek yol haritası: ROADMAP.md
- **Tarih:** 2026-12-15
- **Karar:** Yol haritası repo kökünde `ROADMAP.md`'dir; `docs/YOL-HARITASI.md` oraya taşındı. Yeni numaralandırma: V0 Temel, V1 Hızlı düello, V2 Çekirdek (eklenti arayüzü + akış + birleşik model + M2 + M3 + Fark etmediklerin), V3 Galeri, V4 Serbest yazı, V5 Ses, V6 Çapraz doğrulama ve rapor, V7 Yayın. K-20'deki sıra geçersiz. Katkı kuralları `CONTRIBUTING.md`'de.
- **Neden:** Ekrem ROADMAP.md ve açık kaynak katkı rehberi istedi; birden çok numaralandırma kafa karıştırıyordu.
- **Kimin:** Ekrem (istek), Claude (düzen).

### K-31 Çapraz doğrulama: haftaları ikiye bölme, bağımsız destek, çelişki
- **Tarih:** 2026-12-19
- **Karar:** Fark etmediklerin ekranındaki her bulgu `CaprazDogrulama`'dan geçer: telefon kullanımı bulguları tek ve çift haftalarda yeniden hesaplanır (iki yarıda çıkarsa Güçlü, birinde Olası, hiçbirinde gösterilmez); ortak ham kaynağı olmayan aynı yönlü bulgu Güçlü yapar; ters yönlü bulgular gizlenir. Ekranda her bulgunun yanında neden bu düzeyde olduğu yazar.
- **Neden:** Tek bir sınamayı geçen bulgu tesadüf olabilir; kişinin göreceği her şeyin ikinci bir kanıtı olmalı.
- **Kimin:** Claude.

### K-32 Serbest yazıda cümle gömmesi yerine konu sözlüğü
- **Tarih:** 2026-12-19
- **Karar:** M5 bu sürümde gömme modeli kullanmaz; 13 konuluk sabit Türkçe kök sözlüğü, yazma hızı ve YAKE'den esinlenen öne çıkan kelimeler (kaydedilmez). Metin bellekte işlenip silinir; akışa yalnızca konu kimliği ve sayı gider.
- **Neden:** Çok dilli gömme modeli APK'ya ~40–120 MB ekler ve lisans/kırpma doğrulaması ister; sözlük, hassas kategorileri baştan dışarıda bırakmayı da kolaylaştırır. Bedeli: sözlükte olmayan konular yakalanmaz.
- **Kimin:** Claude.

### K-33 Kullanım olayları açılışta okunur
- **Tarih:** 2026-12-19
- **Karar:** Telefon ritmi olayları WorkManager ile arka planda değil, uygulama her açıldığında son okumadan bu yana okunur. Android ayrıntılı olayları yaklaşık 7–10 gün tuttuğu için Ayna'yı en az haftada bir açmak gerekir; açılmayan günler akışta boş kalır.
- **Neden:** Arka plan işi, uygulamanın kendisi dışında hiçbir şey çalıştırmama sözünü sade tutar ve pil/izin sorusunu ortadan kaldırır. İleride WorkManager eklenebilir (ağ gerektirmez).
- **Kimin:** Claude.

### K-34 Galeri için MobileNet v1 (8 bit) ve kaba konu sözlüğü
- **Tarih:** 2026-12-19
- **Karar:** M4, TensorFlow'un MobileNet v1 1.0 224 8 bit modelini (Apache-2.0, ~4 MB) TensorFlow Lite (Apache-2.0) ile telefonda çalıştırır. Model repoya konmaz, CI'da TensorFlow'un resmi adresinden indirilip APK'ya paketlenir. ImageNet etiketi 8 kaba konuya çevrilir; yüz/kişi tanıma ve konum yoktur.
- **Neden:** SigLIP gibi sıfır atışlı modeller daha iyi konu adı verir ama APK'yı ~100 MB büyütür ve lisans doğrulaması ister; bu sürüm küçük ve lisansı açık modelle çalışan bir galeri modülü çıkarır.
- **Kimin:** Claude.
