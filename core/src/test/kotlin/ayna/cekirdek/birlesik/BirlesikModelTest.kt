package ayna.cekirdek.birlesik

import ayna.cekirdek.uretec.SahteHayat
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Birleşik modelin ölçülebilir hedefleri (K-26). Sayılar ANALIZ-YONTEMLERI.md'deki tabloyla aynı çalışmadan gelir.
 */
class BirlesikModelTest {

    private fun calistir(h: SahteHayat) = Degerlendirme.calistir(h.uret()).also { println(it.metin()) }

    @Test
    fun yapiliKisideSonrakiUygulamadaEnIyiTabanCizgisiniGecer() {
        for (tohum in listOf(3, 11)) {
            val r = calistir(SahteHayat(tohum = tohum, gun = 84))
            val m = r.uygulama.getValue(Degerlendirme.MODEL)
            val t = r.enIyiTabanUygulama().value
            assertTrue(m.ilk1 >= t.ilk1 + 0.05, "ilk 1: model ${m.ilk1}, en iyi taban ${t.ilk1}")
            assertTrue(m.ortTersSira > t.ortTersSira, "1/sıra: model ${m.ortTersSira}, taban ${t.ortTersSira}")
            // Düello: model en az Bradley–Terry kadar iyi olmalı (geniş kısım odur); bozmamalı.
            val d = r.duello.getValue(Degerlendirme.MODEL)
            val bt = r.enIyiTabanDuello().value
            assertTrue(d.logKayip <= bt.logKayip + 0.015, "düello log kayıp: model ${d.logKayip}, taban ${bt.logKayip}")
            // Sonraki olaya süre.
            assertTrue(r.sureHatasi.getValue(Degerlendirme.MODEL) < r.sureHatasi.getValue("Ortanca (tür × saat)"))
        }
    }

    @Test
    fun yapisizKisideSahteUstunlukUretmez() {
        val r = calistir(SahteHayat(tohum = 3, gun = 84, yapisiz = true))
        val m = r.uygulama.getValue(Degerlendirme.MODEL)
        val t = r.enIyiTabanUygulama().value
        // Yakalanacak zincir yokken model taban çizgisinin belirgin altına düşmemeli ve uydurma üstünlük göstermemeli.
        assertTrue(m.ilk1 >= t.ilk1 - 0.02, "model ${m.ilk1}, taban ${t.ilk1}")
        assertTrue(m.ilk1 <= t.ilk1 + 0.04, "yapısız kişide beklenmedik büyük üstünlük: model ${m.ilk1}, taban ${t.ilk1}")
    }

    @Test
    fun rastgeleSecendeDuelloTahminiSansDuzeyindeKalir() {
        val r = calistir(SahteHayat(tohum = 4, gun = 84, rastgeleSecen = true))
        val d = r.duello.getValue(Degerlendirme.MODEL)
        assertTrue(d.dogruluk in 0.42..0.58, "rastgele seçende doğruluk ${d.dogruluk}")
    }

    @Test
    fun kaydedilipYuklenenModelAyniTahminiVerir() {
        val olaylar = SahteHayat(tohum = 2, gun = 10).uret()
        val a = AynaModeli(AynaModeli.Ayar(ofsetDakika = 0))
        for (o in olaylar) a.isle(o)
        a.bosalt()
        val veri = a.disaAktar()
        val b = AynaModeli(AynaModeli.Ayar(ofsetDakika = 0))
        b.iceAktar(veri)
        val t = olaylar.last().zamanMs + 60_000
        assertEquals(a.sonrakiUygulama(t), b.sonrakiUygulama(t))
        val d = olaylar.first { it.tur == AkisTuru.DUELLO }
        assertEquals(a.duelloOlasiligi(d.oge!!, d.karsi!!, true, t), b.duelloOlasiligi(d.oge, d.karsi, true, t), 1e-12)
        // Yüklenen model kaldığı yerden öğrenmeye devam edebilir.
        val sonraki = SahteHayat(tohum = 2, gun = 12).uret().filter { it.zamanMs > olaylar.last().zamanMs }
        for (o in sonraki) b.isle(o)
    }

    @Test
    fun ogrenmeEgitimKaybiniDusurur() {
        val olaylar = SahteHayat(tohum = 5, gun = 21).uret()
        fun ortalamaIlk1(epok: Int): Double {
            val m = AynaModeli(AynaModeli.Ayar(ofsetDakika = 0))
            var son = 0.0
            repeat(epok) {
                m.durumuSifirla()
                var n = 0; var h = 0
                for (o in olaylar) { val p = m.isle(o); p.uygulamaSirasi?.let { n++; if (it == 1) h++ } }
                m.bosalt()
                son = h.toDouble() / n
            }
            return son
        }
        assertTrue(ortalamaIlk1(4) > ortalamaIlk1(1) + 0.05)
    }
}
