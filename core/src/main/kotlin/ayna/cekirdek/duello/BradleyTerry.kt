package ayna.cekirdek.duello

import kotlin.math.abs
import kotlin.math.ln

/**
 * Bradley–Terry modeli: P(i, j'ye tercih edilir) = pᵢ / (pᵢ + pⱼ), θ = ln p.
 *
 * Tahmin, Hunter'ın (2004) MM algoritmasıyla yapılır. Az veriyle uç değerler çıkmasın diye
 * her öğe, gücü 1 (θ = 0) olan sanal bir referans öğeye karşı [onsel] kadar kazanmış ve
 * [onsel] kadar kaybetmiş sayılır. Bu, θ'yı 0'a doğru çeken bir önseldir ve ölçeği sabitler.
 */
object BradleyTerry {

    fun tahmin(
        ogeler: Collection<String>,
        /** (kazanan, kaybeden) çiftleri. */
        karsilastirmalar: List<Pair<String, String>>,
        onsel: Double = 1.0,
        enCokTur: Int = 2000,
        tolerans: Double = 1e-9,
    ): Map<String, Double> {
        val kimlik = ogeler.toList()
        val indeks = kimlik.withIndex().associate { (i, id) -> id to i }
        val n = kimlik.size
        if (n == 0) return emptyMap()
        val kazanma = DoubleArray(n) { onsel }
        // eslesme[i] = (rakip indeksi -> karşılaşma sayısı)
        val eslesme = Array(n) { HashMap<Int, Int>() }
        for ((k, y) in karsilastirmalar) {
            val a = indeks[k] ?: continue
            val b = indeks[y] ?: continue
            kazanma[a] += 1.0
            eslesme[a].merge(b, 1, Int::plus)
            eslesme[b].merge(a, 1, Int::plus)
        }
        var p = DoubleArray(n) { 1.0 }
        repeat(enCokTur) {
            val yeni = DoubleArray(n)
            var enBuyukDegisim = 0.0
            for (i in 0 until n) {
                var payda = 2.0 * onsel / (p[i] + 1.0)
                for ((j, sayi) in eslesme[i]) payda += sayi / (p[i] + p[j])
                yeni[i] = kazanma[i] / payda
                enBuyukDegisim = maxOf(enBuyukDegisim, abs(ln(yeni[i]) - ln(p[i])))
            }
            p = yeni
            if (enBuyukDegisim < tolerans) return kimlik.withIndex().associate { (i, id) -> id to ln(p[i]) }
        }
        return kimlik.withIndex().associate { (i, id) -> id to ln(p[i]) }
    }

    fun olasilik(thetaI: Double, thetaJ: Double): Double = 1.0 / (1.0 + kotlin.math.exp(thetaJ - thetaI))
}
