package ayna.cekirdek.zip

import java.io.InputStream
import java.util.zip.ZipInputStream

/** Dışa aktarım dosyasının hangi platformdan geldiğine dair tahmin. */
enum class Platform { INSTAGRAM, FACEBOOK, TIKTOK, BILINMIYOR }

/** Bilinen bir dışa aktarım dosyası türü. Yol, dosya yolunun sonuna uyan bir kalıptır. */
data class BilinenDosya(val kod: String, val aciklama: String, val kalip: Regex)

/**
 * V0 envanteri: ZIP'in içinde ne olduğunu, içeriğini okumadan çıkarır.
 * Yalnızca dosya adları ve boyutları okunur; metin, mesaj ya da medya açılmaz.
 */
data class Envanter(
    val platform: Platform,
    val toplamDosya: Int,
    val jsonSayisi: Int,
    val htmlSayisi: Int,
    val medyaSayisi: Int,
    val digerSayisi: Int,
    /** Tanınan dosya kodu -> o koda uyan dosya sayısı. */
    val taninanlar: Map<String, Int>,
    /** Tanınmayan JSON yolları; kişisel klasör adları maskelenmiş, tekrarlar birleştirilmiş. */
    val taninmayanJson: List<String>,
    val sohbetKlasoruSayisi: Int,
    val sinirAsildi: Boolean,
) {
    /** Tanınan JSON dosyalarının bütün JSON dosyalarına oranı (0–1). JSON yoksa 0. */
    val kapsam: Double
        get() = if (jsonSayisi == 0) 0.0 else taninanlar.values.sum().toDouble() / jsonSayisi

    /** Kullanıcı yanlışlıkla HTML biçimini seçtiyse true. */
    val htmlBicimiSecilmis: Boolean
        get() = htmlSayisi > 0 && htmlSayisi > jsonSayisi
}

object ZipEnvanteri {

    /** Güvenlik sınırı: bundan fazla kayıt içeren ZIP'te sayım durur. */
    const val EN_FAZLA_KAYIT = 500_000

    private val medyaUzantilari = setOf("jpg", "jpeg", "png", "webp", "heic", "gif", "mp4", "mov", "m4a", "mp3", "aac", "opus", "srt", "webm")

    /**
     * Instagram dışa aktarımında bilinen dosyalar. Yollar Meta'nın 2024–2025 JSON biçimine göredir
     * ve ilk gerçek dosyada doğrulanacaktır (docs/VERI-KAYNAKLARI.md).
     */
    val instagramDosyalari: List<BilinenDosya> = listOf(
        BilinenDosya("ig_begeniler", "Beğenilen gönderiler", Regex("""(^|/)likes/liked_posts\.json$""")),
        BilinenDosya("ig_yorum_begenileri", "Beğenilen yorumlar", Regex("""(^|/)likes/liked_comments\.json$""")),
        BilinenDosya("ig_yorumlar", "Gönderilere yazdığın yorumlar", Regex("""(^|/)comments/post_comments(_\d+)?\.json$""")),
        BilinenDosya("ig_reels_yorumlari", "Reels yorumların", Regex("""(^|/)comments/reels_comments(_\d+)?\.json$""")),
        BilinenDosya("ig_kaydedilenler", "Kaydedilen gönderiler", Regex("""(^|/)saved/saved_posts\.json$""")),
        BilinenDosya("ig_koleksiyonlar", "Kayıtlı koleksiyonlar", Regex("""(^|/)saved/saved_collections\.json$""")),
        BilinenDosya("ig_hesap_aramalari", "Hesap aramaların", Regex("""(^|/)recent_searches/account_searches\.json$""")),
        BilinenDosya("ig_kelime_aramalari", "Kelime aramaların", Regex("""(^|/)recent_searches/word_or_phrase_searches\.json$""")),
        BilinenDosya("ig_etiket_aramalari", "Etiket aramaların", Regex("""(^|/)recent_searches/tag_searches\.json$""")),
        BilinenDosya("ig_gorulen", "Görülen gönderiler", Regex("""(^|/)ads_and_topics/posts_viewed\.json$""")),
        BilinenDosya("ig_izlenen", "İzlenen videolar", Regex("""(^|/)ads_and_topics/videos_watched\.json$""")),
        BilinenDosya("ig_reklam_gorulen", "Görülen reklamlar", Regex("""(^|/)ads_and_topics/ads_viewed\.json$""")),
        BilinenDosya("ig_reklamverenler", "Verini kullanan reklamverenler", Regex("""(^|/)advertisers_using_your_activity_or_information\.json$""")),
        BilinenDosya("ig_konular", "Platformun önerdiği konular", Regex("""(^|/)your_topics/recommended_topics\.json$""")),
        BilinenDosya("ig_takip_edilen", "Takip ettiklerin", Regex("""(^|/)followers_and_following/following\.json$""")),
        BilinenDosya("ig_takipciler", "Takipçilerin", Regex("""(^|/)followers_and_following/followers(_\d+)?\.json$""")),
        BilinenDosya("ig_mesajlar", "Mesaj sohbetleri", Regex("""(^|/)messages/(inbox|message_requests)/[^/]+/message_\d+\.json$""")),
        BilinenDosya("ig_gonderiler", "Kendi gönderilerin", Regex("""(^|/)content/posts(_\d+)?\.json$""")),
        BilinenDosya("ig_hikayeler", "Kendi hikâyelerin", Regex("""(^|/)content/stories\.json$""")),
        BilinenDosya("ig_kisisel", "Profil bilgisi", Regex("""(^|/)personal_information/personal_information\.json$""")),
        BilinenDosya("ig_giris", "Giriş etkinliği", Regex("""(^|/)login_and_profile_creation/login_activity\.json$""")),
    )

