package com.logicart.sakinah.core.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReminderAudioPathTest {

    @Test
    fun `salawat resolves to salawat mp3`() {
        assertEquals(
            "audio/reminders/salawat.mp3",
            ReminderAudioService.resolveAssetPath(
                type = ReminderAudioService.TYPE_SALAWAT,
                prayer = null,
                isFriday = false
            )
        )
    }

    @Test
    fun `prep maps each prayer to corresponding mp3`() {
        assertEquals(
            "audio/reminders/prep_fajr.mp3",
            ReminderAudioService.resolveAssetPath(ReminderAudioService.TYPE_PREP, "FAJR", isFriday = false)
        )
        assertEquals(
            "audio/reminders/prep_dhuhr.mp3",
            ReminderAudioService.resolveAssetPath(ReminderAudioService.TYPE_PREP, "DHUHR", isFriday = false)
        )
        assertEquals(
            "audio/reminders/prep_jumuah.mp3",
            ReminderAudioService.resolveAssetPath(ReminderAudioService.TYPE_PREP, "DHUHR", isFriday = true)
        )
        assertEquals(
            "audio/reminders/prep_asr.mp3",
            ReminderAudioService.resolveAssetPath(ReminderAudioService.TYPE_PREP, "ASR", isFriday = false)
        )
        assertEquals(
            "audio/reminders/prep_maghrib.mp3",
            ReminderAudioService.resolveAssetPath(ReminderAudioService.TYPE_PREP, "MAGHRIB", isFriday = false)
        )
        assertEquals(
            "audio/reminders/prep_isha.mp3",
            ReminderAudioService.resolveAssetPath(ReminderAudioService.TYPE_PREP, "ISHA", isFriday = false)
        )
        assertEquals(
            "audio/reminders/prep_qiyam.mp3",
            ReminderAudioService.resolveAssetPath(ReminderAudioService.TYPE_PREP, "QIYAM", isFriday = false)
        )
    }

    @Test
    fun `unknown reminder type or prayer returns null`() {
        assertNull(
            ReminderAudioService.resolveAssetPath(ReminderAudioService.TYPE_PREP, "UNKNOWN", isFriday = false)
        )
        assertNull(
            ReminderAudioService.resolveAssetPath("OTHER", "FAJR", isFriday = false)
        )
    }
}
