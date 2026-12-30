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
        assertTrue("RuqyahPlayerService missing", manifest.contains("RuqyahPlayerService"))
        assertFalse("RadioPlayerService should be removed", manifest.contains("RadioPlayerService"))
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
            "SukunDailyReceiver",
            "PeriodicDhikrReceiver",
            "NextPrayerWidgetProvider"
        ).forEach { name ->
            assertTrue("Receiver $name missing", manifest.contains(name))
        }
        assertFalse("QuranRandomReceiver should be removed", manifest.contains("QuranRandomReceiver"))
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
            "assets/quran/mushaf_15_lines.json",
            "assets/names_of_allah/99_names.json",
            "assets/athkar/categories.json",
            "assets/dhikr/daily_dhikr.json",
            "assets/hadith/nawawi40.json",
            "assets/hadith/qudsi40.json",
            "assets/stories/prophets.json",
            "assets/islamic_info/info.json",
            "assets/duas/duas.json",
            "assets/history/history.json",
            "assets/knowledge/tadabbur_index.json",
            "assets/knowledge/tahqiq_index.json",
            "assets/knowledge/waqfa_index.json",
            "assets/sukun/sukun_index.json",
            "assets/locations/cities.json",
            "assets/video/adhan_tobar.mp4",
            "assets/video/adhan_phrases_tobar.json",
            "assets/video/adhan_phrases_warda.json",
            "assets/video/adhan_phrases_jazi.json",
            "assets/audio/reminders/salawat.mp3",
            "assets/audio/reminders/prep_fajr.mp3",
            "assets/audio/reminders/prep_dhuhr.mp3",
            "assets/audio/reminders/prep_jumuah.mp3",
            "assets/audio/reminders/prep_asr.mp3",
            "assets/audio/reminders/prep_maghrib.mp3",
            "assets/audio/reminders/prep_isha.mp3",
            "assets/audio/reminders/prep_qiyam.mp3",
            "assets/audio/rifaat_adhan.mp3",
            "assets/audio/minshawi_adhan.mp3",
            "assets/audio/reminders/dua_iftar.mp3",
            "assets/audio/reminders/dua_after_adhan.mp3",
            "assets/ruqyah/ruqyah_text.json",
            "assets/pre_prayer/content.json"
        )
        assets.forEach { rel ->
            val f = filePath(rel)
            assertTrue("Missing or empty essential asset: $rel", f.exists() && f.length() > 1000)
        }
        assertTrue(
            "Missing or empty asset: assets/knowledge/journeys_index.json",
            filePath("assets/knowledge/journeys_index.json").let { it.exists() && it.length() > 100 }
        )

        val migratedOutOfApk = listOf(
            "assets/hadith/riyad.json",
            "assets/hadith/bukhari.json",
            "assets/hadith/muslim.json",
            "assets/hadith/abudawud.json",
            "assets/hadith/tirmidhi.json",
            "assets/hadith/nasai.json",
            "assets/hadith/ibnmajah.json",
            "assets/tafseer/muyassar.json",
            "assets/tafseer/sadi.json",
            "assets/tafseer/ibnkathir.json",
            "assets/video/adhan_warda.mp4",
            "assets/video/adhan_jazi.mp4",
            "assets/audio/iftar_cannon.mp3",
            "assets/audio/abdulbasit_adhan.mp3",
            "assets/audio/banna_adhan.mp3",
            "assets/audio/yasser_adhan.mp3",
            "assets/audio/mansour_adhan.mp3",
            "assets/audio/ruqyah/ruqyah_maher.mp3"
        )
        migratedOutOfApk.forEach { rel ->
            assertFalse("Migrated asset should not remain in APK: $rel", filePath(rel).exists())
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
            "res/font/amiri_quran.ttf",
            "res/font/kfgqpc_uthmanic_hafs.ttf"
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
        val packsDir = listOf(File("../packs"), File("packs")).first { it.exists() }
        assertTrue(File(packsDir, "ruqyah_maher.zip").let { it.exists() && it.length() > 1_000_000L })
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
        assertFalse(settingsScreen.contains("settings_focus_mode_test_item"))
        assertFalse(settingsScreen.contains("settings_daily_dhikr_test_item"))
        assertFalse(settingsScreen.contains("settings_radio_item"))
        assertFalse(settingsScreen.contains("settings_quran_random_item"))
    }

    @Test
    fun `manifest has pack download permissions and zero external browser intents`() {
        val manifest = filePath("AndroidManifest.xml").readText()
        assertTrue("INTERNET permission required for content packs", manifest.contains("android.permission.INTERNET"))
        assertTrue("ACCESS_NETWORK_STATE required for Wi-Fi-only pack checks", manifest.contains("android.permission.ACCESS_NETWORK_STATE"))
        filePath("java").walkTopDown().filter { it.extension == "kt" }.forEach { file ->
            val src = file.readText()
            assertFalse("External ACTION_VIEW found in ${file.name}", src.contains("Intent.ACTION_VIEW"))
            assertFalse("CustomTabsIntent found in ${file.name}", src.contains("CustomTabsIntent"))
            assertFalse(
                "WebView usage found in ${file.name}",
                src.contains("android.webkit.WebView") || src.contains("WebView(")
            )
            assertFalse("play.google found in ${file.name}", src.contains("play.google"))
        }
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
            "java/com/logicart/sakinah/core/notifications/PrayerAlarmReceiver.kt"
        ).forEach { rel ->
            val src = filePath(rel).readText()
            assertFalse("Direct ShortAudioPlayer found in $rel", src.contains("ShortAudioPlayer"))
        }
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
    fun `phase 29 removed references are absent from main sources`() {
        val homeScreen = filePath("java/com/logicart/sakinah/feature/home/HomeScreen.kt").readText()
        val navHost = filePath("java/com/logicart/sakinah/navigation/SakinahNavHost.kt").readText()
        assertFalse("ayah_of_day left in HomeScreen", homeScreen.contains("ayah_of_day"))
        assertFalse("ayah_of_day left in SakinahNavHost", navHost.contains("ayah_of_day"))
        assertFalse("ROUTE_RADIO left in SakinahNavHost", navHost.contains("ROUTE_RADIO"))

        val forbidden = Regex("shamarly|شمرلي|الشمرلي", RegexOption.IGNORE_CASE)
        filePath(".").walkTopDown()
            .filter { it.isFile && it.extension in setOf("kt", "xml", "json") }
            .forEach { file ->
                val text = file.readText()
                assertFalse("Forbidden reference in ${file.path}", forbidden.containsMatchIn(text))
            }
    }

    @Test
    fun `phase 30 intro assets, logo, and strings exist`() {
        assertTrue(filePath("assets/intro/intro_ar.txt").let { it.exists() && it.length() > 200 })
        assertTrue(filePath("assets/intro/intro_en.txt").let { it.exists() && it.length() > 200 })
        assertTrue(filePath("res/drawable/logicart_logo.png").let { it.exists() && it.length() > 1000 })
        val en = parseStrings(filePath("res/values/strings.xml"))
        val ar = parseStrings(filePath("res/values-ar/strings.xml"))
        listOf("intro_skip", "intro_continue", "intro_tap_hint", "intro_brand_tagline", "intro_logo_content_description")
            .forEach { key ->
                assertTrue("Missing EN $key", !en[key].isNullOrBlank())
                assertTrue("Missing AR $key", !ar[key].isNullOrBlank())
            }
    }

    @Test
    fun `phase 31 notification and widget resources and strings exist`() {
        val requiredLayouts = listOf(
            "res/layout/notif_ongoing_collapsed.xml",
            "res/layout/notif_ongoing_expanded.xml",
            "res/layout/widget_next_prayer.xml",
            "res/xml/widget_next_prayer_info.xml"
        )
        requiredLayouts.forEach { rel ->
            assertTrue("Missing layout/xml: $rel", filePath(rel).exists())
        }

        val requiredDrawables = listOf(
            "res/drawable/notif_bg_art.xml",
            "res/drawable/notif_bg_logic.xml",
            "res/drawable/notif_highlight_art.xml",
            "res/drawable/notif_highlight_logic.xml",
            "res/drawable/widget_chip_idle_art.xml",
            "res/drawable/widget_chip_idle_logic.xml",
            "res/drawable/widget_background_dark.xml",
            "res/drawable/widget_background_light.xml",
            "res/drawable/ornament_line.xml",
            "res/drawable/ic_prayer_fajr.xml",
            "res/drawable/ic_prayer_dhuhr.xml",
            "res/drawable/ic_prayer_asr.xml",
            "res/drawable/ic_prayer_maghrib.xml",
            "res/drawable/ic_prayer_isha.xml"
        )
        requiredDrawables.forEach { rel ->
            assertTrue("Missing drawable: $rel", filePath(rel).exists())
        }

        val en = parseStrings(filePath("res/values/strings.xml"))
        val ar = parseStrings(filePath("res/values-ar/strings.xml"))
        assertFalse("Duplicate key ongoing_prayers_next_format should be removed (EN)", en.containsKey("ongoing_prayers_next_format"))
        assertFalse("Duplicate key ongoing_prayers_next_format should be removed (AR)", ar.containsKey("ongoing_prayers_next_format"))

        listOf(
            "prayer_next_label",
            "prayer_remaining_label",
            "prayer_tap_to_open",
            "prayer_time_arrived",
            "notif_ongoing_brand_header",
            "ongoing_prayers_title"
        ).forEach { key ->
            assertTrue("Missing EN $key", !en[key].isNullOrBlank())
            assertTrue("Missing AR $key", !ar[key].isNullOrBlank())
        }

        val notifierSource = filePath("java/com/logicart/sakinah/core/notifications/OngoingPrayersNotifier.kt").readText()
        assertFalse("BigTextStyle must not be used in OngoingPrayersNotifier", notifierSource.contains("BigTextStyle"))
    }

    @Test
    fun `phase 33 pre-prayer fullscreen manifest, channel, helper, and strings exist`() {
        val manifest = filePath("AndroidManifest.xml").readText()
        assertTrue("USE_FULL_SCREEN_INTENT missing", manifest.contains("USE_FULL_SCREEN_INTENT"))
        val activityBlock = manifest.substringAfter("PrePrayerReminderActivity").substringBefore("/>")
        assertTrue("showWhenLocked missing", activityBlock.contains("android:showWhenLocked=\"true\""))
        assertTrue("turnScreenOn missing", activityBlock.contains("android:turnScreenOn=\"true\""))
        assertTrue("launchMode singleTask missing", activityBlock.contains("android:launchMode=\"singleTask\""))
        assertTrue("exported false missing", activityBlock.contains("android:exported=\"false\""))

        val channels = filePath("java/com/logicart/sakinah/core/notifications/NotificationChannels.kt").readText()
        assertTrue("pre_prayer_fullscreen channel missing", channels.contains("pre_prayer_fullscreen"))

        assertTrue(
            "FullScreenIntentHelper missing",
            filePath("java/com/logicart/sakinah/core/notifications/FullScreenIntentHelper.kt").exists()
        )

        val en = parseStrings(filePath("res/values/strings.xml"))
        val ar = parseStrings(filePath("res/values-ar/strings.xml"))
        listOf(
            "settings_reliability_auto_show_reminder_title",
            "settings_reliability_auto_show_reminder_subtitle",
            "settings_reliability_lockscreen_guidance"
        ).forEach { key ->
            assertTrue("Missing EN $key", !en[key].isNullOrBlank())
            assertTrue("Missing AR $key", !ar[key].isNullOrBlank())
        }
    }

    @Test
    fun `phase 34 pre-prayer content has localized questions and audio coordinator enforces transient focus`() {
        val content = filePath("assets/pre_prayer/content.json").readText()
        assertTrue("Fajr question_ar must reference Qiyam al-Layl", content.contains("هل صليت قيام الليل؟"))
        assertTrue("Fajr question_en must reference Qiyam al-Layl", content.contains("Have you prayed Qiyam al-Layl?"))
        assertTrue("Jumuah question_ar missing", content.contains("هل صليت الفجر؟"))

        val coordinatorSrc = filePath("java/com/logicart/sakinah/core/audio/SakinahAudioCoordinator.kt").readText()
        assertTrue("AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE missing", coordinatorSrc.contains("AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE"))
        assertTrue("AUDIOFOCUS_GAIN_TRANSIENT missing", coordinatorSrc.contains("AUDIOFOCUS_GAIN_TRANSIENT"))
        assertTrue("setWillPauseWhenDucked(false) missing", coordinatorSrc.contains("setWillPauseWhenDucked(false)"))

        val audioDir = filePath("java/com/logicart/sakinah/core/audio")
        audioDir.walkTopDown()
            .filter { it.extension == "kt" }
            .forEach { file ->
                assertFalse(
                    "AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK must not be used in ${file.name}",
                    file.readText().contains("AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK")
                )
            }
    }

    private fun parseStrings(file: File): Map<String, String> {
        val regex = Regex("""<string name="([^"]+)">(.*?)</string>""")
        return regex.findAll(file.readText())
            .associate { it.groupValues[1] to it.groupValues[2] }
    }
}
