package io.github.iwillcodesomething.ayna.arayuz

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Kendi ekranı olan modüllerin (M4–M6) yönlendiricisi. */
@Composable
fun ModulEkrani(modifier: Modifier, kimlik: String, geri: () -> Unit) {
    when (kimlik) {
        "M4" -> Sayfa(modifier) { GaleriEkrani(geri) }
        "M5" -> Sayfa(modifier) { YaziEkrani(geri) }
        "M6" -> Sayfa(modifier) { SesEkrani(geri) }
        else -> Sayfa(modifier) { GeriSatiri(geri) }
    }
}
