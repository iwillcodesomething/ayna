package ayna.cekirdek.duello

import java.time.Instant

/** Hızlı modda seçenekler kısa süre görünür; rahat modda süre sınırı yoktur. */
enum class Mod { HIZLI, RAHAT }

/** Tek bir düellonun kaydı. Seçilmeyen (zaman aşımı) düelloda [secilenId] boştur. */
data class DuelloKaydi(
    val zaman: Instant,
    val mod: Mod,
    val solId: String,
    val sagId: String,
    val secilenId: String?,
    /** Seçeneklerin ekrana çizildiği kareden dokunuşa kadar geçen süre. */
    val tepkiMs: Long?,
) {
    init {
        require(solId != sagId) { "Bir öğe kendisiyle düello yapamaz" }
        require(secilenId == null || secilenId == solId || secilenId == sagId) { "Seçilen öğe düelloda yok" }
    }

    val solSecildi: Boolean get() = secilenId == solId
    val kaybedenId: String? get() = when (secilenId) { null -> null; solId -> sagId; else -> solId }

    /** Analize girer mi: seçim yapılmış ve tepki süresi makul aralıkta. */
    val gecerli: Boolean get() = secilenId != null && tepkiMs != null && tepkiMs in EN_KISA_TEPKI_MS..EN_UZUN_TEPKI_MS

    companion object {
        /** Bundan kısa tepkiler istemsiz dokunuş sayılır. */
        const val EN_KISA_TEPKI_MS = 200L
        /** Bundan uzun tepkiler dikkat dağınıklığı sayılır. */
        const val EN_UZUN_TEPKI_MS = 8_000L
        /** Hızlı modda seçeneklerin görünme süresi. */
        const val HIZLI_GORUNME_MS = 800L
        /** Bu süre içinde dokunulmazsa düello atlanır. */
        const val ZAMAN_ASIMI_MS = 4_000L
    }
}

/** Kullanıcının bir alanda kendi beyan ettiği ilk 5 (sırayla). */
data class Beyan(val zaman: Instant, val alan: Alan, val sirali: List<String>) {
    init {
        require(sirali.size in 1..5) { "Beyan 1 ile 5 öğe arası olmalı" }
        require(sirali.toSet().size == sirali.size) { "Beyanda tekrar olamaz" }
    }
}
