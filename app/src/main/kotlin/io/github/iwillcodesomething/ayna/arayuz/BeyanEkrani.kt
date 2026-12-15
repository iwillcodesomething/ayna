package io.github.iwillcodesomething.ayna.arayuz

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ayna.cekirdek.duello.Alan
import ayna.cekirdek.duello.Beyan
import ayna.cekirdek.duello.OgeSeti
import io.github.iwillcodesomething.ayna.veri.CokmeKaydi
import io.github.iwillcodesomething.ayna.veri.SifreliVeritabani
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant

/** Kullanıcı bir alanda en sevdiği 5 öğeyi sırayla seçer. */
@Composable
fun BeyanEkrani(modifier: Modifier, alan: Alan, bitti: () -> Unit) {
    val ctx = LocalContext.current
    val kapsam = rememberCoroutineScope()
    val secilen = remember { mutableStateListOf<String>() }
    var hata by remember { mutableStateOf<String?>(null) }
    val ogeler = remember(alan) { OgeSeti.alanaGore.getValue(alan).sortedBy { it.metin } }
    Column(modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Spacer(Modifier.height(8.dp))
        Text("${alan.ad}: en sevdiğin 5", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("En sevdiğinden başlayarak sırayla dokun. Yanlış seçtiysen yeniden dokunup kaldır.")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(
                enabled = secilen.size == 5,
                onClick = {
                    kapsam.launch {
                        try {
                            val b = Beyan(Instant.now(), alan, secilen.toList())
                            withContext(Dispatchers.IO) { SifreliVeritabani.ac(ctx).use { it.beyanEkle(b) } }
                            bitti()
                        } catch (t: Throwable) {
                            CokmeKaydi.yaz(ctx, "beyan kaydı", t)
                            hata = "Kaydedilemedi: ${t.javaClass.simpleName}"
                        }
                    }
                },
            ) { Text("Kaydet (${secilen.size}/5)") }
            TextButton(onClick = bitti) { Text("Vazgeç") }
        }
        hata?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
            items(ogeler, key = { it.id }) { o ->
                val yer = secilen.indexOf(o.id)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (yer >= 0) secilen.remove(o.id) else if (secilen.size < 5) secilen.add(o.id)
                        }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(if (yer >= 0) "${yer + 1}." else "", modifier = Modifier.width(32.dp), fontWeight = FontWeight.Bold)
                    Text("${o.emoji}  ${o.metin}", fontWeight = if (yer >= 0) FontWeight.SemiBold else FontWeight.Normal)
                }
            }
        }
    }
}
