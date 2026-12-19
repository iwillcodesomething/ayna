package io.github.iwillcodesomething.ayna.olcum

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import ayna.cekirdek.birlesik.AkisOlayi
import ayna.cekirdek.birlesik.AkisTuru

/**
 * Telefon ritmi modülü (M2): Android'in kullanım olaylarını ortak akışa çevirir (K-25, K-29).
 * Yalnızca olay türü, zaman ve uygulama paket adı okunur; uygulamaların içeriği okunmaz.
 */
object AkisAktarimi {

    /** İlk okumada en çok bu kadar geriye gidilir; Android ayrıntılı olayları genellikle 7–10 gün tutar. */
    const val ILK_PENCERE_MS = 10L * 24 * 3600 * 1000

    fun oku(ctx: Context, basMs: Long, bitMs: Long): List<AkisOlayi> {
        if (bitMs <= basMs) return emptyList()
        val usm = ctx.getSystemService(UsageStatsManager::class.java) ?: return emptyList()
        val haric = haricPaketler(ctx)
        val olaylar = usm.queryEvents(basMs, bitMs) ?: return emptyList()
        val e = UsageEvents.Event()
        val liste = ArrayList<AkisOlayi>()
        var sonUygulama: String? = null
        while (olaylar.hasNextEvent()) {
            olaylar.getNextEvent(e)
            when (e.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> {
                    val p = e.packageName ?: continue
                    if (p in haric || p == sonUygulama) continue
                    liste += AkisOlayi(e.timeStamp, AkisTuru.UYGULAMA, oge = p)
                    sonUygulama = p
                }
                UsageEvents.Event.KEYGUARD_HIDDEN -> {
                    liste += AkisOlayi(e.timeStamp, AkisTuru.KILIT_ACMA)
                    sonUygulama = null
                }
                UsageEvents.Event.SCREEN_NON_INTERACTIVE -> {
                    liste += AkisOlayi(e.timeStamp, AkisTuru.EKRAN_KAPANMA)
                    sonUygulama = null
                }
            }
        }
        return liste
    }

    /** Ana ekran uygulaması ve sistem arayüzü birer "uygulama açılışı" sayılmaz. */
    private fun haricPaketler(ctx: Context): Set<String> {
        val ana = runCatching {
            ctx.packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0)
                .mapNotNull { it.activityInfo?.packageName }
        }.getOrDefault(emptyList())
        return (ana + listOf("com.android.systemui", "android")).toSet()
    }

    /** Paket adından kişinin gördüğü uygulama adı. Bulunamazsa paket adı. */
    fun uygulamaAdi(ctx: Context, paket: String): String = runCatching {
        val pm = ctx.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(paket, 0)).toString()
    }.getOrDefault(paket)
}
