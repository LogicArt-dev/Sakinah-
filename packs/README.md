# Sakinah Downloadable Content Packs

This directory hosts Sakinah's downloadable offline content packs served via multi-CDN (`https://cdn.jsdelivr.net/gh/LogicArt-dev/Sakinah-@main/packs/` and `https://raw.githubusercontent.com/LogicArt-dev/Sakinah-/main/packs/`).

## Layout

- `manifest.json` — Versioned index listing all 10 packs, byte sizes, SHA-256 digests, download URLs, and relative asset paths.
- `<pack_id>.zip` — Compressed archives preserving `assets/`-relative internal paths so the app's pack storage resolves identically to bundled assets.

## Packs

| Pack ID | Essential | Raw Size | Compressed ZIP | Contents |
|---|---:|---:|---:|---|
| `hadith_riyad` | Yes | 2.30 MB | 0.57 MB | `hadith/riyad.json` |
| `hadith_bukhari` | Yes | 9.00 MB | 1.52 MB | `hadith/bukhari.json` |
| `hadith_muslim` | Yes | 7.89 MB | 1.21 MB | `hadith/muslim.json` |
| `tafseer_muyassar` | Yes | 2.86 MB | 0.64 MB | `tafseer/muyassar.json` |
| `ruqyah_maher` | Yes | 32.29 MB | 30.04 MB | `audio/ruqyah/ruqyah_maher.mp3` |
| `hadith_sunan_4` | No | 21.43 MB | 3.34 MB | `abudawud.json`, `tirmidhi.json`, `nasai.json`, `ibnmajah.json` |
| `adhan_extra` | No | 32.84 MB | 30.86 MB | 4 extra MP3 muezzins + 2 extra MP4 video muezzins |
| `iftar_cannon` | No | 0.49 MB | 0.46 MB | `audio/iftar_cannon.mp3` |
| `tafseer_sadi` | No | 6.02 MB | 1.61 MB | `tafseer/sadi.json` |
| `tafseer_ibnkathir` | No | 89.69 MB | 9.61 MB | `tafseer/ibnkathir.json` |

## Always Bundled Inside APK (Never Migrated)

- Quran Uthmani text (`quran.json`), 15-line Mushaf metadata, Duas, Athkar, Stories, History, Islamic Info, Knowledge, 99 Names, Cities, Fonts
- 40 Nawawi (`hadith/nawawi40.json`), 40 Qudsi (`hadith/qudsi40.json`), written Ruqyah verses (`ruqyah/ruqyah_text.json`)
- 3 Essential Muezzins: Sheikh Nasr El-Din Tobar (`video/adhan_tobar.mp4` + phrases JSON), Sheikh Muhammad Siddiq Al-Minshawi (`audio/minshawi_adhan.mp3`), Sheikh Mohamed Rifaat (`audio/rifaat_adhan.mp3`)
- All Short Reminders (`audio/reminders/*.mp3`)
