package com.logicart.sakinah.core.packs

import androidx.annotation.StringRes
import com.logicart.sakinah.R
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

object PackIds {
    const val HADITH_RIYAD = "hadith_riyad"
    const val HADITH_BUKHARI = "hadith_bukhari"
    const val HADITH_MUSLIM = "hadith_muslim"
    const val HADITH_SUNAN_4 = "hadith_sunan_4"
    const val TAFSEER_MUYASSAR = "tafseer_muyassar"
    const val TAFSEER_SADI = "tafseer_sadi"
    const val TAFSEER_IBN_KATHIR = "tafseer_ibnkathir"
    const val RUQYAH_MAHER = "ruqyah_maher"
    const val ADHAN_EXTRA = "adhan_extra"
    const val IFTAR_CANNON = "iftar_cannon"
}

@Serializable
data class PackManifestEntry(
    val id: String,
    val version: Int = 1,
    val essential: Boolean = false,
    @SerialName("size_bytes") val sizeBytes: Long = 0L,
    val sha256: String = "",
    val url: String = "",
    val files: List<String> = emptyList()
)

@Serializable
data class PackManifest(
    val version: Int = 1,
    @SerialName("updated_at") val updatedAt: String = "",
    @SerialName("base_url") val baseUrl: String = ManifestUrls.BASE_URL,
    val packs: List<PackManifestEntry> = emptyList()
)

data class ContentPackSpec(
    val id: String,
    @StringRes val titleRes: Int,
    @StringRes val descRes: Int,
    val essential: Boolean,
    val defaultSizeBytes: Long,
    val defaultSha256: String,
    val files: List<String>
)

data class ResolvedPackMeta(
    val id: String,
    @StringRes val titleRes: Int,
    @StringRes val descRes: Int,
    val essential: Boolean,
    val sizeBytes: Long,
    val sha256: String,
    val version: Int,
    val downloadUrl: String,
    val files: List<String>
)

