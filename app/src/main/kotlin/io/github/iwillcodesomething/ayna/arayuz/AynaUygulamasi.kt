package io.github.iwillcodesomething.ayna.arayuz

import android.content.Context
import android.os.Build
import androidx.activity.compose.BackHandler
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ayna.cekirdek.duello.Alan

private const val TERCIHLER = "ayna_tercihler"
private const val ONAY_ANAHTARI = "ilk_onay_verildi"

/** Uygulamadaki ekranlar. Basit tutuldu: tek etkinlik, durumla geçiş. */
sealed interface Ekran {
    data object Ana : Ekran
    data object Duello : Ekran
    data class DuelloSonuc(val tur: TurOzeti?) : Ekran
    data class BeyanAl(val alan: Alan) : Ekran
    data object Ayarlar : Ekran
    data object KendiniTahmin : Ekran
    data object FarkEtmediklerin : Ekran
    /** M4–M6 gibi kendi ekranı olan modüller. */
    data class Modul(val kimlik: String) : Ekran
}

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
        var ekran by remember { mutableStateOf<Ekran>(Ekran.Ana) }
        BackHandler(enabled = ekran != Ekran.Ana) {
            ekran = when (val e = ekran) {
                is Ekran.BeyanAl -> Ekran.DuelloSonuc(null)
                else -> Ekran.Ana
            }
        }
        Scaffold(modifier = Modifier.fillMaxSize()) { ic ->
            val tabanli = Modifier.padding(ic).padding(horizontal = 16.dp)
            when {
                !onaylandi -> Sayfa(tabanli) {
                    Baslik()
                    IlkOnay {
                        tercihler.edit().putBoolean(ONAY_ANAHTARI, true).apply()
                        onaylandi = true
                    }
                }
                else -> when (val e = ekran) {
                    Ekran.Ana -> Sayfa(tabanli) { AnaEkran(git = { ekran = it }) }
                    Ekran.Duello -> DuelloEkrani(
                        modifier = tabanli,
                        bitti = { ekran = Ekran.DuelloSonuc(it) },
                        vazgec = { ekran = Ekran.Ana },
                    )
                    is Ekran.DuelloSonuc -> Sayfa(tabanli) {
                        DuelloSonucEkrani(e.tur, git = { ekran = it })
                    }
                    is Ekran.BeyanAl -> BeyanEkrani(
                        modifier = tabanli,
                        alan = e.alan,
                        bitti = { ekran = Ekran.DuelloSonuc(null) },
                    )
                    Ekran.Ayarlar -> Sayfa(tabanli) { AyarlarEkrani(geri = { ekran = Ekran.Ana }) }
                    Ekran.KendiniTahmin -> KendiniTahminEkrani(modifier = tabanli, geri = { ekran = Ekran.Ana })
                    Ekran.FarkEtmediklerin -> Sayfa(tabanli) { FarkEtmediklerinEkrani(geri = { ekran = Ekran.Ana }) }
                    is Ekran.Modul -> ModulEkrani(modifier = tabanli, kimlik = e.kimlik, geri = { ekran = Ekran.Ana })
                }
            }
        }
    }
}

@Composable
fun Sayfa(modifier: Modifier, icerik: @Composable () -> Unit) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Spacer(Modifier.height(8.dp))
        icerik()
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun Baslik() {
    Text("Ayna", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
}

@Composable
fun Kart(baslik: String, icerik: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(baslik, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            icerik()
        }
    }
}

@Composable
fun GeriSatiri(geri: () -> Unit) {
    TextButton(onClick = geri) { Text("‹ Ana ekran") }
}

@Composable
private fun IlkOnay(devam: () -> Unit) {
    var yas by remember { mutableStateOf(false) }
    Kart("Başlamadan önce") {
        Text("Ayna, senin bu telefonda verdiğin kısa tepkilerden ve telefonu kullanma biçiminden kendi algoritmalarıyla seni sana gösterir. Sosyal medya hesabı ya da dosya gerekmez.")
        Text("Uygulamanın internet izni yoktur; hiçbir şey telefondan çıkmaz.")
        Text("Ayna kişilik teşhisi koymaz; sağlık, din, siyaset, cinsel yönelim gibi konularda çıkarım yapmaz. Yalnızca kendi tepkilerindeki örüntüleri, ne kadar güvenilir olduklarıyla birlikte gösterir.")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = yas, onCheckedChange = { yas = it })
            Text("18 yaşından büyüğüm")
        }
        Button(onClick = devam, enabled = yas) { Text("Devam") }
    }
}
