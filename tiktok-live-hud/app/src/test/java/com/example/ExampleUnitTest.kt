package com.example

import com.example.audio.SoundType
import com.example.model.GiftEvent
import com.example.model.HudCustomizationSettings
import com.example.model.LiveStreamState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun testLiveStreamStateDefaults() {
        val state = LiveStreamState()
        assertEquals(0L, state.totalLikes)
        assertEquals(0, state.roseCount)
        assertFalse(state.isConnected)
        assertFalse(state.isSoundMuted)
    }

    @Test
    fun testGiftEventCreation() {
        val gift = GiftEvent(
            senderName = "Fan_01",
            giftName = "Роза 🌹",
            count = 5,
            diamondCost = 5
        )
        assertEquals(5, gift.count)
        assertTrue(gift.giftName.contains("Роза"))
    }

    @Test
    fun testCustomizationSettingsDefaults() {
        val settings = HudCustomizationSettings()
        assertTrue(settings.soundAlertsEnabled)
        assertTrue(settings.playSoundOnRose)
        assertEquals(SoundType.ROSE_MAGIC, settings.roseSound)
        assertEquals(SoundType.LIKE_POP, settings.likeSound)
        assertEquals(50, settings.likeInterval)
    }

    @Test
    fun testCustomSoundItemAndSettings() {
        val customSound = com.example.audio.CustomSoundItem(
            id = "rec_123",
            title = "Дякую за троянду!",
            filePath = "/data/user/0/com.example/recordings/test.m4a",
            isRecorded = true,
            durationSeconds = 4
        )
        assertEquals("rec_123", customSound.id)
        assertTrue(customSound.isRecorded)

        val settings = HudCustomizationSettings(
            customRoseSoundPath = customSound.filePath,
            customRoseSoundTitle = customSound.title
        )
        assertEquals(customSound.filePath, settings.customRoseSoundPath)
        assertEquals("Дякую за троянду!", settings.customRoseSoundTitle)
    }

    @Test
    fun testRealLiveStreamStateTracking() {
        val state = LiveStreamState(
            username = "khaby.lame",
            isConnected = true,
            isRealStream = true,
            isWaitingForStreamToStart = false,
            totalLikes = 4520L,
            viewerCount = 340
        )
        assertEquals("khaby.lame", state.username)
        assertTrue(state.isRealStream)
        assertFalse(state.isWaitingForStreamToStart)
        assertEquals(4520L, state.totalLikes)
    }
}
