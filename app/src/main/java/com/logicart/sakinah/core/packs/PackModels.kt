package com.logicart.sakinah.core.packs

import androidx.annotation.StringRes
import com.logicart.sakinah.R
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonPrimitive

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

/**
 * Accepts both quoted string versions (e.g. "1.0.0") and numeric integer versions (e.g. 1 or 3).
 */
object FlexibleVersionStringSerializer : KSerializer<String> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexibleVersionString", PrimitiveKind.STRING)

    override fun deserialize(decoder: Decoder): String {
        return if (decoder is JsonDecoder) {
            decoder.decodeJsonElement().let { el ->
                (el as? JsonPrimitive)?.content ?: el.toString()
            }
        } else {
            decoder.decodeString()
        }
    }

    override fun serialize(encoder: Encoder, value: String) {
        encoder.encodeString(value)
    }
}

@Serializable
data class PackManifestEntry(
    val id: String = "",
    @Serializable(with = FlexibleVersionStringSerializer::class)
    val version: String = "1.0.0",
    @SerialName("title_ar") val titleAr: String = "",
    @SerialName("title_en") val titleEn: String = "",
    @SerialName("description_ar") val descriptionAr: String = "",
    @SerialName("description_en") val descriptionEn: String = "",
    val category: String = "",
    @SerialName("min_app_version") val minAppVersion: Int = 1,
    val essential: Boolean = false,
    @SerialName("size_bytes") val sizeBytes: Long = 0L,
    val sha256: String = "",
    val url: String = "",
    val files: List<String> = emptyList()
) {
    fun displayTitleAr(): String = titleAr.ifBlank { id }
    fun versionCode(): Int = parsePackVersionCode(version)
}

typealias PackInfo = PackManifestEntry

@Serializable
data class PackManifest(
    @SerialName("schema_version") val schemaVersion: Int = 1,
    val version: Int = 1,
    @SerialName("updated_at") val updatedAt: String = "",
    @SerialName("base_url") val baseUrl: String = ManifestUrls.BASE_URL,
    val packs: List<PackManifestEntry> = emptyList()
)

internal fun parsePackVersionCode(raw: String): Int {
    val clean = raw.trim()
    clean.toIntOrNull()?.let { return it.coerceAtLeast(1) }
    val parts = clean.split('.').mapNotNull { it.trim().toIntOrNull() }
    if (parts.isEmpty()) return 1
    val major = parts.getOrElse(0) { 1 }.coerceAtLeast(0)
    val minor = parts.getOrElse(1) { 0 }.coerceAtLeast(0)
    val patch = parts.getOrElse(2) { 0 }.coerceAtLeast(0)
    return if (minor == 0 && patch == 0) {
        major.coerceAtLeast(1)
    } else {
        major * 10_000 + minor * 100 + patch
    }
}

data class ContentPackSpec(
    val id: String,
    @StringRes val titleRes: Int,
    @StringRes val descRes: Int,
    val titleAr: String,
    val titleEn: String,
    val descriptionAr: String,
    val descriptionEn: String,
    val category: String,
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
    val versionName: String = "1.0.0",
    val titleAr: String = "",
    val descriptionAr: String = "",
    val category: String = "",
    val downloadUrl: String,
    val files: List<String>
)

