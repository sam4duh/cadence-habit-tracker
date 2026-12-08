package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import com.example.data.HabitDataSource
import com.example.domain.HabitAnalytics
import com.example.domain.ImportedHabitBundle
import com.example.model.DailyBackup
import com.example.model.DayNote
import com.example.model.Habit
import com.example.model.HabitEntry
import com.google.firebase.Timestamp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

@Entity(tableName = "local_habits")
data class LocalHabitEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val iconName: String,
    val colorHex: Long,
    val targetPerDay: Long,
    val frequencyDaysCsv: String,
    val archived: Boolean,
    val sortOrder: Long,
    val createdAtMs: Long,
    val updatedAtMs: Long
) {
    fun toDomain(): Habit = Habit(
        id = id,
        name = name,
        description = description,
        iconName = iconName,
        colorHex = colorHex,
        targetPerDay = targetPerDay,
        frequencyDays = frequencyDaysCsv.split(",")
            .mapNotNull { it.trim().toLongOrNull() }
            .filter { it in 1L..7L }
            .ifEmpty { listOf(1L, 2L, 3L, 4L, 5L, 6L, 7L) },
        archived = archived,
        sortOrder = sortOrder,
        createdAt = Timestamp(createdAtMs / 1000L, ((createdAtMs % 1000L) * 1_000_000L).toInt()),
        updatedAt = Timestamp(updatedAtMs / 1000L, ((updatedAtMs % 1000L) * 1_000_000L).toInt())
    )
}

@Entity(tableName = "local_entries")
data class LocalHabitEntryEntity(
    @PrimaryKey val id: String,
    val habitId: String,
    val date: String,
    val completedCount: Long,
    val note: String,
    val createdAtMs: Long,
    val updatedAtMs: Long
) {
    fun toDomain(): HabitEntry = HabitEntry(
        id = id,
        habitId = habitId,
        date = date,
        completedCount = completedCount,
        note = note,
        createdAt = Timestamp(createdAtMs / 1000L, ((createdAtMs % 1000L) * 1_000_000L).toInt()),
        updatedAt = Timestamp(updatedAtMs / 1000L, ((updatedAtMs % 1000L) * 1_000_000L).toInt())
    )
}

@Entity(tableName = "local_day_notes")
data class LocalDayNoteEntity(
    @PrimaryKey val date: String,
    val note: String,
    val mood: String,
    val createdAtMs: Long,
    val updatedAtMs: Long
) {
    fun toDomain(): DayNote = DayNote(
        id = date,
        date = date,
        note = note,
        mood = mood,
        createdAt = Timestamp(createdAtMs / 1000L, ((createdAtMs % 1000L) * 1_000_000L).toInt()),
        updatedAt = Timestamp(updatedAtMs / 1000L, ((updatedAtMs % 1000L) * 1_000_000L).toInt())
    )
}

@Entity(tableName = "local_backups")
data class LocalBackupEntity(
    @PrimaryKey val backupDate: String,
    val habitCount: Long,
    val entryCount: Long,
    val dayNoteCount: Long,
    val payloadJson: String,
    val createdAtMs: Long,
    val updatedAtMs: Long
) {
    fun toDomain(): DailyBackup = DailyBackup(
        id = backupDate,
        backupDate = backupDate,
        habitCount = habitCount,
        entryCount = entryCount,
        dayNoteCount = dayNoteCount,
        payloadJson = payloadJson,
        createdAt = Timestamp(createdAtMs / 1000L, ((createdAtMs % 1000L) * 1_000_000L).toInt()),
        updatedAt = Timestamp(updatedAtMs / 1000L, ((updatedAtMs % 1000L) * 1_000_000L).toInt())
    )
}

@Dao
interface LocalHabitDao {
    @Query("SELECT * FROM local_habits ORDER BY archived ASC, sortOrder ASC, name ASC")
    fun observeHabits(): Flow<List<LocalHabitEntity>>

