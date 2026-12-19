package io.github.iwillcodesomething.ayna.arayuz

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import ayna.cekirdek.birlesik.AkisOlayi
import ayna.cekirdek.birlesik.AkisTuru
import ayna.cekirdek.modul.Moduller
import ayna.cekirdek.ses.SesAnalizi
import ayna.cekirdek.yazi.YaziAnalizi
import io.github.iwillcodesomething.ayna.beyin.AynaBeyni
import io.github.iwillcodesomething.ayna.veri.CokmeKaydi
import io.github.iwillcodesomething.ayna.veri.SifreliVeritabani
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private const val YAZI_SN = 60

private enum class YaziAsama { ANLATIM, YAZIYOR, SONUC }

@Composable
fun YaziEkrani(geri: () -> Unit) {
    val ctx = LocalContext.current
    val kapsam = rememberCoroutineScope()
    var asama by remember { mutableStateOf(YaziAsama.ANLATIM) }
    var metin by remember { mutableStateOf("") }
    var basMs by remember { mutableLongStateOf(0L) }
    var kalan by remember { mutableIntStateOf(YAZI_SN) }
    var sonuc by remember { mutableStateOf<YaziAnalizi.Olcum?>(null) }
    var toplam by remember { mutableIntStateOf(0) }
    var hata by remember { mutableStateOf<String?>(null) }

    fun bitir() {
        if (asama != YaziAsama.YAZIYOR) return
        val sure = if (basMs == 0L) YAZI_SN.toDouble() else ((System.currentTimeMillis() - basMs) / 1000.0).coerceIn(5.0, YAZI_SN.toDouble())
        val o = YaziAnalizi.olc(metin, sure)
        metin = "" // metin burada atılır; saklanmaz
        sonuc = o
        asama = YaziAsama.SONUC
        kapsam.launch {
            try {
                toplam = withContext(Dispatchers.IO) {
                    SifreliVeritabani.yazmaKilidi.withLock {
                        SifreliVeritabani.ac(ctx).use { db ->
                            val simdi = System.currentTimeMillis()
                            if (o.kelime >= 5) {
                                val z = SesAnalizi.saglamZ(o.tempo, db.olcumler(AkisTuru.YAZI, "tempo").takeLast(30))
                                db.olcumEkle(simdi, AkisTuru.YAZI, mapOf("tempo" to o.tempo, "kelime" to o.kelime.toDouble()))
                                val konular = o.konular.ifEmpty { listOf("diger") }
                                db.akisEkle(konular.mapIndexed { i, k -> AkisOlayi(simdi + i, AkisTuru.YAZI, oge = k, sayi = z) })
                            }
                            db.olcumler(AkisTuru.YAZI, "tempo").size
                        }
                    }
                }
                runCatching { AynaBeyni.guncelle(ctx) }
            } catch (t: Throwable) {
                CokmeKaydi.yaz(ctx, "serbest yazı", t)
                hata = "Kaydedilemedi: ${t.javaClass.simpleName}"
            }
        }
    }

    LaunchedEffect(asama, basMs) {
        if (asama == YaziAsama.YAZIYOR && basMs != 0L) {
            while (asama == YaziAsama.YAZIYOR) {
                kalan = (YAZI_SN - (System.currentTimeMillis() - basMs) / 1000).toInt().coerceAtLeast(0)
                if (kalan == 0) { bitir(); break }
                delay(250)
            }
        }
    }

    GeriSatiri(geri)
    when (asama) {
        YaziAsama.ANLATIM -> {
            ModulAnlatimi(Moduller.serbestYazi)
            Button(onClick = { asama = YaziAsama.YAZIYOR; basMs = 0L; kalan = YAZI_SN }, modifier = Modifier.testTag("yazi_basla")) { Text("Yazmaya başla") }
        }
        YaziAsama.YAZIYOR -> {
            Text("Aklına ne geliyorsa yaz", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(if (basMs == 0L) "Süre ilk harfle başlar: $YAZI_SN saniye." else "$kalan saniye kaldı.")
            LinearProgressIndicator(progress = { if (basMs == 0L) 0f else 1f - kalan / YAZI_SN.toFloat() }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(
                value = metin,
                onValueChange = { if (basMs == 0L && it.isNotEmpty()) basMs = System.currentTimeMillis(); metin = it },
                modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp).testTag("yazi_alan"),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, autoCorrectEnabled = false),
                placeholder = { Text("Bugün…") },
            )
            Text("Yazdığın saklanmaz. Bitince yalnızca kelime sayısı, yazma hızı ve hangi konuların geçtiği kalır.", style = MaterialTheme.typography.bodySmall)
            Button(onClick = { bitir() }, modifier = Modifier.testTag("yazi_bitir")) { Text("Bitir") }
        }
        YaziAsama.SONUC -> {
            val o = sonuc
            Text("Serbest yazı", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            if (o != null) {
                Kart("Bu yazı") {
                    Text("${o.kelime} kelime, dakikada ${o.tempo.toInt()} karakter.", fontWeight = FontWeight.SemiBold)
                    Text("Konular: " + (o.konular.map { YaziAnalizi.ad(it) }.ifEmpty { listOf("listedeki konulardan hiçbiri") }).joinToString(", "))
                    if (o.oneCikanlar.isNotEmpty()) Text("Öne çıkan kelimeler (kaydedilmedi): " + o.oneCikanlar.joinToString(", "), style = MaterialTheme.typography.bodySmall)
                    if (o.kelime < 5) Text("5 kelimeden kısa yazılar kaydedilmez.", style = MaterialTheme.typography.bodySmall)
                    Text("Toplam $toplam yazı. Konu değişimleri 14 yazıdan sonra Fark etmediklerin ekranına gelir.", style = MaterialTheme.typography.bodySmall)
                }
            }
            Button(onClick = { asama = YaziAsama.ANLATIM; sonuc = null }, modifier = Modifier.testTag("yazi_yeniden")) { Text("Yeni yazı") }
        }
    }
    hata?.let { Text(it, color = MaterialTheme.colorScheme.error) }
}
