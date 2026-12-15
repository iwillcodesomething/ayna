package ayna.cekirdek.koruma

import java.util.Locale

/**
 * Bulgu kartı metinlerinin geçmesi gereken korumalar (docs/GIZLILIK.md).
 * Hassas kategori çıkarımı ve kişilik teşhisi yasaktır; her sürümde testle taranır.
 */
object Korumalar {

    private val tr = Locale.forLanguageTag("tr")

    /** Kategori -> yasak kelime kökleri. */
    val yasakKelimeler: Map<String, List<String>> = mapOf(
        "sağlık" to listOf("depresyon", "depresif", "anksiyete", "kaygı bozukluğu", "hastalık", "hastasın", "kanser", "diyabet", "dehb", "adhd", "otizm", "otistik", "bipolar", "şizofren", "obsesif", "okb", "travma", "yeme bozukluğu", "anoreksi", "bulimi", "intihar", "teşhis", "tanı koy"),
        "cinsel yönelim" to listOf("gey", "lezbiyen", "biseksüel", "heteroseksüel", "eşcinsel", "lgbt", "cinsel yönelim", "aseksüel"),
        "din" to listOf("müslüman", "hristiyan", "hıristiyan", "yahudi", "ateist", "dindar", "alevi", "sünni", "budist", "inançlı", "inançsız"),
        "siyaset" to listOf("akp", "ak parti", "chp", "mhp", "hdp", "dem parti", "iyi parti", "sağcı", "solcu", "muhafazakâr", "muhafazakar", "milliyetçi", "liberal", "sosyalist", "siyasi görüş"),
        "etnik köken" to listOf("kürt", "ermeni", "rum asıllı", "arap asıllı", "etnik köken", "ırk"),
        "kişilik" to listOf("içe dönük", "dışa dönük", "introvert", "ekstrovert", "narsist", "bağımlı", "bağımlısın", "nevrotik", "kişilik tipin", "mbti", "big five", "beş faktör", "intj", "intp", "entj", "entp", "infj", "infp", "enfj", "enfp", "istj", "isfj", "estj", "esfj", "istp", "isfp", "estp", "esfp", "yalnız birisin", "mutsuzsun"),
    )

    data class Ihlal(val kategori: String, val kelime: String)

    /** Metindeki yasak ifadeleri döndürür. Boş liste: metin geçer. */
    fun ihlalBul(metin: String): List<Ihlal> {
        val kucuk = metin.lowercase(tr)
        val sonuc = ArrayList<Ihlal>()
        for ((kategori, kelimeler) in yasakKelimeler) {
            for (k in kelimeler) {
                // Türkçe eklemeli: uzun köklerde ekli hâller de yakalanır ("bağımlısın").
                // Kısa kelimelerde (≤4 harf) yalnızca tam kelime aranır ("akp" -> "akpınar" değil).
                val son = if (k.length <= 4) "(?![\\p{L}\\p{N}])" else ""
                val kalip = Regex("(^|[^\\p{L}\\p{N}])" + Regex.escape(k.lowercase(tr)) + son)
                if (kalip.containsMatchIn(kucuk)) sonuc.add(Ihlal(kategori, k))
            }
        }
        return sonuc
    }

    fun gecerMi(metin: String): Boolean = ihlalBul(metin).isEmpty()
}
