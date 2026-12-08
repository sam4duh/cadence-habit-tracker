package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.HabitIconCatalog
import com.example.domain.HabitAnalytics
import com.example.model.DayNote
import com.example.model.Habit
import com.example.model.HabitEntry
import com.example.ui.theme.HabitColorPalette
import com.example.util.DateKey
import kotlin.math.roundToInt

@Composable
fun HabitEditorDialog(
    initialHabit: Habit?,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        description: String,
        iconName: String,
        colorHex: Long,
        targetPerDay: Long,
        frequencyDays: List<Long>,
        archived: Boolean
    ) -> Unit
) {
    var name by remember(initialHabit) { mutableStateOf(initialHabit?.name ?: "") }
    var description by remember(initialHabit) { mutableStateOf(initialHabit?.description ?: "") }
    var iconName by remember(initialHabit) { mutableStateOf(initialHabit?.iconName ?: "check_circle") }
    var colorHex by remember(initialHabit) { mutableLongStateOf(initialHabit?.colorHex ?: HabitColorPalette.first().second) }
    var targetPerDay by remember(initialHabit) { mutableLongStateOf(initialHabit?.targetPerDay ?: 1L) }
    var selectedDays by remember(initialHabit) {
        mutableStateOf((initialHabit?.frequencyDays ?: listOf(1L, 2L, 3L, 4L, 5L, 6L, 7L)).toSet())
    }
    var showIconPicker by remember { mutableStateOf(false) }

    val selectedColor = Color(colorHex)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 520.dp)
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (initialHabit == null) "New Habit" else "Edit Habit",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close editor")
                    }
                }

                // Icon + Name preview row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        onClick = { showIconPicker = true },
                        shape = RoundedCornerShape(14.dp),
                        color = selectedColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, selectedColor.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .size(58.dp)
                            .testTag("choose_icon_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = HabitIconCatalog.resolve(iconName),
                                contentDescription = "Choose habit icon",
                                tint = selectedColor,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = name,
                        onValueChange = { if (it.length <= 80) name = it },
                        label = { Text("Habit name") },
                        placeholder = { Text("e.g., Morning Run, Read 20 pages") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("habit_name_input")
                    )
                }

                OutlinedButton(
                    onClick = { showIconPicker = true },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = HabitIconCatalog.resolve(iconName),
                        contentDescription = null,
                        tint = selectedColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Icon: ${HabitIconCatalog.labelFor(iconName)} (${HabitIconCatalog.icons.size} icons)"
                    )
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { if (it.length <= 240) description = it },
                    label = { Text("Cue or note (optional)") },
                    placeholder = { Text("After coffee, 15 minutes...") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                // Color picker
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Habit Accent",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HabitColorPalette.forEach { (label, hex) ->
                            val isSelected = colorHex == hex
                            val c = Color(hex)
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .then(
                                        if (isSelected) {
                                            Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .clickable { colorHex = hex },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = label,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Daily target count
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Daily Target",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Completions per scheduled day",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = { if (targetPerDay > 1L) targetPerDay-- },
                            enabled = targetPerDay > 1L
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease target")
                        }
                        Text(
                            text = "$targetPerDay",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        IconButton(
                            onClick = { if (targetPerDay < 99L) targetPerDay++ },
                            enabled = targetPerDay < 99L
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Increase target")
                        }
                    }
                }

                // Scheduled days
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Schedule",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        (1..7).forEach { dow ->
                            val active = selectedDays.contains(dow.toLong())
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (active) selectedColor
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .clickable {
                                        val next = selectedDays.toMutableSet()
                                        if (active && next.size > 1) {
                                            next.remove(dow.toLong())
                                        } else {
                                            next.add(dow.toLong())
                                        }
                                        selectedDays = next
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = DateKey.DOW_SINGLE[dow - 1],
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (name.trim().isNotEmpty()) {
                                onSave(
                                    name.trim(),
                                    description.trim(),
                                    iconName,
                                    colorHex,
                                    targetPerDay,
                                    selectedDays.sorted(),
                                    initialHabit?.archived ?: false
                                )
                            }
                        },
                        enabled = name.trim().isNotEmpty(),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("save_habit_button")
                    ) {
                        Text(if (initialHabit == null) "Create Habit" else "Save Changes")
                    }
                }
            }
        }
    }

    if (showIconPicker) {
        IconPickerDialog(
            selectedIconName = iconName,
            accentColor = selectedColor,
            onSelect = { chosen ->
                iconName = chosen
                showIconPicker = false
            },
            onDismiss = { showIconPicker = false }
        )
    }
}

