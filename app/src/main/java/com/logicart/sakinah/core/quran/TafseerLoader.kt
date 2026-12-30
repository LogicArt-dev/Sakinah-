package com.logicart.sakinah.core.quran

import android.content.Context
import com.logicart.sakinah.R
import com.logicart.sakinah.core.packs.PackIds
import com.logicart.sakinah.core.packs.PackStorage
import timber.log.Timber
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.util.concurrent.ConcurrentHashMap

enum class TafseerSource(
    val packId: String,
    val assetPath: String,
    val fileName: String,
    val titleRes: Int
) {
    MUYASSAR(
        packId = PackIds.TAFSEER_MUYASSAR,
        assetPath = "tafseer/muyassar.json",
        fileName = "muyassar.json",
        titleRes = R.string.tafseer_source_muyassar
    ),
    SADI(
        packId = PackIds.TAFSEER_SADI,
        assetPath = "tafseer/sadi.json",
        fileName = "sadi.json",
        titleRes = R.string.tafseer_source_sadi
    ),
    IBN_KATHIR(
        packId = PackIds.TAFSEER_IBN_KATHIR,
        assetPath = "tafseer/ibnkathir.json",
        fileName = "ibnkathir.json",
        titleRes = R.string.tafseer_source_ibnkathir
    )
}

/**
 * Loads and caches offline Tafseer JSON files (Format A: {"surah:ayah": "text"})
 * from downloaded pack storage first, falling back to bundled assets if present.
 * Uses streaming JSON parsing with string deduplication to keep memory footprint low
 * even for large works such as Tafsir Ibn Kathir.
 */
object TafseerLoader {

    @Volatile
    private var cachedSource: TafseerSource? = null

    @Volatile
    private var cachedMap: ConcurrentHashMap<String, String>? = null

    fun isTafseerAvailable(
        context: Context,
        source: TafseerSource = TafseerSource.MUYASSAR
    ): Boolean {
        if (PackStorage.packFile(context, source.packId, source.assetPath) != null) {
            return true
        }
        val files = runCatching { context.assets.list("tafseer") }.getOrNull().orEmpty()
        return files.contains(source.fileName)
    }

    fun invalidateCache() {
        synchronized(this) {
            cachedSource = null
            cachedMap = null
        }
    }

    private fun openStream(context: Context, source: TafseerSource): InputStream? {
        PackStorage.packFile(context, source.packId, source.assetPath)?.let { file ->
            return file.inputStream()
        }
        return runCatching { context.assets.open(source.assetPath) }.getOrNull()
    }

    fun ensureLoaded(
        context: Context,
        source: TafseerSource = TafseerSource.MUYASSAR
    ) {
        if (cachedSource == source && cachedMap != null) return
        synchronized(this) {
            if (cachedSource == source && cachedMap != null) return
            // Drop previous source before loading another so peak RAM stays minimal
            cachedSource = null
            cachedMap = null
            val stream = openStream(context, source) ?: return
            try {
                val parsed = stream.use { input ->
                    BufferedReader(InputStreamReader(input, Charsets.UTF_8), 64 * 1024).use { reader ->
                        parseFlatJsonStringMap(reader)
                    }
                }
                cachedMap = parsed
                cachedSource = source
                Timber.d("Tafseer (%s) loaded: %d entries", source.name, parsed.size)
            } catch (e: Exception) {
                Timber.w(e, "Failed to load tafseer from %s", source.assetPath)
                cachedMap = null
                cachedSource = null
            }
        }
    }

    fun getTafseer(
        context: Context,
        surahNumber: Int,
        ayahNumber: Int,
        source: TafseerSource = TafseerSource.MUYASSAR
    ): String? {
        ensureLoaded(context, source)
        if (cachedSource != source) return null
        return cachedMap?.get("$surahNumber:$ayahNumber")
    }

    fun getCount(
        context: Context,
        source: TafseerSource = TafseerSource.MUYASSAR
    ): Int {
        ensureLoaded(context, source)
        if (cachedSource != source) return 0
        return cachedMap?.size ?: 0
    }

    /**
     * Streaming parser for flat JSON object {"k": "v", ...} without allocating a DOM tree,
     * deduplicating identical commentary strings across ayahs.
     */
    internal fun parseFlatJsonStringMap(reader: BufferedReader): ConcurrentHashMap<String, String> {
        val map = ConcurrentHashMap<String, String>(6300)
        val internPool = HashMap<String, String>(4096)

        fun skipWhitespaceAndCommas(): Int {
            var c = reader.read()
            while (c != -1) {
                if (c != ' '.code && c != '\n'.code && c != '\r'.code && c != '\t'.code) {
                    return c
                }
                c = reader.read()
            }
            return -1
        }

        fun readJsonString(): String {
            val sb = StringBuilder(256)
            var c = reader.read()
            while (c != -1 && c != '"'.code) {
                if (c == '\\'.code) {
                    val esc = reader.read()
                    when (esc) {
                        '"'.code -> sb.append('"')
                        '\\'.code -> sb.append('\\')
                        '/'.code -> sb.append('/')
                        'b'.code -> sb.append('\b')
                        'f'.code -> sb.append('\u000C')
                        'n'.code -> sb.append('\n')
                        'r'.code -> sb.append('\r')
                        't'.code -> sb.append('\t')
                        'u'.code -> {
                            var code = 0
                            for (i in 0 until 4) {
                                val hd = reader.read()
                                if (hd == -1) break
                                val v = Character.digit(hd, 16)
                                if (v >= 0) code = (code shl 4) or v
                            }
                            sb.append(code.toChar())
                        }
                        -1 -> break
                        else -> sb.append(esc.toChar())
                    }
                } else {
                    sb.append(c.toChar())
                }
                c = reader.read()
            }
            return sb.toString()
        }

        var ch = skipWhitespaceAndCommas()
        if (ch != '{'.code) return map

        while (true) {
            ch = skipWhitespaceAndCommas()
            while (ch == ','.code) {
                ch = skipWhitespaceAndCommas()
            }
            if (ch == -1 || ch == '}'.code) break
            if (ch != '"'.code) continue

            val key = readJsonString()
            var sep = skipWhitespaceAndCommas()
            while (sep != -1 && sep != ':'.code) {
                sep = skipWhitespaceAndCommas()
            }
            if (sep == -1) break

            val valStart = skipWhitespaceAndCommas()
            if (valStart == '"'.code) {
                val rawValue = readJsonString().trim()
                if (rawValue.isNotEmpty()) {
                    val canonical = internPool.getOrPut(rawValue) { rawValue }
                    map[key] = canonical
                }
            }
        }
        return map
    }
}
