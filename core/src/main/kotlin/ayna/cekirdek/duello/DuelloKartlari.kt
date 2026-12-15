package ayna.cekirdek.duello

import ayna.cekirdek.koruma.Korumalar

/**
 * Analiz sonucunu herkesin anlayacağı kısa Türkçe cümlelere çevirir.
 * Kural: teknik terim yok ("oran", "korelasyon", "p-değeri" vb.); sayı yalnızca sıra ya da adet olarak.
 */
object DuelloKartlari {

    fun uret(s: DuelloAnalizi.Sonuc, beyan: Beyan? = null): List<String> {
        if (!s.yeterli) return listOfNotNull(s.eksikNeden)
        val kartlar = mutableListOf<String>()
        val hSira = s.hizli.entries.sortedByDescending { it.value }.map { it.key }
        val rSira = s.rahat.entries.sortedByDescending { it.value }.map { it.key }
        fun ad(id: String) = OgeSeti.kimlige[id]?.metin ?: id

        kartlar += when {
            s.hizliRahatUyumu >= 0.8 -> "Acele ettiğinde de düşündüğünde de büyük ölçüde aynı şeyleri seçiyorsun: içgüdün ile kararın aynı yönde."
            s.hizliRahatUyumu >= 0.5 -> "Acele ettiğinde seçtiklerin ile düşündüğünde seçtiklerin çoğunlukla aynı, ama birkaç şeyde ayrılıyor."
            else -> "Acele ettiğinde seçtiklerin ile düşündüğünde seçtiklerin epey farklı: içgüdün başka, kararın başka şeyi istiyor."
        }

        val farkAranir = s.gecerliDuello >= DuelloAnalizi.FARK_ICIN_DUELLO
        if (farkAranir && s.farkliOgeVar) {
            s.ogeFarklari.filter { it.farkli }.sortedByDescending { kotlin.math.abs(it.fark) }.take(3).forEach { f ->
                val h = hSira.indexOf(f.ogeId) + 1
                val r = rSira.indexOf(f.ogeId) + 1
                kartlar += "'${ad(f.ogeId)}': acele ettiğinde $h. sırada, düşündüğünde $r. sırada. Bu fark turlar boyunca tekrar ediyor, rastlantı değil."
            }
        } else if (!farkAranir) {
            kartlar += "Tek tek hangi seçeneklerde içgüdün ile kararın ayrıldığını söylemek için bu konuda ${DuelloAnalizi.FARK_ICIN_DUELLO} seçime ulaşmak gerekiyor."
        }
        if (beyan != null && beyan.alan == s.alan) {
            val yerler = DuelloAnalizi.beyanKarsilastir(beyan, s.rahat)
            val uzak = yerler.filter { it.second > 10 }
            kartlar += if (uzak.isEmpty()) "En sevdiğim dediğin 5 şey, seçimlerinde de üst sıralarda. Söylediğinle yaptığın uyuşuyor."
            else "En sevdiğim dediğin " + uzak.joinToString { "'${ad(it.first)}'" } +
                " seçimlerinde ilk 10'a bile girmiyor. Söylediğinle seçtiğin burada ayrılıyor."
        }
        if (s.solYanliligiUyarisi) {
            kartlar += "Çoğu zaman soldaki seçeneğe dokundun. Bu, seçeneğe değil yerine bakmış olabileceğini gösterir; bu konudaki sonuçlara biraz temkinli bak."
        }
        if (s.gecissizlikOrani > 0.15) {
            kartlar += "Bu konuda net bir sıralaman yok: A'yı B'ye, B'yi C'ye tercih edip sonra C'yi A'ya tercih ettiğin çok oldu."
        }
        if (!s.guvenilir) {
            kartlar += "Sıralama ${DuelloAnalizi.GUVENILIR_DUELLO} seçimde iyice oturur; şu an ${s.gecerliDuello} seçim var."
        }
        return kartlar.filter { Korumalar.gecerMi(it) }
    }
}
