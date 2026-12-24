# GitHub Actions — Sakinah Debug APK Build

## How to Trigger
- **Automatic**: Push or open a pull request targeting `main` or `master`.
- **Manual**: Open the repository on GitHub -> **Actions** -> **Build Sakinah Debug APK** -> **Run workflow**.

## Expected Build Time
- **First run** (cold Gradle + SDK 37.0 download): ~5–10 minutes.
- **Cached runs**: ~2–4 minutes.

## How to Download the APK
1. Open the **Actions** tab in your GitHub repository.
2. Click the latest completed **Build Sakinah Debug APK** run.
3. Scroll down to **Artifacts** and click **`sakinah-debug-apk`** to download the ZIP containing `app-debug.apk`.
4. Unit test HTML reports are also attached under **`test-reports`** on every run.
