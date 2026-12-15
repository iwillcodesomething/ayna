package ayna.cekirdek.uretec

import java.io.File

/**
 * Komut satırı: sahte Instagram dışa aktarımı ve cevap anahtarı üretir.
 *   --cikti <klasör>  (varsayılan: build/sahte)
 *   --tohum <sayı>    (varsayılan: 42)
 */
fun main(args: Array<String>) {
    val ayarlar = args.toList().chunked(2).filter { it.size == 2 }.associate { it[0] to it[1] }
    val klasor = File(ayarlar["--cikti"] ?: "build/sahte")
    val tohum = ayarlar["--tohum"]?.toLong() ?: 42L
    klasor.mkdirs()
    val sonuc = SahteInstagramUreteci(SahteInstagramUreteci.Ayar(tohum = tohum)).uret()
    val zip = File(klasor, "ornek-instagram-sahte.zip")
    zip.writeBytes(sonuc.zip)
    File(klasor, "ornek-instagram-sahte.beklenen.json").writeText(sonuc.beklenenJson())
    println("Sahte dışa aktarım: ${zip.path} (${zip.length() / 1024} KB, tohum $tohum)")
}
