package com.logicart.sakinah.core.packs

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import timber.log.Timber
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

@Serializable
data class CachedManifestEnvelope(
    val fetchedAtMs: Long,
    val manifest: PackManifest
)

enum class ManifestCacheStatus {
    FRESH,
    STALE,
    NONE
}

data class ManifestCacheInfo(
    val status: ManifestCacheStatus,
    val fetchedAtMs: Long,
    val packCount: Int
)

data class CdnProbeResult(
    val index: Int,
    val name: String,
    val url: String,
    val reachable: Boolean,
    val httpCode: Int?,
    val responseTimeMs: Long,
    val packCount: Int? = null,
    val error: String? = null
)

class ManifestHttpException(val code: Int, message: String) : IOException(message)

data class ManifestLoadResult(
    val manifest: PackManifest,
    val fromNetwork: Boolean,
    val fromCache: Boolean,
    val error: PackError? = null,
    val detailedError: PackError? = null,
    val sourceCdnIndex: Int? = null,
    val errors: List<String> = emptyList()
)

object ManifestCache {
    const val FRESH_TTL_MS: Long = 24L * 60L * 60L * 1000L
    const val STALE_TTL_MS: Long = 7L * 24L * 60L * 60L * 1000L
    private const val CACHE_FILE_NAME = "manifest_cache.json"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun cacheFile(context: Context): File =
        File(PackStorage.packsRoot(context), CACHE_FILE_NAME)

    fun save(
        context: Context,
        manifest: PackManifest,
        fetchedAtMs: Long = System.currentTimeMillis()
    ) {
        runCatching {
            val file = cacheFile(context)
            file.parentFile?.let { if (!it.exists()) it.mkdirs() }
            val envelope = CachedManifestEnvelope(fetchedAtMs = fetchedAtMs, manifest = manifest)
            file.writeText(json.encodeToString(envelope))
        }.onFailure { err ->
            Timber.w(err, "Failed saving manifest cache")
        }
    }

    fun readFresh(
        context: Context,
        nowMs: Long = System.currentTimeMillis()
    ): PackManifest? {
        val envelope = readEnvelope(context) ?: return null
        val age = (nowMs - envelope.fetchedAtMs).coerceAtLeast(0L)
        return if (age <= FRESH_TTL_MS) envelope.manifest else null
    }

    fun readStaleFallback(
        context: Context,
        nowMs: Long = System.currentTimeMillis()
    ): PackManifest? {
        val envelope = readEnvelope(context) ?: return null
        val age = (nowMs - envelope.fetchedAtMs).coerceAtLeast(0L)
        return if (age <= STALE_TTL_MS) envelope.manifest else null
    }

    fun readCacheInfo(
        context: Context,
        nowMs: Long = System.currentTimeMillis()
    ): ManifestCacheInfo {
        val envelope = readEnvelope(context) ?: return ManifestCacheInfo(
            status = ManifestCacheStatus.NONE,
            fetchedAtMs = 0L,
            packCount = 0
        )
        val age = (nowMs - envelope.fetchedAtMs).coerceAtLeast(0L)
        val status = when {
            age <= FRESH_TTL_MS -> ManifestCacheStatus.FRESH
            age <= STALE_TTL_MS -> ManifestCacheStatus.STALE
            else -> ManifestCacheStatus.NONE
        }
        return ManifestCacheInfo(
            status = status,
            fetchedAtMs = envelope.fetchedAtMs,
            packCount = envelope.manifest.packs.size
        )
    }

    fun clear(context: Context) {
        runCatching { cacheFile(context).delete() }
        DiagnosticLogger.log("CACHE", "Manifest cache cleared")
    }

    fun parseManifestJson(rawJson: String): PackManifest =
        json.decodeFromString<PackManifest>(rawJson)

