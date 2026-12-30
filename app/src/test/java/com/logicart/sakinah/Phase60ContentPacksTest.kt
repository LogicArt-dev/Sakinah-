package com.logicart.sakinah

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.logicart.sakinah.core.audio.MuezzinRegistry
import com.logicart.sakinah.core.audio.RuqyahPlayerService
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.hadith.HadithLoader
import com.logicart.sakinah.core.packs.ManifestCache
import com.logicart.sakinah.core.packs.ManifestUrls
import com.logicart.sakinah.core.packs.PackAutoDownloader
import com.logicart.sakinah.core.packs.PackCatalog
import com.logicart.sakinah.core.packs.PackError
import com.logicart.sakinah.core.packs.PackIds
import com.logicart.sakinah.core.packs.PackManager
import com.logicart.sakinah.core.packs.PackState
import com.logicart.sakinah.core.packs.PackStorage
import com.logicart.sakinah.core.packs.PackVerifier
import com.logicart.sakinah.core.packs.toMessageRes
import com.logicart.sakinah.core.quran.TafseerLoader
import com.logicart.sakinah.core.ruqyah.RuqyahTextLoader
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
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
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Phase60ContentPacksTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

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
        if (!WorkManager.isInitialized()) {
            WorkManager.initialize(
                context,
                Configuration.Builder().build()
            )
        }
        cleanAllPackState()
    }

    @After
    fun tearDown() {
        cleanAllPackState()
    }

    private fun cleanAllPackState() {
        PackCatalog.ALL_IDS.forEach { packId ->
            PackStorage.deletePack(context, packId)
            HadithLoader.invalidateForPack(packId)
        }
        TafseerLoader.invalidateCache()
        ManifestCache.clear(context)
        PackStorage.packsRoot(context).deleteRecursively()
    }

    private fun createDummyZip(entryName: String, content: ByteArray): File {
        val zipFile = tempFolder.newFile("test_${System.nanoTime()}.zip")
        ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
            zos.putNextEntry(ZipEntry(entryName))
            zos.write(content)
            zos.closeEntry()
        }
        return zipFile
    }

    @Test
    fun `real packs manifest and all 10 pack zips exist, match catalog sha256 and sizes, and extract cleanly`() {
        val dir = packsDir()
        assertTrue("packs directory missing", dir.exists() && dir.isDirectory)

        val manifestFile = File(dir, "manifest.json")
        assertTrue("packs/manifest.json missing", manifestFile.exists())
        val manifest = ManifestCache.parseManifestJson(manifestFile.readText())
        assertEquals(ManifestUrls.BASE_URL, manifest.baseUrl)
        assertEquals(10, manifest.packs.size)
        assertEquals(PackCatalog.ALL_IDS.toSet(), manifest.packs.map { it.id }.toSet())

        PackCatalog.ALL.forEach { spec ->
            val zipFile = File(dir, "${spec.id}.zip")
            assertTrue("Missing pack archive ${spec.id}.zip", zipFile.exists())
            assertEquals("Size mismatch vs PackCatalog for ${spec.id}", spec.defaultSizeBytes, zipFile.length())
            val actualSha = PackVerifier.sha256(zipFile)
            assertEquals("SHA-256 mismatch vs PackCatalog for ${spec.id}", spec.defaultSha256, actualSha)

            val manifestEntry = manifest.packs.first { it.id == spec.id }
            assertEquals("Manifest size mismatch for ${spec.id}", spec.defaultSizeBytes, manifestEntry.sizeBytes)
            assertEquals("Manifest sha mismatch for ${spec.id}", spec.defaultSha256, manifestEntry.sha256)
            assertEquals("Manifest files mismatch for ${spec.id}", spec.files, manifestEntry.files)
            assertEquals("Manifest essential flag mismatch for ${spec.id}", spec.essential, manifestEntry.essential)

            // Read every zip entry stream completely to verify CRC & integrity
            val foundEntries = mutableSetOf<String>()
            ZipInputStream(zipFile.inputStream().buffered()).use { zis ->
                val buf = ByteArray(16 * 1024)
                var entry = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        foundEntries += entry.name
                        while (zis.read(buf) >= 0) {
                            // consume entire entry to verify ZIP CRC
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
            spec.files.forEach { expectedRel ->
                assertTrue("Missing entry $expectedRel in ${spec.id}.zip", expectedRel in foundEntries)
            }
        }
    }

    @Test
    fun `manifest resolveMeta falls back safely to bundled defaults`() {
        val fallback = PackCatalog.bundledFallbackManifest()
        assertEquals(10, fallback.packs.size)

        val partialManifest = ManifestCache.parseManifestJson(
            """
            {
              "version": 2,
              "base_url": "https://raw.githubusercontent.com/LogicArt-dev/Sakinah-/main/packs/",
              "packs": [
                {"id": "hadith_riyad", "version": 3, "size_bytes": 123456, "sha256": "abc"}
              ]
            }
            """.trimIndent()
        )
        val updated = PackCatalog.resolveMeta(PackIds.HADITH_RIYAD, partialManifest)!!
        assertEquals(3, updated.version)
        assertEquals(123456L, updated.sizeBytes)
        assertEquals("abc", updated.sha256)
        assertEquals(listOf("hadith/riyad.json"), updated.files)

        val missingInRemote = PackCatalog.resolveMeta(PackIds.HADITH_BUKHARI, partialManifest)!!
        assertEquals(PackCatalog.byId(PackIds.HADITH_BUKHARI)!!.defaultSha256, missingInRemote.sha256)
        assertNull(PackCatalog.resolveMeta("unknown_pack", partialManifest))
    }

    @Test
    fun `pack verifier detects matching and tampered sha256 digests`() {
        val file = tempFolder.newFile("sample.bin").apply { writeBytes("sakinah-pack-bytes".toByteArray()) }
        val expected = PackVerifier.sha256(file)
        assertEquals(64, expected.length)
        assertTrue(PackVerifier.verifySha256(file, expected.uppercase()))
        assertFalse(PackVerifier.verifySha256(file, "0".repeat(64)))
        assertFalse(PackVerifier.verifySha256(file, ""))

        file.writeBytes("tampered-bytes".toByteArray())
        assertFalse(PackVerifier.verifySha256(file, expected))
    }

    @Test
    fun `manifest cache supports 24h fresh hit, 7d stale fallback, and offline bundled fallback`() = runBlocking {
        val t0 = 1_700_000_000_000L
        ManifestCache.clear(context)

        // Fresh network fetch
        var networkCalls = 0
        val manifestJson = File(packsDir(), "manifest.json").readText()
        val res1 = ManifestCache.getManifest(context, forceRefresh = false, nowMs = t0) {
            networkCalls++
            manifestJson
        }
        assertTrue(res1.fromNetwork)
        assertFalse(res1.fromCache)
        assertEquals(1, networkCalls)

        // Within 24h -> served from fresh cache without calling fetcher
        val res2 = ManifestCache.getManifest(context, forceRefresh = false, nowMs = t0 + 12 * 3600_000L) {
            networkCalls++
            error("Should not hit network while fresh cache is valid")
        }
        assertFalse(res2.fromNetwork)
        assertTrue(res2.fromCache)
        assertEquals(1, networkCalls)

        // Between 24h and 7d when offline -> uses stale fallback cache
        val res3 = ManifestCache.getManifest(context, forceRefresh = false, nowMs = t0 + 48 * 3600_000L) {
            error("Simulated offline failure")
        }
        assertFalse(res3.fromNetwork)
        assertTrue(res3.fromCache)
        assertEquals(PackError.SERVER_ERROR, res3.error)

        // After 7d when offline -> uses bundled fallback
        val res4 = ManifestCache.getManifest(context, forceRefresh = false, nowMs = t0 + 9 * 24 * 3600_000L) {
            error("Simulated offline failure")
        }
        assertFalse(res4.fromNetwork)
        assertFalse(res4.fromCache)
        assertEquals(PackError.NO_INTERNET, res4.error)
        assertEquals(10, res4.manifest.packs.size)
    }

    @Test
    fun `pack storage rejects zip slip traversal, writes marker atomically, and deletes cleanly`() {
        val evilZip = createDummyZip("../../evil.txt", "pwned".toByteArray())
        val evilOk = PackStorage.installZip(
            context = context,
            packId = PackIds.TAFSEER_MUYASSAR,
            zipFile = evilZip,
            sha256 = "ignored"
        )
        assertFalse("ZipSlip traversal MUST be rejected", evilOk)
        assertFalse(PackStorage.isPackInstalled(context, PackIds.TAFSEER_MUYASSAR))
        assertFalse(File(context.filesDir, "evil.txt").exists())

        // Install real iftar_cannon zip and verify marker + cleanup + deletion
        val cannonZip = tempFolder.newFile("iftar.zip").also {
            File(packsDir(), "iftar_cannon.zip").copyTo(it, overwrite = true)
        }
        PackStorage.partFile(context, PackIds.IFTAR_CANNON).writeBytes(byteArrayOf(1, 2, 3))
        val cannonSpec = PackCatalog.byId(PackIds.IFTAR_CANNON)!!
        val installed = PackStorage.installZip(
            context = context,
            packId = PackIds.IFTAR_CANNON,
            zipFile = cannonZip,
            sha256 = cannonSpec.defaultSha256
        )
        assertTrue(installed)
        assertTrue(PackStorage.isPackInstalled(context, PackIds.IFTAR_CANNON))
        assertFalse("Part file should be cleaned up", PackStorage.partFile(context, PackIds.IFTAR_CANNON).exists())
        assertTrue(PackStorage.markerFile(context, PackIds.IFTAR_CANNON).exists())
        assertNotNull(PackStorage.packFile(context, PackIds.IFTAR_CANNON, "audio/iftar_cannon.mp3"))
        assertTrue(PackStorage.installedSizeBytes(context, PackIds.IFTAR_CANNON) > 100_000L)

        assertTrue(PackStorage.deletePack(context, PackIds.IFTAR_CANNON))
        assertFalse(PackStorage.isPackInstalled(context, PackIds.IFTAR_CANNON))
        assertEquals(0L, PackStorage.installedSizeBytes(context, PackIds.IFTAR_CANNON))
    }

    @Test
    fun `fresh install zero-pack mode works for essentials and degrades gracefully for optional packs`() {
        // Essential 3 muezzins & short reminders & essential Islamic modules work with ZERO packs
        assertTrue(MuezzinRegistry.isAvailable(context, MuezzinRegistry.TOBAR))
        assertTrue(MuezzinRegistry.isAvailable(context, MuezzinRegistry.RIFAAT))
        assertTrue(MuezzinRegistry.isAvailable(context, MuezzinRegistry.MINSHAWI))
        assertNotNull(MuezzinRegistry.resolveMediaSource(context, MuezzinRegistry.TOBAR))

        // Optional 6 muezzins cleanly report unavailable until ADHAN_EXTRA pack is downloaded
        assertFalse(MuezzinRegistry.isAvailable(context, MuezzinRegistry.WARDA))
        assertFalse(MuezzinRegistry.isAvailable(context, MuezzinRegistry.JAZI))
        assertFalse(MuezzinRegistry.isAvailable(context, MuezzinRegistry.ABDULBASIT))
        assertFalse(MuezzinRegistry.isAvailable(context, MuezzinRegistry.BANNA))
        assertFalse(MuezzinRegistry.isAvailable(context, MuezzinRegistry.YASSER))
        assertFalse(MuezzinRegistry.isAvailable(context, MuezzinRegistry.MANSOUR))

        // Essential audio/reminders stay inside APK assets
        val essentialReminders = listOf(
            "audio/reminders/salawat.mp3",
            "audio/reminders/prep_fajr.mp3",
            "audio/reminders/prep_dhuhr.mp3",
            "audio/reminders/prep_jumuah.mp3",
            "audio/reminders/prep_asr.mp3",
            "audio/reminders/prep_maghrib.mp3",
            "audio/reminders/prep_isha.mp3",
            "audio/reminders/prep_qiyam.mp3",
            "audio/reminders/dua_iftar.mp3",
            "audio/reminders/dua_after_adhan.mp3"
        )
        essentialReminders.forEach { rel ->
            assertTrue("Missing essential reminder asset: $rel", MuezzinRegistry.hasAsset(context, rel))
        }

        // Essential hadiths + Ruqyah written verses work immediately without packs
        assertTrue(HadithLoader.loadNawawi(context).size >= 40)
        assertTrue(HadithLoader.loadQudsi(context).size >= 40)
        assertTrue(RuqyahTextLoader.loadSections(context).isNotEmpty())

        // Migrated packs safely return null / false instead of crashing when uninstalled
        assertFalse(HadithLoader.isSourceAvailable(context, "riyad"))
        assertNull(HadithLoader.loadRiyad(context))
        assertNull(HadithLoader.loadBukhari(context))
        assertNull(HadithLoader.loadMuslim(context))
        assertNull(HadithLoader.loadAbuDawud(context))
        assertNull(HadithLoader.loadTirmidhi(context))
        assertNull(HadithLoader.loadNasai(context))
        assertNull(HadithLoader.loadIbnMajah(context))
        assertFalse(TafseerLoader.isTafseerAvailable(context))
        assertNull(TafseerLoader.getTafseer(context, 1, 1))
        RuqyahPlayerService.checkAsset(context)
        assertFalse(RuqyahPlayerService.state.value.assetAvailable)

        // Now install Tafseer + Ruqyah + Adhan Extra and verify immediate activation
        listOf(
            PackIds.TAFSEER_MUYASSAR,
            PackIds.RUQYAH_MAHER,
            PackIds.ADHAN_EXTRA
        ).forEach { packId ->
            val tmpZip = tempFolder.newFile("$packId.zip").also {
                File(packsDir(), "$packId.zip").copyTo(it, overwrite = true)
            }
            val spec = PackCatalog.byId(packId)!!
            assertTrue(PackStorage.installZip(context, packId, tmpZip, spec.defaultSha256))
        }
        TafseerLoader.invalidateCache()
        RuqyahPlayerService.checkAsset(context)

        assertTrue(TafseerLoader.isTafseerAvailable(context))
        assertFalse(TafseerLoader.getTafseer(context, 1, 1).isNullOrBlank())
        assertTrue(RuqyahPlayerService.state.value.assetAvailable)
        assertTrue(MuezzinRegistry.isAvailable(context, MuezzinRegistry.WARDA))
        assertTrue(MuezzinRegistry.isAvailable(context, MuezzinRegistry.JAZI))
        assertTrue(MuezzinRegistry.isAvailable(context, MuezzinRegistry.ABDULBASIT))
        assertTrue(MuezzinRegistry.isAvailable(context, MuezzinRegistry.MANSOUR))
        assertNotNull(MuezzinRegistry.resolveCachedFile(context, MuezzinRegistry.ABDULBASIT.assetPath, MuezzinRegistry.ABDULBASIT.cacheFileName))
    }

    @Test
    fun `settings repository pack preferences default and persist correctly`() = runTest {
        val ds = PreferenceDataStoreFactory.create { tempFolder.newFile("pack_prefs.preferences_pb") }
        val repo = SettingsRepository(ds)

        assertTrue(repo.isPackAutoDownloadEnabled())
        assertTrue(repo.isPackWifiOnly())
        assertFalse(repo.isPackWelcomeShown())
        assertTrue(repo.packAutoDownloadEnabled.first())
        assertTrue(repo.packWifiOnly.first())
        assertFalse(repo.packWelcomeShown.first())

        repo.setPackAutoDownloadEnabled(false)
        repo.setPackWifiOnly(false)
        repo.setPackWelcomeShown(true)

        assertFalse(repo.isPackAutoDownloadEnabled())
        assertFalse(repo.isPackWifiOnly())
        assertTrue(repo.isPackWelcomeShown())
    }

    @Test
    fun `pack manager workmanager constraints honor wifiOnly and auto downloader respects preferences`() = runTest {
        val packManager = PackManager(context)
        val wm = WorkManager.getInstance(context)

        // Wi-Fi only -> NetworkType.UNMETERED
        packManager.enqueueDownload(PackIds.HADITH_RIYAD, wifiOnly = true, existingPolicy = ExistingWorkPolicy.REPLACE)
        val infosWifi = wm.getWorkInfosForUniqueWork(PackManager.uniqueWorkName(PackIds.HADITH_RIYAD)).get()
        assertEquals(1, infosWifi.size)
        assertEquals(WorkInfo.State.ENQUEUED, infosWifi.first().state)
        assertEquals(NetworkType.UNMETERED, infosWifi.first().constraints.requiredNetworkType)
        assertEquals(PackState.Queued, packManager.states.value[PackIds.HADITH_RIYAD])

        // Any network -> NetworkType.CONNECTED
        packManager.enqueueDownload(PackIds.TAFSEER_MUYASSAR, wifiOnly = false, existingPolicy = ExistingWorkPolicy.REPLACE)
        val infosAny = wm.getWorkInfosForUniqueWork(PackManager.uniqueWorkName(PackIds.TAFSEER_MUYASSAR)).get()
        assertEquals(1, infosAny.size)
        assertEquals(NetworkType.CONNECTED, infosAny.first().constraints.requiredNetworkType)

        // Cancel restores NotInstalled
        packManager.cancelDownload(PackIds.HADITH_RIYAD)
        val infosCancelled = wm.getWorkInfosForUniqueWork(PackManager.uniqueWorkName(PackIds.HADITH_RIYAD)).get()
        assertEquals(WorkInfo.State.CANCELLED, infosCancelled.first().state)
        assertEquals(PackState.NotInstalled, packManager.states.value[PackIds.HADITH_RIYAD])

        // PackAutoDownloader with autoDownload = false enqueues nothing
        val ds = PreferenceDataStoreFactory.create { tempFolder.newFile("auto_dl_prefs.preferences_pb") }
        val repo = SettingsRepository(ds)
        val autoDownloader = PackAutoDownloader(context, repo, packManager)
        repo.setPackAutoDownloadEnabled(false)
        autoDownloader.cancelAll()
        autoDownloader.checkAndAutoDownload()
        assertFalse(packManager.hasActiveDownloads())

        // PackAutoDownloader with autoDownload = true enqueues all 5 essential packs
        repo.setPackAutoDownloadEnabled(true)
        autoDownloader.checkAndAutoDownload()
        PackCatalog.ESSENTIAL_IDS.forEach { essentialId ->
            val state = packManager.states.value[essentialId]
            assertTrue("Essential $essentialId should be queued", state is PackState.Queued)
        }
        autoDownloader.cancelAll()
    }

    @Test
    fun `all pack errors map to valid localized strings and gradle configures ABI filters`() {
        PackError.entries.forEach { error ->
            assertTrue(context.getString(error.toMessageRes()).isNotBlank())
        }
        val gradle = File(projectRoot, "app/build.gradle.kts").readText()
        assertTrue("abiFilters missing", gradle.contains("abiFilters"))
        assertTrue("arm64-v8a missing", gradle.contains("\"arm64-v8a\""))
        assertTrue("armeabi-v7a missing", gradle.contains("\"armeabi-v7a\""))
    }
}
