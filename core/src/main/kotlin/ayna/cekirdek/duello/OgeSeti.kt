package ayna.cekirdek.duello

/**
 * Hızlı düello öğe seti. Metinleri biz yazdık; emojiyi telefonun kendi yazı tipi çizer,
 * bu yüzden görsel lisansı gerekmez. Hassas kategori (sağlık, din, siyaset, cinsel yönelim,
 * etnik köken) öğesi yoktur; `OgeSetiTest` bunu `Korumalar` ile tarar.
 */
data class Oge(val id: String, val alan: Alan, val metin: String, val emoji: String)

enum class Alan(val ad: String) {
    YEMEK("Yemek"),
    MUZIK("Müzik"),
    MEKAN("Mekân"),
    ETKINLIK("Etkinlik"),
    TATIL("Tatil"),
    IS_BICIMI("Çalışma biçimi"),
    SOSYAL("Sosyal ortam"),
    HAFTA_SONU("Hafta sonu"),
    OGRENME("Öğrenme biçimi"),
    SANAT("Sanat"),
    SPOR_IZLEME("Spor izleme"),
    ZAMAN("Zaman kullanımı"),
}

object OgeSeti {

    private fun alan(alan: Alan, onEk: String, vararg ogeler: Pair<String, String>): List<Oge> =
        ogeler.mapIndexed { i, (metin, emoji) -> Oge("%s%02d".format(onEk, i + 1), alan, metin, emoji) }

