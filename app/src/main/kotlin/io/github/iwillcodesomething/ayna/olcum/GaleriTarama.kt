package io.github.iwillcodesomething.ayna.olcum

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.provider.MediaStore
import android.util.Size
import ayna.cekirdek.birlesik.AkisOlayi
import ayna.cekirdek.birlesik.AkisTuru
import ayna.cekirdek.galeri.GaleriKonulari
import org.tensorflow.lite.Interpreter
import java.io.Closeable
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel

/**
 * Galeri hafızası (M4): fotoğrafları telefonda, uygulamanın içindeki MobileNet v1 (8 bit, Apache-2.0, TensorFlow) ile
 * inceler. Fotoğraf kopyalanmaz; yalnızca küçük önizlemesi bellekte modele verilir ve sonuçta konu adı kalır.
 * Yüz ve kişi tanıma, konum okuma yoktur (konum sütunları sorgulanmaz).
 */
class GaleriSiniflandirici private constructor(private val yorumlayici: Interpreter, private val etiketler: List<String>) : Closeable {

    private val hayvanSonu = etiketler.indexOfFirst { it.trim().equals("abacus", ignoreCase = true) }.let { if (it < 0) 398 else it }
    private val girdi = ByteBuffer.allocateDirect(224 * 224 * 3).order(ByteOrder.nativeOrder())
    private val cikti = Array(1) { ByteArray(etiketler.size) }
    private val pikseller = IntArray(224 * 224)

    fun siniflandir(bmp: Bitmap): Pair<GaleriKonulari.Konu, String> {
        val b = if (bmp.width == 224 && bmp.height == 224) bmp else Bitmap.createScaledBitmap(bmp, 224, 224, true)
        b.getPixels(pikseller, 0, 224, 0, 0, 224, 224)
        girdi.rewind()
        for (p in pikseller) {
            girdi.put(((p shr 16) and 0xFF).toByte())
            girdi.put(((p shr 8) and 0xFF).toByte())
            girdi.put((p and 0xFF).toByte())
        }
        girdi.rewind()
        yorumlayici.run(girdi, cikti)
        var en = 0
        for (i in cikti[0].indices) if ((cikti[0][i].toInt() and 0xFF) > (cikti[0][en].toInt() and 0xFF)) en = i
        val olasilik = (cikti[0][en].toInt() and 0xFF) / 255.0
        val etiket = etiketler.getOrElse(en) { "" }
        if (b !== bmp) b.recycle()
        return GaleriKonulari.konu(etiket, en, hayvanSonu, olasilik) to etiket
    }

    override fun close() = yorumlayici.close()

    companion object {
        const val MODEL = "galeri/mobilenet_v1_1.0_224_quant.tflite"
        const val ETIKETLER = "galeri/labels_mobilenet_quant_v1_224.txt"

        fun modelVarMi(ctx: Context) = runCatching { ctx.assets.open(MODEL).close(); true }.getOrDefault(false)

        fun ac(ctx: Context): GaleriSiniflandirici {
            val fd = ctx.assets.openFd(MODEL)
            val tampon = fd.createInputStream().channel.map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
            val etiketler = ctx.assets.open(ETIKETLER).bufferedReader().readLines().filter { it.isNotBlank() }
            return GaleriSiniflandirici(Interpreter(tampon, Interpreter.Options().setNumThreads(4)), etiketler)
        }
    }
}

object GaleriTarama {
    data class Foto(val id: Long, val zamanMs: Long)

    /** Son [gun] gündeki fotoğraflar (yalnızca kimlik ve çekim zamanı; konum, ad, klasör okunmaz). */
    fun fotolar(ctx: Context, gun: Int = 120, enCok: Int = 3000): List<Foto> {
        val sinir = System.currentTimeMillis() - gun * 86_400_000L
        val liste = ArrayList<Foto>()
        ctx.contentResolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            arrayOf(MediaStore.Images.Media._ID, MediaStore.Images.Media.DATE_TAKEN, MediaStore.Images.Media.DATE_ADDED),
            null, null,
            "${MediaStore.Images.Media.DATE_ADDED} DESC",
        )?.use { c ->
            while (c.moveToNext() && liste.size < enCok) {
                val id = c.getLong(0)
                val cekim = if (c.isNull(1)) 0L else c.getLong(1)
                val zaman = if (cekim > 0) cekim else c.getLong(2) * 1000
                if (zaman >= sinir) liste += Foto(id, zaman)
            }
        }
        return liste
    }

    fun onizleme(ctx: Context, id: Long): Bitmap? = runCatching {
        val uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)
        ctx.contentResolver.loadThumbnail(uri, Size(224, 224), null)
    }.getOrNull()

    fun olay(f: Foto, konu: GaleriKonulari.Konu) = AkisOlayi(f.zamanMs, AkisTuru.FOTO, oge = konu.kimlik)
}
