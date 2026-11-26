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
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class WorkoutRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    // Convenience constructor using the provisioned custom Firestore database ID
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Usuário precisa entrar com o Google antes de acessar o Firestore.")

    private fun logStreamErrorIfCurrentUser(
        error: Throwable,
        uid: String,
        operationType: OperationType,
        path: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }

    fun observeUserPreferences(userId: String): Flow<UserPreferences?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Usuário autenticado divergente." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserPreferences::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    logStreamErrorIfCurrentUser(error, uid, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observeExerciseProgress(userId: String): Flow<Map<String, ExerciseProgress>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Usuário autenticado divergente." }
        val path = "users/$uid/exerciseProgress"
        emitAll(
            db.collection("users").document(uid).collection("exerciseProgress")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ExerciseProgress::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).associateBy { it.exerciseId.ifBlank { it.id } }
                }
                .catch { error ->
                    logStreamErrorIfCurrentUser(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeWorkoutSessions(userId: String): Flow<List<WorkoutSession>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Usuário autenticado divergente." }
        val path = "users/$uid/workoutSessions"
        emitAll(
            db.collection("users").document(uid).collection("workoutSessions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(40)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WorkoutSession::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfCurrentUser(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(displayName: String?): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val safeName = displayName?.trim()?.take(80)?.ifBlank { null }
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "defaultLocation" to LocationMode.GYM.name,
                    "displayName" to safeName,
                    "completedSessionsCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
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

    suspend fun updateDefaultLocation(mode: LocationMode): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "defaultLocation" to mode.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val safeName = auth.currentUser?.displayName?.trim()?.take(80)?.ifBlank { null }
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "defaultLocation" to mode.name,
                    "displayName" to safeName,
                    "completedSessionsCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertExerciseProgress(
        exerciseId: String,
        workoutId: String,
        locationMode: LocationMode,
        weightKg: Double,
        reps: Int,
        completedSets: Int,
        readyToProgress: Boolean,
        notes: String? = null
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/exerciseProgress/$exerciseId"
        return try {
            val uid = requireUserId()
            require(exerciseId.matches(Regex("^[a-zA-Z0-9_\\-]{1,64}$"))) { "ID de exercício inválido" }
            require(workoutId.isNotBlank() && workoutId.length <= 32) { "ID de treino inválido" }
            val boundedWeight = weightKg.coerceIn(0.0, 1000.0)
            val boundedReps = reps.coerceIn(0, 200).toLong()
            val boundedSets = completedSets.coerceIn(0, 20).toLong()
            val safeNotes = notes?.trim()?.take(300)?.ifBlank { null }

            val docRef = db.collection("users").document(uid)
                .collection("exerciseProgress").document(exerciseId)
            docPath = docRef.path

            val existing = docRef.get().await()
            if (existing.exists()) {
                val updateMap = mutableMapOf<String, Any>(
                    "locationMode" to locationMode.name,
                    "lastWeightKg" to boundedWeight,
                    "lastReps" to boundedReps,
                    "completedSets" to boundedSets,
                    "readyToProgress" to readyToProgress,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (safeNotes != null) {
                    updateMap["notes"] = safeNotes
                }
                docRef.update(updateMap).await()
            } else {
                val createMap = mapOf<String, Any?>(
                    "userId" to uid,
                    "exerciseId" to exerciseId,
                    "workoutId" to workoutId,
                    "locationMode" to locationMode.name,
                    "lastWeightKg" to boundedWeight,
                    "lastReps" to boundedReps,
                    "completedSets" to boundedSets,
                    "readyToProgress" to readyToProgress,
                    "notes" to safeNotes,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(createMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun logWorkoutSession(
        workoutId: String,
        workoutTitle: String,
        locationMode: LocationMode,
        dateKey: String,
        durationMinutes: Int,
        setsCompleted: Int,
        totalVolumeKg: Double,
        heavyLegsFelt: Boolean,
        activationDone: Boolean,
        lymphaticCooldownDone: Boolean,
        notes: String?
    ): Result<Unit> {
        val sessionId = "sess_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/workoutSessions/$sessionId"
        return try {
            val uid = requireUserId()
            require(dateKey.matches(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$"))) { "Data inválida" }
            val safeTitle = workoutTitle.trim().take(100).ifBlank { "Treino" }
            val safeNotes = notes?.trim()?.take(400)?.ifBlank { null }

            val userRef = db.collection("users").document(uid)
            val sessionRef = userRef.collection("workoutSessions").document(sessionId)
            docPath = sessionRef.path

            val sessionPayload = mapOf<String, Any?>(
                "userId" to uid,
                "workoutId" to workoutId.take(32),
                "workoutTitle" to safeTitle,
                "locationMode" to locationMode.name,
                "dateKey" to dateKey,
                "durationMinutes" to durationMinutes.coerceIn(0, 360).toLong(),
                "setsCompleted" to setsCompleted.coerceIn(0, 200).toLong(),
                "totalVolumeKg" to totalVolumeKg.coerceIn(0.0, 500000.0),
                "heavyLegsFelt" to heavyLegsFelt,
                "activationDone" to activationDone,
                "lymphaticCooldownDone" to lymphaticCooldownDone,
                "notes" to safeNotes,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            sessionRef.set(sessionPayload).await()

            // Increment user session count safely
            val userSnap = userRef.get().await()
            if (userSnap.exists()) {
                userRef.update(
                    mapOf(
                        "completedSessionsCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val safeName = auth.currentUser?.displayName?.trim()?.take(80)?.ifBlank { null }
                val userPayload = mapOf<String, Any?>(
                    "userId" to uid,
                    "defaultLocation" to locationMode.name,
                    "displayName" to safeName,
                    "completedSessionsCount" to 1L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                userRef.set(userPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteWorkoutSession(sessionId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/workoutSessions/$sessionId"
        return try {
            val uid = requireUserId()
            require(sessionId.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$"))) { "ID de sessão inválido" }
            val docRef = db.collection("users").document(uid)
                .collection("workoutSessions").document(sessionId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
