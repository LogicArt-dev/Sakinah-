# Sakinah — Manual QA Checklist (v1.0.3)

## Test Device Requirements
- Physical Android phone, API 24-34
- Speaker + headphones
- GPS enabled
- Wifi or mobile data (for external reference verification only, not for app usage)

## Sections

### A. First Launch & Onboarding
- [ ] Splash: dark background, no white flash, < 800ms
- [ ] Default theme = Art (dark magenta)
- [ ] Onboarding appears (single screen)
- [ ] Location permission dialog with clear message
- [ ] "Or enter manually" opens CityPicker
- [ ] Search "Cairo" finds Cairo
- [ ] Search "القاهرة" finds Cairo
- [ ] Select Cairo → button "Start" enables
- [ ] Tap Start → main app

### B. Home Screen
- [ ] Next Prayer hero shows correct prayer
- [ ] Countdown ticks every second (no jitter)
- [ ] Countdown uses Western digits (0-9) even in Arabic
- [ ] 5 prayer times bar renders
- [ ] Next prayer highlighted in brand color
- [ ] 8 shortcuts present (Quran, Athkar, Qibla, Stories, Hadith, Islamic Info, History, Duas)
- [ ] Tap each shortcut → correct screen
- [ ] Ayah of the Day card renders and opens detail screen
- [ ] Today's Name card shows today's name + meaning

### C. Prayer Times (Critical)
- [ ] Verify Fajr time against islamicfinder.org (same city, same method)
- [ ] Verify Dhuhr time (±2 min)
- [ ] Verify Maghrib time (±2 min)
- [ ] Verify Isha time (±2 min)
- [ ] Change calculation method → times update
- [ ] Change Asr madhab → Asr updates
- [ ] Change location → times update

### D. Adhan Audio (Critical)
- [ ] Settings → Audio → Test Sound → hear Adhan for 5s
- [ ] Set device to Silent mode → Test Sound → still audible (USAGE_ALARM)
- [ ] Volume slider → 50% → Test Sound → quieter
- [ ] Volume slider → 100% → Test Sound → full
- [ ] Notification appears during Test Sound
- [ ] Tap Stop in notification → Adhan stops immediately
- [ ] Enable "Adhan Sound" toggle → wait for prayer time → Adhan plays automatically
- [ ] Stop Adhan from notification → works

### E. Notifications (Critical)
- [ ] Settings → Enable Notifications → permission dialog appears (Android 13+)
- [ ] Allow → notifications enabled
- [ ] Pre-Adhan Reminder → 10 min → check timing on next prayer
- [ ] Enable Daily Dhikr → set time (e.g., 2 min from now) → notification fires
- [ ] Tap "Test Daily Dhikr" → notification appears immediately

### F. Qibla (Critical)
- [ ] Home → Qibla shortcut
- [ ] Compass renders (circle + ticks + N/E/S/W)
- [ ] Compass moves when rotating phone
- [ ] Qibla arrow points correctly (verify with physical compass)
- [ ] Position device facing Qibla → "أنت تواجه القبلة" appears
- [ ] Rotate away → "أدر الجهاز" appears
- [ ] Accuracy indicator shows (HIGH/MEDIUM/LOW)
- [ ] If LOW → calibration prompt appears
- [ ] Manual mode → enter coordinates → Qibla recalculated
- [ ] Back → returns to Home

### G. Athkar
- [ ] Athkar tab → 8 categories
- [ ] Unified color for all categories (ArtMagenta)
- [ ] Tap "أذكار الصباح" → 11 items
- [ ] Tap +1 → counter increments + haptic feedback
- [ ] Long-press +1 → counter resets
- [ ] Reach target → checkmark + "Done"
- [ ] Close app → reopen → counter persists
- [ ] Back → category list shows progress

### H. Quran
- [ ] Quran tab → 114 surahs
- [ ] Unified color (SakinahGold)
- [ ] Tap Al-Fatiha → 7 ayahs in Amiri font
- [ ] A+ / A- → font size changes
- [ ] Long-press ayah → 5 menu items
- [ ] Copy → clipboard has correct text
- [ ] Tafseer → bottom sheet shows authentic tafseer
- [ ] Share as Image → 1080x1080 preview
- [ ] Save to Gallery → image saved
- [ ] Bookmark → indicator appears
- [ ] Menu → Bookmarks → saved ayah listed
- [ ] Menu → Juzs → 30 juzs → tap Juz 30 → Surah An-Naba ayah 1
- [ ] Toggle to Page View → 604 Mushaf pages
- [ ] Swipe left (RTL) → next page
- [ ] Page number at bottom (Arabic numerals)
- [ ] Last position persists after restart

### I. Tafseer
- [ ] Long-press ayah → "عرض التفسير"
- [ ] Bottom sheet shows ayah + tafseer
- [ ] Swipe down → closes
- [ ] Tap X → closes

### J. Hadith
- [ ] Home → Hadith shortcut → 3 collections
- [ ] 40 Nawawi → 42 hadiths
- [ ] Tap hadith → full text + narrator
- [ ] Riyad → search "الصدق" → results
- [ ] Tap chapter → hadiths list
- [ ] Tap hadith → detail

### K. Stories
- [ ] Home → Stories → 35+ stories
- [ ] Category grouping (Prophets / Quranic)
- [ ] Tap story → full text with references
- [ ] Font size controls work

### L. Islamic Info + Duas
- [ ] Home → Islamic Info → 10 categories
- [ ] Tap category → articles list
- [ ] Tap article → full text with sources
- [ ] Home → Duas → 10 categories
- [ ] Search "الهم" → results
- [ ] Tap dua → Arabic + transliteration + translation
- [ ] Copy → clipboard
- [ ] Share → system share sheet

### M. App Lock
- [ ] Settings → App Lock → ON
- [ ] Biometric prompt on next launch
- [ ] Fingerprint → unlock
- [ ] Cancel → app closes
- [ ] 30s background → re-lock

### N. Widget
- [ ] Long-press home → Widgets → Sakinah → Next Prayer
- [ ] Widget appears (4x2)
- [ ] Shows next prayer name + countdown
- [ ] Theme matches current mode
- [ ] Tap → opens Sakinah
- [ ] Change calculation method → widget updates

### O. Focus Mode
- [ ] Settings → Focus Mode → toggle ON → permission dialog
- [ ] Grant permission → mode active
- [ ] Test Focus Mode button → DND activates for 10s
- [ ] Verify DND icon appears in status bar

### P. Theme & Language
- [ ] Toggle Art → Logic → all screens change
- [ ] Toggle Logic → Art → back
- [ ] Choice persists after restart
- [ ] Language → العربية → all UI Arabic (RTL flips)
- [ ] Language → English → all UI English (LTR)
- [ ] Choice persists

### Q. Edge Cases
- [ ] Airplane mode → all features work offline (prayer times, quran, athkar, etc.)
- [ ] Change timezone → prayer times recalculate
- [ ] Kill app → reopen → last position preserved (Quran, Athkar)

## Known Limitations
- Build environment cannot test: Adhan audio quality, Qibla sensor accuracy, Biometric, Widget rendering on all launchers
- Must test on physical device for full validation
- Adhan audio file (`tobar_adhan.mp3`) must be fetched via `./scripts/setup_audio.sh` before building release/device APKs

## Test Results
Fill in after device test:
- Date tested: ____
- Device: ____
- Android version: ____
- Tester: ____
- Passed sections: ____
- Failed items: ____
- Critical bugs:
  - [ ] Bug 1
  - [ ] Bug 2
