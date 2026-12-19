package ayna.cekirdek.birlesik

import ayna.cekirdek.koruma.Korumalar
import ayna.cekirdek.uretec.SahteHayat
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** "Fark etmediklerin" bulgularının sahte kişilerle sınanması (K-27). */
class BulgularTest {

    private fun girdi(akis: List<AkisOlayi>) = Bulgular.Girdi(akis = akis, ofsetDakika = 0)

    @Test
    fun yapiliKisideEkilenZincirlerBulunur() {
        val b = Bulgular.otomatikZincirler(girdi(SahteHayat(tohum = 3, gun = 84).uret()))
        b.forEach { println("${it.metin} | ${it.kanit} | ${it.guvenMetni}") }
        assertTrue(b.isNotEmpty())
        // Bulunan her zincir, sahte kişiye ekilmiş rutinlerden birinin ardışık iki adımı olmalı.
        val ekilen = setOf("mesaj>sosyal", "hava>haber", "haber>posta", "posta>takvim", "takvim>belge", "belge>posta",
            "kamera>galeri", "galeri>sosyal", "sosyal>mesaj", "kisa_video>sosyal", "sosyal>kisa_video", "harita>muzik",
            "muzik>podcast", "video>mesaj", "mesaj>alisveris", "alisveris>video", "oyun>mesaj", "mesaj>oyun", "posta>mesaj", "not>takvim", "takvim>not")
        for (z in b) {
            val adlar = Regex("'([a-z_]+)'").findAll(z.metin).map { it.groupValues[1] }.toList()
            assertTrue("${adlar[adlar.size - 2]}>${adlar.last()}" in ekilen, "ekilmemiş zincir: ${z.metin}")
        }
        assertTrue(b.size >= 3)
    }

    @Test
    fun yapisizKisideZincirUydurmaz() {
        for (t in listOf(3, 5, 9)) {
            val b = Bulgular.otomatikZincirler(girdi(SahteHayat(tohum = t, gun = 84, yapisiz = true).uret()))
            assertEquals(emptyList(), b.map { it.metin }, "tohum $t")
        }
    }

    @Test
    fun saatAliskanligiBulunur() {
        val b = Bulgular.saatAliskanliklari(girdi(SahteHayat(tohum = 3, gun = 84).uret()))
        b.forEach { println("${it.metin} | ${it.kanit}") }
        assertTrue(b.any { "'hava'" in it.metin || "'haber'" in it.metin || "'posta'" in it.metin }, "sabah alışkanlığı bulunmadı")
    }

    @Test
    fun ekilenKaymaBulunurKaymasizKisideBulunmaz() {
        val gun = 86_400_000L
        val akis = SahteHayat(tohum = 4, gun = 56).uret()
        val son = akis.last().zamanMs
        // Son 14 günde "podcast" kullanımını yavaşça artır: her oturuma %40 olasılıkla eklenen bir açılış.
        val r = kotlin.random.Random(1)
        val ekli = akis.flatMap { o ->
            if (o.tur == AkisTuru.KILIT_ACMA && o.zamanMs > son - 14 * gun && r.nextDouble() < 0.4)
                listOf(o, AkisOlayi(o.zamanMs + 1, AkisTuru.UYGULAMA, oge = "podcast"))
            else listOf(o)
        }
        val b = Bulgular.kayma(girdi(ekli))
        b.forEach { println("${it.metin} | ${it.kanit}") }
        assertTrue(b.any { "'podcast'" in it.metin && "arttı" in it.metin })
        val bos = Bulgular.kayma(girdi(akis))
        bos.forEach { println("(eklenmemiş) ${it.metin}") }
        assertTrue(bos.none { "'podcast'" in it.metin })
    }

    @Test
    fun geceErtesiGunBagiBulunur() {
        val b = Bulgular.geceErtesiGun(girdi(SahteHayat(tohum = 3, gun = 120).uret()))
        b.forEach { println("${it.metin} | ${it.kanit}") }
        assertTrue(b.any { "daha geç" in it.metin })
        val y = Bulgular.geceErtesiGun(girdi(SahteHayat(tohum = 3, gun = 120, yapisiz = true).uret()))
        assertTrue(y.isEmpty(), "yapısız kişide gece bağı uydurdu: ${y.map { it.metin }}")
    }

    @Test
    fun tumBulgularKorumalardanGecerVePuanlaSiralanir() {
        val b = Bulgular.hesapla(girdi(SahteHayat(tohum = 3, gun = 84).uret()))
        assertTrue(b.size >= 3)
        b.forEach { assertTrue(Korumalar.gecerMi(it.metin)); println("[${it.tur.ad}] ${it.metin}") }
        assertEquals(b.size, b.map { it.kimlik }.toSet().size, "kimlikler tekil olmalı")
        // Aynı akış aynı kimlikleri verir: puanlar yeniden hesaplamada kaybolmaz.
        val b2 = Bulgular.hesapla(girdi(SahteHayat(tohum = 3, gun = 84).uret()))
        assertEquals(b.map { it.kimlik }, b2.map { it.kimlik })

        val ilk = b.first()
        val puanlar = mapOf(ilk.kimlik to Bulgular.Puan.YANLIS)
        val s = Bulgular.sirala(b, puanlar)
        assertFalse(s.any { it.kimlik == ilk.kimlik }, "yanlış denen bulgu yeniden gösterilmemeli")
        assertEquals(0.0, Bulgular.kaliteOlcusu(puanlar.values))
        assertEquals(null, Bulgular.kaliteOlcusu(emptyList()))
    }

    @Test
    fun tahminKilidiDogrulanir() {
        val ozet = TahminKilidi.ozet("yemek_pizza", "a1b2c3")
        assertEquals(64, ozet.length)
        assertTrue(TahminKilidi.dogrula("yemek_pizza", "a1b2c3", ozet))
        assertFalse(TahminKilidi.dogrula("yemek_susi", "a1b2c3", ozet))
    }
}
