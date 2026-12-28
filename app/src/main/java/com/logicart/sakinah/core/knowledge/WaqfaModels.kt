package com.logicart.sakinah.core.knowledge

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Waqfa(
    val id: String,
    @SerialName("short_text_ar") val shortTextAr: String,
    @SerialName("ref_ar") val refAr: String = "",
    val surah: Int? = null,
    val ayah: Int? = null,
    @SerialName("full_tadabbur_id") val fullTadabburId: String? = null,
    @SerialName("full_type") val fullType: String? = null, // "tadabbur" | "tahqiq" | "sukun"
    @SerialName("full_id") val fullId: String? = null,
    val hashtags: List<String> = emptyList()
) {
    fun resolvedTarget(): Pair<String, String>? {
        val type = fullType?.trim()?.lowercase()
        val targetId = fullId?.trim()
        if (!type.isNullOrBlank() && !targetId.isNullOrBlank()) {
            return type to targetId
        }
        val legacyTadabbur = fullTadabburId?.trim()
        if (!legacyTadabbur.isNullOrBlank()) {
            return "tadabbur" to legacyTadabbur
        }
        return null
    }
}

@Serializable
data class WaqfaIndex(
    val items: List<Waqfa> = emptyList()
)
