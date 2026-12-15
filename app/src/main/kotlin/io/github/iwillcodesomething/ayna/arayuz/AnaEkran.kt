package io.github.iwillcodesomething.ayna.arayuz

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import ayna.cekirdek.duello.DuelloAnalizi
import ayna.cekirdek.duello.DuelloKaydi
import ayna.cekirdek.duello.OgeSeti
import io.github.iwillcodesomething.ayna.BuildConfig
import io.github.iwillcodesomething.ayna.olcum.KullanimOlcumu
import io.github.iwillcodesomething.ayna.veri.CokmeKaydi
import io.github.iwillcodesomething.ayna.veri.SifreliVeritabani
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun AnaEkran(git: (Ekran) -> Unit) {
    val ctx = LocalContext.current
    var cokme by remember { mutableStateOf(CokmeKaydi.oku(ctx)) }
    Baslik()
    Text(
        "Ayna, kısa oyunlardaki seçimlerinden ve telefonu kullanma ritminden seni sana gösterir; her şey bu telefonda kalır.",
        style = MaterialTheme.typography.bodyLarge,
    )
    cokme?.let { metin ->
        Kart("Ayna son açılışta bir hatayla kapandı") {
            Text("Aşağıdaki teknik ayrıntıyı kopyalayıp iletirsen düzeltirim. Kişisel veri içermez.")
            SelectionContainer { Text(metin.take(1500), style = MaterialTheme.typography.bodySmall) }
            TextButton(onClick = { CokmeKaydi.temizle(ctx); cokme = null }) { Text("Kapat") }
        }
    }
    DuelloModulKarti(git)
    RitimModulKarti()
    SiradakiModuller()
    TextButton(onClick = { git(Ekran.Ayarlar) }) { Text("Gizlilik, veri silme ve sürüm (${BuildConfig.VERSION_NAME})") }
}

/** En çok verisi olan alan ve oradaki düello sayısı. */
private fun enDoluAlan(kayitlar: List<DuelloKaydi>) = kayitlar
    .filter { it.gecerli }
    .groupBy { OgeSeti.kimlige[it.solId]?.alan }
    .filterKeys { it != null }
    .maxByOrNull { it.value.size }
    ?.let { it.key!! to it.value.size }

@Composable
private fun DuelloModulKarti(git: (Ekran) -> Unit) {
    val ctx = LocalContext.current
    var kayitlar by remember { mutableStateOf<List<DuelloKaydi>?>(null) }
    var hata by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        try {
            kayitlar = withContext(Dispatchers.IO) { SifreliVeritabani.ac(ctx).use { it.duellolar() } }
        } catch (t: Throwable) {
            CokmeKaydi.yaz(ctx, "düello kayıtlarını okuma", t)
            hata = "Kayıtlar okunamadı: ${t.javaClass.simpleName}"
            kayitlar = emptyList()
        }
    }
    Kart("1 · Hızlı düello") {
        Text("İki seçenekten birine dokunursun (örneğin 🍕 Pizza mı 🍣 Suşi mi). Acele ettiğinde neyi, düşündüğünde neyi seçtiğini ve \"severim\" dediğinle gerçekten seçtiğinin tutup tutmadığını gösterir.")
        val k = kayitlar
        if (k == null) {
            Text("Yükleniyor…")
        } else {
            val dolu = enDoluAlan(k)
            if (dolu == null) {
                Text("Henüz oynamadın. Bir tur 40 seçim, yaklaşık 2 dakika.")
            } else {
                val (alan, sayi) = dolu
                val hedef = DuelloAnalizi.EN_AZ_DUELLO
                LinearProgressIndicator(progress = { (sayi.toFloat() / hedef).coerceAtMost(1f) }, modifier = Modifier.fillMaxWidth())
                val kalanTur = ((hedef - sayi).coerceAtLeast(0) + 39) / 40
                Text(
                    if (sayi >= hedef) "${alan.ad}: $sayi seçim, ilk sonuç hazır."
                    else "${alan.ad}: $sayi/$hedef seçim. İlk sonuca yaklaşık $kalanTur tur kaldı.",
                    fontWeight = FontWeight.SemiBold,
                )
                Text("Toplam ${k.size} seçim.", style = MaterialTheme.typography.bodySmall)
            }
        }
        hata?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { git(Ekran.Duello) }) { Text("Tur oyna") }
            if (!kayitlar.isNullOrEmpty()) OutlinedButton(onClick = { git(Ekran.DuelloSonuc(null)) }) { Text("Sonuçlar") }
        }
    }
}