object PackCatalog {
    val ALL: List<ContentPackSpec> = listOf(
        ContentPackSpec(
            id = PackIds.HADITH_RIYAD,
            titleRes = R.string.pack_hadith_riyad_title,
            descRes = R.string.pack_hadith_riyad_desc,
            essential = true,
            defaultSizeBytes = 573_417L,
            defaultSha256 = "35cb299382bab50e42818c811c31dcd45a13fe3905c1209740d6d8c8fe8736fd",
            files = listOf("hadith/riyad.json")
        ),
        ContentPackSpec(
            id = PackIds.HADITH_BUKHARI,
            titleRes = R.string.pack_hadith_bukhari_title,
            descRes = R.string.pack_hadith_bukhari_desc,
            essential = true,
            defaultSizeBytes = 1_523_915L,
            defaultSha256 = "eb72fd4b14aedbaf5393e64f7a2f958adbb6353de1877201349bdf36f262b442",
            files = listOf("hadith/bukhari.json")
        ),
        ContentPackSpec(
            id = PackIds.HADITH_MUSLIM,
            titleRes = R.string.pack_hadith_muslim_title,
            descRes = R.string.pack_hadith_muslim_desc,
            essential = true,
            defaultSizeBytes = 1_209_279L,
            defaultSha256 = "33d7be682272936a64677a1a38a4e50e31fa6024b25fd1e818ffcd5e84f5019e",
            files = listOf("hadith/muslim.json")
        ),
        ContentPackSpec(
            id = PackIds.TAFSEER_MUYASSAR,
            titleRes = R.string.pack_tafseer_muyassar_title,
            descRes = R.string.pack_tafseer_muyassar_desc,
            essential = true,
            defaultSizeBytes = 637_430L,
            defaultSha256 = "75c19b5dd9c9d27e483289faac255640a177fafefb02e4c8a97aeba817be4064",
            files = listOf("tafseer/muyassar.json")
        ),
        ContentPackSpec(
            id = PackIds.RUQYAH_MAHER,
            titleRes = R.string.pack_ruqyah_maher_title,
            descRes = R.string.pack_ruqyah_maher_desc,
            essential = true,
            defaultSizeBytes = 30_040_444L,
            defaultSha256 = "61b437c6de630d0c8b420378d129db64df4d533f8f797f82406e26773dd6c29d",
            files = listOf("audio/ruqyah/ruqyah_maher.mp3")
        ),
        ContentPackSpec(
            id = PackIds.HADITH_SUNAN_4,
            titleRes = R.string.pack_hadith_sunan_4_title,
            descRes = R.string.pack_hadith_sunan_4_desc,
            essential = false,
            defaultSizeBytes = 3_335_347L,
            defaultSha256 = "757be69001e0e778db89a7402a46c2e5480428449535a7924463b57c89cd8426",
            files = listOf(
                "hadith/abudawud.json",
                "hadith/tirmidhi.json",
                "hadith/nasai.json",
                "hadith/ibnmajah.json"
            )
        ),
        ContentPackSpec(
            id = PackIds.ADHAN_EXTRA,
            titleRes = R.string.pack_adhan_extra_title,
            descRes = R.string.pack_adhan_extra_desc,
            essential = false,
            defaultSizeBytes = 30_861_606L,
            defaultSha256 = "c3bd19650cd9f336d95e1a61c238bb331bdcd89200b7dd2dc9f71f29ba159e11",
            files = listOf(
                "audio/abdulbasit_adhan.mp3",
                "audio/banna_adhan.mp3",
                "audio/yasser_adhan.mp3",
                "audio/mansour_adhan.mp3",
                "video/adhan_warda.mp4",
                "video/adhan_jazi.mp4"
            )
        ),
        ContentPackSpec(
            id = PackIds.IFTAR_CANNON,
            titleRes = R.string.pack_iftar_cannon_title,
            descRes = R.string.pack_iftar_cannon_desc,
            essential = false,
            defaultSizeBytes = 456_901L,
            defaultSha256 = "58901cac2eed66e471d854d71f09563efbe9cc7f03845104739772f29e07377e",
            files = listOf("audio/iftar_cannon.mp3")
        ),
        ContentPackSpec(
            id = PackIds.TAFSEER_SADI,
            titleRes = R.string.pack_tafseer_sadi_title,
            descRes = R.string.pack_tafseer_sadi_desc,
            essential = false,
            defaultSizeBytes = 1_610_987L,
            defaultSha256 = "65318fe93b0157be869f24cfd43c8dd6b943a5461652f54e4ec662196de4d2f7",
            files = listOf("tafseer/sadi.json")
        ),
        ContentPackSpec(
            id = PackIds.TAFSEER_IBN_KATHIR,
            titleRes = R.string.pack_tafseer_ibnkathir_title,
            descRes = R.string.pack_tafseer_ibnkathir_desc,
            essential = false,
            defaultSizeBytes = 9_613_836L,
            defaultSha256 = "9f7ef2cc1efb0f222fffe9ee524f3fe2f59c56d5dac05dc1778c9c92943011b9",
            files = listOf("tafseer/ibnkathir.json")
        )
    )

    val ALL_IDS: List<String> = ALL.map { it.id }
    val ESSENTIAL_IDS: Set<String> = ALL.filter { it.essential }.map { it.id }.toSet()

    fun byId(packId: String): ContentPackSpec? = ALL.firstOrNull { it.id == packId }

    fun bundledFallbackManifest(): PackManifest = PackManifest(
        version = 1,
        updatedAt = "2026-12-29T00:00:00Z",
        baseUrl = ManifestUrls.BASE_URL,
        packs = ALL.map { spec ->
            PackManifestEntry(
                id = spec.id,
                version = 1,
                essential = spec.essential,
                sizeBytes = spec.defaultSizeBytes,
                sha256 = spec.defaultSha256,
                url = ManifestUrls.packUrl(spec.id),
                files = spec.files
            )
        }
    )

    fun resolveMeta(packId: String, manifest: PackManifest): ResolvedPackMeta? {
        val spec = byId(packId) ?: return null
        val entry = manifest.packs.firstOrNull { it.id == packId }
        val base = manifest.baseUrl.ifBlank { ManifestUrls.BASE_URL }
            .let { if (it.endsWith("/")) it else "$it/" }
        val url = entry?.url?.takeIf { it.isNotBlank() } ?: "$base${spec.id}.zip"
        return ResolvedPackMeta(
            id = spec.id,
            titleRes = spec.titleRes,
            descRes = spec.descRes,
            essential = entry?.essential ?: spec.essential,
            sizeBytes = entry?.sizeBytes?.takeIf { it > 0L } ?: spec.defaultSizeBytes,
            sha256 = entry?.sha256?.takeIf { it.isNotBlank() } ?: spec.defaultSha256,
            version = entry?.version ?: 1,
            downloadUrl = url,
            files = entry?.files?.takeIf { it.isNotEmpty() } ?: spec.files
        )
    }
}
