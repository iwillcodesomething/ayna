package ayna.cekirdek.yazi

import ayna.cekirdek.koruma.Korumalar
import java.util.Locale

/**
 * Bir dakikalık serbest yazının (M5) ölçümü. Metin yalnızca bellekte işlenir; saklanan tek şey sayılar ve sabit bir
 * listeden seçilen konu adlarıdır (K-32). Konu listesinde sağlık, din, siyaset, cinsel yönelim, etnik köken yoktur;
 * bu konulardaki kelimeler hiçbir konuya sayılmaz.
 *
 * Konu: Türkçe kök sözlüğüyle (kelimenin başı köke uyuyorsa) sayım; bir konunun yazıda geçmesi için en az bir eşleşme.
 * Öne çıkan kelimeler: YAKE'nin (Campos ve ark. 2020) sadeleştirilmiş hâli; durak kelimeler atılır, sıklık × yayılım ×
 * ilk geçiş konumu puanı. Bunlar yalnızca sonuç ekranında gösterilir, kaydedilmez.
 */
object YaziAnalizi {

    data class Konu(val kimlik: String, val ad: String, val kokler: List<String>)

    val konular = listOf(
        Konu("is", "İş", listOf("toplantı", "proje", "patron", "müdür", "mesai", "ofis", "müşteri", "rapor", "sunum", "maaş", "işyer", "iş yer", "çalışma", "çalıştı", "çalışıyor", "görev", "e-posta", "mail")),
        Konu("okul", "Okul ve ders", listOf("okul", "ders", "sınav", "ödev", "hoca", "üniversite", "kampüs", "final", "vize", "not ort", "dönem", "öğretmen", "öğrenci", "kurs")),
        Konu("arkadaslar", "Arkadaşlar", listOf("arkadaş", "kanka", "buluş", "sohbet", "dost")),
        Konu("aile", "Aile", listOf("annem", "babam", "kardeş", "çocuk", "oğlum", "kızım", "eşim", "ailem", "aile", "dedem", "ninem", "anneanne", "babaanne")),
        Konu("spor", "Spor", listOf("spor", "koş", "antrenman", "maç", "futbol", "basketbol", "yüzme", "fitness", "salon", "yürüyüş", "bisiklet")),
        Konu("muzik", "Müzik", listOf("müzik", "şarkı", "koro", "konser", "prova", "nota", "bas", "tenor", "piyano", "gitar", "şarkıcı", "albüm", "melodi")),
        Konu("yemek", "Yemek", listOf("yemek", "kahvaltı", "akşam yemeği", "öğle", "pizza", "kahve", "çay", "tatlı", "restoran", "pişir", "mutfak")),
        Konu("seyahat", "Seyahat", listOf("seyahat", "tatil", "yolculuk", "otobüs", "uçak", "tren", "otel", "gezi", "bilet", "şehir")),
        Konu("film", "Film ve dizi", listOf("film", "dizi", "sinema", "bölüm", "sezon", "izledim", "izliyorum", "netflix")),
        Konu("teknoloji", "Teknoloji", listOf("telefon", "bilgisayar", "uygulama", "kod", "yazılım", "internet", "oyun", "yapay zeka", "github", "android")),
        Konu("ev", "Ev", listOf("ev", "temizlik", "çamaşır", "bulaşık", "taşın", "kira", "oda", "balkon")),
        Konu("dogа".replace("а", "a"), "Doğa", listOf("doğa", "deniz", "orman", "dağ", "park", "yağmur", "kar ", "güneş", "hava ")),
        Konu("alisveris", "Alışveriş", listOf("alışveriş", "market", "sipariş", "kargo", "indirim", "aldım", "satın")),
    )

    private val tr = Locale.forLanguageTag("tr")

    private val durak = setOf(
        "ve", "ile", "bir", "bu", "şu", "o", "da", "de", "ki", "mi", "mı", "mu", "mü", "ama", "fakat", "çok", "daha", "en",
        "gibi", "için", "ben", "sen", "biz", "siz", "onlar", "ne", "neden", "nasıl", "her", "hiç", "şey", "sonra", "önce",
        "kadar", "bugün", "dün", "yarın", "olan", "oldu", "olarak", "var", "yok", "değil", "diye", "ya", "veya", "hem",
        "bile", "artık", "şimdi", "beni", "bana", "benim", "seni", "sana", "onu", "ona", "onun", "bunu", "buna", "bunun",
        "şunu", "çünkü", "eğer", "işte", "yani", "evet", "hayır", "biraz", "bayağı", "falan", "filan", "zaten", "sadece",
    )

    data class Olcum(
        val kelime: Int,
        val karakter: Int,
        /** Dakikadaki karakter. */
        val tempo: Double,
        /** Bu yazıda geçen konuların kimlikleri. */
        val konular: List<String>,
        /** Yalnızca ekranda gösterilir, kaydedilmez. */
        val oneCikanlar: List<String>,
    )

    fun kelimeler(metin: String): List<String> =
        Regex("[\\p{L}]+").findAll(metin.lowercase(tr)).map { it.value }.toList()

    fun olc(metin: String, sureSn: Double): Olcum {
        val kucuk = " " + metin.lowercase(tr) + " "
        val k = kelimeler(metin)
        val bulunan = konular.filter { konu ->
            konu.kokler.any { kok -> k.any { it.startsWith(kok.trim()) } || (kok.contains(' ') && kucuk.contains(" $kok")) }
        }.map { it.kimlik }
        return Olcum(
            kelime = k.size,
            karakter = metin.count { !it.isWhitespace() },
            tempo = if (sureSn > 0) metin.count { !it.isWhitespace() } / (sureSn / 60.0) else 0.0,
            konular = bulunan,
            oneCikanlar = oneCikanlar(k),
        )
    }

    /** YAKE'den esinlenen sade puan: sıklık × (1 + cümledeki yayılım) / (1 + ilk geçiş konumu). Düşük değil, yüksek iyi. */
    fun oneCikanlar(k: List<String>, enCok: Int = 3): List<String> {
        val adaylar = k.withIndex().filter { (_, w) -> w.length >= 4 && w !in durak }
        if (adaylar.isEmpty()) return emptyList()
        val gruplar = adaylar.groupBy { it.value }
        return gruplar.map { (w, l) ->
            val sik = l.size.toDouble()
            val ilk = l.first().index.toDouble() / k.size
            w to sik * (1 + w.length / 10.0) / (1 + ilk)
        }.sortedByDescending { it.second }
            .map { it.first }
            .filter { Korumalar.gecerMi(it) }
            .take(enCok)
    }

    fun ad(kimlik: String) = konular.firstOrNull { it.kimlik == kimlik }?.ad ?: kimlik
}
