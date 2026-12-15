package ayna.cekirdek.uretec

import ayna.cekirdek.json.JsonYazici
import ayna.cekirdek.metin.MetaMetin
import java.io.ByteArrayOutputStream
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Random
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Sahte Instagram dışa aktarımı üretir.
 *
 * Çıktı, Meta'nın JSON dışa aktarımının dosya yollarını ve alan adlarını taklit eder, ama
 * içindeki her hesap, metin ve zaman uydurmadır. İçine bilinen örüntüler eklenir; analiz
 * bunları bulmalı, eklenmemiş örüntü bulmamalıdır. Gerçek kişisel veri yerine yalnızca bu kullanılır.
 */
class SahteInstagramUreteci(private val ayar: Ayar = Ayar()) {

    data class Ayar(
        val tohum: Long = 42,
        /** İlk haftanın pazartesisi. */
        val baslangic: LocalDate = LocalDate.of(2025, 1, 6),
        val haftaSayisi: Int = 26,
        /** Bu haftadan (0'dan sayılır) itibaren gece payı değişir. */
        val degisimHaftasi: Int = 12,
        /** Değişimden önce bir oturumun gece (00:00–04:00) başlama olasılığı. */
        val gecePayiOnce: Double = 0.12,
        /** Değişimden sonra; varsayılan değer öncekinin iki katı. */
        val gecePayiSonra: Double = 0.24,
        val gunlukOturumEnAz: Int = 3,
        val gunlukOturumEnCok: Int = 8,
        val kullaniciAdi: String = "sahte_kullanici",
        val bolge: ZoneId = ZoneId.of("Europe/Istanbul"),
    ) {
        init {
            require(haftaSayisi in 1..520)
            require(degisimHaftasi in 0..haftaSayisi)
            require(gunlukOturumEnAz in 1..gunlukOturumEnCok)
            require(gunlukOturumEnCok <= GECE_SAATLERI.size + GUNDUZ_SAATLERI.size)
        }
    }

    /** Analizin bulması gereken gerçek değerler (veri setinin "cevap anahtarı"). */
    data class Beklenen(
        val haftalikGeceOturumu: List<Int>,
        val haftalikToplamOturum: List<Int>,
        val degisimHaftasi: Int,
        val hesapKonulari: Map<String, String>,
        val dosyaKayitSayilari: Map<String, Int>,
    ) {
        fun gecePayi(hafta: Int): Double =
            if (haftalikToplamOturum[hafta] == 0) 0.0 else haftalikGeceOturumu[hafta].toDouble() / haftalikToplamOturum[hafta]
    }

    class Sonuc(val zip: ByteArray, val beklenen: Beklenen) {
        fun beklenenJson(): String = JsonYazici.yaz(
            mapOf(
                "aciklama" to "Sahte Instagram dışa aktarımının cevap anahtarı. Gerçek veri değildir.",
                "degisim_haftasi" to beklenen.degisimHaftasi,
                "haftalik_gece_oturumu" to beklenen.haftalikGeceOturumu,
                "haftalik_toplam_oturum" to beklenen.haftalikToplamOturum,
                "hesap_konulari" to beklenen.hesapKonulari,
                "dosya_kayit_sayilari" to beklenen.dosyaKayitSayilari,
            )
        )
    }

