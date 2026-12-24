#!/usr/bin/env bash
set -e

echo "Downloading audio assets..."
mkdir -p app/src/main/assets/audio

# Tobar Adhan (from archive.org)
if [ ! -f app/src/main/assets/audio/tobar_adhan.mp3 ]; then
  echo "Downloading Adhan (Tobar)..."
  curl -L -o app/src/main/assets/audio/tobar_adhan.mp3 \
    "https://archive.org/download/Adhan_Nasr_AlDeen_Tobar/adhan.mp3" \
    || echo "WARN: manual download required for Tobar adhan"
fi

echo "Done."
