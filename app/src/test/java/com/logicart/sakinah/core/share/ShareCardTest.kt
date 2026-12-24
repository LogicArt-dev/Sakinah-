package com.logicart.sakinah.core.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ShareCardTest {

    @Test
    fun `bitmap scales cleanly to 1080x1080`() {
        val raw = Bitmap.createBitmap(540, 270, Bitmap.Config.ARGB_8888)
        raw.eraseColor(Color.BLACK)
        val scaled = Bitmap.createScaledBitmap(raw, 1080, 1080, true)
        assertEquals(1080, scaled.width)
        assertEquals(1080, scaled.height)
    }

    @Test
    fun `saveShareBitmapToCache creates PNG in share_images and returns FileProvider URI`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val shareDir = File(context.cacheDir, "share_images").apply {
            deleteRecursively()
            mkdirs()
        }
        val bitmap = Bitmap.createBitmap(1080, 1080, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.BLACK)

        val uri = saveShareBitmapToCache(context, bitmap, surahNumber = 1, ayahNumber = 1)
        assertNotNull("Expected non-null FileProvider URI", uri)
        assertEquals("content", uri?.scheme)
        assertEquals("${context.packageName}.fileprovider", uri?.authority)
        assertTrue("Expected share_images path segment in $uri", uri.toString().contains("share_images"))

        val files = shareDir.listFiles().orEmpty()
        assertEquals(1, files.size)
        assertTrue("Expected non-empty PNG file", files.first().name.endsWith(".png") && files.first().length() > 0L)
    }
}
