package ayna.cekirdek.birlesik

import ayna.cekirdek.duello.Alan
import ayna.cekirdek.duello.Beyan
import ayna.cekirdek.duello.DuelloAnalizi
import ayna.cekirdek.duello.OgeSeti
import ayna.cekirdek.koruma.Korumalar
import java.security.MessageDigest
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * "Fark etmediklerin": kişinin kendi davranışında olup kendisinin söylemediği, büyük olasılıkla fark etmediği
 * düzenler (K-27). Ayna'nın kuzey yıldızı ("bilinçaltını bile bilsin") burada ölçülebilir hale gelir:
 *
 *  - Söylenen ile yapılan arasındaki fark (beyan ↔ seçim).
 *  - Otomatik davranış: önceden yüksek güvenle tahmin edilebilen zincirler ve saat alışkanlıkları;
 *    acele seçimlerle düşünülmüş seçimler arasındaki fark (örtük tercih; güvenilirliği sınırlıdır, söylenir).
 *  - Fark edilmeyen kayma: haftalar içinde yavaşça değişen kullanım.
 *  - Gece kullanımı ile ertesi gün arasındaki bağ.
 *
 * Her bulgu bir davranış tarifidir; kanıtı (sayılar) ve güveni yanında gelir. Gizli duygu, kişilik, tanı,
 * sağlık, din, siyaset, yönelim hakkında hiçbir iddia kurulmaz; metinler Korumalar'dan geçer.
 * Kişi her bulguyu "bilmiyordum ama doğru / biliyordum / yanlış" diye puanlar. Uygulamanın asıl kalite ölçüsü
 * "bilmiyordum ama doğru" payıdır; puanlar hangi tür bulgunun öne çıkacağını da belirler.
 */
object Bulgular {

    enum class Tur(val ad: String) {
        OTOMATIK_ZINCIR("Otomatik zincir"),
        SAAT_ALISKANLIGI("Saat alışkanlığı"),
        SOYLENEN_YAPILAN("Söylediğin ve yaptığın"),
        ACELE_VE_KARAR("Acele ve karar"),
        KAYMA("Fark etmediğin değişim"),
        GECE_ERTESI_GUN("Gece ve ertesi gün"),
    }

    enum class Puan(val ad: String) { BILMIYORDUM_DOGRU("Bilmiyordum ama doğru"), BILIYORDUM("Biliyordum"), YANLIS("Yanlış") }

    data class Bulgu(
        /** Aynı bulgu yeniden hesaplanınca aynı kimliği alır; puanlar buna bağlanır. */
        val kimlik: String,
        val tur: Tur,
        val metin: String,
        val kanit: List<String>,
        /** 0–1; istatistiksel güvenin kabaca karşılığı. */
        val guven: Double,
        /** Çapraz doğrulama için ortak boyut adı (örnek "gece", "saat:<uygulama>"). Aynı boyuttaki bulgular birbirini destekler ya da çelişir. */
        val boyut: String = "",
        /** Yön: +1 artış/daha çok, −1 azalış/daha az, 0 yönsüz. */
        val yon: Int = 0,
        /** Hangi ham kaynaklardan beslendiği (K4 bağımsızlık): "kullanim", "duello", "beyan", "foto", "yazi", "ses". */
        val kaynak: Set<String> = emptySet(),
    ) {
        val guvenMetni get() = when {
            guven >= 0.9 -> "Güçlü kanıt"
            guven >= 0.7 -> "Orta kanıt"
            else -> "Zayıf kanıt"
        }
    }

    data class Girdi(
        val akis: List<AkisOlayi>,
        val beyanlar: Map<Alan, Beyan> = emptyMap(),
        val duelloSonuclari: List<DuelloAnalizi.Sonuc> = emptyList(),
        /** Uygulama paketinden okunur ada. */
        val uygulamaAdi: (String) -> String = { it },
        val ofsetDakika: Int = 180,
        /** Değerlendirmenin "şimdi"si. */
        val simdiMs: Long = akis.maxOfOrNull { it.zamanMs } ?: 0L,
    )

