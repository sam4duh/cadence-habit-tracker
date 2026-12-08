package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.HabitIconCatalog
import com.example.domain.HabitAnalytics
import com.example.model.DayNote
import com.example.model.Habit
import com.example.model.HabitEntry
import com.example.ui.components.MinimalCard
import com.example.ui.theme.AccentSage
import com.example.util.DateKey
import kotlin.math.roundToInt

@Composable
fun TodayScreen(
    habits: List<Habit>,
    entries: List<HabitEntry>,
    dayNotes: List<DayNote>,
    selectedDate: DateKey,
    simpleMode: Boolean,
    showDailyNotes: Boolean,
    onSelectDate: (DateKey) -> Unit,
    onShiftDate: (Int) -> Unit,
    onToggleHabit: (Habit, String) -> Unit,
    onOpenHabitDetail: (Habit) -> Unit,
    onOpenDayDetail: (DateKey) -> Unit,
    onOpenNewHabit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val today = remember { DateKey.today() }
    val entryMap = remember(entries) { HabitAnalytics.buildEntryLookup(entries) }
    val activeHabits = remember(habits) { habits.filter { !it.archived } }
    val archivedHabits = remember(habits) { habits.filter { it.archived } }
    var showArchived by remember { mutableStateOf(false) }

    val scheduledToday = remember(activeHabits, selectedDate) {
        activeHabits.filter { it.isScheduledOn(selectedDate.isoDayOfWeek) }
    }
    val unscheduledToday = remember(activeHabits, selectedDate) {
        activeHabits.filter { !it.isScheduledOn(selectedDate.isoDayOfWeek) }
    }
    val completedCount = remember(scheduledToday, entryMap, selectedDate) {
        scheduledToday.count { HabitAnalytics.isHabitCompletedOn(it, selectedDate.iso, entryMap) }
    }
    val completionFraction = if (scheduledToday.isEmpty()) 0f else completedCount.toFloat() / scheduledToday.size.toFloat()
    val dayNote = remember(dayNotes, selectedDate) {
        dayNotes.firstOrNull { it.date == selectedDate.iso }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Date Header
        item {
            MinimalCard(padding = if (simpleMode) 12.dp else 14.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onShiftDate(-1) },
                                modifier = Modifier.testTag("date_prev_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous day")
                            }
                            Column {
                                Text(
                                    text = if (selectedDate == today) "Today" else selectedDate.shortLabel(),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = selectedDate.shortLabel(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (selectedDate != today) {
                                TextButton(onClick = { onSelectDate(today) }) {
                                    Text("Today")
                                }
                            } else if (scheduledToday.isNotEmpty() && simpleMode) {
                                Text(
                                    text = "$completedCount / ${scheduledToday.size}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(end = 4.dp)
                                )
                            }
                            IconButton(
                                onClick = { onShiftDate(1) },
                                modifier = Modifier.testTag("date_next_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next day")
                            }
                        }
                    }

                    if (!simpleMode) {
                        // 7-day rolling box strip
                        val anchorEnd = if (selectedDate > today) selectedDate else today
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            for (offset in 6 downTo 0) {
                                val d = anchorEnd.minusDays(offset)
                                val (done, sched) = HabitAnalytics.overallCompletionRatioOn(activeHabits, d, entryMap)
                                val ratio = if (sched == 0) 0f else done.toFloat() / sched.toFloat()
                                val isSelected = d == selectedDate
                                Surface(
                                    onClick = { onSelectDate(d) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = when {
                                        isSelected -> MaterialTheme.colorScheme.primary
                                        ratio >= 0.8f -> AccentSage.copy(alpha = 0.22f)
                                        ratio > 0f -> AccentSage.copy(alpha = 0.11f)
                                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                    },
                                    border = if (d == today && !isSelected) {
                                        BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f))
                                    } else {
                                        null
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(54.dp)
                                        .testTag("week_strip_${d.iso}")
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = DateKey.DOW_SINGLE[d.isoDayOfWeek - 1],
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.75f)
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "${d.day}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        if (scheduledToday.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "$completedCount of ${scheduledToday.size} completed",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${(completionFraction * 100).roundToInt()}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { completionFraction },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = AccentSage,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                    strokeCap = StrokeCap.Round
                                )
                            }
                        }
                    }
                }
            }
        }

        // Daily Note Card (toggleable)
        if (showDailyNotes) {
            item {
                Surface(
                    onClick = { onOpenDayDetail(selectedDate) },
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("today_note_card")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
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
                                imageVector = Icons.Rounded.EditNote,
                                contentDescription = "Daily note",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Daily Note",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (!dayNote?.mood.isNullOrBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            text = dayNote.mood,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = dayNote?.note?.takeIf { it.isNotBlank() }
                                    ?: "Tap to add a note for ${selectedDate.shortLabel()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Empty state
        if (activeHabits.isEmpty()) {
            item {
                MinimalCard(padding = 28.dp) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GridOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "No habits yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Create your first habit to start tracking.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onOpenNewHabit,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("empty_create_habit_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("New Habit")
                        }
                    }
                }
            }
        }

        // Scheduled habits
        items(scheduledToday, key = { it.id }) { habit ->
            HabitRowCard(
                habit = habit,
                selectedDate = selectedDate,
                entryMap = entryMap,
                isScheduledToday = true,
                simpleMode = simpleMode,
                onToggle = { onToggleHabit(habit, selectedDate.iso) },
                onClick = { onOpenHabitDetail(habit) }
            )
        }

        // Off-schedule habits
        if (unscheduledToday.isNotEmpty()) {
            item {
                Text(
                    text = "Later this week",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp, start = 4.dp)
                )
            }
            items(unscheduledToday, key = { it.id }) { habit ->
                HabitRowCard(
                    habit = habit,
                    selectedDate = selectedDate,
                    entryMap = entryMap,
                    isScheduledToday = false,
                    simpleMode = simpleMode,
                    onToggle = { onToggleHabit(habit, selectedDate.iso) },
                    onClick = { onOpenHabitDetail(habit) }
                )
            }
        }

        // Archived habits
        if (archivedHabits.isNotEmpty()) {
            item {
                Surface(
                    onClick = { showArchived = !showArchived },
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Archived (${archivedHabits.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Icon(
                            imageVector = if (showArchived) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (showArchived) {
                items(archivedHabits, key = { it.id }) { habit ->
                    HabitRowCard(
                        habit = habit,
                        selectedDate = selectedDate,
                        entryMap = entryMap,
                        isScheduledToday = false,
                        simpleMode = simpleMode,
                        onToggle = { onToggleHabit(habit, selectedDate.iso) },
                        onClick = { onOpenHabitDetail(habit) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HabitRowCard(
    habit: Habit,
    selectedDate: DateKey,
    entryMap: Map<String, HabitEntry>,
    isScheduledToday: Boolean,
    simpleMode: Boolean,
    onToggle: () -> Unit,
    onClick: () -> Unit
) {
    val accent = Color(habit.colorHex)
    val entry = entryMap[HabitAnalytics.entryId(habit.id, selectedDate.iso)]
    val count = entry?.completedCount ?: 0L
    val target = habit.targetPerDay.coerceAtLeast(1L)
    val isDone = count >= target

    val streak = remember(habit, entryMap, selectedDate) {
        var s = 0
        var cursor = selectedDate
        if (habit.isScheduledOn(cursor.isoDayOfWeek) && !HabitAnalytics.isHabitCompletedOn(habit, cursor.iso, entryMap)) {
            cursor = cursor.minusDays(1)
        }
        var steps = 0
        while (steps < 365) {
            if (habit.isScheduledOn(cursor.isoDayOfWeek)) {
                if (HabitAnalytics.isHabitCompletedOn(habit, cursor.iso, entryMap)) s++ else break
            }
            cursor = cursor.minusDays(1)
            steps++
        }
        s
    }

    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (isDone) accent.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("habit_card_${habit.id}")
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = if (isScheduledToday) 0.14f else 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = HabitIconCatalog.resolve(habit.iconName),
                    contentDescription = habit.name,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(if (simpleMode) 2.dp else 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = habit.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (streak > 0) {
                        Text(
                            text = "${streak}d",
                            style = MaterialTheme.typography.labelMedium,
                            color = accent
                        )
                    }
                }

                if (!simpleMode) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (offset in 6 downTo 0) {
                            val d = selectedDate.minusDays(offset)
                            val r = HabitAnalytics.completionRatioOn(habit, d.iso, entryMap)
                            val scheduled = habit.isScheduledOn(d.isoDayOfWeek)
                            Box(
                                modifier = Modifier
                                    .size(11.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(
                                        when {
                                            r >= 1f -> accent
                                            r > 0f -> accent.copy(alpha = 0.45f)
                                            scheduled -> MaterialTheme.colorScheme.surfaceVariant
                                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                        }
                                    )
                            )
                        }
                        if (target > 1L) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "$count/$target",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!entry?.note.isNullOrBlank()) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Rounded.EditNote,
                                contentDescription = "Has note",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                } else if (target > 1L || !entry?.note.isNullOrBlank()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (target > 1L) {
                            Text(
                                text = "$count / $target",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!entry?.note.isNullOrBlank()) {
                            Icon(
                                imageVector = Icons.Rounded.EditNote,
                                contentDescription = "Has note",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isDone) accent else Color.Transparent)
                    .border(
                        width = 1.5.dp,
                        color = if (isDone) accent else MaterialTheme.colorScheme.outline,
                        shape = RoundedCornerShape(14.dp)
                    )
                    .clickable(onClick = onToggle)
                    .testTag("toggle_habit_${habit.id}"),
                contentAlignment = Alignment.Center
            ) {
                if (isDone) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Completed",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                } else if (target > 1L && count > 0L) {
                    Text(
                        text = "$count",
                        style = MaterialTheme.typography.labelLarge,
                        color = accent
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(MaterialTheme.colorScheme.outline)
                    )
                }
            }
        }
    }
}
