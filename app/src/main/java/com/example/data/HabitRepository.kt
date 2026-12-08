package com.example.data

import com.example.domain.HabitAnalytics
import com.example.domain.ImportedHabitBundle
import com.example.model.DailyBackup
import com.example.model.DayNote
import com.example.model.Habit
import com.example.model.HabitEntry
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
import java.util.UUID

class HabitRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        if (expectedUserId != null) {
            check(uid == expectedUserId) { "Signed-in user changed; refusing cross-user operation." }
        }
        return uid
    }

    private fun <T> observeUserCollection(
        userId: String,
        collectionName: String,
        clazz: Class<T>
    ): Flow<List<T>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/$collectionName"
        emitAll(
            db.collection("users").document(uid).collection(collectionName)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeHabits(userId: String): Flow<List<Habit>> =
        observeUserCollection(userId, "habits", Habit::class.java)
            .map { list -> list.sortedWith(compareBy<Habit> { it.archived }.thenBy { it.sortOrder }.thenBy { it.name }) }

    fun observeEntries(userId: String): Flow<List<HabitEntry>> =
        observeUserCollection(userId, "entries", HabitEntry::class.java)

    fun observeDayNotes(userId: String): Flow<List<DayNote>> =
        observeUserCollection(userId, "dayNotes", DayNote::class.java)
            .map { list -> list.sortedByDescending { it.date } }

    fun observeBackups(userId: String): Flow<List<DailyBackup>> =
        observeUserCollection(userId, "backups", DailyBackup::class.java)
            .map { list -> list.sortedByDescending { it.backupDate } }

    suspend fun createHabit(
        userId: String,
        name: String,
        description: String,
        iconName: String,
        colorHex: Long,
        targetPerDay: Long,
        frequencyDays: List<Long>,
        sortOrder: Long
    ): Result<String> {
        val cleanName = name.trim().take(80)
        val cleanDesc = description.trim().take(240)
        val cleanIcon = iconName.trim().ifBlank { "check_circle" }.take(64)
        val cleanTarget = targetPerDay.coerceIn(1L, 99L)
        val cleanDays = frequencyDays.filter { it in 1L..7L }.distinct().ifEmpty { listOf(1L, 2L, 3L, 4L, 5L, 6L, 7L) }
        val cleanOrder = sortOrder.coerceIn(0L, 10000L)

        var docPath = "users/$userId/habits"
        return try {
            require(cleanName.isNotEmpty()) { "Habit name cannot be empty." }
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid).collection("habits").document()
            docPath = docRef.path
            val payload = mapOf(
                "name" to cleanName,
                "description" to cleanDesc,
                "iconName" to cleanIcon,
                "colorHex" to colorHex,
                "targetPerDay" to cleanTarget,
                "frequencyDays" to cleanDays,
                "archived" to false,
                "sortOrder" to cleanOrder,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateHabit(
        userId: String,
        habitId: String,
        name: String,
        description: String,
        iconName: String,
        colorHex: Long,
        targetPerDay: Long,
        frequencyDays: List<Long>,
        archived: Boolean
    ): Result<Unit> {
        val cleanName = name.trim().take(80)
        val cleanDesc = description.trim().take(240)
        val cleanIcon = iconName.trim().ifBlank { "check_circle" }.take(64)
        val cleanTarget = targetPerDay.coerceIn(1L, 99L)
        val cleanDays = frequencyDays.filter { it in 1L..7L }.distinct().ifEmpty { listOf(1L, 2L, 3L, 4L, 5L, 6L, 7L) }

        var docPath = "users/$userId/habits/$habitId"
        return try {
            require(habitId.isNotBlank()) { "Habit ID must not be blank." }
            require(cleanName.isNotEmpty()) { "Habit name cannot be empty." }
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid).collection("habits").document(habitId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "name" to cleanName,
                    "description" to cleanDesc,
                    "iconName" to cleanIcon,
                    "colorHex" to colorHex,
                    "targetPerDay" to cleanTarget,
                    "frequencyDays" to cleanDays,
                    "archived" to archived,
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

    suspend fun deleteHabit(userId: String, habitId: String, relatedEntries: List<HabitEntry>): Result<Unit> {
        var docPath = "users/$userId/habits/$habitId"
        return try {
            require(habitId.isNotBlank()) { "Habit ID must not be blank." }
            val uid = requireUserId(userId)
            val batch = db.batch()
            val habitRef = db.collection("users").document(uid).collection("habits").document(habitId)
            docPath = habitRef.path
            batch.delete(habitRef)
            relatedEntries.filter { it.habitId == habitId }.take(450).forEach { entry ->
                val entryRef = db.collection("users").document(uid).collection("entries").document(entry.id)
                batch.delete(entryRef)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertHabitEntry(
        userId: String,
        habitId: String,
        dateIso: String,
        completedCount: Long,
        note: String,
        existsLocally: Boolean
    ): Result<Unit> {
        val safeHabitId = habitId.trim()
        val docId = HabitAnalytics.entryId(safeHabitId, dateIso)
        val cleanCount = completedCount.coerceIn(0L, 999L)
        val cleanNote = note.trim().take(1000)

        var docPath = "users/$userId/entries/$docId"
        return try {
            require(safeHabitId.isNotBlank()) { "Habit ID cannot be blank." }
            require(dateIso.length == 10) { "Invalid date format." }
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid).collection("entries").document(docId)
            docPath = docRef.path

            val actuallyExists = if (existsLocally) true else docRef.get().await().exists()
            if (actuallyExists) {
                docRef.update(
                    mapOf(
                        "completedCount" to cleanCount,
                        "note" to cleanNote,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "habitId" to safeHabitId,
                        "date" to dateIso,
                        "completedCount" to cleanCount,
                        "note" to cleanNote,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertDayNote(
        userId: String,
        dateIso: String,
        note: String,
        mood: String,
        existsLocally: Boolean
    ): Result<Unit> {
        val cleanNote = note.trim().take(2000)
        val cleanMood = mood.trim().take(32)
        var docPath = "users/$userId/dayNotes/$dateIso"
        return try {
            require(dateIso.length == 10) { "Invalid date format." }
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid).collection("dayNotes").document(dateIso)
            docPath = docRef.path

            if (cleanNote.isEmpty() && cleanMood.isEmpty()) {
                if (existsLocally || docRef.get().await().exists()) {
                    docRef.delete().await()
                }
                return Result.success(Unit)
            }

            val actuallyExists = if (existsLocally) true else docRef.get().await().exists()
            if (actuallyExists) {
                docRef.update(
                    mapOf(
                        "note" to cleanNote,
                        "mood" to cleanMood,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "date" to dateIso,
                        "note" to cleanNote,
                        "mood" to cleanMood,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveDailyBackup(
        userId: String,
        backupDateIso: String,
        habitCount: Int,
        entryCount: Int,
        dayNoteCount: Int,
        payloadJson: String,
        existsLocally: Boolean
    ): Result<Unit> {
        var docPath = "users/$userId/backups/$backupDateIso"
        return try {
            require(backupDateIso.length == 10) { "Invalid backup date." }
            require(payloadJson.length in 2..900_000) { "Backup payload exceeds 900KB limit." }
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid).collection("backups").document(backupDateIso)
            docPath = docRef.path

            val actuallyExists = if (existsLocally) true else docRef.get().await().exists()
            if (actuallyExists) {
                docRef.update(
                    mapOf(
                        "habitCount" to habitCount.toLong().coerceIn(0L, 10000L),
                        "entryCount" to entryCount.toLong().coerceIn(0L, 100000L),
                        "dayNoteCount" to dayNoteCount.toLong().coerceIn(0L, 100000L),
                        "payloadJson" to payloadJson,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "backupDate" to backupDateIso,
                        "habitCount" to habitCount.toLong().coerceIn(0L, 10000L),
                        "entryCount" to entryCount.toLong().coerceIn(0L, 100000L),
                        "dayNoteCount" to dayNoteCount.toLong().coerceIn(0L, 100000L),
                        "payloadJson" to payloadJson,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteBackup(userId: String, backupDateIso: String): Result<Unit> {
        var docPath = "users/$userId/backups/$backupDateIso"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid).collection("backups").document(backupDateIso)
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

    suspend fun importBundle(
        userId: String,
        bundle: ImportedHabitBundle,
        existingHabitIds: Set<String>,
        existingEntryIds: Set<String>,
        existingDayNoteDates: Set<String>
    ): Result<Int> {
        var opPath = "users/$userId/habits"
        return try {
            val uid = requireUserId(userId)
            val idRemap = mutableMapOf<String, String>()
            val ops = mutableListOf<() -> Pair<com.google.firebase.firestore.DocumentReference, Map<String, Any>>>()

            // First map habits
            val validHabits = bundle.habits.mapIndexed { idx, habit ->
                val rawId = habit.id.ifBlank { "imp_${UUID.randomUUID().toString().take(8)}" }
                    .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                    .take(100)
                if (habit.id.isNotBlank()) idRemap[habit.id] = rawId
                habit.copy(id = rawId, sortOrder = habit.sortOrder.coerceIn(0L, 10000L))
            }

            // Prepare write operations in chunks of 400 (Firestore batch max 500)
            data class PendingWrite(
                val ref: com.google.firebase.firestore.DocumentReference,
                val data: Map<String, Any>,
                val isUpdate: Boolean
            )

            val writes = mutableListOf<PendingWrite>()

            validHabits.forEach { habit ->
                val ref = db.collection("users").document(uid).collection("habits").document(habit.id)
                val exists = existingHabitIds.contains(habit.id)
                if (exists) {
                    writes.add(
                        PendingWrite(
                            ref,
                            mapOf(
                                "name" to habit.name.take(80),
                                "description" to habit.description.take(240),
                                "iconName" to habit.iconName.take(64),
                                "colorHex" to habit.colorHex,
                                "targetPerDay" to habit.targetPerDay.coerceIn(1L, 99L),
                                "frequencyDays" to habit.frequencyDays,
                                "archived" to habit.archived,
                                "sortOrder" to habit.sortOrder.coerceIn(0L, 10000L),
                                "updatedAt" to FieldValue.serverTimestamp()
                            ),
                            isUpdate = true
                        )
                    )
                } else {
                    writes.add(
                        PendingWrite(
                            ref,
                            mapOf(
                                "name" to habit.name.take(80),
                                "description" to habit.description.take(240),
                                "iconName" to habit.iconName.take(64),
                                "colorHex" to habit.colorHex,
                                "targetPerDay" to habit.targetPerDay.coerceIn(1L, 99L),
                                "frequencyDays" to habit.frequencyDays,
                                "archived" to habit.archived,
                                "sortOrder" to habit.sortOrder.coerceIn(0L, 10000L),
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            ),
                            isUpdate = false
                        )
                    )
                }
            }

            bundle.entries.forEach { entry ->
                val mappedHabitId = idRemap[entry.habitId] ?: entry.habitId
                val docId = HabitAnalytics.entryId(mappedHabitId, entry.date)
                val ref = db.collection("users").document(uid).collection("entries").document(docId)
                val exists = existingEntryIds.contains(docId)
                if (exists) {
                    writes.add(
                        PendingWrite(
                            ref,
                            mapOf(
                                "completedCount" to entry.completedCount.coerceIn(0L, 999L),
                                "note" to entry.note.take(1000),
                                "updatedAt" to FieldValue.serverTimestamp()
                            ),
                            isUpdate = true
                        )
                    )
                } else {
                    writes.add(
                        PendingWrite(
                            ref,
                            mapOf(
                                "habitId" to mappedHabitId,
                                "date" to entry.date,
                                "completedCount" to entry.completedCount.coerceIn(0L, 999L),
                                "note" to entry.note.take(1000),
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            ),
                            isUpdate = false
                        )
                    )
                }
            }

            bundle.dayNotes.forEach { dayNote ->
                val ref = db.collection("users").document(uid).collection("dayNotes").document(dayNote.date)
                val exists = existingDayNoteDates.contains(dayNote.date)
                if (exists) {
                    writes.add(
                        PendingWrite(
                            ref,
                            mapOf(
                                "note" to dayNote.note.take(2000),
                                "mood" to dayNote.mood.take(32),
                                "updatedAt" to FieldValue.serverTimestamp()
                            ),
                            isUpdate = true
                        )
                    )
                } else {
                    writes.add(
                        PendingWrite(
                            ref,
                            mapOf(
                                "date" to dayNote.date,
                                "note" to dayNote.note.take(2000),
                                "mood" to dayNote.mood.take(32),
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            ),
                            isUpdate = false
                        )
                    )
                }
            }

            writes.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { pw ->
                    opPath = pw.ref.path
                    if (pw.isUpdate) {
                        batch.update(pw.ref, pw.data)
                    } else {
                        batch.set(pw.ref, pw.data)
                    }
                }
                batch.commit().await()
            }

            Result.success(writes.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, opPath)
            Result.failure(e)
        }
    }
}
