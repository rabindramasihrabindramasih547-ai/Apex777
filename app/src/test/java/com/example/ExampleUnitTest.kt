package com.example

import com.example.data.CallStatus
import com.example.data.ConnectionQuality
import com.example.data.LanguageOption
import com.example.data.LocalCompanionPreferences
import com.example.data.MemoryCategory
import com.example.data.MemoryItem
import com.example.data.ThemePreset
import com.example.data.UserProfile
import com.example.data.VoicePreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `default voice is sweet and innocent female`() {
        val prefs = LocalCompanionPreferences()
        assertEquals("Achernar", prefs.selectedVoice)
        assertEquals(VoicePreset.ACHERNAR, VoicePreset.fromApiName(prefs.selectedVoice))
        assertEquals(VoicePreset.ACHERNAR, VoicePreset.fromApiName("unknown"))
    }

    @Test
    fun `all 13 requested languages plus auto are supported`() {
        val expectedCodes = setOf(
            "Auto", "Hindi", "English", "Hinglish", "Odia", "Bengali",
            "Marathi", "Gujarati", "Tamil", "Telugu", "Kannada", "Malayalam", "Punjabi", "Urdu"
        )
        assertEquals(expectedCodes, LanguageOption.entries.map { it.code }.toSet())
        assertEquals(LanguageOption.AUTO, LanguageOption.fromCode("Auto"))
        assertEquals(LanguageOption.ODIA, LanguageOption.fromCode("odia"))
    }

    @Test
    fun `privacy defaults disable raw voice recording storage`() {
        val prefs = LocalCompanionPreferences()
        assertFalse(prefs.rawAudioStorageEnabled)
        assertTrue(prefs.memoryEnabled)
        assertTrue(prefs.speakerEnabled)

        val profile = UserProfile()
        assertFalse(profile.rawAudioStorageEnabled)
        assertEquals(ThemePreset.DARK_PURPLE_PINK.key, profile.themeMode)
    }

    @Test
    fun `memory item and categories deserialize safely`() {
        val item = MemoryItem(label = "Music", content = "Indie acoustic", approved = true)
        assertEquals("", item.id)
        assertEquals(MemoryCategory.INTEREST.wireValue, item.category)
        assertEquals(MemoryCategory.PREFERRED_NAME, MemoryCategory.fromWire("PREFERRED_NAME"))
        assertEquals(MemoryCategory.INTEREST, MemoryCategory.fromWire("UNKNOWN_CATEGORY"))
    }

    @Test
    fun `call and connection enums include reconnection states`() {
        assertTrue(CallStatus.RECONNECTING in CallStatus.entries)
        assertTrue(ConnectionQuality.RECONNECTING in ConnectionQuality.entries)
    }
}
