package ayna.cekirdek.uretec

import ayna.cekirdek.duello.Alan
import ayna.cekirdek.duello.DuelloKaydi
import ayna.cekirdek.duello.DuelloPlanlayici
import ayna.cekirdek.duello.Mod
import ayna.cekirdek.duello.OgeSeti
import java.time.Duration
import java.time.Instant
import kotlin.math.abs
import kotlin.math.exp
import kotlin.random.Random

/**
 * Bilinen gizli değerlerle düello oynayan sahte kullanıcı. Analizin bu değerleri
 * geri bulup bulamadığını sınamak için kullanılır.
 */
class SahteDuelloKullanicisi(
    tohum: Int,
    /** Rahat moddaki gerçek θ'nın standart sapması. */
    private val yayilim: Double = 1.2,
    /** Hızlı modda θ'sı kaydırılacak öğeler (öğe kimliği → kayma). */
    val hizliKayma: Map<String, Double> = emptyMap(),
    /** Sol seçeneğe eklenen yanlılık (logit birimi). */
    private val solYanliligi: Double = 0.0,
) {
    private val r = Random(tohum)
    val rahatTheta: Map<String, Double> = OgeSeti.hepsi.associate { it.id to gauss() * yayilim }
    val hizliTheta: Map<String, Double> = rahatTheta.mapValues { (id, t) -> t + (hizliKayma[id] ?: 0.0) }

    private fun gauss(): Double {
        val u1 = r.nextDouble().coerceAtLeast(1e-12)
        val u2 = r.nextDouble()
        return kotlin.math.sqrt(-2.0 * kotlin.math.ln(u1)) * kotlin.math.cos(2 * Math.PI * u2)
    }

    /** [gun] tur oynar; her tur [DuelloPlanlayici] ile hazırlanır. */
    fun oyna(gun: Int, planlayici: DuelloPlanlayici = DuelloPlanlayici(), baslangic: Instant = Instant.parse("2025-03-03T19:00:00Z")): List<DuelloKaydi> {
        val kayitlar = mutableListOf<DuelloKaydi>()
        for (g in 0 until gun) {
            var an = baslangic.plus(Duration.ofDays(g.toLong()))
            for (p in planlayici.turHazirla(kayitlar, r)) {
                val theta = if (p.mod == Mod.HIZLI) hizliTheta else rahatTheta
                val fark = theta.getValue(p.sol.id) - theta.getValue(p.sag.id) + solYanliligi
                val solOlasilik = 1.0 / (1.0 + exp(-fark))
                val secilen = if (r.nextDouble() < solOlasilik) p.sol else p.sag
                // Tepki süresi: log-normal, seçenekler yakınken daha uzun; hızlı mod daha kısa.
                val taban = if (p.mod == Mod.HIZLI) 650.0 else 1300.0
                val ort = kotlin.math.ln(taban) + 0.35 * exp(-abs(fark))
                var tepki = exp(ort + 0.35 * gauss()).toLong()
                // Ara sıra istemsiz dokunuş ya da dalgınlık.
                when (r.nextInt(100)) {
                    0 -> tepki = 120
                    1 -> tepki = 12_000
                }
                kayitlar += planlayici.kaydet(p, an, secilen, tepki)
                an = an.plusMillis(tepki + 700)
            }
        }
        return kayitlar
    }

    companion object {
        fun alanOgeleri(alan: Alan) = OgeSeti.alanaGore.getValue(alan).map { it.id }
    }
}
