package io.github.iwillcodesomething.ayna.arayuz

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import ayna.cekirdek.modul.AynaModulu

/** Her modülün girişinde gösterilen sade anlatım (K-29: metinler modülün kendi kaydından gelir). */
@Composable
fun ModulAnlatimi(m: AynaModulu) {
    Text(m.ad, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    Kart("Ne yapacaksın?") { Text(m.anlatim.neYapacaksin) }
    Kart("Neyi ölçüyor?") { Text(m.anlatim.neyiOlcuyor) }
    Kart("Sonunda ne göreceksin?") {
        Text("Örnek: \"${m.anlatim.ornekSonuc}\"")
        Text("İlk sonuç için gereken: ${m.enAzVeri}.", style = MaterialTheme.typography.bodySmall)
    }
    if (m.izinler.isNotEmpty()) {
        Kart("İstediği izin") { m.izinler.forEach { Text("• ${it.neden}") } }
    }
}
