package com.logicart.sakinah.core.packs

object ManifestUrls {
    const val BASE_URL = "https://raw.githubusercontent.com/LogicArt-dev/Sakinah/main/packs/"
    const val MANIFEST_URL = "${BASE_URL}manifest.json"

    fun packUrl(packId: String): String = "${BASE_URL}${packId}.zip"
}
