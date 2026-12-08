package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.HabitDataSource
import com.example.data.UserPreferences
import com.example.data.UserPreferencesStore
import com.example.domain.ExportImportManager
import com.example.domain.HabitAnalytics
import com.example.domain.ImportedHabitBundle
import com.example.model.DailyBackup
import com.example.model.DayNote
import com.example.model.Habit
import com.example.model.HabitEntry
import com.example.util.DateKey
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class CadenceDashboardData(
    val habits: List<Habit> = emptyList(),
    val entries: List<HabitEntry> = emptyList(),
    val dayNotes: List<DayNote> = emptyList(),
    val backups: List<DailyBackup> = emptyList()
)

class CadenceViewModel(
    private val dataSource: HabitDataSource,
    private val prefsStore: UserPreferencesStore,
    val sessionKey: String
) : ViewModel() {

    private val _selectedDate = MutableStateFlow(DateKey.today())
    val selectedDate: StateFlow<DateKey> = _selectedDate.asStateFlow()

    private val _selectedStatsHabitId = MutableStateFlow<String?>(null)
    val selectedStatsHabitId: StateFlow<String?> = _selectedStatsHabitId.asStateFlow()

    private val _trendWindowDays = MutableStateFlow(30)
    val trendWindowDays: StateFlow<Int> = _trendWindowDays.asStateFlow()

    private val _selectedMonth = MutableStateFlow(DateKey.today().let { it.year to it.month })
    val selectedMonth: StateFlow<Pair<Int, Int>> = _selectedMonth.asStateFlow()

    private val _selectedYear = MutableStateFlow(DateKey.today().year)
    val selectedYear: StateFlow<Int> = _selectedYear.asStateFlow()

    private val _isBackupRunning = MutableStateFlow(false)
    val isBackupRunning: StateFlow<Boolean> = _isBackupRunning.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    val userPreferences: StateFlow<UserPreferences> = prefsStore.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UserPreferences()
        )

    private fun <T> Flow<T>.toSafeUiState(label: String): Flow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load $label"))
            }

    val dashboardState: StateFlow<UiState<CadenceDashboardData>> = combine(
        dataSource.observeHabits(),
        dataSource.observeEntries(),
        dataSource.observeDayNotes(),
        dataSource.observeBackups()
    ) { habits, entries, dayNotes, backups ->
        CadenceDashboardData(
            habits = habits,
            entries = entries,
            dayNotes = dayNotes,
            backups = backups
        )
    }
        .toSafeUiState("habits")
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private var autoBackupAttemptedForDate: String? = null

    init {
        viewModelScope.launch {
            combine(dashboardState, userPreferences) { state, prefs -> state to prefs }
                .collect { (state, prefs) ->
                    val data = (state as? UiState.Success)?.data ?: return@collect
                    if (!prefs.autoDailyBackupEnabled) return@collect
                    val todayIso = DateKey.today().iso
                    if (autoBackupAttemptedForDate == todayIso) return@collect
                    val hasData = data.habits.isNotEmpty() || data.entries.isNotEmpty() || data.dayNotes.isNotEmpty()
                    if (!hasData) return@collect
                    val alreadyBackedUpToday = data.backups.any { it.backupDate == todayIso } &&
                        prefs.lastAutoBackupDate == todayIso
                    if (!alreadyBackedUpToday) {
                        autoBackupAttemptedForDate = todayIso
                        runBackupInternal(data, todayIso, silent = true)
                    } else {
                        autoBackupAttemptedForDate = todayIso
                    }
                }
        }
    }

    fun selectDate(date: DateKey) {
        _selectedDate.value = date
        _selectedMonth.value = date.year to date.month
        _selectedYear.value = date.year
    }

    fun shiftDate(deltaDays: Int) {
        selectDate(_selectedDate.value.plusDays(deltaDays))
    }

    fun selectStatsHabit(habitId: String?) {
        _selectedStatsHabitId.value = habitId
    }

    fun setTrendWindowDays(days: Int) {
        _trendWindowDays.value = days
    }

    fun shiftMonth(deltaMonths: Int) {
        val (y, m) = _selectedMonth.value
        val total = y * 12 + (m - 1) + deltaMonths
        val newYear = total / 12
        val newMonth = (total % 12) + 1
        _selectedMonth.value = newYear to newMonth
    }

    fun shiftYear(deltaYears: Int) {
        _selectedYear.value = (_selectedYear.value + deltaYears).coerceIn(2000, 2100)
    }

    fun toggleHabitOnDate(habit: Habit, dateIso: String) {
        val data = (dashboardState.value as? UiState.Success)?.data ?: return
        val existingEntry = data.entries.firstOrNull {
            it.habitId == habit.id && it.date == dateIso
        }
        val currentCount = existingEntry?.completedCount ?: 0L
        val target = habit.targetPerDay.coerceAtLeast(1L)
        val nextCount = if (currentCount >= target) 0L else currentCount + 1L

        viewModelScope.launch {
            val result = dataSource.upsertHabitEntry(
                habitId = habit.id,
                dateIso = dateIso,
                completedCount = nextCount,
                note = existingEntry?.note ?: "",
                existsLocally = existingEntry != null
            )
            if (result.isFailure) {
                _snackbarEvents.tryEmit(result.exceptionOrNull()?.localizedMessage ?: "Failed to update check-in")
            }
        }
    }

    fun updateHabitEntry(habitId: String, dateIso: String, completedCount: Long, note: String) {
        val data = (dashboardState.value as? UiState.Success)?.data
        val existingEntry = data?.entries?.firstOrNull {
            it.habitId == habitId && it.date == dateIso
        }
        viewModelScope.launch {
            val result = dataSource.upsertHabitEntry(
                habitId = habitId,
                dateIso = dateIso,
                completedCount = completedCount,
                note = note,
                existsLocally = existingEntry != null
            )
            if (result.isSuccess) {
                _snackbarEvents.tryEmit("Saved entry for $dateIso")
            } else {
                _snackbarEvents.tryEmit(result.exceptionOrNull()?.localizedMessage ?: "Failed to save entry")
            }
        }
    }

    fun saveHabit(
        editingHabitId: String?,
        name: String,
        description: String,
        iconName: String,
        colorHex: Long,
        targetPerDay: Long,
        frequencyDays: List<Long>,
        archived: Boolean
    ) {
        val data = (dashboardState.value as? UiState.Success)?.data
        val nextOrder = (data?.habits?.maxOfOrNull { it.sortOrder } ?: -1L) + 1L

        viewModelScope.launch {
            val result = if (editingHabitId.isNullOrBlank()) {
                dataSource.createHabit(
                    name = name,
                    description = description,
                    iconName = iconName,
                    colorHex = colorHex,
                    targetPerDay = targetPerDay,
                    frequencyDays = frequencyDays,
                    sortOrder = nextOrder.coerceIn(0L, 10000L)
                ).map { Unit }
            } else {
                dataSource.updateHabit(
                    habitId = editingHabitId,
                    name = name,
                    description = description,
                    iconName = iconName,
                    colorHex = colorHex,
                    targetPerDay = targetPerDay,
                    frequencyDays = frequencyDays,
                    archived = archived
                )
            }
            if (result.isSuccess) {
                _snackbarEvents.tryEmit(if (editingHabitId == null) "Habit created" else "Habit updated")
            } else {
                _snackbarEvents.tryEmit(result.exceptionOrNull()?.localizedMessage ?: "Could not save habit")
            }
        }
    }

    fun toggleArchiveHabit(habit: Habit) {
        viewModelScope.launch {
            val result = dataSource.updateHabit(
                habitId = habit.id,
                name = habit.name,
                description = habit.description,
                iconName = habit.iconName,
                colorHex = habit.colorHex,
                targetPerDay = habit.targetPerDay,
                frequencyDays = habit.frequencyDays,
                archived = !habit.archived
            )
            if (result.isSuccess) {
                _snackbarEvents.tryEmit(if (!habit.archived) "Habit archived" else "Habit restored")
            } else {
                _snackbarEvents.tryEmit(result.exceptionOrNull()?.localizedMessage ?: "Failed to update habit")
            }
        }
    }

    fun deleteHabit(habitId: String) {
        val data = (dashboardState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            val result = dataSource.deleteHabit(habitId, data.entries)
            if (result.isSuccess) {
                if (_selectedStatsHabitId.value == habitId) {
                    _selectedStatsHabitId.value = null
                }
                _snackbarEvents.tryEmit("Habit deleted")
            } else {
                _snackbarEvents.tryEmit(result.exceptionOrNull()?.localizedMessage ?: "Failed to delete habit")
            }
        }
    }

    fun saveDayNote(dateIso: String, note: String, mood: String) {
        val data = (dashboardState.value as? UiState.Success)?.data
        val exists = data?.dayNotes?.any { it.date == dateIso } == true
        viewModelScope.launch {
            val result = dataSource.upsertDayNote(
                dateIso = dateIso,
                note = note,
                mood = mood,
                existsLocally = exists
            )
            if (result.isSuccess) {
                _snackbarEvents.tryEmit("Daily note saved")
            } else {
                _snackbarEvents.tryEmit(result.exceptionOrNull()?.localizedMessage ?: "Failed to save note")
            }
        }
    }

    fun backupNow() {
        val data = (dashboardState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            runBackupInternal(data, DateKey.today().iso, silent = false)
        }
    }

    private suspend fun runBackupInternal(
        data: CadenceDashboardData,
        dateIso: String,
        silent: Boolean
    ) {
        if (_isBackupRunning.value) return
        _isBackupRunning.value = true
        try {
            val json = ExportImportManager.exportToJson(
                habits = data.habits,
                entries = data.entries,
                dayNotes = data.dayNotes,
                pretty = false
            )
            val exists = data.backups.any { it.backupDate == dateIso }
            val result = dataSource.saveDailyBackup(
                backupDateIso = dateIso,
                habitCount = data.habits.size,
                entryCount = data.entries.size,
                dayNoteCount = data.dayNotes.size,
                payloadJson = json,
                existsLocally = exists
            )
            if (result.isSuccess) {
                prefsStore.setLastAutoBackupDate(dateIso)
                if (!silent) {
                    _snackbarEvents.tryEmit("Snapshot backup saved for $dateIso")
                }
            } else if (!silent) {
                _snackbarEvents.tryEmit(result.exceptionOrNull()?.localizedMessage ?: "Backup failed")
            }
        } finally {
            _isBackupRunning.value = false
        }
    }

    fun restoreBackup(backup: DailyBackup) {
        val parsed = ExportImportManager.parseImportPayload(backup.payloadJson)
        if (parsed.isFailure) {
            _snackbarEvents.tryEmit("Backup payload invalid")
            return
        }
        importBundle(parsed.getOrThrow(), "Restored backup from ${backup.backupDate}")
    }

    fun deleteBackup(backupDateIso: String) {
        viewModelScope.launch {
            val result = dataSource.deleteBackup(backupDateIso)
            if (result.isSuccess) {
                _snackbarEvents.tryEmit("Backup deleted")
            } else {
                _snackbarEvents.tryEmit(result.exceptionOrNull()?.localizedMessage ?: "Could not delete backup")
            }
        }
    }

    fun importBundle(bundle: ImportedHabitBundle, successMsg: String? = null) {
        val data = (dashboardState.value as? UiState.Success)?.data ?: CadenceDashboardData()
        val existingHabitIds = data.habits.map { it.id }.toSet()
        val existingEntryIds = data.entries.map { HabitAnalytics.entryId(it.habitId, it.date) }.toSet()
        val existingDayNotes = data.dayNotes.map { it.date }.toSet()

        viewModelScope.launch {
            val result = dataSource.importBundle(
                bundle = bundle,
                existingHabitIds = existingHabitIds,
                existingEntryIds = existingEntryIds,
                existingDayNoteDates = existingDayNotes
            )
            if (result.isSuccess) {
                _snackbarEvents.tryEmit(
                    successMsg ?: "Imported ${bundle.habits.size} habits, ${bundle.entries.size} entries, ${bundle.dayNotes.size} notes"
                )
            } else {
                _snackbarEvents.tryEmit(result.exceptionOrNull()?.localizedMessage ?: "Import failed")
            }
        }
    }

    fun setAutoDailyBackup(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.setAutoDailyBackupEnabled(enabled)
        }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch {
            prefsStore.setThemeMode(mode)
        }
    }

    fun setSimpleMode(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.setSimpleMode(enabled)
        }
    }

    fun setShowDailyNotes(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.setShowDailyNotes(enabled)
        }
    }

    fun setShowTrendGraph(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.setShowTrendGraph(enabled)
        }
    }

    fun setShowYearGrid(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.setShowYearGrid(enabled)
        }
    }

    private companion object {
        const val TAG = "CadenceVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
