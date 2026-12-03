package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CloudSyncRepository
import com.example.data.LocalCompanionPreferences
import com.example.data.LocalPreferencesRepository
import com.example.data.MemoryCategory
import com.example.data.MemoryItem
import com.example.data.UiState
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "CloudSyncVM"

class CloudSyncViewModel(
    private val repository: CloudSyncRepository,
    private val localPrefsRepo: LocalPreferencesRepository,
    private val currentUserId: String,
    private val displayName: String,
    initialDefaults: LocalCompanionPreferences
) : ViewModel() {

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { profile ->
            if (profile != null) {
                localPrefsRepo.applyFromCloudProfile(profile)
            }
            UiState.Success(profile)
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing user profile", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load profile"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val memoriesState: StateFlow<UiState<List<MemoryItem>>> = repository.observeMemories(currentUserId)
        .map<List<MemoryItem>, UiState<List<MemoryItem>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing memories", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load memories"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    init {
        viewModelScope.launch {
            repository.ensureProfileInitialized(
                userId = currentUserId,
                displayName = displayName,
                defaults = initialDefaults
            ).onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not initialize cloud profile."
            }
        }
    }

    fun updateProfileField(updates: Map<String, Any>) {
        viewModelScope.launch {
            repository.updateProfileFields(currentUserId, updates)
                .onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "Failed to sync settings."
                }
        }
    }

    fun addMemory(
        category: MemoryCategory,
        label: String,
        content: String,
        approved: Boolean = true
    ) {
        viewModelScope.launch {
            repository.addMemory(currentUserId, category, label, content, approved)
                .onSuccess { _actionMessage.value = "Memory saved securely." }
                .onFailure { err -> _actionMessage.value = err.localizedMessage ?: "Failed to save memory." }
        }
    }

    fun updateMemory(
        memoryId: String,
        category: MemoryCategory,
        label: String,
        content: String,
        approved: Boolean
    ) {
        viewModelScope.launch {
            repository.updateMemory(currentUserId, memoryId, category, label, content, approved)
                .onSuccess { _actionMessage.value = "Memory updated." }
                .onFailure { err -> _actionMessage.value = err.localizedMessage ?: "Failed to update memory." }
        }
    }

    fun deleteMemory(memoryId: String) {
        viewModelScope.launch {
            repository.deleteMemory(currentUserId, memoryId)
                .onSuccess { _actionMessage.value = "Memory deleted." }
                .onFailure { err -> _actionMessage.value = err.localizedMessage ?: "Failed to delete memory." }
        }
    }

    fun deleteAllMemories() {
        viewModelScope.launch {
            repository.deleteAllMemories(currentUserId)
                .onSuccess { _actionMessage.value = "All saved memories cleared." }
                .onFailure { err -> _actionMessage.value = err.localizedMessage ?: "Failed to clear memories." }
        }
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }
}
