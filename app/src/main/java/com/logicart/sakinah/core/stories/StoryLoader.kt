package com.logicart.sakinah.core.stories

import android.content.Context
import kotlinx.serialization.json.Json

object StoryLoader {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    @Volatile private var cache: List<Story>? = null

    fun loadAll(context: Context): List<Story> {
        cache?.let { return it }
        return synchronized(this) {
            cache?.let { return@synchronized it }
            val text = context.assets.open("stories/prophets.json")
                .bufferedReader().use { it.readText() }
            val list = json.decodeFromString<StoryFile>(text).stories
            cache = list
            list
        }
    }

    fun getById(context: Context, id: String): Story? =
        loadAll(context).firstOrNull { it.id == id }
}
