package io.github.iwillcodesomething.ayna.arayuz

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ayna.cekirdek.model.Kaynak
import ayna.cekirdek.model.Olay
import ayna.cekirdek.model.OlayTuru
import ayna.cekirdek.zip.Envanter
import ayna.cekirdek.zip.Platform
import ayna.cekirdek.zip.ZipEnvanteri
import io.github.iwillcodesomething.ayna.BuildConfig
import io.github.iwillcodesomething.ayna.olcum.KullanimOlcumu
import io.github.iwillcodesomething.ayna.veri.SifreliVeritabani
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val TERCIHLER = "ayna_tercihler"
private const val ONAY_ANAHTARI = "ilk_onay_verildi"

@Composable
fun AynaUygulamasi() {
    val ctx = LocalContext.current
    val koyu = isSystemInDarkTheme()
    val renkler = when {
        Build.VERSION.SDK_INT >= 31 && koyu -> dynamicDarkColorScheme(ctx)
        Build.VERSION.SDK_INT >= 31 -> dynamicLightColorScheme(ctx)
        koyu -> darkColorScheme()
        else -> lightColorScheme()
    }
    MaterialTheme(colorScheme = renkler) {
        val tercihler = remember { ctx.getSharedPreferences(TERCIHLER, Context.MODE_PRIVATE) }
        var onaylandi by remember { mutableStateOf(tercihler.getBoolean(ONAY_ANAHTARI, false)) }
        Scaffold(modifier = Modifier.fillMaxSize()) { ic ->
            Column(
                Modifier.padding(ic).padding(horizontal = 16.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Spacer(Modifier.height(8.dp))
                Text("Ayna", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                Text("Sürüm ${BuildConfig.VERSION_NAME} · V0 temel", style = MaterialTheme.typography.bodySmall)
                if (!onaylandi) {
                    IlkOnay {
                        tercihler.edit().putBoolean(ONAY_ANAHTARI, true).apply()
                        onaylandi = true
                    }
                } else {
                    GizlilikKarti()
                    DisaAktarimKarti()
                    KullanimKarti()
                    VeritabaniKarti()
                    SilmeKarti()
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun Kart(baslik: String, icerik: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(baslik, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            icerik()
        }
    }
}

@Composable
private fun IlkOnay(devam: () -> Unit) {
    var yas by remember { mutableStateOf(false) }
    Kart("Başlamadan önce") {
        Text("Ayna, platformlardan kendi indirdiğin verini yalnızca bu telefonda inceler. Uygulamanın internet izni yoktur; verin hiçbir yere gönderilmez.")
        Text("Ayna kişilik teşhisi koymaz; sağlık, din, siyaset, cinsel yönelim gibi konularda çıkarım yapmaz. Yalnızca verindeki örüntüleri kanıtıyla gösterir.")
        Text("Yalnızca kendi hesabının verisini yükle.")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = yas, onCheckedChange = { yas = it })
            Text("18 yaşından büyüğüm")
        }
        Button(onClick = devam, enabled = yas) { Text("Devam") }
    }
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
private fun DisaAktarimKarti() {
    val ctx = LocalContext.current
    val kapsam = rememberCoroutineScope()
    var durum by remember { mutableStateOf<String?>(null) }
    var envanter by remember { mutableStateOf<Envanter?>(null) }
    var sureMs by remember { mutableStateOf(0L) }
    val secici = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        envanter = null
        durum = "Dosya taranıyor…"
        kapsam.launch {
            try {
                val bas = System.currentTimeMillis()
                val e = withContext(Dispatchers.IO) {
                    ctx.contentResolver.openInputStream(uri).use { girdi ->
                        requireNotNull(girdi) { "Dosya açılamadı" }
                        ZipEnvanteri.cikar(girdi.buffered(1 shl 16))
                    }
                }
                sureMs = System.currentTimeMillis() - bas
                envanter = e
                durum = null
            } catch (t: Throwable) {
                durum = "Dosya okunamadı: ${t.message ?: t.javaClass.simpleName}. ZIP dosyası seçtiğinden emin ol."
            }
        }
    }
    Kart("Dışa aktarım dosyası") {
        Text("Instagram'dan indirdiğin ZIP dosyasını seç. V0 yalnızca içindeki dosya adlarını sayar; mesajlarını, yorumlarını ya da fotoğraflarını açmaz.")
        Button(onClick = { secici.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream", "*/*")) }) {
            Text("ZIP dosyası seç")
        }
        durum?.let { Text(it) }
        envanter?.let { EnvanterGorunumu(it, sureMs) }
    }
}

@Composable
private fun EnvanterGorunumu(e: Envanter, sureMs: Long) {
    val platform = when (e.platform) {
        Platform.INSTAGRAM -> "Instagram"
        Platform.FACEBOOK -> "Facebook"
        Platform.TIKTOK -> "TikTok"
        Platform.BILINMIYOR -> "tanınmadı"
    }
    Text("Platform: $platform")
    Text("Toplam ${e.toplamDosya} dosya: ${e.jsonSayisi} JSON, ${e.htmlSayisi} HTML, ${e.medyaSayisi} medya (atlandı), ${e.digerSayisi} diğer")
    Text("Tanınan JSON oranı: %${"%.1f".format(Locale.forLanguageTag("tr"), e.kapsam * 100)}", fontWeight = FontWeight.SemiBold)
    Text("Sohbet klasörü: ${e.sohbetKlasoruSayisi} (adları gösterilmez)")
    Text("Tarama süresi: ${"%.1f".format(Locale.forLanguageTag("tr"), sureMs / 1000.0)} sn")
    if (e.sinirAsildi) Text("Dosya çok büyük; ilk ${ZipEnvanteri.EN_FAZLA_KAYIT} kayıttan sonra sayım durdu.")
    if (e.htmlBicimiSecilmis) {
        Text("Bu dışa aktarım HTML biçiminde. Ayna JSON biçimini okur; indirirken biçim olarak JSON seç.", color = MaterialTheme.colorScheme.error)
    }
    if (e.taninanlar.isNotEmpty()) {
        Text("Tanınan dosyalar", fontWeight = FontWeight.SemiBold)
        val aciklamalar = ZipEnvanteri.instagramDosyalari.associate { it.kod to it.aciklama }
        e.taninanlar.forEach { (kod, sayi) -> Text("• ${aciklamalar[kod] ?: kod}: $sayi") }
    }
    if (e.taninmayanJson.isNotEmpty()) {
        Text("Henüz tanınmayan JSON dosyaları (${e.taninmayanJson.size})", fontWeight = FontWeight.SemiBold)
        e.taninmayanJson.take(40).forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
        if (e.taninmayanJson.size > 40) Text("… ve ${e.taninmayanJson.size - 40} tane daha", style = MaterialTheme.typography.bodySmall)
    }
}

private val tarihBicimi = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("tr")).withZone(ZoneId.systemDefault())

private fun tarih(an: Instant?): String = an?.let { tarihBicimi.format(it) } ?: "yok"

@Composable
private fun KullanimKarti() {
    val ctx = LocalContext.current
    val kapsam = rememberCoroutineScope()
    var sonuc by remember { mutableStateOf<KullanimOlcumu.Sonuc?>(null) }
    var mesaj by remember { mutableStateOf<String?>(null) }
    Kart("Telefon kullanım geçmişi") {
        Text("Android'in bu telefonda kullanım geçmişini ne kadar geriye tuttuğunu ölçer. Sonuç yalnızca ekranda gösterilir, kaydedilmez.")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                ctx.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }) { Text("İzin ver") }
            Button(onClick = {
                if (!KullanimOlcumu.izinVarMi(ctx)) {
                    mesaj = "Önce \"İzin ver\" ile Ayarlar'da Ayna için kullanım erişimini aç."
                    return@Button
                }
                mesaj = "Ölçülüyor…"
                kapsam.launch {
                    sonuc = withContext(Dispatchers.IO) { KullanimOlcumu.olc(ctx) }
                    mesaj = null
                }
            }) { Text("Ölç") }
        }
        mesaj?.let { Text(it) }
        sonuc?.let { s ->
            Text("Ayrıntılı olaylar: en eski ${tarih(s.enEskiOlay)} (${s.gunOnce(s.enEskiOlay) ?: "-"} gün önce)", fontWeight = FontWeight.SemiBold)
            s.enEskiOzet.forEach { (ad, an) -> Text("$ad özet: en eski ${tarih(an)} (${s.gunOnce(an) ?: "-"} gün önce)") }
            Text("Son 24 saat: ${s.son24SaatOlay} olay, ${s.son24SaatKilitAcma} kilit açma, ${s.son24SaatUygulamaGecisi} uygulama açılışı")
            Text("Ölçüm süresi: ${s.olcumSuresiMs} ms", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun VeritabaniKarti() {
    val ctx = LocalContext.current
    val kapsam = rememberCoroutineScope()
    var mesaj by remember { mutableStateOf<String?>(null) }
    Kart("Şifreli veritabanı") {
        Text("Veritabanına 1000 sahte olay yazar, geri okur ve siler. Dosyanın diskte şifreli durduğunu da denetler.")
        Button(onClick = {
            mesaj = "Sınanıyor…"
            kapsam.launch { mesaj = withContext(Dispatchers.IO) { veritabaniSinamasi(ctx) } }
        }) { Text("Sına") }
        mesaj?.let { Text(it) }
    }
}

/** Uygulama içi sınama; androidTest'teki SifreliVeritabaniTest ile aynı adımlar. */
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
        var okunan = 0
        while (okunan < baslik.size) {
            val n = girdi.read(baslik, okunan, baslik.size - okunan)
            if (n < 0) break
            okunan += n
        }
    }
    val duzMetin = String(baslik, Charsets.ISO_8859_1).startsWith("SQLite format 3")
    val sure = System.currentTimeMillis() - bas
    when {
        okunan != olaylar -> "Hata: yazılan ve okunan olaylar farklı (${okunan.size}/1000)."
        duzMetin -> "Hata: veritabanı dosyası şifresiz görünüyor."
        else -> "Çalışıyor: 1000 olay yazıldı, aynen okundu ve silindi ($sure ms). Dosya diskte şifreli."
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
        Text("Veritabanını ve şifreleme anahtarını kalıcı olarak siler. Geri alınamaz.")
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
                    soruyor = false
                    mesaj = "Silindi."
                }) { Text("Sil") }
            },
            dismissButton = { TextButton(onClick = { soruyor = false }) { Text("Vazgeç") } },
        )
    }
}
