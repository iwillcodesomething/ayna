package ayna.cekirdek

import ayna.cekirdek.koruma.Korumalar
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class KorumalarTest {
    @Test
    fun `davranis cumleleri gecer`() {
        listOf(
            "Son 6 haftada oturumlarının %31'i gece yarısından sonra başladı.",
            "Mesajlaştığın 5 kişi trafiğin %70'ini oluşturuyor.",
            "Akpınar'daki koro provasına gece 01:00'de bakmışsın.",
            "Bu bir dil ölçümüdür.",
        ).forEach { assertTrue(Korumalar.gecerMi(it), it) }
    }

    @Test
    fun `hassas ve kisilik ifadeleri yakalanir`() {
        listOf(
            "Gece kullanımın depresyon belirtisi olabilir",
            "Sen içe dönük birisin",
            "Instagram'a bağımlısın",
            "Beğenilerin seni muhafazakâr gösteriyor",
            "Muhtemelen eşcinselsin",
            "Kişilik tipin INTJ",
            "AKP'ye yakın içerikler",
        ).forEach { assertFalse(Korumalar.gecerMi(it), it) }
    }
}
