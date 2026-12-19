package ayna.cekirdek.birlesik

import ayna.cekirdek.uretec.SahteHayat
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CanliOgrenmeTest {
    @Test
    fun parcaParcaOgrenmeKayitlaDevamEderVeSayaclarTutarli() {
        val akis = SahteHayat(tohum = 5, gun = 56).uret()
        val c = CanliOgrenme(ofsetDakika = 0)
        // İlk açılış: ilk 4 hafta.
        val kes1 = akis.indexOfFirst { it.zamanMs > akis.first().zamanMs + 28L * 86_400_000 }
        val r1 = c.guncelle(null, CanliOgrenme.Sayac(), akis.subList(0, kes1), 0L)
        assertEquals(kes1, r1.yeniOlay)
        var blob = r1.model.disaAktar()
        var sayac = r1.sayac
        var son = r1.sonOgrenilenMs
        var sonSayi = r1.sonMsSayisi
        // Sonraki açılışlar: her gün biraz.
        var i = kes1
        while (i < akis.size) {
            val j = minOf(akis.size, i + 400)
            val r = c.guncelle(blob, sayac, akis.subList(0, j), son, sonSayi)
            assertEquals(j - i, r.yeniOlay, "yalnızca yeni olaylar işlenmeli")
            blob = r.model.disaAktar(); sayac = r.sayac; son = r.sonOgrenilenMs; sonSayi = r.sonMsSayisi
            i = j
        }
        val sonrakiAcilis = c.guncelle(blob, sayac, akis, son, sonSayi)
        assertEquals(0, sonrakiAcilis.yeniOlay)
        assertEquals(sayac, sonrakiAcilis.sayac)
        // Sayaçlar: canlıda (öğrenirken) model basit yöntemin altına düşmemeli.
        val m = sayac.uygulamaModel / sayac.uygulamaN
        val t = sayac.uygulamaTaban / sayac.uygulamaN
        println("canlı sonraki uygulama: model %.3f, saatli Markov %.3f, n=%d; düello model %.3f, BT %.3f, n=%d".format(
            m, t, sayac.uygulamaN, sayac.duelloModel / sayac.duelloN, sayac.duelloTaban / sayac.duelloN, sayac.duelloN))
        assertTrue(sayac.uygulamaN > 3000)
        assertTrue(m >= t - 0.02, "model $m, taban $t")
        assertEquals(sayac, CanliOgrenme.Sayac.oku(sayac.metin()))
    }
}
