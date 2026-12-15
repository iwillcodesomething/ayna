package ayna.cekirdek.duello

import ayna.cekirdek.koruma.Korumalar

/** Analiz sonucunu kullanıcıya gösterilecek kısa Türkçe cümlelere çevirir. */
object DuelloKartlari {

    fun uret(s: DuelloAnalizi.Sonuc, beyan: Beyan? = null): List<String> {
        if (!s.yeterli) return listOfNotNull(s.eksikNeden)
        val kartlar = mutableListOf<String>()
        if (!s.guvenilir) {
            kartlar += "Ön izleme: ${s.alan.ad} alanında ${s.gecerliDuello} düello var; sıralama ${DuelloAnalizi.GUVENILIR_DUELLO} düellodan sonra oturur."
        }
        val hSira = s.hizli.entries.sortedByDescending { it.value }.map { it.key }
        val rSira = s.rahat.entries.sortedByDescending { it.value }.map { it.key }
        fun ad(id: String) = OgeSeti.kimlige[id]?.metin ?: id

        val farkAranir = s.gecerliDuello >= DuelloAnalizi.FARK_ICIN_DUELLO
        kartlar += "${s.alan.ad}: hızlı ve rahat seçimlerin arasındaki uyum ${yuzde(s.hizliRahatUyumu)}" + when {
            !farkAranir -> "; öğe öğe fark için ${DuelloAnalizi.FARK_ICIN_DUELLO} düello gerekiyor."
            s.farkliOgeVar -> "; bazı öğelerde fark tesadüfe benzemiyor."
            else -> "; görülen farklar tesadüfle açıklanabilir."
        }

        if (farkAranir && s.farkliOgeVar) {
            s.ogeFarklari.filter { it.farkli }.sortedByDescending { kotlin.math.abs(it.fark) }.take(3).forEach { f ->
                val h = hSira.indexOf(f.ogeId) + 1
                val r = rSira.indexOf(f.ogeId) + 1
                kartlar += "'${ad(f.ogeId)}' hızlı seçimlerinde $h. sırada, rahat seçimlerinde $r. sırada."
            }
        }
        if (beyan != null && beyan.alan == s.alan) {
            val yerler = DuelloAnalizi.beyanKarsilastir(beyan, s.rahat)
            val uzak = yerler.filter { it.second > 10 }
            kartlar += if (uzak.isEmpty()) "Söylediğin ilk 5 ile rahat seçimlerin örtüşüyor."
            else "Söylediğin ilk 5'ten " + uzak.joinToString { "'${ad(it.first)}' (${it.second}.)" } +
                " rahat seçimlerinde ilk 10'un dışında."
        }
        if (s.solYanliligiUyarisi) {
            kartlar += "Seçimlerinin %${(s.solSecmeOrani * 100).toInt()} kadarı soldaki seçenek; sonuçlar bu yüzden bulanık olabilir."
        }
        if (s.gecissizlikOrani > 0.15) {
            kartlar += "Bu alanda tercihlerin döngüye giriyor (A>B, B>C, C>A); kesin bir sıralama yok."
        }
        return kartlar.filter { Korumalar.gecerMi(it) }
    }

    private fun yuzde(rho: Double) = when {
        rho >= 0.8 -> "yüksek"
        rho >= 0.5 -> "orta"
        rho >= 0.2 -> "düşük"
        else -> "çok düşük"
    }
}
