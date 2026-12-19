package ayna.cekirdek.modul

import ayna.cekirdek.birlesik.AkisTuru
import ayna.cekirdek.koruma.Korumalar
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Eklenti kuralları (K-29). Yeni modül eklendiğinde bu test kendiliğinden onu da denetler. */
class ModullerTest {
    @Test
    fun kimliklerTekil() {
        assertEquals(Moduller.hepsi.size, Moduller.hepsi.map { it.kimlik }.toSet().size)
    }

    @Test
    fun herOlayTurununTekSahibiVar() {
        for (t in AkisTuru.entries) {
            val sahipler = Moduller.hepsi.filter { t in it.uretir }
            assertEquals(1, sahipler.size, "$t türünün sahibi: ${sahipler.map { it.kimlik }}")
        }
        for (m in Moduller.hepsi) for (t in m.tuketir) assertTrue(Moduller.sahibi(t) != null && Moduller.sahibi(t) != m)
    }

    @Test
    fun internetIzniIsteyenModulYok() {
        val yasak = setOf("android.permission.INTERNET", "android.permission.ACCESS_NETWORK_STATE", "android.permission.ACCESS_FINE_LOCATION", "android.permission.ACCESS_COARSE_LOCATION", "android.permission.READ_CONTACTS", "android.permission.READ_SMS")
        for (m in Moduller.hepsi) for (i in m.izinler) {
            assertTrue(i.android !in yasak, "${m.kimlik} yasak izin istiyor: ${i.android}")
            assertTrue(i.neden.isNotBlank())
        }
    }

    @Test
    fun anlatimlarDoluVeKorumalardanGecer() {
        for (m in Moduller.hepsi) {
            val metinler = listOf(m.ad, m.kisaTanim, m.anlatim.neYapacaksin, m.anlatim.neyiOlcuyor, m.anlatim.ornekSonuc, m.enAzVeri)
            for (x in metinler) {
                assertTrue(x.isNotBlank(), "${m.kimlik} boş metin")
                assertTrue(Korumalar.gecerMi(x), "${m.kimlik}: $x → ${Korumalar.ihlalBul(x)}")
            }
        }
    }
}
