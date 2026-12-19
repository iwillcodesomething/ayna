package ayna.cekirdek.capraz

import ayna.cekirdek.birlesik.AkisOlayi
import ayna.cekirdek.birlesik.Bulgular

/**
 * Çapraz doğrulama katmanı (ANALIZ-YONTEMLERI, "Çapraz doğrulama katmanı"; K-31).
 *
 * Bir bulgunun ekrana çıkması için tek başına anlamlı olması yetmez:
 *  - **Kararlılık (K7):** Bulgu, verinin tek ve çift haftalarında ayrı ayrı yeniden hesaplanır. İki yarıda da aynı yönde
 *    çıkıyorsa kararlıdır, birinde çıkıyorsa kısmen, hiçbirinde çıkmıyorsa tesadüf olabilir.
 *  - **Bağımsız destek (K1, K4):** Aynı boyutta başka ham kaynaktan (örnek: kullanım kayıtları ve ses ölçümü) gelen ve
 *    aynı yönü gösteren bulgu varsa destek sayılır. Aynı ham kaynaktan türeyen iki bulgu bağımsız sayılmaz.
 *  - **Çelişki (K2):** Aynı boyutta ters yönlü iki bulgu varsa ikisi de gösterilmez.
 *
 * Düzey: Güçlü = iki yarıda da tekrar ediyor ya da bağımsız destek var; Olası = bir yarıda tekrar ediyor ya da yarılara
 * bölünemeyen ama kendi sınamasını geçen bulgu; Zayıf = gösterilmez.
 */
object CaprazDogrulama {

    enum class Seviye(val ad: String) { GUCLU("Güçlü"), OLASI("Olası"), ZAYIF("Zayıf") }

    data class Degerlendirilmis(val bulgu: Bulgular.Bulgu, val seviye: Seviye, val destekMetni: String) {
        val goster: Boolean get() = seviye != Seviye.ZAYIF
    }

    private const val HAFTA_MS = 7L * 86_400_000

    fun degerlendir(bulgular: List<Bulgular.Bulgu>, g: Bulgular.Girdi): List<Degerlendirilmis> {
        val tek = g.akis.filter { Math.floorDiv(it.zamanMs, HAFTA_MS) % 2 == 0L }
        val cift = g.akis.filter { Math.floorDiv(it.zamanMs, HAFTA_MS) % 2 != 0L }
        val onbellek = HashMap<Pair<Bulgular.Tur, Int>, List<Bulgular.Bulgu>?>()
        fun yariHesapla(tur: Bulgular.Tur, i: Int): List<Bulgular.Bulgu>? = onbellek.getOrPut(tur to i) {
            val akis: List<AkisOlayi> = if (i == 0) tek else cift
            val gy = g.copy(akis = akis)
            when (tur) {
                Bulgular.Tur.OTOMATIK_ZINCIR -> Bulgular.otomatikZincirler(gy, enCok = Int.MAX_VALUE)
                Bulgular.Tur.SAAT_ALISKANLIGI -> Bulgular.saatAliskanliklari(gy, enCok = Int.MAX_VALUE)
                Bulgular.Tur.GECE_ERTESI_GUN -> Bulgular.geceErtesiGun(gy)
                // Kayma zamanın kendisidir, haftalara bölünemez; düello bulguları kendi karıştırma sınamasıyla gelir.
                else -> null
            }
        }
        fun yari(b: Bulgular.Bulgu, i: Int): List<Bulgular.Bulgu>? {
            // Haftalara bölme yalnızca telefon kullanımından gelen bulgular için tanımlı.
            if (b.kaynak != setOf("kullanim")) return null
            return yariHesapla(b.tur, i)
        }

        // Çelişkiler: aynı boyutta ters yön.
        val celisen = HashSet<String>()
        for ((boyut, l) in bulgular.filter { it.boyut.isNotEmpty() && it.yon != 0 }.groupBy { it.boyut }) {
            if (l.any { it.yon > 0 } && l.any { it.yon < 0 }) celisen += boyut
        }

        return bulgular.map { b ->
            if (b.boyut in celisen) return@map Degerlendirilmis(b, Seviye.ZAYIF, "Verilerin bu konuda çelişiyor; daha fazla veri gerekiyor.")
            val destek = bulgular.filter { o ->
                o !== b && o.boyut == b.boyut && b.boyut.isNotEmpty() && o.yon == b.yon && o.kaynak.intersect(b.kaynak).isEmpty()
            }
            val tekrar = (0..1).map { i -> yari(b, i)?.any { it.boyut == b.boyut && it.yon == b.yon } }
            val bolunebilir = tekrar.all { it != null }
            val kac = tekrar.count { it == true }
            val destekMetni = destek.flatMap { it.kaynak }.distinct().joinToString(", ") { kaynakAdi(it) }
            when {
                destek.isNotEmpty() -> Degerlendirilmis(b, Seviye.GUCLU, "Başka bir ölçüm de aynı yönü gösteriyor ($destekMetni).")
                bolunebilir && kac == 2 -> Degerlendirilmis(b, Seviye.GUCLU, "Haftaları ikiye bölünce iki yarıda da ayrı ayrı çıkıyor.")
                bolunebilir && kac == 1 -> Degerlendirilmis(b, Seviye.OLASI, "Haftaları ikiye bölünce yalnızca bir yarıda çıkıyor; olası.")
                bolunebilir -> Degerlendirilmis(b, Seviye.ZAYIF, "Haftaları ikiye bölünce iki yarıda da çıkmıyor.")
                b.guven >= 0.9 -> Degerlendirilmis(b, Seviye.GUCLU, "Kendi sınamasında güçlü; tek kaynak (${b.kaynak.joinToString(", ") { kaynakAdi(it) }}).")
                else -> Degerlendirilmis(b, Seviye.OLASI, "Tek kaynak (${b.kaynak.joinToString(", ") { kaynakAdi(it) }}); olası.")
            }
        }
    }

    fun kaynakAdi(k: String) = when (k) {
        "kullanim" -> "telefon kullanımı"
        "duello" -> "düello seçimleri"
        "beyan" -> "söylediğin ilk 5"
        "foto" -> "galeri"
        "yazi" -> "serbest yazı"
        "ses" -> "ses ölçümü"
        else -> k
    }
}
