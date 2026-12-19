package ayna.cekirdek.ses

import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/** Sınamalar ve emülatör testi için üretilmiş ses: belli perdede, belli hece hızında "konuşma" ve aralarda sessizlik. */
object SentetikSes {
    fun uret(
        saniye: Double = 20.0,
        f0: Double = 140.0,
        heceHizi: Double = 4.0,
        genlik: Double = 0.3,
        sessizlikPayi: Double = 0.2,
        gurultu: Double = 0.003,
        tohum: Int = 1,
        hz: Int = SesAnalizi.ORNEKLEME,
    ): FloatArray {
        val r = Random(tohum)
        val n = (saniye * hz).toInt()
        val x = FloatArray(n)
        val bolum = hz * 2 // 2 saniyelik bölümler; her bölümün sonunda sessizlik
        for (i in 0 until n) {
            val t = i.toDouble() / hz
            val bolumIci = (i % bolum).toDouble() / bolum
            val konusuyor = bolumIci < 1 - sessizlikPayi
            // Hece zarfı: heceHizi Hz'de yükselip alçalan genlik.
            val zarf = if (konusuyor) 0.15 + 0.85 * (0.5 - 0.5 * kotlin.math.cos(2 * PI * heceHizi * t)) else 0.0
            val ses = sin(2 * PI * f0 * t) + 0.5 * sin(2 * PI * 2 * f0 * t) + 0.25 * sin(2 * PI * 3 * f0 * t)
            x[i] = (genlik * zarf * ses / 1.75 + gurultu * (r.nextDouble() * 2 - 1)).toFloat()
        }
        return x
    }
}
