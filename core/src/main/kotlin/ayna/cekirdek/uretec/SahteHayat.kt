package ayna.cekirdek.uretec

import ayna.cekirdek.birlesik.AkisOlayi
import ayna.cekirdek.birlesik.AkisTuru
import ayna.cekirdek.duello.Alan
import ayna.cekirdek.duello.OgeSeti
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Bir insanın haftalarca telefon kullanımını ve Ayna oyunlarını taklit eden sahte akış (yalnızca sınama için).
 * Gerçek veri değildir; kimseye ait değildir.
 *
 * İçine bilerek yerleştirilen yapılar (modelin bulup bulamadığını sınamak için):
 *  1. Rutinler: belirli uygulama zincirleri (ör. posta → takvim → belge → posta → mesaj). Aynı uygulamadan
 *     sonra neyin geleceği zincirin neresinde olunduğuna bağlıdır; birinci dereceden Markov bunu ayıramaz.
 *  2. Gizli gün durumu ("yorgun gün"): bir önceki gece geç saate kadar kullanım olunca olasılığı artar.
 *     Yorgun günde kalkış gecikir, kısa video döngüleri artar ve HIZLI düellolarda "rahatlatıcı" seçenekler
 *     öne geçer. Bu durum hiçbir yerde yazılı değildir; ancak akışın tamamından çıkarılabilir.
 *  3. Yavaş kayma: bazı seçeneklerin çekiciliği haftalar içinde değişir.
 *  4. Saat ve hafta içi/sonu düzeni.
 * Yapıların hiçbiri açılabilir: [yapisiz] true ise rutinler, gizli durum ve kayma kapatılır (sahte bulgu sınaması).
 */
