package ayna.cekirdek.modul

import ayna.cekirdek.birlesik.AkisTuru
import ayna.cekirdek.birlesik.Bulgular

/**
 * Ayna'nın eklenti (modül) arayüzü (K-29).
 *
 * Her modül üç şey bildirir: kişiye ne anlatılacağı ([anlatim]), hangi izne neden ihtiyaç duyduğu ([izinler]) ve
 * ortak olay akışına hangi olay türlerini yazdığı ([uretir]). Modül kendi modelini kurmaz: yazdığı olaylar tek
 * birleşik modele ([ayna.cekirdek.birlesik.AynaModeli]) girer, modül de o modelin tahminlerini ve bulgu motorunu
 * kullanır. İsterse kendi verisine özgü bulgular da üretebilir ([bulgular]); bu bulgular ortak biçimde döner, aynı
 * korumalardan geçer ve aynı "bilmiyordum ama doğru / biliyordum / yanlış" puanlamasına girer.
 *
 * Yeni bir modül eklemek: bu arayüzü uygula, gerekirse [AkisTuru]'na bir tür ekle, [Moduller.hepsi]'ne kaydet,
 * ANALIZ-YONTEMLERI.md'ye yöntemini yaz. `ModullerTest` kuralların tutup tutmadığını denetler.
 */
interface AynaModulu {
    /** Kısa kimlik: "M1", "M2"… Belgelerdeki numarayla aynı. */
    val kimlik: String
    val ad: String
    /** Ana ekrandaki tek cümlelik tanım. */
    val kisaTanim: String
    /** Modüle girmeden önce gösterilen sade anlatım ekranı. */
    val anlatim: Anlatim
    val izinler: List<Izin>
    /** Ortak akışa yazdığı olay türleri. Her türün tek bir sahibi vardır. */
    val uretir: Set<AkisTuru>
    /** Okuduğu ama sahibi olmadığı olay türleri (örnek: Kendini tahmin düelloları okur). */
    val tuketir: Set<AkisTuru> get() = emptySet()
    /** İlk bulgu için gereken en az veri, kişiye gösterilecek dille. */
    val enAzVeri: String
    val durum: Durum

    /** Bu modülün verisine özgü bulgular. Varsayılan: yok (bulgular ortak motordan gelir). */
    fun bulgular(g: Bulgular.Girdi): List<Bulgular.Bulgu> = emptyList()
}

data class Anlatim(
    /** "Ne yapacaksın?" */
    val neYapacaksin: String,
    /** "Neyi ölçüyor?" */
    val neyiOlcuyor: String,
    /** "Sonunda ne göreceksin?" (örnek bir sonuç cümlesi) */
    val ornekSonuc: String,
)

/** Android izni ve kişiye gösterilecek nedeni. */
data class Izin(val android: String, val neden: String)

enum class Durum(val ad: String) { HAZIR("Hazır"), KISMEN("Kısmen hazır"), SIRADA("Sırada") }
