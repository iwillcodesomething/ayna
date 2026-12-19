package ayna.cekirdek.yazi

import ayna.cekirdek.birlesik.AkisTuru
import ayna.cekirdek.birlesik.Bulgular
import kotlin.math.abs
import kotlin.math.sqrt

/** Serbest yazı modülünün (M5) bulguları: konu kayması ve gece–yazma hızı bağı. */
object YaziBulgulari {

    fun hesapla(g: Bulgular.Girdi): List<Bulgular.Bulgu> =
        konuKaymasi(g) + Bulgular.olcumVeGece(g, AkisTuru.YAZI, "yazi", "yazma hızın")

    /**
     * Son 14 gündeki yazılarda her konunun geçme oranı ile önceki 14 gününki: iki oran z sınaması, Benjamini–Hochberg %5.
     * Her dönemde en az 7 yazı gerekir. Yazı sayısı, aynı dakikadaki konu olaylarının bir yazı sayılmasıyla bulunur.
     */
    fun konuKaymasi(g: Bulgular.Girdi, pencereGun: Int = 14): List<Bulgular.Bulgu> {
        val gun = 86_400_000L
        val yazilar = g.akis.filter { it.tur == AkisTuru.YAZI && it.oge != null }
            .groupBy { it.zamanMs / 60_000 }.values.map { l -> l.first().zamanMs to l.mapNotNull { it.oge }.toSet() }
        val son = yazilar.filter { it.first > g.simdiMs - pencereGun * gun }
        val once = yazilar.filter { it.first in (g.simdiMs - 2 * pencereGun * gun)..(g.simdiMs - pencereGun * gun) }
        if (son.size < 7 || once.size < 7) return emptyList()
        val adaylar = ArrayList<Triple<String, Double, Double>>()
        for (k in (son.flatMap { it.second } + once.flatMap { it.second }).toSet()) {
            val a = son.count { k in it.second }; val b = once.count { k in it.second }
            val p1 = a.toDouble() / son.size; val p0 = b.toDouble() / once.size
            val p = (a + b).toDouble() / (son.size + once.size)
            val se = sqrt(p * (1 - p) * (1.0 / son.size + 1.0 / once.size))
            if (se == 0.0) continue
            val z = (p1 - p0) / se
            adaylar += Triple(k, z, Bulgular.iki_yonlu_p(z))
        }
        val sirali = adaylar.sortedBy { it.third }
        var esik = -1
        for (i in sirali.indices) if (sirali[i].third <= 0.05 * (i + 1) / sirali.size) esik = i
        return sirali.take(esik + 1).mapNotNull { (k, z, p) ->
            val p1 = son.count { k in it.second }.toDouble() / son.size
            val p0 = once.count { k in it.second }.toDouble() / once.size
            if (abs(p1 - p0) < 0.15) return@mapNotNull null
            Bulgular.Bulgu(
                Bulgular.kimlik("yazi-kayma", k, if (z > 0) "+" else "-", (g.simdiMs / (7 * gun)).toString()), Bulgular.Tur.KAYMA,
                "Son $pencereGun günde yazılarında '${YaziAnalizi.ad(k)}' konusu ${if (z > 0) "daha sık" else "daha seyrek"} geçiyor (yazıların ${Bulgular.yuzde(p0)} kadarından ${Bulgular.yuzde(p1)} kadarına).",
                listOf(
                    "Önceki $pencereGun gün: ${once.size} yazının ${once.count { k in it.second }} tanesinde; son $pencereGun gün: ${son.size} yazının ${son.count { k in it.second }} tanesinde.",
                    "Yazıların saklanmaz; yalnızca hangi konunun geçtiği kaydedilir.",
                ),
                guven = (1 - p * sirali.size).coerceIn(0.5, 0.99),
                boyut = "yazi-konu:$k", yon = if (z > 0) 1 else -1, kaynak = setOf("yazi"),
            )
        }.take(3)
    }
}