    /** Bütün kayıtlı modüllerin bulguları; korumalardan geçmeyen düşer (K-28, K-29). */
    fun hesapla(g: Girdi): List<Bulgu> =
        ayna.cekirdek.modul.Moduller.hepsi.flatMap { it.bulgular(g) }
            .filter { b -> Korumalar.gecerMi(b.metin) && b.kanit.all { Korumalar.gecerMi(it) } }

    /**
     * Puanlara göre sıralar: her türün "bilmiyordum ama doğru" oranı Beta(1+a, 1+b) ortalamasıyla tahmin edilir,
     * bulgunun güveniyle çarpılır. "Biliyordum" ya da "yanlış" denmiş bulgular bir daha gösterilmez.
     */
    fun sirala(bulgular: List<Bulgu>, puanlar: Map<String, Puan>): List<Bulgu> {
        val turPuani = Tur.entries.associateWith { t ->
            val bu = bulgular.filter { it.tur == t }.mapNotNull { puanlar[it.kimlik] }
            (1.0 + bu.count { it == Puan.BILMIYORDUM_DOGRU }) / (2.0 + bu.size)
        }
        return bulgular
            .filter { puanlar[it.kimlik] == null || puanlar[it.kimlik] == Puan.BILMIYORDUM_DOGRU }
            .sortedWith(compareBy<Bulgu> { puanlar[it.kimlik] != null }.thenByDescending { turPuani.getValue(it.tur) * it.guven })
    }

    /** Asıl kalite ölçüsü: puanlanan bulgular içinde "bilmiyordum ama doğru" payı. */
    fun kaliteOlcusu(puanlar: Collection<Puan>): Double? =
        if (puanlar.isEmpty()) null else puanlar.count { it == Puan.BILMIYORDUM_DOGRU }.toDouble() / puanlar.size

    // ---------------- yardımcılar ----------------

    internal fun kimlik(vararg parca: String): String {
        val md = MessageDigest.getInstance("SHA-256").digest(parca.joinToString("|").toByteArray())
        return md.take(8).joinToString("") { "%02x".format(it) }
    }

    /** Wilson alt sınırı (%95). */
    fun wilsonAlt(k: Int, n: Int, z: Double = 1.96): Double {
        if (n == 0) return 0.0
        val p = k.toDouble() / n
        val d = 1 + z * z / n
        val m = p + z * z / (2 * n)
        val r = z * sqrt(p * (1 - p) / n + z * z / (4.0 * n * n))
        return (m - r) / d
    }

    internal fun yerelDakika(ms: Long, ofset: Int) = Math.floorMod(ms / 60_000 + ofset, 1440L).toInt()
    internal fun yerelGun(ms: Long, ofset: Int) = Math.floorDiv(ms / 60_000 + ofset - 240, 1440L) // gün 04:00'te başlar
    internal fun yuzde(x: Double) = "%${Math.round(x * 100)}"
    private fun saatMetni(dk: Int) = "%02d:%02d".format((dk / 60) % 24, dk % 60)

    /** Oturumlara bölünmüş uygulama dizileri: kilit açma ile ekran kapanması arası. */
    private fun oturumlar(akis: List<AkisOlayi>): List<List<String>> {
        val sonuc = ArrayList<List<String>>()
        var cari = ArrayList<String>()
        for (o in akis) when (o.tur) {
            AkisTuru.KILIT_ACMA -> { if (cari.isNotEmpty()) sonuc += cari; cari = ArrayList() }
            AkisTuru.EKRAN_KAPANMA -> { if (cari.isNotEmpty()) sonuc += cari; cari = ArrayList() }
            AkisTuru.UYGULAMA -> if (cari.lastOrNull() != o.oge) cari += o.oge!!
            else -> {}
        }
        if (cari.isNotEmpty()) sonuc += cari
        return sonuc
    }

    // ---------------- 1. otomatik zincirler ----------------

