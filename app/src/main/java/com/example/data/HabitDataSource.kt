package com.example.data

import com.example.domain.ImportedHabitBundle
import com.example.model.DailyBackup
import com.example.model.DayNote
import com.example.model.Habit
import com.example.model.HabitEntry
import kotlinx.coroutines.flow.Flow

interface HabitDataSource {
    fun observeHabits(): Flow<List<Habit>>
    fun observeEntries(): Flow<List<HabitEntry>>
    fun observeDayNotes(): Flow<List<DayNote>>
    fun observeBackups(): Flow<List<DailyBackup>>

    suspend fun createHabit(
        name: String,
        description: String,
        iconName: String,
        colorHex: Long,
        targetPerDay: Long,
        frequencyDays: List<Long>,
        sortOrder: Long
    ): Result<String>

    suspend fun updateHabit(
        habitId: String,
        name: String,
        description: String,
        iconName: String,
        colorHex: Long,
        targetPerDay: Long,
        frequencyDays: List<Long>,
        archived: Boolean
    ): Result<Unit>

    suspend fun deleteHabit(habitId: String, relatedEntries: List<HabitEntry>): Result<Unit>

    suspend fun upsertHabitEntry(
        habitId: String,
        dateIso: String,
        completedCount: Long,
        note: String,
        existsLocally: Boolean
    ): Result<Unit>

    suspend fun upsertDayNote(
        dateIso: String,
        note: String,
        mood: String,
        existsLocally: Boolean
    ): Result<Unit>

    suspend fun saveDailyBackup(
        backupDateIso: String,
        habitCount: Int,
        entryCount: Int,
        dayNoteCount: Int,
        payloadJson: String,
        existsLocally: Boolean
    ): Result<Unit>

    suspend fun deleteBackup(backupDateIso: String): Result<Unit>

    suspend fun importBundle(
        bundle: ImportedHabitBundle,
        existingHabitIds: Set<String>,
        existingEntryIds: Set<String>,
        existingDayNoteDates: Set<String>
    ): Result<Int>
}

class FirestoreHabitDataSource(
    private val repository: HabitRepository,
    private val userId: String
) : HabitDataSource {
    override fun observeHabits(): Flow<List<Habit>> = repository.observeHabits(userId)
    override fun observeEntries(): Flow<List<HabitEntry>> = repository.observeEntries(userId)
    override fun observeDayNotes(): Flow<List<DayNote>> = repository.observeDayNotes(userId)
    override fun observeBackups(): Flow<List<DailyBackup>> = repository.observeBackups(userId)

    override suspend fun createHabit(
        name: String,
        description: String,
        iconName: String,
        colorHex: Long,
        targetPerDay: Long,
        frequencyDays: List<Long>,
        sortOrder: Long
    ): Result<String> = repository.createHabit(
        userId = userId,
        name = name,
        description = description,
        iconName = iconName,
        colorHex = colorHex,
        targetPerDay = targetPerDay,
        frequencyDays = frequencyDays,
        sortOrder = sortOrder
    )

    override suspend fun updateHabit(
        habitId: String,
        name: String,
        description: String,
        iconName: String,
        colorHex: Long,
        targetPerDay: Long,
        frequencyDays: List<Long>,
        archived: Boolean
    ): Result<Unit> = repository.updateHabit(
        userId = userId,
        habitId = habitId,
        name = name,
        description = description,
        iconName = iconName,
        colorHex = colorHex,
        targetPerDay = targetPerDay,
        frequencyDays = frequencyDays,
        archived = archived
    )

    override suspend fun deleteHabit(habitId: String, relatedEntries: List<HabitEntry>): Result<Unit> =
        repository.deleteHabit(userId, habitId, relatedEntries)

    override suspend fun upsertHabitEntry(
        habitId: String,
        dateIso: String,
        completedCount: Long,
        note: String,
        existsLocally: Boolean
    ): Result<Unit> = repository.upsertHabitEntry(
        userId = userId,
        habitId = habitId,
        dateIso = dateIso,
        completedCount = completedCount,
        note = note,
        existsLocally = existsLocally
    )

    override suspend fun upsertDayNote(
        dateIso: String,
        note: String,
        mood: String,
        existsLocally: Boolean
    ): Result<Unit> = repository.upsertDayNote(
        userId = userId,
        dateIso = dateIso,
        note = note,
        mood = mood,
        existsLocally = existsLocally
    )

    override suspend fun saveDailyBackup(
        backupDateIso: String,
        habitCount: Int,
        entryCount: Int,
        dayNoteCount: Int,
        payloadJson: String,
        existsLocally: Boolean
    ): Result<Unit> = repository.saveDailyBackup(
        userId = userId,
        backupDateIso = backupDateIso,
        habitCount = habitCount,
        entryCount = entryCount,
        dayNoteCount = dayNoteCount,
        payloadJson = payloadJson,
        existsLocally = existsLocally
    )

    override suspend fun deleteBackup(backupDateIso: String): Result<Unit> =
        repository.deleteBackup(userId, backupDateIso)

    override suspend fun importBundle(
        bundle: ImportedHabitBundle,
        existingHabitIds: Set<String>,
        existingEntryIds: Set<String>,
        existingDayNoteDates: Set<String>
    ): Result<Int> = repository.importBundle(
        userId = userId,
        bundle = bundle,
        existingHabitIds = existingHabitIds,
        existingEntryIds = existingEntryIds,
        existingDayNoteDates = existingDayNoteDates
    )
}
