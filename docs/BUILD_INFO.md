# Sakinah v1.0.3 — Build Info

## APK
- Debug path: `app/build/outputs/apk/debug/app-debug.apk`
- Size: `26.82 MiB` (`28,118,168` bytes; built without Ruqyah or excluded MP3 assets)

## What's new in v1.0.3 (Phase 15)
- **Ruqyah removed** for clean GitHub push and future v2.0 re-implementation (assets, service, loader, UI, preferences, notification channel, strings, manifest declaration, and shortcut removed)
- **Home Shortcuts** restored to 8 items (Quran, Athkar, Qibla, Stories, Hadith, Islamic Info, History, Duas)
- **Ayah of the Day** retained with 60 curated entries, Tafsir Al-Muyassar, Tadabbur (EN/AR), and detail screen actions
- **Git hygiene**: `.gitignore` updated to exclude `*.mp3`, `*.m4a`, `public/`, `.build-outputs/`, `app/build/`, and build artifacts; `scripts/setup_audio.sh` and `docs/AUDIO_ASSETS.md` added for `tobar_adhan.mp3`

## Known Limitations
- Audio asset `app/src/main/assets/audio/tobar_adhan.mp3` is excluded from Git to keep the repository lightweight; run `./scripts/setup_audio.sh` before building an APK that plays Adhan audio
- Physical device verification is still required for Adhan audio, Qibla sensors, Biometric unlock, Focus Mode DND, and Widget rendering
- Ruqyah feature is deferred to v2.0

## Testing Status
- Unit, Robolectric & Static checks: PASS (`46 / 46` passed, `0` failed, `0` skipped; `StaticChecksTest` includes negative assertions verifying Ruqyah removal)
- Emulator: not tested (build-only environment)
- Physical device: PENDING user test
