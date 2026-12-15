package io.github.iwillcodesomething.ayna

import android.content.pm.PackageManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import ayna.cekirdek.model.Kaynak
import ayna.cekirdek.model.Olay
import ayna.cekirdek.model.OlayTuru
import io.github.iwillcodesomething.ayna.arayuz.veritabaniSinamasi
import io.github.iwillcodesomething.ayna.veri.AnahtarKasasi
import io.github.iwillcodesomething.ayna.veri.SifreliVeritabani
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant

/** Emülatörde CI'da çalışır: şifreli veritabanı, anahtar ve izin denetimleri. */
@RunWith(AndroidJUnit4::class)
class SifreliVeritabaniTest {
    private val ctx get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun yazOkuVeSifreliDur() {
        val sonuc = veritabaniSinamasi(ctx)
        assertTrue(sonuc, sonuc.startsWith("Çalışıyor"))
    }

    @Test
    fun hepsiniSilAnahtariVeVeriyiYokEder() {
        SifreliVeritabani.ac(ctx).use { it.ekle(listOf(Olay(Instant.EPOCH, Kaynak.INSTAGRAM, OlayTuru.BEGENI, hedef = "x"))) }
        assertTrue(AnahtarKasasi.anahtarVarMi())
        SifreliVeritabani.hepsiniSil(ctx)
        assertFalse(AnahtarKasasi.anahtarVarMi())
        assertFalse(ctx.getDatabasePath(SifreliVeritabani.DOSYA).exists())
        // Yeniden açılınca yeni anahtarla boş veritabanı oluşur.
        SifreliVeritabani.ac(ctx).use { assertEquals(0L, it.sayi()) }
    }

    @Test
    fun internetIzniYok() {
        val bilgi = ctx.packageManager.getPackageInfo(ctx.packageName, PackageManager.GET_PERMISSIONS)
        val izinler = bilgi.requestedPermissions?.toList().orEmpty()
        assertFalse("İzinler: $izinler", "android.permission.INTERNET" in izinler)
    }

    @Test
    fun yedeklemeKapali() {
        val bilgi = ctx.packageManager.getApplicationInfo(ctx.packageName, 0)
        assertEquals(0, bilgi.flags and android.content.pm.ApplicationInfo.FLAG_ALLOW_BACKUP)
    }
}
