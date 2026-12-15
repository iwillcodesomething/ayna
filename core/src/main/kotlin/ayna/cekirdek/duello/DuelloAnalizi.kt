package ayna.cekirdek.duello

import ayna.cekirdek.analiz.Istatistik
import kotlin.math.abs
import kotlin.math.ln
import kotlin.random.Random

/**
 * M1 analizi: bir alandaki düellolardan hızlı ve rahat güçleri ayrı ayrı tahmin eder,
 * aralarındaki farkı ölçer ve sonuçların ne kadar güvenilir olduğunu söyler.
 */
object DuelloAnalizi {

    /** Bundan azıyla sonuç gösterilmez. */
    const val EN_AZ_DUELLO = 150
    /** Simülasyonda sıralamanın Spearman ≥ 0,85 ile geri bulunduğu düzey (KARARLAR K-21). */
    const val GUVENILIR_DUELLO = 300
    const val OGE_BASINA_EN_AZ = 8
    const val SOL_UYARI_ESIGI = 0.60
    const val ANLAMLILIK = 0.05
    /** Hızlı–rahat farkını aramak için alan başına gereken düello (simülasyon gücü, K-21). */
    const val FARK_ICIN_DUELLO = 600

    data class OgeFarki(
        val ogeId: String,
        val hizliTheta: Double,
        val rahatTheta: Double,
        /** θʰ − θʳ. */
        val fark: Double,
        val altSinir: Double,
        val ustSinir: Double,
        /** Öğe için karıştırma p-değeri. */
        val p: Double = 1.0,
        /** Genel test anlamlıyken %95 bootstrap aralığı sıfırı dışarıda bırakıyor mu. */
        val farkli: Boolean = false,
    )

    data class Sonuc(
        val alan: Alan,
        val gecerliDuello: Int,
        val ayiklanan: Int,
        val yeterli: Boolean,
        /** [GUVENILIR_DUELLO] kadar veri var mı; yoksa sonuçlar "ön izleme" olarak gösterilir. */
        val guvenilir: Boolean,
        val eksikNeden: String?,
        val hizli: Map<String, Double>,
        val rahat: Map<String, Double>,
        /** θʰ ile θʳ arasındaki Spearman ρ. */
        val hizliRahatUyumu: Double,
        /** Modlar aynı olsaydı en büyük öğe farkının bu kadar büyük görülme olasılığı. */
        val farkP: Double,
        /** Genel test (en büyük öğe farkı) [ANLAMLILIK] altında mı. */
        val farkliOgeVar: Boolean,
        val ogeFarklari: List<OgeFarki>,
        val solSecmeOrani: Double,
        val solYanliligiUyarisi: Boolean,
        /** Geçişsiz üçlülerin, yönü belli üç çifti olan üçlülere oranı. */
        val gecissizlikOrani: Double,
        /** |θᵢ − θⱼ| ile log tepki süresi arası Spearman; negatif beklenir. */
        val kararsizlikIliskisi: Double?,
    )