    fun otomatikZincirler(g: Girdi, enCok: Int = 6): List<Bulgu> {
        val ad = g.uygulamaAdi
        // Bağlam: oturumdaki son iki adım ("kilit" başlangıcı dahil) → sonraki uygulama.
        val ikili = HashMap<Pair<String, String>, HashMap<String, Int>>()
        val tekli = HashMap<String, HashMap<String, Int>>()
        for (oturum in oturumlar(g.akis)) {
            val dizi = listOf(BASLANGIC) + oturum
            for (i in 1 until dizi.size) {
                tekli.getOrPut(dizi[i - 1]) { HashMap() }.merge(dizi[i], 1, Int::plus)
                if (i >= 2) ikili.getOrPut(dizi[i - 2] to dizi[i - 1]) { HashMap() }.merge(dizi[i], 1, Int::plus)
            }
        }
        val adaylar = ArrayList<Bulgu>()
        fun tetik(x: String) = if (x == BASLANGIC) "telefonun kilidini açınca" else "'${ad(x)}' açtıktan sonra"
        for ((b, sonraki) in tekli) {
            val n = sonraki.values.sum()
            val (j, k) = sonraki.maxBy { it.value }
            if (n < 20) continue
            val alt = wilsonAlt(k, n)
            if (alt < 0.55) continue
            adaylar += Bulgu(
                kimlik("zincir1", b, j), Tur.OTOMATIK_ZINCIR,
                "${tetik(b).replaceFirstChar { it.uppercase() }} neredeyse her seferinde '${ad(j)}' geliyor.",
                listOf("$n kezden $k tanesinde (${yuzde(k.toDouble() / n)}).", "Bunu önceden bilmek için yalnızca bir önceki adım yetiyor."),
                guven = (alt / 0.9).coerceAtMost(1.0),
                boyut = "zincir:$b>$j", yon = 1, kaynak = setOf("kullanim"),
            )
        }
        for ((b, sonraki) in ikili) {
            val n = sonraki.values.sum()
            val (j, k) = sonraki.maxBy { it.value }
            if (n < 15) continue
            val alt = wilsonAlt(k, n)
            // Yalnızca tek adımlık bağlamın açıklayamadığı zincirler: iki adımı bilmek belirgin fark yaratmalı.
            val tek = tekli[b.second]!!
            val tekOran = (tek[j] ?: 0).toDouble() / tek.values.sum()
            if (alt < 0.6 || k.toDouble() / n - tekOran < 0.2) continue
            val bas = if (b.first == BASLANGIC) "Kilidi açıp önce '${ad(b.second)}'" else "'${ad(b.first)}' → '${ad(b.second)}'"
            adaylar += Bulgu(
                kimlik("zincir2", b.first, b.second, j), Tur.OTOMATIK_ZINCIR,
                "$bas açtığında sıradaki uygulama çoğunlukla '${ad(j)}' oluyor.",
                listOf(
                    "Bu sırayı izleyen $n seferin $k tanesinde (${yuzde(k.toDouble() / n)}).",
                    "Yalnızca '${ad(b.second)}' açtığında bu oran ${yuzde(tekOran)}; yani zincirin başı belirleyici.",
                ),
                guven = (alt / 0.9).coerceAtMost(1.0),
                boyut = "zincir:${b.first}>${b.second}>$j", yon = 1, kaynak = setOf("kullanim"),
            )
        }
        return adaylar.sortedByDescending { it.guven }.take(enCok)
    }

    // ---------------- 2. saat alışkanlıkları ----------------

