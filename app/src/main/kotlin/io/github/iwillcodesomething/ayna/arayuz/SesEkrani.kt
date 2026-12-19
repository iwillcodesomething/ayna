package io.github.iwillcodesomething.ayna.arayuz

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import ayna.cekirdek.birlesik.AkisOlayi
import ayna.cekirdek.birlesik.AkisTuru
import ayna.cekirdek.modul.Moduller
import ayna.cekirdek.ses.SesAnalizi
import io.github.iwillcodesomething.ayna.beyin.AynaBeyni
import io.github.iwillcodesomething.ayna.olcum.SesKaynagi
import io.github.iwillcodesomething.ayna.veri.CokmeKaydi
import io.github.iwillcodesomething.ayna.veri.SifreliVeritabani
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private const val KAYIT_SN = 20

private data class SesSonucu(val o: SesAnalizi.Olcum, val z: Double?, val sayi: Int)

@Composable
fun SesEkrani(geri: () -> Unit) {
    val ctx = LocalContext.current
    val kapsam = rememberCoroutineScope()
    var kayitta by remember { mutableStateOf(false) }
    var ilerleme by remember { mutableFloatStateOf(0f) }
    var sonuc by remember { mutableStateOf<SesSonucu?>(null) }
    var hata by remember { mutableStateOf<String?>(null) }

    fun basla() {
        kayitta = true
        hata = null
        sonuc = null
        kapsam.launch {
            try {
                var ornekler: FloatArray? = SesKaynagi.kaydet(KAYIT_SN) { ilerleme = it }
                val o = withContext(Dispatchers.Default) { SesAnalizi.olc(ornekler!!) }
                ornekler!!.fill(0f)
                ornekler = null // ham ses burada atılır
                val simdi = System.currentTimeMillis()
                val (z, sayi) = withContext(Dispatchers.IO) {
                    SifreliVeritabani.yazmaKilidi.withLock {
                        SifreliVeritabani.ac(ctx).use { db ->
                            if (!o.yeterli) return@use null to db.olcumler(AkisTuru.SES, "enerji_db").size
                            val gecmis = db.olcumler(AkisTuru.SES, "enerji_db").takeLast(30)
                            val z = SesAnalizi.saglamZ(o.enerjiDb, gecmis)
                            db.olcumEkle(simdi, AkisTuru.SES, buildMap {
                                put("enerji_db", o.enerjiDb)
                                o.f0Hz?.let { put("f0_hz", it) }
                                put("hece_hizi", o.heceHizi)
                                put("duraklama", o.duraklamaPayi)
                                put("konusma_sn", o.konusmaSn)
                            })
                            db.akisEkle(listOf(AkisOlayi(simdi, AkisTuru.SES, oge = "olcum", sayi = z)))
                            z to gecmis.size + 1
                        }
                    }
                }
                sonuc = SesSonucu(o, z, sayi)
                runCatching { AynaBeyni.guncelle(ctx) }
            } catch (t: Throwable) {
                CokmeKaydi.yaz(ctx, "ses ölçümü", t)
                hata = "Ölçüm yapılamadı: ${t.message ?: t.javaClass.simpleName}"
            } finally {
                kayitta = false
            }
        }
    }

    val izinIste = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { verildi ->
        if (verildi) basla() else hata = "Mikrofon izni verilmedi. Ölçüm için gerekli; ses kaydedilmez, yalnızca sayılar kalır."
    }

    GeriSatiri(geri)
    val s = sonuc
    when {
        kayitta -> {
            Text("Dinliyorum", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Bugün ne yaptığını ya da aklına ne geliyorsa anlat. ${KAYIT_SN - (ilerleme * KAYIT_SN).toInt()} saniye kaldı.")
            LinearProgressIndicator(progress = { ilerleme }, modifier = Modifier.fillMaxWidth())
        }
        s != null -> {
            Text("Ses ölçümü", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            if (!s.o.yeterli) {
                Kart("Yeterince duyamadım") {
                    Text("Konuşma 3 saniyeden kısa kaldı. Sessiz bir yerde, telefonu ağzından bir karış uzakta tutup tekrar dener misin?")
                }
            } else {
                Kart("Bugünkü ölçüm") {
                    val z = s.z
                    Text(
                        when {
                            z == null -> "Kendi olağanını öğrenmem için en az 5 ölçüm gerekiyor (şu an ${s.sayi})."
                            z >= 1.5 -> "Sesinin enerjisi bugün olağanından belirgin yüksek."
                            z <= -1.5 -> "Sesinin enerjisi bugün olağanından belirgin düşük."
                            else -> "Sesinin enerjisi bugün olağan aralığında."
                        },
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text("Ortalama ses yüksekliği: ${"%.1f".format(s.o.enerjiDb)} dB")
                    s.o.f0Hz?.let { Text("Ses perden (ortanca): ${it.toInt()} Hz") }
                    Text("Konuşma hızın: saniyede yaklaşık ${"%.1f".format(s.o.heceHizi)} hece")
                    Text("Duraklama payın: %${(s.o.duraklamaPayi * 100).toInt()}")
                    Text("Ses kaydı silindi; yalnızca bu sayılar kaldı.", style = MaterialTheme.typography.bodySmall)
                }
            }
            Button(onClick = { basla() }, modifier = Modifier.testTag("ses_tekrar")) { Text("Yeniden ölç") }
        }
        else -> {
            ModulAnlatimi(Moduller.sesEnerjisi)
            Button(
                onClick = {
                    val izinli = SesKaynagi.deneme != null ||
                        ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                    if (izinli) basla() else izinIste.launch(Manifest.permission.RECORD_AUDIO)
                },
                modifier = Modifier.testTag("ses_basla"),
            ) { Text("Ölçmeye başla (${KAYIT_SN} sn)") }
        }
    }
    hata?.let { Text(it, color = MaterialTheme.colorScheme.error) }
}
