package ayna.cekirdek

import ayna.cekirdek.analiz.DegisimNoktasi
import ayna.cekirdek.analiz.Oturumlar
import java.time.Duration
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class AnalizTest {
    private val t0 = Instant.parse("2025-03-03T10:00:00Z")

    @Test
    fun `bes dakikadan uzun bosluk yeni oturum baslatir`() {
        val z = listOf(0L, 60, 200, 200 + 301, 200 + 301 + 10, 5000).map { t0.plusSeconds(it) }
        val o = Oturumlar.bol(z.shuffled(java.util.Random(1)))
        assertEquals(listOf(3, 2, 1), o.map { it.olaySayisi })
        assertEquals(Duration.ofSeconds(200), o[0].sure)
    }

    @Test
    fun `tam bes dakika ayni oturumdur`() {
        val o = Oturumlar.bol(listOf(t0, t0.plusSeconds(300)))
        assertEquals(1, o.size)
    }

    @Test
    fun `degisim noktasi bulunur`() {
        val seri = List(12) { 0.12 } + List(14) { 0.25 }
        val s = assertNotNull(DegisimNoktasi.bul(seri))
        assertEquals(12, s.indeks)
        assertTrue(s.kazanc > 0.99)
    }

    @Test
    fun `kisa seride sonuc yok`() {
        assertEquals(null, DegisimNoktasi.bul(listOf(1.0, 2.0)))
    }
}
