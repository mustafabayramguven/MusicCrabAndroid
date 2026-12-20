# MusicCrab Android

Apple Music esintili, Jetpack Compose + Material 3 + Media3 (ExoPlayer) tabanlı yerel Android müzik çalar. Masaüstü **MusicCrab** (`ratatui`/Rust) ile aynı koyu tema, dinamik kapak rengi ve çok sinyalli öneri algoritmasını kullanır.

## Özellikler
- **Media3 (ExoPlayer + MediaSessionService):** `.opus`, `.flac`, `.mp3`, `.m4a`, `.ogg`, `.wav` arka plan oynatma ve kilit ekranı / bildirim kontrolleri
- **Akıllı Öneri & Oto-Çalma (`RecommendationEngine.kt`):**
  - Markov birlikte-dinleme geçişleri (`coPlays`)
  - Tür, `feat.` / ortak sanatçı, stil etiketleri (`akustik`, `canlı`, `remix`, `saygı`, `film-dizi`)
  - Gauss yıl/süre yakınlığı
  - Bayes tamamlama oranı, 3 gün yarı-ömürlü erken-atlama cezası
  - Günün saati penceresi (`±2` saat) ve çeşitlilik / sanatçı soğutma cezaları
  - Sıcaklık ölçekli softmax keşif ve gerekçe rozetleri (*Birlikte dinledin*, *Tür uyumu*, *Bu saatte favori*, *Yeniden keşif*)
- **Ekranlar:** Ana Sayfa rafları, Albümler (2 sütun grid + detay), Sanatçılar, Şarkılar (5 sıralama modu), Sıradakiler (`∞` Oto), Ara, tam ekran **Şimdi Çalıyor** (dinamik kapak arka planı + animasyonlu ekolayzer + Radyo başlat)

## Derleme
Sistemde JDK 17 + Android SDK 35 + Gradle varsa:
```bash
gradle assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```
Veya projeyi GitHub'a pushlayarak `.github/workflows/build.yml` üzerinden hazır `musiccrab-debug-apk` çıktısını indirebilirsin.
