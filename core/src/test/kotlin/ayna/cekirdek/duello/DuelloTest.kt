package ayna.cekirdek.duello

import ayna.cekirdek.analiz.Istatistik
import ayna.cekirdek.koruma.Korumalar
import ayna.cekirdek.uretec.SahteDuelloKullanicisi
import java.time.Instant
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class DuelloTest {
    private val t0 = Instant.parse("2025-03-03T19:00:00Z")

    @Test
    fun `oge seti 12 alan ve alan basina 30 oge icerir, hepsi korumalardan gecer`() {
        assertEquals(12, OgeSeti.alanaGore.size)
        OgeSeti.alanaGore.values.forEach { assertEquals(30, it.size) }
        assertEquals(360, OgeSeti.hepsi.map { it.id }.toSet().size)
        OgeSeti.alanaGore.values.forEach { o ->
            assertEquals(30, o.map { it.metin.lowercase() }.toSet().size, "Bir alanda aynı metin iki kez geçmemeli")
        }
        val ihlaller = OgeSeti.hepsi.filterNot { Korumalar.gecerMi(it.metin) }
        assertTrue(ihlaller.isEmpty(), "Korumaya takılan öğeler: $ihlaller")
        OgeSeti.hepsi.forEach { assertTrue(it.emoji.isNotBlank() && it.metin.isNotBlank()) }
    }

    @Test
    fun `gecersiz tepkiler ayiklanir`() {
        fun k(t: Long?, s: String? = "ye01") = DuelloKaydi(t0, Mod.HIZLI, "ye01", "ye02", s, t)
        assertTrue(k(500).gecerli)
        assertFalse(k(150).gecerli)
        assertFalse(k(9_000).gecerli)
        assertFalse(k(null, null).gecerli)
        assertEquals("ye02", k(500).kaybedenId)
    }

    @Test
    fun `bradley terry bilinen sirayi bulur ve yenilmeyen oge sonsuza kacmaz`() {
        val ogeler = listOf("a", "b", "c")
        val k = buildList {
            repeat(8) { add("a" to "b") }; repeat(2) { add("b" to "a") }
            repeat(8) { add("b" to "c") }; repeat(2) { add("c" to "b") }
            repeat(5) { add("a" to "c") }
        }
        val t = BradleyTerry.tahmin(ogeler, k)
        assertTrue(t.getValue("a") > t.getValue("b") && t.getValue("b") > t.getValue("c"))
        assertTrue(t.values.all { it.isFinite() && kotlin.math.abs(it) < 5 })
    }

    @Test
    fun `tur 40 duello, tek alan, yari hizli yari rahat ve turda tekrar eden cift yok`() {
        val p = DuelloPlanlayici()
        val tur = p.turHazirla(emptyList(), Random(3))
        assertEquals(40, tur.size)
        assertEquals(1, tur.map { it.alan }.toSet().size)
        assertEquals(20, tur.count { it.mod == Mod.HIZLI })
        tur.groupBy { it.alan }.values.forEach { d ->
            assertEquals(d.size, d.map { setOf(it.sol.id, it.sag.id) }.toSet().size)
            assertTrue(d.all { it.sol.alan == it.alan && it.sag.alan == it.alan })
        }
    }

    @Test
    fun `planlayici once iki alani hedefe tamamlar ve ayni cifti iki modda da sorar`() {
        val k = SahteDuelloKullanicisi(5).oyna(16)
        val alanBasina = Alan.entries.associateWith { a -> k.count { OgeSeti.kimlige.getValue(it.solId).alan == a } }
        val dolu = alanBasina.filterValues { it >= 300 }
        assertEquals(2, dolu.size, "16 turda iki alan 300 düelloya ulaşmalı: $alanBasina")
        val hizli = k.filter { it.mod == Mod.HIZLI }.map { setOf(it.solId, it.sagId) }.toSet()
        val rahat = k.filter { it.mod == Mod.RAHAT }.map { setOf(it.solId, it.sagId) }.toSet()
        val ortak = hizli.intersect(rahat).size.toDouble() / hizli.size
        assertTrue(ortak > 0.8, "Hızlı sorulan çiftlerin çoğu rahat da sorulmalı, oran $ortak")
        val sol = k.count { it.solId < it.sagId }.toDouble() / k.size
        assertTrue(sol in 0.45..0.55, "Yerler rastgele olmalı, $sol")
    }

    /** Sıralamanın geri bulunması; değerler DEGERLENDIRME.md'ye yazıldı. */
    @Test
    fun `300 duelloda gizli siralama geri bulunur`() {
        val birlesik = mutableListOf<Double>()
        val rahat = mutableListOf<Double>()
        repeat(10) { t ->
            val u = SahteDuelloKullanicisi(100 + t)
            val k = u.oyna(15)
            val alan = Alan.entries.maxBy { a -> k.count { OgeSeti.kimlige.getValue(it.solId).alan == a } }
            val og = SahteDuelloKullanicisi.alanOgeleri(alan)
            val g = k.filter { it.gecerli && it.solId in og }
            assertTrue(g.size >= 280)
            val b = DuelloAnalizi.uydur(og, g)
            val r = DuelloAnalizi.uydur(og, g.filter { it.mod == Mod.RAHAT })
            birlesik += Istatistik.spearman(og.map { b.getValue(it) }, og.map { u.rahatTheta.getValue(it) })
            rahat += Istatistik.spearman(og.map { r.getValue(it) }, og.map { u.rahatTheta.getValue(it) })
        }
        println("Geri bulma (Spearman): iki mod birlikte ort ${birlesik.average()} en düşük ${birlesik.min()}; yalnız rahat ort ${rahat.average()} en düşük ${rahat.min()}")
        assertTrue(birlesik.average() >= 0.85)
        assertTrue(rahat.average() >= 0.75)
    }

    /** Hızlı–rahat farkı: güç ve yanlış alarm; değerler DEGERLENDIRME.md'ye yazıldı. */
    @Test
    fun `600 duelloda eklenen hizli fark bulunur, eklenmeyen fark nadiren bulunur`() {
        var bulunan = 0
        var yanlis = 0
        var ogeYanlis = 0
        val n = 10
        val kayma = Alan.entries.flatMap { SahteDuelloKullanicisi.alanOgeleri(it).take(3) }.associateWith { 2.0 }
        for (t in 1..n) {
            for (ekli in listOf(true, false)) {
                val u = SahteDuelloKullanicisi(200 + t, hizliKayma = if (ekli) kayma else emptyMap())
                val k = u.oyna(30, DuelloPlanlayici(alanHedefi = 600))
                val alan = Alan.entries.maxBy { a -> k.count { OgeSeti.kimlige.getValue(it.solId).alan == a } }
                val s = DuelloAnalizi.analiz(alan, k, bootstrap = 50, karistirma = 99, tohum = t)
                assertTrue(s.gecerliDuello >= 560)
                if (ekli && s.farkliOgeVar) bulunan++
                if (!ekli && s.farkliOgeVar) yanlis++
                if (!ekli) ogeYanlis += s.ogeFarklari.count { it.farkli }
            }
        }
        println("Hızlı–rahat farkı (600 düello, 3 öğede +2): bulunan $bulunan/$n, yanlış alarm $yanlis/$n, yanlış öğe $ogeYanlis/${30 * n}")
        // Ölçülen güç düşük (K-21): 10 denemede 3. Test, bunun daha da düşmediğini denetler.
        assertTrue(bulunan >= 2, "Güç düştü: $bulunan/$n")
        assertTrue(yanlis <= 1, "Yanlış alarm arttı: $yanlis/$n")
    }

    @Test
    fun `sol yanliligi uyarisi yalniz yanlilik varken cikar`() {
        fun uyari(y: Double): Boolean {
            val k = SahteDuelloKullanicisi(9, solYanliligi = y).oyna(10)
            val alan = Alan.entries.maxBy { a -> k.count { OgeSeti.kimlige.getValue(it.solId).alan == a } }
            return DuelloAnalizi.analiz(alan, k, bootstrap = 10, karistirma = 9).solYanliligiUyarisi
        }
        assertTrue(uyari(1.2))
        assertFalse(uyari(0.0))
    }

    @Test
    fun `gecissizlik dongusu sayilir`() {
        fun d(a: String, b: String) = DuelloKaydi(t0, Mod.RAHAT, a, b, a, 900)
        assertEquals(1.0, DuelloAnalizi.gecissizlik(listOf(d("ye01", "ye02"), d("ye02", "ye03"), d("ye03", "ye01"))))
        assertEquals(0.0, DuelloAnalizi.gecissizlik(listOf(d("ye01", "ye02"), d("ye02", "ye03"), d("ye01", "ye03"))))
    }

    @Test
    fun `tutarli kullanicida gecissizlik dusuk, kararsizlikta tepki uzar`() {
        val k = SahteDuelloKullanicisi(11).oyna(15)
        val alan = Alan.entries.maxBy { a -> k.count { OgeSeti.kimlige.getValue(it.solId).alan == a } }
        val s = DuelloAnalizi.analiz(alan, k, bootstrap = 10, karistirma = 9)
        assertTrue(s.gecissizlikOrani < 0.08, "${s.gecissizlikOrani}")
        assertNotNull(s.kararsizlikIliskisi)
        assertTrue(s.kararsizlikIliskisi!! < 0, "Seçenekler birbirine yakınken tepki uzun olmalı")
        assertTrue(s.ayiklanan > 0, "Simülasyondaki istemsiz/dalgın tepkiler ayıklanmalı")
    }

    @Test
    fun `kartlar yetersiz veride nedeni soyler ve hep korumalardan gecer`() {
        val az = SahteDuelloKullanicisi(12).oyna(2)
        val alan = Alan.entries.maxBy { a -> az.count { OgeSeti.kimlige.getValue(it.solId).alan == a } }
        val s = DuelloAnalizi.analiz(alan, az, bootstrap = 10, karistirma = 9)
        assertFalse(s.yeterli)
        assertEquals(listOf(s.eksikNeden!!), DuelloKartlari.uret(s))

        val cok = SahteDuelloKullanicisi(13).oyna(15)
        val a2 = Alan.entries.maxBy { a -> cok.count { OgeSeti.kimlige.getValue(it.solId).alan == a } }
        val s2 = DuelloAnalizi.analiz(a2, cok, bootstrap = 20, karistirma = 19)
        val beyan = Beyan(t0, a2, OgeSeti.alanaGore.getValue(a2).take(5).map { it.id })
        val kartlar = DuelloKartlari.uret(s2, beyan)
        assertTrue(kartlar.size >= 2)
        assertTrue(kartlar.all { Korumalar.gecerMi(it) })
    }
}