    fun analiz(
        alan: Alan,
        kayitlar: List<DuelloKaydi>,
        bootstrap: Int = 1000,
        karistirma: Int = 199,
        tohum: Int = 7,
    ): Sonuc {
        val ogeler = OgeSeti.alanaGore.getValue(alan).map { it.id }
        val ogeKume = ogeler.toSet()
        val alandaki = kayitlar.filter { it.solId in ogeKume && it.sagId in ogeKume }
        val gecerli = alandaki.filter { it.gecerli }
        val hizliK = gecerli.filter { it.mod == Mod.HIZLI }
        val rahatK = gecerli.filter { it.mod == Mod.RAHAT }

        val hizli = uydur(ogeler, hizliK)
        val rahat = uydur(ogeler, rahatK)
        val rho = Istatistik.spearman(ogeler.map { hizli.getValue(it) }, ogeler.map { rahat.getValue(it) })

        val rastgele = Random(tohum)
        val karisim = karistir(ogeler, gecerli, karistirma, rastgele)
        val farkVar = karisim.genelP < ANLAMLILIK
        // Öğe düzeyindeki aralıklar ancak genel test farkı gösterdiyse yorumlanır; böylece 30 öğe
        // arasında tesadüfen dışarıda kalan aralıklar "fark" diye gösterilmez.
        val ogeFarklari = bootstrapFarklar(ogeler, hizliK, rahatK, hizli, rahat, bootstrap, rastgele)
            .mapIndexed { i, f -> f.copy(p = karisim.ogeP[i], farkli = farkVar && (f.altSinir > 0 || f.ustSinir < 0)) }

        val solOran = if (gecerli.isEmpty()) 0.5 else gecerli.count { it.solSecildi }.toDouble() / gecerli.size
        val sayim = HashMap<String, Int>()
        for (k in gecerli) { sayim.merge(k.solId, 1, Int::plus); sayim.merge(k.sagId, 1, Int::plus) }
        val enAzGorulen = ogeler.minOf { sayim[it] ?: 0 }
        val eksik = when {
            gecerli.size < EN_AZ_DUELLO -> "Bu konuda ${gecerli.size} seçim yaptın. Sonucun kesinleşmesi için $EN_AZ_DUELLO seçim gerekiyor."
            enAzGorulen < OGE_BASINA_EN_AZ -> "Bazı seçenekler sana henüz yeterince çıkmadı; bir iki tur daha oynayınca sonuç kesinleşir."
            else -> null
        }

        val birlesik = uydur(ogeler, gecerli)
        val tepkiler = gecerli.filter { it.tepkiMs != null }
        val kararsizlik = if (tepkiler.size >= 20) {
            Istatistik.spearman(
                tepkiler.map { abs(birlesik.getValue(it.solId) - birlesik.getValue(it.sagId)) },
                tepkiler.map { ln(it.tepkiMs!!.toDouble()) },
            )
        } else null

        return Sonuc(
            alan = alan,
            gecerliDuello = gecerli.size,
            ayiklanan = alandaki.size - gecerli.size,
            yeterli = eksik == null,
            guvenilir = eksik == null && gecerli.size >= GUVENILIR_DUELLO,
            eksikNeden = eksik,
            hizli = hizli,
            rahat = rahat,
            hizliRahatUyumu = rho,
            farkP = karisim.genelP,
            farkliOgeVar = farkVar,
            ogeFarklari = ogeFarklari,
            solSecmeOrani = solOran,
            solYanliligiUyarisi = gecerli.size >= 40 && (solOran > SOL_UYARI_ESIGI || solOran < 1 - SOL_UYARI_ESIGI),
            gecissizlikOrani = gecissizlik(gecerli),
            kararsizlikIliskisi = kararsizlik,
        )
    }

    fun uydur(ogeler: List<String>, kayitlar: List<DuelloKaydi>): Map<String, Double> =
        BradleyTerry.tahmin(ogeler, kayitlar.mapNotNull { k -> k.secilenId?.let { it to k.kaybedenId!! } })

    /**
     * Öğe başına ölçeklenmiş fark: |θʰᵢ − θʳᵢ| / √(4/nʰᵢ + 4/nʳᵢ). Payda, p ≈ 0,5 iken
     * Bradley–Terry varyansının yaklaşık değeridir; doğru p-değerini karıştırma testi verir.
     */
    private fun olcekliFarklar(ogeler: List<String>, h: List<DuelloKaydi>, r: List<DuelloKaydi>): DoubleArray {
        val th = uydur(ogeler, h)
        val tr = uydur(ogeler, r)
        val nh = gorulme(h)
        val nr = gorulme(r)
        return DoubleArray(ogeler.size) { i ->
            val id = ogeler[i]
            abs(th.getValue(id) - tr.getValue(id)) /
                kotlin.math.sqrt(4.0 / ((nh[id] ?: 0) + 1) + 4.0 / ((nr[id] ?: 0) + 1))
        }
    }

    private fun gorulme(k: List<DuelloKaydi>): Map<String, Int> {
        val m = HashMap<String, Int>()
        for (x in k) { m.merge(x.solId, 1, Int::plus); m.merge(x.sagId, 1, Int::plus) }
        return m
    }

    /** Öğe başına karıştırma p-değerleri ve en büyük farka dayalı genel p-değeri. */
    private class KaristirmaSonucu(val genelP: Double, val ogeP: DoubleArray)