    suspend fun getManifest(
        context: Context,
        forceRefresh: Boolean = false,
        nowMs: Long = System.currentTimeMillis(),
        fetcher: (suspend (String) -> String)? = null
    ): ManifestLoadResult {
        if (!forceRefresh) {
            readFresh(context, nowMs)?.let { cached ->
                return ManifestLoadResult(
                    manifest = cached,
                    fromNetwork = false,
                    fromCache = true,
                    error = null,
                    detailedError = null
                )
            }
        }

        val errors = mutableListOf<String>()
        var notFoundCount = 0
        var corruptCount = 0
        val cdnCount = ManifestUrls.manifestUrlCount()
        val effectiveFetcher = fetcher ?: ::defaultHttpFetch

        for (i in 0 until cdnCount) {
            val url = ManifestUrls.manifestUrl(i)
            val cdnName = ManifestUrls.cdnName(i)
            try {
                Timber.d("Trying manifest CDN #%d (%s): %s", i, cdnName, url)
                val body = effectiveFetcher.invoke(url)
                val parsed = try {
                    parseManifestJson(body)
                } catch (parseErr: Exception) {
                    corruptCount++
                    val msg = "CDN#$i ($cdnName): JSON parse error: ${parseErr.message}"
                    errors.add(msg)
                    DiagnosticLogger.log("MANIFEST_ERR", msg)
                    continue
                }
                if (parsed.packs.isEmpty()) {
                    corruptCount++
                    val msg = "CDN#$i ($cdnName): manifest has 0 packs"
                    errors.add(msg)
                    DiagnosticLogger.log("MANIFEST_ERR", msg)
                    continue
                }
                save(context, parsed, fetchedAtMs = nowMs)
                DiagnosticLogger.log("MANIFEST_OK", "Loaded ${parsed.packs.size} packs from CDN#$i ($cdnName)")
                return ManifestLoadResult(
                    manifest = parsed,
                    fromNetwork = true,
                    fromCache = false,
                    error = null,
                    detailedError = null,
                    sourceCdnIndex = i,
                    errors = errors
                )
            } catch (httpErr: ManifestHttpException) {
                if (httpErr.code == 404) notFoundCount++
                val msg = "CDN#$i ($cdnName): HTTP ${httpErr.code}"
                errors.add(msg)
                DiagnosticLogger.log("MANIFEST_ERR", msg)
            } catch (e: Exception) {
                val msg = "CDN#$i ($cdnName): ${e.message ?: e.javaClass.simpleName}"
                errors.add(msg)
                DiagnosticLogger.log("MANIFEST_ERR", msg)
                Timber.w(e, "Manifest CDN#%d (%s) failed", i, cdnName)
            }
        }

        val detailedError = when {
            notFoundCount == cdnCount -> PackError.PACKS_NOT_FOUND_GITHUB
            corruptCount == cdnCount || (corruptCount > 0 && corruptCount + notFoundCount == cdnCount) -> PackError.MANIFEST_CORRUPT
            else -> PackError.ALL_CDNS_FAILED
        }
        Timber.e("Manifest load failed on all %d CDNs: %s", cdnCount, errors.joinToString("; "))

        val stale = readStaleFallback(context, nowMs)
        if (stale != null) {
            DiagnosticLogger.log("MANIFEST_STALE", "All CDNs failed; serving stale cache (${stale.packs.size} packs)")
            return ManifestLoadResult(
                manifest = stale,
                fromNetwork = false,
                fromCache = true,
                error = PackError.SERVER_ERROR,
                detailedError = detailedError,
                errors = errors
            )
        }

        return ManifestLoadResult(
            manifest = PackCatalog.bundledFallbackManifest(),
            fromNetwork = false,
            fromCache = false,
            error = PackError.NO_INTERNET,
            detailedError = detailedError,
            errors = errors
        )
    }