    fun saatAliskanliklari(g: Girdi, enCok: Int = 3): List<Bulgu> {
        val kullanim = g.akis.filter { it.tur == AkisTuru.UYGULAMA }
        val toplamSaat = IntArray(24)
        for (o in kullanim) toplamSaat[yerelDakika(o.zamanMs, g.ofsetDakika) / 60]++
        val toplam = kullanim.size
        if (toplam < 200) return emptyList()
        val sonuc = ArrayList<Bulgu>()
        for ((app, l) in kullanim.groupBy { it.oge!! }) {
            if (l.size < 40) continue
            val saat = IntArray(24)
            for (o in l) saat[yerelDakika(o.zamanMs, g.ofsetDakika) / 60]++
            var enIyi = 0; var enIyiK = 0
            for (s in 0 until 24) {
                val k = saat[s] + saat[(s + 1) % 24] + saat[(s + 2) % 24]
                if (k > enIyiK) { enIyiK = k; enIyi = s }
            }
            val pay = enIyiK.toDouble() / l.size
            val genelPay = (toplamSaat[enIyi] + toplamSaat[(enIyi + 1) % 24] + toplamSaat[(enIyi + 2) % 24]).toDouble() / toplam
            val alt = wilsonAlt(enIyiK, l.size)
            // Uygulamanın bu saatlerdeki payı, telefonun genel kullanımının bu saatlerdeki payının belirgin üstünde olmalı.
            if (pay < 0.3 || alt < 1.8 * genelPay) continue
            sonuc += Bulgu(
                kimlik("saat", app, enIyi.toString()), Tur.SAAT_ALISKANLIGI,
                "'${g.uygulamaAdi(app)}' çoğunlukla ${saatMetni(enIyi * 60)}–${saatMetni(((enIyi + 3) % 24) * 60)} arasında açılıyor (açılışlarının ${yuzde(pay)} kadarı).",
                listOf(
                    "${l.size} açılışın $enIyiK tanesi bu üç saatte.",
                    "Telefon kullanımının geneline bakınca bu üç saatin payı yalnızca ${yuzde(genelPay)}; yani bu uygulama bu saate bağlanmış.",
                ),
                guven = (alt / genelPay / 4).coerceIn(0.5, 1.0),
                boyut = "saat:$app", yon = 1, kaynak = setOf("kullanim"),
            )
        }
        return sonuc.sortedByDescending { it.guven }.take(enCok)
    }

    // ---------------- 3. söylenen ve yapılan ----------------

    fun soylenenYapilan(g: Girdi): List<Bulgu> {
        val sonuc = ArrayList<Bulgu>()
        val duellolar = g.akis.filter { it.tur == AkisTuru.DUELLO }
        for ((alan, beyan) in g.beyanlar) {
            val ogeler = OgeSeti.alanaGore.getValue(alan).map { it.id }.toSet()
            val bu = duellolar.filter { it.oge in ogeler && it.karsi in ogeler }
            if (bu.size < DuelloAnalizi.EN_AZ_DUELLO) continue
            val theta = ayna.cekirdek.duello.BradleyTerry.tahmin(ogeler.toList(), bu.map { it.oge!! to it.karsi!! })
            val yerler = DuelloAnalizi.beyanKarsilastir(beyan, theta)
            for ((i, p) in yerler.withIndex()) {
                val (id, yer) = p
                if (i <= 2 && yer > 12) {
                    val o = OgeSeti.kimlige.getValue(id)
                    sonuc += Bulgu(
                        kimlik("beyan", alan.name, id, (i + 1).toString()), Tur.SOYLENEN_YAPILAN,
                        "${alan.ad} konusunda '${o.emoji} ${o.metin}' için ${i + 1}. sıradaki favorim dedin; seçimlerinde $yer. sırada.",
                        listOf("${bu.size} seçimden çıkan sıralama.", "${ogeler.size} seçenek içinde $yer. sıra."),
                        guven = if (bu.size >= DuelloAnalizi.GUVENILIR_DUELLO) 0.9 else 0.7,
                        boyut = "beyan:${alan.name}:$id", yon = -1, kaynak = setOf("duello", "beyan"),
                    )
                }
            }
            val ilk = theta.entries.sortedByDescending { it.value }.take(3).map { it.key }
            for ((i, id) in ilk.withIndex()) if (id !in beyan.sirali) {
                val o = OgeSeti.kimlige.getValue(id)
                sonuc += Bulgu(
                    kimlik("beyan-eksik", alan.name, id), Tur.SOYLENEN_YAPILAN,
                    "${alan.ad} konusunda seçimlerinde ${i + 1}. sırada '${o.emoji} ${o.metin}' var, ama söylediğin ilk 5'te yok.",
                    listOf("${bu.size} seçimden çıkan sıralama."),
                    guven = if (bu.size >= DuelloAnalizi.GUVENILIR_DUELLO) 0.85 else 0.65,
                    boyut = "beyan:${alan.name}:$id", yon = 1, kaynak = setOf("duello", "beyan"),
                )
            }
        }
        return sonuc
    }