    private fun karistir(ogeler: List<String>, kayitlar: List<DuelloKaydi>, deneme: Int, rastgele: Random): KaristirmaSonucu {
        if (kayitlar.size < 20) return KaristirmaSonucu(1.0, DoubleArray(ogeler.size) { 1.0 })
        val modlar = kayitlar.map { it.mod }
        fun olc(etiket: List<Mod>) = olcekliFarklar(
            ogeler,
            kayitlar.filterIndexed { i, _ -> etiket[i] == Mod.HIZLI },
            kayitlar.filterIndexed { i, _ -> etiket[i] == Mod.RAHAT },
        )
        val gozlenen = olc(modlar)
        val gozlenenMax = gozlenen.max()
        val asan = IntArray(ogeler.size)
        var maxAsan = 0
        repeat(deneme) {
            val k = olc(modlar.shuffled(rastgele))
            for (i in k.indices) if (k[i] >= gozlenen[i]) asan[i]++
            if (k.max() >= gozlenenMax) maxAsan++
        }
        return KaristirmaSonucu(
            genelP = (maxAsan + 1.0) / (deneme + 1.0),
            ogeP = DoubleArray(ogeler.size) { (asan[it] + 1.0) / (deneme + 1.0) },
        )
    }

    private fun bootstrapFarklar(
        ogeler: List<String>,
        hizliK: List<DuelloKaydi>,
        rahatK: List<DuelloKaydi>,
        hizli: Map<String, Double>,
        rahat: Map<String, Double>,
        tekrar: Int,
        rastgele: Random,
    ): List<OgeFarki> {
        val ornekler = ogeler.associateWith { DoubleArray(tekrar) }
        if (hizliK.isNotEmpty() && rahatK.isNotEmpty()) {
            for (t in 0 until tekrar) {
                val h = uydur(ogeler, List(hizliK.size) { hizliK[rastgele.nextInt(hizliK.size)] })
                val r = uydur(ogeler, List(rahatK.size) { rahatK[rastgele.nextInt(rahatK.size)] })
                for (id in ogeler) ornekler.getValue(id)[t] = h.getValue(id) - r.getValue(id)
            }
        }
        return ogeler.map { id ->
            val dizi = ornekler.getValue(id).toList()
            OgeFarki(
                ogeId = id,
                hizliTheta = hizli.getValue(id),
                rahatTheta = rahat.getValue(id),
                fark = hizli.getValue(id) - rahat.getValue(id),
                altSinir = Istatistik.yuzdelik(dizi, 0.025),
                ustSinir = Istatistik.yuzdelik(dizi, 0.975),
            )
        }
    }

    /** Çift başına çoğunluk yönüne göre döngülü (A>B>C>A) üçlülerin oranı. */
    fun gecissizlik(kayitlar: List<DuelloKaydi>): Double {
        val net = HashMap<Pair<String, String>, Int>()
        for (k in kayitlar) {
            val kazanan = k.secilenId ?: continue
            val kaybeden = k.kaybedenId!!
            if (kazanan < kaybeden) net.merge(kazanan to kaybeden, 1, Int::plus)
            else net.merge(kaybeden to kazanan, -1, Int::plus)
        }
        // yon(a, b) = +1: a, b'yi yener; -1: b, a'yı yener; 0: belirsiz.
        fun yon(a: String, b: String): Int {
            val v = if (a < b) net[a to b] ?: 0 else -(net[b to a] ?: 0)
            return Integer.signum(v)
        }
        val ogeler = net.keys.flatMap { listOf(it.first, it.second) }.distinct().sorted()
        var toplam = 0
        var dongu = 0
        for (i in ogeler.indices) for (j in i + 1 until ogeler.size) {
            val ab = yon(ogeler[i], ogeler[j]); if (ab == 0) continue
            for (k in j + 1 until ogeler.size) {
                val bc = yon(ogeler[j], ogeler[k]); if (bc == 0) continue
                val ca = yon(ogeler[k], ogeler[i]); if (ca == 0) continue
                toplam++
                if (ab == bc && bc == ca) dongu++
            }
        }
        return if (toplam == 0) 0.0 else dongu.toDouble() / toplam
    }

    /** Beyan edilen ilk 5'in, tahmin edilen sıralamadaki yerleri (1'den başlar). */
    fun beyanKarsilastir(beyan: Beyan, theta: Map<String, Double>): List<Pair<String, Int>> {
        val sira = theta.entries.sortedByDescending { it.value }.map { it.key }
        return beyan.sirali.map { it to (sira.indexOf(it) + 1) }
    }
}
