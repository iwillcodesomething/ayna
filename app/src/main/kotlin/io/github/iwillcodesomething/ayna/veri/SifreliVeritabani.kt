package io.github.iwillcodesomething.ayna.veri

import android.content.Context
import ayna.cekirdek.birlesik.AkisOlayi
import ayna.cekirdek.birlesik.AkisTuru
import ayna.cekirdek.birlesik.Bulgular
import ayna.cekirdek.duello.Alan
import ayna.cekirdek.duello.Beyan
import ayna.cekirdek.duello.DuelloKaydi
import ayna.cekirdek.duello.Mod
import ayna.cekirdek.model.Kaynak
import ayna.cekirdek.model.OLAY_SEMA_SURUMU
import ayna.cekirdek.model.Olay
import ayna.cekirdek.model.OlayTuru
import net.zetetic.database.DatabaseErrorHandler
import net.zetetic.database.sqlcipher.SQLiteDatabase
import net.zetetic.database.sqlcipher.SQLiteDatabaseHook
import kotlinx.coroutines.sync.withLock
import java.io.Closeable
import java.time.Instant

/** Olayların tutulduğu SQLCipher ile şifreli SQLite veritabanı. */
class SifreliVeritabani private constructor(private val db: SQLiteDatabase) : Closeable {

