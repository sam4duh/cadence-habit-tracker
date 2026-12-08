package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class Habit(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val iconName: String = "check_circle",
    val colorHex: Long = 0xFF4D9E7A,
    val targetPerDay: Long = 1L,
    val frequencyDays: List<Long> = listOf(1L, 2L, 3L, 4L, 5L, 6L, 7L),
    val archived: Boolean = false,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isScheduledOn(isoDayOfWeek: Int): Boolean =
        frequencyDays.isEmpty() || frequencyDays.contains(isoDayOfWeek.toLong())
}

@Keep
@IgnoreExtraProperties
data class HabitEntry(
    @DocumentId val id: String = "",
    val habitId: String = "",
    val date: String = "",
    val completedCount: Long = 0L,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DayNote(
    @DocumentId val id: String = "",
    val date: String = "",
    val note: String = "",
    val mood: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyBackup(
    @DocumentId val id: String = "",
    val backupDate: String = "",
    val habitCount: Long = 0L,
    val entryCount: Long = 0L,
    val dayNoteCount: Long = 0L,
    val payloadJson: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
