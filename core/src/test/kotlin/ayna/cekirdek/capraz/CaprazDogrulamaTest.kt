package ayna.cekirdek.capraz

import ayna.cekirdek.birlesik.Bulgular
import ayna.cekirdek.uretec.SahteHayat
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CaprazDogrulamaTest {
    private fun girdi(h: SahteHayat) = Bulgular.Girdi(akis = h.uret(), ofsetDakika = 0)

    @Test
    fun ekilenZincirlerIkiYaridaDaTekrarEder() {
        val g = girdi(SahteHayat(tohum = 3, gun = 84))
        val d = CaprazDogrulama.degerlendir(Bulgular.hesapla(g), g)
        d.forEach { println("[${it.seviye.ad}] ${it.bulgu.metin} — ${it.destekMetni}") }
        val zincir = d.filter { it.bulgu.tur == Bulgular.Tur.OTOMATIK_ZINCIR }
        assertTrue(zincir.isNotEmpty())
        assertTrue(zincir.count { it.seviye == CaprazDogrulama.Seviye.GUCLU } * 2 >= zincir.size, "zincirlerin çoğu güçlü olmalı")
    }

    @Test
    fun yapisizKisideGucluBulguCikmaz() {
        var guclu = 0
        var toplam = 0
        for (t in 1..8) {
            val g = girdi(SahteHayat(tohum = t, gun = 56, yapisiz = true))
            val d = CaprazDogrulama.degerlendir(Bulgular.hesapla(g), g)
            toplam += d.size
            guclu += d.count { it.seviye == CaprazDogrulama.Seviye.GUCLU && it.bulgu.tur != Bulgular.Tur.SAAT_ALISKANLIGI }
            d.filter { it.goster }.forEach { println("(yapısız $t) [${it.seviye.ad}] ${it.bulgu.metin}") }
        }
        // Yapısız kişinin uygulama sıklığı saate göre değişir (bu gerçek bir düzen); zincir, gece ve kayma çıkmamalı.
        assertTrue(guclu <= 1, "yapısız kişide $guclu güçlü bulgu ($toplam bulgu içinde)")
    }

    @Test
    fun celisenBulgularGosterilmezBagimsizDestekGucluYapar() {
        val g = Bulgular.Girdi(akis = emptyList())
        fun b(k: String, yon: Int, kaynak: String) = Bulgular.Bulgu(k, Bulgular.Tur.GECE_ERTESI_GUN, "x", emptyList(), 0.8, boyut = "gece", yon = yon, kaynak = setOf(kaynak))
        val celiski = CaprazDogrulama.degerlendir(listOf(b("a", 1, "kullanim"), b("b", -1, "ses")), g)
        assertTrue(celiski.none { it.goster })
        val destek = CaprazDogrulama.degerlendir(listOf(b("a", 1, "kullanim"), b("b", 1, "ses")), g)
        assertEquals(listOf(CaprazDogrulama.Seviye.GUCLU, CaprazDogrulama.Seviye.GUCLU), destek.map { it.seviye })
        // Aynı ham kaynaktan iki bulgu bağımsız sayılmaz (K4).
        val ayniKaynak = CaprazDogrulama.degerlendir(listOf(b("a", 1, "kullanim"), b("b", 1, "kullanim")), g)
        assertTrue(ayniKaynak.all { it.destekMetni.startsWith("Haftaları") })
    }
}
