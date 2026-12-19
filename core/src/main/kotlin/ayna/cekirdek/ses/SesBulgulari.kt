package ayna.cekirdek.ses

import ayna.cekirdek.birlesik.AkisTuru
import ayna.cekirdek.birlesik.Bulgular

/** Ses enerjisi modülünün (M6) bulguları. Sağlık ya da duygu iddiası kurulmaz; yalnızca ölçülen sayının değişimi. */
object SesBulgulari {
    fun hesapla(g: Bulgular.Girdi): List<Bulgular.Bulgu> =
        Bulgular.olcumVeGece(g, AkisTuru.SES, "ses", "sesinin enerjisi")
}