    companion object {
        const val DOSYA = "ayna.db"

        @Volatile private var kutuphaneYuklendi = false

        /** Aynı anda iki bağlantının yazmaya çalışıp "veritabanı kilitli" hatası almaması için yazmalar sıraya girer. */
        val yazmaKilidi = kotlinx.coroutines.sync.Mutex()

        private fun kutuphaneyiYukle() {
            if (!kutuphaneYuklendi) {
                System.loadLibrary("sqlcipher")
                kutuphaneYuklendi = true
            }
        }

        fun ac(ctx: Context): SifreliVeritabani {
            kutuphaneyiYukle()
            val parola = AnahtarKasasi.parola(ctx)
            val dosya = ctx.getDatabasePath(DOSYA)
            dosya.parentFile?.mkdirs()
            val db = try {
                SQLiteDatabase.openOrCreateDatabase(
                    dosya, parola,
                    null as SQLiteDatabase.CursorFactory?,
                    null as DatabaseErrorHandler?,
                    null as SQLiteDatabaseHook?,
                )
            } finally {
                parola.fill(0)
            }
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS olay (" +
                    "id INTEGER PRIMARY KEY, zaman_ms INTEGER NOT NULL, kaynak TEXT NOT NULL, tur TEXT NOT NULL, " +
                    "hedef TEXT, metin TEXT, sure_ms INTEGER)"
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS olay_zaman ON olay(zaman_ms)")
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS duello (" +
                    "id INTEGER PRIMARY KEY, zaman_ms INTEGER NOT NULL, mod TEXT NOT NULL, sol TEXT NOT NULL, " +
                    "sag TEXT NOT NULL, secilen TEXT, tepki_ms INTEGER)"
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS beyan (" +
                    "id INTEGER PRIMARY KEY, zaman_ms INTEGER NOT NULL, alan TEXT NOT NULL, sirali TEXT NOT NULL)"
            )
            db.execSQL("CREATE TABLE IF NOT EXISTS bilgi (ad TEXT PRIMARY KEY, deger TEXT)")
            // Ortak olay akışı (K-25): modüllerin yazdığı olaylar. Düellolar kendi tablosundan akışa çevrilir.
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS akis (" +
                    "id INTEGER PRIMARY KEY, zaman_ms INTEGER NOT NULL, tur TEXT NOT NULL, oge TEXT, karsi TEXT, " +
                    "hizli INTEGER NOT NULL DEFAULT 0, sayi REAL)"
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS akis_zaman ON akis(zaman_ms)")
            // Birleşik modelin kaydı.
            // Android imleç penceresi 2 MB ile sınırlı; model kaydı 256 KB parçalara bölünür.
            db.execSQL("CREATE TABLE IF NOT EXISTS blob (ad TEXT NOT NULL, parca INTEGER NOT NULL, veri BLOB NOT NULL, PRIMARY KEY(ad, parca))")
            // Fark etmediklerin puanları (K-28).
            db.execSQL("CREATE TABLE IF NOT EXISTS bulgu_puan (kimlik TEXT PRIMARY KEY, puan TEXT NOT NULL, zaman_ms INTEGER NOT NULL)")
            // İncelenmiş fotoğrafların MediaStore kimliği (yeniden incelememek için) ve konusu. Fotoğrafın kendisi yok.
            db.execSQL("CREATE TABLE IF NOT EXISTS foto (medya_id INTEGER PRIMARY KEY, zaman_ms INTEGER NOT NULL, konu TEXT NOT NULL)")
            // Ölçümlerin ham sayıları (ses enerjisi dB, yazma temposu…). Ses, metin ve görüntü burada yoktur; yalnızca sayılar.
            db.execSQL("CREATE TABLE IF NOT EXISTS olcum (id INTEGER PRIMARY KEY, zaman_ms INTEGER NOT NULL, tur TEXT NOT NULL, ad TEXT NOT NULL, deger REAL NOT NULL)")
            // Kendini tahmin oyununun kilitli tahminleri.
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS tahmin (" +
                    "id INTEGER PRIMARY KEY, zaman_ms INTEGER NOT NULL, ozet TEXT NOT NULL, tuz TEXT NOT NULL, " +
                    "tahmin TEXT NOT NULL, gercek TEXT NOT NULL, model_dogru INTEGER NOT NULL, taban_dogru INTEGER NOT NULL)"
            )
            db.execSQL("INSERT OR REPLACE INTO bilgi(ad, deger) VALUES ('sema_surumu', ?)", arrayOf<Any?>(OLAY_SEMA_SURUMU.toString()))
            return SifreliVeritabani(db)
        }

        /** "Hepsini sil" her yapıldığında artar; o sırada sürmekte olan işler eski veriyi yeni veritabanına yazmaz. */
        @Volatile var nesil = 0
            private set

        /** Veritabanını, parolayı ve anahtarı siler. Kurtarılamaz. Süren bir yazmanın bitmesini bekler. */
        fun hepsiniSil(ctx: Context) {
            kotlinx.coroutines.runBlocking {
                yazmaKilidi.withLock {
                    nesil++
                    ctx.deleteDatabase(DOSYA)
                    AnahtarKasasi.yokEt(ctx)
                }
            }
        }
    }

    fun ekle(olaylar: List<Olay>) {
        db.beginTransaction()
        try {
            val st = db.compileStatement("INSERT INTO olay(zaman_ms, kaynak, tur, hedef, metin, sure_ms) VALUES (?,?,?,?,?,?)")
            for (o in olaylar) {
                st.clearBindings()
                st.bindLong(1, o.zaman.toEpochMilli())
                st.bindString(2, o.kaynak.name)
                st.bindString(3, o.tur.name)
                val hedef = o.hedef
                val metin = o.metin
                val sure = o.sureMs
                if (hedef != null) st.bindString(4, hedef) else st.bindNull(4)
                if (metin != null) st.bindString(5, metin) else st.bindNull(5)
                if (sure != null) st.bindLong(6, sure) else st.bindNull(6)
                st.executeInsert()
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun sayi(): Long = db.rawQuery("SELECT COUNT(*) FROM olay", arrayOf<String>()).use { c ->
        if (c.moveToFirst()) c.getLong(0) else 0L
    }

    fun hepsi(): List<Olay> = db.rawQuery(
        "SELECT zaman_ms, kaynak, tur, hedef, metin, sure_ms FROM olay ORDER BY zaman_ms", arrayOf<String>()
    ).use { c ->
        val liste = ArrayList<Olay>(c.count)
        while (c.moveToNext()) {
            liste.add(
                Olay(
                    zaman = Instant.ofEpochMilli(c.getLong(0)),
                    kaynak = Kaynak.valueOf(c.getString(1)),
                    tur = OlayTuru.valueOf(c.getString(2)),
                    hedef = if (c.isNull(3)) null else c.getString(3),
                    metin = if (c.isNull(4)) null else c.getString(4),
                    sureMs = if (c.isNull(5)) null else c.getLong(5),
                )
            )
        }
        liste
    }

    fun temizle() = db.execSQL("DELETE FROM olay")

    fun duelloEkle(k: DuelloKaydi) {
        db.execSQL(
            "INSERT INTO duello(zaman_ms, mod, sol, sag, secilen, tepki_ms) VALUES (?,?,?,?,?,?)",
            arrayOf<Any?>(k.zaman.toEpochMilli(), k.mod.name, k.solId, k.sagId, k.secilenId, k.tepkiMs),
        )
    }

    fun duellolar(): List<DuelloKaydi> = db.rawQuery(
        "SELECT zaman_ms, mod, sol, sag, secilen, tepki_ms FROM duello ORDER BY zaman_ms", arrayOf<String>()
    ).use { c ->
        val liste = ArrayList<DuelloKaydi>(c.count)
        while (c.moveToNext()) {
            liste.add(
                DuelloKaydi(
                    zaman = Instant.ofEpochMilli(c.getLong(0)),
                    mod = Mod.valueOf(c.getString(1)),
                    solId = c.getString(2),
                    sagId = c.getString(3),
                    secilenId = if (c.isNull(4)) null else c.getString(4),
                    tepkiMs = if (c.isNull(5)) null else c.getLong(5),
                )
            )
        }
        liste
    }

    fun beyanEkle(b: Beyan) {
        db.execSQL(
            "INSERT INTO beyan(zaman_ms, alan, sirali) VALUES (?,?,?)",
            arrayOf<Any?>(b.zaman.toEpochMilli(), b.alan.name, b.sirali.joinToString(",")),
        )
    }

    /** Her alan için en son beyan. */
    fun sonBeyanlar(): Map<Alan, Beyan> = db.rawQuery(
        "SELECT zaman_ms, alan, sirali FROM beyan ORDER BY zaman_ms", arrayOf<String>()
    ).use { c ->
        val m = LinkedHashMap<Alan, Beyan>()
        while (c.moveToNext()) {
            val alan = Alan.valueOf(c.getString(1))
            m[alan] = Beyan(Instant.ofEpochMilli(c.getLong(0)), alan, c.getString(2).split(","))
        }
        m
    }

    // ---------------- ortak olay akışı ----------------

    fun akisEkle(olaylar: List<AkisOlayi>) {
        if (olaylar.isEmpty()) return
        db.beginTransaction()
        try {
            val st = db.compileStatement("INSERT INTO akis(zaman_ms, tur, oge, karsi, hizli, sayi) VALUES (?,?,?,?,?,?)")
            for (o in olaylar) {
                st.clearBindings()
                st.bindLong(1, o.zamanMs)
                st.bindString(2, o.tur.name)
                val oge = o.oge
                val karsi = o.karsi
                val sayi = o.sayi
                if (oge != null) st.bindString(3, oge) else st.bindNull(3)
                if (karsi != null) st.bindString(4, karsi) else st.bindNull(4)
                st.bindLong(5, if (o.hizli) 1L else 0L)
                if (sayi != null) st.bindDouble(6, sayi) else st.bindNull(6)
                st.executeInsert()
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun akis(): List<AkisOlayi> = db.rawQuery(
        "SELECT zaman_ms, tur, oge, karsi, hizli, sayi FROM akis ORDER BY zaman_ms, id", arrayOf<String>()
    ).use { c ->
        val liste = ArrayList<AkisOlayi>(c.count)
        while (c.moveToNext()) {
            val tur = runCatching { AkisTuru.valueOf(c.getString(1)) }.getOrNull() ?: continue
            val o = runCatching {
                AkisOlayi(
                    zamanMs = c.getLong(0),
                    tur = tur,
                    oge = if (c.isNull(2)) null else c.getString(2),
                    karsi = if (c.isNull(3)) null else c.getString(3),
                    hizli = c.getLong(4) != 0L,
                    sayi = if (c.isNull(5)) null else c.getDouble(5),
                )
            }.getOrNull() ?: continue
            liste.add(o)
        }
        liste
    }

    fun akisSayisi(tur: AkisTuru? = null): Long = db.rawQuery(
        if (tur == null) "SELECT COUNT(*) FROM akis" else "SELECT COUNT(*) FROM akis WHERE tur = ?",
        if (tur == null) arrayOf<String>() else arrayOf(tur.name),
    ).use { c -> if (c.moveToFirst()) c.getLong(0) else 0L }

    // ---------------- küçük kayıtlar ----------------

    fun bilgiOku(ad: String): String? = db.rawQuery("SELECT deger FROM bilgi WHERE ad = ?", arrayOf(ad)).use { c ->
        if (c.moveToFirst() && !c.isNull(0)) c.getString(0) else null
    }

    fun bilgiYaz(ad: String, deger: String) =
        db.execSQL("INSERT OR REPLACE INTO bilgi(ad, deger) VALUES (?, ?)", arrayOf<Any?>(ad, deger))

    fun blobOku(ad: String): ByteArray? {
        val parcalar = ArrayList<ByteArray>()
        db.rawQuery("SELECT parca FROM blob WHERE ad = ? ORDER BY parca", arrayOf(ad)).use { c ->
            val numaralar = ArrayList<Int>()
            while (c.moveToNext()) numaralar += c.getInt(0)
            numaralar
        }.forEach { n ->
            db.rawQuery("SELECT veri FROM blob WHERE ad = ? AND parca = ?", arrayOf(ad, n.toString())).use { c ->
                if (c.moveToFirst()) parcalar += c.getBlob(0)
            }
        }
        if (parcalar.isEmpty()) return null
        val sonuc = ByteArray(parcalar.sumOf { it.size })
        var i = 0
        for (p in parcalar) { System.arraycopy(p, 0, sonuc, i, p.size); i += p.size }
        return sonuc
    }

    fun blobYaz(ad: String, veri: ByteArray) {
        val boy = 256 * 1024
        db.beginTransaction()
        try {
            db.execSQL("DELETE FROM blob WHERE ad = ?", arrayOf<Any?>(ad))
            var i = 0
            var n = 0
            while (i < veri.size || n == 0) {
                val son = minOf(veri.size, i + boy)
                db.execSQL("INSERT INTO blob(ad, parca, veri) VALUES (?,?,?)", arrayOf<Any?>(ad, n, veri.copyOfRange(i, son)))
                i = son
                n++
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    // ---------------- Fark etmediklerin puanları ----------------

    fun puanYaz(kimlik: String, puan: Bulgular.Puan) = db.execSQL(
        "INSERT OR REPLACE INTO bulgu_puan(kimlik, puan, zaman_ms) VALUES (?,?,?)",
        arrayOf<Any?>(kimlik, puan.name, System.currentTimeMillis()),
    )

    fun puanlar(): Map<String, Bulgular.Puan> = db.rawQuery("SELECT kimlik, puan FROM bulgu_puan", arrayOf<String>()).use { c ->
        val m = HashMap<String, Bulgular.Puan>()
        while (c.moveToNext()) runCatching { m[c.getString(0)] = Bulgular.Puan.valueOf(c.getString(1)) }
        m
    }

    // ---------------- galeri ----------------

    fun incelenmisFotolar(): Set<Long> = db.rawQuery("SELECT medya_id FROM foto", arrayOf<String>()).use { c ->
        val s = HashSet<Long>(); while (c.moveToNext()) s += c.getLong(0); s
    }

    fun fotoEkle(medyaId: Long, zamanMs: Long, konu: String) =
        db.execSQL("INSERT OR REPLACE INTO foto(medya_id, zaman_ms, konu) VALUES (?,?,?)", arrayOf<Any?>(medyaId, zamanMs, konu))

    /** Konu → fotoğraf sayısı. */
    fun fotoKonulari(): Map<String, Int> = db.rawQuery("SELECT konu, COUNT(*) FROM foto GROUP BY konu", arrayOf<String>()).use { c ->
        val m = LinkedHashMap<String, Int>(); while (c.moveToNext()) m[c.getString(0)] = c.getInt(1); m
    }

    // ---------------- ölçüm sayıları ----------------

    fun olcumEkle(zamanMs: Long, tur: AkisTuru, degerler: Map<String, Double>) {
        for ((ad, d) in degerler) {
            db.execSQL("INSERT INTO olcum(zaman_ms, tur, ad, deger) VALUES (?,?,?,?)", arrayOf<Any?>(zamanMs, tur.name, ad, d))
        }
    }

    /** Bir ölçümün geçmiş değerleri, eskiden yeniye. */
    fun olcumler(tur: AkisTuru, ad: String): List<Double> = db.rawQuery(
        "SELECT deger FROM olcum WHERE tur = ? AND ad = ? ORDER BY zaman_ms", arrayOf(tur.name, ad)
    ).use { c -> val l = ArrayList<Double>(); while (c.moveToNext()) l += c.getDouble(0); l }

    // ---------------- Kendini tahmin ----------------

    fun tahminEkle(zamanMs: Long, ozet: String, tuz: String, tahmin: String, gercek: String, modelDogru: Boolean, tabanDogru: Boolean) =
        db.execSQL(
            "INSERT INTO tahmin(zaman_ms, ozet, tuz, tahmin, gercek, model_dogru, taban_dogru) VALUES (?,?,?,?,?,?,?)",
            arrayOf<Any?>(zamanMs, ozet, tuz, tahmin, gercek, if (modelDogru) 1 else 0, if (tabanDogru) 1 else 0),
        )

    /** (tahmin sayısı, modelin doğruları, basit yöntemin doğruları) */
    fun tahminOzeti(): Triple<Int, Int, Int> = db.rawQuery(
        "SELECT COUNT(*), COALESCE(SUM(model_dogru), 0), COALESCE(SUM(taban_dogru), 0) FROM tahmin", arrayOf<String>()
    ).use { c -> if (c.moveToFirst()) Triple(c.getInt(0), c.getInt(1), c.getInt(2)) else Triple(0, 0, 0) }

    override fun close() = db.close()
}
