package com.logicart.sakinah.core.data.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import com.logicart.sakinah.core.design.ThemeMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsPersistenceTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun createRepository(scope: TestScope): SettingsRepository {
        val file = tempFolder.newFile("test_prefs_${System.nanoTime()}.preferences_pb")
        val dataStore: DataStore<Preferences> = PreferenceDataStoreFactory.create(
            scope = scope.backgroundScope,
            produceFile = { file }
        )
        return SettingsRepository(dataStore)
    }

    @Test
    fun `defaults use Art theme mode, system language, no location, biometric off`() = runTest(UnconfinedTestDispatcher()) {
        val repo = createRepository(this)
        assertEquals(ThemeMode.ART, repo.themeMode.first())
        assertEquals("SYSTEM", repo.language.first())
        assertNull(repo.userLocation.first())
        assertFalse(repo.biometricEnabled.first())
    }

    @Test
    fun `theme mode persists and toggles between Art and Logic`() = runTest(UnconfinedTestDispatcher()) {
        val repo = createRepository(this)
        repo.toggleThemeMode()
        assertEquals(ThemeMode.LOGIC, repo.getThemeMode())
        repo.toggleThemeMode()
        assertEquals(ThemeMode.ART, repo.getThemeMode())
        repo.setThemeMode(ThemeMode.LOGIC)
        assertEquals(ThemeMode.LOGIC, repo.themeMode.first())
    }

    @Test
    fun `language, location, and biometric flag persist`() = runTest(UnconfinedTestDispatcher()) {
        val repo = createRepository(this)
        repo.setLanguage("AR")
        repo.setUserLocation(UserLocation(30.0444, 31.2357, "Cairo"))
        repo.setBiometricEnabled(true)

        assertEquals("AR", repo.language.first())
        val location = repo.getCurrentLocation()
        assertEquals(30.0444, location?.latitude ?: 0.0, 1e-6)
        assertEquals(31.2357, location?.longitude ?: 0.0, 1e-6)
        assertEquals("Cairo", location?.name)
        assertTrue(repo.biometricEnabled.first())
    }
}
