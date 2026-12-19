package ayna.cekirdek.yazi

import ayna.cekirdek.birlesik.AkisTuru
import ayna.cekirdek.birlesik.Bulgular
import kotlin.math.abs
import kotlin.math.sqrt

/** Serbest yazı modülünün (M5) bulguları: konu kayması ve gece–yazma hızı bağı. */
object YaziBulgulari {

    fun hesapla(g: Bulgular.Girdi): List<Bulgular.Bulgu> =
        konuKaymasi(g) + Bulgular.olcumVeGece(g, AkisTuru.YAZI, "yazi", "yazma hızın")

    fun konuKaymasi(g: Bulgular.Girdi, pencereGun: Int = 14): List<Bulgular.Bulgu> = Bulgular.konuKaymasi(
        g, AkisTuru.YAZI, "yazi", pencereGun, enAz = 7,
        metin = { konu, artis, p0, p1 -> "Son $pencereGun günde yazılarında '${YaziAnalizi.ad(konu)}' konusu ${if (artis) "daha sık" else "daha seyrek"} geçiyor (yazıların $p0 kadarından $p1 kadarına)." },
        birim = "yazı", not = "Yazıların saklanmaz; yalnızca hangi konunun geçtiği kaydedilir.",
    )
}
