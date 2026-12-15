package ayna.cekirdek

import ayna.cekirdek.model.Kaynak
import ayna.cekirdek.model.Olay
import ayna.cekirdek.model.OlayTuru
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertFailsWith

class OlayTest {
    @Test
    fun `gelen mesajin metni olaya yazilamaz`() {
        assertFailsWith<IllegalArgumentException> {
            Olay(Instant.EPOCH, Kaynak.INSTAGRAM, OlayTuru.MESAJ_ALMA, hedef = "biri", metin = "gizli")
        }
        Olay(Instant.EPOCH, Kaynak.INSTAGRAM, OlayTuru.MESAJ_ALMA, hedef = "biri")
        Olay(Instant.EPOCH, Kaynak.INSTAGRAM, OlayTuru.MESAJ_GONDERME, hedef = "biri", metin = "benim metnim")
    }

    @Test
    fun `negatif sure reddedilir`() {
        assertFailsWith<IllegalArgumentException> {
            Olay(Instant.EPOCH, Kaynak.TELEFON, OlayTuru.UYGULAMA_KULLANIMI, sureMs = -1)
        }
    }
}
