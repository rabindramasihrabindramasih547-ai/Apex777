package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CallStatus
import com.example.data.ConnectionQuality
import com.example.data.LanguageOption
import com.example.data.LocalCompanionPreferences
import com.example.data.LocalPreferencesRepository
import com.example.data.MemoryItem
import com.example.data.VoicePreset
import com.example.voice.GeminiLiveVoiceEngine
import com.example.voice.VoiceEngineConfig
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.sin

data class HomeVoiceUiState(
    val callStatus: CallStatus = CallStatus.IDLE,
    val connectionQuality: ConnectionQuality = ConnectionQuality.ONLINE,
    val isMuted: Boolean = false,
    val isSpeakerOn: Boolean = true,
    val audioLevel: Float = 0f,
    val waveformBars: List<Float> = List(26) { 0.14f },
    val preferences: LocalCompanionPreferences = LocalCompanionPreferences(),
    val errorMessage: String? = null
)

class HomeViewModel @JvmOverloads constructor(
    application: Application,
    private val localPrefsRepo: LocalPreferencesRepository = LocalPreferencesRepository(application),
    private val voiceEngine: GeminiLiveVoiceEngine = GeminiLiveVoiceEngine(application)
) : AndroidViewModel(application) {

    private val _waveformBars = MutableStateFlow(List(26) { 0.14f })
    private val _dismissedError = MutableStateFlow<String?>(null)
    private var syncedMemories: List<MemoryItem> = emptyList()

    val preferences: StateFlow<LocalCompanionPreferences> = localPrefsRepo.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = LocalCompanionPreferences()
        )

    private val voiceSignals = combine(
        voiceEngine.callStatus,
        voiceEngine.connectionQuality,
        voiceEngine.isMuted,
        voiceEngine.isSpeakerOn,
        voiceEngine.audioLevel
    ) { status, quality, muted, speaker, level ->
        VoiceSignalTuple(status, quality, muted, speaker, level)
    }

    val uiState: StateFlow<HomeVoiceUiState> = combine(
        voiceSignals,
        _waveformBars,
        preferences,
        voiceEngine.errorMessage,
        _dismissedError
    ) { signals, bars, prefs, err, dismissed ->
        val visibleError = if (err != null && err != dismissed) err else null
        HomeVoiceUiState(
            callStatus = signals.status,
            connectionQuality = signals.quality,
            isMuted = signals.muted,
            isSpeakerOn = signals.speaker,
            audioLevel = signals.level,
            waveformBars = bars,
            preferences = prefs,
            errorMessage = visibleError
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = HomeVoiceUiState()
    )

    init {
        viewModelScope.launch {
            var phase = 0f
            while (true) {
                val status = voiceEngine.callStatus.value
                val level = voiceEngine.audioLevel.value
                val muted = voiceEngine.isMuted.value

                val bars = List(26) { index ->
                    val centerDist = kotlin.math.abs(index - 12.5f) / 12.5f
                    val envelope = (1f - centerDist * 0.65f).coerceIn(0.25f, 1f)
                    when {
                        status == CallStatus.IDLE || status == CallStatus.ERROR -> {
                            // Soft resting ambient pulse matching reference symmetric silhouette
                            val base = 0.14f + 0.08f * ((sin(phase * 0.6f + index * 0.45f) + 1f) * 0.5f)
                            (base * envelope).coerceIn(0.08f, 0.35f)
                        }
                        status == CallStatus.LISTENING && muted -> {
                            0.10f * envelope
                        }
                        status == CallStatus.CONNECTING || status == CallStatus.RECONNECTING -> {
                            val wave = (sin(phase * 1.6f + index * 0.5f) + 1f) * 0.5f
                            ((0.18f + wave * 0.30f) * envelope).coerceIn(0.10f, 0.65f)
                        }
                        else -> {
                            val activeAmplitude = level.coerceIn(0.08f, 1.0f)
                            val harmonic = (sin(phase * 2.4f + index * 0.65f) + 1f) * 0.5f
                            val secondary = (sin(phase * 1.3f - index * 0.4f) + 1f) * 0.5f
                            val combined = 0.22f + activeAmplitude * (0.45f * harmonic + 0.35f * secondary)
                            (combined * envelope).coerceIn(0.10f, 1.0f)
                        }
                    }
                }
                _waveformBars.value = bars
                phase += 0.28f
                delay(55L)
            }
        }
    }

    fun updateSyncedMemories(memories: List<MemoryItem>) {
        syncedMemories = memories
    }

    fun startVoiceCall() {
        _dismissedError.value = null
        val prefs = preferences.value
        voiceEngine.startCall(
            VoiceEngineConfig(
                voicePreset = VoicePreset.fromApiName(prefs.selectedVoice),
                languageOption = LanguageOption.fromCode(prefs.preferredLanguage),
                preferredName = prefs.preferredName,
                memoryEnabled = prefs.memoryEnabled,
                approvedMemories = syncedMemories,
                speakerOn = prefs.speakerEnabled
            )
        )
    }

    fun endVoiceCall() {
        voiceEngine.endCall()
    }

    fun toggleMute() {
        voiceEngine.toggleMute()
    }

    fun toggleSpeaker() {
        val next = !voiceEngine.isSpeakerOn.value
        voiceEngine.setSpeakerOn(next)
        viewModelScope.launch {
            localPrefsRepo.setSpeakerEnabled(next)
        }
    }

    fun dismissError() {
        _dismissedError.value = voiceEngine.errorMessage.value
    }

    fun setPreferredName(name: String) {
        viewModelScope.launch { localPrefsRepo.setPreferredName(name) }
    }

    fun setPreferredLanguage(languageCode: String) {
        viewModelScope.launch { localPrefsRepo.setPreferredLanguage(languageCode) }
    }

    fun setSelectedVoice(voiceApiName: String) {
        viewModelScope.launch { localPrefsRepo.setSelectedVoice(voiceApiName) }
    }

    fun setMemoryEnabled(enabled: Boolean) {
        viewModelScope.launch { localPrefsRepo.setMemoryEnabled(enabled) }
    }

    fun setSpeakerDefault(enabled: Boolean) {
        voiceEngine.setSpeakerOn(enabled)
        viewModelScope.launch { localPrefsRepo.setSpeakerEnabled(enabled) }
    }

    fun setThemeMode(themeKey: String) {
        viewModelScope.launch { localPrefsRepo.setThemeMode(themeKey) }
    }

    fun setRawAudioStorageEnabled(enabled: Boolean) {
        viewModelScope.launch { localPrefsRepo.setRawAudioStorageEnabled(enabled) }
    }

    override fun onCleared() {
        super.onCleared()
        voiceEngine.release()
    }

    private data class VoiceSignalTuple(
        val status: CallStatus,
        val quality: ConnectionQuality,
        val muted: Boolean,
        val speaker: Boolean,
        val level: Float
    )
}
