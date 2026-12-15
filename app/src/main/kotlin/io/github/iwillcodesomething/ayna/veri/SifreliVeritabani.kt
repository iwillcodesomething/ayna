package io.github.iwillcodesomething.ayna.veri

import android.content.Context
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
import java.io.Closeable
import java.time.Instant

/** Olayların tutulduğu SQLCipher ile şifreli SQLite veritabanı. */
class SifreliVeritabani private constructor(private val db: SQLiteDatabase) : Closeable {

    companion object {
        const val DOSYA = "ayna.db"

        @Volatile private var kutuphaneYuklendi = false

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
            db.execSQL("INSERT OR REPLACE INTO bilgi(ad, deger) VALUES ('sema_surumu', ?)", arrayOf<Any?>(OLAY_SEMA_SURUMU.toString()))
            return SifreliVeritabani(db)
        }

        /** Veritabanını, parolayı ve anahtarı siler. Kurtarılamaz. */
        fun hepsiniSil(ctx: Context) {
            ctx.deleteDatabase(DOSYA)
            AnahtarKasasi.yokEt(ctx)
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

    override fun close() = db.close()
}
