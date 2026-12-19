package ayna.cekirdek.birlesik

/**
 * Bütün modüllerin yazdığı tek zaman çizgisi (ortak olay akışı).
 *
 * Her modül kendi olayını buraya yazar; birleşik model bu akışın tamamını tek bir dizi olarak okur.
 * Ayrı analizler (M1–M6) bu akıştan türetilir, ama kullanıcı modeli tektir (K-25).
 */
enum class AkisTuru {
    /** Telefonun kilidi açıldı (M2). */
    KILIT_ACMA,
    /** Ekran kapandı, oturum bitti (M2). */
    EKRAN_KAPANMA,
    /** Bir uygulama ön plana geldi (M2). oge = uygulama paketi. */
    UYGULAMA,
    /** Hızlı düelloda bir seçim (M1). oge = seçilen, karsi = seçilmeyen, hizli = mod, sayi = tepki ms. */
    DUELLO,
    /** Galeriden bir fotoğrafın konusu (M4). oge = konu. */
    FOTO,
    /** Serbest yazının teması (M5). oge = tema, sayi = dakikadaki karakter. */
    YAZI,
    /** Ses enerjisi ölçümü (M6). sayi = kişisel taban çizgisine göre enerji (sağlam z). */
    SES,
}

data class AkisOlayi(
    val zamanMs: Long,
    val tur: AkisTuru,
    val oge: String? = null,
    val karsi: String? = null,
    val hizli: Boolean = false,
    val sayi: Double? = null,
) {
    init {
        require(tur != AkisTuru.DUELLO || (oge != null && karsi != null && oge != karsi)) {
            "Düello olayında seçilen ve seçilmeyen farklı iki öğe olmalı"
        }
        require(tur != AkisTuru.UYGULAMA || oge != null) { "Uygulama olayında paket adı olmalı" }
    }

    /** Sözlükteki anahtar: türün harfi + öğe. Türler aynı öğe adını paylaşsa bile karışmaz. */
    fun anahtar(): String? = oge?.let { anahtarOf(tur, it) }
    fun karsiAnahtar(): String? = karsi?.let { anahtarOf(tur, it) }

    companion object {
        fun anahtarOf(tur: AkisTuru, oge: String) = when (tur) {
            AkisTuru.UYGULAMA -> "U:"
            AkisTuru.DUELLO -> "D:"
            AkisTuru.FOTO -> "F:"
            AkisTuru.YAZI -> "Y:"
            else -> "O:"
        } + oge
    }
}
