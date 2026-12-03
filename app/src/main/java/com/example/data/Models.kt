package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class CallStatus {
    IDLE,
    CONNECTING,
    LISTENING,
    SPEAKING,
    RECONNECTING,
    ERROR
}

enum class ConnectionQuality {
    ONLINE,
    CONNECTING,
    RECONNECTING,
    OFFLINE
}

enum class VoicePreset(
    val apiVoiceName: String,
    val displayTitle: String,
    val subtitle: String
) {
    ACHERNAR("Achernar", "Sweet & Innocent Female", "Soft, warm, and gentle tone (Default)"),
    VINDEMIATRIX("Vindemiatrix", "Gentle & Caring Female", "Calm, tender, and soothing"),
    SULAFAT("Sulafat", "Warm & Affectionate Female", "Expressive, heartfelt, and comforting"),
    LEDA("Leda", "Playful & Youthful Female", "Bright, cheerful, and light-hearted"),
    AOEDE("Aoede", "Breezy & Friendly Female", "Natural, lively, and uplifting"),
    DESPINA("Despina", "Smooth & Serene Female", "Soft-spoken and relaxing");

    companion object {
        fun fromApiName(raw: String): VoicePreset =
            entries.firstOrNull { it.apiVoiceName.equals(raw, ignoreCase = true) } ?: ACHERNAR
    }
}

enum class LanguageOption(
    val code: String,
    val displayName: String,
    val nativeLabel: String
) {
    AUTO("Auto", "Automatic", "Auto-detect spoken language"),
    HINDI("Hindi", "Hindi", "हिन्दी"),
    ENGLISH("English", "English", "English (India)"),
    HINGLISH("Hinglish", "Hinglish", "Hindi + English"),
    ODIA("Odia", "Odia", "ଓଡ଼ିଆ"),
    BENGALI("Bengali", "Bengali", "বাংলা"),
    MARATHI("Marathi", "Marathi", "मराठी"),
    GUJARATI("Gujarati", "Gujarati", "ગુજરાતી"),
    TAMIL("Tamil", "Tamil", "தமிழ்"),
    TELUGU("Telugu", "Telugu", "తెలుగు"),
    KANNADA("Kannada", "Kannada", "ಕನ್ನಡ"),
    MALAYALAM("Malayalam", "Malayalam", "മലയാളം"),
    PUNJABI("Punjabi", "Punjabi", "ਪੰਜਾਬੀ"),
    URDU("Urdu", "Urdu", "اردو");

    companion object {
        fun fromCode(raw: String): LanguageOption =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: AUTO
    }
}

enum class ThemePreset(
    val key: String,
    val displayName: String,
    val subtitle: String
) {
    DARK_PURPLE_PINK("dark_purple_pink", "Premium Dark Purple & Pink", "Default romantic neon glow"),
    MIDNIGHT_VIOLET("midnight_violet", "Midnight Violet", "Deep starry indigo & lavender"),
    ROSE_VELVET("rose_velvet", "Rose Velvet", "Warm plum & rose-magenta");

    companion object {
        fun fromKey(raw: String): ThemePreset =
            entries.firstOrNull { it.key == raw } ?: DARK_PURPLE_PINK
    }
}

enum class MemoryCategory(val wireValue: String, val displayName: String) {
    PREFERRED_NAME("PREFERRED_NAME", "Preferred Name"),
    PREFERRED_LANGUAGE("PREFERRED_LANGUAGE", "Preferred Language"),
    INTEREST("INTEREST", "Interests"),
    CONVERSATION_PREFERENCE("CONVERSATION_PREFERENCE", "Conversation Style");

    companion object {
        fun fromWire(raw: String): MemoryCategory =
            entries.firstOrNull { it.wireValue == raw } ?: INTEREST
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    val userId: String = "",
    val displayName: String = "",
    val preferredName: String = "",
    val preferredLanguage: String = LanguageOption.AUTO.code,
    val selectedVoice: String = VoicePreset.ACHERNAR.apiVoiceName,
    val memoryEnabled: Boolean = true,
    val speakerEnabled: Boolean = true,
    val themeMode: String = ThemePreset.DARK_PURPLE_PINK.key,
    val rawAudioStorageEnabled: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MemoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = MemoryCategory.INTEREST.wireValue,
    val label: String = "",
    val content: String = "",
    val approved: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
