package io.github.iwillcodesomething.ayna.olcum

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import ayna.cekirdek.ses.SesAnalizi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext

/**
 * Ses enerjisi modülünün (M6) mikrofonu. Ses yalnızca bellekte, bir dizi olarak tutulur; diske yazılmaz, analizden sonra
 * atılır. [deneme] yalnızca emülatör testinde doldurulur: emülatörde mikrofon yoktur, test üretilmiş bir ses verir.
 */
object SesKaynagi {

    @Volatile var deneme: FloatArray? = null

    @SuppressLint("MissingPermission") // İzin ekranda istenir; yoksa bu çağrılmaz.
    suspend fun kaydet(saniye: Int, ilerleme: (Float) -> Unit): FloatArray = withContext(Dispatchers.IO) {
        deneme?.let { d ->
            for (i in 1..10) { delay(100); ilerleme(i / 10f) }
            return@withContext d
        }
        val hz = SesAnalizi.ORNEKLEME
        val enAz = AudioRecord.getMinBufferSize(hz, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        require(enAz > 0) { "Bu telefonda 16 kHz kayıt desteklenmiyor" }
        val kayit = AudioRecord(MediaRecorder.AudioSource.MIC, hz, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(enAz, hz / 5 * 2))
        check(kayit.state == AudioRecord.STATE_INITIALIZED) { "Mikrofon açılamadı" }
        val toplam = hz * saniye
        val ornekler = FloatArray(toplam)
        val tampon = ShortArray(hz / 10)
        var i = 0
        try {
            kayit.startRecording()
            while (i < toplam && coroutineContext.isActive) {
                val n = kayit.read(tampon, 0, minOf(tampon.size, toplam - i))
                if (n <= 0) break
                for (k in 0 until n) ornekler[i + k] = tampon[k] / 32768f
                i += n
                ilerleme(i.toFloat() / toplam)
            }
        } finally {
            runCatching { kayit.stop() }
            kayit.release()
            tampon.fill(0)
        }
        if (i < toplam) ornekler.copyOf(i) else ornekler
    }
}