object PackCatalog {
    val ALL: List<ContentPackSpec> = listOf(
        ContentPackSpec(
            id = PackIds.HADITH_RIYAD,
            titleRes = R.string.pack_hadith_riyad_title,
            descRes = R.string.pack_hadith_riyad_desc,
            titleAr = "رياض الصالحين",
            titleEn = "Riyad as-Salihin",
            descriptionAr = "١٨٩٦ حديثًا مع الفصول والبحث الكامل",
            descriptionEn = "Full 1,896 authentic hadiths with chapters and search",
            category = "hadith",
            essential = true,
            defaultSizeBytes = 573_417L,
            defaultSha256 = "35cb299382bab50e42818c811c31dcd45a13fe3905c1209740d6d8c8fe8736fd",
            files = listOf("hadith/riyad.json")
        ),
        ContentPackSpec(
            id = PackIds.HADITH_BUKHARI,
            titleRes = R.string.pack_hadith_bukhari_title,
            descRes = R.string.pack_hadith_bukhari_desc,
            titleAr = "صحيح البخاري",
            titleEn = "Sahih al-Bukhari",
            descriptionAr = "الجامع الصحيح كاملًا مع الكتب والبحث",
            descriptionEn = "Complete Sahih al-Bukhari collection",
            category = "hadith",
            essential = true,
            defaultSizeBytes = 1_523_915L,
            defaultSha256 = "eb72fd4b14aedbaf5393e64f7a2f958adbb6353de1877201349bdf36f262b442",
            files = listOf("hadith/bukhari.json")
        ),
        ContentPackSpec(
            id = PackIds.HADITH_MUSLIM,
            titleRes = R.string.pack_hadith_muslim_title,
            descRes = R.string.pack_hadith_muslim_desc,
            titleAr = "صحيح مسلم",
            titleEn = "Sahih Muslim",
            descriptionAr = "صحيح مسلم كاملًا مع الكتب والبحث",
            descriptionEn = "Complete Sahih Muslim collection",
            category = "hadith",
            essential = true,
            defaultSizeBytes = 1_209_279L,
            defaultSha256 = "33d7be682272936a64677a1a38a4e50e31fa6024b25fd1e818ffcd5e84f5019e",
            files = listOf("hadith/muslim.json")
        ),
        ContentPackSpec(
            id = PackIds.TAFSEER_MUYASSAR,
            titleRes = R.string.pack_tafseer_muyassar_title,
            descRes = R.string.pack_tafseer_muyassar_desc,
            titleAr = "التفسير الميسر",
            titleEn = "Al-Tafsir Al-Muyassar",
            descriptionAr = "تفسير ميسر لآيات القرآن الكريم كاملًا",
            descriptionEn = "Simplified verse-by-verse Quran explanation",
            category = "tafseer",
            essential = true,
            defaultSizeBytes = 637_430L,
            defaultSha256 = "75c19b5dd9c9d27e483289faac255640a177fafefb02e4c8a97aeba817be4064",
            files = listOf("tafseer/muyassar.json")
        ),
        ContentPackSpec(
            id = PackIds.RUQYAH_MAHER,
            titleRes = R.string.pack_ruqyah_maher_title,
            descRes = R.string.pack_ruqyah_maher_desc,
            titleAr = "الرقية الصوتية (المعيقلي)",
            titleEn = "Audio Ruqyah (Al-Muaiqly)",
            descriptionAr = "تلاوة الرقية الشرعية بصوت الشيخ ماهر المعيقلي",
            descriptionEn = "Full audio recitation by Sheikh Maher Al-Muaiqly",
            category = "audio",
            essential = true,
            defaultSizeBytes = 30_040_444L,
            defaultSha256 = "61b437c6de630d0c8b420378d129db64df4d533f8f797f82406e26773dd6c29d",
            files = listOf("audio/ruqyah/ruqyah_maher.mp3")
        ),
        ContentPackSpec(
            id = PackIds.HADITH_SUNAN_4,
            titleRes = R.string.pack_hadith_sunan_4_title,
            descRes = R.string.pack_hadith_sunan_4_desc,
            titleAr = "السنن الأربعة",
            titleEn = "The Four Sunan",
            descriptionAr = "أبو داود والترمذي والنسائي وابن ماجه مع التقييم",
            descriptionEn = "Abu Dawud, at-Tirmidhi, an-Nasa'i & Ibn Majah with grades",
            category = "hadith",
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
            titleAr = "مؤذنون إضافيون (٦ أصوات)",
            titleEn = "Extra Muezzins (6 Voices)",
            descriptionAr = "عبد الباسط والبنا وياسر ومنصور ووردة وجازي",
            descriptionEn = "Abdul Basit, El-Banna, Yasser, Mansour, Warda & Jazi",
            category = "audio",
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
            titleAr = "مدفع الإفطار الرمضاني",
            titleEn = "Ramadan Iftar Cannon",
            descriptionAr = "صوت مدفع الإفطار التراثي عند أذان المغرب",
            descriptionEn = "Traditional cannon sound for Ramadan Iftar time",
            category = "audio",
            essential = false,
            defaultSizeBytes = 456_901L,
            defaultSha256 = "58901cac2eed66e471d854d71f09563efbe9cc7f03845104739772f29e07377e",
            files = listOf("audio/iftar_cannon.mp3")
        ),
        ContentPackSpec(
            id = PackIds.TAFSEER_SADI,
            titleRes = R.string.pack_tafseer_sadi_title,
            descRes = R.string.pack_tafseer_sadi_desc,
            titleAr = "تفسير السعدي",
            titleEn = "Tafsir As-Sa'di",
            descriptionAr = "تيسير الكريم الرحمن — تفسير ميسر وواضح للعمل بدون إنترنت",
            descriptionEn = "Taysir Al-Karim Al-Rahman — clear Quran explanation offline",
            category = "tafseer",
            essential = false,
            defaultSizeBytes = 1_610_987L,
            defaultSha256 = "65318fe93b0157be869f24cfd43c8dd6b943a5461652f54e4ec662196de4d2f7",
            files = listOf("tafseer/sadi.json")
        ),
        ContentPackSpec(
            id = PackIds.TAFSEER_IBN_KATHIR,
            titleRes = R.string.pack_tafseer_ibnkathir_title,
            descRes = R.string.pack_tafseer_ibnkathir_desc,
            titleAr = "تفسير ابن كثير",
            titleEn = "Tafsir Ibn Kathir",
            descriptionAr = "تفسير القرآن العظيم للإمام ابن كثير للقراءة بدون إنترنت",
            descriptionEn = "Classic Quranic exegesis by Imam Ibn Kathir for offline reading",
            category = "tafseer",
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
        schemaVersion = 1,
        version = 1,
        updatedAt = "2026-12-30T00:00:00Z",
        baseUrl = ManifestUrls.BASE_URL,
        packs = ALL.map { spec ->
            PackManifestEntry(
                id = spec.id,
                version = "1.0.0",
                titleAr = spec.titleAr,
                titleEn = spec.titleEn,
                descriptionAr = spec.descriptionAr,
                descriptionEn = spec.descriptionEn,
                category = spec.category,
                minAppVersion = 1,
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
        val versionName = entry?.version?.takeIf { it.isNotBlank() } ?: "1.0.0"
        return ResolvedPackMeta(
            id = spec.id,
            titleRes = spec.titleRes,
            descRes = spec.descRes,
            essential = entry?.essential ?: spec.essential,
            sizeBytes = entry?.sizeBytes?.takeIf { it > 0L } ?: spec.defaultSizeBytes,
            sha256 = entry?.sha256?.takeIf { it.isNotBlank() } ?: spec.defaultSha256,
            version = entry?.versionCode() ?: 1,
            versionName = versionName,
            titleAr = entry?.titleAr?.ifBlank { spec.titleAr } ?: spec.titleAr,
            descriptionAr = entry?.descriptionAr?.ifBlank { spec.descriptionAr } ?: spec.descriptionAr,
            category = entry?.category?.ifBlank { spec.category } ?: spec.category,
            downloadUrl = url,
            files = entry?.files?.takeIf { it.isNotEmpty() } ?: spec.files
        )
    }
}