    // ---------------- 4. acele ve karar ----------------

    fun aceleVeKarar(g: Girdi): List<Bulgu> = g.duelloSonuclari.flatMap { s ->
        s.ogeFarklari.filter { it.farkli }.sortedByDescending { abs(it.fark) }.take(2).map { f ->
            val o = OgeSeti.kimlige.getValue(f.ogeId)
            val yon = if (f.fark > 0) "acele ettiğinde daha çok, düşündüğünde daha az" else "düşündüğünde daha çok, acele ettiğinde daha az"
            Bulgu(
                kimlik("acele", f.ogeId, if (f.fark > 0) "+" else "-"), Tur.ACELE_VE_KARAR,
                "'${o.emoji} ${o.metin}' seçeneğini $yon seçiyorsun.",
                listOf(
                    "${s.alan.ad} konusunda ${s.gecerliDuello} seçimden.",
                    "Fark turlar boyunca tekrar ediyor (karıştırma sınaması p = ${"%.3f".format(f.p)}).",
                    "Acele seçimler tek tek tutarsız olabilir; bu bulgu tek bir seçime değil, düzene dayanıyor.",
                ),
                guven = (1 - f.p).coerceIn(0.0, 1.0),
                boyut = "acele:${f.ogeId}", yon = if (f.fark > 0) 1 else -1, kaynak = setOf("duello"),
            )
        }
    }

    // ---------------- 5. kayma ----------------

    fun kayma(g: Girdi, pencereGun: Int = 14): List<Bulgu> {
        val gun = 86_400_000L
        val son = g.akis.filter { it.tur == AkisTuru.UYGULAMA && it.zamanMs > g.simdiMs - pencereGun * gun }
        val once = g.akis.filter { it.tur == AkisTuru.UYGULAMA && it.zamanMs in (g.simdiMs - 2 * pencereGun * gun)..(g.simdiMs - pencereGun * gun) }
        if (son.size < 200 || once.size < 200) return emptyList()
        val sonS = son.groupingBy { it.oge!! }.eachCount()
        val onceS = once.groupingBy { it.oge!! }.eachCount()
        val adaylar = ArrayList<Triple<String, Double, Double>>() // uygulama, z, p
        for (app in (sonS.keys + onceS.keys)) {
            val a = sonS[app] ?: 0; val b = onceS[app] ?: 0
            if (a + b < 30) continue
            val p1 = a.toDouble() / son.size; val p0 = b.toDouble() / once.size
            val p = (a + b).toDouble() / (son.size + once.size)
            val se = sqrt(p * (1 - p) * (1.0 / son.size + 1.0 / once.size))
            if (se == 0.0) continue
            val z = (p1 - p0) / se
            adaylar += Triple(app, z, iki_yonlu_p(z))
        }
        // Benjamini–Hochberg %5.
        val sirali = adaylar.sortedBy { it.third }
        val m = sirali.size
        var esik = -1
        for (i in sirali.indices) if (sirali[i].third <= 0.05 * (i + 1) / m) esik = i
        return sirali.take(esik + 1).mapNotNull { (app, z, pDeg) ->
            val p1 = (sonS[app] ?: 0).toDouble() / son.size
            val p0 = (onceS[app] ?: 0).toDouble() / once.size
            if (abs(p1 - p0) < 0.03) return@mapNotNull null
            val yon = if (z > 0) "arttı" else "azaldı"
            Bulgu(
                kimlik("kayma", app, if (z > 0) "+" else "-", (g.simdiMs / (7 * gun)).toString()), Tur.KAYMA,
                "Son $pencereGun günde '${g.uygulamaAdi(app)}' kullanımın $yon (tüm açılışlar içindeki payı: önce ${yuzde(p0)}, şimdi ${yuzde(p1)}).",
                listOf(
                    "Önceki $pencereGun gün: ${once.size} açılışın ${onceS[app] ?: 0} tanesi; son $pencereGun gün: ${son.size} açılışın ${sonS[app] ?: 0} tanesi.",
                    "Değişim yavaş olduğu için gün gün fark edilmesi zor; iki dönemi yan yana koyunca görünüyor.",
                ),
                guven = (1 - pDeg * m).coerceIn(0.5, 0.99),
                boyut = "kayma:$app", yon = if (z > 0) 1 else -1, kaynak = setOf("kullanim"),
            )
        }.take(3)
    }

