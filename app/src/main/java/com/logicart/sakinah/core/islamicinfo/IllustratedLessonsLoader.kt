package com.logicart.sakinah.core.islamicinfo

import android.content.Context
import kotlinx.serialization.json.Json

object IllustratedLessonsLoader {

    private val json = Json { ignoreUnknownKeys = true }
    private val lessonFiles = listOf("wudu.json", "prayer.json", "umrah.json")

    @Volatile
    private var cache: List<IllustratedLesson>? = null

    fun loadAll(context: Context): List<IllustratedLesson> {
        cache?.let { return it }
        val loaded = lessonFiles.mapNotNull { filename ->
            runCatching {
                val text = context.assets.open("illustrated_lessons/$filename")
                    .bufferedReader(Charsets.UTF_8)
                    .use { it.readText() }
                json.decodeFromString<IllustratedLesson>(text)
            }.getOrNull()
        }
        cache = loaded
        return loaded
    }

    fun getLesson(context: Context, lessonId: String): IllustratedLesson? =
        loadAll(context).firstOrNull { it.id == lessonId }
}
