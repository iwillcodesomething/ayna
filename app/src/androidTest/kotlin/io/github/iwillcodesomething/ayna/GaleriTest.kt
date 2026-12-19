package io.github.iwillcodesomething.ayna

import android.Manifest
import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import android.provider.MediaStore
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import ayna.cekirdek.birlesik.AkisTuru
import io.github.iwillcodesomething.ayna.veri.SifreliVeritabani
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Galeri hafızasının ana akışı: emülatöre üretilmiş (çizilmiş) birkaç resim eklenir, Ayna bunları cihaz içi modelle
 * inceler, konuları kaydeder. Gerçek fotoğraf yoktur.
 */
@RunWith(AndroidJUnit4::class)
class GaleriTest {
    @get:Rule(order = 0) val izin: GrantPermissionRule = GrantPermissionRule.grant(Manifest.permission.READ_MEDIA_IMAGES)
    @get:Rule(order = 1) val kural = createAndroidComposeRule<MainActivity>()
    private val ctx get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val eklenen = ArrayList<Uri>()

    @After fun sil() { eklenen.forEach { runCatching { ctx.contentResolver.delete(it, null, null) } } }

    private fun resimEkle(renk: Int, i: Int) {
        val bmp = Bitmap.createBitmap(640, 480, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(renk)
        val p = Paint().apply { color = Color.WHITE }
        c.drawCircle(320f, 240f, 60f + i * 20, p)
        val deger = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "ayna_test_$i.jpg")
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/AynaTest")
        }
        val uri = ctx.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, deger)!!
        ctx.contentResolver.openOutputStream(uri)!!.use { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        eklenen += uri
    }

    @Test
    fun fotograflarCihazdaIncelenirKonulariKaydedilir() {
        listOf(Color.BLUE, Color.GREEN, Color.RED, Color.YELLOW, Color.DKGRAY).forEachIndexed { i, r -> resimEkle(r, i) }
        val once = SifreliVeritabani.ac(ctx).use { it.fotoKonulari().values.sum() }
        if (kural.onAllNodesWithText("18 yaşından büyüğüm").fetchSemanticsNodes().isNotEmpty()) {
            kural.onNode(isToggleable()).performClick()
            kural.onNodeWithText("Devam").performClick()
        }
        kural.waitUntil(45_000) { kural.onAllNodesWithText("1 · Hızlı düello").fetchSemanticsNodes().isNotEmpty() }
        kural.onNodeWithTag("modul_M4").performScrollTo().performClick()
        kural.onNodeWithTag("galeri_tara").performScrollTo().performClick()
        kural.waitUntil(60_000) { kural.onAllNodesWithText("yeni fotoğraf incelendi", substring = true).fetchSemanticsNodes().isNotEmpty() }
        kural.waitUntil(45_000) { kural.onAllNodesWithText("Fotoğraflarının konuları").fetchSemanticsNodes().isNotEmpty() }
        val sonra = SifreliVeritabani.ac(ctx).use { it.fotoKonulari().values.sum() }
        assert(sonra >= once + 5) { "once=$once sonra=$sonra" }
        assert(SifreliVeritabani.ac(ctx).use { db -> db.akis().count { it.tur == AkisTuru.FOTO } } >= 5)
    }
}