    companion object {
        val GECE_SAATLERI = listOf(0, 1, 2, 3)
        val GUNDUZ_SAATLERI = (8..23).toList()

        /** Sahte hesapların konuları. Hassas kategori bilerek yok. */
        val KONULAR = listOf("müzik", "koro", "yemek", "futbol", "teknoloji", "seyahat", "oyun", "mizah", "doğa", "ses kaydı")

        private val ARAMA_KELIMELERI = mapOf(
            "müzik" to listOf("akustik gitar", "şarkı sözleri", "konser biletleri"),
            "koro" to listOf("bas partisyonu", "koro provası", "nota okuma"),
            "yemek" to listOf("mercimek çorbası", "fırında tavuk", "pratik tatlı"),
            "futbol" to listOf("maç özeti", "transfer haberleri", "puan durumu"),
            "teknoloji" to listOf("telefon incelemesi", "kotlin dersleri", "android ipuçları"),
            "seyahat" to listOf("kapadokya gezisi", "ucuz uçak bileti", "ankara gezilecek yerler"),
            "oyun" to listOf("mobil oyun önerisi", "bulmaca oyunları", "oyun incelemesi"),
            "mizah" to listOf("komik videolar", "skeç", "caps"),
            "doğa" to listOf("kamp alanları", "doğa yürüyüşü", "şelale"),
            "ses kaydı" to listOf("mikrofon önerisi", "ses kaydı programı", "oda akustiği"),
        )

        private val YORUMLAR = listOf("Çok güzel olmuş 👏", "Harika!", "Bunu denemeliyim", "Ne zaman yayınlanıyor?", "Süper paylaşım", "Katılıyorum", "Teşekkürler 🙏", "Şahane ses")
        private val MESAJLAR = listOf("Akşam provaya geliyor musun?", "Tamam, görüşürüz", "Şu videoya bak", "Yarın uygun musun?", "Teşekkür ederim", "Haha çok iyi", "Notaları gönderir misin?", "Yoldayım")
    }

    private val r = Random(ayar.tohum)

    private val hesaplar: List<Pair<String, String>> = (1..120).map { i ->
        val ad = "hesap_%03d".format(i)
        ad to KONULAR[(i - 1) % KONULAR.size]
    }
    private val arkadaslar = (1..12).map { "arkadas_%02d".format(it) }

