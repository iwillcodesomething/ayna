package ayna.cekirdek.analiz

/** Ortak istatistik araçları. */
object Istatistik {

    /** Sıra (eşitlerde ortalama sıra), 1'den başlar. */
    fun siralar(degerler: List<Double>): DoubleArray {
        val sirali = degerler.indices.sortedBy { degerler[it] }
        val sonuc = DoubleArray(degerler.size)
        var i = 0
        while (i < sirali.size) {
            var j = i
            while (j + 1 < sirali.size && degerler[sirali[j + 1]] == degerler[sirali[i]]) j++
            val ort = (i + j) / 2.0 + 1.0
            for (k in i..j) sonuc[sirali[k]] = ort
            i = j + 1
        }
        return sonuc
    }

    fun pearson(x: DoubleArray, y: DoubleArray): Double {
        require(x.size == y.size && x.size >= 2)
        val mx = x.average()
        val my = y.average()
        var sxy = 0.0
        var sxx = 0.0
        var syy = 0.0
        for (i in x.indices) {
            sxy += (x[i] - mx) * (y[i] - my)
            sxx += (x[i] - mx) * (x[i] - mx)
            syy += (y[i] - my) * (y[i] - my)
        }
        return if (sxx == 0.0 || syy == 0.0) 0.0 else sxy / kotlin.math.sqrt(sxx * syy)
    }

    /** Spearman sıra korelasyonu. */
    fun spearman(x: List<Double>, y: List<Double>): Double = pearson(siralar(x), siralar(y))

    /** Yüzdelik (doğrusal ara değerleme), q 0–1. */
    fun yuzdelik(degerler: List<Double>, q: Double): Double {
        require(degerler.isNotEmpty())
        val s = degerler.sorted()
        val konum = q * (s.size - 1)
        val alt = konum.toInt()
        val ust = minOf(alt + 1, s.size - 1)
        return s[alt] + (s[ust] - s[alt]) * (konum - alt)
    }

    /** Benjamini–Hochberg: q düzeyinde reddedilen hipotezlerin indeksleri. */
    fun benjaminiHochberg(p: List<Double>, q: Double): Set<Int> {
        val sirali = p.indices.sortedBy { p[it] }
        var son = -1
        for ((k, i) in sirali.withIndex()) if (p[i] <= q * (k + 1) / p.size) son = k
        return sirali.take(son + 1).toSet()
    }
}
