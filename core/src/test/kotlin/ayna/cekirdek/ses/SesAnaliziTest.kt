package ayna.cekirdek.ses

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class SesAnaliziTest {
    @Test
    fun perdeUcHertzIcindeBulunur() {
        for (f0 in listOf(95.0, 140.0, 210.0, 300.0)) {
            val o = SesAnalizi.olc(SentetikSes.uret(f0 = f0))
            println("f0=$f0 → ${o.f0Hz}, hız=${o.heceHizi}, duraklama=${o.duraklamaPayi}, enerji=${o.enerjiDb}")
            assertNotNull(o.f0Hz)
            assertTrue(abs(o.f0Hz!! - f0) <= 3.0, "beklenen $f0, bulunan ${o.f0Hz}")
        }
    }

    @Test
    fun konusmaHiziVeDuraklamaPayiYakalanir() {
        val yavas = SesAnalizi.olc(SentetikSes.uret(heceHizi = 3.0))
        val hizli = SesAnalizi.olc(SentetikSes.uret(heceHizi = 6.0))
        assertTrue(abs(yavas.heceHizi - 3.0) < 0.8, "yavaş: ${yavas.heceHizi}")
        assertTrue(abs(hizli.heceHizi - 6.0) < 1.2, "hızlı: ${hizli.heceHizi}")
        val az = SesAnalizi.olc(SentetikSes.uret(sessizlikPayi = 0.1))
        val cok = SesAnalizi.olc(SentetikSes.uret(sessizlikPayi = 0.4))
        assertTrue(cok.duraklamaPayi > az.duraklamaPayi + 0.15, "duraklama: ${az.duraklamaPayi} / ${cok.duraklamaPayi}")
    }

    @Test
    fun yuksekSesDahaYuksekEnerjiSessizlikteKonusmaYok() {
        val alcak = SesAnalizi.olc(SentetikSes.uret(genlik = 0.05))
        val yuksek = SesAnalizi.olc(SentetikSes.uret(genlik = 0.4))
        assertTrue(yuksek.enerjiDb > alcak.enerjiDb + 15, "${alcak.enerjiDb} / ${yuksek.enerjiDb}")
        val sessiz = SesAnalizi.olc(SentetikSes.uret(genlik = 0.0, gurultu = 0.002))
        println("sessiz: $sessiz")
        assertFalse(sessiz.yeterli)
    }

    @Test
    fun saglamZ() {
        val taban = listOf(-30.0, -31.0, -29.0, -30.5, -29.5, -30.0)
        assertEquals(0.0, SesAnalizi.saglamZ(-30.0, taban))
        assertTrue(SesAnalizi.saglamZ(-20.0, taban)!! > 3)
        assertEquals(null, SesAnalizi.saglamZ(-20.0, taban.take(3)))
    }
}
