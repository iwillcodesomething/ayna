package io.github.iwillcodesomething.ayna.arayuz

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ayna.cekirdek.duello.DuelloKaydi
import ayna.cekirdek.duello.DuelloPlanlayici
import ayna.cekirdek.duello.Mod
import ayna.cekirdek.duello.Oge
import ayna.cekirdek.duello.PlanliDuello
import io.github.iwillcodesomething.ayna.veri.CokmeKaydi
import io.github.iwillcodesomething.ayna.veri.SifreliVeritabani
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import kotlin.random.Random

/** Bir turun kısa özeti; sonuç ekranının başında gösterilir. */
data class TurOzeti(val kayitlar: List<DuelloKaydi>)

private enum class Asama { YUKLENIYOR, ANLATIM, OYUN }

@Composable
fun DuelloEkrani(modifier: Modifier, bitti: (TurOzeti) -> Unit, vazgec: () -> Unit) {
    val ctx = LocalContext.current
    val kapsam = rememberCoroutineScope()
    val planlayici = remember { DuelloPlanlayici() }
    var tur by remember { mutableStateOf<List<PlanliDuello>>(emptyList()) }
    var asama by remember { mutableStateOf(Asama.YUKLENIYOR) }
    var hata by remember { mutableStateOf<String?>(null) }
    val kayitlar = remember { mutableStateListOf<DuelloKaydi>() }

    LaunchedEffect(Unit) {
        try {
            val gecmis = withContext(Dispatchers.IO) { SifreliVeritabani.ac(ctx).use { it.duellolar() } }
            tur = planlayici.turHazirla(gecmis, Random(System.nanoTime()))
            asama = Asama.ANLATIM
        } catch (t: Throwable) {
            CokmeKaydi.yaz(ctx, "tur hazırlama", t)
            hata = "Tur hazırlanamadı: ${t.javaClass.simpleName}: ${t.message}"
        }
    }

    Column(modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Spacer(Modifier.height(8.dp))
        val h = hata
        if (h != null) {
            Text(h, color = MaterialTheme.colorScheme.error)
            TextButton(onClick = vazgec) { Text("‹ Ana ekran") }
        } else when (asama) {
            Asama.YUKLENIYOR -> Text("Tur hazırlanıyor…")
            Asama.ANLATIM -> {
                Text("Hızlı düello", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Bu tur: ${tur.firstOrNull()?.alan?.ad ?: ""}, ${tur.size} düello.")
                Text("Üstte HIZLI yazıyorsa ilk aklına geleni seç: seçenekler 0,8 saniye sonra kaybolur, yine de yerlerine dokunabilirsin. 4 saniyede seçmezsen düello atlanır.")
                Text("Üstte RAHAT yazıyorsa acele etme, düşünerek seç.")
                Text("Doğru ya da yanlış cevap yok. Yarıda bırakırsan oynadığın kısım kaydedilir.", style = MaterialTheme.typography.bodySmall)
                Button(onClick = { asama = Asama.OYUN }, modifier = Modifier.testTag("basla")) { Text("Başla") }
                TextButton(onClick = vazgec) { Text("‹ Ana ekran") }
            }
            Asama.OYUN -> DuelloOyunu(
                tur = tur,
                kaydet = { k ->
                    kayitlar += k
                    kapsam.launch {
                        try {
                            withContext(Dispatchers.IO) { SifreliVeritabani.ac(ctx).use { it.duelloEkle(k) } }
                        } catch (t: Throwable) {
                            CokmeKaydi.yaz(ctx, "düello kaydı", t)
                        }
                    }
                },
                planlayici = planlayici,
                bitti = { bitti(TurOzeti(kayitlar.toList())) },
                birak = { if (kayitlar.isEmpty()) vazgec() else bitti(TurOzeti(kayitlar.toList())) },
            )
        }
    }
}

@Composable
private fun DuelloOyunu(
    tur: List<PlanliDuello>,
    kaydet: (DuelloKaydi) -> Unit,
    planlayici: DuelloPlanlayici,
    bitti: () -> Unit,
    birak: () -> Unit,
) {
    var indeks by remember { mutableIntStateOf(0) }
    var gorunur by remember { mutableStateOf(false) }
    var hazir by remember { mutableStateOf(false) }
    // Seçeneklerin ekrana çizildiği karenin zamanı (System.nanoTime tabanı).
    var cizimNanos by remember { mutableStateOf(0L) }
    var cevaplandi by remember { mutableStateOf(false) }

    if (indeks >= tur.size) {
        LaunchedEffect(Unit) { bitti() }
        Text("Kaydediliyor…")
        return
    }
    val d = tur[indeks]

    fun ilerle(secilen: Oge?, tepkiMs: Long?) {
        if (cevaplandi) return
        cevaplandi = true
        kaydet(planlayici.kaydet(d, Instant.now(), secilen, tepkiMs))
        indeks++
    }

    LaunchedEffect(indeks) {
        cevaplandi = false
        hazir = false
        gorunur = false
        delay(450) // iki düello arasında kısa boşluk
        gorunur = true
        hazir = true
        cizimNanos = withFrameNanos { it }
        if (d.mod == Mod.HIZLI) {
            delay(DuelloKaydi.HIZLI_GORUNME_MS)
            gorunur = false
            delay(DuelloKaydi.ZAMAN_ASIMI_MS - DuelloKaydi.HIZLI_GORUNME_MS)
            ilerle(null, null)
        }
    }

    LinearProgressIndicator(progress = { indeks.toFloat() / tur.size }, modifier = Modifier.fillMaxWidth())
    Text("${indeks + 1}/${tur.size} · ${d.alan.ad}", style = MaterialTheme.typography.bodySmall)
    val hizli = d.mod == Mod.HIZLI
    Text(
        if (hizli) "HIZLI" else "RAHAT",
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        color = if (hizli) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
        modifier = Modifier.fillMaxWidth(),
        textAlign = TextAlign.Center,
    )
    Text(
        if (hizli) "İlk aklına geleni seç" else "Düşünerek seç",
        modifier = Modifier.fillMaxWidth(),
        textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(24.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        for ((oge, etiket) in listOf(d.sol to "sol", d.sag to "sag")) {
            SecenekKarti(
                oge = oge,
                gorunur = gorunur,
                hazir = hazir,
                modifier = Modifier.weight(1f).testTag(etiket),
                secildi = {
                    if (hazir && !cevaplandi) {
                        val tepki = (System.nanoTime() - cizimNanos) / 1_000_000
                        ilerle(oge, tepki)
                    }
                },
                anahtar = indeks,
            )
        }
    }
    Spacer(Modifier.height(24.dp))
    TextButton(onClick = birak) { Text("Turu bitir") }
}

@Composable
private fun SecenekKarti(oge: Oge, gorunur: Boolean, hazir: Boolean, modifier: Modifier, secildi: () -> Unit, anahtar: Int) {
    Card(
        modifier = modifier
            .height(200.dp)
            // Dokunuşun bırakıldığı değil, ekrana değdiği an ölçülür.
            .pointerInput(anahtar) { detectTapGestures(onPress = { secildi() }) },
        colors = CardDefaults.cardColors(
            containerColor = if (hazir) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Box(Modifier.fillMaxSize().padding(12.dp), contentAlignment = Alignment.Center) {
            if (gorunur) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(oge.emoji, fontSize = 48.sp)
                    Text(oge.metin, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                }
            } else if (hazir) {
                Text("?", fontSize = 40.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
