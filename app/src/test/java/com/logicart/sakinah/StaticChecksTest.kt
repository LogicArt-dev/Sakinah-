package com.logicart.sakinah

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class StaticChecksTest {

    private fun filePath(relative: String): File = File("src/main/$relative")

    @Test
    fun `manifest has all required permissions`() {
        val manifest = filePath("AndroidManifest.xml").readText()
        val required = listOf(
            "ACCESS_FINE_LOCATION",
            "ACCESS_COARSE_LOCATION",
            "POST_NOTIFICATIONS",
            "USE_BIOMETRIC",
            "FOREGROUND_SERVICE",
            "FOREGROUND_SERVICE_MEDIA_PLAYBACK",
            "VIBRATE",
            "WAKE_LOCK",
            "SCHEDULE_EXACT_ALARM",
            "RECEIVE_BOOT_COMPLETED",
            "REQUEST_IGNORE_BATTERY_OPTIMIZATIONS",
            "USE_FULL_SCREEN_INTENT",
            "SYSTEM_ALERT_WINDOW",
            "RECORD_AUDIO"
        )
        required.forEach { perm ->
            assertTrue("Missing permission: $perm", manifest.contains(perm))
        }
        assertTrue("VideoAlarmActivity missing in manifest", manifest.contains("VideoAlarmActivity"))
        assertTrue("PrePrayerReminderActivity missing in manifest", manifest.contains("PrePrayerReminderActivity"))
    }

    @Test
    fun `manifest registers core services`() {
        val manifest = filePath("AndroidManifest.xml").readText()
        assertTrue("AdhanPlayerService missing", manifest.contains("AdhanPlayerService"))
        assertTrue("ReminderAudioService missing", manifest.contains("ReminderAudioService"))
        assertTrue("RadioPlayerService missing", manifest.contains("RadioPlayerService"))
        assertTrue("RuqyahPlayerService missing", manifest.contains("RuqyahPlayerService"))
    }

    @Test
    fun `manifest registers core receivers`() {
        val manifest = filePath("AndroidManifest.xml").readText()
        listOf(
            "PrayerAlarmReceiver",
            "BootReceiver",
            "TimeChangeReceiver",
            "DuhaReminderReceiver",
            "SalawatReminderReceiver",
            "PreparationReminderReceiver",
            "FocusModeStartReceiver",
            "FocusModeEndReceiver",
            "DailyDhikrReceiver",
            "RamadanAlarmReceiver",
            "PostPrayerDuaReceiver",
            "IqamahReceiver",
            "OngoingPrayersReceiver",
            "FridayAlarmReceiver",
            "EidTakbeerReceiver",
            "VoluntaryFastingReceiver",
            "QuranRandomReceiver",
            "NextPrayerWidgetProvider"
        ).forEach { name ->
            assertTrue("Receiver $name missing", manifest.contains(name))
        }
        assertTrue("TIMEZONE_CHANGED missing from manifest", manifest.contains("TIMEZONE_CHANGED"))
        assertTrue("TIME_SET missing from manifest", manifest.contains("android.intent.action.TIME_SET"))
        assertTrue("DATE_CHANGED missing from manifest", manifest.contains("android.intent.action.DATE_CHANGED"))
        assertTrue("LOCALE_CHANGED missing from manifest", manifest.contains("android.intent.action.LOCALE_CHANGED"))
    }

    @Test
    fun `build gradle configures noCompress for audio and video assets`() {
        val gradle = File("build.gradle.kts").readText()
        assertTrue("noCompress missing in app/build.gradle.kts", gradle.contains("noCompress"))
        assertTrue("mp3 missing from noCompress", gradle.contains("\"mp3\""))
        assertTrue("mp4 missing from noCompress", gradle.contains("\"mp4\""))
    }

    @Test
    fun `all required assets exist`() {
        val assets = listOf(
            "assets/quran/quran.json",
            "assets/quran/ayah_of_day.json",
            "assets/names_of_allah/99_names.json",
            "assets/athkar/categories.json",
            "assets/dhikr/daily_dhikr.json",
            "assets/hadith/nawawi40.json",
            "assets/hadith/qudsi40.json",
            "assets/hadith/riyad.json",
            "assets/hadith/bukhari.json",
            "assets/hadith/muslim.json",
            "assets/stories/prophets.json",
            "assets/islamic_info/info.json",
            "assets/duas/duas.json",
            "assets/history/history.json",
            "assets/locations/cities.json",
            "assets/video/adhan_tobar.mp4",
            "assets/video/adhan_warda.mp4",
            "assets/video/adhan_jazi.mp4",
            "assets/video/adhan_phrases_tobar.json",
            "assets/video/adhan_phrases_warda.json",
            "assets/video/adhan_phrases_jazi.json",
            "assets/audio/iftar_cannon.mp3",
            "assets/audio/reminders/salawat.mp3",
            "assets/audio/reminders/prep_fajr.mp3",
            "assets/audio/reminders/prep_dhuhr.mp3",
            "assets/audio/reminders/prep_jumuah.mp3",
            "assets/audio/reminders/prep_asr.mp3",
            "assets/audio/reminders/prep_maghrib.mp3",
            "assets/audio/reminders/prep_isha.mp3",
            "assets/audio/reminders/prep_qiyam.mp3",
            "assets/audio/abdulbasit_adhan.mp3",
            "assets/audio/banna_adhan.mp3",
            "assets/audio/yasser_adhan.mp3",
            "assets/audio/mansour_adhan.mp3",
            "assets/audio/rifaat_adhan.mp3",
            "assets/audio/minshawi_adhan.mp3",
            "assets/audio/reminders/dua_iftar.mp3",
            "assets/audio/ruqyah/ruqyah_maher.mp3",
            "assets/ruqyah/ruqyah_text.json",
            "assets/pre_prayer/content.json"
        )
        assets.forEach { rel ->
            val f = filePath(rel)
            assertTrue("Missing or empty asset: $rel", f.exists() && f.length() > 1000)
        }
    }

    @Test
    fun `no TextToSpeech usage remains in Kotlin sources`() {
        val javaDir = filePath("java")
        javaDir.walkTopDown()
            .filter { it.extension == "kt" }
            .forEach { file ->
                val content = file.readText()
                assertFalse("TextToSpeech found in ${file.path}", content.contains("TextToSpeech"))
                assertFalse("android.speech.tts found in ${file.path}", content.contains("android.speech.tts"))
            }
    }

    @Test
    fun `all fonts exist`() {
        val fonts = listOf(
            "res/font/cairo_bold.ttf",
            "res/font/tajawal_regular.ttf",
            "res/font/tajawal_medium.ttf",
            "res/font/space_grotesk_semibold.ttf",
            "res/font/plus_jakarta_sans_regular.ttf",
            "res/font/plus_jakarta_sans_medium.ttf",
            "res/font/amiri_quran.ttf"
        )
        fonts.forEach { rel ->
            val f = filePath(rel)
            assertTrue("Missing font: $rel", f.exists() && f.length() > 1000)
        }
    }

    @Test
    fun `seasonal vector drawables exist`() {
        listOf(
            "res/drawable/fanous_lantern.xml",
            "res/drawable/crescent_moon.xml",
            "res/drawable/star_eight.xml"
        ).forEach { rel ->
            val f = filePath(rel)
            assertTrue("Missing drawable: $rel", f.exists() && f.length() > 100)
        }
    }

    @Test
    fun `no raw hex colors in kotlin except allowed files`() {
        val javaDir = filePath("java")
        val regex = Regex("Color\\(0x[0-9A-Fa-f]{6,8}")
        javaDir.walkTopDown()
            .filter { it.extension == "kt" }
            .filter { !it.path.contains("core/design/Color.kt") }
            .filter { !it.path.contains("core/design/SakinahTokens.kt") }
            .forEach { file ->
                val content = file.readText()
                assertFalse("Raw hex in ${file.path}", regex.containsMatchIn(content))
            }
    }

    @Test
    fun `arabic strings match english count`() {
        val en = parseStrings(filePath("res/values/strings.xml"))
        val ar = parseStrings(filePath("res/values-ar/strings.xml"))
        val missingInAr = en.keys - ar.keys
        val extraInAr = ar.keys - en.keys
        assertTrue("Missing Arabic translations: $missingInAr", missingInAr.isEmpty())
        assertTrue("Extra Arabic keys missing in English: $extraInAr", extraInAr.isEmpty())
        assertTrue("Ruqyah English strings missing", en.containsKey("ruqyah_title") && en.containsKey("shortcut_ruqyah"))
        assertTrue("Ruqyah Arabic strings missing", ar.containsKey("ruqyah_title") && ar.containsKey("shortcut_ruqyah"))
        assertTrue("Exact Tobar EN name missing", en["muezzin_tobar"] == "Sheikh Nasr El-Din Tobar")
        assertTrue("Exact Tobar AR name missing", ar["muezzin_tobar"] == "الشيخ نصر الدين طوبار")
        assertTrue("Exact Warda EN name missing", en["muezzin_warda"] == "Sheikh El Said Warda")
        assertTrue("Exact Warda AR name missing", ar["muezzin_warda"] == "الشيخ السيد وردة")
        assertTrue("Exact Jazi EN name missing", en["muezzin_jazi"] == "Sheikh Mohammed Jazi Abdullah")
        assertTrue("Exact Jazi AR name missing", ar["muezzin_jazi"] == "محمد جازي عبدالله")
        listOf("abdulbasit", "banna", "yasser", "mansour", "rifaat", "minshawi").forEach { id ->
            assertTrue("Missing EN muezzin_$id", !en["muezzin_$id"].isNullOrBlank())
            assertTrue("Missing AR muezzin_$id", !ar["muezzin_$id"].isNullOrBlank())
        }
    }

    @Test
    fun `ruqyah files present for Maher Al-Muaiqly`() {
        assertTrue(filePath("assets/ruqyah/ruqyah_text.json").exists())
        assertTrue(filePath("assets/audio/ruqyah/ruqyah_maher.mp3").exists())
        assertTrue(filePath("java/com/logicart/sakinah/feature/ruqyah/RuqyahPlayerScreen.kt").exists())
        assertTrue(filePath("java/com/logicart/sakinah/core/ruqyah/RuqyahTextLoader.kt").exists())
        assertTrue(filePath("java/com/logicart/sakinah/core/audio/RuqyahPlayerService.kt").exists())
    }

    @Test
    fun `settings test buttons removed`() {
        val settingsScreen = filePath("java/com/logicart/sakinah/feature/settings/SettingsScreen.kt").readText()
        assertFalse(settingsScreen.contains("settings_adhan_test_item"))
        assertFalse(settingsScreen.contains("settings_adhan_test_now_item"))
        assertFalse(settingsScreen.contains("settings_salawat_test_item"))
        assertFalse(settingsScreen.contains("settings_prep_test_item"))
    }

    @Test
    fun `no internet permission in manifest`() {
        val manifest = filePath("AndroidManifest.xml").readText()
        assertFalse("Unexpected INTERNET permission", manifest.contains("android.permission.INTERNET"))
    }

    @Test
    fun `tasbih screen exists and athkar counter button resized to 52dp`() {
        assertTrue(
            "TasbihScreen.kt missing",
            filePath("java/com/logicart/sakinah/feature/tasbih/TasbihScreen.kt").exists()
        )
        val athkarDetail = filePath("java/com/logicart/sakinah/feature/athkar/AthkarDetailScreen.kt").readText()
        assertTrue("Athkar +1 button should be 52.dp", athkarDetail.contains(".size(52.dp)"))
    }

    @Test
    fun `reminder receivers delegate audio to ReminderAudioService without ShortAudioPlayer`() {
        listOf(
            "java/com/logicart/sakinah/core/notifications/PreparationReminderReceiver.kt",
            "java/com/logicart/sakinah/core/notifications/SalawatReminderReceiver.kt",
            "java/com/logicart/sakinah/core/notifications/PrayerAlarmReceiver.kt",
            "java/com/logicart/sakinah/core/notifications/QuranRandomScheduler.kt"
        ).forEach { rel ->
            val src = filePath(rel).readText()
            assertFalse("Direct ShortAudioPlayer found in $rel", src.contains("ShortAudioPlayer"))
        }
        val quranRandomSrc = filePath("java/com/logicart/sakinah/core/notifications/QuranRandomScheduler.kt").readText()
        assertTrue("QuranRandomReceiver must use ReminderAudioService", quranRandomSrc.contains("ReminderAudioService"))
        assertTrue("QuranRandomReceiver must use USAGE_MEDIA", quranRandomSrc.contains("USAGE_MEDIA"))
    }

    @Test
    fun `mushaf vertical mode uses contiguous LazyColumn and page view has no inner verticalScroll`() {
        val pageScreen = filePath("java/com/logicart/sakinah/feature/quran/QuranPageScreen.kt").readText()
        assertFalse("VerticalPager should be replaced by LazyColumn", pageScreen.contains("VerticalPager"))
        assertTrue("LazyColumn missing in QuranPageScreen", pageScreen.contains("LazyColumn"))
        assertTrue("Zero vertical gap missing in LazyColumn", pageScreen.contains("Arrangement.spacedBy(0.dp)"))

        val pageView = filePath("java/com/logicart/sakinah/feature/quran/MushafPageView.kt").readText()
        assertFalse("Inner verticalScroll must be removed from MushafPageView", pageView.contains("verticalScroll("))
    }

    @Test
    fun `quran random index parses cleanly if present`() {
        val indexFile = filePath("assets/audio/quran_random/index.json")
        if (indexFile.exists()) {
            val clips = com.logicart.sakinah.core.audio.QuranRandomRepository.parseIndexJson(indexFile.readText())
            assertTrue("index.json exists but parsed empty", clips.isNotEmpty())
        }
    }

    private fun parseStrings(file: File): Map<String, String> {
        val regex = Regex("""<string name="([^"]+)">(.*?)</string>""")
        return regex.findAll(file.readText())
            .associate { it.groupValues[1] to it.groupValues[2] }
    }
}
