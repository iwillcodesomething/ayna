package io.github.iwillcodesomething.ayna

import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import ayna.cekirdek.birlesik.AkisTuru
import ayna.cekirdek.ses.SentetikSes
import io.github.iwillcodesomething.ayna.olcum.SesKaynagi
import io.github.iwillcodesomething.ayna.veri.SifreliVeritabani
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Ses enerjisi ve serbest yazı modüllerinin ana akışı. Emülatörde mikrofon olmadığı için üretilmiş ses kullanılır. */
@RunWith(AndroidJUnit4::class)
class SesVeYaziTest {
    @get:Rule val kural = createAndroidComposeRule<MainActivity>()
    private val ctx get() = InstrumentationRegistry.getInstrumentation().targetContext

    @After fun temizle() { SesKaynagi.deneme = null }

    private fun onayiGec() {
        if (kural.onAllNodesWithText("18 yaşından büyüğüm").fetchSemanticsNodes().isNotEmpty()) {
            kural.onNode(isToggleable()).performClick()
            kural.onNodeWithText("Devam").performClick()
        }
        kural.waitUntil(15_000) { kural.onAllNodesWithText("1 · Hızlı düello").fetchSemanticsNodes().isNotEmpty() }
    }

    private fun bekle(metin: String, ms: Long = 30_000) =
        kural.waitUntil(ms) { kural.onAllNodesWithText(metin, substring = true).fetchSemanticsNodes().isNotEmpty() }

    @Test
    fun sesOlculurSayilarKaydedilirSesKaydedilmez() {
        SesKaynagi.deneme = SentetikSes.uret(f0 = 150.0)
        val once = SifreliVeritabani.ac(ctx).use { it.olcumler(AkisTuru.SES, "enerji_db").size }
        onayiGec()
        kural.onNodeWithTag("modul_M6").performScrollTo().performClick()
        kural.onNodeWithTag("ses_basla").performScrollTo().performClick()
        bekle("Ses kaydı silindi")
        bekle("150 Hz")
        kural.waitUntil(10_000) { SifreliVeritabani.ac(ctx).use { it.olcumler(AkisTuru.SES, "enerji_db").size } == once + 1 }
        // Uygulamanın dosyalarında ses dosyası yok.
        val sesDosyasi = ctx.filesDir.walkTopDown().plus(ctx.cacheDir.walkTopDown())
            .filter { it.isFile && it.extension.lowercase() in setOf("wav", "pcm", "3gp", "m4a", "aac", "ogg", "raw") }
        assert(sesDosyasi.none()) { "ses dosyası bulundu: ${sesDosyasi.toList()}" }
    }

    @Test
    fun serbestYaziKonulariBulurMetniSaklamaz() {
        val once = SifreliVeritabani.ac(ctx).use { it.olcumler(AkisTuru.YAZI, "tempo").size }
        onayiGec()
        kural.onNodeWithTag("modul_M5").performScrollTo().performClick()
        kural.onNodeWithTag("yazi_basla").performScrollTo().performClick()
        val ozel = "zümrütkanatlıbaykuş"
        kural.onNodeWithTag("yazi_alan").performTextInput("Bugün işte toplantı vardı, akşam koro provasına gittim ve $ozel diye bir kelime uydurdum.")
        kural.onNodeWithTag("yazi_bitir").performScrollTo().performClick()
        bekle("Konular:")
        bekle("Müzik")
        kural.waitUntil(10_000) { SifreliVeritabani.ac(ctx).use { it.olcumler(AkisTuru.YAZI, "tempo").size } == once + 1 }
        // Metin veritabanına girmedi: akıştaki YAZI olayları yalnızca konu kimliği taşır.
        val akis = SifreliVeritabani.ac(ctx).use { it.akis() }
        assert(akis.filter { it.tur == AkisTuru.YAZI }.none { (it.oge ?: "").contains(ozel) })
        assert(akis.filter { it.tur == AkisTuru.YAZI }.all { it.oge in ayna.cekirdek.yazi.YaziAnalizi.konular.map { k -> k.kimlik } + "diger" })
    }
}
