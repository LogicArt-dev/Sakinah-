package com.logicart.sakinah.core.athkar

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.logicart.sakinah.core.data.db.SakinahDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AthkarCounterTest {

    private lateinit var context: Context
    private lateinit var database: SakinahDatabase
    private lateinit var repository: AthkarRepository

    private val sampleItem = AthkarItem(
        id = "tasbih_1",
        arabic = "سُبْحَانَ اللَّهِ",
        count = 3,
        reference = "Sahih Muslim"
    )

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, SakinahDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = AthkarRepository(context, database.athkarProgressDao(), database.customDhikrDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `increment persists progress and marks completed at target`() = runTest {
        repository.incrementItem("morning", sampleItem)
        val afterOne = database.athkarProgressDao().getOne("morning", sampleItem.id)
        assertEquals(1, afterOne?.currentCount)
        assertEquals(3, afterOne?.targetCount)
        assertFalse(afterOne?.completed ?: true)

        repository.incrementItem("morning", sampleItem)
        val afterTwo = database.athkarProgressDao().getOne("morning", sampleItem.id)
        assertEquals(2, afterTwo?.currentCount)
        assertFalse(afterTwo?.completed ?: true)

        repository.incrementItem("morning", sampleItem)
        val afterThree = database.athkarProgressDao().getOne("morning", sampleItem.id)
        assertEquals(3, afterThree?.currentCount)
        assertTrue(afterThree?.completed ?: false)
    }

    @Test
    fun `increment past target caps currentCount and stays completed`() = runTest {
        repeat(5) {
            repository.incrementItem("morning", sampleItem)
        }
        val entity = database.athkarProgressDao().getOne("morning", sampleItem.id)
        assertEquals(3, entity?.currentCount)
        assertTrue(entity?.completed ?: false)
    }

    @Test
    fun `reset removes persisted item progress`() = runTest {
        repository.incrementItem("morning", sampleItem)
        repository.resetItem("morning", sampleItem.id)
        val entity = database.athkarProgressDao().getOne("morning", sampleItem.id)
        assertNull(entity)
        val list = repository.observeCategoryProgress("morning").first()
        assertTrue(list.isEmpty())
    }

    @Test
    fun `category progress flow isolates categories`() = runTest {
        repository.incrementItem("morning", sampleItem)
        repository.incrementItem("evening", sampleItem)
        assertEquals(1, repository.observeCategoryProgress("morning").first().size)
        assertEquals(1, repository.observeCategoryProgress("evening").first().size)
        assertEquals(2, repository.observeAllProgress().first().size)
    }
}
