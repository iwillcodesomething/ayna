package io.github.iwillcodesomething.ayna

import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import ayna.cekirdek.birlesik.AkisTuru
import ayna.cekirdek.uretec.SahteHayat
import io.github.iwillcodesomething.ayna.veri.SifreliVeritabani
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Her modülün ana akışı uçtan uca: Kendini tahmin oyunu baştan sona oynanır; ortak akışa sahte (üretilmiş) bir
 * kullanım geçmişi yazılır, model öğrenir, Fark etmediklerin ekranında bulgu çıkar ve puanlanır.
 * Gerçek kişisel veri yoktur: kullanım geçmişi `SahteHayat` üretecindendir.
 */
@RunWith(AndroidJUnit4::class)
class ModulAkisTest {
    @get:Rule val kural = createAndroidComposeRule<MainActivity>()
    private val ctx get() = InstrumentationRegistry.getInstrumentation().targetContext

    private fun onayiGec() {
        if (kural.onAllNodesWithText("18 yaşından büyüğüm").fetchSemanticsNodes().isNotEmpty()) {
            kural.onNode(isToggleable()).performClick()
            kural.onNodeWithText("Devam").performClick()
        }
        kural.waitUntil(15_000) { kural.onAllNodesWithText("1 · Hızlı düello").fetchSemanticsNodes().isNotEmpty() }
    }

    private fun bekleTag(tag: String, ms: Long = 30_000) =
        kural.waitUntil(ms) { kural.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }

    private fun bekleMetin(metin: String, ms: Long = 60_000) =
        kural.waitUntil(ms) { kural.onAllNodesWithText(metin, substring = true).fetchSemanticsNodes().isNotEmpty() }

    @Test
    fun kendiniTahminOyunuBastanSonaOynanir() {
        val once = SifreliVeritabani.ac(ctx).use { it.tahminOzeti().first }
        onayiGec()
        kural.onNodeWithTag("tahmin_ac").performScrollTo().performClick()
        bekleTag("tahmin_basla")
        kural.onNodeWithTag("tahmin_basla").performScrollTo().performClick()
        repeat(20) { i ->
            bekleTag(if (i % 2 == 0) "tahmin_sol" else "tahmin_sag")
            kural.onNodeWithTag(if (i % 2 == 0) "tahmin_sol" else "tahmin_sag").performClick()
            bekleTag("tahmin_devam")
            kural.onNodeWithTag("tahmin_devam").performClick()
        }
        bekleMetin("Kendini tahmin sonucu")
        bekleMetin("seçiminin")
        kural.waitUntil(30_000) { SifreliVeritabani.ac(ctx).use { it.tahminOzeti().first } >= once + 20 }
    }

    @Test
    fun ortakAkistanBulguCikarVePuanlanir() {
        // Sahte 4 haftalık kullanım geçmişi ortak akışa yazılır (düellolar hariç; onlar kendi tablosunda).
        val sahte = SahteHayat(tohum = 3, gun = 28).uret().filter { it.tur != AkisTuru.DUELLO }
        SifreliVeritabani.ac(ctx).use { db -> if (db.akisSayisi(AkisTuru.UYGULAMA) == 0L) db.akisEkle(sahte) }
        onayiGec()
        kural.onNodeWithTag("fark_ac").performScrollTo().performClick()
        bekleMetin("Bu ekran ne?")
        bekleMetin("Otomatik zincir", 120_000)
        val once = SifreliVeritabani.ac(ctx).use { it.puanlar().size }
        kural.onAllNodesWithTag("puan_BILMIYORDUM_DOGRU").onFirst().performScrollTo().performClick()
        kural.waitUntil(10_000) { SifreliVeritabani.ac(ctx).use { it.puanlar().size } == once + 1 }
        bekleMetin("bilmiyordum ama doğru\" dedin")
    }

    @Test
    fun anaEkrandaButunModullerVar() {
        onayiGec()
        for (b in listOf("Fark etmediklerin", "1 · Hızlı düello", "2 · Telefon ritmi", "3 · Kendini tahmin")) {
            kural.onAllNodesWithText(b).onFirst().assertExists()
        }
    }
}
