package ayna.cekirdek

import ayna.cekirdek.metin.MetaMetin
import kotlin.test.Test
import kotlin.test.assertEquals

class MetaMetinTest {
    @Test
    fun `bozulan turkce metin geri duzelir`() {
        val asil = "Şahane ses, çok güzel 👏 ığüöç İĞÜÖÇ"
        val bozuk = MetaMetin.boz(asil)
        assertEquals("Å\u009eahane", bozuk.substring(0, 7))
        assertEquals(asil, MetaMetin.duzelt(bozuk))
    }

    @Test
    fun `bozuk olmayan metin degismez`() {
        assertEquals("düz metin", MetaMetin.duzelt("düz metin"))
        assertEquals("ascii", MetaMetin.duzelt("ascii"))
        assertEquals("café ü", MetaMetin.duzelt("café ü")) // geçersiz UTF-8 dizisi: aynen kalır
    }
}