@Composable
fun IconPickerDialog(
    selectedIconName: String,
    accentColor: Color,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }

    val filteredIcons = remember(searchQuery, selectedCategory) {
        HabitIconCatalog.filter(searchQuery, selectedCategory)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.86f)
                .widthIn(max = 560.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Select Icon",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${filteredIcons.size} vector icons available",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close icon picker")
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search icons (e.g. run, book, water, code)") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("icon_search_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HabitIconCatalog.categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) }
                        )
                    }
                }

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 68.dp),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredIcons, key = { it.key }) { item ->
                        val isSelected = item.key == selectedIconName
                        Surface(
                            onClick = { onSelect(item.key) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) accentColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = if (isSelected) BorderStroke(1.5.dp, accentColor) else null,
                            modifier = Modifier
                                .aspectRatio(0.92f)
                                .testTag("icon_item_${item.key}")
                        ) {
                            Column(
                                modifier = Modifier.padding(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = item.vector,
                                    contentDescription = item.label,
                                    tint = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DayDetailDialog(
    date: DateKey,
    habits: List<Habit>,
    entries: List<HabitEntry>,
    existingDayNote: DayNote?,
    onSaveDayNote: (note: String, mood: String) -> Unit,
    onUpdateHabitEntry: (habitId: String, count: Long, note: String) -> Unit,
    onDismiss: () -> Unit
) {
    var noteText by remember(date, existingDayNote) { mutableStateOf(existingDayNote?.note ?: "") }
    var selectedMood by remember(date, existingDayNote) { mutableStateOf(existingDayNote?.mood ?: "") }
    val moods = listOf("Focused", "Steady", "Calm", "Energized", "Tired")
    val entryMap = remember(entries) { HabitAnalytics.buildEntryLookup(entries) }
    val activeHabits = remember(habits) { habits.filter { !it.archived } }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 540.dp)
                .padding(vertical = 16.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = date.fullLabel(),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = date.iso,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close day detail")
                    }
                }

                // Daily Journal Note
                Text(
                    text = "Daily Note",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    moods.forEach { mood ->
                        FilterChip(
                            selected = selectedMood == mood,
                            onClick = { selectedMood = if (selectedMood == mood) "" else mood },
                            label = { Text(mood) }
                        )
                    }
                }

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { if (it.length <= 2000) noteText = it },
                    placeholder = { Text("Write reflections, blockers, or highlights for this day...") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("day_note_input")
                )

                Button(
                    onClick = {
                        onSaveDayNote(noteText, selectedMood)
                        onDismiss()
                    },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("save_day_note_button")
                ) {
                    Text("Save Daily Note")
                }

                if (activeHabits.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    Text(
                        text = "Habits on ${date.shortLabel()}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    activeHabits.forEach { habit ->
                        val entry = entryMap[HabitAnalytics.entryId(habit.id, date.iso)]
                        var count by remember(habit.id, date.iso, entry?.completedCount) {
                            mutableLongStateOf(entry?.completedCount ?: 0L)
                        }
                        var habitNote by remember(habit.id, date.iso, entry?.note) {
                            mutableStateOf(entry?.note ?: "")
                        }
                        val accent = Color(habit.colorHex)

                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(accent.copy(alpha = 0.15f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = HabitIconCatalog.resolve(habit.iconName),
                                                contentDescription = null,
                                                tint = accent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = habit.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "$count / ${habit.targetPerDay}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = {
                                                if (count > 0L) {
                                                    count--
                                                    onUpdateHabitEntry(habit.id, count, habitNote)
                                                }
                                            }
                                        ) {
                                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease count")
                                        }
                                        IconButton(
                                            onClick = {
                                                if (count < 999L) {
                                                    count++
                                                    onUpdateHabitEntry(habit.id, count, habitNote)
                                                }
                                            }
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = "Increase count")
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = habitNote,
                                    onValueChange = { if (it.length <= 1000) habitNote = it },
                                    placeholder = { Text("Note for ${habit.name}...") },
                                    singleLine = true,
                                    trailingIcon = {
                                        if (habitNote != (entry?.note ?: "")) {
                                            IconButton(
                                                onClick = { onUpdateHabitEntry(habit.id, count, habitNote) }
                                            ) {
                                                Icon(Icons.Rounded.Check, contentDescription = "Save habit note")
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HabitDetailDialog(
    habit: Habit,
    allHabits: List<Habit>,
    entries: List<HabitEntry>,
    dayNotes: List<DayNote>,
    selectedMonth: Pair<Int, Int>,
    selectedYear: Int,
    selectedDate: DateKey,
    onShiftMonth: (Int) -> Unit,
    onShiftYear: (Int) -> Unit,
    onDayClick: (DateKey) -> Unit,
    onEdit: () -> Unit,
    onToggleArchive: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val accent = Color(habit.colorHex)
    val stats = remember(habit, entries) { HabitAnalytics.computeHabitStats(habit, entries) }
    val trend = remember(habit, entries) {
        HabitAnalytics.buildTrendSeries(allHabits, entries, habit.id, 30)
    }
    var confirmDelete by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.90f)
                .widthIn(max = 580.dp),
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
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = HabitIconCatalog.resolve(habit.iconName),
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column {
                            Text(
                                text = habit.name,
                                style = MaterialTheme.typography.headlineSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (habit.description.isNotBlank()) {
                                Text(
                                    text = habit.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close details")
                    }
                }

                // Quick Stat Tiles
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MiniStatTile(
                        label = "Streak",
                        value = "${stats.currentStreak}d",
                        accent = accent,
                        modifier = Modifier.weight(1f)
                    )
                    MiniStatTile(
                        label = "Best",
                        value = "${stats.longestStreak}d",
                        accent = accent,
                        modifier = Modifier.weight(1f)
                    )
                    MiniStatTile(
                        label = "Rate",
                        value = "${(stats.overallRate * 100).roundToInt()}%",
                        accent = accent,
                        modifier = Modifier.weight(1f)
                    )
                    MiniStatTile(
                        label = "Score",
                        value = "${stats.consistencyScore}",
                        accent = accent,
                        modifier = Modifier.weight(1f)
                    )
                }

                MinimalCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "30-Day Performance Trend",
                            style = MaterialTheme.typography.titleSmall
                        )
                        TrendLineChart(points = trend, accentColor = accent)
                    }
                }

                MinimalCard {
                    MonthlyBoxGrid(
                        year = selectedMonth.first,
                        month = selectedMonth.second,
                        habits = allHabits,
                        entries = entries,
                        dayNotes = dayNotes,
                        selectedHabit = habit,
                        selectedDate = selectedDate,
                        accentColor = accent,
                        onShiftMonth = onShiftMonth,
                        onDayClick = onDayClick
                    )
                }

                MinimalCard {
                    YearlyHeatmapGrid(
                        year = selectedYear,
                        habits = allHabits,
                        entries = entries,
                        dayNotes = dayNotes,
                        selectedHabit = habit,
                        selectedDate = selectedDate,
                        accentColor = accent,
                        onShiftYear = onShiftYear,
                        onDayClick = onDayClick
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onEdit,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Edit")
                    }
                    OutlinedButton(
                        onClick = onToggleArchive,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(
                            imageVector = if (habit.archived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (habit.archived) "Restore" else "Archive")
                    }
                    OutlinedButton(
                        onClick = { confirmDelete = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete habit", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete \"${habit.name}\"?") },
            text = { Text("This permanently deletes this habit and all of its logged check-ins.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDelete()
                        onDismiss()
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun MiniStatTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = accent,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
