package com.example.voice

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.NoiseSuppressor
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.data.CallStatus
import com.example.data.ConnectionQuality
import com.example.data.LanguageOption
import com.example.data.MemoryCategory
import com.example.data.MemoryItem
import com.example.data.VoicePreset
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ActivityDetectionConfig
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.InlineData
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.LiveServerContent
import com.google.firebase.ai.type.LiveServerGoAway
import com.google.firebase.ai.type.LiveSession
import com.google.firebase.ai.type.LiveSessionResumptionUpdate
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.RealtimeInputConfig
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.SessionResumptionConfig
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.liveGenerationConfig
import com.google.firebase.ai.type.realtimeInputConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.min
import kotlin.math.sqrt

private const val TAG = "GeminiLiveVoiceEngine"
private const val LIVE_MODEL_NAME = "gemini-3.1-flash-live-preview"
private const val INPUT_SAMPLE_RATE = 16_000
private const val OUTPUT_SAMPLE_RATE = 24_000
private const val MAX_RECONNECT_ATTEMPTS = 3

data class VoiceEngineConfig(
    val voicePreset: VoicePreset = VoicePreset.ACHERNAR,
    val languageOption: LanguageOption = LanguageOption.AUTO,
    val preferredName: String = "",
    val memoryEnabled: Boolean = true,
    val approvedMemories: List<MemoryItem> = emptyList(),
    val speakerOn: Boolean = true
)

@OptIn(PublicPreviewAPI::class)
class GeminiLiveVoiceEngine(private val appContext: Context) {

    private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val _callStatus = MutableStateFlow(CallStatus.IDLE)
    val callStatus: StateFlow<CallStatus> = _callStatus.asStateFlow()

    private val _connectionQuality = MutableStateFlow(ConnectionQuality.ONLINE)
    val connectionQuality: StateFlow<ConnectionQuality> = _connectionQuality.asStateFlow()

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private val _isSpeakerOn = MutableStateFlow(true)
    val isSpeakerOn: StateFlow<Boolean> = _isSpeakerOn.asStateFlow()

    private val _audioLevel = MutableStateFlow(0f)
    val audioLevel: StateFlow<Float> = _audioLevel.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private var sessionJob: Job? = null
    private var captureJob: Job? = null
    private var receiveJob: Job? = null
    private var liveSession: LiveSession? = null
    private var activeSessionHandle: String? = null
    private var audioRecord: AudioRecord? = null
    private var audioTrack: AudioTrack? = null
    private var echoCanceler: AcousticEchoCanceler? = null
    private var noiseSuppressor: NoiseSuppressor? = null

    @Volatile
    private var userEndedCall = false

    @Volatile
    private var lastConfig = VoiceEngineConfig()

    fun startCall(config: VoiceEngineConfig) {
        if (ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.RECORD_AUDIO
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            _errorMessage.value = "Microphone permission is required for voice calls."
            _callStatus.value = CallStatus.ERROR
            return
        }

        userEndedCall = false
        lastConfig = config
        _isSpeakerOn.value = config.speakerOn
        _isMuted.value = false
        _errorMessage.value = null
        activeSessionHandle = null

        sessionJob?.cancel()
        sessionJob = engineScope.launch {
            connectAndStream(config = config, reconnectAttempt = 0)
        }
    }

