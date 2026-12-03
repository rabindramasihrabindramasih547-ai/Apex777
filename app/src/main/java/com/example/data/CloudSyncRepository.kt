package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CloudSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        check(uid == expectedUserId) { "Signed-in user changed; refusing cross-user Firestore operation." }
        return uid
    }

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId(userId)
        val docRef = db.collection("users").document(uid)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureProfileInitialized(
        userId: String,
        displayName: String,
        defaults: LocalCompanionPreferences
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName.trim().take(80),
                    "preferredName" to defaults.preferredName.trim().take(60),
                    "preferredLanguage" to defaults.preferredLanguage.take(30),
                    "selectedVoice" to defaults.selectedVoice.take(30),
                    "memoryEnabled" to defaults.memoryEnabled,
                    "speakerEnabled" to defaults.speakerEnabled,
                    "themeMode" to ThemePreset.fromKey(defaults.themeMode).key,
                    "rawAudioStorageEnabled" to defaults.rawAudioStorageEnabled,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProfileFields(userId: String, updates: Map<String, Any>): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val sanitized = updates.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("users").document(uid).update(sanitized).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeMemories(userId: String): Flow<List<MemoryItem>> = flow {
        val uid = requireUserId(userId)
        val colRef = db.collection("users").document(uid).collection("memories")
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MemoryItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, colRef.path)
                    }
                    throw error
                }
        )
    }

    suspend fun addMemory(
        userId: String,
        category: MemoryCategory,
        label: String,
        content: String,
        approved: Boolean = true
    ): Result<Unit> {
        val trimmedLabel = label.trim()
        val trimmedContent = content.trim()
        val colPath = "users/$userId/memories"
        return try {
            val uid = requireUserId(userId)
            require(trimmedLabel.isNotEmpty() && trimmedLabel.length <= 80) {
                "Label must be between 1 and 80 characters."
            }
            require(trimmedContent.isNotEmpty() && trimmedContent.length <= 300) {
                "Details must be between 1 and 300 characters."
            }
            val docRef = db.collection("users").document(uid).collection("memories").document()
            val payload = mapOf(
                "userId" to uid,
                "category" to category.wireValue,
                "label" to trimmedLabel,
                "content" to trimmedContent,
                "approved" to approved,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, colPath)
            Result.failure(e)
        }
    }

    suspend fun updateMemory(
        userId: String,
        memoryId: String,
        category: MemoryCategory,
        label: String,
        content: String,
        approved: Boolean
    ): Result<Unit> {
        val trimmedLabel = label.trim()
        val trimmedContent = content.trim()
        val docPath = "users/$userId/memories/$memoryId"
        return try {
            val uid = requireUserId(userId)
            require(memoryId.isNotBlank()) { "Memory ID cannot be blank." }
            require(trimmedLabel.isNotEmpty() && trimmedLabel.length <= 80) {
                "Label must be between 1 and 80 characters."
            }
            require(trimmedContent.isNotEmpty() && trimmedContent.length <= 300) {
                "Details must be between 1 and 300 characters."
            }
            val docRef = db.collection("users").document(uid).collection("memories").document(memoryId)
            docRef.update(
                mapOf(
                    "category" to category.wireValue,
                    "label" to trimmedLabel,
                    "content" to trimmedContent,
                    "approved" to approved,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMemory(userId: String, memoryId: String): Result<Unit> {
        val docPath = "users/$userId/memories/$memoryId"
        return try {
            val uid = requireUserId(userId)
            require(memoryId.isNotBlank()) { "Memory ID cannot be blank." }
            db.collection("users").document(uid).collection("memories").document(memoryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAllMemories(userId: String): Result<Unit> {
        val colPath = "users/$userId/memories"
        return try {
            val uid = requireUserId(userId)
            val snapshot = db.collection("users").document(uid).collection("memories").get().await()
            val batch = db.batch()
            snapshot.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, colPath)
            Result.failure(e)
        }
    }
}