    @Suppress("FunctionName")
    internal fun iki_yonlu_p(z: Double): Double {
        // Normal dağılım kuyruğu (Abramowitz–Stegun 7.1.26).
        val x = abs(z) / sqrt(2.0)
        val t = 1 / (1 + 0.3275911 * x)
        val erf = 1 - (((((1.061405429 * t - 1.453152027) * t) + 1.421413741) * t - 0.284496736) * t + 0.254829592) * t * Math.exp(-x * x)
        return (1 - erf).coerceIn(0.0, 1.0)
    }

    // ---------------- 6. gece ve ertesi gün ----------------

    fun geceErtesiGun(g: Girdi, tohum: Int = 7): List<Bulgu> {
        val o = g.ofsetDakika
        // Yerel gün 04:00'te başlar. Bir gecenin "geç" sayılması: 01:00–04:00 arasında en az bir kilit açma.
        val gunler = g.akis.groupBy { yerelGun(it.zamanMs, o) }
        val kayitlar = ArrayList<Triple<Boolean, Double, Boolean>>() // (önceki gece geç mi, bugün ilk kilit açma dakikası, hafta sonu mu)
        val gunListesi = gunler.keys.sorted()
        for (d in gunListesi) {
            val onceki = gunler[d - 1] ?: continue
            val bugun = gunler[d] ?: continue
            val gec = onceki.any { it.tur == AkisTuru.KILIT_ACMA && yerelDakika(it.zamanMs, o) in 60 until 240 }
            val ilk = bugun.filter { it.tur == AkisTuru.KILIT_ACMA && yerelDakika(it.zamanMs, o) >= 240 }
                .minOfOrNull { it.zamanMs } ?: continue
            kayitlar += Triple(gec, yerelDakika(ilk, o).toDouble(), Math.floorMod(d + 3, 7L) >= 5)
        }
        if (kayitlar.size < 10) return emptyList()
        val gec = kayitlar.filter { it.first }.map { it.second }
        val normal = kayitlar.filter { !it.first }.map { it.second }
        if (gec.size < 5 || normal.size < 5) return emptyList()
        // Hafta içi / hafta sonu farkı gürültüyü büyütür: her gün kendi gün türünün ortancasından sapma olarak alınır.
        val artik = kayitlar.map { it.second - ortanca(kayitlar.filter { k -> k.third == it.third }.map { k -> k.second }) }
        val gecIndeks = kayitlar.indices.filter { kayitlar[it].first }
        val fark = gecIndeks.map { artik[it] }.average() - kayitlar.indices.filter { !kayitlar[it].first }.map { artik[it] }.average()
        // Karıştırma sınaması (gün türü içinde karıştırılır).
        val r = Random(tohum)
        var uc = 0
        val N = 1999
        val turler = kayitlar.map { it.third }.distinct()
        repeat(N) {
            val etiket = BooleanArray(kayitlar.size)
            for (t in turler) {
                val ind = kayitlar.indices.filter { kayitlar[it].third == t }
                val sayi = ind.count { kayitlar[it].first }
                ind.shuffled(r).take(sayi).forEach { etiket[it] = true }
            }
            val a = artik.filterIndexed { i, _ -> etiket[i] }.average() - artik.filterIndexed { i, _ -> !etiket[i] }.average()
            if (abs(a) >= abs(fark)) uc++
        }
        val p = (uc + 1.0) / (N + 1)
        if (p > 0.05 || abs(fark) < 15) return emptyList()
        val yon = if (fark > 0) "daha geç" else "daha erken"
        return listOf(
            Bulgu(
                kimlik("gece", if (fark > 0) "+" else "-"), Tur.GECE_ERTESI_GUN,
                "Gece 01:00'den sonra telefonu kullandığın günlerin ertesinde telefonu ilk açışın ortalama ${abs(fark).toInt()} dakika $yon.",
                listOf(
                    "${gec.size} geç geceye karşı ${normal.size} normal gece.",
                    "Ertesi sabah ilk açılış ortalaması: geç gecelerden sonra ${saatMetni(gec.average().toInt())}, diğer günlerde ${saatMetni(normal.average().toInt())}.",
                    "Hafta içi ve hafta sonu ayrı ayrı karşılaştırıldı.",
                    "Rastlantı olma olasılığı %${"%.1f".format(p * 100)} (karıştırma sınaması).",
                ),
                guven = (1 - p).coerceIn(0.0, 1.0),
                boyut = "gece", yon = if (fark > 0) 1 else -1, kaynak = setOf("kullanim"),
            ),
        )
    }

