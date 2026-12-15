package ayna.cekirdek.metin

/**
 * Meta (Instagram, Facebook) dışa aktarımları Türkçe karakterleri bozuk yazar:
 * metnin UTF-8 baytlarının her biri ayrı bir \u00XX karakteri olarak kaydedilir
 * ("ü" -> "Ã¼"). Bu dosya o bozulmayı geri çevirir ve sahte üreteç için
 * aynı bozulmayı üretir.
 */
object MetaMetin {

    /** Bozuk metni düzeltir. Metin bozuk değilse aynen döner. */
    fun duzelt(metin: String): String {
        if (metin.isEmpty() || metin.any { it.code > 0xFF }) return metin
        if (metin.none { it.code >= 0x80 }) return metin
        val baytlar = ByteArray(metin.length) { metin[it].code.toByte() }
        val cozucu = Charsets.UTF_8.newDecoder()
            .onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
            .onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT)
        return try {
            cozucu.decode(java.nio.ByteBuffer.wrap(baytlar)).toString()
        } catch (e: java.nio.charset.CharacterCodingException) {
            metin
        }
    }

    /** Sahte veri için Meta'nın bozulmasını uygular. */
    fun boz(metin: String): String =
        metin.toByteArray(Charsets.UTF_8).joinToString("") { (it.toInt() and 0xFF).toChar().toString() }
}
