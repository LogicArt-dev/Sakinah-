package com.logicart.sakinah.core.athkar

import android.content.Context
import com.logicart.sakinah.core.data.db.AthkarProgressDao
import com.logicart.sakinah.core.data.db.AthkarProgressEntity
import com.logicart.sakinah.core.data.db.CustomDhikrDao
import com.logicart.sakinah.core.data.db.CustomDhikrEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AthkarRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dao: AthkarProgressDao,
    private val customDhikrDao: CustomDhikrDao
) {
    fun getCategories(): List<AthkarCategory> =
        listOf(CUSTOM_CATEGORY) + AthkarLoader.loadCategories(context)

    fun getCategoryFile(category: AthkarCategory): AthkarFile {
        if (category.id == CUSTOM_CATEGORY_ID) {
            return AthkarFile(id = CUSTOM_CATEGORY_ID, items = emptyList())
        }
        return AthkarLoader.loadCategory(context, category)
    }

    fun observeCustomAdhkar(): Flow<List<CustomDhikrEntity>> = customDhikrDao.observeAll()

    fun observeCustomAthkarItems(): Flow<List<AthkarItem>> =
        customDhikrDao.observeAll().map { entities ->
            entities.map { entity ->
                AthkarItem(
                    id = customItemId(entity.id),
                    arabic = entity.arabicText,
                    transliteration = "",
                    translation_en = "",
                    count = entity.targetCount.coerceAtLeast(1),
                    reference = entity.note
                )
            }
        }

    suspend fun getCustomDhikrItems(): List<AthkarItem> =
        customDhikrDao.getAll().map { entity ->
            AthkarItem(
                id = customItemId(entity.id),
                arabic = entity.arabicText,
                count = entity.targetCount.coerceAtLeast(1),
                reference = entity.note
            )
        }

    suspend fun addCustomDhikr(arabicText: String, targetCount: Int, note: String = "") {
        val cleanText = arabicText.trim()
        if (cleanText.isBlank()) return
        customDhikrDao.insert(
            CustomDhikrEntity(
                arabicText = cleanText,
                targetCount = targetCount.coerceIn(1, 10000),
                note = note.trim(),
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun updateCustomDhikr(itemId: String, arabicText: String, targetCount: Int, note: String = "") {
        val entityId = parseCustomEntityId(itemId) ?: return
        val existing = customDhikrDao.getById(entityId) ?: return
        val cleanText = arabicText.trim()
        if (cleanText.isBlank()) return
        val safeTarget = targetCount.coerceIn(1, 10000)
        customDhikrDao.update(
            existing.copy(
                arabicText = cleanText,
                targetCount = safeTarget,
                note = note.trim()
            )
        )
        val progress = dao.getOne(CUSTOM_CATEGORY_ID, itemId)
        if (progress != null) {
            val completed = progress.currentCount >= safeTarget
            dao.upsert(
                progress.copy(
                    currentCount = if (completed) safeTarget else progress.currentCount,
                    targetCount = safeTarget,
                    completed = completed,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun deleteCustomDhikr(itemId: String) {
        val entityId = parseCustomEntityId(itemId) ?: return
        customDhikrDao.deleteById(entityId)
        dao.resetItem(CUSTOM_CATEGORY_ID, itemId)
    }

    fun observeAllProgress(): Flow<List<AthkarProgressEntity>> = dao.observeAll()

    fun observeCategoryProgress(categoryId: String): Flow<List<AthkarProgressEntity>> =
        dao.observeByCategory(categoryId)

    suspend fun incrementItem(categoryId: String, item: AthkarItem) {
        val existing = dao.getOne(categoryId, item.id)
        val current = existing?.currentCount ?: 0
        val next = current + 1
        val completed = next >= item.count
        dao.upsert(
            AthkarProgressEntity(
                categoryId = categoryId,
                itemId = item.id,
                currentCount = if (completed) item.count else next,
                targetCount = item.count,
                completed = completed,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun resetItem(categoryId: String, itemId: String) {
        dao.resetItem(categoryId, itemId)
    }

    companion object {
        const val CUSTOM_CATEGORY_ID = "custom"
        const val CUSTOM_ITEM_PREFIX = "custom_"

        val CUSTOM_CATEGORY = AthkarCategory(
            id = CUSTOM_CATEGORY_ID,
            title_ar = "أذكاري الخاصة",
            title_en = "My Custom Adhkar",
            icon = "favorite_border",
            description_ar = "أذكارك وأدعيتك الشخصية المضافة",
            description_en = "Your personal custom adhkar and supplications",
            file = ""
        )

        fun customItemId(entityId: Long): String = "$CUSTOM_ITEM_PREFIX$entityId"

        fun parseCustomEntityId(itemId: String): Long? =
            itemId.removePrefix(CUSTOM_ITEM_PREFIX).takeIf { itemId.startsWith(CUSTOM_ITEM_PREFIX) }?.toLongOrNull()
    }
}