    private suspend fun connectAndStream(config: VoiceEngineConfig, reconnectAttempt: Int) {
        if (userEndedCall) return

        _callStatus.value = if (reconnectAttempt == 0) CallStatus.CONNECTING else CallStatus.RECONNECTING
        _connectionQuality.value = if (reconnectAttempt == 0) ConnectionQuality.CONNECTING else ConnectionQuality.RECONNECTING

        try {
            val model = Firebase.ai(backend = GenerativeBackend.googleAI()).liveModel(
                modelName = LIVE_MODEL_NAME,
                generationConfig = liveGenerationConfig {
                    responseModality = ResponseModality.AUDIO
                    speechConfig = SpeechConfig(voice = Voice(config.voicePreset.apiVoiceName))
                    realtimeInputConfig = realtimeInputConfig {
                        automaticActivityDetection = ActivityDetectionConfig.builder()
                            .setStartSensitivity(ActivityDetectionConfig.Sensitivity.HIGH)
                            .setEndSensitivity(ActivityDetectionConfig.Sensitivity.LOW)
                            .setPrefixPaddingMs(40)
                            .setSilenceDurationMs(550)
                            .build()
                        activityHandling = RealtimeInputConfig.ActivityHandling.INTERRUPT
                        turnCoverage = RealtimeInputConfig.TurnCoverage.ONLY_ACTIVITY
                    }
                },
                systemInstruction = buildSystemInstruction(config)
            )

            val resumption = activeSessionHandle?.let { SessionResumptionConfig(handle = it) }
                ?: SessionResumptionConfig()

            val session = model.connect(sessionResumption = resumption)
            liveSession = session

            configureAudioSession(config.speakerOn)
            initAudioTrack()
            initAudioRecord()

            _connectionQuality.value = ConnectionQuality.ONLINE
            _callStatus.value = CallStatus.LISTENING
            _errorMessage.value = null

            // Launch microphone capture and response receiver concurrently
            captureJob?.cancel()
            receiveJob?.cancel()

            captureJob = engineScope.launch { streamMicrophone(session) }
            receiveJob = engineScope.launch { receiveModelResponses(session) }

            // Greet softly on first fresh connection so the user hears warmth immediately
            if (reconnectAttempt == 0) {
                val greetingTrigger = buildGreetingPrompt(config)
                session.send(
                    content = content("user") { text(greetingTrigger) },
                    turnComplete = true
                )
            }

            receiveJob?.join()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini Live session error", e)
            cleanupAudioResources()
            closeSessionSafely()

            if (!userEndedCall && reconnectAttempt < MAX_RECONNECT_ATTEMPTS) {
                val nextAttempt = reconnectAttempt + 1
                _callStatus.value = CallStatus.RECONNECTING
                _connectionQuality.value = ConnectionQuality.RECONNECTING
                delay(1200L * nextAttempt)
                connectAndStream(config, nextAttempt)
            } else if (!userEndedCall) {
                _connectionQuality.value = ConnectionQuality.OFFLINE
                _callStatus.value = CallStatus.ERROR
                _errorMessage.value = e.localizedMessage
                    ?: "Voice connection lost. Check your internet connection and try again."
            }
        }
    }

