package ayna.cekirdek.galeri

/**
 * Galeri hafızası (M4): cihaz içi görüntü sınıflandırıcısının (MobileNet, ImageNet etiketleri) etiketini kaba bir konuya
 * çevirir. Yüz tanıma, kişi tanıma ve konum yoktur; ImageNet etiketlerinde kişi sınıfı bulunmaz. Konu adlarında hassas
 * kategori yoktur.
 */
object GaleriKonulari {

    data class Konu(val kimlik: String, val ad: String)

    val HAYVAN = Konu("hayvan", "Hayvanlar")
    val YEMEK = Konu("yemek", "Yemek ve içecek")
    val DOGA = Konu("doga", "Doğa ve manzara")
    val ARAC = Konu("arac", "Taşıtlar")
    val EKRAN = Konu("ekran", "Ekran görüntüsü ve yazı")
    val MEKAN = Konu("mekan", "Mekân ve eşya")
    val GIYIM = Konu("giyim", "Giyim ve aksesuar")
    val DIGER = Konu("diger", "Diğer")

    val hepsi = listOf(HAYVAN, YEMEK, DOGA, ARAC, EKRAN, MEKAN, GIYIM, DIGER)

    private val sozluk: Map<Konu, List<String>> = mapOf(
        YEMEK to listOf(
            "pizza", "cheeseburger", "hotdog", "hot dog", "burrito", "bagel", "pretzel", "french loaf", "guacamole", "consomme",
            "hot pot", "trifle", "ice cream", "ice lolly", "mashed potato", "carbonara", "chocolate sauce", "dough", "meat loaf",
            "potpie", "espresso", "eggnog", "red wine", "plate", "cabbage", "broccoli", "cauliflower", "zucchini", "squash",
            "cucumber", "artichoke", "bell pepper", "mushroom", "granny smith", "strawberry", "orange", "lemon", "fig",
            "pineapple", "banana", "jackfruit", "custard apple", "pomegranate", "corn", "coffee mug", "cup", "wine bottle",
            "beer glass", "beer bottle", "goblet", "teapot", "wok", "frying pan", "soup bowl", "dining table",
        ),
        DOGA to listOf(
            "alp", "cliff", "coral reef", "geyser", "lakeside", "promontory", "sandbar", "seashore", "valley", "volcano",
            "daisy", "lady's slipper", "rapeseed", "breakwater", "dam", "flagpole", "maypole", "bubble",
        ),
        ARAC to listOf(
            "car", "cab", "jeep", "limousine", "minivan", "pickup", "racer", "convertible", "truck", "bus", "trolleybus",
            "minibus", "streetcar", "locomotive", "passenger car", "freight car", "bullet train", "airliner", "airship",
            "warplane", "aircraft carrier", "speedboat", "canoe", "catamaran", "container ship", "liner", "yawl", "schooner",
            "trimaran", "lifeboat", "gondola", "motor scooter", "moped", "mountain bike", "bicycle", "tricycle", "unicycle",
            "tractor", "ambulance", "fire engine", "police van", "golfcart", "go-kart", "snowmobile", "forklift", "moving van",
            "recreational vehicle", "beach wagon", "model t", "half track", "tank", "amphibian", "mobile home", "space shuttle",
            "submarine", "fireboat", "pirate", "wreck", "jinrikisha", "horse cart", "oxcart", "dogsled",
        ),
        EKRAN to listOf(
            "web site", "comic book", "crossword", "book jacket", "menu", "monitor", "screen", "television", "desktop computer",
            "laptop", "notebook", "cellular telephone", "envelope", "packet", "scoreboard", "binder", "slide rule", "street sign",
        ),
        GIYIM to listOf(
            "jersey", "sweatshirt", "suit", "miniskirt", "jean", "cardigan", "trench coat", "fur coat", "kimono", "sunglass",
            "sandal", "running shoe", "cowboy boot", "clog", "loafer", "sock", "bow tie", "windsor tie", "necklace", "wig",
            "bikini", "swimming trunks", "maillot", "pajama", "poncho", "stole", "lab coat", "apron", "bonnet", "cowboy hat",
            "sombrero", "mitten", "backpack", "purse", "wallet", "umbrella", "watch",
        ),
        MEKAN to listOf(
            "palace", "castle", "library", "restaurant", "cinema", "bakery", "barbershop", "bookshop", "butcher shop",
            "confectionery", "grocery store", "shoe shop", "tobacco shop", "toyshop", "planetarium", "boathouse", "greenhouse",
            "patio", "home theater", "four-poster", "studio couch", "bookcase", "wardrobe", "window shade", "sliding door",
            "bridge", "viaduct", "triumphal arch", "obelisk", "pier", "beacon", "fountain", "dome", "tile roof", "picket fence",
            "stone wall", "park bench", "quilt", "pillow", "lampshade", "table lamp", "desk", "rocking chair", "folding chair",
        ),
    )

    /**
     * @param indeks etiket listesindeki sıra; [hayvanSonu] ilk nesne sınıfının ("abacus") sırasıdır, ondan öncekiler
     * (varsa "background" dışında) ImageNet'in hayvan sınıflarıdır.
     */
    fun konu(etiket: String, indeks: Int, hayvanSonu: Int, olasilik: Double): Konu {
        if (olasilik < 0.2) return DIGER
        val e = etiket.lowercase().trim()
        if (e == "background") return DIGER
        if (indeks < hayvanSonu) return HAYVAN
        for ((k, kelimeler) in sozluk) if (kelimeler.any { w -> e == w || e.split(',', ' ').any { it == w } || e.contains(w) && w.length >= 5 }) return k
        return DIGER
    }

    fun ad(kimlik: String) = hepsi.firstOrNull { it.kimlik == kimlik }?.ad ?: kimlik
}
