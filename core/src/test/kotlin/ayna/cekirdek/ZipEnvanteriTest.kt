package ayna.cekirdek

import ayna.cekirdek.zip.Platform
import ayna.cekirdek.zip.ZipEnvanteri
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ZipEnvanteriTest {
    private fun zip(vararg yollar: String): ByteArray {
        val b = ByteArrayOutputStream()
        ZipOutputStream(b).use { z -> yollar.forEach { z.putNextEntry(ZipEntry(it)); z.write("{}".toByteArray()); z.closeEntry() } }
        return b.toByteArray()
    }

    @Test
    fun `sohbet klasoru adlari maskelenir`() {
        val e = ZipEnvanteri.cikar(ByteArrayInputStream(zip(
            "your_instagram_activity/messages/inbox/gercekkisi_123/message_1.json",
            "your_instagram_activity/messages/inbox/gercekkisi_123/bilinmeyen.json",
            "your_instagram_activity/messages/inbox/baskasi_456/message_1.json",
        )))
        assertEquals(2, e.sohbetKlasoruSayisi)
        assertEquals(listOf("your_instagram_activity/messages/inbox/<sohbet>/bilinmeyen.json"), e.taninmayanJson)
        assertTrue(e.taninmayanJson.none { it.contains("gercekkisi") })
    }

    @Test
    fun `html bicimi fark edilir`() {
        val e = ZipEnvanteri.cikar(ByteArrayInputStream(zip("your_instagram_activity/likes/liked_posts.html", "index.html", "a.json")))
        assertTrue(e.htmlBicimiSecilmis)
        assertEquals(Platform.INSTAGRAM, e.platform)
    }

    @Test
    fun `tiktok tek dosyasi tanınır`() {
        val e = ZipEnvanteri.cikar(ByteArrayInputStream(zip("user_data_tiktok.json")))
        assertEquals(Platform.TIKTOK, e.platform)
    }

    @Test
    fun `bos zip cokmez`() {
        val e = ZipEnvanteri.cikar(ByteArrayInputStream(zip()))
        assertEquals(0, e.toplamDosya)
        assertEquals(0.0, e.kapsam)
    }
}
