package io.github.iwillcodesomething.ayna.veri

import android.content.Context
import android.os.Build
import io.github.iwillcodesomething.ayna.BuildConfig
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter

/**
 * Uygulama çökerse hatanın teknik ayrıntısını telefonun içine, yedeklenmeyen bir dosyaya yazar.
 * Bir sonraki açılışta ana ekranda gösterilir; kullanıcı isterse kopyalayıp bize iletir.
 * İnternet izni olmadığı için hiçbir yere kendiliğinden gitmez. Kişisel veri yazılmaz,
 * yalnızca hata türü ve kod satırları.
 */
object CokmeKaydi {
    private const val DOSYA = "son_cokme.txt"
    @Volatile private var kuruldu = false

    private fun dosya(ctx: Context) = File(ctx.noBackupFilesDir, DOSYA)

    fun kur(ctx: Context) {
        if (kuruldu) return
        kuruldu = true
        val uygulama = ctx.applicationContext
        val onceki = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { is_, hata ->
            runCatching {
                val yazi = StringWriter()
                hata.printStackTrace(PrintWriter(yazi))
                dosya(uygulama).writeText(
                    "Ayna ${BuildConfig.VERSION_NAME} · Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) · " +
                        "${Build.MANUFACTURER} ${Build.MODEL}\n${yazi.toString().take(6000)}"
                )
            }
            onceki?.uncaughtException(is_, hata)
        }
    }

    fun oku(ctx: Context): String? = dosya(ctx).takeIf { it.exists() }?.readText()

    fun temizle(ctx: Context) {
        dosya(ctx).delete()
    }

    /** Çökmeyen hatalar için de aynı yere yazar (ör. analiz sırasında yakalanan hata). */
    fun yaz(ctx: Context, nerede: String, hata: Throwable) {
        runCatching {
            val yazi = StringWriter()
            hata.printStackTrace(PrintWriter(yazi))
            dosya(ctx).writeText(
                "Ayna ${BuildConfig.VERSION_NAME} · Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) · " +
                    "${Build.MANUFACTURER} ${Build.MODEL} · $nerede\n${yazi.toString().take(6000)}"
            )
        }
    }
}
