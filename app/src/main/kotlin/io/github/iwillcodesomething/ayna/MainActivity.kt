package io.github.iwillcodesomething.ayna

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.iwillcodesomething.ayna.arayuz.AynaUygulamasi
import io.github.iwillcodesomething.ayna.veri.CokmeKaydi

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        CokmeKaydi.kur(this)
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { AynaUygulamasi() }
    }
}
