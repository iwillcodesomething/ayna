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
- **Karar:** K-11 ve K-12'den sonra sürümler: V0 Temel, V1 Hızlı düello, V2 Telefon ritmi + Instagram ayrıştırıcı, V3 Kendini tahmin, V4 Galeri hafızası, V5 Serbest yazı, V6 Ses enerjisi, V7 Dışa aktarım analizleri, V8 Çapraz doğrulama ve rapor, V9 Yayın. İlk yol haritasındaki V1–V8 bu düzene taşındı (bkz. YOL-HARITASI).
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
