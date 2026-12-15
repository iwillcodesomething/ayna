# Veri kaynakları

Uygulama hiçbir hesaba giriş yapmaz, kazıma yapmaz, resmi olmayan API kullanmaz. Kullanıcı kendi verisini platformdan resmi yolla indirir ve Android dosya seçicisiyle uygulamaya verir.

## Instagram (V0 envanter, V2 ayrıştırıcı)

**Nasıl istenir:** Instagram > Ayarlar > Hesaplar Merkezi > Bilgilerin ve izinlerin > Bilgilerini indir > Bilgilerini indir veya aktar > hesabı seç > Bilgilerinin bazıları ya da tamamı > Cihaza indir. **Biçim: JSON** (HTML değil). Tarih aralığı: Tüm zamanlar. Medya kalitesi: düşük (Ayna medyayı okumaz; dosya küçülür).

Hazırlanması saatler ya da birkaç gün sürebilir. Büyük hesaplarda birden çok ZIP parçası gelir; her biri ayrı seçilir.

**Beklenen dosyalar** (2024–2025 biçimi; V0 envanteri gerçek dosyayla doğrulayacak):

| Kod | Yol (sonu) | Kök anahtar | Alanlar |
|---|---|---|---|
| ig_gorulen | `ads_information/ads_and_topics/posts_viewed.json` | `impressions_history_posts_seen` | `string_map_data.Author.value`, `Time.timestamp` (saniye) |
| ig_izlenen | `ads_information/ads_and_topics/videos_watched.json` | `impressions_history_videos_watched` | aynı |
| ig_begeniler | `your_instagram_activity/likes/liked_posts.json` | `likes_media_likes` | `title` (hesap), `string_list_data[].href/value/timestamp` |
| ig_kaydedilenler | `your_instagram_activity/saved/saved_posts.json` | `saved_saved_media` | `title`, `string_map_data."Saved on".timestamp` |
| ig_yorumlar | `your_instagram_activity/comments/post_comments_1.json` | (dizi) | `string_map_data.Comment.value`, `"Media Owner".value`, `Time.timestamp` |
| ig_kelime_aramalari | `logged_information/recent_searches/word_or_phrase_searches.json` | `searches_keyword` | `string_map_data.Search.value`, `Time.timestamp` |
| ig_hesap_aramalari | `logged_information/recent_searches/account_searches.json` | `searches_user` | aynı |
| ig_mesajlar | `your_instagram_activity/messages/inbox/<sohbet>/message_N.json` | `messages` | `sender_name`, `timestamp_ms`, `content` (yalnızca kullanıcının kendi mesajlarının metni işlenir) |
| ig_takip_edilen | `connections/followers_and_following/following.json` | `relationships_following` | `title`, `string_list_data[].timestamp` |
| ig_takipciler | `connections/followers_and_following/followers_1.json` | (dizi) | `string_list_data[].value/timestamp` |
| ig_konular | `preferences/your_topics/recommended_topics.json` | `topics_your_topics` | `string_map_data.Name.value` (yalnızca yan karşılaştırma, K-11) |
| ig_reklamverenler | `ads_information/instagram_ads_and_businesses/advertisers_using_your_activity_or_information.json` | `ig_custom_audiences_all_types` | `advertiser_name` (yan karşılaştırma) |
| ig_kisisel | `personal_information/personal_information/personal_information.json` | `profile_user` | `Username` ("bu benim hesabım" onayı için) |

**Bilinen tuhaflık:** Meta, Türkçe karakterleri bozuk yazar: UTF-8 baytlarının her biri ayrı `\u00XX` karakteridir ("ü" → `Ã¼`). `MetaMetin.duzelt` bunu çevirir; sahte üreteç aynı bozulmayı taklit eder.

**Sınır:** Görülen gönderi ve izlenen video kayıtlarında yalnızca hesap adı ve zaman var; gönderinin kendisi yok. Bu yüzden ilgi analizi hesap gömmesine dayanır (ANALIZ-YONTEMLERI, D2).

## Telefon kullanım istatistiği (V0 ölçüm, V2 kayıt)

Ayna'ya Ayarlar > Uygulamalar > Özel erişim > Kullanım verisi erişimi (Samsung'da "Kullanım verilerine eriş") izni verilir. Android ayrıntılı olayları kısa süre tutar; V0'daki "Ölç" düğmesi bu süreyi S25+ üzerinde gösterir. V2'den itibaren Ayna günlük kendi kaydını tutar.

## Sonraki kaynaklar

| Kaynak | Sürüm | Not |
|---|---|---|
| TikTok (Ayarlar > Hesap > Verilerini indir, JSON) | V7 | İzleme geçmişinde süre yok |
| WhatsApp (sohbet dışa aktarımı, medyasız) | V7 | Yalnızca kullanıcının kendi satırlarının metni işlenir |
| YouTube (Google Takeout, JSON) | V8 | Alan adları gerçek dosyayla doğrulanacak |
| Spotify (uzun dinleme geçmişi) | V8 | Kesin dinleme süresi ve atlama |
| Facebook (Hesaplar Merkezi, JSON) | V8 | Instagram'a benzer yapı |

Her ayrıştırıcı şema sürümü tutar, bilmediği alanı atlar ve "bu dosyanın %X'ini okuyabildim" raporu verir. Bilinmeyen biçim çökme değil, eksik okuma olarak görünür.
