package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.myLovePrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "mylove_preferences"
)

data class LocalCompanionPreferences(
    val preferredName: String = "",
    val preferredLanguage: String = LanguageOption.AUTO.code,
    val selectedVoice: String = VoicePreset.ACHERNAR.apiVoiceName,
    val memoryEnabled: Boolean = true,
    val speakerEnabled: Boolean = true,
    val themeMode: String = ThemePreset.DARK_PURPLE_PINK.key,
    val rawAudioStorageEnabled: Boolean = false
)

class LocalPreferencesRepository(private val context: Context) {
    private val dataStore = context.applicationContext.myLovePrefsDataStore

    private object Keys {
        val PREFERRED_NAME = stringPreferencesKey("preferred_name")
        val PREFERRED_LANGUAGE = stringPreferencesKey("preferred_language")
        val SELECTED_VOICE = stringPreferencesKey("selected_voice")
        val MEMORY_ENABLED = booleanPreferencesKey("memory_enabled")
        val SPEAKER_ENABLED = booleanPreferencesKey("speaker_enabled")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val RAW_AUDIO_STORAGE = booleanPreferencesKey("raw_audio_storage_enabled")
    }

    val preferencesFlow: Flow<LocalCompanionPreferences> = dataStore.data.map { prefs ->
        LocalCompanionPreferences(
            preferredName = prefs[Keys.PREFERRED_NAME] ?: "",
            preferredLanguage = prefs[Keys.PREFERRED_LANGUAGE] ?: LanguageOption.AUTO.code,
            selectedVoice = prefs[Keys.SELECTED_VOICE] ?: VoicePreset.ACHERNAR.apiVoiceName,
            memoryEnabled = prefs[Keys.MEMORY_ENABLED] ?: true,
            speakerEnabled = prefs[Keys.SPEAKER_ENABLED] ?: true,
            themeMode = prefs[Keys.THEME_MODE] ?: ThemePreset.DARK_PURPLE_PINK.key,
            rawAudioStorageEnabled = prefs[Keys.RAW_AUDIO_STORAGE] ?: false
        )
    }

    suspend fun setPreferredName(name: String) {
        dataStore.edit { it[Keys.PREFERRED_NAME] = name.trim().take(60) }
    }

    suspend fun setPreferredLanguage(languageCode: String) {
        dataStore.edit { it[Keys.PREFERRED_LANGUAGE] = languageCode }
    }

    suspend fun setSelectedVoice(voiceApiName: String) {
        dataStore.edit { it[Keys.SELECTED_VOICE] = voiceApiName }
    }

    suspend fun setMemoryEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.MEMORY_ENABLED] = enabled }
    }

    suspend fun setSpeakerEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.SPEAKER_ENABLED] = enabled }
    }

    suspend fun setThemeMode(themeKey: String) {
        dataStore.edit { it[Keys.THEME_MODE] = themeKey }
    }

    suspend fun setRawAudioStorageEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.RAW_AUDIO_STORAGE] = enabled }
    }

    suspend fun applyFromCloudProfile(profile: UserProfile) {
        dataStore.edit { prefs ->
            prefs[Keys.PREFERRED_NAME] = profile.preferredName
            prefs[Keys.PREFERRED_LANGUAGE] = profile.preferredLanguage
            prefs[Keys.SELECTED_VOICE] = profile.selectedVoice
            prefs[Keys.MEMORY_ENABLED] = profile.memoryEnabled
            prefs[Keys.SPEAKER_ENABLED] = profile.speakerEnabled
            prefs[Keys.THEME_MODE] = profile.themeMode
            prefs[Keys.RAW_AUDIO_STORAGE] = profile.rawAudioStorageEnabled
        }
    }
}
