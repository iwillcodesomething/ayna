package ayna.cekirdek

import ayna.cekirdek.analiz.DegisimNoktasi
import ayna.cekirdek.analiz.Oturumlar
import ayna.cekirdek.metin.MetaMetin
import ayna.cekirdek.uretec.SahteInstagramUreteci
import ayna.cekirdek.zip.Platform
import ayna.cekirdek.zip.ZipEnvanteri
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import java.io.ByteArrayInputStream
import java.time.Instant
import java.util.zip.ZipInputStream
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class SahteUreteciTest {

    private fun dosyalar(zip: ByteArray): Map<String, ByteArray> {
        val m = linkedMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(zip)).use { z ->
            while (true) {
                val e = z.nextEntry ?: break
                m[e.name] = z.readBytes()
            }
        }
        return m
    }

    /** Görülen gönderi ve izlenen video zamanları: ritim analizinin ham girdisi. */
    private fun etkinlikZamanlari(d: Map<String, ByteArray>): List<Instant> {
        val zamanlar = ArrayList<Instant>()
        for ((yol, anahtar) in listOf(
            "ads_information/ads_and_topics/posts_viewed.json" to "impressions_history_posts_seen",
            "ads_information/ads_and_topics/videos_watched.json" to "impressions_history_videos_watched",
        )) {
            val kok = Json.parseToJsonElement(d.getValue(yol).decodeToString()).jsonObject
            for (k in kok.getValue(anahtar).jsonArray) {
                val ts = k.jsonObject["string_map_data"]!!.jsonObject["Time"]!!.jsonObject["timestamp"]!!.jsonPrimitive.long
                zamanlar.add(Instant.ofEpochSecond(ts))
            }
        }
        return zamanlar
    }

    @Test
    fun `ayni tohum ayni dosyayi uretir`() {
        val a = SahteInstagramUreteci(SahteInstagramUreteci.Ayar(tohum = 7)).uret()
        val b = SahteInstagramUreteci(SahteInstagramUreteci.Ayar(tohum = 7)).uret()
        assertContentEquals(a.zip, b.zip)
    }

    @Test
    fun `instagram bicimi uretilir ve hepsi gecerli json`() {
        val s = SahteInstagramUreteci().uret()
        val d = dosyalar(s.zip)
        for ((yol, icerik) in d) {
            if (!yol.endsWith(".json")) continue
            val metin = icerik.decodeToString()
            assertTrue(metin.all { it.code < 0x80 }, "$yol yalnızca ASCII olmalı (Meta gibi)")
            Json.parseToJsonElement(metin)
        }
        val env = ZipEnvanteri.cikar(ByteArrayInputStream(s.zip))
        assertEquals(Platform.INSTAGRAM, env.platform)
        assertEquals(1.0, env.kapsam, "Üretecin her JSON dosyası tanınmalı")
        assertEquals(5, env.medyaSayisi)
        assertEquals(s.beklenen.dosyaKayitSayilari["sohbet"], env.sohbetKlasoruSayisi)
        assertTrue(env.taninanlar.keys.containsAll(listOf("ig_begeniler", "ig_gorulen", "ig_izlenen", "ig_mesajlar", "ig_kelime_aramalari")))
    }

    @Test
    fun `kayit sayilari cevap anahtariyla tutar`() {
        val s = SahteInstagramUreteci().uret()
        val d = dosyalar(s.zip)
        val begeni = Json.parseToJsonElement(d.getValue("your_instagram_activity/likes/liked_posts.json").decodeToString())
            .jsonObject.getValue("likes_media_likes").jsonArray.size
        assertEquals(s.beklenen.dosyaKayitSayilari["begeni"], begeni)
        val yorumlar = Json.parseToJsonElement(d.getValue("your_instagram_activity/comments/post_comments_1.json").decodeToString()) as JsonArray
        assertEquals(s.beklenen.dosyaKayitSayilari["yorum"], yorumlar.size)
        val ilkYorum = (yorumlar.first() as JsonObject)["string_map_data"]!!.jsonObject["Comment"]!!.jsonObject["value"]!!.jsonPrimitive.content
        assertTrue(MetaMetin.duzelt(ilkYorum) != ilkYorum || ilkYorum.all { it.code < 0x80 }, "Yorum Meta gibi bozuk yazılmalı")
    }

    @Test
    fun `eklenen gece oruntusu ham zamanlardan aynen bulunur`() {
        val s = SahteInstagramUreteci().uret()
        val oturumlar = Oturumlar.bol(etkinlikZamanlari(dosyalar(s.zip)))
        val haftalik = Oturumlar.haftalikGecePayi(oturumlar).values.toList()
        assertEquals(s.beklenen.haftalikToplamOturum, haftalik.map { it.toplam }, "Oturum sayıları birebir tutmalı")
        assertEquals(s.beklenen.haftalikGeceOturumu, haftalik.map { it.gece }, "Gece oturumları birebir tutmalı")
        val degisim = assertNotNull(DegisimNoktasi.bul(haftalik.map { it.pay }))
        assertTrue(abs(degisim.indeks - s.beklenen.degisimHaftasi) <= 1, "Değişim haftası ${degisim.indeks}, beklenen ${s.beklenen.degisimHaftasi}")
        assertTrue(degisim.sonrakiOrtalama > degisim.oncekiOrtalama * 1.5, "Gece payı yaklaşık iki katına çıkmalı")
        assertTrue(DegisimNoktasi.karistirmaP(haftalik.map { it.pay }) < 0.01, "Eklenen değişim karıştırma testinden geçmeli")
    }

    @Test
    fun `oruntu eklenmeyen veride sahte degisim cok nadir cikar`() {
        // 40 farklı tohumla örüntüsüz veri: p < 0.05 çıkan oran yol haritasındaki ≤ %5 hedefini tutmalı.
        // Not: en uca yakın bölmeler gürültüde de büyük fark verebilir; bu yüzden ham fark değil p-değeri kullanılır.
        val sahteBulgu = (1L..40L).count { tohum ->
            val ayar = SahteInstagramUreteci.Ayar(tohum = tohum, gecePayiOnce = 0.15, gecePayiSonra = 0.15)
            val s = SahteInstagramUreteci(ayar).uret()
            val haftalik = Oturumlar.haftalikGecePayi(Oturumlar.bol(etkinlikZamanlari(dosyalar(s.zip)))).values.toList()
            DegisimNoktasi.karistirmaP(haftalik.map { it.pay }, deneme = 199) < 0.05
        }
        assertTrue(sahteBulgu <= 4, "Örüntüsüz 40 veri setinin $sahteBulgu tanesinde sahte değişim çıktı")
    }
}
