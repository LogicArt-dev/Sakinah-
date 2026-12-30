package com.logicart.sakinah.core.packs

object ManifestUrls {
    // Active branch in GitHub repo (diagnostic could not reach GitHub API because repo returned 404 / no .git dir).
    // If your repo's default branch is "master", change this constant to "master".
    const val BRANCH = "main"
    const val REPO = "LogicArt-dev/Sakinah"

    // Multiple CDN templates in priority order: %1$s = branch, %2$s = repo-relative path
    // Using @%1$s for Statically as well avoids its 301 redirect from /branch/ to http://...@branch/.
    private val CDN_NAMES = listOf(
        "jsDelivr",
        "GitHub Raw",
        "Statically",
        "GitHack"
    )

    private val MANIFEST_TEMPLATES = listOf(
        "https://cdn.jsdelivr.net/gh/$REPO@%1\$s/%2\$s",
        "https://raw.githubusercontent.com/$REPO/%1\$s/%2\$s",
        "https://cdn.statically.io/gh/$REPO@%1\$s/%2\$s",
        "https://raw.githack.com/$REPO/%1\$s/%2\$s"
    )

    private val PACK_TEMPLATES = MANIFEST_TEMPLATES

    // Kept for manifest schema / legacy compatibility (matches packs/manifest.json base_url)
    const val BASE_URL = "https://raw.githubusercontent.com/$REPO/$BRANCH/packs/"

    fun manifestUrl(index: Int = 0): String =
        String.format(
            MANIFEST_TEMPLATES[index.mod(MANIFEST_TEMPLATES.size)],
            BRANCH,
            "packs/manifest.json"
        )

    fun packUrl(packId: String, index: Int): String =
        String.format(
            PACK_TEMPLATES[index.mod(PACK_TEMPLATES.size)],
            BRANCH,
            "packs/$packId.zip"
        )

    fun manifestUrlCount(): Int = MANIFEST_TEMPLATES.size

    fun packUrlCount(): Int = PACK_TEMPLATES.size

    fun cdnName(index: Int): String = CDN_NAMES[index.mod(CDN_NAMES.size)]

    fun allManifestUrls(): List<String> =
        (0 until manifestUrlCount()).map { manifestUrl(it) }

    fun allPackUrls(packId: String): List<String> =
        (0 until packUrlCount()).map { packUrl(packId, it) }

    // Legacy compatibility — preferred CDN
    val MANIFEST_URL: String get() = manifestUrl(0)

    fun packUrl(packId: String): String = packUrl(packId, 0)
}
