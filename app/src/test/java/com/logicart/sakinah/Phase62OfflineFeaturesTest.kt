package com.logicart.sakinah

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.logicart.sakinah.core.data.db.CustomDhikrEntity
import com.logicart.sakinah.core.data.db.DatabaseModule
import com.logicart.sakinah.core.data.db.FastingLogEntity
import com.logicart.sakinah.core.data.db.SakinahDatabase
import com.logicart.sakinah.core.islamicinfo.IllustratedLessonsLoader
import com.logicart.sakinah.core.notifications.PeriodicDhikrScheduler
import com.logicart.sakinah.core.notifications.RamadanScheduler
import com.logicart.sakinah.core.notifications.VoluntaryFastingScheduler
import com.logicart.sakinah.core.packs.PackCatalog
import com.logicart.sakinah.core.packs.PackIds
import com.logicart.sakinah.core.packs.PackStorage
import com.logicart.sakinah.core.prayer.PrayerTimesData
import com.logicart.sakinah.core.quran.TafseerLoader
import com.logicart.sakinah.core.quran.TafseerSource
import com.logicart.sakinah.core.utils.IslamicDateHelper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.BufferedReader
import java.io.File
import java.io.StringReader
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Phase62OfflineFeaturesTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    private val zone: ZoneId = ZoneId.of("UTC")

    private val projectRoot: File by lazy {
        var dir: File? = File(System.getProperty("user.dir") ?: ".")
        while (dir != null && !File(dir, "app/src/main").exists()) {
            dir = dir.parentFile
        }
        dir ?: File(".")
    }

    private fun packsDir(): File = File(projectRoot, "packs")

    @Before
    fun setUp() {
        TafseerLoader.invalidateCache()
        PackStorage.deletePack(context, PackIds.TAFSEER_SADI)
        PackStorage.deletePack(context, PackIds.TAFSEER_IBN_KATHIR)
    }

    @After
    fun tearDown() {
        TafseerLoader.invalidateCache()
        PackStorage.deletePack(context, PackIds.TAFSEER_SADI)
        PackStorage.deletePack(context, PackIds.TAFSEER_IBN_KATHIR)
    }

    @Test
    fun `room v3 database supports custom dhikr CRUD and fasting log queries`() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, SakinahDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dhikrDao = db.customDhikrDao()
            val id1 = dhikrDao.insert(
                CustomDhikrEntity(arabicText = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ", targetCount = 100, note = "صباحاً")
            )
            val id2 = dhikrDao.insert(
                CustomDhikrEntity(arabicText = "أَسْتَغْفِرُ اللَّهَ وَأَتُوبُ إِلَيْهِ", targetCount = 33, note = "")
            )
            assertEquals(2, dhikrDao.count())
            val firstLoaded = dhikrDao.getById(id1)
            assertNotNull(firstLoaded)
            assertEquals(100, firstLoaded?.targetCount)

            dhikrDao.update(firstLoaded!!.copy(targetCount = 50, note = "مساءً"))
            assertEquals(50, dhikrDao.getById(id1)?.targetCount)
            assertEquals("مساءً", dhikrDao.getById(id1)?.note)

            dhikrDao.deleteById(id2)
            assertEquals(1, dhikrDao.count())
            assertNull(dhikrDao.getById(id2))
            assertEquals(1, dhikrDao.observeAll().first().size)

            val fastingDao = db.fastingLogDao()
            fastingDao.upsert(
                FastingLogEntity(
                    date = "2026-04-06",
                    hijriDate = "18 شوال 1447",
                    hijriYear = 1447,
                    hijriMonth = 10,
                    type = FastingLogEntity.TYPE_VOLUNTARY,
                    note = "Monday"
                )
            )
            fastingDao.upsert(
                FastingLogEntity(
                    date = "2026-04-07",
                    hijriDate = "19 شوال 1447",
                    hijriYear = 1447,
                    hijriMonth = 10,
                    type = FastingLogEntity.TYPE_QADA,
                    note = "Qada day 1"
                )
            )
            fastingDao.upsert(
                FastingLogEntity(
                    date = "2026-04-08",
                    hijriDate = "20 شوال 1447",
                    hijriYear = 1447,
                    hijriMonth = 10,
                    type = FastingLogEntity.TYPE_QADA,
                    note = "Qada day 2"
                )
            )

            assertEquals(3, fastingDao.getAll().size)
            assertEquals(2, fastingDao.observeCountByType(FastingLogEntity.TYPE_QADA).first())
            assertEquals(2, fastingDao.observeCountByTypeAndYear(FastingLogEntity.TYPE_QADA, 1447).first())
            assertEquals(1, fastingDao.observeCountByType(FastingLogEntity.TYPE_VOLUNTARY).first())

            fastingDao.delete("2026-04-07", FastingLogEntity.TYPE_QADA)
            assertEquals(1, fastingDao.observeCountByType(FastingLogEntity.TYPE_QADA).first())
            assertNull(fastingDao.getOne("2026-04-07", FastingLogEntity.TYPE_QADA))
            assertNotNull(fastingDao.getOne("2026-04-06", FastingLogEntity.TYPE_VOLUNTARY))
        } finally {
            db.close()
        }
    }

    @Test
    fun `migration 2 to 3 creates custom_adhkar and fasting_log tables`() {
        val dbName = "migration_2_3_test.db"
        context.deleteDatabase(dbName)
        val callback = object : SupportSQLiteOpenHelper.Callback(2) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                // Minimal v2 placeholder table
                db.execSQL("CREATE TABLE IF NOT EXISTS `athkar_progress` (`categoryId` TEXT NOT NULL, `itemId` TEXT NOT NULL, `count` INTEGER NOT NULL, PRIMARY KEY(`categoryId`, `itemId`))")
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(callback)
                .build()
        )
        try {
            val sqlDb = helper.writableDatabase
            DatabaseModule.MIGRATION_2_3.migrate(sqlDb)

            sqlDb.execSQL(
                "INSERT INTO `custom_adhkar` (`arabicText`, `targetCount`, `note`, `createdAt`) VALUES ('الحمد لله', 33, '', 1000)"
            )
            sqlDb.execSQL(
                "INSERT INTO `fasting_log` (`date`, `hijriDate`, `hijriYear`, `hijriMonth`, `type`, `note`, `loggedAt`) VALUES ('2026-04-01', '13 شوال 1447', 1447, 10, 'QADA', '', 2000)"
            )
            sqlDb.query("SELECT COUNT(*) FROM `custom_adhkar`").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(1, c.getInt(0))
            }
            sqlDb.query("SELECT COUNT(*) FROM `fasting_log`").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(1, c.getInt(0))
            }
        } finally {
            helper.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun `periodic dhikr scheduler computes active window, next trigger, and snooze accurately`() {
        val date = LocalDate.of(2026, 6, 15)
        fun millis(h: Int, m: Int): Long = ZonedDateTime.of(date.atTime(h, m), zone).toInstant().toEpochMilli()

        assertFalse(PeriodicDhikrScheduler.isWithinActiveWindow(millis(6, 59), zone, 8, 22))
        assertTrue(PeriodicDhikrScheduler.isWithinActiveWindow(millis(8, 0), zone, 8, 22))
        assertTrue(PeriodicDhikrScheduler.isWithinActiveWindow(millis(15, 30), zone, 8, 22))
        assertTrue(PeriodicDhikrScheduler.isWithinActiveWindow(millis(22, 0), zone, 8, 22))
        assertFalse(PeriodicDhikrScheduler.isWithinActiveWindow(millis(22, 1), zone, 8, 22))

        // Before window -> today at startHour
        assertEquals(
            millis(8, 0),
            PeriodicDhikrScheduler.findNextTriggerMillis(millis(6, 15), zone, intervalMinutes = 60, startHour = 8, endHour = 22)
        )
        // Inside window -> now + interval
        assertEquals(
            millis(11, 30),
            PeriodicDhikrScheduler.findNextTriggerMillis(millis(10, 45), zone, intervalMinutes = 45, startHour = 8, endHour = 22)
        )
        // Near end where now + interval passes endHour -> tomorrow at startHour
        val tomorrowStart = ZonedDateTime.of(date.plusDays(1).atTime(8, 0), zone).toInstant().toEpochMilli()
        assertEquals(
            tomorrowStart,
            PeriodicDhikrScheduler.findNextTriggerMillis(millis(21, 30), zone, intervalMinutes = 60, startHour = 8, endHour = 22)
        )
        // After endHour -> tomorrow at startHour
        assertEquals(
            tomorrowStart,
            PeriodicDhikrScheduler.findNextTriggerMillis(millis(23, 0), zone, intervalMinutes = 30, startHour = 8, endHour = 22)
        )

        // Snooze clamps to [5, 60] minutes
        val base = millis(12, 0)
        assertEquals(base + 15 * 60_000L, PeriodicDhikrScheduler.computeSnoozeMillis(base, 15))
        assertEquals(base + 5 * 60_000L, PeriodicDhikrScheduler.computeSnoozeMillis(base, 1))
        assertEquals(base + 60 * 60_000L, PeriodicDhikrScheduler.computeSnoozeMillis(base, 180))
    }

    @Test
    fun `tajweed basics category exists in info json with verbatim uthmani quran verses`() {
        val json = Json { ignoreUnknownKeys = true }
        val infoText = context.assets.open("islamic_info/info.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        val infoObj = json.parseToJsonElement(infoText).jsonObject
        val categories = infoObj["categories"]!!.jsonArray
        assertTrue("Expected at least 14 islamic_info categories", categories.size >= 14)

        val tajweed = categories.map { it.jsonObject }.firstOrNull {
            it["id"]?.jsonPrimitive?.content == "tajweed_basics"
        }
        assertNotNull("tajweed_basics category missing in info.json", tajweed)
        assertEquals("mic", tajweed!!["icon"]?.jsonPrimitive?.content)
        val articles = tajweed["articles"]!!.jsonArray
        assertTrue("Expected >= 8 tajweed lessons", articles.size >= 8)

        val quranText = context.assets.open("quran/quran.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        val surahs = json.parseToJsonElement(quranText).jsonArray
        val corpus = buildString {
            for (s in surahs) {
                for (v in s.jsonObject["verses"]!!.jsonArray) {
                    append(v.jsonObject["text"]!!.jsonPrimitive.content)
                    append('\n')
                }
            }
        }

        val quoteRegex = Regex("﴿([^﴾]+)﴾")
        var checkedQuotes = 0
        for (a in articles) {
            val obj = a.jsonObject
            assertTrue(obj["title_ar"]!!.jsonPrimitive.content.isNotBlank())
            assertTrue(obj["title_en"]!!.jsonPrimitive.content.isNotBlank())
            val bodyAr = obj["body_ar"]!!.jsonPrimitive.content
            assertTrue(bodyAr.isNotBlank())
            assertTrue(obj["body_en"]!!.jsonPrimitive.content.isNotBlank())
            for (m in quoteRegex.findAll(bodyAr)) {
                val snippet = m.groupValues[1].trim()
                assertTrue("Tajweed quote not found verbatim in quran.json: $snippet", corpus.contains(snippet))
                checkedQuotes++
            }
        }
        assertTrue("Expected verbatim Quran quotes in tajweed_basics", checkedQuotes >= 15)
    }

    @Test
    fun `illustrated lessons load wudu prayer umrah with valid drawable resources`() {
        val lessons = IllustratedLessonsLoader.loadAll(context)
        assertEquals(3, lessons.size)

        val expectedSteps = mapOf("wudu" to 6, "prayer" to 6, "umrah" to 5)
        expectedSteps.forEach { (id, expectedCount) ->
            val lesson = IllustratedLessonsLoader.getLesson(context, id)
            assertNotNull("Missing illustrated lesson: $id", lesson)
            assertEquals("Step count mismatch for $id", expectedCount, lesson!!.steps.size)
            assertTrue(lesson.titleAr.isNotBlank())
            assertTrue(lesson.titleEn.isNotBlank())
            lesson.steps.forEach { step ->
                assertTrue(step.titleAr.isNotBlank())
                assertTrue(step.titleEn.isNotBlank())
                assertTrue(step.descriptionAr.isNotBlank())
                assertTrue(step.descriptionEn.isNotBlank())
                val resId = context.resources.getIdentifier(step.illustrationResName, "drawable", context.packageName)
                assertTrue(
                    "Missing drawable resource ${step.illustrationResName} for $id step ${step.stepNumber}",
                    resId != 0
                )
            }
        }
    }

    @Test
    fun `ramadan suhoor and iftar alerts and qada reminder compute accurate times`() {
        val ramadanDay = IslamicDateHelper.getRamadanDays(1447).first().gregorianDate
        val times = PrayerTimesData(
            date = ramadanDay,
            fajr = ramadanDay.atTime(5, 0),
            sunrise = ramadanDay.atTime(6, 20),
            dhuhr = ramadanDay.atTime(12, 10),
            asr = ramadanDay.atTime(15, 30),
            maghrib = ramadanDay.atTime(18, 0),
            isha = ramadanDay.atTime(19, 20)
        )

        val events = RamadanScheduler.computeDayEventTimes(
            times = times,
            imsakMinutesBefore = 15,
            qiyamAfterIshaMinutes = 30,
            suhoorMinutesBefore = 30,
            iftarAlertMinutesBefore = 10
        )
        assertEquals(ramadanDay.atTime(4, 30), events[RamadanScheduler.RamadanEventType.SUHOOR_ALERT])
        assertEquals(ramadanDay.atTime(17, 50), events[RamadanScheduler.RamadanEventType.IFTAR_ALERT])

        // Default config keeps suhoor/iftar alerts off so legacy behavior is untouched
        val disabledConfig = RamadanScheduler.RamadanScheduleConfig(
            auto = true,
            manualForce = false,
            hijriOffset = 0,
            imsakEnabled = false,
            imsakMinutesBefore = 15,
            iftarEnabled = false,
            qiyamEnabled = false,
            qiyamAfterIshaMinutes = 30
        )
        assertTrue(
            RamadanScheduler.computeTriggers(
                today = ramadanDay,
                now = ramadanDay.atTime(2, 0),
                zone = zone,
                timesProvider = { times },
                config = disabledConfig,
                horizonDays = 1
            ).isEmpty()
        )

        val enabledConfig = disabledConfig.copy(
            suhoorAlertEnabled = true,
            suhoorMinutesBefore = 45,
            iftarAlertEnabled = true,
            iftarAlertMinutesBefore = 15
        )
        val triggers = RamadanScheduler.computeTriggers(
            today = ramadanDay,
            now = ramadanDay.atTime(2, 0),
            zone = zone,
            timesProvider = { times },
            config = enabledConfig,
            horizonDays = 1
        )
        assertEquals(
            setOf(RamadanScheduler.RamadanEventType.SUHOOR_ALERT, RamadanScheduler.RamadanEventType.IFTAR_ALERT),
            triggers.map { it.event }.toSet()
        )
        val suhoorTrigger = triggers.first { it.event == RamadanScheduler.RamadanEventType.SUHOOR_ALERT }
        assertEquals(ramadanDay.atTime(4, 15).atZone(zone).toInstant().toEpochMilli(), suhoorTrigger.triggerMillis)
        val iftarTrigger = triggers.first { it.event == RamadanScheduler.RamadanEventType.IFTAR_ALERT }
        assertEquals(ramadanDay.atTime(17, 45).atZone(zone).toInstant().toEpochMilli(), iftarTrigger.triggerMillis)

        // Qada reminder: Monday 2026-06-15 at 10:00 asking for Monday 09:00 -> next Monday (2026-06-22)
        val monday10 = LocalDateTime.of(2026, 6, 15, 10, 0)
        assertEquals(DayOfWeek.MONDAY, monday10.dayOfWeek)
        val nextMonday = VoluntaryFastingScheduler.computeNextQadaTriggerMillis(
            now = monday10,
            zone = zone,
            dayOfWeek = DayOfWeek.MONDAY.value,
            hour = 9,
            minute = 0
        )
        assertEquals(
            LocalDateTime.of(2026, 6, 22, 9, 0).atZone(zone).toInstant().toEpochMilli(),
            nextMonday
        )
        // Same day before target time -> today
        val sameDay = VoluntaryFastingScheduler.computeNextQadaTriggerMillis(
            now = LocalDateTime.of(2026, 6, 15, 7, 30),
            zone = zone,
            dayOfWeek = DayOfWeek.MONDAY.value,
            hour = 9,
            minute = 0
        )
        assertEquals(
            LocalDateTime.of(2026, 6, 15, 9, 0).atZone(zone).toInstant().toEpochMilli(),
            sameDay
        )
    }

    @Test
    fun `tafseer loader streaming parser and sadi pack switching work offline`() {
        // Streaming parser handles Arabic UTF-8, escaped quotes/newlines, and deduplication
        val sampleJson = """{"1:1":"تفسير \"مُبسّط\"\nسطر ثان","1:2":"تفسير \"مُبسّط\"\nسطر ثان","2:255":"آية الكرسي"}"""
        val parsed = TafseerLoader.parseFlatJsonStringMap(BufferedReader(StringReader(sampleJson)))
        assertEquals(3, parsed.size)
        assertEquals("تفسير \"مُبسّط\"\nسطر ثان", parsed["1:1"])
        assertEquals("آية الكرسي", parsed["2:255"])
        assertTrue("Identical entries should share interned String instance", parsed["1:1"] === parsed["1:2"])

        // Uninstalled packs report unavailable safely
        assertFalse(TafseerLoader.isTafseerAvailable(context, TafseerSource.SADI))
        assertFalse(TafseerLoader.isTafseerAvailable(context, TafseerSource.IBN_KATHIR))
        assertNull(TafseerLoader.getTafseer(context, 1, 1, TafseerSource.SADI))

        // Install real tafseer_sadi.zip pack and verify live lookup
        val sadiSpec = PackCatalog.byId(PackIds.TAFSEER_SADI)!!
        val tmpZip = tempFolder.newFile("tafseer_sadi.zip").also {
            File(packsDir(), "tafseer_sadi.zip").copyTo(it, overwrite = true)
        }
        assertTrue(PackStorage.installZip(context, PackIds.TAFSEER_SADI, tmpZip, sadiSpec.defaultSha256))
        TafseerLoader.invalidateCache()

        assertTrue(TafseerLoader.isTafseerAvailable(context, TafseerSource.SADI))
        val fatihah1 = TafseerLoader.getTafseer(context, 1, 1, TafseerSource.SADI)
        assertFalse("Tafsir al-Sa'di 1:1 should be non-blank", fatihah1.isNullOrBlank())
        assertTrue("Expected > 6000 Sa'di entries", TafseerLoader.getCount(context, TafseerSource.SADI) > 6000)
    }
}
