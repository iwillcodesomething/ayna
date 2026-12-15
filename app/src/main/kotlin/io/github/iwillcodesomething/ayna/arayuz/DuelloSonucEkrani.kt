package io.github.iwillcodesomething.ayna.arayuz

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ayna.cekirdek.analiz.Istatistik
import ayna.cekirdek.duello.Alan
import ayna.cekirdek.duello.Beyan
import ayna.cekirdek.duello.DuelloAnalizi
import ayna.cekirdek.duello.DuelloKaydi
import ayna.cekirdek.duello.DuelloKartlari
import ayna.cekirdek.duello.Mod
import ayna.cekirdek.duello.OgeSeti
import io.github.iwillcodesomething.ayna.veri.CokmeKaydi
import io.github.iwillcodesomething.ayna.veri.SifreliVeritabani
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

private val TR = Locale.forLanguageTag("tr")

/** Bir alanın ekranda gösterilecek hali; hesap arka planda yapılır. */
private data class AlanGorunumu(
    val alan: Alan,
    val gecerli: Int,
    /** İki mod birlikte, ön izleme sırası (en güçlüden). */
    val sira: List<String>,
    val hizliIlk: List<String>,
    val rahatIlk: List<String>,
    val beyan: Beyan?,
    val beyanYerleri: List<Pair<String, Int>>,
    val analiz: DuelloAnalizi.Sonuc?,
    val kartlar: List<String>,
)

private fun hesapla(kayitlar: List<DuelloKaydi>, beyanlar: Map<Alan, Beyan>): List<AlanGorunumu> {
    val alanlara = kayitlar.groupBy { OgeSeti.kimlige[it.solId]?.alan }.filterKeys { it != null }
    return alanlara.map { (alanN, liste) ->
        val alan = alanN!!
        val ogeler = OgeSeti.alanaGore.getValue(alan).map { it.id }
        val gecerli = liste.filter { it.gecerli }
        val birlesik = DuelloAnalizi.uydur(ogeler, gecerli)
        val sira = birlesik.entries.sortedByDescending { it.value }.map { it.key }
        val yeterli = gecerli.size >= DuelloAnalizi.EN_AZ_DUELLO
        val analiz = if (yeterli) DuelloAnalizi.analiz(alan, liste, bootstrap = 200, karistirma = 99) else null
        val hizliIlk = DuelloAnalizi.uydur(ogeler, gecerli.filter { it.mod == Mod.HIZLI })
            .entries.sortedByDescending { it.value }.take(5).map { it.key }
        val rahatIlk = DuelloAnalizi.uydur(ogeler, gecerli.filter { it.mod == Mod.RAHAT })
            .entries.sortedByDescending { it.value }.take(5).map { it.key }
        val beyan = beyanlar[alan]
        AlanGorunumu(
            alan = alan,
            gecerli = gecerli.size,
            sira = sira,
            hizliIlk = hizliIlk,
            rahatIlk = rahatIlk,
            beyan = beyan,
            beyanYerleri = beyan?.let { DuelloAnalizi.beyanKarsilastir(it, birlesik) } ?: emptyList(),
            analiz = analiz,
            kartlar = analiz?.let { DuelloKartlari.uret(it, beyan) } ?: emptyList(),
        )
    }.sortedByDescending { it.gecerli }
}

private fun ad(id: String) = OgeSeti.kimlige[id]?.let { "${it.emoji} ${it.metin}" } ?: id

@Composable
fun DuelloSonucEkrani(tur: TurOzeti?, git: (Ekran) -> Unit) {
    val ctx = LocalContext.current
    var gorunum by remember { mutableStateOf<List<AlanGorunumu>?>(null) }
    var hata by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        try {
            val (k, b) = withContext(Dispatchers.IO) {
                SifreliVeritabani.ac(ctx).use { it.duellolar() to it.sonBeyanlar() }
            }
            gorunum = withContext(Dispatchers.Default) { hesapla(k, b) }
        } catch (t: Throwable) {
            CokmeKaydi.yaz(ctx, "düello sonuçları", t)
            hata = "Sonuçlar hesaplanamadı: ${t.javaClass.simpleName}"
        }
    }
    GeriSatiri { git(Ekran.Ana) }
    Text("Hızlı düello sonuçları", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    tur?.let { TurOzetiKarti(it) }
    Button(onClick = { git(Ekran.Duello) }) { Text("Bir tur daha") }
    hata?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    val g = gorunum
    if (g == null && hata == null) Text("Hesaplanıyor…")
    g?.forEach { AlanKarti(it, git) }
}

