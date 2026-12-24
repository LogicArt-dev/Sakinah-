# Changelog

All notable changes to Sakinah will be documented here.

The format is based on [Keep a Changelog](https://keepachangelog.com/),
and this project adheres to [Semantic Versioning](https://semver.org/).

## [1.0.3] — 2025-12-24

### Added
- **Ayah of the Day** — Curated 60-entry daily rotating ayah card on Home with dedicated detail view (Tafsir Al-Muyassar, Arabic & English Tadabbur, Read in Mushaf, Share as Image, Share as Text, Copy)

### Changed
- Updated `share_app_text` (EN & AR) to remove Ruqyah mention and point to `https://logicart.app/sakinah`
- Excluded large audio binaries and build artifacts from Git via `.gitignore` and added `scripts/setup_audio.sh` + `docs/AUDIO_ASSETS.md`

### Removed
- Ruqyah feature (temporarily removed for v1.0.x — will return in v2.0 with improved implementation)

---

## [1.0.0] — 2025-12-22

### Added

**Prayer Times**
- Offline prayer time calculation (Adhan library)
- 12 calculation methods (Egyptian, Umm Al-Qura, MWL, ISNA, Karachi, Dubai, Kuwait, Qatar, Singapore, Turkey, Tehran, Moonsighting)
- Asr madhab selection (Shafi'i / Hanafi)
- Manual location entry (lat/lng)
- Device location via GPS (no Google Play Services required)

**Notifications**
- Silent prayer time notifications
- Pre-Adhan reminders (5/10/15/20/30 min before)
- Exact alarms with graceful fallback
- Auto-reschedule on boot

**Adhan Audio**
- Sheikh Nasr El-Din Tobar's Adhan (bundled)
- USAGE_ALARM (audible in silent mode)
- Volume control + test button
- Foreground service with wake lock
- Notification with stop action

**Quran**
- Full 114 surahs (6,236 ayahs) offline
- Amiri Quran font
- Ayah view (continuous scroll with font-size control)
- Page view (604 Madinah Mushaf pages with swipe navigation)
- RTL-aware horizontal pager
- Surah headers + Bismillah
- Bookmarks
- Copy / View Tafseer / Share as Text / Share as Image / Bookmark context menu
- Jump to ayah within surah
- Juz navigation (30 juzs)
- Font family toggle (Amiri / System)
- Word spacing control (Tight / Normal / Wide)
- Fullscreen toggle
- Last read position persistence
- Continue Reading card on surah list

**Tafseer**
- Tafseer Muyassar for all 6,236 ayahs (offline)
- Bottom sheet UI with ayah preview

**Share as Image**
- 1080×1080 branded cards (Art theme)
- Amiri Quran text + surah name
- Save to Gallery (Android 10+ MediaStore, Android 7–9 app-specific)
- Share via system Intent

**Qibla**
- Live compass with rotation vector sensor
- Automatic calibration prompt
- Error margin display (based on sensor accuracy)
- Manual mode (enter coordinates)
- Helpful fallback message when compass hardware is unavailable

**Athkar**
- 62 authentic athkar in 8 categories
- Tap counter with light haptic feedback
- Auto-save progress
- Long-press reset
- Completion indicator
- Category progress badges

**App Lock**
- Biometric authentication (fingerprint/face)
- 30-second background lock rule
- Cancel closes app

**Focus Mode**
- Auto-enable DND during prayer time (opt-in)
- Configurable duration (5–60 min)
- Requires Notification Policy permission
- Test mode (10 seconds)

**Daily Dhikr**
- Rotating daily dhikr notification
- Custom time picker
- 30 authentic adhkar

**Home Screen**
- Next Prayer hero with live countdown
- 5 prayer times bar
- 8 quick shortcuts
- Daily Name of Allah (99 Names rotating)

**Widget**
- 4×2 Next Prayer widget
- Theme-aware (Logic/Art colors)
- Updates every 30 min + on prayer alarm
- Tap opens app

**Themes**
- Logic Mode (light, cyan accent)
- Art Mode (dark, magenta accent)
- Instant switch in Settings

**Localization**
- Arabic + English
- Auto-detect from system
- Manual switch in Settings
- Per-app locale (Android 13+ and backported)

**Design**
- Cairo + Tajawal for Arabic
- Space Grotesk + Plus Jakarta Sans for English
- Amiri Quran for Quran text
- 99 Names JSON (30 daily items)

**Backup & Release**
- Android Auto Backup enabled (DataStore preferences + Room database)
- ProGuard/R8 rules prepared for future release minification

### Technical
- Kotlin 2.4.21 / Compose BOM
- Room database version 2
- DataStore Preferences
- Hilt DI
- Adhan library (Apache 2.0)
- Zero networking libraries
- Zero Firebase
- Zero analytics

### Known Limitations
- Adhan audio + biometric require physical device testing (emulator limitations)
- Double-border on adaptive icon (foreground-only version planned for v1.1)
- Stories/Hadith/Islamic Info/History/Duas screens are "Coming Soon" (v2)
- Online reciters (Minshawy) deferred to v2
- Manual backup export/import deferred to v1.1
- `share_app_text` contains a placeholder URL until the store listing URL is finalized

---

## Upcoming (v1.1+)
- Manual backup export / import
- Foreground-only adaptive icon
- Multiple muezzins (Abdel Basit, Al-Hussary, etc.)
- Multiple Quran reciters (offline download per surah)
- Stories / Hadith / Islamic Info / History / Duas content
- Multiple tafseers (Ibn Kathir, Saadi, etc.)
- More widgets (Ayat al-Kursi, Morning Athkar)
