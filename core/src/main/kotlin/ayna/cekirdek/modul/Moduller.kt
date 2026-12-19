package ayna.cekirdek.modul

import ayna.cekirdek.birlesik.AkisTuru
import ayna.cekirdek.birlesik.Bulgular

/** Kayıtlı modüller. Sıra, ana ekrandaki sıradır. */
object Moduller {

    val hizliDuello = object : AynaModulu {
        override val kimlik = "M1"
        override val ad = "Hızlı düello"
        override val kisaTanim = "İki seçenekten birine dokunursun. Acele ettiğinde neyi, düşündüğünde neyi seçtiğini ve \"severim\" dediğinle gerçekten seçtiğinin tutup tutmadığını gösterir."
        override val anlatim = Anlatim(
            neYapacaksin = "Ekranda iki seçenek çıkar, örneğin 🍕 Pizza ile 🍣 Suşi. Hangisini daha çok istiyorsan ona dokunursun. Bir tur 40 seçim, yaklaşık 2 dakika.",
            neyiOlcuyor = "HIZLI sorularda seçenekler 0,8 saniye görünür; içgüdün seçer. RAHAT sorularda istediğin kadar düşünürsün; kararın seçer. Ayna ikisini ve \"en sevdiğim\" dediklerini karşılaştırır.",
            ornekSonuc = "Acele ettiğinde hep 🍔 Hamburger'i seçiyorsun, düşündüğünde 🥗 Salata'yı. En sevdiğim dediğin 🍝 Makarna seçimlerinde 7. sırada.",
        )
        override val izinler = emptyList<Izin>()
        override val uretir = setOf(AkisTuru.DUELLO)
        override val enAzVeri = "Bir konuda 150 seçim"
        override val durum = Durum.HAZIR
        override fun bulgular(g: Bulgular.Girdi) = Bulgular.soylenenYapilan(g) + Bulgular.aceleVeKarar(g)
    }

    val telefonRitmi = object : AynaModulu {
        override val kimlik = "M2"
        override val ad = "Telefon ritmi"
        override val kisaTanim = "Android'in kendi kullanım kayıtlarından hangi uygulamayı ne zaman, neyin ardından açtığını öğrenir. Uygulamaların içini okumaz."
        override val anlatim = Anlatim(
            neYapacaksin = "Bir kez kullanım erişimini açarsın, sonra hiçbir şey yapmazsın. Ayna her açıldığında son kullanımını okur.",
            neyiOlcuyor = "Kilit açma, ekran kapanma ve uygulama açılışlarının sırasını ve saatini. Hangi uygulamanın hangisinin ardından, günün hangi saatinde geldiğini.",
            ornekSonuc = "Kilidi açıp önce mesajlara baktığında sıradaki uygulama 10 seferin 9'unda aynı sosyal uygulama oluyor.",
        )
        override val izinler = listOf(Izin("android.permission.PACKAGE_USAGE_STATS", "Hangi uygulamanın ne zaman açıldığını görmek için. İçerik okunmaz."))
        override val uretir = setOf(AkisTuru.KILIT_ACMA, AkisTuru.EKRAN_KAPANMA, AkisTuru.UYGULAMA)
        override val enAzVeri = "Yaklaşık 1 hafta kullanım"
        override val durum = Durum.HAZIR
        override fun bulgular(g: Bulgular.Girdi) =
            Bulgular.otomatikZincirler(g) + Bulgular.saatAliskanliklari(g) + Bulgular.kayma(g) + Bulgular.geceErtesiGun(g)
    }

    val kendiniTahmin = object : AynaModulu {
        override val kimlik = "M3"
        override val ad = "Kendini tahmin"
        override val kisaTanim = "Ayna senin seçimini sen seçmeden önce tahmin edip kilitler. Seni ne kadar önceden bildiğini canlı gösterir."
        override val anlatim = Anlatim(
            neYapacaksin = "Düello gibi iki seçenekten birini seçersin. Her sorudan önce Ayna tahminini kilitler ve kilidin kodunu gösterir; sen seçince tahmin açılır.",
            neyiOlcuyor = "Seçimlerinin ne kadarının önceden bilinebildiğini. Ayna'nın kendi modeli ile basit bir yöntem yan yana yarışır; telefonda sıradaki uygulamanı tahmin etme isabeti de burada görünür.",
            ornekSonuc = "Bu oyunda 20 seçiminin 15'ini önceden bildim. Telefonda sıradaki uygulamanı 10 seferin 7'sinde doğru tahmin ediyorum; basit yöntem 6'sında.",
        )
        override val izinler = emptyList<Izin>()
        override val uretir = emptySet<AkisTuru>()
        override val tuketir = setOf(AkisTuru.DUELLO, AkisTuru.UYGULAMA)
        override val enAzVeri = "Bir konuda 1 düello turu"
        override val durum = Durum.HAZIR
    }

