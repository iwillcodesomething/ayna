package ayna.cekirdek.birlesik

import ayna.cekirdek.duello.DuelloKaydi
import ayna.cekirdek.duello.Mod

/**
 * Telefonda modelin kaldığı yerden öğrenmeye devam etmesi (K-25). Uygulama her açıldığında:
 *  1. kayıtlı model (şifreli veritabanındaki blob) yüklenir,
 *  2. son öğrenilen andan sonraki olaylar sırayla önce tahmin edilir, sonra öğrenilir,
 *  3. aynı olaylarda basit yöntem de tahmin eder; ikisinin isabeti canlı sayaçlara eklenir,
 *  4. model geri yazılır.
 * İlk çalıştırmada geçmişin tamamı birkaç tur okunur (ilk eğitim) ve sayaçlara girmez. Sayaçlar ilk eğitimden
 * sonraki olaylardan gelir; her sayılan tahmin olay gerçekleşmeden önce yapılmıştır.
 */
class CanliOgrenme(private val ofsetDakika: Int = 180) {

    /** Canlı isabet sayaçları. Uygulamada basit yöntem saatli Markov, düelloda Bradley–Terry'dir (en güçlü taban çizgileri). */
    data class Sayac(
        val uygulamaN: Int = 0,
        val uygulamaModel: Double = 0.0,
        val uygulamaTaban: Double = 0.0,
        val duelloN: Int = 0,
        val duelloModel: Double = 0.0,
        val duelloTaban: Double = 0.0,
    ) {
        fun metin() = "$uygulamaN|$uygulamaModel|$uygulamaTaban|$duelloN|$duelloModel|$duelloTaban"

        companion object {
            fun oku(s: String?): Sayac {
                val p = s?.split("|") ?: return Sayac()
                if (p.size != 6) return Sayac()
                return runCatching { Sayac(p[0].toInt(), p[1].toDouble(), p[2].toDouble(), p[3].toInt(), p[4].toDouble(), p[5].toDouble()) }
                    .getOrDefault(Sayac())
            }
        }
    }

    /** [sonMsSayisi]: aynı milisaniyede birden çok olay olabilir; o andaki kaç olayın öğrenildiği. */
    class Sonuc(val model: AynaModeli, val taban: TabanCizgileri, val sayac: Sayac, val sonOgrenilenMs: Long, val sonMsSayisi: Int, val yeniOlay: Int)

    /**
     * @param olaylar bütün akış, zaman sırasıyla (eski ve yeni).
     * @param sonOgrenilenMs modelin en son öğrendiği olayın zamanı; blob yoksa önemsizdir.
     */
    fun guncelle(blob: ByteArray?, sayac: Sayac, olaylar: List<AkisOlayi>, sonOgrenilenMs: Long, sonMsSayisi: Int = Int.MAX_VALUE, ilkTurSayisi: Int = 3): Sonuc {
        val sirali = olaylar.sortedBy { it.zamanMs }
        val model = AynaModeli(AynaModeli.Ayar(ofsetDakika = ofsetDakika))
        val yukle = blob != null && runCatching { model.iceAktar(blob) }.isSuccess
        val kes = if (!yukle) 0 else {
            val once = sirali.count { it.zamanMs < sonOgrenilenMs }
            once + minOf(sonMsSayisi, sirali.count { it.zamanMs == sonOgrenilenMs })
        }
        val taban = TabanCizgileri(ofsetDakika)
        val eski = sirali.subList(0, kes)
        val yeni = sirali.subList(kes, sirali.size)
        for (o in eski) taban.ogren(o)

        var s = if (yukle) sayac else Sayac()
        for (o in yeni) {
            val tu = if (o.tur == AkisTuru.UYGULAMA) taban.uygulamaSirasi(o) else null
            val td = if (o.tur == AkisTuru.DUELLO) taban.duelloOlasiligi(o) else null
            val m = model.isle(o)
            if (yukle && tu != null && m.uygulamaSirasi != null) {
                s = s.copy(
                    uygulamaN = s.uygulamaN + 1,
                    uygulamaModel = s.uygulamaModel + if (m.uygulamaSirasi == 1) 1.0 else 0.0,
                    uygulamaTaban = s.uygulamaTaban + tu.getValue(TabanCizgileri.UygulamaYontemi.SAATLI_MARKOV).ilk1,
                )
            }
            if (yukle && td != null && m.duelloOlasiligi != null) {
                fun dogru(p: Double) = if (p > 0.5) 1.0 else if (p == 0.5) 0.5 else 0.0
                s = s.copy(
                    duelloN = s.duelloN + 1,
                    duelloModel = s.duelloModel + dogru(m.duelloOlasiligi),
                    duelloTaban = s.duelloTaban + dogru(td.getValue(TabanCizgileri.DuelloYontemi.BT)),
                )
            }
            taban.ogren(o)
        }
        model.bosalt()
        // İlk kez: geçmişi birkaç tur daha oku (eğitim). Sayaçlara girmez.
        if (!yukle && yeni.size >= 300) {
            repeat(ilkTurSayisi - 1) {
                model.durumuSifirla()
                for (o in yeni) model.isle(o)
                model.bosalt()
            }
        }
        val sonMs = sirali.lastOrNull()?.zamanMs ?: sonOgrenilenMs
        return Sonuc(model, taban, s, sonMs, sirali.count { it.zamanMs == sonMs }, yeni.size)
    }

    companion object {
        /** Düello kaydını akış olayına çevirir. Geçersiz (zaman aşımı, çok hızlı ya da çok yavaş) düellolar akışa girmez. */
        fun duellodan(k: DuelloKaydi): AkisOlayi? {
            if (!k.gecerli) return null
            return AkisOlayi(k.zaman.toEpochMilli(), AkisTuru.DUELLO, oge = k.secilenId, karsi = k.kaybedenId, hizli = k.mod == Mod.HIZLI)
        }
    }
}