class SahteHayat(
    private val tohum: Int,
    private val gun: Int = 42,
    private val yapisiz: Boolean = false,
    private val rastgeleSecen: Boolean = false,
    private val alanlar: List<Alan> = listOf(Alan.YEMEK, Alan.HAFTA_SONU),
    /** Yorgun günde HIZLI düelloda "rahatlatıcı" seçeneklerin kazandığı güç. */
    private val durumEtkisi: Double = 2.0,
    /** Alan başına "rahatlatıcı" seçenek sayısı. */
    private val rahatlaticiSayisi: Int = 8,
    /** Her akşam bir ses ölçümü (M6): kişisel z, yorgun günlerde ortalaması düşük. */
    private val sesOlcumu: Boolean = false,
    /** Her akşam bir serbest yazı (M5): konular ve yazma temposu; "muzik" konusu dönemin son çeyreğinde belirgin artar. */
    private val yaziOlcumu: Boolean = false,
) {
    val uygulamalar = listOf(
        "mesaj", "sosyal", "video", "kisa_video", "posta", "takvim", "belge", "haber", "harita", "muzik",
        "kamera", "galeri", "alisveris", "oyun", "not", "hava", "podcast", "tarayici", "spor", "ayarlar",
    )

    private data class Rutin(val ad: String, val zincir: List<String>, val dongu: Boolean = false)

    private val rutinler = listOf(
        Rutin("kontrol", listOf("mesaj", "sosyal")),
        Rutin("sabah", listOf("hava", "haber", "posta", "takvim")),
        Rutin("is", listOf("posta", "takvim", "belge", "posta", "mesaj")),
        Rutin("foto", listOf("kamera", "galeri", "sosyal", "mesaj")),
        Rutin("kacis", listOf("kisa_video", "sosyal"), dongu = true),
        Rutin("yol", listOf("harita", "muzik", "podcast")),
        Rutin("aksam", listOf("video", "mesaj", "alisveris", "video")),
        Rutin("oyun", listOf("oyun", "mesaj", "oyun")),
        Rutin("not", listOf("not", "takvim", "not")),
    )

    /** Gün başına gizli durum; sınamada modelin bulduğunu doğrulamak için dışarı açılır. */
    val yorgunGunler = HashSet<Int>()

    /** Sahte kişinin "gerçek" tercihleri (θ): rahat mod, gün sayısına göre kayan. */
    private val r = Random(tohum)
    private val theta = HashMap<String, Double>()
    private val kayma = HashMap<String, Double>()
    private val rahatlatici = HashSet<String>()

    init {
        for (alan in alanlar) {
            val ogeler = OgeSeti.alanaGore.getValue(alan)
            for (o in ogeler) theta[o.id] = gauss() * 1.2
            if (!yapisiz) {
                ogeler.shuffled(r).take(rahatlaticiSayisi).forEach { rahatlatici += it.id }
                ogeler.shuffled(r).take(4).forEach { kayma[it.id] = if (r.nextBoolean()) 1.5 else -1.5 }
            }
        }
    }

    companion object {
        val YAZI_KONULARI = listOf("is", "okul", "arkadaslar", "spor", "muzik", "yemek", "seyahat", "film")
    }

    private fun gauss(): Double {
        var u = 0.0; var v = 0.0
        while (u == 0.0) u = r.nextDouble()
        v = r.nextDouble()
        return sqrt(-2.0 * kotlin.math.ln(u)) * kotlin.math.cos(2 * Math.PI * v)
    }

    fun uret(baslangicMs: Long = 1_767_225_600_000L /* 2026-01-01 00:00 */): List<AkisOlayi> {
        val akis = ArrayList<AkisOlayi>()
        var dunGec = false
        val dakika = 60_000L
        for (g in 0 until gun) {
            val gunBasi = baslangicMs + g * 1440 * dakika
            val haftaSonu = (g + 3) % 7 >= 5 // 2026-01-01 perşembe
            val yorgun = !yapisiz && r.nextDouble() < (if (dunGec) 0.7 else 0.12)
            if (yorgun) yorgunGunler += g
            val uyanis = (if (haftaSonu) 540 else 435) + (gauss() * 30).toInt() + if (yorgun) 45 else 0
            val gec = r.nextDouble() < (if (yapisiz) 0.25 else if (yorgun) 0.5 else 0.18)
            val uyku = if (gec) 1530 + (gauss() * 30).toInt() else 1410 + (gauss() * 40).toInt()
            dunGec = gec
            // Oturum zamanları: saat yoğunluğuna göre.
            val oturumSayisi = (if (haftaSonu) 38 else 46) + (gauss() * 5).toInt()
            val zamanlar = (0 until oturumSayisi).map { uyanis + r.nextInt(max(1, uyku - uyanis)) }.sorted()
            // Düello turu: günlerin yarısından fazlasında akşam bir tur.
            val duelloDakika = if (r.nextDouble() < 0.6) 1170 + r.nextInt(180) else null
            var duelloYapildi = false
            var sonBitis = 0L
            for (dk in zamanlar) {
                var t = max(gunBasi + dk * dakika + r.nextInt(60) * 1000L, sonBitis + 30_000)
                if (duelloDakika != null && !duelloYapildi && dk >= duelloDakika) {
                    duelloYapildi = true
                    t = duelloTuru(akis, t, g, yorgun)
                }
                t = oturum(akis, t, dk % 1440, haftaSonu, yorgun)
                sonBitis = t
            }
            val aksam = if (sesOlcumu || yaziOlcumu) gunBasi + (1260 + r.nextInt(60)) * dakika else 0L
            if (sesOlcumu && r.nextDouble() < 0.85) {
                val z = gauss() - if (yorgun && !yapisiz) 1.5 else 0.0
                akis += AkisOlayi(aksam, AkisTuru.SES, oge = "olcum", sayi = z.coerceIn(-5.0, 5.0))
            }
            if (yaziOlcumu && r.nextDouble() < 0.8) {
                val tempo = (gauss() - if (yorgun && !yapisiz) 1.5 else 0.0).coerceIn(-5.0, 5.0)
                val ilerleme = g.toDouble() / gun
                val konular = YAZI_KONULARI.associateWith { k -> if (k == "muzik" && !yapisiz) (if (ilerleme > 0.75) 5.0 else 0.4) else 1.0 }
                val secilen = HashSet<String>()
                repeat(1 + r.nextInt(2)) {
                    var x = r.nextDouble() * konular.values.sum()
                    for ((k, w) in konular) { x -= w; if (x <= 0) { secilen += k; break } }
                }
                for ((i, k) in secilen.withIndex()) akis += AkisOlayi(aksam + 60_000 + i, AkisTuru.YAZI, oge = k, sayi = tempo)
            }
        }
        akis.sortBy { it.zamanMs }
        return akis
    }

    private fun rutinSec(dakika: Int, haftaSonu: Boolean, yorgun: Boolean): Rutin {
        if (yapisiz) return rutinler[0]
        val saat = dakika / 60
        val w = DoubleArray(rutinler.size) { 1.0 }
        fun ag(ad: String, x: Double) { w[rutinler.indexOfFirst { it.ad == ad }] *= x }
        ag("kontrol", 4.0)
        if (saat in 6..9) { ag("sabah", 6.0); ag("yol", if (haftaSonu) 1.0 else 3.0) }
        if (saat in 9..17 && !haftaSonu) { ag("is", 6.0); ag("not", 2.0) } else { ag("is", 0.2); ag("not", 0.6) }
        if (saat in 17..19 && !haftaSonu) ag("yol", 3.0)
        if (saat >= 19 || saat < 2) { ag("aksam", 5.0); ag("kacis", 3.0); ag("oyun", 2.0) }
        if (haftaSonu) { ag("foto", 3.0); ag("aksam", 1.5) }
        if (yorgun) ag("kacis", 4.0)
        var x = r.nextDouble() * w.sum()
        for (i in w.indices) { x -= w[i]; if (x <= 0) return rutinler[i] }
        return rutinler.last()
    }

    private fun oturum(akis: MutableList<AkisOlayi>, baslangic: Long, dakika: Int, haftaSonu: Boolean, yorgun: Boolean): Long {
        var t = baslangic
        akis += AkisOlayi(t, AkisTuru.KILIT_ACMA)
        val rutin = rutinSec(dakika, haftaSonu, yorgun)
        val adimlar = ArrayList<String>()
        if (yapisiz) {
            // Yapısız kişi: yalnızca saatle değişen sıklıklarla, birbirinden bağımsız uygulamalar.
            val n = 1 + r.nextInt(5)
            repeat(n) { adimlar += uygulamalar[agirlikliIndeks(dakika)] }
        } else if (rutin.dongu) {
            val n = 4 + r.nextInt(if (yorgun) 10 else 4)
            for (i in 0 until n) adimlar += rutin.zincir[i % rutin.zincir.size]
        } else {
            for (a in rutin.zincir) {
                if (adimlar.isNotEmpty() && r.nextDouble() < 0.12) break // erken bırakma
                adimlar += a
            }
        }
        var onceki: String? = null
        for (a0 in adimlar) {
            // Ara sıra araya giren başka bir uygulama (gürültü).
            val a = if (!yapisiz && r.nextDouble() < 0.08) uygulamalar[r.nextInt(uygulamalar.size)] else a0
            if (a == onceki) continue
            akis += AkisOlayi(t, AkisTuru.UYGULAMA, oge = a)
            onceki = a
            t += (5_000 + r.nextInt(if (a == "kisa_video" || a == "video") 240_000 else 60_000)).toLong()
        }
        akis += AkisOlayi(t, AkisTuru.EKRAN_KAPANMA)
        return t + 1000
    }

    private fun agirlikliIndeks(dakika: Int): Int {
        val saat = dakika / 60
        val w = DoubleArray(uygulamalar.size) { 1.0 + (it % 5) }
        if (saat >= 19) { w[2] *= 4; w[3] *= 3 } else { w[4] *= 3; w[5] *= 2 }
        var x = r.nextDouble() * w.sum()
        for (i in w.indices) { x -= w[i]; if (x <= 0) return i }
        return w.size - 1
    }

    private fun duelloTuru(akis: MutableList<AkisOlayi>, baslangic: Long, g: Int, yorgun: Boolean): Long {
        var t = baslangic
        akis += AkisOlayi(t, AkisTuru.KILIT_ACMA)
        t += 3000
        val alan = alanlar[g % alanlar.size]
        val ogeler = OgeSeti.alanaGore.getValue(alan).map { it.id }
        repeat(40) { i ->
            val hizli = i % 2 == 0
            val (a, b) = ogeler.shuffled(r).take(2)
            val pa = if (rastgeleSecen) 0.5 else sig(gercekTheta(a, g, hizli, yorgun) - gercekTheta(b, g, hizli, yorgun))
            val secilenA = r.nextDouble() < pa
            val tepki = exp(kotlin.math.ln(if (hizli) 650.0 else 1600.0) + 0.3 * gauss())
            akis += AkisOlayi(
                t, AkisTuru.DUELLO,
                oge = if (secilenA) a else b, karsi = if (secilenA) b else a,
                hizli = hizli, sayi = tepki,
            )
            t += tepki.toLong() + 450
        }
        akis += AkisOlayi(t, AkisTuru.EKRAN_KAPANMA)
        return t + 1000
    }

    /** Sahte kişinin o anki gerçek tercih gücü. */
    fun gercekTheta(id: String, g: Int, hizli: Boolean, yorgun: Boolean): Double {
        var x = theta[id] ?: 0.0
        x += (kayma[id] ?: 0.0) * g / gun.toDouble()
        if (hizli && yorgun && id in rahatlatici) x += durumEtkisi
        return x
    }

    private fun sig(x: Double) = 1.0 / (1.0 + exp(-x))
}
