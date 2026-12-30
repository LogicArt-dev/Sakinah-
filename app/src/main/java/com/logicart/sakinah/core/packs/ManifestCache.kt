package com.logicart.sakinah.core.packs

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import timber.log.Timber
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

@Serializable
data class CachedManifestEnvelope(
    val fetchedAtMs: Long,
    val manifest: PackManifest
)

data class ManifestLoadResult(
    val manifest: PackManifest,
    val fromNetwork: Boolean,
    val fromCache: Boolean,
    val error: PackError? = null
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

    fun clear(context: Context) {
        runCatching { cacheFile(context).delete() }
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
                    error = null
                )
            }
        }

        val networkResult = runCatching {
            val body = (fetcher ?: ::defaultHttpFetch).invoke(ManifestUrls.MANIFEST_URL)
            parseManifestJson(body)
        }

        networkResult.getOrNull()?.let { fresh ->
            save(context, fresh, fetchedAtMs = nowMs)
            return ManifestLoadResult(
                manifest = fresh,
                fromNetwork = true,
                fromCache = false,
                error = null
            )
        }

        val stale = readStaleFallback(context, nowMs)
        if (stale != null) {
            return ManifestLoadResult(
                manifest = stale,
                fromNetwork = false,
                fromCache = true,
                error = PackError.SERVER_ERROR
            )
        }

        return ManifestLoadResult(
            manifest = PackCatalog.bundledFallbackManifest(),
            fromNetwork = false,
            fromCache = false,
            error = PackError.NO_INTERNET
        )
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
                connectTimeout = 15_000
                readTimeout = 15_000
                requestMethod = "GET"
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "SakinahAndroid/1.0")
            }
            try {
                val code = conn.responseCode
                if (code in 300..399) {
                    val location = conn.getHeaderField("Location").orEmpty()
                    if (location.isBlank()) {
                        error("HTTP redirect without Location header ($code)")
                    }
                    currentUrl = URL(URL(currentUrl), location).toString()
                    redirects++
                    continue
                }
                if (code !in 200..299) {
                    error("HTTP $code fetching manifest")
                }
                return@withContext conn.inputStream.bufferedReader().use { it.readText() }
            } finally {
                conn.disconnect()
            }
        }
        error("Too many redirects fetching manifest")
    }
}
