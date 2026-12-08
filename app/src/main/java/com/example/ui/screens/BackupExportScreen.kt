package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.UserPreferences
import com.example.domain.ExportImportManager
import com.example.domain.ImportedHabitBundle
import com.example.model.DailyBackup
import com.example.model.DayNote
import com.example.model.Habit
import com.example.model.HabitEntry
import com.example.ui.components.MinimalCard
import com.example.ui.theme.AccentSage
import com.example.util.DateKey

@Composable
fun BackupExportScreen(
    isGoogleConnected: Boolean,
    userEmail: String?,
    userName: String?,
    habits: List<Habit>,
    entries: List<HabitEntry>,
    dayNotes: List<DayNote>,
    backups: List<DailyBackup>,
    preferences: UserPreferences,
    isBackupRunning: Boolean,
    selectedYear: Int,
    onToggleSimpleMode: (Boolean) -> Unit,
    onToggleDailyNotes: (Boolean) -> Unit,
    onToggleTrendGraph: (Boolean) -> Unit,
    onToggleYearGrid: (Boolean) -> Unit,
    onToggleAutoBackup: (Boolean) -> Unit,
    onBackupNow: () -> Unit,
    onRestoreBackup: (DailyBackup) -> Unit,
    onDeleteBackup: (String) -> Unit,
    onImportBundle: (ImportedHabitBundle) -> Unit,
    onThemeModeChange: (String) -> Unit,
    onConnectGoogle: () -> Unit,
    onSwitchToLocalMode: () -> Unit,
    onSignOut: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var svgHabitId by remember { mutableStateOf<String?>(null) }
    var importText by remember { mutableStateOf("") }
    var showExportDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var pendingImportBundle by remember { mutableStateOf<ImportedHabitBundle?>(null) }
    var pendingRestoreBackup by remember { mutableStateOf<DailyBackup?>(null) }

    val jsonExport = remember(habits, entries, dayNotes) {
        ExportImportManager.exportToJson(habits, entries, dayNotes, pretty = true)
    }
    val transferString = remember(habits, entries, dayNotes) {
        ExportImportManager.exportToTransferString(habits, entries, dayNotes)
    }
    val selectedSvgHabit = remember(habits, svgHabitId) {
        svgHabitId?.let { id -> habits.firstOrNull { it.id == id } }
    }
    val svgExport = remember(selectedYear, habits, entries, selectedSvgHabit) {
        ExportImportManager.exportYearSvg(selectedYear, habits, entries, selectedSvgHabit)
    }

    val saveJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(jsonExport.toByteArray(Charsets.UTF_8))
                }
                onShowMessage("Backup file saved")
            } catch (e: Exception) {
                onShowMessage("Could not save file: ${e.localizedMessage}")
            }
        }
    }

    val saveSvgLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/svg+xml")
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(svgExport.toByteArray(Charsets.UTF_8))
                }
                onShowMessage("Year chart saved")
            } catch (e: Exception) {
                onShowMessage("Could not save chart: ${e.localizedMessage}")
            }
        }
    }

    val openImportFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                importText = content
                val parsed = ExportImportManager.parseImportPayload(content)
                if (parsed.isSuccess) {
                    showImportDialog = false
                    pendingImportBundle = parsed.getOrThrow()
                } else {
                    onShowMessage(parsed.exceptionOrNull()?.localizedMessage ?: "Couldn't read that backup file")
                }
            } catch (e: Exception) {
                onShowMessage("Could not open file: ${e.localizedMessage}")
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Simple / Features Toggles Card
        item {
            MinimalCard(padding = 18.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "View",
                        style = MaterialTheme.typography.titleMedium
                    )
                    SettingsToggleRow(
                        title = "Simple mode",
                        subtitle = "Keep screens minimal with just the essentials",
                        checked = preferences.simpleMode,
                        onCheckedChange = onToggleSimpleMode,
                        testTag = "settings_simple_mode_switch"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    SettingsToggleRow(
                        title = "Daily notes",
                        subtitle = "Show daily reflection card and Notes tab",
                        checked = preferences.showDailyNotes,
                        onCheckedChange = onToggleDailyNotes,
                        testTag = "settings_daily_notes_switch"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    SettingsToggleRow(
                        title = "Progress graph",
                        subtitle = "Show line graph in Statistics",
                        checked = preferences.showTrendGraph,
                        onCheckedChange = onToggleTrendGraph,
                        testTag = "settings_trend_graph_switch"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    SettingsToggleRow(
                        title = "Year grid",
                        subtitle = "Show yearly overview boxes in Statistics",
                        checked = preferences.showYearGrid,
                        onCheckedChange = onToggleYearGrid,
                        testTag = "settings_year_grid_switch"
                    )
                }
            }
        }

        // Account & Sync Card
        item {
            MinimalCard(padding = 18.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isGoogleConnected) AccentSage.copy(alpha = 0.15f)
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isGoogleConnected) Icons.Rounded.CloudDone else Icons.Rounded.Smartphone,
                                    contentDescription = if (isGoogleConnected) "Google sync active" else "On this device",
                                    tint = if (isGoogleConnected) AccentSage else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = if (isGoogleConnected) {
                                        userName?.takeIf { it.isNotBlank() } ?: "Google Account"
                                    } else {
                                        "Saved on this device"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isGoogleConnected) {
                                        userEmail?.takeIf { it.isNotBlank() } ?: "Synced with Google"
                                    } else {
                                        "Connect Google to sync across devices"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (isGoogleConnected) {
                            TextButton(
                                onClick = onSignOut,
                                modifier = Modifier.testTag("sign_out_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Sign out")
                            }
                        }
                    }

                    if (!isGoogleConnected) {
                        Button(
                            onClick = onConnectGoogle,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("connect_google_button")
                        ) {
                            Text("Connect Google")
                        }
                    } else {
                        TextButton(
                            onClick = onSwitchToLocalMode,
                            modifier = Modifier
                                .align(Alignment.Start)
                                .testTag("switch_local_mode_button")
                        ) {
                            Text(
                                text = "Switch to device-only mode",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Daily Backup Card
        item {
            MinimalCard(padding = 18.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Daily Backup",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = if (preferences.lastAutoBackupDate.isNotBlank()) {
                                    "Last saved ${preferences.lastAutoBackupDate}"
                                } else {
                                    "Automatically saves once a day"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = preferences.autoDailyBackupEnabled,
                            onCheckedChange = onToggleAutoBackup,
                            modifier = Modifier.testTag("auto_backup_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onBackupNow,
                            enabled = !isBackupRunning,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("backup_now_button")
                        ) {
                            if (isBackupRunning) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            } else {
                                Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text("Back up now")
                        }

                        if (backups.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { showHistoryDialog = true },
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.height(46.dp)
                            ) {
                                Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("History (${backups.size})")
                            }
                        }
                    }
                }
            }
        }

        // Export & Import Card
        item {
            MinimalCard(padding = 6.dp) {
                Column {
                    SettingsActionRow(
                        icon = Icons.Rounded.FileUpload,
                        title = "Export data",
                        subtitle = "Save a backup file, transfer code, or year chart",
                        onClick = { showExportDialog = true },
                        modifier = Modifier.testTag("open_export_dialog_row")
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                    SettingsActionRow(
                        icon = Icons.Rounded.FileOpen,
                        title = "Import data",
                        subtitle = "Restore from a file or transfer code",
                        onClick = { showImportDialog = true },
                        modifier = Modifier.testTag("open_import_dialog_row")
                    )
                }
            }
        }

        // Appearance Card
        item {
            MinimalCard(padding = 18.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Appearance",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("system" to "System", "light" to "Light", "dark" to "Dark").forEach { (mode, label) ->
                            FilterChip(
                                selected = preferences.themeMode == mode,
                                onClick = { onThemeModeChange(mode) },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }
        }
    }

    // Export Modal
    if (showExportDialog) {
        Dialog(
            onDismissRequest = { showExportDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .widthIn(max = 440.dp)
                    .padding(vertical = 16.dp),
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Export Data",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    ExportOptionBlock(
                        title = "Backup file",
                        subtitle = "All habits, check-ins, and notes",
                        primaryLabel = "Save",
                        primaryIcon = Icons.Rounded.Download,
                        onPrimary = {
                            saveJsonLauncher.launch("cadence_backup_${DateKey.today().iso}.json")
                        },
                        onCopy = {
                            copyToClipboard(context, "Cadence Backup", jsonExport)
                            onShowMessage("Copied backup data")
                        },
                        onShare = {
                            shareText(context, "Cadence Habit Backup", jsonExport)
                        }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

                    ExportOptionBlock(
                        title = "Quick transfer code",
                        subtitle = "Single line to paste on another phone",
                        primaryLabel = "Copy",
                        primaryIcon = Icons.Rounded.ContentCopy,
                        onPrimary = {
                            copyToClipboard(context, "Cadence Transfer Code", transferString)
                            onShowMessage("Copied transfer code")
                        },
                        onCopy = null,
                        onShare = {
                            shareText(context, "Cadence Transfer Code", transferString)
                        }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "$selectedYear year chart",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = svgHabitId == null,
                                onClick = { svgHabitId = null },
                                label = { Text("All") }
                            )
                            habits.filter { !it.archived }.forEach { h ->
                                FilterChip(
                                    selected = svgHabitId == h.id,
                                    onClick = { svgHabitId = h.id },
                                    label = { Text(h.name, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { saveSvgLauncher.launch("cadence_${selectedYear}.svg") },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier.weight(1f).height(44.dp)
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save", maxLines = 1, softWrap = false)
                            }
                            OutlinedButton(
                                onClick = { shareText(context, "Cadence $selectedYear Chart", svgExport) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier.weight(1f).height(44.dp)
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share", maxLines = 1, softWrap = false)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showExportDialog = false }) {
                            Text("Done")
                        }
                    }
                }
            }
        }
    }

    // Import Modal
    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Import Data") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Choose a saved backup file or paste a transfer code from another device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = { openImportFileLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                        modifier = Modifier.fillMaxWidth().height(46.dp)
                    ) {
                        Icon(Icons.Rounded.FileOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Choose backup file")
                    }
                    OutlinedTextField(
                        value = importText,
                        onValueChange = { importText = it },
                        placeholder = { Text("Or paste backup text here") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("import_payload_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = ExportImportManager.parseImportPayload(importText)
                        if (parsed.isSuccess) {
                            showImportDialog = false
                            pendingImportBundle = parsed.getOrThrow()
                        } else {
                            onShowMessage(parsed.exceptionOrNull()?.localizedMessage ?: "Couldn't read that backup")
                        }
                    },
                    enabled = importText.isNotBlank(),
                    modifier = Modifier.testTag("parse_import_button")
                ) {
                    Text("Continue")
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Saved Backups History Modal
    if (showHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showHistoryDialog = false },
            title = { Text("Saved Backups") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    backups.take(10).forEach { backup ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = backup.backupDate,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "${backup.habitCount} habits · ${backup.entryCount} check-ins",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row {
                                IconButton(
                                    onClick = {
                                        showHistoryDialog = false
                                        pendingRestoreBackup = backup
                                    }
                                ) {
                                    Icon(Icons.Rounded.Restore, contentDescription = "Restore ${backup.backupDate}")
                                }
                                IconButton(onClick = { onDeleteBackup(backup.backupDate) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete ${backup.backupDate}")
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHistoryDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    pendingImportBundle?.let { bundle ->
        AlertDialog(
            onDismissRequest = { pendingImportBundle = null },
            title = { Text("Import Habits?") },
            text = {
                Text(
                    "Found ${bundle.habits.size} habits, ${bundle.entries.size} check-ins, and ${bundle.dayNotes.size} notes. Add them to your tracker?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onImportBundle(bundle)
                        importText = ""
                        pendingImportBundle = null
                    }
                ) {
                    Text("Import")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingImportBundle = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    pendingRestoreBackup?.let { backup ->
        AlertDialog(
            onDismissRequest = { pendingRestoreBackup = null },
            title = { Text("Restore ${backup.backupDate}?") },
            text = {
                Text(
                    "Restore ${backup.habitCount} habits, ${backup.entryCount} check-ins, and ${backup.dayNoteCount} notes from this backup?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRestoreBackup(backup)
                        pendingRestoreBackup = null
                    }
                ) {
                    Text("Restore")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreBackup = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = Color.Transparent,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(19.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ExportOptionBlock(
    title: String,
    subtitle: String,
    primaryLabel: String,
    primaryIcon: ImageVector,
    onPrimary: () -> Unit,
    onCopy: (() -> Unit)?,
    onShare: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onPrimary,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier.weight(1f).height(44.dp)
            ) {
                Icon(primaryIcon, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(primaryLabel, maxLines = 1, softWrap = false)
            }
            OutlinedButton(
                onClick = onShare,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier.weight(1f).height(44.dp)
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Share", maxLines = 1, softWrap = false)
            }
            if (onCopy != null) {
                OutlinedButton(
                    onClick = onCopy,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier.height(44.dp)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun shareText(context: Context, subject: String, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, subject))
}