    /** ZIP akışını açar, yalnızca kayıt adlarını okur. Akışı kapatmaz. */
    fun cikar(girdi: InputStream): Envanter {
        var toplam = 0
        var json = 0
        var html = 0
        var medya = 0
        var diger = 0
        val taninan = sortedMapOf<String, Int>()
        val taninmayan = sortedSetOf<String>()
        val sohbetler = HashSet<String>()
        var sinir = false
        var instagramIzi = 0
        var facebookIzi = 0
        var tiktokIzi = 0

        val zip = ZipInputStream(girdi)
        while (true) {
            val kayit = zip.nextEntry ?: break
            if (kayit.isDirectory) continue
            toplam++
            if (toplam > EN_FAZLA_KAYIT) { sinir = true; break }
            val yol = kayit.name.replace('\\', '/')
            if (yol.contains("your_instagram_activity/") || yol.startsWith("personal_information/")) instagramIzi++
            if (yol.contains("your_facebook_activity/")) facebookIzi++
            if (Regex("""(^|/)user_data(_tiktok)?\.json$""").containsMatchIn(yol)) tiktokIzi += 100
            sohbetKlasoru(yol)?.let { sohbetler.add(it) }
            when (uzanti(yol)) {
                "json" -> {
                    json++
                    val eslesen = instagramDosyalari.firstOrNull { it.kalip.containsMatchIn(yol) }
                    if (eslesen != null) taninan.merge(eslesen.kod, 1, Int::plus) else taninmayan.add(maskele(yol))
                }
                "html", "htm" -> html++
                in medyaUzantilari -> medya++
                else -> diger++
            }
            // İçerik okunmaz; bir sonraki kayda geçilir.
        }
        val platform = when {
            tiktokIzi > 0 && tiktokIzi >= instagramIzi -> Platform.TIKTOK
            instagramIzi > 0 && instagramIzi >= facebookIzi -> Platform.INSTAGRAM
            facebookIzi > 0 -> Platform.FACEBOOK
            else -> Platform.BILINMIYOR
        }
        return Envanter(platform, toplam, json, html, medya, diger, taninan, taninmayan.toList(), sohbetler.size, sinir)
    }

    private fun uzanti(yol: String): String = yol.substringAfterLast('/').substringAfterLast('.', "").lowercase()

    private val sohbetKalibi = Regex("""(^|/)messages/(inbox|message_requests|archived_threads)/([^/]+)/""")

    private fun sohbetKlasoru(yol: String): String? = sohbetKalibi.find(yol)?.groupValues?.get(3)

    /** Sohbet klasörü adları kişi adı taşır; ekranda gösterilmeden önce maskelenir. */
    fun maskele(yol: String): String = sohbetKalibi.replace(yol) { m -> "${m.groupValues[1]}messages/${m.groupValues[2]}/<sohbet>/" }
}
