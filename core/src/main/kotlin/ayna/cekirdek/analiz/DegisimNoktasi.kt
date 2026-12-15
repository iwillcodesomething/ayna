package ayna.cekirdek.analiz

/**
 * Tek değişim noktası: seriyi iki parçaya bölen ve iki parçanın ortalamadan sapma kareleri
 * toplamını en aza indiren noktayı bulur. V1'de birden çok değişim için PELT'e genişletilecek.
 */
object DegisimNoktasi {

    data class Sonuc(
        /** İkinci parçanın ilk elemanının indeksi. */
        val indeks: Int,
        val oncekiOrtalama: Double,
        val sonrakiOrtalama: Double,
        /** Bölmenin hata toplamını ne kadar azalttığı (0–1). */
        val kazanc: Double,
    )

    fun bul(seri: List<Double>, enAzParca: Int = 3): Sonuc? {
        val n = seri.size
        if (n < 2 * enAzParca) return null
        val onekToplam = DoubleArray(n + 1)
        val onekKare = DoubleArray(n + 1)
        for (i in 0 until n) {
            onekToplam[i + 1] = onekToplam[i] + seri[i]
            onekKare[i + 1] = onekKare[i] + seri[i] * seri[i]
        }
        fun hata(a: Int, b: Int): Double {
            val m = (b - a).toDouble()
            val t = onekToplam[b] - onekToplam[a]
            return (onekKare[b] - onekKare[a]) - t * t / m
        }
        val toplamHata = hata(0, n)
        var enIyi = -1
        var enIyiHata = Double.MAX_VALUE
        for (k in enAzParca..(n - enAzParca)) {
            val h = hata(0, k) + hata(k, n)
            if (h < enIyiHata) { enIyiHata = h; enIyi = k }
        }
        if (enIyi < 0) return null
        val once = (onekToplam[enIyi]) / enIyi
        val sonra = (onekToplam[n] - onekToplam[enIyi]) / (n - enIyi)
        val kazanc = if (toplamHata <= 0.0) 0.0 else 1.0 - enIyiHata / toplamHata
        return Sonuc(enIyi, once, sonra, kazanc)
    }

    /**
     * Karıştırma (permütasyon) testi: seri rastgele karıştırıldığında en az bu kadar büyük bir
     * kazanç ne sıklıkla çıkıyor? Dönen değer p-değeridir. Küçükse değişim gerçektir;
     * büyükse bulunan nokta gürültüdür ve kart gösterilmez.
     */
    fun karistirmaP(seri: List<Double>, enAzParca: Int = 3, deneme: Int = 999, tohum: Long = 1): Double {
        val gercek = bul(seri, enAzParca) ?: return 1.0
        val r = java.util.Random(tohum)
        val kopya = seri.toMutableList()
        var enAzOKadar = 0
        repeat(deneme) {
            kopya.shuffle(r)
            val k = bul(kopya, enAzParca)
            if (k != null && k.kazanc >= gercek.kazanc) enAzOKadar++
        }
        return (enAzOKadar + 1).toDouble() / (deneme + 1)
    }
}
