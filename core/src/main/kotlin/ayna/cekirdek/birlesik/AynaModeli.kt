package ayna.cekirdek.birlesik

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Ayna'nın birleşik kullanıcı modeli (K-25). Bütün modüllerin olaylarını tek bir dizi olarak okur.
 *
 * Yapı (hepsi bizim kodumuz, saf Kotlin, telefonda eğitilir):
 *  - Ortak öğe gömmesi E: uygulamalar, düello seçenekleri, fotoğraf konuları, yazı temaları aynı uzayda.
 *  - Dizi kodlayıcı: GRU (Cho ve ark. 2014). Oturum tabanlı öneri için GRU4Rec (Hidasi ve ark. 2016),
 *    YouTube ve TikTok'un dizi modellerindeki "geçmiş olaylardan durum" fikri. Durum h = kullanıcının o anki temsili.
 *  - İki kule: kullanıcı kulesi u = tanh(W·[h; bağlam]), öğe kulesi = E. Puan = u·E[öğe] + yanlılık
 *    (Covington ve ark. 2016; Yi ve ark. 2019). Girdi ve çıktı gömmesi ortaktır (ağırlık bağlama).
 *  - Çok görev: sonraki uygulama (softmax), sonraki düello seçimi (Bradley–Terry'nin bağlama bağlı hali),
 *    sonraki olaya kadar geçen süre ve sonraki ses enerjisi (regresyon). Görevler gövdeyi paylaşır (Caruana 1997).
 *  - Çevrimiçi öğrenme: her yeni pencere geldiğinde tek adım güncelleme (Monolith, Liu ve ark. 2022).
 */
class AynaModeli(
    val ayar: Ayar = Ayar(),
    tohum: Int = 1,
) {
    data class Ayar(
        val gomme: Int = 24,
        val gizli: Int = 48,
        val kapasite: Int = 2048,
        val pencere: Int = 32,
        val ogrenmeHizi: Double = 0.005,
        val kirpma: Double = 5.0,
        /** Yerel saat için UTC'ye eklenecek dakika (Türkiye: 180). */
        val ofsetDakika: Int = 180,
        val agirlikUygulama: Double = 1.0,
        val agirlikDuello: Double = 1.0,
        val agirlikSure: Double = 0.2,
        val agirlikEnerji: Double = 0.5,
        /** Düello başlığında bağlam (kullanıcı durumu) terimi açık mı. */
        val duelloBaglam: Boolean = true,
        /** Bağlam teriminin boyutu: küçük tutulur ki az veriyle ezber yapmasın. */
        val duelloK: Int = 4,
        /** Bağlam terimine ayrık ağırlık çürümesi (AdamW; Loshchilov ve Hutter 2019). */
        val duelloCurume: Double = 1.0,
        /** Düello bağlam kısmının öğrenme hızı çarpanı (az veriyle de öğrenebilsin diye). */
        val duelloHizCarpani: Double = 1.0,
        /** Düello bağlamı yalnızca "bugün" özeti ve sonraki olayın bağlamından mı alınsın (az veride daha az ezber). */
        val duelloDarBaglam: Boolean = true,
        /** Geniş kısım (Bradley–Terry) kaç yeni düelloda bir yeniden uydurulur. */
        val btYenileme: Int = 40,
    )

    val sozluk = Sozluk(ayar.kapasite)
    private val D = ayar.gomme
    private val H = ayar.gizli
    private val TURLER = AkisTuru.entries.size
    private val F = 7 // zaman ve sayı özellikleri
    private val X = D + F
    private val Q = 3 // sonraki olayın bilinen bağlamı: hızlı mı, saat sin/cos
    /** Başlıkların girdisi: kısa bellek (GRU durumu) + iki uzun özet + sonraki olayın bağlamı. */
    private val S = H + 2 * X + Q

    private val rnd = Random(tohum)

    inner class P(val satir: Int, val sutun: Int, olcek: Double, val seyrek: Boolean = false, val hizCarpani: Double = 1.0) {
        val w = DoubleArray(satir * sutun) { if (olcek == 0.0) 0.0 else (rnd.nextDouble() * 2 - 1) * olcek }
        val g = DoubleArray(satir * sutun)
        val m = DoubleArray(satir * sutun)
        val v = DoubleArray(satir * sutun)
        val dokunulan = HashSet<Int>()
    }

    private fun glorot(a: Int, b: Int) = sqrt(6.0 / (a + b))

    private val E = P(ayar.kapasite, D, 0.1, seyrek = true)
    private val T = P(TURLER, D, 0.1)
    private val Wz = P(H, X, glorot(H, X)); private val Uz = P(H, H, glorot(H, H)); private val bz = P(H, 1, 0.0)
    private val Wr = P(H, X, glorot(H, X)); private val Ur = P(H, H, glorot(H, H)); private val br = P(H, 1, 0.0)
    private val Wn = P(H, X, glorot(H, X)); private val Un = P(H, H, glorot(H, H)); private val bn = P(H, 1, 0.0)
    private val Wa = P(D, S, glorot(D, S)); private val ba = P(D, 1, 0.0); private val ca = P(ayar.kapasite, 1, 0.0, seyrek = true)
    private val K = ayar.duelloK
    private val Wd = P(K, S, glorot(K, S) * 0.3, hizCarpani = ayar.duelloHizCarpani)
    /** Öğe başına bağlama duyarlılık (K boyut). Sıfırdan başlar: model önce tam olarak Bradley–Terry'dir. */
    private val Vd = P(ayar.kapasite, K, 0.0, seyrek = true, hizCarpani = ayar.duelloHizCarpani)
    private val wg = P(1, H, 0.0); private val bg = P(1, 1, 0.0)
    private val we = P(1, S, 0.0); private val be = P(1, 1, 0.0)
    private val hepsi = listOf(E, T, Wz, Uz, bz, Wr, Ur, br, Wn, Un, bn, Wa, ba, ca, Wd, Vd, wg, bg, we, be)

    private var adim = 0

    /**
     * Geniş ve derin yapı (Cheng ve ark. 2016): düello olasılığının "geniş" kısmı, o ana kadarki bütün
     * seçimlere tam olabilirlikle uydurulmuş Bradley–Terry gücüdür (token satırı → θ). "Derin" kısım
     * bunun üstüne kullanıcının o anki durumuna bağlı düzeltmeyi öğrenir. Derin kısım bir şey bulamazsa
     * model Bradley–Terry'ye eşit kalır; bulursa onu geçer.
     */
    private var btTheta: Map<Int, Double> = emptyMap()
    private val duelloGecmisi = ArrayList<IntArray>() // kazanan, kaybeden
    private var sonBt = 0

    private fun btYenile() {
        if (duelloGecmisi.isEmpty()) return
        val ogeler = duelloGecmisi.flatMap { listOf(it[0], it[1]) }.distinct().map { it.toString() }
        val t = ayna.cekirdek.duello.BradleyTerry.tahmin(
            ogeler, duelloGecmisi.map { it[0].toString() to it[1].toString() }, enCokTur = 300, tolerans = 1e-6,
        )
        btTheta = t.mapKeys { it.key.toInt() }
        sonBt = duelloGecmisi.size
    }

    /** Modelin akıştaki yeri: son işlenen olayın zamanı ve gizli durum. */
    var h = DoubleArray(H); private set
    var sonZamanMs: Long? = null; private set

    /**
     * Modaliteye ayrılmış uzun bellek (gradyan geçmez):
     *  L1: düello dışındaki olayların üstel ortalaması (yarı ömür ~14 olay). Bir düello turu bunu silmez.
     *  L2: "bugün": yerel 04:00'ten beri düello dışındaki olayların ortalaması (günün nasıl geçtiği).
     * GRU'nun kısa penceresinin göremediği gün düzeyindeki durumu başlıklara taşır (uzun dizi kullanıcı
     * ilgisi fikri: Pi ve ark. 2019 MIMN, 2020 SIM; modaliteye ayrı bellek yuvaları).
     */
    private var L1 = DoubleArray(X)
    private var L2 = DoubleArray(X)
    private var bugunSayi = 0
    private var bugunGun = Long.MIN_VALUE
    private val lambda1 = 0.95

    private fun yerelGun(zamanMs: Long) = Math.floorDiv(zamanMs / 60_000 + ayar.ofsetDakika - 240, 1440L)

    // ---------- yardımcılar ----------
    private fun sig(x: Double) = 1.0 / (1.0 + exp(-x))

    private fun saatAcisi(zamanMs: Long): Double {
        val dakika = Math.floorMod(zamanMs / 60_000 + ayar.ofsetDakika, 1440L)
        return 2 * PI * dakika / 1440.0
    }

    private fun gunAcisi(zamanMs: Long): Double {
        val gun = Math.floorMod(Math.floorDiv(zamanMs / 60_000 + ayar.ofsetDakika, 1440L) + 3, 7L) // 0 = pazartesi
        return 2 * PI * gun / 7.0
    }

    private fun bosluk(onceki: Long?, simdi: Long): Double =
        if (onceki == null) 0.0 else ln(1.0 + max(0L, simdi - onceki) / 1000.0)

    /** Sonraki olayın, olmadan önce bilinen bağlamı. */
    private fun baglam(hizli: Boolean, zamanMs: Long): DoubleArray {
        val a = saatAcisi(zamanMs)
        return doubleArrayOf(if (hizli) 1.0 else 0.0, sin(a), cos(a))
    }

    // ---------- tek adım ----------
    private inner class Adim(
        val o: AkisOlayi,
        val tok: Int?,
        val karsiTok: Int?,
        val x: DoubleArray,
        val hOnce: DoubleArray,
        val z: DoubleArray,
        val r: DoubleArray,
        val n: DoubleArray,
        val hSonra: DoubleArray,
    ) {
        // Bu adımdan önceki durumla bu olayı tahmin etme kayıpları (geri yayılım için önbellek).
        var tahmin: Tahmin? = null
    }

    /** Bir olayı önceden tahmin etmenin önbelleği. */
    private class Tahmin(
        val s: DoubleArray,
        val uygulama: UygulamaOnbellek?,
        val duello: DuelloOnbellek?,
        val sure: Double?,
        val sureHedef: Double?,
        val enerji: Double?,
        val enerjiHedef: Double?,
    )

    private class UygulamaOnbellek(val u: DoubleArray, val adaylar: IntArray, val p: DoubleArray, val hedef: Int)
    private class DuelloOnbellek(val u: DoubleArray, val sMerkez: DoubleArray, val a: Int, val b: Int, val hizli: Boolean, val olasilik: Double)

    private fun girdi(o: AkisOlayi, tok: Int?, karsiTok: Int?, oncekiMs: Long?): DoubleArray {
        val x = DoubleArray(X)
        val t = o.tur.ordinal
        for (k in 0 until D) {
            var d = T.w[t * D + k]
            if (tok != null) d += E.w[tok * D + k]
            if (karsiTok != null) d -= E.w[karsiTok * D + k]
            x[k] = d
        }
        val a = saatAcisi(o.zamanMs); val g = gunAcisi(o.zamanMs)
        x[D] = sin(a); x[D + 1] = cos(a); x[D + 2] = sin(g); x[D + 3] = cos(g)
        x[D + 4] = bosluk(oncekiMs, o.zamanMs) / 10.0
        x[D + 5] = if (o.hizli) 1.0 else 0.0
        x[D + 6] = when (o.tur) {
            AkisTuru.DUELLO -> (o.sayi ?: 1500.0).let { ln(max(it, 100.0) / 1000.0) }
            AkisTuru.SES, AkisTuru.YAZI -> (o.sayi ?: 0.0).coerceIn(-5.0, 5.0) / 3.0
            else -> 0.0
        }
        return x
    }

    private fun matVec(p: P, v: DoubleArray, sonuc: DoubleArray, ekle: Boolean = false) {
        for (i in 0 until p.satir) {
            var s = if (ekle) sonuc[i] else 0.0
            val o = i * p.sutun
            for (j in 0 until p.sutun) s += p.w[o + j] * v[j]
            sonuc[i] = s
        }
    }

    private fun ileri(o: AkisOlayi, egit: Boolean): Adim {
        val tok = o.anahtar()?.let { if (egit) sozluk.al(it) else sozluk.bul(it) ?: sozluk.bul(it.substring(0, 2) + "<nadir>") }
        val karsiTok = o.karsiAnahtar()?.let { if (egit) sozluk.al(it) else sozluk.bul(it) ?: sozluk.bul(it.substring(0, 2) + "<nadir>") }
        val x = girdi(o, tok, karsiTok, sonZamanMs)
        val hp = h
        val z = DoubleArray(H); val r = DoubleArray(H); val n = DoubleArray(H)
        matVec(Wz, x, z); matVec(Uz, hp, z, true)
        matVec(Wr, x, r); matVec(Ur, hp, r, true)
        for (i in 0 until H) { z[i] = sig(z[i] + bz.w[i]); r[i] = sig(r[i] + br.w[i]) }
        val rh = DoubleArray(H) { r[it] * hp[it] }
        matVec(Wn, x, n); matVec(Un, rh, n, true)
        for (i in 0 until H) n[i] = tanh(n[i] + bn.w[i])
        val hs = DoubleArray(H) { (1 - z[it]) * n[it] + z[it] * hp[it] }
        val adim = Adim(o, tok, karsiTok, x, hp, z, r, n, hs)
        h = hs
        if (o.tur != AkisTuru.DUELLO) {
            val gunNo = yerelGun(o.zamanMs)
            if (gunNo != bugunGun) { bugunGun = gunNo; bugunSayi = 0; L2 = DoubleArray(X) }
            bugunSayi++
            for (i in 0 until X) {
                L1[i] = lambda1 * L1[i] + (1 - lambda1) * x[i]
                L2[i] += (x[i] - L2[i]) / bugunSayi
            }
        }
        sonZamanMs = o.zamanMs
        return adim
    }

    private fun sVektoru(hizli: Boolean, zamanMs: Long): DoubleArray {
        val q = baglam(hizli, zamanMs)
        return DoubleArray(S) {
            when {
                it < H -> h[it]
                it < H + X -> L1[it - H]
                it < H + 2 * X -> L2[it - H - X]
                else -> q[it - H - 2 * X]
            }
        }
    }

    private fun kule(W: P, b: P, s: DoubleArray): DoubleArray {
        val u = DoubleArray(D)
        matVec(W, s, u)
        for (k in 0 until D) u[k] = tanh(u[k] + b.w[k])
        return u
    }

    /**
     * Düello bağlam vektörü: u = W·(s − s̄). s̄, düello anlarındaki girdinin uzun dönem ortalamasıdır
     * (gradyan geçmez). Doğrusal ve ortalanmış olduğu için derin kısım bir öğeyi her bağlamda sevdirip
     * Bradley–Terry'yi ikinci kez sayamaz; yalnızca "bu durumda her zamankinden farklı" olanı öğrenir.
     * Öğe vektörü V ile çarpımı, bağlamlı Bradley–Terry'nin çarpanlara ayrılmış hali (faktorizasyon makinesi
     * fikri; Rendle 2010).
     */
    private fun duelloKulesi(s: DoubleArray): DoubleArray {
        val u = DoubleArray(K)
        matVec(Wd, merkez(s), u)
        return u
    }

    private var sOrt = DoubleArray(S)

    /** Ortalanmış bağlam; dar bağlamda GRU durumu ve kısa bellek sıfırlanır. */
    private fun merkez(s: DoubleArray) = DoubleArray(S) {
        if (ayar.duelloDarBaglam && it < H + X) 0.0 else s[it] - sOrt[it]
    }
    private var uSayi = 0

    private fun nokta(u: DoubleArray, tok: Int): Double {
        var s = 0.0
        for (k in 0 until D) s += u[k] * E.w[tok * D + k]
        return s
    }

    private fun uygulamaAdaylari(): IntArray = sozluk.onekli("U:").toIntArray()

    private fun uygulamaPuanlari(u: DoubleArray, adaylar: IntArray): DoubleArray {
        val p = DoubleArray(adaylar.size) { nokta(u, adaylar[it]) + ca.w[adaylar[it]] }
        val m = p.maxOrNull() ?: 0.0
        var t = 0.0
        for (i in p.indices) { p[i] = exp(p[i] - m); t += p[i] }
        for (i in p.indices) p[i] /= t
        return p
    }

    private fun duelloLogit(u: DoubleArray, a: Int, b: Int, hizli: Boolean): Double {
        var s = (btTheta[a] ?: 0.0) - (btTheta[b] ?: 0.0)
        if (ayar.duelloBaglam) for (k in 0 until K) s += u[k] * (Vd.w[a * K + k] - Vd.w[b * K + k])
        return s
    }

    private fun sureTahmini(): Double {
        var s = bg.w[0]
        for (i in 0 until H) s += wg.w[i] * h[i]
        return s
    }

    private fun enerjiTahmini(s: DoubleArray): Double {
        var y = be.w[0]
        for (i in 0 until S) y += we.w[i] * s[i]
        return y
    }

    // ---------- dışarıya açık tahminler (yalnızca okur) ----------

    /** Şu anki durumdan, verilen zamanda açılacak uygulamanın olasılıkları (paket → olasılık). */
    fun sonrakiUygulama(zamanMs: Long): List<Pair<String, Double>> {
        val adaylar = uygulamaAdaylari()
        if (adaylar.isEmpty()) return emptyList()
        val u = kule(Wa, ba, sVektoru(false, zamanMs))
        val p = uygulamaPuanlari(u, adaylar)
        return adaylar.indices.map { sozluk.anahtar(adaylar[it]).removePrefix("U:") to p[it] }.sortedByDescending { it.second }
    }

    /** a'nın b'ye karşı seçilme olasılığı. Görülmemiş öğeler için 0,5'e yakın döner. */
    fun duelloOlasiligi(a: String, b: String, hizli: Boolean, zamanMs: Long): Double {
        val ta = sozluk.bul(AkisOlayi.anahtarOf(AkisTuru.DUELLO, a)) ?: sozluk.bul("D:<nadir>")!!
        val tb = sozluk.bul(AkisOlayi.anahtarOf(AkisTuru.DUELLO, b)) ?: sozluk.bul("D:<nadir>")!!
        if (ta == tb) return 0.5
        val u = duelloKulesi(sVektoru(hizli, zamanMs))
        return sig(duelloLogit(u, ta, tb, hizli))
    }

    /** Sonraki olaya kadar geçecek sürenin tahmini (saniye, ortanca anlamında). */
    fun sonrakiOlayaSureSn(): Double = exp(sureTahmini()) - 1.0

    fun enerjiTahmini(zamanMs: Long): Double = enerjiTahmini(sVektoru(false, zamanMs))

    /** Kullanıcı temsili: gizli durumun kopyası (çapraz doğrulama ve bulgular için). */
    fun temsil(): DoubleArray = h.copyOf()

    /** Öğe gömmesi (bulgular: hangi öğeler model için birbirine yakın). */
    fun gomme(tur: AkisTuru, oge: String): DoubleArray? =
        sozluk.bul(AkisOlayi.anahtarOf(tur, oge))?.let { t -> DoubleArray(D) { E.w[t * D + it] } }

    // ---------- eğitim ----------
    private val tampon = ArrayList<Adim>()

    /**
     * Bir olayı modele verir. Önce bu olay önceki durumdan tahmin edilir (kayıp hesaplanır), sonra durum güncellenir.
     * Pencere dolunca geri yayılım ve tek Adam adımı yapılır. Dönüş: bu olay için önceden yapılmış tahmin
     * (değerlendirme için; olay gerçekleşmeden önce hesaplanmıştır).
     */
    fun isle(o: AkisOlayi, ogren: Boolean = true): OncedenTahmin {
        val once = onTahmin(o)
        val adim = ileri(o, egit = true)
        adim.tahmin = once.onbellek
        if (o.tur == AkisTuru.DUELLO) {
            // Uzun dönem ortalaması: bir tur içinde değil, günler boyunca. Tur içi ortalama günün durumunu silerdi.
            uSayi++
            val w = 1.0 / minOf(uSayi, 2000)
            val sv = once.onbellek.s
            for (k in 0 until S) sOrt[k] = (1 - w) * sOrt[k] + w * sv[k]
        }
        if (o.tur == AkisTuru.DUELLO && adim.tok != null && adim.karsiTok != null && adim.tok != adim.karsiTok) {
            duelloGecmisi += intArrayOf(adim.tok, adim.karsiTok)
            if (duelloGecmisi.size - sonBt >= ayar.btYenileme) btYenile()
        }
        if (ogren) {
            tampon += adim
            if (tampon.size >= ayar.pencere) pencereyiOgren()
        }
        return once.disari
    }

    /** Elde kalan yarım pencereyi öğrenir (eğitim sonunda). */
    fun bosalt() { if (tampon.isNotEmpty()) pencereyiOgren() }

    /** Önceden tahmin: hem dışarıya verilen sonuç hem geri yayılım önbelleği. */
    private class OnTahmin(val disari: OncedenTahmin, val onbellek: Tahmin)

    data class OncedenTahmin(
        /** UYGULAMA olayıysa, olaydan önce verilen sıralı tahmin listesinde doğru uygulamanın sırası (1 = ilk). */
        val uygulamaSirasi: Int? = null,
        val uygulamaAdayi: Int = 0,
        /** DUELLO olayıysa, seçilenin önceden verilen olasılığı. */
        val duelloOlasiligi: Double? = null,
        /** Önceki olaydan bu olaya geçen sürenin log tahmini ve gerçeği. */
        val sureTahmin: Double? = null,
        val sureGercek: Double? = null,
        val enerjiTahmin: Double? = null,
    )

    private fun onTahmin(o: AkisOlayi): OnTahmin {
        val s = sVektoru(o.hizli, o.zamanMs)
        var uyg: UygulamaOnbellek? = null
        var sira: Int? = null
        var aday = 0
        if (o.tur == AkisTuru.UYGULAMA) {
            val hedef = sozluk.bul(o.anahtar()!!)
            val adaylar = uygulamaAdaylari()
            if (hedef != null && adaylar.size >= 2 && hedef in adaylar) {
                val u = kule(Wa, ba, s)
                val p = uygulamaPuanlari(u, adaylar)
                val hi = adaylar.indexOf(hedef)
                sira = 1 + p.count { it > p[hi] }
                aday = adaylar.size
                uyg = UygulamaOnbellek(u, adaylar, p, hi)
            }
        }
        var duel: DuelloOnbellek? = null
        var dOl: Double? = null
        if (o.tur == AkisTuru.DUELLO) {
            val a = sozluk.bul(o.anahtar()!!); val b = sozluk.bul(o.karsiAnahtar()!!)
            val u = duelloKulesi(s)
            if (a != null && b != null && a != b) {
                val p = sig(duelloLogit(u, a, b, o.hizli))
                duel = DuelloOnbellek(u, merkez(s), a, b, o.hizli, p)
                dOl = p
            } else dOl = 0.5
        }
        var sT: Double? = null; var sG: Double? = null
        if (sonZamanMs != null) {
            sT = sureTahmini()
            sG = bosluk(sonZamanMs, o.zamanMs)
        }
        var eT: Double? = null; var eG: Double? = null
        if (o.tur == AkisTuru.SES && o.sayi != null) { eT = enerjiTahmini(s); eG = o.sayi }
        return OnTahmin(
            OncedenTahmin(sira, aday, dOl, sT, sG, eT),
            Tahmin(s, uyg, duel, sT, sG, eT, eG),
        )
    }

    private fun pencereyiOgren() {
        for (p in hepsi) { java.util.Arrays.fill(p.g, 0.0); p.dokunulan.clear() }
        var dh = DoubleArray(H)
        for (t in tampon.indices.reversed()) {
            val a = tampon[t]
            // a.tahmin, a'dan önceki durumla (a.hOnce) yapıldı: gradyanı hOnce'ye akar.
            val dhOnceKayip = DoubleArray(H)
            a.tahmin?.let { kayipGeri(it, dhOnceKayip) }
            // GRU adımının geri yayılımı: dh, a.hSonra'ya gelen gradyan.
            val dhp = DoubleArray(H)
            if (t < tampon.size) gruGeri(a, dh, dhp)
            for (i in 0 until H) dhp[i] += dhOnceKayip[i]
            dh = dhp
        }
        tampon.clear()
        guncelle()
    }

    private fun ekleDis(p: P, d: DoubleArray, v: DoubleArray) {
        for (i in d.indices) {
            if (d[i] == 0.0) continue
            val o = i * p.sutun
            for (j in v.indices) p.g[o + j] += d[i] * v[j]
        }
    }

    private fun tersCarp(p: P, d: DoubleArray, sonuc: DoubleArray) {
        for (i in 0 until p.satir) {
            val di = d[i]
            if (di == 0.0) continue
            val o = i * p.sutun
            for (j in 0 until p.sutun) sonuc[j] += p.w[o + j] * di
        }
    }

    private fun kuleGeri(W: P, b: P, s: DoubleArray, u: DoubleArray, du: DoubleArray, dh: DoubleArray, boy: Int = D) {
        val da = DoubleArray(boy) { du[it] * (1 - u[it] * u[it]) }
        ekleDis(W, da, s)
        for (k in 0 until boy) b.g[k] += da[k]
        val ds = DoubleArray(S)
        tersCarp(W, da, ds)
        for (i in 0 until H) dh[i] += ds[i]
    }

    private fun kayipGeri(t: Tahmin, dh: DoubleArray) {
        t.uygulama?.let { c ->
            val w = ayar.agirlikUygulama
            val du = DoubleArray(D)
            for (i in c.adaylar.indices) {
                val g = w * (c.p[i] - if (i == c.hedef) 1.0 else 0.0)
                val tok = c.adaylar[i]
                for (k in 0 until D) {
                    E.g[tok * D + k] += g * c.u[k]
                    du[k] += g * E.w[tok * D + k]
                }
                E.dokunulan += tok
                ca.g[tok] += g; ca.dokunulan += tok
            }
            kuleGeri(Wa, ba, t.s, c.u, du, dh)
        }
        t.duello?.let { c ->
            val g = ayar.agirlikDuello * (c.olasilik - 1.0)
            val du = DoubleArray(K)
            if (ayar.duelloBaglam) {
                for (k in 0 until K) {
                    du[k] = g * (Vd.w[c.a * K + k] - Vd.w[c.b * K + k])
                    Vd.g[c.a * K + k] += g * c.u[k]
                    Vd.g[c.b * K + k] -= g * c.u[k]
                }
                Vd.dokunulan += c.a; Vd.dokunulan += c.b
            }
            // u = W·(s − s̄): doğrusal; gradyan W'ye ve s'nin h kısmına akar.
            ekleDis(Wd, du, c.sMerkez)
            val ds = DoubleArray(S)
            tersCarp(Wd, du, ds)
            for (i in 0 until H) dh[i] += ds[i]
        }
        if (t.sure != null && t.sureHedef != null) {
            val g = ayar.agirlikSure * (t.sure - t.sureHedef).coerceIn(-5.0, 5.0)
            for (i in 0 until H) { wg.g[i] += g * t.s[i]; dh[i] += g * wg.w[i] }
            bg.g[0] += g
        }
        if (t.enerji != null && t.enerjiHedef != null) {
            val g = ayar.agirlikEnerji * (t.enerji - t.enerjiHedef).coerceIn(-5.0, 5.0)
            for (i in 0 until S) { we.g[i] += g * t.s[i] }
            for (i in 0 until H) dh[i] += g * we.w[i]
            be.g[0] += g
        }
    }

    private fun gruGeri(a: Adim, dh: DoubleArray, dhp: DoubleArray) {
        val hp = a.hOnce
        val dn = DoubleArray(H); val dzA = DoubleArray(H); val dnA = DoubleArray(H)
        for (i in 0 until H) {
            dn[i] = dh[i] * (1 - a.z[i])
            val dz = dh[i] * (hp[i] - a.n[i])
            dhp[i] += dh[i] * a.z[i]
            dnA[i] = dn[i] * (1 - a.n[i] * a.n[i])
            dzA[i] = dz * a.z[i] * (1 - a.z[i])
        }
        val rh = DoubleArray(H) { a.r[it] * hp[it] }
        ekleDis(Wn, dnA, a.x); ekleDis(Un, dnA, rh)
        for (i in 0 until H) bn.g[i] += dnA[i]
        val drh = DoubleArray(H)
        tersCarp(Un, dnA, drh)
        val drA = DoubleArray(H)
        for (i in 0 until H) {
            drA[i] = drh[i] * hp[i] * a.r[i] * (1 - a.r[i])
            dhp[i] += drh[i] * a.r[i]
        }
        ekleDis(Wz, dzA, a.x); ekleDis(Uz, dzA, hp)
        ekleDis(Wr, drA, a.x); ekleDis(Ur, drA, hp)
        for (i in 0 until H) { bz.g[i] += dzA[i]; br.g[i] += drA[i] }
        tersCarp(Uz, dzA, dhp); tersCarp(Ur, drA, dhp)
        val dx = DoubleArray(X)
        tersCarp(Wz, dzA, dx); tersCarp(Wr, drA, dx); tersCarp(Wn, dnA, dx)
        val tt = a.o.tur.ordinal
        for (k in 0 until D) {
            T.g[tt * D + k] += dx[k]
            a.tok?.let { E.g[it * D + k] += dx[k] }
            a.karsiTok?.let { E.g[it * D + k] -= dx[k] }
        }
        a.tok?.let { E.dokunulan += it }
        a.karsiTok?.let { E.dokunulan += it }
    }

    private fun guncelle() {
        // Gradyan kırpma (toplam norm).
        var norm = 0.0
        for (p in hepsi) for (x in p.g) norm += x * x
        norm = sqrt(norm)
        val k = if (norm > ayar.kirpma) ayar.kirpma / norm else 1.0
        adim++
        val b1 = 0.9; val b2 = 0.999; val eps = 1e-8
        val d1 = 1 - Math.pow(b1, adim.toDouble()); val d2 = 1 - Math.pow(b2, adim.toDouble())
        for (p in hepsi) {
            val lr = ayar.ogrenmeHizi * p.hizCarpani
            if (p.seyrek) {
                for (satir in p.dokunulan) for (j in 0 until p.sutun) adamAdimi(p, satir * p.sutun + j, k, b1, b2, d1, d2, lr, eps)
            } else {
                for (i in p.w.indices) adamAdimi(p, i, k, b1, b2, d1, d2, lr, eps)
            }
        }
        val c = 1 - ayar.ogrenmeHizi * ayar.duelloHizCarpani * ayar.duelloCurume
        for (satir in Vd.dokunulan) for (j in 0 until K) Vd.w[satir * K + j] *= c
        for (j in Wd.w.indices) Wd.w[j] *= c
    }

    private fun adamAdimi(p: P, i: Int, k: Double, b1: Double, b2: Double, d1: Double, d2: Double, lr: Double, eps: Double) {
        val g = p.g[i] * k
        p.m[i] = b1 * p.m[i] + (1 - b1) * g
        p.v[i] = b2 * p.v[i] + (1 - b2) * g * g
        p.w[i] -= lr * (p.m[i] / d1) / (sqrt(p.v[i] / d2) + eps)
    }

    /** Durumu sıfırlar (yeni bir akış başlatmak için); ağırlıklar kalır. */
    fun durumuSifirla() {
        h = DoubleArray(H); L1 = DoubleArray(X); L2 = DoubleArray(X); bugunSayi = 0; bugunGun = Long.MIN_VALUE
        sonZamanMs = null; tampon.clear()
        duelloGecmisi.clear(); btTheta = emptyMap(); sonBt = 0
    }

    // ---------- kaydetme ----------
    fun disaAktar(): ByteArray {
        val bo = ByteArrayOutputStream()
        DataOutputStream(bo).use { o ->
            o.writeInt(SURUM); o.writeInt(D); o.writeInt(H); o.writeInt(ayar.kapasite); o.writeInt(adim)
            val s = sozluk.disaAktar()
            o.writeInt(s.size)
            for ((a, n) in s) { o.writeUTF(a); o.writeInt(n) }
            for (p in hepsi) { for (x in p.w) o.writeDouble(x); for (x in p.m) o.writeDouble(x); for (x in p.v) o.writeDouble(x) }
            for (x in h) o.writeDouble(x)
            for (x in L1) o.writeDouble(x)
            for (x in L2) o.writeDouble(x)
            o.writeInt(bugunSayi); o.writeLong(bugunGun)
            o.writeLong(sonZamanMs ?: Long.MIN_VALUE)
            for (x in sOrt) o.writeDouble(x)
            o.writeInt(uSayi)
            o.writeInt(duelloGecmisi.size)
            for (d in duelloGecmisi) { o.writeInt(d[0]); o.writeInt(d[1]) }
        }
        return bo.toByteArray()
    }

    fun iceAktar(veri: ByteArray) {
        DataInputStream(ByteArrayInputStream(veri)).use { i ->
            require(i.readInt() == SURUM) { "Model sürümü uyuşmuyor" }
            require(i.readInt() == D && i.readInt() == H && i.readInt() == ayar.kapasite) { "Model boyutu uyuşmuyor" }
            adim = i.readInt()
            val n = i.readInt()
            sozluk.geriYukle(List(n) { i.readUTF() to i.readInt() })
            for (p in hepsi) {
                for (j in p.w.indices) p.w[j] = i.readDouble()
                for (j in p.m.indices) p.m[j] = i.readDouble()
                for (j in p.v.indices) p.v[j] = i.readDouble()
            }
            h = DoubleArray(H) { i.readDouble() }
            L1 = DoubleArray(X) { i.readDouble() }
            L2 = DoubleArray(X) { i.readDouble() }
            bugunSayi = i.readInt(); bugunGun = i.readLong()
            sonZamanMs = i.readLong().takeIf { it != Long.MIN_VALUE }
            sOrt = DoubleArray(S) { i.readDouble() }
            uSayi = i.readInt()
            duelloGecmisi.clear()
            repeat(i.readInt()) { duelloGecmisi += intArrayOf(i.readInt(), i.readInt()) }
            btYenile()
        }
        tampon.clear()
    }

    /** Geliştirme için: düello bağlam kısmının büyüklüğü. */
    fun teshis(): String {
        val vn = sqrt(Vd.w.sumOf { it * it })
        val wn = sqrt(Wd.w.sumOf { it * it })
        return "Vd normu %.4f, Wd normu %.3f, sayı=$uSayi".format(vn, wn)
    }

    companion object { const val SURUM = 1 }
}
