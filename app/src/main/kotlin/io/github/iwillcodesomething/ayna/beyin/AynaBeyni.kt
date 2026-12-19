package io.github.iwillcodesomething.ayna.beyin

import android.content.Context
import ayna.cekirdek.birlesik.AkisOlayi
import ayna.cekirdek.birlesik.AkisTuru
import ayna.cekirdek.birlesik.AynaModeli
import ayna.cekirdek.birlesik.CanliOgrenme
import ayna.cekirdek.birlesik.TabanCizgileri
import io.github.iwillcodesomething.ayna.olcum.AkisAktarimi
import io.github.iwillcodesomething.ayna.olcum.KullanimOlcumu
import io.github.iwillcodesomething.ayna.veri.SifreliVeritabani
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.TimeZone

/**
 * Telefondaki birleşik model (K-25). Uygulama açıldığında: yeni kullanım olaylarını ortak akışa ekler, modeli
 * kayıttan yükler, yeni olayları önce tahmin edip sonra öğrenir, canlı isabet sayaçlarını günceller, kaydeder.
 */
object AynaBeyni {

    data class Durum(
        val sayac: CanliOgrenme.Sayac,
        val olaySayisi: Int,
        val uygulamaOlayi: Int,
        val duelloOlayi: Int,
        val yeniOlay: Int,
        val izin: Boolean,
        /** Ortak akışın kapsadığı gün. */
        val gun: Double,
        /** Şu an için modelin sıradaki uygulama tahmini (ad, olasılık). */
        val siradaki: List<Pair<String, Double>>,
    )

    private const val BLOB = "ayna_modeli"
    private const val SAYAC = "canli_sayac"
    private const val SON_MS = "model_son_ms"
    private const val SON_SAYI = "model_son_sayi"
    private const val AKIS_SON = "akis_son_ms"

    private val kilit = Mutex()

    @Volatile var model: AynaModeli? = null
        private set
    @Volatile var taban: TabanCizgileri? = null
        private set
    @Volatile var sonDurum: Durum? = null
        private set

    fun ofsetDakika(): Int = TimeZone.getDefault().getOffset(System.currentTimeMillis()) / 60_000

    /** Ortak akış: kullanım olayları + düellolar, zaman sırasıyla. */
    fun tumAkis(db: SifreliVeritabani): List<AkisOlayi> =
        (db.akis() + db.duellolar().mapNotNull(CanliOgrenme::duellodan)).sortedBy { it.zamanMs }

    suspend fun guncelle(ctx: Context): Durum = withContext(Dispatchers.Default) {
        kilit.withLock {
            val app = ctx.applicationContext
            val izin = runCatching { KullanimOlcumu.izinVarMi(app) }.getOrDefault(false)
            val simdi = System.currentTimeMillis()
            val nesil = SifreliVeritabani.nesil
            // 1) Kısa yazma: yeni kullanım olaylarını akışa ekle, modelin kaydını oku.
            class Okunan(val akis: List<AkisOlayi>, val blob: ByteArray?, val sayac: CanliOgrenme.Sayac, val sonMs: Long, val sonSayi: Int)
            val okunan = SifreliVeritabani.yazmaKilidi.withLock {
                SifreliVeritabani.ac(app).use { db ->
                    if (izin) {
                        val son = db.bilgiOku(AKIS_SON)?.toLongOrNull() ?: (simdi - AkisAktarimi.ILK_PENCERE_MS)
                        val yeni = runCatching { AkisAktarimi.oku(app, son + 1, simdi) }.getOrDefault(emptyList())
                        db.akisEkle(yeni)
                        db.bilgiYaz(AKIS_SON, simdi.toString())
                    }
                    Okunan(
                        akis = tumAkis(db),
                        blob = db.blobOku(BLOB),
                        sayac = CanliOgrenme.Sayac.oku(db.bilgiOku(SAYAC)),
                        sonMs = db.bilgiOku(SON_MS)?.toLongOrNull() ?: Long.MIN_VALUE,
                        sonSayi = db.bilgiOku(SON_SAYI)?.toIntOrNull() ?: Int.MAX_VALUE,
                    )
                }
            }
            // 2) Öğrenme veritabanını kilitlemeden yapılır (düello kayıtları beklemesin).
            val sonuc = CanliOgrenme(ofsetDakika()).guncelle(okunan.blob, okunan.sayac, okunan.akis, okunan.sonMs, okunan.sonSayi)
            // 3) Kısa yazma: modeli kaydet.
            if (sonuc.yeniOlay > 0 || okunan.blob == null) {
                SifreliVeritabani.yazmaKilidi.withLock {
                    // Bu sırada "Hepsini sil" yapıldıysa eski verinin modeli yeni veritabanına yazılmaz.
                    if (SifreliVeritabani.nesil == nesil) SifreliVeritabani.ac(app).use { db ->
                        db.blobYaz(BLOB, sonuc.model.disaAktar())
                        db.bilgiYaz(SAYAC, sonuc.sayac.metin())
                        db.bilgiYaz(SON_MS, sonuc.sonOgrenilenMs.toString())
                        db.bilgiYaz(SON_SAYI, sonuc.sonMsSayisi.toString())
                    }
                }
            }
            if (SifreliVeritabani.nesil != nesil) {
                unut()
                return@withLock Durum(CanliOgrenme.Sayac(), 0, 0, 0, 0, izin, 0.0, emptyList())
            }
            model = sonuc.model
            taban = sonuc.taban
            val akis = okunan.akis
            val ilk = akis.firstOrNull()?.zamanMs
            val d = Durum(
                sayac = sonuc.sayac,
                olaySayisi = akis.size,
                uygulamaOlayi = akis.count { it.tur == AkisTuru.UYGULAMA },
                duelloOlayi = akis.count { it.tur == AkisTuru.DUELLO },
                yeniOlay = sonuc.yeniOlay,
                izin = izin,
                gun = if (ilk == null) 0.0 else (simdi - ilk) / 86_400_000.0,
                siradaki = sonuc.model.sonrakiUygulama(simdi).take(3).map { (p, o) -> AkisAktarimi.uygulamaAdi(app, p) to o },
            )
            sonDurum = d
            d
        }
    }

    /** Model kaydedilmiş hâlinin bir kopyası (oyun içinde öğrenip asıl modeli bozmamak için). */
    fun modelKopyasi(): AynaModeli? {
        val m = model ?: return null
        return AynaModeli(AynaModeli.Ayar(ofsetDakika = ofsetDakika())).also { it.iceAktar(m.disaAktar()) }
    }

    /** "Her şeyi sil" sonrası bellekteki model de unutulur. */
    fun unut() {
        model = null
        taban = null
        sonDurum = null
    }
}
