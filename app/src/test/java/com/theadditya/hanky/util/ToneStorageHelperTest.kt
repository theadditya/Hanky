package com.theadditya.hanky.util

import com.theadditya.hanky.service.AlarmSoundController
import org.junit.Assert.assertEquals
import org.junit.Test

class ToneStorageHelperTest {

    @Test
    fun sanitizeExtensionUsesKnownAudioExtensionFromDisplayName() {
        assertEquals("mp3", ToneStorageHelper.sanitizeExtension("audio/mpeg", "my_tone.MP3"))
        assertEquals("wav", ToneStorageHelper.sanitizeExtension(null, "chime.wav"))
        assertEquals("ogg", ToneStorageHelper.sanitizeExtension("audio/ogg", "custom"))
        assertEquals("audio", ToneStorageHelper.sanitizeExtension(null, "no_ext"))
    }

    @Test
    fun toneKindsAndPlaybackModesAreDistinct() {
        assertEquals(2, AlarmSoundController.ToneKind.entries.size)
        assertEquals(5, AlarmSoundController.PlaybackMode.entries.size)
    }
}
