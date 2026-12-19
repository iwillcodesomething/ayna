package ayna.cekirdek.birlesik

import ayna.cekirdek.duello.BradleyTerry
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max

/**
 * Birleşik modelin yenmesi gereken basit ama güçlü yöntemler. Hepsi aynı akışı aynı sırayla görür ve
 * her olaydan sonra güncellenir (çevrimiçi; modelle eşit koşul).
 *
 *  Sonraki uygulama: Sıklık (en çok kullanılan), Son kullanılan (şu ankinden önceki en yeni uygulama),
 *  Saatli Markov (şu anki bağlam × 4 saatlik dilim → sonraki, geri çekilmeli).
 *  Düello: Kazanma oranı, Bradley–Terry (tek), Bradley–Terry (hızlı ve rahat ayrı).
 *  Süre: (önceki olay türü × saat dilimi) ortancası.
 */
class TabanCizgileri(private val ofsetDakika: Int = 180) {

    enum class UygulamaYontemi(val ad: String) { SIKLIK("Sıklık"), SON("Son kullanılan"), SAATLI_MARKOV("Saatli Markov") }
    enum class DuelloYontemi(val ad: String) { ORAN("Kazanma oranı"), BT("Bradley–Terry"), BT_MOD("Bradley–Terry (mod ayrı)") }

    /** Sıra beklentisi: eşitlikler rastgele bozulursa doğru öğenin ilk k'da olma olasılığı ve 1/sıra beklentisi. */
    data class Sira(val ilk1: Double, val ilk3: Double, val ters: Double)

    private val sayim = HashMap<String, Int>()
    private var toplam = 0
    private val gecis = HashMap<String, HashMap<String, Int>>()
    private val gecisToplam = HashMap<String, Int>()
    private val saatli = HashMap<String, HashMap<String, Int>>()
    private val saatliToplam = HashMap<String, Int>()
    private val sonKullanma = HashMap<String, Long>()
    private var sayacZaman = 0L
    private var baglam = "<bas>"
    private var sonUygulama: String? = null

    private val galibiyet = HashMap<String, Int>()
    private val maclar = HashMap<String, Int>()
    private val duellolar = ArrayList<AkisOlayi>()
    private var bt = emptyMap<String, Double>()
    private var btHizli = emptyMap<String, Double>()
    private var btRahat = emptyMap<String, Double>()
    private var sonUydurma = 0

    private val sureler = HashMap<String, ArrayDeque<Double>>()
    private var oncekiTur: AkisTuru? = null
    private var oncekiZaman: Long? = null

    private fun dilim(zamanMs: Long): Int = (Math.floorMod(zamanMs / 60_000 + ofsetDakika, 1440L) / 240).toInt()

    private fun baglamOf(o: AkisOlayi) = if (o.tur == AkisTuru.UYGULAMA) "U:" + o.oge else "T:" + o.tur.name

    fun uygulamaSirasi(o: AkisOlayi): Map<UygulamaYontemi, Sira>? {
        val hedef = o.oge ?: return null
        val adaylar = sayim.keys
        if (hedef !in adaylar || adaylar.size < 2) return null
        val sonuc = HashMap<UygulamaYontemi, Sira>()
        // Sıklık
        sonuc[UygulamaYontemi.SIKLIK] = sirala(adaylar.associateWith { sayim.getValue(it).toDouble() }, hedef)
        // Son kullanılan (şu an açık olan hariç).
        sonuc[UygulamaYontemi.SON] = sirala(adaylar.associateWith { if (it == sonUygulama && baglam.startsWith("U:")) -1.0 else (sonKullanma[it] ?: 0L).toDouble() }, hedef)
        // Saatli Markov (geri çekilmeli): P(j | bağlam, dilim) ← P(j | bağlam) ← P(j).
        val d = dilim(o.zamanMs)
        val k1 = baglam; val k2 = "$baglam|$d"
        val v = adaylar.size
        val puan = adaylar.associateWith { j ->
            val p1 = (sayim.getValue(j) + 1.0) / (toplam + v)
            val p2 = ((gecis[k1]?.get(j) ?: 0) + 2.0 * p1) / ((gecisToplam[k1] ?: 0) + 2.0)
            ((saatli[k2]?.get(j) ?: 0) + 2.0 * p2) / ((saatliToplam[k2] ?: 0) + 2.0)
        }
        sonuc[UygulamaYontemi.SAATLI_MARKOV] = sirala(puan, hedef)
        return sonuc
    }

