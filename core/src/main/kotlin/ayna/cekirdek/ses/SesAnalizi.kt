package ayna.cekirdek.ses

import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Ses enerjisi modülünün (M6) ölçümü. Ham ses yalnızca bellekte işlenir; sonuçta yalnızca aşağıdaki sayılar kalır.
 * Söylenenler yazıya dökülmez, kimlik ya da duygu çıkarımı yapılmaz; sağlık iddiası kurulmaz.
 *
 *  - Enerji: 25 ms çerçevelerde RMS (dBFS), konuşulan çerçevelerin ortancası.
 *  - Konuşulan çerçeve: gürültü tabanının (en sessiz %2) 10 dB üstü ve −50 dBFS'den yüksek; 200 ms'den kısa boşluklar konuşma sayılır.
 *  - Ses perdesi (F0): YIN (de Cheveigné ve Kawahara 2002), 70–400 Hz, konuşulan çerçevelerde; ortanca ve çeyrekler arası yayılım.
 *  - Konuşma hızı: düzleştirilmiş şiddet eğrisinde tepe sayısı / konuşma süresi (de Jong ve Wempe 2009'un sadeleştirilmiş hâli).
 *  - Duraklama payı: ilk ve son konuşulan çerçeve arasında 200 ms ve daha uzun sessizliklerin payı.
 */
object SesAnalizi {

    data class Olcum(
        val enerjiDb: Double,
        val f0Hz: Double?,
        val f0YayilimHz: Double?,
        val heceHizi: Double,
        val duraklamaPayi: Double,
        val konusmaSn: Double,
    ) {
        val yeterli: Boolean get() = konusmaSn >= 3.0
    }

    const val ORNEKLEME = 16_000

    fun olc(ornekler: FloatArray, hz: Int = ORNEKLEME): Olcum {
        val cerceve = hz * 25 / 1000
        val adim = hz / 100
        val n = if (ornekler.size < cerceve) 0 else 1 + (ornekler.size - cerceve) / adim
        val db = DoubleArray(n) { i ->
            var t = 0.0
            val bas = i * adim
            for (k in bas until bas + cerceve) t += ornekler[k].toDouble() * ornekler[k]
            val rms = sqrt(t / cerceve)
            20 * log10(max(rms, 1e-7))
        }
        if (n == 0) return Olcum(-140.0, null, null, 0.0, 1.0, 0.0)
        val sirali = db.sorted()
        val taban = sirali[(n * 0.02).toInt().coerceAtMost(n - 1)]
        val esik = max(taban + 10.0, -50.0)
        val ham = BooleanArray(n) { db[it] > esik }
        // 200 ms'den kısa boşluklar hece arası sayılır, duraklama değil.
        val konusma = ham.copyOf()
        run {
            var i = 0
            while (i < n) {
                if (!ham[i]) {
                    var j = i
                    while (j < n && !ham[j]) j++
                    if (i > 0 && j < n && j - i < 20) for (k in i until j) konusma[k] = true
                    i = j
                } else i++
            }
        }
        val konusulan = (0 until n).filter { konusma[it] }
        if (konusulan.isEmpty()) return Olcum(sirali[n / 2], null, null, 0.0, 1.0, 0.0)

        val enerji = ortanca(konusulan.map { db[it] })
        // F0: her 4. konuşulan çerçevede 40 ms pencereyle YIN.
        val pencere = hz * 40 / 1000
        val f0ler = ArrayList<Double>()
        for ((j, i) in konusulan.withIndex()) {
            if (j % 4 != 0) continue
            val bas = i * adim
            if (bas + pencere * 2 > ornekler.size) break
            yin(ornekler, bas, pencere, hz)?.let { f0ler += it }
        }
        val f0 = if (f0ler.size >= 5) ortanca(f0ler) else null
        val yayilim = if (f0ler.size >= 5) { val s = f0ler.sorted(); s[s.size * 3 / 4] - s[s.size / 4] } else null

        // Konuşma hızı: 50 ms hareketli ortalamayla düzleştirilmiş dB eğrisinde, eşiğin üstünde ve iki yanındaki
        // en düşük noktadan en az 2 dB yüksek tepeler.
        val duz = DoubleArray(n) { i -> var t = 0.0; var c = 0; for (k in max(0, i - 2)..min(n - 1, i + 2)) { t += db[k]; c++ }; t / c }
        var tepe = 0
        var sonTepe = -100
        for (i in 1 until n - 1) {
            if (!konusma[i] || duz[i] < duz[i - 1] || duz[i] < duz[i + 1]) continue
            if (i - sonTepe < 10) continue // iki hece arası en az 100 ms
            val sol = (max(0, i - 15) until i).minOf { duz[it] }
            val sag = (i + 1..min(n - 1, i + 15)).minOf { duz[it] }
            if (duz[i] - max(sol, sag) >= 2.0) { tepe++; sonTepe = i }
        }
        val ilk = konusulan.first()
        val son = konusulan.last()
        val aralik = son - ilk + 1
        val sessiz = (ilk..son).count { !konusma[it] }
        val konusmaSn = konusulan.size / 100.0
        return Olcum(
            enerjiDb = enerji,
            f0Hz = f0,
            f0YayilimHz = yayilim,
            heceHizi = if (konusmaSn > 0) tepe / konusmaSn else 0.0,
            duraklamaPayi = sessiz.toDouble() / aralik,
            konusmaSn = konusmaSn,
        )
    }

    /** YIN: birikimli ortalamayla normalize edilmiş fark fonksiyonunda eşiğin altına düşen ilk gecikme. */
    fun yin(x: FloatArray, bas: Int, w: Int, hz: Int, esik: Double = 0.15): Double? {
        val enKisa = hz / 400
        val enUzun = min(hz / 70, w - 1)
        val d = DoubleArray(enUzun + 1)
        for (tau in 1..enUzun) {
            var t = 0.0
            for (j in 0 until w) { val f = x[bas + j] - x[bas + j + tau]; t += f * f }
            d[tau] = t
        }
        val dn = DoubleArray(enUzun + 1)
        dn[0] = 1.0
        var toplam = 0.0
        for (tau in 1..enUzun) { toplam += d[tau]; dn[tau] = if (toplam == 0.0) 1.0 else d[tau] * tau / toplam }
        var tau = enKisa
        while (tau <= enUzun) {
            if (dn[tau] < esik) {
                while (tau + 1 <= enUzun && dn[tau + 1] < dn[tau]) tau++
                // Parabolik ara değerleme.
                val kesin = if (tau in 1 until enUzun) {
                    val a = dn[tau - 1]; val b = dn[tau]; val c = dn[tau + 1]
                    val pay = a - 2 * b + c
                    if (abs(pay) > 1e-12) tau + 0.5 * (a - c) / pay else tau.toDouble()
                } else tau.toDouble()
                return hz / kesin
            }
            tau++
        }
        return null
    }

    /** Kişisel taban çizgisine göre sağlam z: (x − ortanca) / (1,4826 · MAD). Taban en az 5 ölçüm ister. */
    fun saglamZ(x: Double, taban: List<Double>): Double? {
        if (taban.size < 5) return null
        val m = ortanca(taban)
        val mad = ortanca(taban.map { abs(it - m) }) * 1.4826
        if (mad < 1e-9) return 0.0
        return ((x - m) / mad).coerceIn(-5.0, 5.0)
    }

    fun ortanca(x: List<Double>): Double {
        val s = x.sorted()
        return if (s.size % 2 == 1) s[s.size / 2] else (s[s.size / 2 - 1] + s[s.size / 2]) / 2
    }
}
