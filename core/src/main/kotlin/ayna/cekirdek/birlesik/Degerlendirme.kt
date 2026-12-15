package ayna.cekirdek.birlesik

import kotlin.math.abs
import kotlin.math.ln

/**
 * Birleşik modeli taban çizgileriyle aynı koşulda karşılaştırır (K-26).
 *
 * Akış zamana göre ikiye bölünür: ilk kısım eğitim, son kısım sınama. Sınamada her olay, olmadan önce
 * tahmin edilir ve ancak sonra modele ve taban çizgilerine öğretilir (ileriye dönük, "prequential").
 * Gelecekten sızıntı yoktur; model de taban çizgileri de çevrimiçi güncellenir.
 */
object Degerlendirme {

    data class UygulamaSonucu(val ilk1: Double, val ilk3: Double, val ortTersSira: Double, val n: Int)
    data class DuelloSonucu(val dogruluk: Double, val logKayip: Double, val n: Int)

    data class Rapor(
        val uygulama: Map<String, UygulamaSonucu>,
        val duello: Map<String, DuelloSonucu>,
        val sureHatasi: Map<String, Double>,
        val egitimOlay: Int,
        val sinamaOlay: Int,
    ) {
        fun enIyiTabanUygulama() = uygulama.filterKeys { it != MODEL }.maxBy { it.value.ilk1 }
        fun enIyiTabanDuello() = duello.filterKeys { it != MODEL }.minBy { it.value.logKayip }

        fun metin(): String = buildString {
            appendLine("Eğitim $egitimOlay olay, sınama $sinamaOlay olay.")
            appendLine("Sonraki uygulama (ilk 1 / ilk 3 / ort. 1/sıra):")
            for ((k, v) in uygulama) appendLine("  %-28s %.3f  %.3f  %.3f  (n=%d)".format(k, v.ilk1, v.ilk3, v.ortTersSira, v.n))
            appendLine("Düello seçimi (doğruluk / log kayıp):")
            for ((k, v) in duello) appendLine("  %-28s %.3f  %.4f  (n=%d)".format(k, v.dogruluk, v.logKayip, v.n))
            appendLine("Sonraki olaya süre, log saniye ortalama mutlak hata:")
            for ((k, v) in sureHatasi) appendLine("  %-28s %.3f".format(k, v))
        }
    }

    const val MODEL = "Ayna birleşik model"

    fun calistir(
        olaylar: List<AkisOlayi>,
        egitimOrani: Double = 0.7,
        epok: Int = 6,
        ayar: AynaModeli.Ayar = AynaModeli.Ayar(ofsetDakika = 0),
        tohum: Int = 1,
    ): Rapor {
        val sirali = olaylar.sortedBy { it.zamanMs }
        val kes = (sirali.size * egitimOrani).toInt()
        val egitim = sirali.subList(0, kes)
        val sinama = sirali.subList(kes, sirali.size)
        val model = AynaModeli(ayar, tohum)
        repeat(epok) {
            model.durumuSifirla()
            for (o in egitim) model.isle(o)
            model.bosalt()
        }
        val taban = TabanCizgileri(ayar.ofsetDakika)
        for (o in egitim) taban.ogren(o)

        val uyg = HashMap<String, DoubleArray>() // ilk1, ilk3, ters, n
        val duel = HashMap<String, DoubleArray>() // dogru, kayip, n
        val sure = HashMap<String, DoubleArray>() // hata, n
        fun u(k: String, i1: Double, i3: Double, t: Double) = uyg.getOrPut(k) { DoubleArray(4) }.let { it[0] += i1; it[1] += i3; it[2] += t; it[3]++ }
        fun d(k: String, p: Double) = duel.getOrPut(k) { DoubleArray(3) }.let {
            it[0] += if (p > 0.5) 1.0 else if (p == 0.5) 0.5 else 0.0
            it[1] += -ln(p.coerceIn(1e-6, 1 - 1e-6)); it[2]++
        }
        fun s(k: String, e: Double) = sure.getOrPut(k) { DoubleArray(2) }.let { it[0] += e; it[1]++ }

        for (o in sinama) {
            val tabanUyg = if (o.tur == AkisTuru.UYGULAMA) taban.uygulamaSirasi(o) else null
            val tabanDuel = if (o.tur == AkisTuru.DUELLO) taban.duelloOlasiligi(o) else null
            val tabanSure = taban.sureTahmini(o)
            val m = model.isle(o)
            // Yalnızca hem modelin hem taban çizgilerinin tanıdığı uygulamalar karşılaştırılır.
            if (tabanUyg != null && m.uygulamaSirasi != null) {
                val r = m.uygulamaSirasi
                u(MODEL, if (r == 1) 1.0 else 0.0, if (r <= 3) 1.0 else 0.0, 1.0 / r)
                for ((k, v) in tabanUyg) u(k.ad, v.ilk1, v.ilk3, v.ters)
            }
            if (tabanDuel != null && m.duelloOlasiligi != null) {
                d(MODEL, m.duelloOlasiligi)
                for ((k, v) in tabanDuel) d(k.ad, v)
            }
            if (tabanSure != null && m.sureTahmin != null && m.sureGercek != null) {
                s(MODEL, abs(m.sureTahmin - m.sureGercek))
                s("Ortanca (tür × saat)", abs(tabanSure - m.sureGercek))
            }
            taban.ogren(o)
        }
        return Rapor(
            uygulama = uyg.mapValues { (_, v) -> UygulamaSonucu(v[0] / v[3], v[1] / v[3], v[2] / v[3], v[3].toInt()) },
            duello = duel.mapValues { (_, v) -> DuelloSonucu(v[0] / v[2], v[1] / v[2], v[2].toInt()) },
            sureHatasi = sure.mapValues { (_, v) -> v[0] / v[1] },
            egitimOlay = egitim.size,
            sinamaOlay = sinama.size,
        )
    }
}