    @Query("SELECT * FROM local_habits")
    suspend fun getAllHabitsOnce(): List<LocalHabitEntity>

    @Query("SELECT * FROM local_habits WHERE id = :id LIMIT 1")
    suspend fun getHabitById(id: String): LocalHabitEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabit(habit: LocalHabitEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabits(habits: List<LocalHabitEntity>)

    @Query("DELETE FROM local_habits WHERE id = :id")
    suspend fun deleteHabitById(id: String)

    @Query("SELECT * FROM local_entries")
    fun observeEntries(): Flow<List<LocalHabitEntryEntity>>

    @Query("SELECT * FROM local_entries")
    suspend fun getAllEntriesOnce(): List<LocalHabitEntryEntity>

    @Query("SELECT * FROM local_entries WHERE id = :id LIMIT 1")
    suspend fun getEntryById(id: String): LocalHabitEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntry(entry: LocalHabitEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntries(entries: List<LocalHabitEntryEntity>)

    @Query("DELETE FROM local_entries WHERE habitId = :habitId")
    suspend fun deleteEntriesForHabit(habitId: String)

    @Query("SELECT * FROM local_day_notes ORDER BY date DESC")
    fun observeDayNotes(): Flow<List<LocalDayNoteEntity>>

    @Query("SELECT * FROM local_day_notes")
    suspend fun getAllDayNotesOnce(): List<LocalDayNoteEntity>

    @Query("SELECT * FROM local_day_notes WHERE date = :date LIMIT 1")
    suspend fun getDayNoteByDate(date: String): LocalDayNoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDayNote(note: LocalDayNoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDayNotes(notes: List<LocalDayNoteEntity>)

    @Query("DELETE FROM local_day_notes WHERE date = :date")
    suspend fun deleteDayNoteByDate(date: String)

    @Query("SELECT * FROM local_backups ORDER BY backupDate DESC")
    fun observeBackups(): Flow<List<LocalBackupEntity>>

    @Query("SELECT * FROM local_backups WHERE backupDate = :backupDate LIMIT 1")
    suspend fun getBackupByDate(backupDate: String): LocalBackupEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBackup(backup: LocalBackupEntity)

    @Query("DELETE FROM local_backups WHERE backupDate = :backupDate")
    suspend fun deleteBackupByDate(backupDate: String)

    @Query("DELETE FROM local_habits")
    suspend fun deleteAllHabits()

    @Query("DELETE FROM local_entries")
    suspend fun deleteAllEntries()

    @Query("DELETE FROM local_day_notes")
    suspend fun deleteAllDayNotes()

    @Transaction
    suspend fun clearAllUserData() {
        deleteAllEntries()
        deleteAllDayNotes()
        deleteAllHabits()
    }

    @Transaction
    suspend fun deleteHabitAndEntries(habitId: String) {
        deleteEntriesForHabit(habitId)
        deleteHabitById(habitId)
    }

    @Transaction
    suspend fun importAll(
        habits: List<LocalHabitEntity>,
        entries: List<LocalHabitEntryEntity>,
        notes: List<LocalDayNoteEntity>
    ) {
        if (habits.isNotEmpty()) upsertHabits(habits)
        if (entries.isNotEmpty()) upsertEntries(entries)
        if (notes.isNotEmpty()) upsertDayNotes(notes)
    }
}

@Database(
    entities = [
        LocalHabitEntity::class,
        LocalHabitEntryEntity::class,
        LocalDayNoteEntity::class,
        LocalBackupEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class CadenceLocalDatabase : RoomDatabase() {
    abstract fun habitDao(): LocalHabitDao

    companion object {
        @Volatile
        private var INSTANCE: CadenceLocalDatabase? = null

        fun getInstance(context: Context): CadenceLocalDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CadenceLocalDatabase::class.java,
                    "cadence_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

class LocalHabitDataSource(private val dao: LocalHabitDao) : HabitDataSource {

    override fun observeHabits(): Flow<List<Habit>> =
        dao.observeHabits().map { list -> list.map { it.toDomain() } }

    override fun observeEntries(): Flow<List<HabitEntry>> =
        dao.observeEntries().map { list -> list.map { it.toDomain() } }

    override fun observeDayNotes(): Flow<List<DayNote>> =
        dao.observeDayNotes().map { list -> list.map { it.toDomain() } }

    override fun observeBackups(): Flow<List<DailyBackup>> =
        dao.observeBackups().map { list -> list.map { it.toDomain() } }

    override suspend fun createHabit(
        name: String,
        description: String,
        iconName: String,
        colorHex: Long,
        targetPerDay: Long,
        frequencyDays: List<Long>,
        sortOrder: Long
    ): Result<String> = try {
        val cleanName = name.trim().take(80)
        require(cleanName.isNotEmpty()) { "Habit name cannot be empty." }
        val now = System.currentTimeMillis()
        val id = "loc_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val cleanDays = frequencyDays.filter { it in 1L..7L }.distinct()
            .ifEmpty { listOf(1L, 2L, 3L, 4L, 5L, 6L, 7L) }
        dao.upsertHabit(
            LocalHabitEntity(
                id = id,
                name = cleanName,
                description = description.trim().take(240),
                iconName = iconName.trim().ifBlank { "check_circle" }.take(64),
                colorHex = colorHex,
                targetPerDay = targetPerDay.coerceIn(1L, 99L),
                frequencyDaysCsv = cleanDays.joinToString(","),
                archived = false,
                sortOrder = sortOrder.coerceIn(0L, 10000L),
                createdAtMs = now,
                updatedAtMs = now
            )
        )
        Result.success(id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun updateHabit(
        habitId: String,
        name: String,
        description: String,
        iconName: String,
        colorHex: Long,
        targetPerDay: Long,
        frequencyDays: List<Long>,
        archived: Boolean
    ): Result<Unit> = try {
        val cleanName = name.trim().take(80)
        require(habitId.isNotBlank() && cleanName.isNotEmpty()) { "Invalid habit update." }
        val existing = dao.getHabitById(habitId) ?: error("Habit not found")
        val cleanDays = frequencyDays.filter { it in 1L..7L }.distinct()
            .ifEmpty { listOf(1L, 2L, 3L, 4L, 5L, 6L, 7L) }
        dao.upsertHabit(
            existing.copy(
                name = cleanName,
                description = description.trim().take(240),
                iconName = iconName.trim().ifBlank { "check_circle" }.take(64),
                colorHex = colorHex,
                targetPerDay = targetPerDay.coerceIn(1L, 99L),
                frequencyDaysCsv = cleanDays.joinToString(","),
                archived = archived,
                updatedAtMs = System.currentTimeMillis()
            )
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun deleteHabit(habitId: String, relatedEntries: List<HabitEntry>): Result<Unit> = try {
        dao.deleteHabitAndEntries(habitId)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun upsertHabitEntry(
        habitId: String,
        dateIso: String,
        completedCount: Long,
        note: String,
        existsLocally: Boolean
    ): Result<Unit> = try {
        val docId = HabitAnalytics.entryId(habitId, dateIso)
        val existing = dao.getEntryById(docId)
        val now = System.currentTimeMillis()
        dao.upsertEntry(
            LocalHabitEntryEntity(
                id = docId,
                habitId = habitId,
                date = dateIso,
                completedCount = completedCount.coerceIn(0L, 999L),
                note = note.trim().take(1000),
                createdAtMs = existing?.createdAtMs ?: now,
                updatedAtMs = now
            )
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun upsertDayNote(
        dateIso: String,
        note: String,
        mood: String,
        existsLocally: Boolean
    ): Result<Unit> = try {
        val cleanNote = note.trim().take(2000)
        val cleanMood = mood.trim().take(32)
        if (cleanNote.isEmpty() && cleanMood.isEmpty()) {
            dao.deleteDayNoteByDate(dateIso)
        } else {
            val existing = dao.getDayNoteByDate(dateIso)
            val now = System.currentTimeMillis()
            dao.upsertDayNote(
                LocalDayNoteEntity(
                    date = dateIso,
                    note = cleanNote,
                    mood = cleanMood,
                    createdAtMs = existing?.createdAtMs ?: now,
                    updatedAtMs = now
                )
            )
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun saveDailyBackup(
        backupDateIso: String,
        habitCount: Int,
        entryCount: Int,
        dayNoteCount: Int,
        payloadJson: String,
        existsLocally: Boolean
    ): Result<Unit> = try {
        val existing = dao.getBackupByDate(backupDateIso)
        val now = System.currentTimeMillis()
        dao.upsertBackup(
            LocalBackupEntity(
                backupDate = backupDateIso,
                habitCount = habitCount.toLong(),
                entryCount = entryCount.toLong(),
                dayNoteCount = dayNoteCount.toLong(),
                payloadJson = payloadJson,
                createdAtMs = existing?.createdAtMs ?: now,
                updatedAtMs = now
            )
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun deleteBackup(backupDateIso: String): Result<Unit> = try {
        dao.deleteBackupByDate(backupDateIso)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun importBundle(
        bundle: ImportedHabitBundle,
        existingHabitIds: Set<String>,
        existingEntryIds: Set<String>,
        existingDayNoteDates: Set<String>
    ): Result<Int> = try {
        val now = System.currentTimeMillis()
        val idRemap = mutableMapOf<String, String>()
        val habitEntities = bundle.habits.map { h ->
            val cleanId = h.id.ifBlank { "imp_${UUID.randomUUID().toString().take(8)}" }
                .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                .take(100)
            if (h.id.isNotBlank()) idRemap[h.id] = cleanId
            val existing = dao.getHabitById(cleanId)
            LocalHabitEntity(
                id = cleanId,
                name = h.name.take(80),
                description = h.description.take(240),
                iconName = h.iconName.take(64),
                colorHex = h.colorHex,
                targetPerDay = h.targetPerDay.coerceIn(1L, 99L),
                frequencyDaysCsv = h.frequencyDays.joinToString(","),
                archived = h.archived,
                sortOrder = h.sortOrder.coerceIn(0L, 10000L),
                createdAtMs = existing?.createdAtMs ?: now,
                updatedAtMs = now
            )
        }
        val entryEntities = bundle.entries.map { e ->
            val mappedHabitId = idRemap[e.habitId] ?: e.habitId
            val docId = HabitAnalytics.entryId(mappedHabitId, e.date)
            val existing = dao.getEntryById(docId)
            LocalHabitEntryEntity(
                id = docId,
                habitId = mappedHabitId,
                date = e.date,
                completedCount = e.completedCount.coerceIn(0L, 999L),
                note = e.note.take(1000),
                createdAtMs = existing?.createdAtMs ?: now,
                updatedAtMs = now
            )
        }
        val noteEntities = bundle.dayNotes.map { n ->
            val existing = dao.getDayNoteByDate(n.date)
            LocalDayNoteEntity(
                date = n.date,
                note = n.note.take(2000),
                mood = n.mood.take(32),
                createdAtMs = existing?.createdAtMs ?: now,
                updatedAtMs = now
            )
        }
        dao.importAll(habitEntities, entryEntities, noteEntities)
        Result.success(habitEntities.size + entryEntities.size + noteEntities.size)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun loadAllLocalBundle(): ImportedHabitBundle? {
        val habits = dao.getAllHabitsOnce().map { it.toDomain() }
        val entries = dao.getAllEntriesOnce().map { it.toDomain() }
        val notes = dao.getAllDayNotesOnce().map { it.toDomain() }
        if (habits.isEmpty() && entries.isEmpty() && notes.isEmpty()) return null
        return ImportedHabitBundle(habits, entries, notes)
    }

    suspend fun clearAllLocalData() {
        dao.clearAllUserData()
    }
}
