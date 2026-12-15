package ayna.cekirdek.duello

import java.time.Instant
import kotlin.random.Random

/** Ekranda gösterilecek düello: sol/sağ yerleri baştan rastgele belirlenir. */
data class PlanliDuello(val alan: Alan, val mod: Mod, val sol: Oge, val sag: Oge)

/**
 * Günlük turu hazırlar.
 *
 * - Tur varsayılan olarak tek alandadır (K-23): her öğe bir turda ortalama 2,7 kez görünür.
 *   Tur [alanSayisi] alana bölünebilir. Hedefe ([alanHedefi] düello) ulaşmamış alanlardan verisi
 *   en çok olanlar seçilir: böylece ilk alanın sonucu dört turda çıkar. Bütün
 *   alanlar hedefe ulaşınca verisi en az olanlar seçilir.
 * - Her alanda düelloların yarısı hızlı, yarısı rahat moddadır; sıra karıştırılır.
 * - Çift seçimi: o modda en az sorulmuş çiftler önce; diğer modda sorulup bu modda
 *   hiç sorulmamış çiftler ayrıca öne alınır (aynı çift iki modda da görülsün diye).
 * - Aynı turda bir çift bir kez sorulur.
 */
class DuelloPlanlayici(
    private val turBoyu: Int = 40,
    private val alanSayisi: Int = 1,
    private val alanHedefi: Int = DuelloAnalizi.GUVENILIR_DUELLO,
) {
    init {
        require(turBoyu % (2 * alanSayisi) == 0) { "Tur boyu alan sayısının iki katına bölünmeli" }
    }

    fun turHazirla(gecmis: List<DuelloKaydi>, rastgele: Random): List<PlanliDuello> {
        val alanSayaci = Alan.entries.associateWith { 0 }.toMutableMap()
        for (k in gecmis) OgeSeti.kimlige[k.solId]?.let { alanSayaci.merge(it.alan, 1, Int::plus) }
        val karisik = Alan.entries.shuffled(rastgele)
        val eksik = karisik.filter { alanSayaci.getValue(it) < alanHedefi }.sortedByDescending { alanSayaci[it] }
        val tamam = karisik.filter { alanSayaci.getValue(it) >= alanHedefi }.sortedBy { alanSayaci[it] }
        val alanlar = (eksik + tamam).take(alanSayisi)

        val sayac = HashMap<Triple<String, String, Mod>, Int>()
        for (k in gecmis) sayac.merge(Triple(minOf(k.solId, k.sagId), maxOf(k.solId, k.sagId), k.mod), 1, Int::plus)

        val tur = mutableListOf<PlanliDuello>()
        val alanBasina = turBoyu / alanSayisi
        for (alan in alanlar) {
            val ogeler = OgeSeti.alanaGore.getValue(alan)
            val ciftler = buildList {
                for (i in ogeler.indices) for (j in i + 1 until ogeler.size) add(ogeler[i] to ogeler[j])
            }
            val kullanilan = HashSet<Pair<String, String>>()
            val modlar = List(alanBasina / 2) { Mod.HIZLI } + List(alanBasina / 2) { Mod.RAHAT }
            for (mod in modlar.shuffled(rastgele)) {
                val diger = if (mod == Mod.HIZLI) Mod.RAHAT else Mod.HIZLI
                val secilen = ciftler
                    .filter { (a, b) -> (a.id to b.id) !in kullanilan }
                    .shuffled(rastgele)
                    .minBy { (a, b) ->
                        val buMod = sayac[Triple(a.id, b.id, mod)] ?: 0
                        val digerMod = sayac[Triple(a.id, b.id, diger)] ?: 0
                        // Önce bu modda az sorulan; eşitlikte diğer modda sorulmuş olan öne.
                        buMod * 10 - minOf(digerMod, 1)
                    }
                kullanilan += secilen.first.id to secilen.second.id
                sayac.merge(Triple(secilen.first.id, secilen.second.id, mod), 1, Int::plus)
                val (sol, sag) = if (rastgele.nextBoolean()) secilen else secilen.second to secilen.first
                tur += PlanliDuello(alan, mod, sol, sag)
            }
        }
        return tur.shuffled(rastgele)
    }

    /** Planlı düellonun sonucunu kayda çevirir. */
    fun kaydet(p: PlanliDuello, zaman: Instant, secilen: Oge?, tepkiMs: Long?) =
        DuelloKaydi(zaman, p.mod, p.sol.id, p.sag.id, secilen?.id, tepkiMs)
}
