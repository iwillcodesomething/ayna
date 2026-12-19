package io.github.iwillcodesomething.ayna

import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.iwillcodesomething.ayna.veri.SifreliVeritabani
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Uygulamayı soğuk açar, ilk onayı geçer, bir düello turuna başlar, birkaç seçim yapar ve
 * sonuç ekranına ulaşır. Seçimlerin şifreli veritabanına yazıldığını denetler.
 */
@RunWith(AndroidJUnit4::class)
class AcilisVeDuelloTest {
    @get:Rule val kural = createAndroidComposeRule<MainActivity>()
    private val ctx get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun acilirTurOynanirSonucGorulur() {
        val once = SifreliVeritabani.ac(ctx).use { it.duellolar().size }
        if (kural.onAllNodesWithText("18 yaşından büyüğüm").fetchSemanticsNodes().isNotEmpty()) {
            kural.onNode(isToggleable()).performClick()
            kural.onNodeWithText("Devam").performClick()
        }
        kural.onNodeWithText("1 · Hızlı düello").assertExists()
        kural.onNodeWithText("2 · Telefon ritmi").assertExists()
        kural.onNodeWithText("Tur oyna").performScrollTo().performClick()
        kural.waitUntil(60_000) { kural.onAllNodesWithTag("basla").fetchSemanticsNodes().isNotEmpty() }
        kural.onNodeWithTag("basla").performScrollTo().performClick()
        repeat(4) { i ->
            kural.mainClock.advanceTimeBy(600)
            kural.waitForIdle()
            kural.onNodeWithTag(if (i % 2 == 0) "sol" else "sag").performClick()
        }
        kural.waitUntil(45_000) {
            SifreliVeritabani.ac(ctx).use { it.duellolar().size } >= once + 3
        }
        kural.onNodeWithText("Turu bitir").performClick()
        kural.waitUntil(60_000) { kural.onAllNodesWithText("Hızlı düello sonuçları").fetchSemanticsNodes().isNotEmpty() }
        kural.waitUntil(30_000) { kural.onAllNodesWithText("Seçimlerine göre en sevdiğin 5").fetchSemanticsNodes().isNotEmpty() }
    }
}
