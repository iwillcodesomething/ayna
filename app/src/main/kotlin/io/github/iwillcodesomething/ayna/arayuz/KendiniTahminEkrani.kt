package io.github.iwillcodesomething.ayna.arayuz

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ayna.cekirdek.birlesik.AkisOlayi
import ayna.cekirdek.birlesik.AkisTuru
import ayna.cekirdek.birlesik.AynaModeli
import ayna.cekirdek.birlesik.TabanCizgileri
import ayna.cekirdek.birlesik.TahminKilidi
import ayna.cekirdek.duello.DuelloKaydi
import ayna.cekirdek.duello.DuelloPlanlayici
import ayna.cekirdek.duello.Mod
import ayna.cekirdek.duello.Oge
import ayna.cekirdek.duello.PlanliDuello
import ayna.cekirdek.modul.Moduller
import io.github.iwillcodesomething.ayna.beyin.AynaBeyni
import io.github.iwillcodesomething.ayna.veri.CokmeKaydi
import io.github.iwillcodesomething.ayna.veri.SifreliVeritabani
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.Instant
import kotlin.random.Random

private enum class TahminAsama { YUKLENIYOR, ANLATIM, OYUN, SONUC }

/** Kilitli tek bir tahmin: seçimden önce yalnızca kodun ilk 6 karakteri görünür. */
private data class KilitliTahmin(val tahmin: Oge, val olasilik: Double, val tuz: String, val ozet: String, val tabanTahmin: Oge)

private const val OYUN_BOYU = 20

