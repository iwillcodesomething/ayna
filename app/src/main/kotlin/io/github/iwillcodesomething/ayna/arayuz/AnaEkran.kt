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
import androidx.compose.ui.platform.testTag
import ayna.cekirdek.modul.Durum
import ayna.cekirdek.modul.Moduller
import io.github.iwillcodesomething.ayna.BuildConfig
import io.github.iwillcodesomething.ayna.beyin.AynaBeyni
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
    FarkEtmediklerinKarti(git)
    DuelloModulKarti(git)
    RitimModulKarti()
    TahminModulKarti(git)
    SiradakiModuller(git)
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
        Text(Moduller.hizliDuello.kisaTanim)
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
    var durum by remember { mutableStateOf(AynaBeyni.sonDurum) }
    var hata by remember { mutableStateOf<String?>(null) }
    // Her açılışta (ve Ayarlar'dan dönünce) yeni kullanım olayları akışa eklenir, model öğrenir.
    LaunchedEffect(Unit) {
        yasam.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            izin = runCatching { KullanimOlcumu.izinVarMi(ctx) }.getOrDefault(false)
            try {
                durum = AynaBeyni.guncelle(ctx)
            } catch (t: Throwable) {
                CokmeKaydi.yaz(ctx, "model güncelleme", t)
                hata = "Model güncellenemedi: ${t.javaClass.simpleName}"
            }
        }
    }
    Kart("2 · Telefon ritmi") {
        Text(Moduller.telefonRitmi.kisaTanim)
        val d = durum
        when {
            !izin -> {
                Text("Kullanım erişimi kapalı. Ayarlar'da Ayna'yı bulup açman gerekiyor; açınca son 10 günü okurum.")
                OutlinedButton(onClick = { kullanimAyarlariniAc(ctx) }, modifier = Modifier.testTag("izin_ver")) { Text("İzin ver") }
            }
            d == null -> Text(hata ?: "Kullanım okunuyor ve model öğreniyor…")
            else -> {
                val hedef = 7.0
                LinearProgressIndicator(progress = { (d.gun / hedef).toFloat().coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                Text("Model ${d.uygulamaOlayi} uygulama açılışı ve ${d.duelloOlayi} düello seçiminden öğrendi (${"%.1f".format(d.gun)} gün).", fontWeight = FontWeight.SemiBold)
                if (d.siradaki.isNotEmpty()) {
                    Text("Şu an tahminim: sıradaki uygulaman " + d.siradaki.joinToString(", ") { "${it.first} (%${(it.second * 100).toInt()})" } + ".")
                }
                val s = d.sayac
                if (s.uygulamaN > 0) {
                    Text("Canlı isabet: ${s.uygulamaN} tahminin %${(100 * s.uygulamaModel / s.uygulamaN).toInt()}'ı doğru; basit yöntem %${(100 * s.uygulamaTaban / s.uygulamaN).toInt()}.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        hata?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
}

@Composable
private fun TahminModulKarti(git: (Ekran) -> Unit) {
    Kart("3 · Kendini tahmin") {
        Text(Moduller.kendiniTahmin.kisaTanim)
        Button(onClick = { git(Ekran.KendiniTahmin) }, modifier = Modifier.testTag("tahmin_ac")) { Text("Oyna") }
    }
}

@Composable
private fun FarkEtmediklerinKarti(git: (Ekran) -> Unit) {
    Kart("Fark etmediklerin") {
        Text("Bütün modüllerden toplanan veriyle, davranışında olup büyük olasılıkla fark etmediğin düzenler. Her birinin kanıtı yanında; sen \"bilmiyordum ama doğru / biliyordum / yanlış\" diye puanlarsın.")
        Button(onClick = { git(Ekran.FarkEtmediklerin) }, modifier = Modifier.testTag("fark_ac")) { Text("Bulgulara bak") }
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
private fun SiradakiModuller(git: (Ekran) -> Unit) {
    for ((i, m) in Moduller.hepsi.withIndex().drop(3)) {
        Kart("${i + 1} · ${m.ad}") {
            Text(m.kisaTanim)
            if (m.durum == Durum.SIRADA) Text("Sırada.", style = MaterialTheme.typography.bodySmall)
            else Button(onClick = { git(Ekran.Modul(m.kimlik)) }, modifier = Modifier.testTag("modul_${m.kimlik}")) { Text("Aç") }
        }
    }
}