    suspend fun probeCdn(
        index: Int,
        urlString: String = ManifestUrls.manifestUrl(index),
        timeoutMs: Int = 12_000
    ): CdnProbeResult = withContext(Dispatchers.IO) {
        val cdnName = ManifestUrls.cdnName(index)
        val startMs = System.currentTimeMillis()
        var currentUrl = urlString
        var redirects = 0
        try {
            while (redirects < 5) {
                val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    connectTimeout = timeoutMs
                    readTimeout = timeoutMs
                    requestMethod = "GET"
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("Cache-Control", "no-cache")
                    setRequestProperty("User-Agent", "Sakinah/1.0")
                }
                try {
                    val code = conn.responseCode
                    if (code in 300..399) {
                        val location = conn.getHeaderField("Location").orEmpty()
                        if (location.isBlank()) {
                            val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(0L)
                            val res = CdnProbeResult(index, cdnName, urlString, false, code, elapsed, error = "Redirect missing Location")
                            DiagnosticLogger.log("CDN_PROBE", "$cdnName -> HTTP $code (${elapsed}ms)")
                            return@withContext res
                        }
                        currentUrl = resolveRedirectUrl(currentUrl, location)
                        redirects++
                        continue
                    }
                    val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(0L)
                    if (code !in 200..299) {
                        val res = CdnProbeResult(index, cdnName, urlString, false, code, elapsed, error = "HTTP $code")
                        DiagnosticLogger.log("CDN_PROBE", "$cdnName -> HTTP $code (${elapsed}ms)")
                        return@withContext res
                    }
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    val packCount = runCatching { parseManifestJson(body).packs.size }.getOrNull()
                    val res = CdnProbeResult(
                        index = index,
                        name = cdnName,
                        url = urlString,
                        reachable = true,
                        httpCode = code,
                        responseTimeMs = elapsed,
                        packCount = packCount
                    )
                    DiagnosticLogger.log("CDN_PROBE", "$cdnName -> HTTP $code, packs=${packCount ?: "?"}, ${elapsed}ms")
                    return@withContext res
                } finally {
                    conn.disconnect()
                }
            }
            val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(0L)
            CdnProbeResult(index, cdnName, urlString, false, null, elapsed, error = "Too many redirects")
        } catch (e: Exception) {
            val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(0L)
            val errMsg = e.message ?: e.javaClass.simpleName
            DiagnosticLogger.log("CDN_PROBE", "$cdnName -> FAIL: $errMsg (${elapsed}ms)")
            CdnProbeResult(index, cdnName, urlString, false, null, elapsed, error = errMsg)
        }
    }

    internal fun resolveRedirectUrl(baseUrl: String, location: String): String {
        val base = URL(baseUrl)
        val resolved = URL(base, location)
        // Avoid accidental downgrade to cleartext http on the same host (blocked on Android 9+)
        return if (base.protocol.equals("https", ignoreCase = true) &&
            resolved.protocol.equals("http", ignoreCase = true) &&
            base.host.equals(resolved.host, ignoreCase = true)
        ) {
            URL("https", resolved.host, resolved.port, resolved.file).toString()
        } else {
            resolved.toString()
        }
    }

    private fun readEnvelope(context: Context): CachedManifestEnvelope? {
        val file = cacheFile(context)
        if (!file.exists() || !file.isFile) return null
        return runCatching {
            json.decodeFromString<CachedManifestEnvelope>(file.readText())
        }.getOrNull()
    }

    private suspend fun defaultHttpFetch(urlString: String): String = withContext(Dispatchers.IO) {
        var currentUrl = urlString
        var redirects = 0
        while (redirects < 5) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 12_000
                readTimeout = 12_000
                requestMethod = "GET"
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Cache-Control", "no-cache")
                setRequestProperty("User-Agent", "Sakinah/1.0")
            }
            try {
                val code = conn.responseCode
                if (code in 300..399) {
                    val location = conn.getHeaderField("Location").orEmpty()
                    if (location.isBlank()) {
                        throw ManifestHttpException(code, "HTTP redirect without Location header ($code)")
                    }
                    currentUrl = resolveRedirectUrl(currentUrl, location)
                    redirects++
                    continue
                }
                if (code !in 200..299) {
                    throw ManifestHttpException(code, "HTTP $code fetching manifest")
                }
                return@withContext conn.inputStream.bufferedReader().use { it.readText() }
            } finally {
                conn.disconnect()
            }
        }
        throw IOException("Too many redirects fetching manifest")
    }
}
