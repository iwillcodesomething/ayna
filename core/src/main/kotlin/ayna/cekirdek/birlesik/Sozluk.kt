package ayna.cekirdek.birlesik

/**
 * Büyüyen öğe sözlüğü. Yeni bir öğe ilk görüldüğünde sabit kapasiteli gömme tablosunda bir satır alır
 * (Monolith'teki çakışmasız, dinamik gömme tablosu fikri; Liu ve ark. 2022). Kapasite dolarsa
 * yeni öğeler türlerine göre tek bir "nadir" satırını paylaşır.
 */
class Sozluk(val kapasite: Int) {
    private val indeks = HashMap<String, Int>()
    private val anahtarlar = ArrayList<String>()
    private val sayac = ArrayList<Int>()

    init {
        for (t in listOf("U", "D", "F", "Y", "O")) ekle("$t:<nadir>")
    }

    val boyut get() = anahtarlar.size

    private fun ekle(a: String): Int {
        val i = anahtarlar.size
        indeks[a] = i
        anahtarlar += a
        sayac += 0
        return i
    }

    /** Öğenin satırı; yoksa açar. */
    fun al(anahtar: String): Int {
        indeks[anahtar]?.let { sayac[it]++; return it }
        if (anahtarlar.size >= kapasite) return indeks.getValue(anahtar.substring(0, 2) + "<nadir>")
        val i = ekle(anahtar)
        sayac[i]++
        return i
    }

    fun bul(anahtar: String): Int? = indeks[anahtar]
    fun anahtar(i: Int) = anahtarlar[i]
    fun sayi(i: Int) = sayac[i]

    /** Önekle başlayan, gerçek (nadir olmayan) öğelerin satırları. */
    fun onekli(onek: String): List<Int> =
        anahtarlar.indices.filter { anahtarlar[it].startsWith(onek) && !anahtarlar[it].endsWith("<nadir>") }

    fun hepsi(): List<String> = anahtarlar.toList()

    fun geriYukle(liste: List<Pair<String, Int>>) {
        indeks.clear(); anahtarlar.clear(); sayac.clear()
        for ((a, s) in liste) { ekle(a); sayac[sayac.size - 1] = s }
    }

    fun disaAktar(): List<Pair<String, Int>> = anahtarlar.indices.map { anahtarlar[it] to sayac[it] }
}
