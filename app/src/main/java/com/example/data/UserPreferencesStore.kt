package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.cadenceDataStore by preferencesDataStore(name = "cadence_preferences")

data class UserPreferences(
    val autoDailyBackupEnabled: Boolean = true,
    val lastAutoBackupDate: String = "",
    val themeMode: String = "system", // "system", "light", "dark"
    val localOnlyMode: Boolean = false,
    val skipLocalMergePrompt: Boolean = false,
    val simpleMode: Boolean = true,
    val showDailyNotes: Boolean = true,
    val showTrendGraph: Boolean = true,
    val showYearGrid: Boolean = true
)

class UserPreferencesStore(private val context: Context) {
    private object Keys {
        val AUTO_DAILY_BACKUP = booleanPreferencesKey("auto_daily_backup_enabled")
        val LAST_AUTO_BACKUP_DATE = stringPreferencesKey("last_auto_backup_date")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LOCAL_ONLY_MODE = booleanPreferencesKey("local_only_mode")
        val SKIP_LOCAL_MERGE_PROMPT = booleanPreferencesKey("skip_local_merge_prompt")
        val SIMPLE_MODE = booleanPreferencesKey("simple_mode")
        val SHOW_DAILY_NOTES = booleanPreferencesKey("show_daily_notes")
        val SHOW_TREND_GRAPH = booleanPreferencesKey("show_trend_graph")
        val SHOW_YEAR_GRID = booleanPreferencesKey("show_year_grid")
    }

    val preferences: Flow<UserPreferences> = context.cadenceDataStore.data.map { prefs ->
        UserPreferences(
            autoDailyBackupEnabled = prefs[Keys.AUTO_DAILY_BACKUP] ?: true,
            lastAutoBackupDate = prefs[Keys.LAST_AUTO_BACKUP_DATE] ?: "",
            themeMode = prefs[Keys.THEME_MODE] ?: "system",
            localOnlyMode = prefs[Keys.LOCAL_ONLY_MODE] ?: false,
            skipLocalMergePrompt = prefs[Keys.SKIP_LOCAL_MERGE_PROMPT] ?: false,
            simpleMode = prefs[Keys.SIMPLE_MODE] ?: true,
            showDailyNotes = prefs[Keys.SHOW_DAILY_NOTES] ?: true,
            showTrendGraph = prefs[Keys.SHOW_TREND_GRAPH] ?: true,
            showYearGrid = prefs[Keys.SHOW_YEAR_GRID] ?: true
        )
    }

    suspend fun setAutoDailyBackupEnabled(enabled: Boolean) {
        context.cadenceDataStore.edit { it[Keys.AUTO_DAILY_BACKUP] = enabled }
    }

    suspend fun setLastAutoBackupDate(dateIso: String) {
        context.cadenceDataStore.edit { it[Keys.LAST_AUTO_BACKUP_DATE] = dateIso }
    }

    suspend fun setThemeMode(mode: String) {
        context.cadenceDataStore.edit { it[Keys.THEME_MODE] = mode }
    }

    suspend fun setLocalOnlyMode(enabled: Boolean) {
        context.cadenceDataStore.edit {
            it[Keys.LOCAL_ONLY_MODE] = enabled
            if (enabled) it[Keys.SKIP_LOCAL_MERGE_PROMPT] = false
        }
    }

    suspend fun setSkipLocalMergePrompt(skip: Boolean) {
        context.cadenceDataStore.edit { it[Keys.SKIP_LOCAL_MERGE_PROMPT] = skip }
    }

    suspend fun setSimpleMode(enabled: Boolean) {
        context.cadenceDataStore.edit { it[Keys.SIMPLE_MODE] = enabled }
    }

    suspend fun setShowDailyNotes(enabled: Boolean) {
        context.cadenceDataStore.edit { it[Keys.SHOW_DAILY_NOTES] = enabled }
    }

    suspend fun setShowTrendGraph(enabled: Boolean) {
        context.cadenceDataStore.edit { it[Keys.SHOW_TREND_GRAPH] = enabled }
    }

    suspend fun setShowYearGrid(enabled: Boolean) {
        context.cadenceDataStore.edit { it[Keys.SHOW_YEAR_GRID] = enabled }
    }
}