@Composable
private fun RitimModulKarti() {
    val ctx = LocalContext.current
    val yasam = LocalLifecycleOwner.current
    var izin by remember { mutableStateOf(false) }
    var sonuc by remember { mutableStateOf<KullanimOlcumu.Sonuc?>(null) }
    var hata by remember { mutableStateOf<String?>(null) }
    var yenile by remember { mutableIntStateOf(0) }
    // Ayarlar'dan dönünce izni yeniden denetle.
    LaunchedEffect(yenile) {
        yasam.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            izin = runCatching { KullanimOlcumu.izinVarMi(ctx) }.getOrDefault(false)
            if (izin && sonuc == null) {
                try {
                    sonuc = withContext(Dispatchers.IO) { KullanimOlcumu.olc(ctx) }
                } catch (t: Throwable) {
                    CokmeKaydi.yaz(ctx, "kullanım ölçümü", t)
                    hata = "Ölçüm yapılamadı: ${t.javaClass.simpleName}"
                }
            }
        }
    }
    Kart("2 · Telefon ritmi") {
        Text("Android'in kendi kullanım kayıtlarından kilit açma, gece kullanımı ve uygulama geçişi ritmini çıkarır. Uygulama adları dışında içerik okunmaz.")
        val s = sonuc
        when {
            !izin -> {
                Text("Kullanım erişimi kapalı. Ayarlar'da Ayna'yı bulup açman gerekiyor.")
                OutlinedButton(onClick = { kullanimAyarlariniAc(ctx) }) { Text("İzin ver") }
            }
            s == null -> Text(hata ?: "Ölçülüyor…")
            else -> {
                val gun = s.gunOnce(s.enEskiOlay) ?: 0L
                val hedef = 28
                LinearProgressIndicator(progress = { (gun.toFloat() / hedef).coerceAtMost(1f) }, modifier = Modifier.fillMaxWidth())
                Text("Son 24 saatte ${s.son24SaatKilitAcma} kez kilit açtın, ${s.son24SaatUygulamaGecisi} kez bir uygulamaya geçtin.", fontWeight = FontWeight.SemiBold)
                Text("Telefonun $gun günlük ayrıntılı geçmiş tutuyor; ritim bulgusu $hedef gün ister. Ritim analizi bir sonraki sürümde.", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

private fun kullanimAyarlariniAc(ctx: android.content.Context) {
    val niyetler = listOf(
        Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS),
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")),
    )
    for (n in niyetler) {
        try {
            ctx.startActivity(n.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        } catch (_: ActivityNotFoundException) {
        } catch (_: SecurityException) {
        }
    }
}

@Composable
private fun SiradakiModuller() {
    Kart("Sırada") {
        listOf(
            "3 · Kendini tahmin: kendi seçimlerini önceden tahmin edip ne kadar tanıdığını ölçer.",
            "4 · Galeri hafızası: fotoğraflarının zamanını ve yerini (yüz tanıma olmadan) özetler.",
            "5 · Bir dakikalık serbest yazı: yazdıklarının konularını ve dilini zamanla izler.",
            "6 · Ses enerjisi: sesinin enerjisini ölçer, söylediklerini yazıya dökmez.",
        ).forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
    }
}
