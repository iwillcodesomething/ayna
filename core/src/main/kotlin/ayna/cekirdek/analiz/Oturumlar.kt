package ayna.cekirdek.analiz

import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

/** Ard arda gelen olaylardan oluşan kesintisiz kullanım dönemi. */
data class Oturum(val baslangic: Instant, val bitis: Instant, val olaySayisi: Int) {
    val sure: Duration get() = Duration.between(baslangic, bitis)
}

val TURKIYE: ZoneId = ZoneId.of("Europe/Istanbul")

object Oturumlar {

    /** Varsayılan boşluk: 5 dakikadan uzun sessizlik yeni oturum başlatır (yol haritası, modül 1). */
    val VARSAYILAN_BOSLUK: Duration = Duration.ofMinutes(5)

    /** Zaman damgalarını oturumlara böler. Girdi sırasız olabilir. */
    fun bol(zamanlar: Collection<Instant>, bosluk: Duration = VARSAYILAN_BOSLUK): List<Oturum> {
        if (zamanlar.isEmpty()) return emptyList()
        val sirali = zamanlar.sorted()
        val sonuc = ArrayList<Oturum>()
        var bas = sirali[0]
        var son = sirali[0]
        var sayi = 1
        for (i in 1 until sirali.size) {
            val z = sirali[i]
            if (Duration.between(son, z) > bosluk) {
                sonuc.add(Oturum(bas, son, sayi))
                bas = z
                sayi = 0
            }
            son = z
            sayi++
        }
        sonuc.add(Oturum(bas, son, sayi))
        return sonuc
    }

    /** Saat dilimine göre 00:00–04:00 arasında başlayan oturum mu. */
    fun geceMi(oturum: Oturum, bolge: ZoneId = TURKIYE): Boolean =
        oturum.baslangic.atZone(bolge).hour in 0..3

    /** Haftanın pazartesisi -> o hafta başlayan oturumlar içinde gece oturumlarının payı. */
    fun haftalikGecePayi(oturumlar: List<Oturum>, bolge: ZoneId = TURKIYE): Map<LocalDate, HaftalikPay> {
        val gruplar = oturumlar.groupBy {
            it.baslangic.atZone(bolge).toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        }
        return gruplar.toSortedMap().mapValues { (_, liste) ->
            HaftalikPay(gece = liste.count { geceMi(it, bolge) }, toplam = liste.size)
        }
    }
}

data class HaftalikPay(val gece: Int, val toplam: Int) {
    val pay: Double get() = if (toplam == 0) 0.0 else gece.toDouble() / toplam
}
