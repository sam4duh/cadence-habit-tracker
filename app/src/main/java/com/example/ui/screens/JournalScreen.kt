package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.HabitIconCatalog
import com.example.domain.HabitAnalytics
import com.example.model.DayNote
import com.example.model.Habit
import com.example.model.HabitEntry
import com.example.ui.components.MinimalCard
import com.example.util.DateKey

@Composable
fun JournalScreen(
    habits: List<Habit>,
    entries: List<HabitEntry>,
    dayNotes: List<DayNote>,
    selectedDate: DateKey,
    onOpenDayDetail: (DateKey) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    val habitById = remember(habits) { habits.associateBy { it.id } }
    val entryMap = remember(entries) { HabitAnalytics.buildEntryLookup(entries) }
    val activeHabits = remember(habits) { habits.filter { !it.archived } }

    // Combine all dates that have either a dayNote OR a habit entry note
    val journalDates = remember(dayNotes, entries, searchQuery, habitById) {
        val noteDates = dayNotes.filter { it.note.isNotBlank() || it.mood.isNotBlank() }.map { it.date }
        val entryNoteDates = entries.filter { it.note.isNotBlank() }.map { it.date }
        val allDates = (noteDates + entryNoteDates).distinct().sortedDescending()
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) {
            allDates
        } else {
            allDates.filter { dateIso ->
                val dn = dayNotes.firstOrNull { it.date == dateIso }
                val dayMatch = dn?.note?.lowercase()?.contains(q) == true ||
                    dn?.mood?.lowercase()?.contains(q) == true ||
                    dateIso.contains(q)
                val habitNoteMatch = entries.any { e ->
                    e.date == dateIso && e.note.isNotBlank() &&
                        (e.note.lowercase().contains(q) || habitById[e.habitId]?.name?.lowercase()?.contains(q) == true)
                }
                dayMatch || habitNoteMatch
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search daily or habit notes...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("journal_search_input")
                )
                Button(
                    onClick = { onOpenDayDetail(selectedDate) },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .height(54.dp)
                        .testTag("journal_write_today_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Note")
                }
            }
        }

        if (journalDates.isEmpty()) {
            item {
                MinimalCard(padding = 28.dp) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.EditNote, contentDescription = null)
                        }
                        Text(
                            text = if (searchQuery.isBlank()) "No daily notes yet" else "No matching notes",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Tap Note to record reflections, energy, or habit-specific context for any day.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        items(journalDates, key = { it }) { dateIso ->
            val dateKey = DateKey.parse(dateIso) ?: return@items
            val dayNote = dayNotes.firstOrNull { it.date == dateIso }
            val habitNotes = entries.filter { it.date == dateIso && it.note.isNotBlank() }
            val (done, sched) = HabitAnalytics.overallCompletionRatioOn(activeHabits, dateKey, entryMap)

            Surface(
                onClick = { onOpenDayDetail(dateKey) },
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("journal_card_$dateIso")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = dateKey.fullLabel(),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!dayNote?.mood.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = dayNote.mood,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            if (sched > 0) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = "$done/$sched",
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (!dayNote?.note.isNullOrBlank()) {
                        Text(
                            text = dayNote.note,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (habitNotes.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            habitNotes.forEach { entry ->
                                val habit = habitById[entry.habitId]
                                val accent = habit?.let { Color(it.colorHex) } ?: MaterialTheme.colorScheme.onSurfaceVariant
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (habit != null) {
                                        Icon(
                                            imageVector = HabitIconCatalog.resolve(habit.iconName),
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    Text(
                                        text = "${habit?.name ?: "Habit"}: ${entry.note}",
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
            }
        }
    }
}
