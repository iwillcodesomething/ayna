package ayna.cekirdek.ses

import ayna.cekirdek.birlesik.Bulgular
import ayna.cekirdek.capraz.CaprazDogrulama
import ayna.cekirdek.uretec.SahteHayat
import kotlin.test.Test
import kotlin.test.assertTrue

class SesBulgulariTest {
    @Test
    fun geceEtkisiSestenBulunurVeTelefonRitmiyleBirbiriniDestekler() {
        val g = Bulgular.Girdi(akis = SahteHayat(tohum = 3, gun = 120, sesOlcumu = true).uret(), ofsetDakika = 0)
        val ses = SesBulgulari.hesapla(g)
        ses.forEach { println(it.metin + " | " + it.kanit) }
        assertTrue(ses.any { it.boyut == "gece" && it.yon == 1 })
        val d = CaprazDogrulama.degerlendir(Bulgular.hesapla(g), g).filter { it.bulgu.boyut == "gece" }
        d.forEach { println("[${it.seviye.ad}] ${it.bulgu.metin} — ${it.destekMetni}") }
        assertTrue(d.any { "ses" in it.bulgu.kaynak && it.goster })
        // Telefon ritmi de aynı yönde gece bulgusu verdiyse iki bağımsız kaynak birbirini destekler.
        if (d.any { "kullanim" in it.bulgu.kaynak && it.bulgu.yon == 1 }) assertTrue(d.all { it.seviye == CaprazDogrulama.Seviye.GUCLU })
    }

    @Test
    fun yapisizKisideSesGeceBulgusuYok() {
        for (t in 1..5) {
            val g = Bulgular.Girdi(akis = SahteHayat(tohum = t, gun = 120, yapisiz = true, sesOlcumu = true).uret(), ofsetDakika = 0)
            assertTrue(SesBulgulari.hesapla(g).isEmpty(), "tohum $t")
        }
    }
}
