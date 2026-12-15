# S25+ üzerinde deneme

## V0

V0'da analiz kartı yok. Amaç üç şeyi telefonda görmek: uygulama açılıyor mu, Instagram dışa aktarımının içinde neler var, Android kullanım geçmişini ne kadar geriye tutuyor.

### 1. Kur

1. Telefonda şu bağlantıyı aç: https://github.com/iwillcodesomething/ayna/releases/latest/download/ayna.apk
2. İndirilen `ayna.apk`'ya dokun. Samsung "bilinmeyen uygulamalar" uyarısı verirse tarayıcına bu seferlik izin ver.
3. Play Protect "tanınmayan geliştirici" derse "Yine de yükle"yi seç. (Uygulama herkese açık geliştirme anahtarıyla imzalı, bkz. KARARLAR K-13.)

### 2. Önce sahte veriyle dene

1. https://github.com/iwillcodesomething/ayna/releases/latest/download/ornek-instagram-sahte.zip dosyasını indir.
2. Ayna'yı aç, 18+ onayını ver.
3. "ZIP dosyası seç" → İndirilenler → `ornek-instagram-sahte.zip`.
4. Beklenen: Platform Instagram, tanınan JSON oranı **%100**, 5 medya (atlandı), 12 sohbet klasörü.

### 3. Kendi Instagram verinle dene

1. Instagram > Ayarlar > Hesaplar Merkezi > Bilgilerin ve izinlerin > Bilgilerini indir > Bilgilerini indir veya aktar > hesabını seç > Bilgilerinin tamamı > Cihaza indir.
2. **Biçim: JSON** (HTML değil), tarih aralığı: Tüm zamanlar, medya kalitesi: Düşük. "Dosyaları oluştur"a dokun.
3. Hazır olduğunda Instagram bildirim ve e-posta gönderir; aynı menüden ZIP'i telefona indir. Birden çok parça gelirse her birini ayrı dene.
4. Ayna'da "ZIP dosyası seç" ile ZIP'i seç.

**Bana yazman gerekenler** (ekran görüntüsü de olur; ekranda kişi adı yok, sohbet adları gizli):

- Tanınan JSON oranı (%)
- "Henüz tanınmayan JSON dosyaları" listesi
- Toplam dosya sayısı ve tarama süresi

Ayna bu adımda dosyanın içini açmaz, yalnızca dosya adlarını sayar.

### 4. Kullanım geçmişi ölçümü

1. "Telefon kullanım geçmişi" kartında "İzin ver"e dokun, listede Ayna'yı bulup kullanım verisi erişimini aç, geri dön.
2. "Ölç"e dokun.

**Bana yazman gerekenler:** "Ayrıntılı olaylar: en eski …" satırı ve Günlük, Haftalık, Aylık, Yıllık satırları.

### 5. Şifreli veritabanı

"Şifreli veritabanı" kartında "Sına"ya dokun. Beklenen: "Çalışıyor: 1000 olay yazıldı, aynen okundu ve silindi … Dosya diskte şifreli."

### 6. İsteğe bağlı: tam silme

"Hepsini sil" → "Sil". Beklenen: "Silindi." Sonra 5. adım yine çalışmalı (yeni anahtarla).
