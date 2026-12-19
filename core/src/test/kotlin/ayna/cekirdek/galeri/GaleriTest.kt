package ayna.cekirdek.galeri

import ayna.cekirdek.birlesik.AkisOlayi
import ayna.cekirdek.birlesik.AkisTuru
import ayna.cekirdek.birlesik.Bulgular
import ayna.cekirdek.koruma.Korumalar
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GaleriTest {
    @Test
    fun etiketlerKonularaCevrilir() {
        assertEquals(GaleriKonulari.HAYVAN, GaleriKonulari.konu("golden retriever", 208, 399, 0.9))
        assertEquals(GaleriKonulari.YEMEK, GaleriKonulari.konu("pizza", 964, 399, 0.9))
        assertEquals(GaleriKonulari.DOGA, GaleriKonulari.konu("seashore", 979, 399, 0.9))
        assertEquals(GaleriKonulari.ARAC, GaleriKonulari.konu("sports car", 818, 399, 0.9))
        assertEquals(GaleriKonulari.EKRAN, GaleriKonulari.konu("web site", 917, 399, 0.9))
        assertEquals(GaleriKonulari.DIGER, GaleriKonulari.konu("pizza", 964, 399, 0.1))
        assertEquals(GaleriKonulari.DIGER, GaleriKonulari.konu("background", 0, 399, 0.9))
        for (k in GaleriKonulari.hepsi) assertTrue(Korumalar.gecerMi(k.ad))
    }

    @Test
    fun ekilenKonuKaymasiBulunur() {
        val r = Random(5)
        val gun = 86_400_000L
        val bas = 1_767_225_600_000L
        val akis = ArrayList<AkisOlayi>()
        for (d in 0 until 120) repeat(3) { i ->
            val doga = if (d >= 60) 0.35 else 0.1
            val k = if (r.nextDouble() < doga) "doga" else listOf("yemek", "hayvan", "ekran", "mekan", "diger")[r.nextInt(5)]
            akis += AkisOlayi(bas + d * gun + (10 + i * 3) * 3_600_000L, AkisTuru.FOTO, oge = k)
        }
        val b = GaleriBulgulari.hesapla(Bulgular.Girdi(akis = akis, ofsetDakika = 0))
        b.forEach { println(it.metin + " | " + it.kanit) }
        assertTrue(b.any { "'Doğa ve manzara' daha sık" in it.metin })
        assertTrue(b.none { "Diğer" in it.metin })
    }
}