    fun uret(): Sonuc {
        val gorulen = ArrayList<Map<String, Any?>>()
        val izlenen = ArrayList<Map<String, Any?>>()
        val begeniler = ArrayList<Map<String, Any?>>()
        val kaydedilenler = ArrayList<Map<String, Any?>>()
        val yorumlar = ArrayList<Map<String, Any?>>()
        val hesapAramalari = ArrayList<Map<String, Any?>>()
        val kelimeAramalari = ArrayList<Map<String, Any?>>()
        val mesajlar = HashMap<String, MutableList<Map<String, Any?>>>()
        val geceOturum = IntArray(ayar.haftaSayisi)
        val toplamOturum = IntArray(ayar.haftaSayisi)

        for (hafta in 0 until ayar.haftaSayisi) {
            val pay = if (hafta < ayar.degisimHaftasi) ayar.gecePayiOnce else ayar.gecePayiSonra
            for (gun in 0 until 7) {
                val tarih = ayar.baslangic.plusWeeks(hafta.toLong()).plusDays(gun.toLong())
                val oturumSayisi = ayar.gunlukOturumEnAz + r.nextInt(ayar.gunlukOturumEnCok - ayar.gunlukOturumEnAz + 1)
                val bosGece = GECE_SAATLERI.toMutableList()
                val bosGunduz = GUNDUZ_SAATLERI.toMutableList()
                repeat(oturumSayisi) {
                    val geceMi = r.nextDouble() < pay && bosGece.isNotEmpty()
                    val liste = if (geceMi || bosGunduz.isEmpty()) bosGece else bosGunduz
                    val saat = liste.removeAt(r.nextInt(liste.size))
                    if (saat in GECE_SAATLERI) geceOturum[hafta]++
                    toplamOturum[hafta]++
                    // Oturum saatin ilk 20 dakikasında başlar ve en çok ~25 dakika sürer;
                    // böylece iki oturum arasında her zaman 5 dakikadan uzun boşluk kalır.
                    var an = ZonedDateTime.of(tarih.atTime(saat, r.nextInt(20), r.nextInt(60)), ayar.bolge)
                    val olaySayisi = 6 + r.nextInt(25)
                    repeat(olaySayisi) {
                        an = an.plusSeconds(8L + r.nextInt(42))
                        val ts = an.toEpochSecond()
                        val (hesap, konu) = hesaplar[r.nextInt(hesaplar.size)]
                        val video = r.nextDouble() < 0.55
                        val kayit = mapOf("string_map_data" to mapOf("Author" to mapOf("value" to hesap), "Time" to mapOf("timestamp" to ts)))
                        if (video) izlenen.add(kayit) else gorulen.add(kayit)
                        val zar = r.nextDouble()
                        if (zar < 0.10) {
                            begeniler.add(mapOf("title" to hesap, "string_list_data" to listOf(mapOf("href" to "https://www.instagram.com/p/SAHTE${ts}/", "value" to MetaMetin.boz("👍"), "timestamp" to ts))))
                        } else if (zar < 0.12) {
                            kaydedilenler.add(mapOf("title" to hesap, "string_map_data" to mapOf("Saved on" to mapOf("href" to "https://www.instagram.com/p/SAHTE${ts}/", "timestamp" to ts))))
                        } else if (zar < 0.13) {
                            yorumlar.add(mapOf("string_map_data" to mapOf(
                                "Comment" to mapOf("value" to MetaMetin.boz(YORUMLAR[r.nextInt(YORUMLAR.size)])),
                                "Media Owner" to mapOf("value" to hesap),
                                "Time" to mapOf("timestamp" to ts),
                            )))
                        } else if (zar < 0.14) {
                            val kelime = ARAMA_KELIMELERI.getValue(konu).let { it[r.nextInt(it.size)] }
                            kelimeAramalari.add(mapOf("string_map_data" to mapOf("Search" to mapOf("value" to MetaMetin.boz(kelime)), "Time" to mapOf("timestamp" to ts))))
                        } else if (zar < 0.145) {
                            hesapAramalari.add(mapOf("string_map_data" to mapOf("Search" to mapOf("value" to hesap), "Time" to mapOf("timestamp" to ts))))
                        } else if (zar < 0.17) {
                            val kim = arkadaslar[r.nextInt(arkadaslar.size)]
                            val bendenMi = r.nextBoolean()
                            mesajlar.getOrPut(kim) { ArrayList() }.add(mapOf(
                                "sender_name" to if (bendenMi) MetaMetin.boz("Sahte Kullanıcı") else kim.replace('_', ' '),
                                "timestamp_ms" to ts * 1000 + r.nextInt(1000),
                                "content" to MetaMetin.boz(MESAJLAR[r.nextInt(MESAJLAR.size)]),
                                "is_geoblocked_for_viewer" to false,
                            ))
                        }
                    }
                }
            }
        }

        val ilkTs = ZonedDateTime.of(ayar.baslangic.atStartOfDay(), ayar.bolge).toEpochSecond()
        val takipEdilen = hesaplar.take(80).mapIndexed { i, (h, _) ->
            mapOf("title" to h, "string_list_data" to listOf(mapOf("href" to "https://www.instagram.com/_u/$h", "timestamp" to ilkTs - 86_400L * (i + 1))))
        }
        val takipciler = (arkadaslar + hesaplar.take(10).map { it.first }).mapIndexed { i, h ->
            mapOf("title" to "", "media_list_data" to emptyList<Any>(), "string_list_data" to listOf(mapOf("href" to "https://www.instagram.com/$h", "value" to h, "timestamp" to ilkTs - 43_200L * (i + 1))))
        }
        val konular = listOf("Müzik", "Koro müziği", "Yemek tarifleri", "Futbol", "Fitness", "Teknoloji").map {
            mapOf("string_map_data" to mapOf("Name" to mapOf("value" to MetaMetin.boz(it))))
        }
        val reklamverenler = (1..25).map {
            mapOf("advertiser_name" to "Sahte Marka $it", "has_data_file_custom_audience" to (it % 3 == 0), "has_remarketing_custom_audience" to (it % 2 == 0), "has_in_person_store_visit" to false)
        }
        val kisisel = mapOf("profile_user" to listOf(mapOf("media_map_data" to emptyMap<String, Any>(), "string_map_data" to mapOf(
            "Username" to mapOf("value" to ayar.kullaniciAdi, "href" to "", "timestamp" to 0),
            "Name" to mapOf("value" to MetaMetin.boz("Sahte Kullanıcı"), "href" to "", "timestamp" to 0),
        ))))

        val dosyalar = linkedMapOf<String, Any?>(
            "personal_information/personal_information/personal_information.json" to kisisel,
            "your_instagram_activity/likes/liked_posts.json" to mapOf("likes_media_likes" to begeniler.asReversed()),
            "your_instagram_activity/saved/saved_posts.json" to mapOf("saved_saved_media" to kaydedilenler.asReversed()),
            "your_instagram_activity/comments/post_comments_1.json" to yorumlar.asReversed(),
            "logged_information/recent_searches/account_searches.json" to mapOf("searches_user" to hesapAramalari.asReversed()),
            "logged_information/recent_searches/word_or_phrase_searches.json" to mapOf("searches_keyword" to kelimeAramalari.asReversed()),
            "ads_information/ads_and_topics/posts_viewed.json" to mapOf("impressions_history_posts_seen" to gorulen.asReversed()),
            "ads_information/ads_and_topics/videos_watched.json" to mapOf("impressions_history_videos_watched" to izlenen.asReversed()),
            "ads_information/instagram_ads_and_businesses/advertisers_using_your_activity_or_information.json" to mapOf("ig_custom_audiences_all_types" to reklamverenler),
            "preferences/your_topics/recommended_topics.json" to mapOf("topics_your_topics" to konular),
            "connections/followers_and_following/following.json" to mapOf("relationships_following" to takipEdilen),
            "connections/followers_and_following/followers_1.json" to takipciler,
        )
        mesajlar.toSortedMap().forEach { (kim, liste) ->
            val klasor = "${kim}_${1_000_000_000L + kim.hashCode().toLong().and(0xFFFFFF)}"
            dosyalar["your_instagram_activity/messages/inbox/$klasor/message_1.json"] = mapOf(
                "participants" to listOf(mapOf("name" to kim.replace('_', ' ')), mapOf("name" to MetaMetin.boz("Sahte Kullanıcı"))),
                "messages" to liste.sortedByDescending { it["timestamp_ms"] as Long },
                "title" to kim.replace('_', ' '),
                "is_still_participant" to true,
                "thread_path" to "inbox/$klasor",
            )
        }

        val bayt = ByteArrayOutputStream()
        ZipOutputStream(bayt).use { zip ->
            for ((yol, icerik) in dosyalar) {
                zip.putNextEntry(sabitKayit(yol))
                zip.write(JsonYazici.yaz(icerik).toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            // Medya dosyaları: analizde atlanmaları gerekir. İçerikleri rastgele bayttır.
            repeat(5) { i ->
                zip.putNextEntry(sabitKayit("media/posts/202501/sahte_gorsel_$i.jpg"))
                zip.write(ByteArray(512).also { r.nextBytes(it) })
                zip.closeEntry()
            }
        }

        val kayitSayilari = linkedMapOf(
            "begeni" to begeniler.size,
            "kaydetme" to kaydedilenler.size,
            "yorum" to yorumlar.size,
            "hesap_aramasi" to hesapAramalari.size,
            "kelime_aramasi" to kelimeAramalari.size,
            "gorulen_gonderi" to gorulen.size,
            "izlenen_video" to izlenen.size,
            "mesaj" to mesajlar.values.sumOf { it.size },
            "sohbet" to mesajlar.size,
            "json_dosyasi" to dosyalar.size,
            "medya_dosyasi" to 5,
        )
        val beklenen = Beklenen(geceOturum.toList(), toplamOturum.toList(), ayar.degisimHaftasi, hesaplar.toMap().toSortedMap(), kayitSayilari)
        return Sonuc(bayt.toByteArray(), beklenen)
    }

    /** Kayıt zamanı sabit tutulur; aynı tohum bayt bayt aynı ZIP'i üretir. */
    private fun sabitKayit(yol: String) = ZipEntry(yol).apply { time = 1_735_689_600_000L }

    init {
        require(ayar.baslangic.dayOfWeek == DayOfWeek.MONDAY) { "Başlangıç pazartesi olmalı" }
    }
}