@Composable
private fun TurOzetiKarti(t: TurOzeti) {
    val k = t.kayitlar
    fun ortanca(mod: Mod): String {
        val s = k.filter { it.mod == mod && it.gecerli }.map { it.tepkiMs!!.toDouble() }
        return if (s.isEmpty()) "-" else "%.2f sn".format(TR, Istatistik.yuzdelik(s, 0.5) / 1000)
    }
    val secilen = k.filter { it.secilenId != null }
    val sol = if (secilen.isEmpty()) 0 else secilen.count { it.solSecildi } * 100 / secilen.size
    val atlanan = k.count { it.secilenId == null }
    Kart("Bu tur: ${k.size} seçim") {
        Text("Karar verme sürende ortası: hızlı sorularda ${ortanca(Mod.HIZLI)}, rahat sorularda ${ortanca(Mod.RAHAT)}.")
        Text("Her 100 seçimin yaklaşık $sol tanesinde soldakine dokundun." + if (sol > 60 || sol < 40) " Bu, seçenekten çok ekranın bir yanına alıştığını gösterebilir; sonraki turda iki yana eşit bakmaya çalış." else "")
        if (atlanan > 0) Text("$atlanan soruda süre doldu, onlar sayılmadı.")
    }
}

@Composable
private fun AlanKarti(a: AlanGorunumu, git: (Ekran) -> Unit) {
    Kart(a.alan.ad) {
        val hedef = DuelloAnalizi.EN_AZ_DUELLO
        LinearProgressIndicator(progress = { (a.gecerli.toFloat() / hedef).coerceAtMost(1f) }, modifier = Modifier.fillMaxWidth())
        if (a.analiz == null) {
            Text("Bu konuda ${a.gecerli} seçim yaptın. Sonuç $hedef seçimde kesinleşir; o zamana kadar aşağıdaki sıralama değişebilir.", style = MaterialTheme.typography.bodySmall)
        } else {
            a.kartlar.forEach { Text("• $it") }
        }
        Text("Seçimlerine göre en sevdiğin 5", fontWeight = FontWeight.SemiBold)
        a.sira.take(5).forEachIndexed { i, id -> Text("${i + 1}. ${ad(id)}") }
        if (a.gecerli >= 40) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("Acele ettiğinde", fontWeight = FontWeight.SemiBold)
                    a.hizliIlk.take(3).forEach { Text(ad(it), style = MaterialTheme.typography.bodySmall) }
                }
                Column(Modifier.weight(1f)) {
                    Text("Düşündüğünde", fontWeight = FontWeight.SemiBold)
                    a.rahatIlk.take(3).forEach { Text(ad(it), style = MaterialTheme.typography.bodySmall) }
                }
            }
        }
        HorizontalDivider()
        val b = a.beyan
        if (b == null) {
            Text("Bu konuda en sevdiğin 5 şeyi kendin sıralarsan, söylediğinle seçtiğini karşılaştırırım.")
            OutlinedButton(onClick = { git(Ekran.BeyanAl(a.alan)) }) { Text("İlk 5'imi söyle") }
        } else {
            Text("Söylediğin ile seçtiğin", fontWeight = FontWeight.SemiBold)
            a.beyanYerleri.forEachIndexed { i, (id, yer) ->
                Text("Sen ${i + 1}. dedin: ${ad(id)}. Seçimlerinde $yer. sırada.")
            }
            val ortak = a.beyanYerleri.count { it.second <= 5 }
            Text("Söylediğin 5'ten $ortak tanesi seçimlerinde de ilk 5'te." + if (a.analiz == null) " Bu henüz kesinleşmedi." else "")
            OutlinedButton(onClick = { git(Ekran.BeyanAl(a.alan)) }) { Text("İlk 5'imi yeniden söyle") }
        }
    }
}
