package io.github.iwillcodesomething.ayna.arayuz

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ayna.cekirdek.birlesik.Bulgular
import ayna.cekirdek.capraz.CaprazDogrulama
import ayna.cekirdek.duello.DuelloAnalizi
import ayna.cekirdek.duello.OgeSeti
import io.github.iwillcodesomething.ayna.beyin.AynaBeyni
import io.github.iwillcodesomething.ayna.olcum.AkisAktarimi
import io.github.iwillcodesomething.ayna.veri.CokmeKaydi
import io.github.iwillcodesomething.ayna.veri.SifreliVeritabani
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private class BulguGorunumu(val sirali: List<CaprazDogrulama.Degerlendirilmis>, val puanlar: Map<String, Bulgular.Puan>, val olay: Int, val duello: Int)

/** "Fark etmediklerin" (K-28): kanıtlı davranış bulguları ve kişinin puanı. */
@Composable
fun FarkEtmediklerinEkrani(geri: () -> Unit) {
    val ctx = LocalContext.current
    val kapsam = rememberCoroutineScope()
    var gorunum by remember { mutableStateOf<BulguGorunumu?>(null) }
    var hata by remember { mutableStateOf<String?>(null) }

    suspend fun yukle() {
        try {
            runCatching { AynaBeyni.guncelle(ctx) }
            gorunum = withContext(Dispatchers.Default) {
                SifreliVeritabani.ac(ctx).use { db ->
                    val akis = AynaBeyni.tumAkis(db)
                    val kayitlar = db.duellolar()
                    val sonuclar = kayitlar.groupBy { OgeSeti.kimlige[it.solId]?.alan }
                        .filterKeys { it != null }
                        .filter { (_, l) -> l.count { it.gecerli } >= DuelloAnalizi.EN_AZ_DUELLO }
                        .map { (alan, l) -> DuelloAnalizi.analiz(alan!!, l, bootstrap = 200, karistirma = 99) }
                    val adlar = HashMap<String, String>()
                    val girdi = Bulgular.Girdi(
                        akis = akis,
                        beyanlar = db.sonBeyanlar(),
                        duelloSonuclari = sonuclar,
                        uygulamaAdi = { p -> adlar.getOrPut(p) { AkisAktarimi.uygulamaAdi(ctx, p) } },
                        ofsetDakika = AynaBeyni.ofsetDakika(),
                        simdiMs = System.currentTimeMillis(),
                    )
                    val puanlar = db.puanlar()
                    val degerlendirilmis = CaprazDogrulama.degerlendir(Bulgular.hesapla(girdi), girdi)
                    val sirali = Bulgular.sirala(degerlendirilmis.map { it.bulgu }, puanlar)
                        .mapNotNull { b -> degerlendirilmis.firstOrNull { it.bulgu.kimlik == b.kimlik } }
                        .filter { it.goster }
                    BulguGorunumu(sirali, puanlar, akis.size, kayitlar.size)
                }
            }
        } catch (t: Throwable) {
            CokmeKaydi.yaz(ctx, "fark etmediklerin", t)
            hata = "Bulgular hesaplanamadı: ${t.javaClass.simpleName}: ${t.message}"
        }
    }

    LaunchedEffect(Unit) { yukle() }

    GeriSatiri(geri)
    Text("Fark etmediklerin", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    Kart("Bu ekran ne?") {
        Text("Davranışında olup büyük olasılıkla fark etmediğin düzenler: bir şeyi yapınca hep ardından gelen şey, belli saate bağlanmış alışkanlıklar, \"severim\" dediğinle seçtiğin arasındaki fark, haftalar içinde yavaşça değişen kullanım.")
        Text("Her bulgunun altında kanıtı yazar. Sen puanlarsın: \"Bilmiyordum ama doğru\" dediğin bulgu türleri öne çıkar; \"Biliyordum\" ya da \"Yanlış\" dediklerin bir daha gösterilmez.")
        Text("Ayna duygu, kişilik ya da sağlık hakkında hüküm vermez; yalnızca ne zaman, neyin ardından, ne kadar sık olduğunu söyler.", style = MaterialTheme.typography.bodySmall)
    }
    val h = hata
    val g = gorunum
    when {
        h != null -> Text(h, color = MaterialTheme.colorScheme.error)
        g == null -> Text("Bulgular hesaplanıyor…")
        else -> {
            val kalite = Bulgular.kaliteOlcusu(g.puanlar.values)
            Kart("Ayna seni ne kadar yeni bir şeyle karşılaştırıyor?") {
                if (kalite == null) Text("Henüz puan vermedin. Puanladıkça burada \"bilmiyordum ama doğru\" payı görünecek; Ayna'nın asıl başarı ölçüsü budur.")
                else Text("Puanladığın ${g.puanlar.size} bulgunun %${(kalite * 100).toInt()}'ı için \"bilmiyordum ama doğru\" dedin.", fontWeight = FontWeight.SemiBold)
            }
            if (g.sirali.isEmpty()) {
                Kart("Henüz bulgu yok") {
                    Text("Elimde ${g.olay} olay var (${g.duello} düello seçimi).")
                    Text("Telefon ritmi bulguları için kullanım erişimi ve yaklaşık bir haftalık kullanım, düello bulguları için bir konuda 150 seçim gerekiyor. Ayna, yeterli kanıt olmadan bulgu göstermez.")
                }
            }
            for (d in g.sirali) {
                val b = d.bulgu
                Kart(b.tur.ad) {
                    Text(b.metin, fontWeight = FontWeight.SemiBold)
                    b.kanit.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                    Text("${b.guvenMetni} · ${d.destekMetni}", style = MaterialTheme.typography.bodySmall)
                    val mevcut = g.puanlar[b.kimlik]
                    if (mevcut != null) {
                        Text("Puanın: ${mevcut.ad}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (p in Bulgular.Puan.entries) {
                                OutlinedButton(
                                    onClick = {
                                        kapsam.launch {
                                            withContext(Dispatchers.IO) { SifreliVeritabani.yazmaKilidi.withLock { SifreliVeritabani.ac(ctx).use { it.puanYaz(b.kimlik, p) } } }
                                            gorunum = BulguGorunumu(g.sirali, g.puanlar + (b.kimlik to p), g.olay, g.duello)
                                        }
                                    },
                                    modifier = Modifier.testTag("puan_${p.name}"),
                                ) { Text(p.ad, style = MaterialTheme.typography.labelSmall) }
                            }
                        }
                    }
                }
            }
        }
    }
}