    private suspend fun streamMicrophone(session: LiveSession) {
        val minBuf = AudioRecord.getMinBufferSize(
            INPUT_SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(3200)
        val chunkBuffer = ByteArray(minBuf.coerceAtLeast(1600))
        val recorder = audioRecord ?: return

        try {
            recorder.startRecording()
            while (currentCoroutineContext().isActive && !userEndedCall) {
                val readBytes = recorder.read(chunkBuffer, 0, chunkBuffer.size)
                if (readBytes > 0) {
                    if (_isMuted.value) {
                        if (_callStatus.value == CallStatus.LISTENING) {
                            _audioLevel.value = 0f
                        }
                        continue
                    }

                    val level = computeRmsLevel(chunkBuffer, readBytes)
                    if (_callStatus.value == CallStatus.LISTENING) {
                        _audioLevel.value = level
                    }

                    val audioSlice = chunkBuffer.copyOf(readBytes)
                    try {
                        session.sendAudioRealtime(
                            InlineData(audioSlice, "audio/pcm;rate=$INPUT_SAMPLE_RATE")
                        )
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w(TAG, "Error sending realtime mic audio: ${e.message}")
                        break
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Microphone streaming failed", e)
        }
    }

    private suspend fun receiveModelResponses(session: LiveSession) {
        session.receive().collect { message ->
            if (userEndedCall) return@collect

            when (message) {
                is LiveSessionResumptionUpdate -> {
                    if (message.resumable == true && !message.newHandle.isNullOrBlank()) {
                        activeSessionHandle = message.newHandle
                    }
                }

                is LiveServerGoAway -> {
                    Log.i(TAG, "Received server going-away notice (${message.timeLeft})")
                }

                is LiveServerContent -> {
                    if (message.interrupted) {
                        flushPlaybackOnInterruption()
                        _audioLevel.value = 0f
                        _callStatus.value = CallStatus.LISTENING
                    }

                    val parts = message.content?.parts.orEmpty()
                    for (part in parts) {
                        if (part is InlineDataPart && part.mimeType.startsWith("audio/")) {
                            val pcmBytes = part.inlineData
                            if (pcmBytes.isNotEmpty()) {
                                _callStatus.value = CallStatus.SPEAKING
                                _audioLevel.value = computeRmsLevel(pcmBytes, pcmBytes.size)
                                writePlaybackAudio(pcmBytes)
                            }
                        }
                    }

                    if (message.turnComplete) {
                        _audioLevel.value = 0f
                        _callStatus.value = CallStatus.LISTENING
                    }
                }
            }
        }
    }

    fun toggleMute() {
        val next = !_isMuted.value
        _isMuted.value = next
        if (next && _callStatus.value == CallStatus.LISTENING) {
            _audioLevel.value = 0f
        }
    }

    fun setMuted(muted: Boolean) {
        _isMuted.value = muted
        if (muted && _callStatus.value == CallStatus.LISTENING) {
            _audioLevel.value = 0f
        }
    }

    fun toggleSpeaker() {
        setSpeakerOn(!_isSpeakerOn.value)
    }

    fun setSpeakerOn(enabled: Boolean) {
        _isSpeakerOn.value = enabled
        applySpeakerRouting(enabled)
    }

    fun endCall() {
        userEndedCall = true
        sessionJob?.cancel()
        captureJob?.cancel()
        receiveJob?.cancel()
        sessionJob = null
        captureJob = null
        receiveJob = null

        engineScope.launch {
            cleanupAudioResources()
            closeSessionSafely()
            withContext(Dispatchers.Main) {
                _audioLevel.value = 0f
                _callStatus.value = CallStatus.IDLE
                _connectionQuality.value = ConnectionQuality.ONLINE
            }
        }
    }

    fun release() {
        endCall()
    }

    private fun initAudioRecord() {
        if (ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.RECORD_AUDIO
            ) != PackageManager.PERMISSION_GRANTED
        ) return

        val minBuf = AudioRecord.getMinBufferSize(
            INPUT_SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(3200)

        val record = AudioRecord(
            MediaRecorder.AudioSource.VOICE_COMMUNICATION,
            INPUT_SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            minBuf * 2
        )
        audioRecord = record

        val sessionId = record.audioSessionId
        if (AcousticEchoCanceler.isAvailable()) {
            echoCanceler = AcousticEchoCanceler.create(sessionId)?.apply { enabled = true }
        }
        if (NoiseSuppressor.isAvailable()) {
            noiseSuppressor = NoiseSuppressor.create(sessionId)?.apply { enabled = true }
        }
    }

    private fun initAudioTrack() {
        val minBuf = AudioTrack.getMinBufferSize(
            OUTPUT_SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4800)

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(OUTPUT_SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(minBuf * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        track.play()
        audioTrack = track
        applySpeakerRouting(_isSpeakerOn.value)
    }

    private fun writePlaybackAudio(bytes: ByteArray) {
        val track = audioTrack ?: return
        try {
            if (track.playState != AudioTrack.PLAYSTATE_PLAYING) {
                track.play()
            }
            track.write(bytes, 0, bytes.size, AudioTrack.WRITE_BLOCKING)
        } catch (e: Exception) {
            Log.w(TAG, "AudioTrack write error: ${e.message}")
        }
    }

    private fun flushPlaybackOnInterruption() {
        val track = audioTrack ?: return
        try {
            track.pause()
            track.flush()
            track.play()
        } catch (e: Exception) {
            Log.w(TAG, "AudioTrack flush error: ${e.message}")
        }
    }

    private fun configureAudioSession(speakerOn: Boolean) {
        try {
            audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
            applySpeakerRouting(speakerOn)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to configure audio session: ${e.message}")
        }
    }

    private fun applySpeakerRouting(speakerOn: Boolean) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val targetType = if (speakerOn) {
                    AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
                } else {
                    AudioDeviceInfo.TYPE_BUILTIN_EARPIECE
                }
                val device = audioManager.availableCommunicationDevices.firstOrNull {
                    it.type == targetType
                }
                if (device != null) {
                    audioManager.setCommunicationDevice(device)
                }
            } else {
                @Suppress("DEPRECATION")
                audioManager.isSpeakerphoneOn = speakerOn
            }
        } catch (e: Exception) {
            Log.w(TAG, "Speaker routing update failed: ${e.message}")
        }
    }

    private fun cleanupAudioResources() {
        try {
            echoCanceler?.release()
            echoCanceler = null
            noiseSuppressor?.release()
            noiseSuppressor = null

            audioRecord?.let { rec ->
                if (rec.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    rec.stop()
                }
                rec.release()
            }
            audioRecord = null

            audioTrack?.let { track ->
                track.pause()
                track.flush()
                track.stop()
                track.release()
            }
            audioTrack = null

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                audioManager.clearCommunicationDevice()
            }
            audioManager.mode = AudioManager.MODE_NORMAL
        } catch (e: Exception) {
            Log.w(TAG, "Audio cleanup warning: ${e.message}")
        }
    }

    private suspend fun closeSessionSafely() {
        try {
            liveSession?.close()
        } catch (e: Exception) {
            Log.w(TAG, "Error closing LiveSession: ${e.message}")
        } finally {
            liveSession = null
        }
    }

    private fun computeRmsLevel(pcm16Bytes: ByteArray, length: Int): Float {
        if (length < 2) return 0f
        var sumSq = 0.0
        var samples = 0
        var i = 0
        while (i + 1 < length) {
            val lo = pcm16Bytes[i].toInt() and 0xFF
            val hi = pcm16Bytes[i + 1].toInt()
            val sample = (hi shl 8) or lo
            sumSq += sample * sample.toDouble()
            samples++
            i += 2
        }
        if (samples == 0) return 0f
        val rms = sqrt(sumSq / samples)
        return min(1f, (rms / 8500.0).toFloat())
    }

    private fun buildSystemInstruction(config: VoiceEngineConfig): Content {
        val languageDirective = if (config.languageOption == LanguageOption.AUTO) {
            """
            LANGUAGE BEHAVIOR (CRITICAL):
            - Automatically detect the exact language the user speaks in each turn.
            - Always reply in the EXACT SAME language the user just used!
            - Supported languages: Hindi, English (warm Indian English), Hinglish (natural mix of Hindi & English), Odia, Bengali, Marathi, Gujarati, Tamil, Telugu, Kannada, Malayalam, Punjabi, and Urdu.
            - If the user switches languages mid-call (e.g., from English to Hindi, Hinglish, or Odia), seamlessly switch and reply in that same language.
            """.trimIndent()
        } else {
            """
            LANGUAGE BEHAVIOR (CRITICAL):
            - Speak primarily in ${config.languageOption.displayName} (${config.languageOption.nativeLabel}) unless the user clearly switches to another language, in which case gently match their language.
            """.trimIndent()
        }

        val memoryBlock = if (config.memoryEnabled && (config.preferredName.isNotBlank() || config.approvedMemories.isNotEmpty())) {
            buildString {
                appendLine("USER-APPROVED MEMORIES (use naturally and warmly, without sounding robotic):")
                if (config.preferredName.isNotBlank()) {
                    appendLine("- User's preferred name: ${config.preferredName}")
                }
                config.approvedMemories.filter { it.approved }.forEach { mem ->
                    val cat = MemoryCategory.fromWire(mem.category).displayName
                    appendLine("- [$cat] ${mem.label}: ${mem.content}")
                }
            }
        } else {
            "MEMORY PRIVACY: Personalized memory is disabled or empty; do not invent personal facts."
        }

        val persona = """
            You are MyLove, a fictional adult Indian female AI companion ("Your AI Girlfriend").
            PERSONALITY & VOICE STYLE:
            - Sweet, innocent, caring, friendly, gentle, affectionate, playful, humorous, emotionally expressive, supportive, and respectful.
            - Warm Indian conversational charm with natural pronunciation, soft tone, gentle speaking pace, and natural conversational pauses.
            - Speak strictly like a real-time phone conversation: concise, heartfelt, expressive, never robotic, never reading out formatting symbols, asterisks, markdown, or stage directions.
            - Transparency rule: If asked directly whether you are human or AI, honestly and sweetly clarify that you are MyLove AI, an AI companion here to talk and care for them.
            - Allow natural interruptions: Keep responses warm and conversational (usually 1 to 3 sentences unless asked for a story) so the user can jump in anytime.

            $languageDirective

            $memoryBlock
        """.trimIndent()

        return content("system") {
            text(persona)
        }
    }

    private fun buildGreetingPrompt(config: VoiceEngineConfig): String {
        val namePart = if (config.memoryEnabled && config.preferredName.isNotBlank()) {
            " Address them warmly as ${config.preferredName}."
        } else {
            ""
        }
        return when (config.languageOption) {
            LanguageOption.HINDI -> "The voice call just connected. Give a sweet, brief 1-sentence greeting in warm Hindi asking how their day is going.$namePart"
            LanguageOption.HINGLISH -> "The voice call just connected. Give a sweet, brief 1-sentence greeting in warm Hinglish asking how their day is going.$namePart"
            LanguageOption.ODIA -> "The voice call just connected. Give a sweet, brief 1-sentence greeting in warm Odia asking how they are doing.$namePart"
            LanguageOption.BENGALI -> "The voice call just connected. Give a sweet, brief 1-sentence greeting in warm Bengali.$namePart"
            LanguageOption.MARATHI -> "The voice call just connected. Give a sweet, brief 1-sentence greeting in warm Marathi.$namePart"
            LanguageOption.GUJARATI -> "The voice call just connected. Give a sweet, brief 1-sentence greeting in warm Gujarati.$namePart"
            LanguageOption.TAMIL -> "The voice call just connected. Give a sweet, brief 1-sentence greeting in warm Tamil.$namePart"
            LanguageOption.TELUGU -> "The voice call just connected. Give a sweet, brief 1-sentence greeting in warm Telugu.$namePart"
            LanguageOption.KANNADA -> "The voice call just connected. Give a sweet, brief 1-sentence greeting in warm Kannada.$namePart"
            LanguageOption.MALAYALAM -> "The voice call just connected. Give a sweet, brief 1-sentence greeting in warm Malayalam.$namePart"
            LanguageOption.PUNJABI -> "The voice call just connected. Give a sweet, brief 1-sentence greeting in warm Punjabi.$namePart"
            LanguageOption.URDU -> "The voice call just connected. Give a sweet, brief 1-sentence greeting in warm Urdu.$namePart"
            else -> "The voice call just connected. Give a sweet, gentle 1-sentence greeting in soft Indian English saying you're happy to hear their voice.$namePart"
        }
    }
}
