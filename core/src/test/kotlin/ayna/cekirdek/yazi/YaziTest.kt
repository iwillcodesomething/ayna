package ayna.cekirdek.yazi

import ayna.cekirdek.birlesik.Bulgular
import ayna.cekirdek.koruma.Korumalar
import ayna.cekirdek.uretec.SahteHayat
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class YaziTest {
    @Test
    fun konularVeTempoBulunur() {
        val o = YaziAnalizi.olc("Bugün işte uzun bir toplantı vardı, sonra koro provasına gittim. Akşam arkadaşlarla kahve içtik.", 60.0)
        println(o)
        assertTrue(o.konular.containsAll(listOf("is", "muzik", "arkadaslar", "yemek")), o.konular.toString())
        assertTrue(o.tempo > 50)
        assertEquals(o.karakter.toDouble(), o.tempo, 1e-9)
    }

    @Test
    fun hassasKonularHicbirKonuyaSayilmaz() {
        // Konu listesi ve konu adları korumalardan geçer; listede hassas kategori yok.
        for (k in YaziAnalizi.konular) assertTrue(Korumalar.gecerMi(k.ad) && k.kokler.all { Korumalar.gecerMi(it) }, k.ad)
        val o = YaziAnalizi.olc("Depresyon ve kaygı bozukluğu üzerine düşündüm, sonra namaz vakti geldi, seçim haberlerini okudum.", 60.0)
        assertTrue(o.konular.isEmpty(), o.konular.toString())
        assertTrue(o.oneCikanlar.none { !Korumalar.gecerMi(it) })
    }

    @Test
    fun ekilenKonuKaymasiBulunurYapisizdaBulunmaz() {
        val g = Bulgular.Girdi(akis = SahteHayat(tohum = 4, gun = 56, yaziOlcumu = true).uret(), ofsetDakika = 0)
        val b = YaziBulgulari.konuKaymasi(g)
        b.forEach { println(it.metin + " | " + it.kanit) }
        assertTrue(b.any { "'Müzik'" in it.metin && "daha sık" in it.metin })
        var sahte = 0
        for (t in 1..6) {
            val gy = Bulgular.Girdi(akis = SahteHayat(tohum = t, gun = 56, yapisiz = true, yaziOlcumu = true).uret(), ofsetDakika = 0)
            sahte += YaziBulgulari.konuKaymasi(gy).size
        }
        assertTrue(sahte <= 1, "yapısız kişide $sahte konu kayması")
    }
}