    val hepsi: List<Oge> = listOf(
        alan(
            Alan.YEMEK, "ye",
            "Ev yemeği" to "🍲", "Pizza" to "🍕", "Hamburger" to "🍔", "Sushi" to "🍣", "Kebap" to "🥙",
            "Mercimek çorbası" to "🥣", "Mantı" to "🥟", "Salata" to "🥗", "Makarna" to "🍝", "Lahmacun" to "🫓",
            "Balık" to "🐟", "Kahvaltı tabağı" to "🍳", "Dondurma" to "🍦", "Baklava" to "🍯", "Meyve" to "🍎",
            "Simit" to "🥯", "Köfte" to "🍖", "Tavuk döner" to "🌯", "Sokak lezzeti" to "🌭", "Zeytinyağlı" to "🫒",
            "Börek" to "🥐", "Taco" to "🌮", "Çikolata" to "🍫", "Pilav" to "🍚", "Kumpir" to "🥔",
            "Mangal" to "🔥", "Çiğ köfte" to "🌶️", "Pasta" to "🍰", "Ramen" to "🍜", "Peynir tabağı" to "🧀",
        ),
        alan(
            Alan.MUZIK, "mu",
            "Klasik müzik" to "🎻", "Koro" to "🎶", "Rock" to "🎸", "Pop" to "🎤", "Caz" to "🎷",
            "Türk sanat müziği" to "🪕", "Türk halk müziği" to "🪘", "Rap" to "🎧", "Elektronik" to "🎛️", "Arabesk" to "💿",
            "Opera" to "🎭", "Film müzikleri" to "🎬", "Akustik" to "🪈", "Metal" to "🤘", "Blues" to "🎹",
            "Lo-fi" to "📻", "Anadolu rock" to "🎸", "Enstrümantal" to "🎼", "Canlı konser" to "🏟️", "Çocukluk şarkıları" to "🧸",
            "Latin" to "💃", "K-pop" to "🌟", "Reggae" to "🌴", "Fasıl" to "🍷", "Doğa sesleri" to "🌧️",
            "Oyun müzikleri" to "🎮", "Senfoni" to "🎺", "İndie" to "🎙️", "Halay" to "🥁", "Sessizlik" to "🤫",
        ),
        alan(
            Alan.MEKAN, "me",
            "Sahil" to "🏖️", "Orman" to "🌲", "Dağ" to "⛰️", "Kafe" to "☕", "Kütüphane" to "📚",
            "Kalabalık çarşı" to "🛍️", "Ev" to "🏠", "Park" to "🌳", "Müze" to "🏛️", "Sahne" to "🎭",
            "Çatı katı" to "🌆", "Göl kenarı" to "🏞️", "Eski şehir sokakları" to "🏘️", "Plaza ofisi" to "🏢", "Köy" to "🐄",
            "Stadyum" to "🏟️", "Kamp alanı" to "⛺", "Vapur" to "⛴️", "Bahçe" to "🌻", "Alışveriş merkezi" to "🏬",
            "Çay bahçesi" to "🫖", "Sinema salonu" to "🎞️", "Spor salonu" to "🏋️", "Kitapçı" to "📖", "Pazar yeri" to "🧺",
            "Tren garı" to "🚉", "Havaalanı" to "✈️", "Ada" to "🏝️", "Kar manzarası" to "❄️", "Gece şehri" to "🌃",
        ),
        alan(
            Alan.ETKINLIK, "et",
            "Konser" to "🎤", "Tiyatro" to "🎭", "Sinema" to "🍿", "Yürüyüş" to "🥾", "Kutu oyunu" to "🎲",
            "Video oyunu" to "🎮", "Yemek yapmak" to "👩‍🍳", "Kitap okumak" to "📚", "Dans" to "💃", "Bisiklet" to "🚲",
            "Yüzme" to "🏊", "Fotoğraf çekmek" to "📷", "Resim yapmak" to "🎨", "Şarkı söylemek" to "🎶", "Bahçe işi" to "🌱",
            "Kod yazmak" to "💻", "Bulmaca" to "🧩", "Podcast dinlemek" to "🎧", "Arkadaşlarla sohbet" to "💬", "Uzun uyku" to "😴",
            "Müze gezmek" to "🖼️", "Festival" to "🎪", "Balık tutmak" to "🎣", "El işi" to "🧶", "Satranç" to "♟️",
            "Kamp" to "⛺", "Gönüllü iş" to "🤝", "Dizi izlemek" to "📺", "Enstrüman çalmak" to "🎹", "Yeni yer keşfetmek" to "🧭",
        ),
        alan(
            Alan.TATIL, "ta",
            "Deniz tatili" to "🏖️", "Şehir turu" to "🏙️", "Kamp tatili" to "⛺", "Kayak" to "⛷️", "Köy evi" to "🏡",
            "Yurt dışı turu" to "🌍", "Tekne turu" to "⛵", "Termal otel" to "♨️", "Yayla" to "🏔️", "Tren yolculuğu" to "🚆",
            "Karavan" to "🚐", "Kültür turu" to "🏛️", "Her şey dahil otel" to "🏨", "Sırt çantası" to "🎒", "Ada tatili" to "🏝️",
            "Bisiklet turu" to "🚴", "Yemek turu" to "🍽️", "Festival gezisi" to "🎪", "Doğa yürüyüşü" to "🥾", "Evde dinlenmek" to "🛋️",
            "Akraba ziyareti" to "👨‍👩‍👧", "Dalış" to "🤿", "Safari" to "🦒", "Kuzey ışıkları" to "🌌", "Kapadokya balonu" to "🎈",
            "Bağ evi" to "🍇", "Karadeniz yaylası" to "🌫️", "Ege kasabası" to "🫒", "Kış masalı şehri" to "❄️", "Hafta sonu kaçamağı" to "🧳",
        ),
        alan(
            Alan.IS_BICIMI, "is",
            "Tek başına çalışmak" to "🧑‍💻", "Ekiple çalışmak" to "👥", "Sabah erken" to "🌅", "Gece geç" to "🌙", "Planlı" to "🗓️",
            "Doğaçlama" to "🎲", "Evden çalışmak" to "🏠", "Ofiste çalışmak" to "🏢", "Kısa molalar" to "⏱️", "Uzun odak" to "🎯",
            "Yazılı iletişim" to "✉️", "Yüz yüze konuşma" to "🗣️", "Liste yapmak" to "📝", "Akılda tutmak" to "🧠", "Hızlı karar" to "⚡",
            "Uzun düşünmek" to "🤔", "Müzikle çalışmak" to "🎧", "Sessizlikte çalışmak" to "🔇", "Yeni iş denemek" to "🧪", "Bilinen işi iyileştirmek" to "🔧",
            "Önden liderlik" to "🚩", "Arkadan destek" to "🤝", "Kesin talimat" to "📋", "Serbest alan" to "🕊️", "Çok iş aynı anda" to "🤹",
            "Tek iş bitirmek" to "✅", "Toplantı" to "📞", "Mesajlaşma" to "💬", "El ile not" to "✍️", "Dijital not" to "📱",
        ),
        alan(
            Alan.SOSYAL, "so",
            "Kalabalık parti" to "🎉", "Küçük grup" to "👨‍👩‍👦", "Bire bir sohbet" to "☕", "Yalnız zaman" to "🧘", "Aile yemeği" to "🍽️",
            "Arkadaş buluşması" to "🍻", "Yeni insanlar" to "👋", "Eski dostlar" to "🫂", "Telefonla konuşma" to "📞", "Mesajlaşma" to "💬",
            "Sesli mesaj" to "🎙️", "Görüntülü arama" to "📹", "Ev sohbeti" to "🛋️", "Dışarıda buluşma" to "🌆", "Ortak hobi grubu" to "🎯",
            "Koro arkadaşları" to "🎶", "İş arkadaşları" to "💼", "Komşular" to "🏘️", "Çocuklarla vakit" to "🧒", "Uzun yürüyüş sohbeti" to "🚶",
            "Oyun gecesi" to "🎲", "Doğum günü" to "🎂", "Piknik" to "🧺", "Sessiz kafe" to "☕", "Konser kalabalığı" to "🎤",
            "Plansız uğramak" to "🚪", "Önceden planlı buluşma" to "🗓️", "Grup tatili" to "🚌", "Spor takımı" to "⚽", "Gönüllü ekip" to "🤝",
        ),
        alan(
            Alan.HAFTA_SONU, "hs",
            "Geç kalkmak" to "😴", "Erken kalkmak" to "⏰", "Uzun kahvaltı" to "🍳", "Şehir dışı" to "🚗", "Evde kalmak" to "🏠",
            "Ev temizliği" to "🧹", "Alışveriş" to "🛒", "Film maratonu" to "🎬", "Spor" to "🏃", "Prova" to "🎼",
            "Aile ziyareti" to "👪", "Arkadaş daveti" to "🍕", "Yeni tarif" to "👨‍🍳", "Kitapçı gezmek" to "📚", "Sahilde yürüyüş" to "🌊",
            "Proje üzerinde çalışmak" to "🛠️", "Hiçbir şey yapmamak" to "🛋️", "Pazar yeri" to "🥬", "Bahçe" to "🌷", "Müze" to "🏛️",
            "Oyun oynamak" to "🎮", "Bisiklet" to "🚲", "Ders çalışmak" to "📖", "Konser" to "🎤", "Kafede oturmak" to "☕",
            "Fotoğraf yürüyüşü" to "📸", "Yeni semt keşfi" to "🗺️", "Erken yatmak" to "🛏️", "Gece gezmesi" to "🌃", "Telefonsuz gün" to "📵",
        ),
        alan(
            Alan.OGRENME, "og",
            "Video ders" to "▶️", "Kitap" to "📕", "Deneyerek" to "🧪", "Birine sorarak" to "🙋", "Kurs" to "🏫",
            "Podcast" to "🎧", "Not alarak" to "📝", "Tekrar ederek" to "🔁", "Öğreterek" to "🧑‍🏫", "Proje yaparak" to "🛠️",
            "Grup çalışması" to "👥", "Tek başına" to "🧍", "Kısa parçalar" to "🧩", "Uzun oturum" to "⏳", "Görsel şema" to "🗺️",
            "Sesli tekrar" to "🗣️", "Uygulama ile" to "📱", "Kâğıt kalemle" to "✏️", "Usta-çırak" to "🔨", "Sınavla" to "📄",
            "Oyunlaştırma" to "🎮", "Hikâyeyle" to "📖", "Hata yaparak" to "❌", "Örnekten" to "🔍", "Belgeleri okuyarak" to "📑",
            "Sabah öğrenmek" to "🌅", "Gece öğrenmek" to "🌙", "Müzikle" to "🎵", "Sessizlikte" to "🤫", "Yürürken dinleyerek" to "🚶",
        ),
        alan(
            Alan.SANAT, "sa",
            "Resim" to "🖼️", "Heykel" to "🗿", "Fotoğraf" to "📷", "Sinema" to "🎬", "Tiyatro" to "🎭",
            "Opera" to "🎼", "Bale" to "🩰", "Şiir" to "📜", "Roman" to "📚", "Çizgi roman" to "💥",
            "Seramik" to "🏺", "Mimari" to "🏛️", "Sokak sanatı" to "🎨", "Hat sanatı" to "🖋️", "Ebru" to "🌀",
            "Grafik tasarım" to "🖥️", "Animasyon" to "🎞️", "Koro müziği" to "🎶", "Stand-up" to "🎤", "Belgesel" to "🎥",
            "Kukla" to "🪆", "Dijital sanat" to "💾", "Moda" to "👗", "Kaligrafi" to "✒️", "Minyatür" to "🔎",
            "Müzikal" to "🎺", "Halk dansları" to "💃", "Kısa film" to "📽️", "Edebiyat söyleşisi" to "🎙️", "Sergi" to "🖼️",
        ),
        alan(
            Alan.SPOR_IZLEME, "sp",
            "Futbol" to "⚽", "Basketbol" to "🏀", "Voleybol" to "🏐", "Tenis" to "🎾", "Formula 1" to "🏎️",
            "Atletizm" to "🏃", "Yüzme" to "🏊", "Güreş" to "🤼", "Satranç turnuvası" to "♟️", "E-spor" to "🎮",
            "Bisiklet yarışı" to "🚴", "Kayak" to "⛷️", "Boks" to "🥊", "Hentbol" to "🤾", "Masa tenisi" to "🏓",
            "Okçuluk" to "🏹", "Jimnastik" to "🤸", "Golf" to "⛳", "Rugby" to "🏉", "Buz pateni" to "⛸️",
            "Kürek" to "🚣", "Okul maçı" to "🏫", "Mahalle maçı" to "🥅", "Olimpiyat" to "🏅", "Maraton" to "🏁",
            "Dağcılık belgeseli" to "🧗", "Sörf" to "🏄", "Eskrim" to "🤺", "Bilardo" to "🎱", "Hiçbiri" to "🙅",
        ),
        alan(
            Alan.ZAMAN, "za",
            "Sabah rutini" to "🌄", "Gece rutini" to "🌜", "Önceden plan" to "📅", "Anlık karar" to "🎯", "Uzun yürüyüş" to "🚶",
            "Kısa mola" to "☕", "Erken gelmek" to "⏰", "Tam zamanında" to "🕰️", "Tek seferde bitirmek" to "🏁", "Parça parça yapmak" to "🧩",
            "Telefonsuz saat" to "📵", "Haber okumak" to "📰", "Sosyal medya" to "📱", "Uyku" to "😴", "Egzersiz" to "💪",
            "Müzik çalışmak" to "🎼", "Okul ödevi" to "📚", "Aile zamanı" to "👨‍👩‍👧", "Yemek hazırlığı" to "🥘", "Ev işi" to "🧺",
            "Yeni beceri" to "🧠", "Eski hobi" to "🎨", "Yolculukta dinlemek" to "🎧", "Sessiz düşünmek" to "💭", "Günlük yazmak" to "📓",
            "Yapılacaklar listesi" to "☑️", "Takvim" to "🗓️", "Hatırlatıcı" to "🔔", "Akışına bırakmak" to "🌊", "Erken yatmak" to "🛏️",
        ),
    ).flatten()

    val alanaGore: Map<Alan, List<Oge>> = hepsi.groupBy { it.alan }
    val kimlige: Map<String, Oge> = hepsi.associateBy { it.id }
}