@Composable
fun KendiniTahminEkrani(modifier: Modifier, geri: () -> Unit) {
    val ctx = LocalContext.current
    val kapsam = rememberCoroutineScope()
    var asama by remember { mutableStateOf(TahminAsama.YUKLENIYOR) }
    var hata by remember { mutableStateOf<String?>(null) }
    var tur by remember { mutableStateOf<List<PlanliDuello>>(emptyList()) }
    var model by remember { mutableStateOf<AynaModeli?>(null) }
    var taban by remember { mutableStateOf<TabanCizgileri?>(null) }
    var genel by remember { mutableStateOf(Triple(0, 0, 0)) }
    var durum by remember { mutableStateOf<AynaBeyni.Durum?>(null) }
    var bilinen by remember { mutableIntStateOf(0) }
    var tabanBilinen by remember { mutableIntStateOf(0) }
    var oynanan by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        try {
            durum = AynaBeyni.sonDurum ?: AynaBeyni.guncelle(ctx)
            val (gecmis, ozet) = withContext(Dispatchers.IO) { SifreliVeritabani.ac(ctx).use { it.duellolar() to it.tahminOzeti() } }
            genel = ozet
            // Oyun yalnızca RAHAT sorulardan: tahmin, düşünülmüş seçim üzerine.
            tur = DuelloPlanlayici(turBoyu = OYUN_BOYU * 2).turHazirla(gecmis, Random(System.nanoTime()))
                .filter { it.mod == Mod.RAHAT }.take(OYUN_BOYU)
            model = withContext(Dispatchers.Default) { AynaBeyni.modelKopyasi() }
            taban = AynaBeyni.taban
            asama = TahminAsama.ANLATIM
        } catch (t: Throwable) {
            CokmeKaydi.yaz(ctx, "kendini tahmin hazırlama", t)
            hata = "Oyun hazırlanamadı: ${t.javaClass.simpleName}: ${t.message}"
        }
    }

    val kaydir = if (asama == TahminAsama.OYUN) Modifier else Modifier.verticalScroll(rememberScrollState())
    Column(modifier.fillMaxSize().then(kaydir), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Spacer(Modifier.height(8.dp))
        val h = hata
        if (h != null) {
            Text(h, color = MaterialTheme.colorScheme.error)
            TextButton(onClick = geri) { Text("‹ Ana ekran") }
            return@Column
        }
        when (asama) {
            TahminAsama.YUKLENIYOR -> Text("Model yükleniyor…")
            TahminAsama.ANLATIM -> {
                ModulAnlatimi(Moduller.kendiniTahmin)
                CanliIsabetKarti(durum, genel)
                Button(onClick = { asama = TahminAsama.OYUN }, modifier = Modifier.testTag("tahmin_basla")) { Text("Başla") }
                TextButton(onClick = geri) { Text("‹ Ana ekran") }
            }
            TahminAsama.OYUN -> TahminOyunu(
                tur = tur,
                model = model,
                taban = taban,
                kaydet = { kayit, k, gercek ->
                    oynanan++
                    val modelDogru = k.tahmin.id == gercek.id
                    val tabanDogru = k.tabanTahmin.id == gercek.id
                    if (modelDogru) bilinen++
                    if (tabanDogru) tabanBilinen++
                    // Oyun içinde model bu seçimden de öğrenir (kopyası üzerinde; asıl model bir sonraki açılışta öğrenir).
                    kayit.secilenId?.let { s ->
                        val o = AkisOlayi(kayit.zaman.toEpochMilli(), AkisTuru.DUELLO, oge = s, karsi = kayit.kaybedenId, hizli = false)
                        runCatching { model?.isle(o) }
                        runCatching { taban?.ogren(o) }
                    }
                    kapsam.launch {
                        try {
                            withContext(Dispatchers.IO) {
                                SifreliVeritabani.yazmaKilidi.withLock { SifreliVeritabani.ac(ctx).use {
                                    it.duelloEkle(kayit)
                                    it.tahminEkle(kayit.zaman.toEpochMilli(), k.ozet, k.tuz, k.tahmin.id, gercek.id, modelDogru, tabanDogru)
                                } }
                            }
                        } catch (t: Throwable) {
                            CokmeKaydi.yaz(ctx, "tahmin kaydı", t)
                        }
                    }
                },
                bitti = {
                    asama = TahminAsama.SONUC
                    kapsam.launch {
                        genel = withContext(Dispatchers.IO) { SifreliVeritabani.ac(ctx).use { it.tahminOzeti() } }
                        runCatching { durum = AynaBeyni.guncelle(ctx) }
                    }
                },
            )
            TahminAsama.SONUC -> {
                Text("Kendini tahmin sonucu", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Kart("Bu oyun") {
                    Text("$oynanan seçiminin $bilinen tanesini sen seçmeden önce bildim.", fontWeight = FontWeight.SemiBold)
                    Text("Basit yöntem (seçimlerinden çıkan sıralama, Bradley–Terry) aynı sorularda $tabanBilinen tanesini bildi.")
                    if (oynanan > 0 && bilinen * 10 >= oynanan * 8) Text("Bu konuda seçimlerin büyük ölçüde önceden bilinebiliyor.")
                    if (oynanan > 0 && bilinen * 10 <= oynanan * 6) Text("Bu konuda seçimlerini önceden bilmek zor: ya henüz az veri var ya da gerçekten her seferinde yeniden karar veriyorsun.")
                }
                CanliIsabetKarti(durum, genel)
                Button(onClick = geri) { Text("Ana ekran") }
            }
        }
    }
}

