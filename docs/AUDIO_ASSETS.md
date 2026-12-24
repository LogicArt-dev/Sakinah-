# Audio Assets

This repo does NOT contain the audio files (too large for Git).

Required file for building the app with Adhan audio:

1. `app/src/main/assets/audio/tobar_adhan.mp3` (~11.5 MB)
   - Adhan by Sheikh Nasr El-Din Tobar
   - Source: archive.org

## How to build

After cloning:

```bash
./scripts/setup_audio.sh
./gradlew assembleDebug
```
