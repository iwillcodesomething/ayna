package io.github.iwillcodesomething.ayna.olcum

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Process
import java.time.Duration
import java.time.Instant

/**
 * V0 ölçümü: Android bu telefonda kullanım geçmişini ne kadar geriye tutuyor?
 * Yol haritasındaki V1 telefon ritmi modülü bu sürelere göre tasarlanacak.
 * Hiçbir şey kaydedilmez; yalnızca tarihler ve sayılar ekranda gösterilir.
 */
object KullanimOlcumu {

    data class Sonuc(
        val olcumZamani: Instant,
        /** Ayrıntılı olayların (ön plana geçme, kilit açma) en eskisi. */
        val enEskiOlay: Instant?,
        /** Aralık türü -> o türdeki en eski özet kaydın başlangıcı. */
        val enEskiOzet: Map<String, Instant?>,
        val son24SaatOlay: Int,
        val son24SaatKilitAcma: Int,
        val son24SaatUygulamaGecisi: Int,
        val olcumSuresiMs: Long,
    ) {
        fun gunOnce(an: Instant?): Long? = an?.let { Duration.between(it, olcumZamani).toDays() }
    }

    fun izinVarMi(ctx: Context): Boolean {
        val ops = ctx.getSystemService(AppOpsManager::class.java)
        val mod = ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.packageName)
        return mod == AppOpsManager.MODE_ALLOWED
    }

    fun olc(ctx: Context): Sonuc {
        val bas = System.currentTimeMillis()
        val usm = ctx.getSystemService(UsageStatsManager::class.java)
        val simdi = System.currentTimeMillis()
        val gun = 24L * 3600 * 1000

        // Ayrıntılı olaylar: 30 günlük pencerelerle geriye gidilir, en eski olay bulunur.
        var enEski: Long? = null
        var bosPencere = 0
        var pencereSonu = simdi
        for (i in 0 until 36) {
            val pencereBasi = pencereSonu - 30 * gun
            val olaylar = usm.queryEvents(pencereBasi, pencereSonu)
            val e = UsageEvents.Event()
            var bulundu = false
            if (olaylar.hasNextEvent()) {
                olaylar.getNextEvent(e)
                enEski = e.timeStamp
                bulundu = true
            }
            if (!bulundu) {
                bosPencere++
                if (enEski != null || bosPencere >= 2) break
            }
            pencereSonu = pencereBasi
        }

        var olay = 0
        var kilit = 0
        var gecis = 0
        val son = usm.queryEvents(simdi - gun, simdi)
        val e = UsageEvents.Event()
        while (son.hasNextEvent()) {
            son.getNextEvent(e)
            olay++
            when (e.eventType) {
                UsageEvents.Event.KEYGUARD_HIDDEN -> kilit++
                UsageEvents.Event.ACTIVITY_RESUMED -> gecis++
            }
        }

        val araliklar = mapOf(
            "Günlük" to UsageStatsManager.INTERVAL_DAILY,
            "Haftalık" to UsageStatsManager.INTERVAL_WEEKLY,
            "Aylık" to UsageStatsManager.INTERVAL_MONTHLY,
            "Yıllık" to UsageStatsManager.INTERVAL_YEARLY,
        )
        val ozet = araliklar.mapValues { (_, tur) ->
            usm.queryUsageStats(tur, simdi - 5L * 365 * gun, simdi)
                .minOfOrNull { it.firstTimeStamp }
                ?.let { Instant.ofEpochMilli(it) }
        }
        return Sonuc(
            olcumZamani = Instant.ofEpochMilli(simdi),
            enEskiOlay = enEski?.let { Instant.ofEpochMilli(it) },
            enEskiOzet = ozet,
            son24SaatOlay = olay,
            son24SaatKilitAcma = kilit,
            son24SaatUygulamaGecisi = gecis,
            olcumSuresiMs = System.currentTimeMillis() - bas,
        )
    }
}