@Composable
private fun CanliIsabetKarti(durum: AynaBeyni.Durum?, genel: Triple<Int, Int, Int>) {
    Kart("Seni ne kadar önceden biliyorum?") {
        val (n, m, t) = genel
        if (n == 0) Text("Henüz kilitli tahmin yok.")
        else Text("Bütün oyunlarda: $n seçimden $m tanesini bildim (%${100 * m / n}); basit yöntem $t tanesini (%${100 * t / n}).")
        val s = durum?.sayac
        if (s == null || s.uygulamaN == 0) {
            Text("Telefonda sıradaki uygulamanı tahmin etmek için kullanım erişimi ve birkaç günlük kullanım gerekiyor. İlk okumada model geçmişinden öğrenir; isabet bundan sonraki açılışlarda sayılmaya başlar.", style = MaterialTheme.typography.bodySmall)
        } else {
            val mo = 100 * s.uygulamaModel / s.uygulamaN
            val ta = 100 * s.uygulamaTaban / s.uygulamaN
            Text("Telefonda sıradaki uygulamanı ${s.uygulamaN} kez önceden tahmin ettim: %${mo.toInt()} doğru. Saate ve önceki uygulamaya bakan basit yöntem: %${ta.toInt()}.")
        }
        val sira = durum?.siradaki.orEmpty()
        if (sira.isNotEmpty()) {
            Text("Şu an tahminim: sıradaki uygulaman büyük olasılıkla " + sira.joinToString(", ") { "${it.first} (%${(it.second * 100).toInt()})" } + ".", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun TahminOyunu(
    tur: List<PlanliDuello>,
    model: AynaModeli?,
    taban: TabanCizgileri?,
    kaydet: (DuelloKaydi, KilitliTahmin, Oge) -> Unit,
    bitti: () -> Unit,
) {
    var indeks by remember { mutableIntStateOf(0) }
    var secilen by remember { mutableStateOf<Oge?>(null) }
    var cizimNanos by remember { mutableStateOf(0L) }
    var bilinen by remember { mutableIntStateOf(0) }

    if (indeks >= tur.size) {
        LaunchedEffect(Unit) { bitti() }
        Text("Kaydediliyor…")
        return
    }
    val d = tur[indeks]
    val kilit = remember(indeks) {
        val simdi = System.currentTimeMillis()
        val p = runCatching { model?.duelloOlasiligi(d.sol.id, d.sag.id, false, simdi) }.getOrNull() ?: 0.5
        val pt = runCatching {
            taban?.duelloOlasiligi(AkisOlayi(simdi, AkisTuru.DUELLO, oge = d.sol.id, karsi = d.sag.id))
                ?.get(TabanCizgileri.DuelloYontemi.BT)
        }.getOrNull() ?: 0.5
        val tahmin = if (p >= 0.5) d.sol else d.sag
        val tuz = (1..4).joinToString("") { "%02x".format(Random.nextInt(256)) }
        KilitliTahmin(tahmin, maxOf(p, 1 - p), tuz, TahminKilidi.ozet(tahmin.id, tuz), if (pt >= 0.5) d.sol else d.sag)
    }
    LaunchedEffect(indeks) {
        secilen = null
        cizimNanos = withFrameNanos { it }
    }

    LinearProgressIndicator(progress = { indeks.toFloat() / tur.size }, modifier = Modifier.fillMaxWidth())
    Text("${indeks + 1}. seçim / ${tur.size} · ${d.alan.ad} · şu ana kadar $bilinen doğru tahmin", style = MaterialTheme.typography.bodySmall)
    Text(
        "Tahminim kilitlendi · kod ${kilit.ozet.take(6)}",
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.fillMaxWidth(),
        textAlign = TextAlign.Center,
    )
    Text("Sen seç, sonra tahminimi açacağım.", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
    Spacer(Modifier.height(12.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        for ((oge, etiket) in listOf(d.sol to "tahmin_sol", d.sag to "tahmin_sag")) {
            val s = secilen
            Card(
                onClick = {
                    if (secilen == null) {
                        val tepki = (System.nanoTime() - cizimNanos) / 1_000_000
                        secilen = oge
                        if (oge.id == kilit.tahmin.id) bilinen++
                        val kayit = DuelloKaydi(Instant.now(), Mod.RAHAT, d.sol.id, d.sag.id, oge.id, tepki)
                        kaydet(kayit, kilit, oge)
                    }
                },
                modifier = Modifier.weight(1f).height(170.dp).testTag(etiket),
                colors = CardDefaults.cardColors(
                    containerColor = if (s != null && s.id == oge.id) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                ),
            ) {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                    Text(oge.emoji, fontSize = 44.sp)
                    Text(oge.metin, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                }
            }
        }
    }
    val s = secilen
    if (s != null) {
        val dogru = s.id == kilit.tahmin.id
        Kart(if (dogru) "Bildim" else "Bilemedim") {
            Text("Tahminim: ${kilit.tahmin.emoji} ${kilit.tahmin.metin} (%${(kilit.olasilik * 100).toInt()} emindim).")
            Text("Kilidin doğrulaması: \"${kilit.tahmin.id}\" ve tuz \"${kilit.tuz}\" SHA-256 ile ${kilit.ozet.take(6)}… kodunu verir.", style = MaterialTheme.typography.bodySmall)
        }
        Button(onClick = { indeks++ }, modifier = Modifier.testTag("tahmin_devam")) { Text(if (indeks + 1 < tur.size) "Sonraki" else "Sonucu gör") }
    }
    Spacer(Modifier.height(12.dp))
    TextButton(onClick = bitti) { Text("Oyunu bitir") }
}
