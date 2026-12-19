package io.github.iwillcodesomething.ayna.arayuz

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import ayna.cekirdek.model.Kaynak
import ayna.cekirdek.model.Olay
import ayna.cekirdek.model.OlayTuru
import io.github.iwillcodesomething.ayna.BuildConfig
import io.github.iwillcodesomething.ayna.veri.SifreliVeritabani
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant

@Composable
fun AyarlarEkrani(geri: () -> Unit) {
    GeriSatiri(geri)
    Text("Gizlilik ve veri", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    Text("Sürüm ${BuildConfig.VERSION_NAME} · Android ${Build.VERSION.RELEASE} · ${Build.MANUFACTURER} ${Build.MODEL}", style = MaterialTheme.typography.bodySmall)
    GizlilikKarti()
    VeritabaniKarti()
    SilmeKarti()
}

@Composable
private fun GizlilikKarti() {
    val ctx = LocalContext.current
    val internetVar = remember { izinIstenmisMi(ctx, "android.permission.INTERNET") }
    Kart("Gizlilik durumu") {
        Text(if (internetVar) "Dikkat: Bu yapıda internet izni var. Lütfen bildir." else "İnternet izni: yok. Veri bu telefondan çıkamaz.")
        Text("Yedekleme: kapalı. Veritabanı: şifreli (anahtar Android Keystore'da).")
    }
}

private fun izinIstenmisMi(ctx: Context, izin: String): Boolean {
    val bilgi = ctx.packageManager.getPackageInfo(ctx.packageName, PackageManager.GET_PERMISSIONS)
    return bilgi.requestedPermissions?.contains(izin) == true
}

@Composable
private fun VeritabaniKarti() {
    val ctx = LocalContext.current
    val kapsam = rememberCoroutineScope()
    var mesaj by remember { mutableStateOf<String?>(null) }
    Kart("Şifreli veritabanı sınaması") {
        Text("1000 sahte kayıt yazar, geri okur ve siler; dosyanın diskte şifreli durduğunu denetler. Senin kayıtlarına dokunmaz.")
        Button(onClick = {
            mesaj = "Sınanıyor…"
            kapsam.launch { mesaj = withContext(Dispatchers.IO) { veritabaniSinamasi(ctx) } }
        }) { Text("Sına") }
        mesaj?.let { Text(it) }
    }
}

/** Uygulama içi sınama; androidTest'teki SifreliVeritabaniTest ile aynı adımlar. Yalnızca olay tablosunu kullanır. */
fun veritabaniSinamasi(ctx: Context): String = try {
    val bas = System.currentTimeMillis()
    val olaylar = List(1000) { i ->
        Olay(Instant.ofEpochSecond(1_736_000_000L + i * 60L), Kaynak.INSTAGRAM, if (i % 2 == 0) OlayTuru.GORME else OlayTuru.BEGENI, hedef = "sahte_hesap_${i % 37}")
    }
    val okunan = SifreliVeritabani.ac(ctx).use { db ->
        db.temizle()
        db.ekle(olaylar)
        val geri = db.hepsi()
        db.temizle()
        geri
    }
    val baslik = ByteArray(16)
    ctx.getDatabasePath(SifreliVeritabani.DOSYA).inputStream().use { girdi ->
        var n = 0
        while (n < baslik.size) {
            val r = girdi.read(baslik, n, baslik.size - n)
            if (r < 0) break
            n += r
        }
    }
    val duzMetin = String(baslik, Charsets.ISO_8859_1).startsWith("SQLite format 3")
    val sure = System.currentTimeMillis() - bas
    when {
        okunan != olaylar -> "Hata: yazılan ve okunan kayıtlar farklı (${okunan.size}/1000)."
        duzMetin -> "Hata: veritabanı dosyası şifresiz görünüyor."
        else -> "Çalışıyor: 1000 kayıt yazıldı, aynen okundu ve silindi ($sure ms). Dosya diskte şifreli."
    }
} catch (t: Throwable) {
    "Hata: ${t.javaClass.simpleName}: ${t.message}"
}

@Composable
private fun SilmeKarti() {
    val ctx = LocalContext.current
    var soruyor by remember { mutableStateOf(false) }
    var mesaj by remember { mutableStateOf<String?>(null) }
    Kart("Tüm verileri sil") {
        Text("Düellolarını, söylediklerini, veritabanını ve şifreleme anahtarını kalıcı olarak siler. Geri alınamaz.")
        Button(
            onClick = { soruyor = true },
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        ) { Text("Hepsini sil") }
        mesaj?.let { Text(it) }
    }
    if (soruyor) {
        AlertDialog(
            onDismissRequest = { soruyor = false },
            title = { Text("Her şey silinsin mi?") },
            text = { Text("Ayna'daki bütün veriler ve anahtar silinir. Kurtarılamaz.") },
            confirmButton = {
                TextButton(onClick = {
                    SifreliVeritabani.hepsiniSil(ctx)
                    io.github.iwillcodesomething.ayna.beyin.AynaBeyni.unut()
                    soruyor = false
                    mesaj = "Silindi."
                }) { Text("Sil") }
            },
            dismissButton = { TextButton(onClick = { soruyor = false }) { Text("Vazgeç") } },
        )
    }
}