    fun duelloOlasiligi(o: AkisOlayi): Map<DuelloYontemi, Double> {
        val a = o.oge!!; val b = o.karsi!!
        fun oran(x: String) = ((galibiyet[x] ?: 0) + 1.0) / ((maclar[x] ?: 0) + 2.0)
        fun sig(x: Double) = 1 / (1 + exp(-x))
        val ra = oran(a); val rb = oran(b)
        val pOran = (ra * (1 - rb)) / (ra * (1 - rb) + rb * (1 - ra)) // Log5 birleşimi
        val modBt = if (o.hizli) btHizli else btRahat
        return mapOf(
            DuelloYontemi.ORAN to pOran,
            DuelloYontemi.BT to sig((bt[a] ?: 0.0) - (bt[b] ?: 0.0)),
            DuelloYontemi.BT_MOD to sig((modBt[a] ?: 0.0) - (modBt[b] ?: 0.0)),
        )
    }

    /** Önceki olaydan bu olaya geçecek sürenin log tahmini. */
    fun sureTahmini(o: AkisOlayi): Double? {
        val t = oncekiTur ?: return null
        val z = oncekiZaman ?: return null
        val liste = sureler["${t.name}|${dilim(z)}"] ?: sureler[t.name] ?: return null
        if (liste.isEmpty()) return null
        val s = liste.sorted()
        return s[s.size / 2]
    }

    fun ogren(o: AkisOlayi) {
        sayacZaman++
        oncekiZaman?.let { z ->
            val g = ln(1.0 + max(0L, o.zamanMs - z) / 1000.0)
            for (k in listOf("${oncekiTur!!.name}|${dilim(z)}", oncekiTur!!.name)) {
                val l = sureler.getOrPut(k) { ArrayDeque() }
                l.addLast(g); if (l.size > 400) l.removeFirst()
            }
        }
        if (o.tur == AkisTuru.UYGULAMA) {
            val j = o.oge!!
            sayim[j] = (sayim[j] ?: 0) + 1; toplam++
            val k2 = "$baglam|${dilim(o.zamanMs)}"
            gecis.getOrPut(baglam) { HashMap() }.merge(j, 1, Int::plus); gecisToplam.merge(baglam, 1, Int::plus)
            saatli.getOrPut(k2) { HashMap() }.merge(j, 1, Int::plus); saatliToplam.merge(k2, 1, Int::plus)
            sonKullanma[j] = sayacZaman
            sonUygulama = j
        }
        if (o.tur == AkisTuru.DUELLO) {
            galibiyet.merge(o.oge!!, 1, Int::plus)
            maclar.merge(o.oge, 1, Int::plus); maclar.merge(o.karsi!!, 1, Int::plus)
            duellolar += o
            if (duellolar.size - sonUydurma >= 40) {
                sonUydurma = duellolar.size
                fun uydur(l: List<AkisOlayi>): Map<String, Double> {
                    if (l.isEmpty()) return emptyMap()
                    val ogeler = l.flatMap { listOf(it.oge!!, it.karsi!!) }.distinct()
                    return BradleyTerry.tahmin(ogeler, l.map { it.oge!! to it.karsi!! }, enCokTur = 300, tolerans = 1e-6)
                }
                bt = uydur(duellolar)
                btHizli = uydur(duellolar.filter { it.hizli })
                btRahat = uydur(duellolar.filter { !it.hizli })
            }
        }
        baglam = baglamOf(o)
        oncekiTur = o.tur
        oncekiZaman = o.zamanMs
    }

    companion object {
        fun sirala(puan: Map<String, Double>, hedef: String): Sira {
            val p = puan.getValue(hedef)
            val buyuk = puan.values.count { it > p }
            val esit = puan.values.count { it == p } - 1
            fun ilk(k: Int) = if (buyuk >= k) 0.0 else minOf(1.0, (k - buyuk).toDouble() / (esit + 1))
            var ters = 0.0
            for (i in 0..esit) ters += 1.0 / (buyuk + 1 + i)
            return Sira(ilk(1), ilk(3), ters / (esit + 1))
        }
    }
}
