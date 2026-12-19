package ayna.cekirdek.galeri

import ayna.cekirdek.birlesik.AkisTuru
import ayna.cekirdek.birlesik.Bulgular

/** Galeri hafızasının (M4) bulguları: fotoğraf konularının son 60 gün ile önceki 60 gün arasındaki kayması. */
object GaleriBulgulari {
    fun hesapla(g: Bulgular.Girdi): List<Bulgular.Bulgu> = Bulgular.konuKaymasi(
        g, AkisTuru.FOTO, "foto", pencereGun = 60, enAz = 40,
        metin = { k, artis, p0, p1 -> "Son 60 günde fotoğraflarında '${GaleriKonulari.ad(k)}' ${if (artis) "daha sık" else "daha seyrek"} (çekimlerin $p0 kadarından $p1 kadarına)." },
        birim = "çekim", not = "Fotoğraflar telefonda incelendi; hiçbiri kopyalanmadı, yalnızca konu adı kaydedildi.",
    ).filter { !it.boyut.endsWith(":diger") }
}
