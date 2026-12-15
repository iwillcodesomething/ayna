package ayna.cekirdek.model

import java.time.Instant

/** Ortak olay biçiminin sürümü. Alan eklenir ya da anlamı değişirse artırılır. */
const val OLAY_SEMA_SURUMU = 1

/** Verinin geldiği yer. */
enum class Kaynak { INSTAGRAM, TIKTOK, FACEBOOK, TELEFON, WHATSAPP, SPOTIFY, YOUTUBE }

/** Kişinin yaptığı ya da kendisine olan tek bir şey. */
enum class OlayTuru {
    /** Akışta bir gönderiyi görme (Instagram "görülen gönderiler"). */
    GORME,
    /** Video izleme. */
    IZLEME,
    BEGENI,
    KAYDETME,
    /** Kişinin kendi yazdığı yorum. */
    YORUM,
    /** Kişinin kendi yaptığı arama. */
    ARAMA,
    /** Kişinin gönderdiği mesaj; metni kendi metnidir. */
    MESAJ_GONDERME,
    /** Kişiye gelen mesaj; yalnızca zaman ve kimden geldiği tutulur, metin asla. */
    MESAJ_ALMA,
    TAKIP,
    /** Kişinin kendi paylaşımı (gönderi, hikâye). */
    PAYLASIM,
    /** Telefonda bir uygulamanın ön planda kullanılması. */
    UYGULAMA_KULLANIMI,
}

/**
 * Bütün kaynakların çevrildiği ortak biçim: Olay(zaman, kaynak, tür, hedef, metin?, süre?).
 *
 * hedef: hesap adı, uygulama paketi ya da bağlantı gibi olayın nesnesi.
 * metin: yalnızca kişinin kendi yazdığı metin (arama, yorum, gönderdiği mesaj, kendi paylaşımı).
 */
data class Olay(
    val zaman: Instant,
    val kaynak: Kaynak,
    val tur: OlayTuru,
    val hedef: String? = null,
    val metin: String? = null,
    val sureMs: Long? = null,
) {
    init {
        require(tur != OlayTuru.MESAJ_ALMA || metin == null) {
            "Karşı tarafın mesaj metni olaya yazılamaz (başkasını profillemek yok kuralı)"
        }
        require(sureMs == null || sureMs >= 0) { "Süre negatif olamaz" }
    }
}

/** Platformun kişiye kendi verdiği etiket (reklam ilgisi, önerilen konu, reklamveren listesi). */
data class PlatformEtiketi(
    val kaynak: Kaynak,
    val tur: EtiketTuru,
    val ad: String,
    val zaman: Instant? = null,
)

enum class EtiketTuru { REKLAM_ILGISI, ONERILEN_KONU, REKLAMVEREN }
