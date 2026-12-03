package com.example

import android.content.Context
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.semantics.SemanticsActions
import androidx.test.core.app.ApplicationProvider
import com.example.data.CallStatus
import com.example.data.ConnectionQuality
import com.example.data.LanguageOption
import com.example.data.LocalCompanionPreferences
import com.example.data.UiState
import com.example.data.VoicePreset
import com.example.ui.HomeVoiceUiState
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MemoryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MyLoveTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `app metadata and portrait asset exist`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("MyLove AI", context.getString(R.string.app_name))
        val portraitId = context.resources.getIdentifier(
            "portrait_background",
            "drawable",
            context.packageName
        )
        assertNotEquals(0, portraitId)
    }

    @Test
    fun `supported languages and default sweet female voice match specification`() {
        assertEquals("Achernar", VoicePreset.ACHERNAR.apiVoiceName)
        assertFalse(LocalCompanionPreferences().rawAudioStorageEnabled)
        val expectedLanguages = setOf(
            "Auto", "Hindi", "English", "Hinglish", "Odia", "Bengali",
            "Marathi", "Gujarati", "Tamil", "Telugu", "Kannada", "Malayalam", "Punjabi", "Urdu"
        )
        assertEquals(expectedLanguages, LanguageOption.entries.map { it.code }.toSet())
    }

    @Test
    fun `home screen renders reference controls with portrait and zero text chat inputs`() {
        composeRule.mainClock.autoAdvance = false
        var startClicked = false
        var muteClicked = false
        var speakerClicked = false

        composeRule.setContent {
            MyLoveTheme {
                HomeScreen(
                    uiState = HomeVoiceUiState(
                        callStatus = CallStatus.LISTENING,
                        connectionQuality = ConnectionQuality.ONLINE,
                        isMuted = false,
                        isSpeakerOn = true
                    ),
                    hasMicPermission = true,
                    onRequestMicPermission = {},
                    onStartCall = { startClicked = true },
                    onEndCall = {},
                    onToggleMute = { muteClicked = true },
                    onToggleSpeaker = { speakerClicked = true },
                    onOpenSettings = {},
                    onDismissError = {}
                )
            }
        }
        composeRule.mainClock.advanceTimeByFrame()

        composeRule.onNodeWithTag("portrait_background").assertIsDisplayed()
        composeRule.onNodeWithTag("connection_status_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_top_button").assertIsDisplayed()
        composeRule.onNodeWithTag("talk_pill_button").assertIsDisplayed()
        composeRule.onNodeWithTag("mute_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("mic_call_button").assertIsDisplayed()
        composeRule.onNodeWithTag("speaker_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("end_call_button").assertIsDisplayed()

        // Strictly NO text-chat input box on HomeScreen
        composeRule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.SetText))
            .assertCountEquals(0)

        assertTrue(muteClicked)
        assertTrue(speakerClicked)
        assertFalse(startClicked)
    }

    @Test
    fun `home screen shows mic permission banner when permission denied`() {
        composeRule.mainClock.autoAdvance = false
        var requested = false

        composeRule.setContent {
            MyLoveTheme {
                HomeScreen(
                    uiState = HomeVoiceUiState(callStatus = CallStatus.IDLE),
                    hasMicPermission = false,
                    onRequestMicPermission = { requested = true },
                    onStartCall = {},
                    onEndCall = {},
                    onToggleMute = {},
                    onToggleSpeaker = {},
                    onOpenSettings = {},
                    onDismissError = {}
                )
            }
        }
        composeRule.mainClock.advanceTimeByFrame()

        composeRule.onNodeWithTag("grant_mic_button").assertIsDisplayed().performClick()
        assertTrue(requested)
    }

    @Test
    fun `memory screen exposes privacy switch and sign in prompt when signed out`() {
        var toggledTo: Boolean? = null

        composeRule.setContent {
            MyLoveTheme {
                MemoryScreen(
                    memoryEnabled = true,
                    preferredName = "Aarav",
                    currentUser = null,
                    memoriesState = UiState.Success(emptyList()),
                    actionMessage = null,
                    onToggleMemoryEnabled = { toggledTo = it },
                    onUpdatePreferredName = {},
                    onAddMemory = { _, _, _, _ -> },
                    onUpdateMemory = { _, _, _, _, _ -> },
                    onDeleteMemory = {},
                    onDeleteAllMemories = {},
                    onDismissActionMessage = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("memory_master_switch").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("memory_google_sign_in").assertIsDisplayed()
        assertEquals(false, toggledTo)
    }

    @Test
    fun `settings screen shows voice and language options`() {
        var selectedVoice: VoicePreset? = null

        composeRule.setContent {
            MyLoveTheme {
                SettingsScreen(
                    preferences = LocalCompanionPreferences(),
                    hasMicPermission = true,
                    currentUser = null,
                    onSelectVoice = { selectedVoice = it },
                    onSelectLanguage = {},
                    onRequestMicPermission = {},
                    onToggleSpeakerDefault = {},
                    onToggleMemory = {},
                    onOpenMemoryScreen = {},
                    onToggleRawAudioStorage = {},
                    onClearAllMemories = {},
                    onSelectTheme = {},
                    onSignOut = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("voice_option_achernar").assertIsDisplayed()
        composeRule.onNodeWithTag("voice_option_vindemiatrix").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("lang_chip_auto").assertIsDisplayed()
        composeRule.onNodeWithTag("lang_chip_odia").assertIsDisplayed()
        composeRule.onNodeWithText("Voice Settings").assertIsDisplayed()

        assertEquals(VoicePreset.VINDEMIATRIX, selectedVoice)
    }
}
