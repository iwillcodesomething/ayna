package io.github.iwillcodesomething.ayna.arayuz

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.ContextCompat
import ayna.cekirdek.galeri.GaleriKonulari
import ayna.cekirdek.modul.Moduller
import io.github.iwillcodesomething.ayna.beyin.AynaBeyni
import io.github.iwillcodesomething.ayna.olcum.GaleriSiniflandirici
import io.github.iwillcodesomething.ayna.olcum.GaleriTarama
import io.github.iwillcodesomething.ayna.veri.CokmeKaydi
import io.github.iwillcodesomething.ayna.veri.SifreliVeritabani
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private val GALERI_IZNI = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_IMAGES else Manifest.permission.READ_EXTERNAL_STORAGE

@Composable
fun GaleriEkrani(geri: () -> Unit) {
    val ctx = LocalContext.current
    val kapsam = rememberCoroutineScope()
    var taraniyor by remember { mutableStateOf(false) }
    var ilerleme by remember { mutableFloatStateOf(0f) }
    var konular by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var yeni by remember { mutableStateOf<Int?>(null) }
    var hata by remember { mutableStateOf<String?>(null) }
    val modelVar = remember { GaleriSiniflandirici.modelVarMi(ctx) }

    LaunchedEffect(Unit) {
        konular = withContext(Dispatchers.IO) { runCatching { SifreliVeritabani.ac(ctx).use { it.fotoKonulari() } }.getOrDefault(emptyMap()) }
    }

    fun tara() {
        taraniyor = true
        hata = null
        ilerleme = 0f
        kapsam.launch {
            try {
                val sayi = withContext(Dispatchers.Default) {
                    val incelenmis = SifreliVeritabani.ac(ctx).use { it.incelenmisFotolar() }
                    val fotolar = GaleriTarama.fotolar(ctx).filter { it.id !in incelenmis }
                    var n = 0
                    GaleriSiniflandirici.ac(ctx).use { s ->
                        for ((i, f) in fotolar.withIndex()) {
                            val bmp = GaleriTarama.onizleme(ctx, f.id) ?: continue
                            val (konu, _) = s.siniflandir(bmp)
                            bmp.recycle()
                            SifreliVeritabani.yazmaKilidi.withLock {
                                SifreliVeritabani.ac(ctx).use { db ->
                                    db.fotoEkle(f.id, f.zamanMs, konu.kimlik)
                                    db.akisEkle(listOf(GaleriTarama.olay(f, konu)))
                                }
                            }
                            n++
                            ilerleme = (i + 1f) / fotolar.size
                        }
                    }
                    n
                }
                yeni = sayi
                konular = withContext(Dispatchers.IO) { SifreliVeritabani.ac(ctx).use { it.fotoKonulari() } }
                runCatching { AynaBeyni.guncelle(ctx) }
            } catch (t: Throwable) {
                CokmeKaydi.yaz(ctx, "galeri taraması", t)
                hata = "Fotoğraflar incelenemedi: ${t.message ?: t.javaClass.simpleName}"
            } finally {
                taraniyor = false
            }
        }
    }

    val izinIste = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { verildi ->
        if (verildi) tara() else hata = "Fotoğraflara erişim verilmedi. Galeri hafızası için gerekli; fotoğraflar kopyalanmaz."
    }

    GeriSatiri(geri)
    ModulAnlatimi(Moduller.galeri)
    if (!modelVar) {
        Text("Bu derlemede görüntü modeli yok; galeri incelenemez.", color = MaterialTheme.colorScheme.error)
        return
    }
    if (taraniyor) {
        Text("Fotoğraflar inceleniyor…", fontWeight = FontWeight.SemiBold)
        LinearProgressIndicator(progress = { ilerleme }, modifier = Modifier.fillMaxWidth())
    } else {
        Button(
            onClick = {
                if (ContextCompat.checkSelfPermission(ctx, GALERI_IZNI) == PackageManager.PERMISSION_GRANTED) tara()
                else izinIste.launch(GALERI_IZNI)
            },
            modifier = Modifier.testTag("galeri_tara"),
        ) { Text(if (konular.isEmpty()) "Son 120 günü incele" else "Yeni fotoğrafları incele") }
    }
    yeni?.let { Text("$it yeni fotoğraf incelendi.", modifier = Modifier.testTag("galeri_sonuc")) }
    if (konular.isNotEmpty()) {
        val toplam = konular.values.sum()
        Kart("Fotoğraflarının konuları") {
            for ((k, n) in konular.entries.sortedByDescending { it.value }) {
                Text("${GaleriKonulari.ad(k)}: $n (%${100 * n / toplam})")
            }
            Text("Toplam $toplam fotoğraf. Konuların aylar içindeki kayması Fark etmediklerin ekranına gelir.", style = MaterialTheme.typography.bodySmall)
        }
    }
    hata?.let { Text(it, color = MaterialTheme.colorScheme.error) }
}
