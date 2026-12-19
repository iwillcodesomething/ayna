# Katkı rehberi

Ayna'ya katkı verdiğin için teşekkürler. Bu proje kişinin kendi telefonundaki davranışını, **telefondan hiçbir şey çıkarmadan** ona gösterir. Bu yüzden aşağıdaki kurallar kod kadar önemlidir; bunlara uymayan PR birleştirilmez.

## Değişmez kurallar

1. **Veri telefondan çıkmaz.** INTERNET ve ACCESS_NETWORK_STATE izinleri manifestte `tools:node="remove"` ile kilitlidir; CI her APK'yı `aapt2` ile tarar. Bir kütüphane ağ izni ya da ağ kodu getiriyorsa eklenmez. Analitik, çökme raporlama servisi, reklam SDK'sı yok.
2. **Dış API yok.** Hesaba giriş, kazıma, sunucu, bulut modeli yok. Model gerekiyorsa APK'nın içinde gelir ve lisansı ANALIZ-YONTEMLERI'ndeki tabloya yazılır.
3. **Hassas çıkarım yok.** Sağlık, din, siyaset, cinsel yönelim, etnik köken çıkarımı ve kişilik teşhisi yok. Bulgu metinleri davranış tarifidir ("şu saatte, şunun ardından, şu kadar"), duygu ya da kişilik iddiası değildir. Her metin `Korumalar.gecerMi`'den geçmelidir; yeni bir yasak ifade fark edersen `Korumalar`'a ekle.
4. **Başkasını profillemek yok.** Başka kişilerin mesajları, yüzleri, sesleri, kişi listesi okunmaz. Yüz tanıma ve konum yok.
5. **Ham veri saklanmaz.** Ses, metin ve görüntü bellekte işlenir; veritabanına yalnızca sayılar ve özetler yazılır. Veritabanı SQLCipher ile şifrelidir.
6. **Repoda gerçek kişisel veri yok.** Testler yalnızca sahte veriyle (`core/.../uretec/`) yapılır. Kendi telefonundan çıkardığın bir kaydı, ekran görüntüsünü ya da günlüğü repoya koyma.
7. **Kod bizim.** Yayımlanmış makalelerden ve açık lisanslı projelerden fikir alınır, kaynak ANALIZ-YONTEMLERI'ndeki "Yararlanılan yayımlanmış sistemler" tablosuna yazılır. **Sızdırılmış, lisanssız ya da lisansı AGPL-3.0 ile uyuşmayan kod repoya girmez.** Açık lisanslı kod kopyalanıyorsa lisans başlığıyla birlikte ve PR'da açıkça belirtilerek.

## Mimari ve yeni modül eklemek

Ayna dört katmandır (ayrıntı: [ROADMAP.md](ROADMAP.md)): modüller → ortak olay akışı → birleşik model → bulgular.

Her modül `core/src/main/kotlin/ayna/cekirdek/modul/AynaModulu.kt` arayüzünü uygulayan bir **eklentidir**:

```kotlin
interface AynaModulu {
    val kimlik: String              // "M7"
    val ad: String
    val kisaTanim: String           // ana ekrandaki tek cümle
    val anlatim: Anlatim            // ne yapacaksın / neyi ölçüyor / örnek sonuç
    val izinler: List<Izin>         // Android izni + kişiye gösterilecek neden
    val uretir: Set<AkisTuru>       // ortak akışa yazdığı olay türleri (her türün tek sahibi)
    val tuketir: Set<AkisTuru>      // okuduğu başka türler
    val enAzVeri: String
    val durum: Durum
    fun bulgular(g: Bulgular.Girdi): List<Bulgular.Bulgu> = emptyList()
}
```

Adımlar:

1. Yöntemi önce [`docs/ANALIZ-YONTEMLERI.md`](docs/ANALIZ-YONTEMLERI.md)'ye yaz: girdi, algoritma, en az veri, doğrulama, nasıl yanlış olabilir.
2. Gerekirse `AkisTuru`'na yeni bir tür ekle; olayı `AkisOlayi` olarak üret. Birleşik model yeni türü kendiliğinden öğrenir (öğe gömmesi + tür gömmesi).
3. Modülü `Moduller.hepsi`'ne kaydet. `ModullerTest` şunları denetler: kimlik tekil, her olay türünün tek sahibi var, yasak izin yok, anlatımlar dolu ve korumalardan geçiyor.
4. Modüle özgü bulgu üretiyorsan `bulgular()` içinde ortak `Bulgu` biçimini kullan: metin, kanıt satırları (sayılarla), güven. Bulgu kimliği içerikten türetilmeli ki kişinin puanı yeniden hesaplamada kaybolmasın.
5. Sahte veriyle sına: **ekilen** örüntü bulunmalı, **ekilmemiş** veride bulgu çıkmamalı (uydurma bulgu testi zorunlu).
6. Uygulamada modülün ekranı `anlatim`'ı gösteren bir giriş ekranıyla açılır.
7. Önemli bir seçim yaptıysan [`docs/KARARLAR.md`](docs/KARARLAR.md)'ye bir K-numarası ekle.

## Geliştirme

```
./gradlew :core:test            # analiz çekirdeği, telefon gerekmez
./gradlew :app:assembleRelease  # APK (Android SDK gerekir)
AYNA_SADECE_CEKIRDEK=1 gradle :core:test   # Android SDK'sı olmayan makinede
```

- Dil: kod, belgeler ve arayüz metinleri Türkçe. Kişiye görünen metinler sade, günlük Türkçe olmalı; teknik terim gerekiyorsa açıklanmalı.
- Zaman UTC saklanır, telefonun saat dilimiyle gösterilir.
- Yeni bir ölçüm iddiası (örneğin "taban çizgisini geçiyor") test olarak yazılmadan belgeye girmez; ölçülen sayı [`docs/DEGERLENDIRME.md`](docs/DEGERLENDIRME.md)'ye işlenir.

## PR süreci

- Kendi dalında çalış, taslak PR aç. `main`'e birleştirme proje sahibinin açık onayıyla olur.
- CI'da şunlar yeşil olmalı: çekirdek testleri, APK izin denetimi, Android 14 ve 15 emülatöründe açılış testi.
- PR açıklamasında: ne değişti (önce / sonra), hangi kural ya da karar etkileniyor, yeni bir kaynak ya da lisans eklendi mi.

## Lisans

Katkın AGPL-3.0 ile lisanslanır. Bkz. [LICENSE](LICENSE).