    /** Geç geceler: yerel gün → önceki gece 01:00–04:00 arasında kilit açıldı mı (yalnızca kilit açma verisi olan günler). */
    fun gecGeceler(g: Girdi): Map<Long, Boolean> {
        val o = g.ofsetDakika
        val gunler = g.akis.groupBy { yerelGun(it.zamanMs, o) }
        if (gunler.values.none { l -> l.any { it.tur == AkisTuru.KILIT_ACMA } }) return emptyMap()
        return gunler.keys.filter { gunler.containsKey(it - 1) }.associateWith { d ->
            gunler.getValue(d - 1).any { it.tur == AkisTuru.KILIT_ACMA && yerelDakika(it.zamanMs, o) in 60 until 240 }
        }
    }

    /**
     * Günlük bir ölçümün (ses enerjisi, yazma temposu) geç gecelerin ertesinde farklı olup olmadığı.
     * Ölçüm, olayın [AkisOlayi.sayi]'sındaki kişisel sağlam z değeridir. Yön: +1 = ertesi gün daha düşük.
     * Boyut "gece": telefon ritminin aynı boyuttaki bulgusuyla bağımsız kaynak olarak birbirini destekler (K-31).
     */
    fun olcumVeGece(g: Girdi, tur: AkisTuru, kaynak: String, olcumAdi: String, tohum: Int = 11): List<Bulgu> {
        val gece = gecGeceler(g)
        val olcumler = g.akis.filter { it.tur == tur && it.sayi != null }
            .groupBy { yerelGun(it.zamanMs, g.ofsetDakika) }
            .mapValues { (_, l) -> l.map { it.sayi!! }.average() }
            .filterKeys { it in gece }
        val gec = olcumler.filter { gece.getValue(it.key) }.values.toList()
        val normal = olcumler.filter { !gece.getValue(it.key) }.values.toList()
        if (gec.size < 5 || normal.size < 5) return emptyList()
        val fark = gec.average() - normal.average()
        val r = Random(tohum)
        val tum = gec + normal
        var uc = 0
        val N = 1999
        repeat(N) {
            val k = tum.shuffled(r)
            if (abs(k.take(gec.size).average() - k.drop(gec.size).average()) >= abs(fark)) uc++
        }
        val p = (uc + 1.0) / (N + 1)
        if (p > 0.05 || abs(fark) < 0.3) return emptyList()
        val yon = if (fark < 0) 1 else -1
        return listOf(
            Bulgu(
                kimlik("olcum-gece", tur.name, yon.toString()), Tur.GECE_ERTESI_GUN,
                "Gece 01:00'den sonra telefonu kullandığın günlerin ertesinde $olcumAdi her zamankinden ${if (fark < 0) "düşük" else "yüksek"}.",
                listOf(
                    "${gec.size} geç gecenin ertesi ile ${normal.size} diğer gün karşılaştırıldı.",
                    "Fark, kendi ortalamana göre ${"%.1f".format(abs(fark))} birim (kişisel ölçek: senin olağan oynaman 1 birim).",
                    "Rastlantı olma olasılığı %${"%.1f".format(p * 100)} (karıştırma sınaması).",
                ),
                guven = (1 - p).coerceIn(0.0, 1.0),
                boyut = "gece", yon = yon, kaynak = setOf(kaynak),
            ),
        )
    }

