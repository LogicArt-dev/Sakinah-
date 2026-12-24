# Sakinah — سَكينة

> **LogicArt — هندسة الفن.. وإبداع التكنولوجيا**

An offline-first Islamic companion app for Android, built with Kotlin and Jetpack Compose.

## Features (v1.0.3)

- **Prayer Times** — Accurate offline calculation using Adhan library, 12 calculation methods, DST-aware
- **Notifications** — Silent prayer alerts, pre-adhan reminders, daily dhikr, no internet needed
- **Adhan Audio** — Sheikh Nasr El-Din Tobar's Adhan (via `./scripts/setup_audio.sh`)
- **Quran** — Full Madinah Mushaf (604 pages) + Ayah view + Amiri Quran font
- **Ayah of the Day** — Daily rotating verse with Tafseer Muyassar and Tadabbur
- **Qibla** — Live compass with calibration prompt + manual mode
- **Athkar** — 62 authentic athkar in 8 categories with tap counter + haptics
- **Hadith** — 40 Nawawi, 40 Qudsi, and Riyad as-Salihin
- **Prophet & Quranic Stories** — Curated stories with sources
- **Islamic Info** — Categorized foundational Islamic articles
- **Duas** — Categorized authentic supplications with transliteration and translation
- **History of the Ummah** — Thematic Islamic history articles with classical sources
- **Themes** — Logic Mode (calm/light) + Art Mode (dark/glow)
- **Bilingual** — Arabic + English with auto-detection and manual switch
- **App Lock** — Biometric protection
- **Focus Mode** — Auto-enable DND during prayer (opt-in)
- **Daily Name** — 99 Names of Allah rotating daily with meanings
- **Tafseer** — Tafseer Muyassar for every ayah (offline)
- **Share as Image** — Branded 1080×1080 cards for sharing ayahs
- **Auto Backup** — Settings + bookmarks preserved across reinstalls (encrypted by Google)
- **Widget** — Next Prayer widget (4×2, theme-aware)

## Technical Stack

- **Language**: Kotlin
- **UI**: Jetpack Compose + Material 3
- **Architecture**: MVVM + Clean Architecture (feature-based)
- **DI**: Hilt
- **Local Storage**: Room (SQLite) + DataStore Preferences
- **JSON**: Kotlinx Serialization
- **Prayer Times**: Adhan Java (Apache 2.0)
- **Quran Data**: risan/quran-json + Tanzil quran-data
- **Tafseer**: spa5k/tafsir_api
- **Fonts**: Cairo, Tajawal, Space Grotesk, Plus Jakarta Sans, Amiri Quran

## Requirements

- Android 7.0+ (API 24+)
- JDK 21 (Temurin) for building from source
- No internet required for core features

## Building

```bash
# Optional: fetch tobar_adhan.mp3 if not already present in app/src/main/assets/audio/
./scripts/setup_audio.sh

# Build Debug APK and run unit tests
./gradlew assembleDebug
./gradlew :app:testDebugUnitTest
```

The APK will be at `app/build/outputs/apk/debug/app-debug.apk`.

## Privacy

- **Zero analytics**
- **Zero tracking**
- **Zero ads**
- **Zero cloud sync** (except Android Auto Backup — opt-out in device settings)
- **No accounts, no login**
- All religious content is bundled in the APK

## Credits

- Quran text: [risan/quran-json](https://github.com/risan/quran-json)
- Quran metadata: [Tanzil](https://tanzil.net)
- Tafseer Muyassar: [spa5k/tafsir_api](https://github.com/spa5k/tafsir_api)
- Prayer calculations: [batoulapps/adhan-java](https://github.com/batoulapps/adhan-java)
- Fonts: Google Fonts + [aliftype/amiri](https://github.com/aliftype/amiri)

## License

Proprietary — LogicArt © 2025

## Contact

LogicArt — حلول ذكية بلمسة فنية.