    val galeri = object : AynaModulu {
        override val kimlik = "M4"
        override val ad = "Galeri hafızası"
        override val kisaTanim = "Fotoğraflarının konularını ve zamanla nasıl değiştiğini telefonda özetler. Yüz tanıma ve konum yok."
        override val anlatim = Anlatim(
            neYapacaksin = "Bir kez fotoğraflara erişim verirsin. Ayna son fotoğraflarını telefonda, kendi içindeki küçük bir görüntü modeliyle tek tek inceler; hiçbirini kopyalamaz.",
            neyiOlcuyor = "Fotoğraflarının hangi konularda toplandığını (yemek, doğa, hayvanlar, taşıtlar, ekran görüntüsü…) ve bu konuların aylar içinde nasıl kaydığını. Yüz ve kişi tanıma, konum yok.",
            ornekSonuc = "Son 60 günde fotoğraflarında 'Doğa ve manzara' daha sık (çekimlerin %12 kadarından %31 kadarına).",
        )
        override val izinler = listOf(Izin("android.permission.READ_MEDIA_IMAGES", "Fotoğrafların konusunu telefonda çıkarmak için. Fotoğraf hiçbir yere gitmez."))
        override val uretir = setOf(AkisTuru.FOTO)
        override val enAzVeri = "Son 120 günden en az 80 çekim"
        override val durum = Durum.HAZIR
        override fun bulgular(g: Bulgular.Girdi) = ayna.cekirdek.galeri.GaleriBulgulari.hesapla(g)
    }

    val serbestYazi = object : AynaModulu {
        override val kimlik = "M5"
        override val ad = "Bir dakikalık serbest yazı"
        override val kisaTanim = "Günde bir dakika aklına geleni yazarsın; konuların ve dilin zamanla nasıl değiştiğini izler. Metin saklanmaz."
        override val anlatim = Anlatim(
            neYapacaksin = "60 saniye boyunca aklına ne geliyorsa yazarsın. Doğru ya da yanlış yok.",
            neyiOlcuyor = "Yazdıklarının konularını, yazma hızını ve bunların günler içindeki değişimini. Metnin kendisi kaydedilmez, yalnızca sayılar ve konu özeti kalır.",
            ornekSonuc = "Son 2 haftada yazılarında iş konusu üç kat sık geçiyor; hafta sonları yazma hızın daha yüksek.",
        )
        override val izinler = emptyList<Izin>()
        override val uretir = setOf(AkisTuru.YAZI)
        override val enAzVeri = "14 yazı"
        override val durum = Durum.HAZIR
        override fun bulgular(g: Bulgular.Girdi) = ayna.cekirdek.yazi.YaziBulgulari.hesapla(g)
    }

    val sesEnerjisi = object : AynaModulu {
        override val kimlik = "M6"
        override val ad = "Ses enerjisi"
        override val kisaTanim = "20 saniye konuşursun; sesinin enerjisini ve temposunu ölçer. Söylediklerini yazıya dökmez, ses kaydı saklanmaz."
        override val anlatim = Anlatim(
            neYapacaksin = "Günde bir kez 20 saniye, istediğin bir şeyi anlatırsın.",
            neyiOlcuyor = "Sesinin yüksekliğini, perdesini, konuşma hızını ve duraklamalarını; bunların günden güne ve telefon ritminle birlikte nasıl değiştiğini. Ses yalnızca bellekte işlenir.",
            ornekSonuc = "Gece 01:00'den sonra telefonu kullandığın günlerin ertesinde sesinin enerjisi her zamankinden düşük.",
        )
        override val izinler = listOf(Izin("android.permission.RECORD_AUDIO", "20 saniyelik ölçüm için. Ses diske yazılmaz, yazıya dökülmez."))
        override val uretir = setOf(AkisTuru.SES)
        override val enAzVeri = "10 gün ölçüm"
        override val durum = Durum.HAZIR
        override fun bulgular(g: Bulgular.Girdi) = ayna.cekirdek.ses.SesBulgulari.hesapla(g)
    }

    val hepsi: List<AynaModulu> = listOf(hizliDuello, telefonRitmi, kendiniTahmin, galeri, serbestYazi, sesEnerjisi)

    fun bul(kimlik: String) = hepsi.firstOrNull { it.kimlik == kimlik }

    /** Olay türünün sahibi olan modül. */
    fun sahibi(tur: AkisTuru) = hepsi.firstOrNull { tur in it.uretir }
}