    /**
     * Bir modülün konu olaylarında (yazı konuları, fotoğraf konuları) son dönem ile önceki dönem arasındaki fark.
     * Aynı dakikadaki olaylar tek birim sayılır (bir yazı, art arda çekilmiş fotoğraflar). İki oran z sınaması,
     * Benjamini–Hochberg %5, en az 15 puan fark; her dönemde en az [enAz] birim.
     */
    fun konuKaymasi(
        g: Girdi, tur: AkisTuru, kaynak: String, pencereGun: Int, enAz: Int,
        metin: (konu: String, artis: Boolean, p0: String, p1: String) -> String,
        birim: String, not: String,
    ): List<Bulgu> {
        val gun = 86_400_000L
        val birimler = g.akis.filter { it.tur == tur && it.oge != null }
            .groupBy { it.zamanMs / 60_000 }.values.map { l -> l.first().zamanMs to l.mapNotNull { it.oge }.toSet() }
        val son = birimler.filter { it.first > g.simdiMs - pencereGun * gun }
        val once = birimler.filter { it.first in (g.simdiMs - 2 * pencereGun * gun)..(g.simdiMs - pencereGun * gun) }
        if (son.size < enAz || once.size < enAz) return emptyList()
        val adaylar = ArrayList<Triple<String, Double, Double>>()
        for (k in (son.flatMap { it.second } + once.flatMap { it.second }).toSet()) {
            val a = son.count { k in it.second }; val b = once.count { k in it.second }
            val p = (a + b).toDouble() / (son.size + once.size)
            val se = sqrt(p * (1 - p) * (1.0 / son.size + 1.0 / once.size))
            if (se == 0.0) continue
            val z = (a.toDouble() / son.size - b.toDouble() / once.size) / se
            adaylar += Triple(k, z, iki_yonlu_p(z))
        }
        val sirali = adaylar.sortedBy { it.third }
        var esik = -1
        for (i in sirali.indices) if (sirali[i].third <= 0.05 * (i + 1) / sirali.size) esik = i
        return sirali.take(esik + 1).mapNotNull { (k, z, p) ->
            val a = son.count { k in it.second }; val b = once.count { k in it.second }
            val p1 = a.toDouble() / son.size
            val p0 = b.toDouble() / once.size
            if (abs(p1 - p0) < 0.15) return@mapNotNull null
            Bulgu(
                kimlik("konu-kayma", tur.name, k, if (z > 0) "+" else "-", (g.simdiMs / (7 * gun)).toString()), Tur.KAYMA,
                metin(k, z > 0, yuzde(p0), yuzde(p1)),
                listOf("Önceki $pencereGun gün: ${once.size} $birim içinde $b; son $pencereGun gün: ${son.size} $birim içinde $a.", not),
                guven = (1 - p * sirali.size).coerceIn(0.5, 0.99),
                boyut = "konu:$kaynak:$k", yon = if (z > 0) 1 else -1, kaynak = setOf(kaynak),
            )
        }.take(3)
    }

    internal fun ortanca(x: List<Double>): Double { val s = x.sorted(); return if (s.size % 2 == 1) s[s.size / 2] else (s[s.size / 2 - 1] + s[s.size / 2]) / 2 }

    private const val BASLANGIC = "<kilit>"
}

/**
 * Kendini tahmin oyununun kilidi (M3): tahmin, seçimden önce SHA-256 özetiyle kilitlenir. Seçimden sonra tahmin
 * ve tuz açılır; kişi özeti kendisi doğrulayabilir. Uygulama sonradan "zaten bilmiştim" diyemez.
 */
object TahminKilidi {
    fun ozet(tahmin: String, tuz: String): String =
        MessageDigest.getInstance("SHA-256").digest("$tuz:$tahmin".toByteArray()).joinToString("") { "%02x".format(it) }

    fun dogrula(tahmin: String, tuz: String, ozet: String) = ozet(tahmin, tuz) == ozet
}
