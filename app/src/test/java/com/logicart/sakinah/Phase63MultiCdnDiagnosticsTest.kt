package com.logicart.sakinah

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkManager
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.packs.CdnDownloadConnection
import com.logicart.sakinah.core.packs.CdnProbeResult
import com.logicart.sakinah.core.packs.DiagnosticLogger
import com.logicart.sakinah.core.packs.DownloadStepOutcome
import com.logicart.sakinah.core.packs.ManifestCache
import com.logicart.sakinah.core.packs.ManifestCacheStatus
import com.logicart.sakinah.core.packs.ManifestHttpException
import com.logicart.sakinah.core.packs.ManifestUrls
import com.logicart.sakinah.core.packs.PackAutoDownloader
import com.logicart.sakinah.core.packs.PackCatalog
import com.logicart.sakinah.core.packs.PackDownloadWorker
import com.logicart.sakinah.core.packs.PackError
import com.logicart.sakinah.core.packs.PackIds
import com.logicart.sakinah.core.packs.PackManager
import com.logicart.sakinah.core.packs.PackStorage
import com.logicart.sakinah.core.packs.PackVerifier
import com.logicart.sakinah.core.packs.toMessageRes
import com.logicart.sakinah.feature.settings.CdnCheckStatus
import com.logicart.sakinah.feature.settings.PackDiagnosticsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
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
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Phase63MultiCdnDiagnosticsTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val testDispatcher = StandardTestDispatcher()

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    private val projectRoot: File by lazy {
        var dir: File? = File(System.getProperty("user.dir") ?: ".")
        while (dir != null && !File(dir, "app/src/main").exists()) {
            dir = dir.parentFile
        }
        dir ?: File(".")
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        if (!WorkManager.isInitialized()) {
            WorkManager.initialize(context, Configuration.Builder().build())
        }
        DiagnosticLogger.clear()
        ManifestCache.clear(context)
        PackStorage.deleteAllPacks(context)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        DiagnosticLogger.clear()
        ManifestCache.clear(context)
        PackStorage.deleteAllPacks(context)
    }

    @Test
    fun `ManifestUrls generates all 4 valid CDN endpoints with branch substitution`() {
        assertEquals(4, ManifestUrls.manifestUrlCount())
        assertEquals(4, ManifestUrls.packUrlCount())
        assertEquals("jsDelivr", ManifestUrls.cdnName(0))
        assertEquals("GitHub Raw", ManifestUrls.cdnName(1))
        assertEquals("Statically", ManifestUrls.cdnName(2))
        assertEquals("GitHack", ManifestUrls.cdnName(3))

        assertEquals("LogicArt-dev/Sakinah-", ManifestUrls.REPO)
        val b = ManifestUrls.BRANCH
        assertEquals("https://cdn.jsdelivr.net/gh/LogicArt-dev/Sakinah-@$b/packs/manifest.json", ManifestUrls.manifestUrl(0))
        assertEquals("https://raw.githubusercontent.com/LogicArt-dev/Sakinah-/$b/packs/manifest.json", ManifestUrls.manifestUrl(1))
        assertEquals("https://cdn.statically.io/gh/LogicArt-dev/Sakinah-@$b/packs/manifest.json", ManifestUrls.manifestUrl(2))
        assertEquals("https://raw.githack.com/LogicArt-dev/Sakinah-/$b/packs/manifest.json", ManifestUrls.manifestUrl(3))

        assertEquals(ManifestUrls.manifestUrl(0), ManifestUrls.MANIFEST_URL)
        assertEquals(ManifestUrls.packUrl("hadith_riyad", 0), ManifestUrls.packUrl("hadith_riyad"))
        assertTrue(ManifestUrls.packUrl("hadith_riyad", 1).contains("LogicArt-dev/Sakinah-/"))
        assertTrue(ManifestUrls.packUrl("hadith_riyad", 2).contains("LogicArt-dev/Sakinah-@"))
        assertTrue(ManifestUrls.packUrl("hadith_riyad", 3).contains("LogicArt-dev/Sakinah-/"))
    }

    @Test
    fun `ManifestCache falls back across CDNs and classifies 404, corrupt, and network failures`() = runTest {
        val validManifest = File(projectRoot, "packs/manifest.json").readText()
        val t0 = 1_750_000_000_000L

        // CDN#0 fails with 404, CDN#1 succeeds
        val triedUrls = mutableListOf<String>()
        val fallbackOk = ManifestCache.getManifest(context, forceRefresh = true, nowMs = t0) { url ->
            triedUrls.add(url)
            if (url == ManifestUrls.manifestUrl(0)) {
                throw ManifestHttpException(404, "Not found")
            }
            validManifest
        }
        assertTrue(fallbackOk.fromNetwork)
        assertEquals(1, fallbackOk.sourceCdnIndex)
        assertEquals(2, triedUrls.size)
        assertEquals(10, fallbackOk.manifest.packs.size)
        assertEquals(ManifestCacheStatus.FRESH, ManifestCache.readCacheInfo(context, t0 + 1000L).status)

        // Clear cache -> all 4 return 404 -> PACKS_NOT_FOUND_GITHUB
        ManifestCache.clear(context)
        assertEquals(ManifestCacheStatus.NONE, ManifestCache.readCacheInfo(context, t0).status)
        val all404 = ManifestCache.getManifest(context, forceRefresh = true, nowMs = t0) {
            throw ManifestHttpException(404, "Not found")
        }
        assertFalse(all404.fromNetwork)
        assertEquals(PackError.PACKS_NOT_FOUND_GITHUB, all404.detailedError)

        // All 4 return empty/corrupt manifest -> MANIFEST_CORRUPT
        val corrupt = ManifestCache.getManifest(context, forceRefresh = true, nowMs = t0) {
            """{"version":1,"packs":[]}"""
        }
        assertFalse(corrupt.fromNetwork)
        assertEquals(PackError.MANIFEST_CORRUPT, corrupt.detailedError)

        // All 4 fail with IO error -> ALL_CDNS_FAILED
        val netFail = ManifestCache.getManifest(context, forceRefresh = true, nowMs = t0) {
            throw IOException("Connection reset")
        }
        assertFalse(netFail.fromNetwork)
        assertEquals(PackError.ALL_CDNS_FAILED, netFail.detailedError)

        // Also verify enriched schema fields parsed cleanly
        assertEquals(1, fallbackOk.manifest.schemaVersion)
        val riyadEntry = fallbackOk.manifest.packs.first { it.id == PackIds.HADITH_RIYAD }
        assertEquals("1.0.0", riyadEntry.version)
        assertEquals("رياض الصالحين", riyadEntry.displayTitleAr())
        assertEquals("hadith", riyadEntry.category)
        assertEquals(1, riyadEntry.versionCode())

        // HTTPS same-host downgrade protection in redirect resolver
        assertEquals(
            "https://cdn.statically.io/gh/LogicArt-dev/Sakinah-@main/packs/manifest.json",
            ManifestCache.resolveRedirectUrl(
                "https://cdn.statically.io/gh/LogicArt-dev/Sakinah-/main/packs/manifest.json",
                "http://cdn.statically.io/gh/LogicArt-dev/Sakinah-@main/packs/manifest.json"
            )
        )
    }

    @Test
    fun `DiagnosticLogger caps buffer at 100 events and returns newest first`() {
        repeat(125) { i ->
            DiagnosticLogger.log("TEST", "event_$i", timestampMs = 1000L + i)
        }
        assertEquals(DiagnosticLogger.MAX_EVENTS, DiagnosticLogger.size())
        val recent20 = DiagnosticLogger.recent(20)
        assertEquals(20, recent20.size)
        assertEquals("event_124", recent20.first().message)
        assertEquals("event_105", recent20.last().message)
        assertTrue(DiagnosticLogger.formatForClipboard().contains("event_124"))

        DiagnosticLogger.clear()
        assertEquals(0, DiagnosticLogger.size())
        assertTrue(DiagnosticLogger.recent(20).isEmpty())
    }

    @Test
    fun `PackDiagnosticsViewModel tests CDN with mocked probe and clears cache`() = runTest(testDispatcher) {
        ManifestCache.save(context, PackCatalog.bundledFallbackManifest())
        val ds = PreferenceDataStoreFactory.create { tempFolder.newFile("diag_prefs.preferences_pb") }
        val repo = SettingsRepository(ds)
        val pm = PackManager(context)
        val autoDl = PackAutoDownloader(context, repo, pm)

        val vm = PackDiagnosticsViewModel(context, pm, autoDl)
        vm.setCdnProbeRunnerForTest { idx, url ->
            if (idx == 1) {
                CdnProbeResult(idx, ManifestUrls.cdnName(idx), url, true, 200, 120L, packCount = 10)
            } else {
                CdnProbeResult(idx, ManifestUrls.cdnName(idx), url, false, 404, 80L, error = "HTTP 404")
            }
        }
        advanceUntilIdle()

        vm.testAllCdns()
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(4, state.cdnRows.size)
        val cdn1 = state.cdnRows[1].status as CdnCheckStatus.Done
        assertTrue(cdn1.result.reachable)
        assertEquals(10, cdn1.result.packCount)
        val cdn0 = state.cdnRows[0].status as CdnCheckStatus.Done
        assertFalse(cdn0.result.reachable)
        assertEquals(404, cdn0.result.httpCode)

        vm.clearCache()
        advanceUntilIdle()
        assertEquals(ManifestCacheStatus.NONE, vm.uiState.value.cacheInfo.status)
    }

    @Test
    fun `PackDownloadWorker downloadFromCdns falls back cleanly and reports all-CDN failures`() {
        val meta = PackCatalog.resolveMeta(PackIds.IFTAR_CANNON, PackCatalog.bundledFallbackManifest())!!
        val payload = "mock-pack-zip-bytes".toByteArray()
        val partFile = tempFolder.newFile("iftar.part")

        fun fakeConn(code: Int, data: ByteArray = ByteArray(0)) = object : CdnDownloadConnection {
            override val responseCode: Int = code
            override val contentLengthLong: Long = data.size.toLong()
            override val inputStream: InputStream = ByteArrayInputStream(data)
            override fun disconnect() = Unit
        }

        // CDN#0 returns 404, CDN#1 returns 500, CDN#2 returns 200 with payload
        val seenUrls = mutableListOf<String>()
        val okOutcome = PackDownloadWorker.downloadFromCdns(
            meta = meta,
            partFile = partFile,
            isStoppedCheck = { false },
            onProgress = { _, _, _ -> },
            openConnection = { url, _ ->
                seenUrls.add(url)
                when (seenUrls.size) {
                    1 -> fakeConn(404)
                    2 -> fakeConn(500)
                    else -> fakeConn(200, payload)
                }
            }
        )
        assertEquals(DownloadStepOutcome.Downloaded, okOutcome)
        assertEquals(3, seenUrls.size)
        assertEquals(String(payload), partFile.readText())

        // All 4 CDNs return 404 -> PACKS_NOT_FOUND_GITHUB
        val all404 = PackDownloadWorker.downloadFromCdns(
            meta = meta,
            partFile = tempFolder.newFile("all404.part"),
            isStoppedCheck = { false },
            onProgress = { _, _, _ -> },
            openConnection = { _, _ -> fakeConn(404) }
        )
        assertEquals(DownloadStepOutcome.TransientError(PackError.PACKS_NOT_FOUND_GITHUB), all404)

        // Mixed failures -> PACK_ALL_CDNS_FAILED
        var attempt = 0
        val mixed = PackDownloadWorker.downloadFromCdns(
            meta = meta,
            partFile = tempFolder.newFile("mixed.part"),
            isStoppedCheck = { false },
            onProgress = { _, _, _ -> },
            openConnection = { _, _ ->
                attempt++
                if (attempt == 1) throw IOException("timeout") else fakeConn(503)
            }
        )
        assertEquals(DownloadStepOutcome.TransientError(PackError.PACK_ALL_CDNS_FAILED), mixed)
    }

    @Test
    fun `PackManager detects outdated installed pack version and clears after upgrade`() {
        val zipV1 = tempFolder.newFile("v1.zip")
        ZipOutputStream(FileOutputStream(zipV1)).use { zos ->
            zos.putNextEntry(ZipEntry("audio/iftar_cannon.mp3"))
            zos.write(ByteArray(128) { 1 })
            zos.closeEntry()
        }
        val sha1 = PackVerifier.sha256(zipV1)
        assertTrue(PackStorage.installZip(context, PackIds.IFTAR_CANNON, zipV1, sha1, version = 1))
        assertEquals(1, PackStorage.installedVersion(context, PackIds.IFTAR_CANNON))

        // Save manifest bumping iftar_cannon to version "2.0.0"
        val base = PackCatalog.bundledFallbackManifest()
        val bumped = base.copy(
            packs = base.packs.map { if (it.id == PackIds.IFTAR_CANNON) it.copy(version = "2.0.0") else it }
        )
        ManifestCache.save(context, bumped)

        val pm = PackManager(context)
        assertTrue(pm.isOutdated(PackIds.IFTAR_CANNON))
        assertTrue(PackIds.IFTAR_CANNON in pm.outdatedPackIds.value)

        // Upgrade to v2
        val zipV2 = tempFolder.newFile("v2.zip")
        ZipOutputStream(FileOutputStream(zipV2)).use { zos ->
            zos.putNextEntry(ZipEntry("audio/iftar_cannon.mp3"))
            zos.write(ByteArray(256) { 2 })
            zos.closeEntry()
        }
        val sha2 = PackVerifier.sha256(zipV2)
        assertTrue(PackStorage.installZip(context, PackIds.IFTAR_CANNON, zipV2, sha2, version = 2))
        pm.refreshInstalledStates()

        assertEquals(2, pm.installedVersion(PackIds.IFTAR_CANNON))
        assertFalse(pm.isOutdated(PackIds.IFTAR_CANNON))
        assertFalse(PackIds.IFTAR_CANNON in pm.outdatedPackIds.value)
    }

    @Test
    fun `static checks confirm multi-CDN templates, zero hardcoded pack URLs, diagnostics route, and error strings`() {
        val packsCodeDir = File(projectRoot, "app/src/main/java/com/logicart/sakinah/core/packs")
        val urlRegex = Regex("https?://")
        packsCodeDir.walkTopDown()
            .filter { it.isFile && it.extension == "kt" && it.name != "ManifestUrls.kt" }
            .forEach { file ->
                assertFalse("Hardcoded URL found outside ManifestUrls.kt in ${file.name}", urlRegex.containsMatchIn(file.readText()))
            }

        val navHost = File(projectRoot, "app/src/main/java/com/logicart/sakinah/navigation/SakinahNavHost.kt").readText()
        assertTrue("ROUTE_PACK_DIAGNOSTICS missing", navHost.contains("ROUTE_PACK_DIAGNOSTICS"))
        assertTrue("pack_diagnostics route missing", navHost.contains("\"pack_diagnostics\""))

        listOf(
            PackError.ALL_CDNS_FAILED,
            PackError.PACK_ALL_CDNS_FAILED,
            PackError.MANIFEST_CORRUPT,
            PackError.PACKS_NOT_FOUND_GITHUB
        ).forEach { err ->
            val msg = context.getString(err.toMessageRes())
            assertTrue("Blank message for $err", msg.isNotBlank())
        }

        assertNotNull(ManifestUrls.MANIFEST_URL)
        assertNull(PackStorage.installedVersion(context, PackIds.HADITH_RIYAD))

        // Zero occurrences of wrong repo name without trailing hyphen across sources, tests, and packs
        val wrongRepoRegex = Regex("""LogicArt-dev/Sakinah([/@]|")""")
        listOf(
            File(projectRoot, "app/src/main/java"),
            File(projectRoot, "app/src/test/java"),
            File(projectRoot, "packs")
        ).forEach { dir ->
            dir.walkTopDown()
                .filter { it.isFile && it.extension in setOf("kt", "json", "md", "yml", "yaml") }
                .forEach { file ->
                    assertFalse(
                        "Wrong repo name without hyphen found in ${file.path}",
                        wrongRepoRegex.containsMatchIn(file.readText())
                    )
                }
        }
    }
}
