package com.logicart.sakinah.core.athkar

import android.content.Context
import com.logicart.sakinah.core.data.db.AthkarProgressDao
import com.logicart.sakinah.core.data.db.AthkarProgressEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AthkarRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dao: AthkarProgressDao
) {
    fun getCategories(): List<AthkarCategory> = AthkarLoader.loadCategories(context)

    fun getCategoryFile(category: AthkarCategory): AthkarFile =
        AthkarLoader.loadCategory(context, category)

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
}
