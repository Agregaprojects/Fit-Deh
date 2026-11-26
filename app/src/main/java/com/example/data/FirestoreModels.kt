package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class LocationMode(val labelPt: String) {
    GYM("Academia"),
    HOME("Em Casa");

    companion object {
        fun fromRaw(raw: String?): LocationMode =
            entries.firstOrNull { it.name == raw } ?: GYM
    }
}

@Keep
@IgnoreExtraProperties
data class UserPreferences(
    @DocumentId val id: String = "",
    val userId: String = "",
    val defaultLocation: String = LocationMode.GYM.name,
    val displayName: String? = null,
    val completedSessionsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun location(): LocationMode = LocationMode.fromRaw(defaultLocation)
}

@Keep
@IgnoreExtraProperties
data class ExerciseProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val exerciseId: String = "",
    val workoutId: String = "",
    val locationMode: String = LocationMode.GYM.name,
    val lastWeightKg: Double = 0.0,
    val lastReps: Long = 0L,
    val completedSets: Long = 0L,
    val readyToProgress: Boolean = false,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun location(): LocationMode = LocationMode.fromRaw(locationMode)
}

@Keep
@IgnoreExtraProperties
data class WorkoutSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val workoutId: String = "",
    val workoutTitle: String = "",
    val locationMode: String = LocationMode.GYM.name,
    val dateKey: String = "",
    val durationMinutes: Long = 0L,
    val setsCompleted: Long = 0L,
    val totalVolumeKg: Double = 0.0,
    val heavyLegsFelt: Boolean = false,
    val activationDone: Boolean = false,
    val lymphaticCooldownDone: Boolean = false,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun location(): LocationMode = LocationMode.fromRaw(locationMode)
}
