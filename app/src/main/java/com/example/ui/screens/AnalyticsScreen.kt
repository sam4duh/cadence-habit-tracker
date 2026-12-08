package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.HabitIconCatalog
import com.example.domain.HabitAnalytics
import com.example.model.DayNote
import com.example.model.Habit
import com.example.model.HabitEntry
import com.example.ui.components.MinimalCard
import com.example.ui.components.MonthlyBoxGrid
import com.example.ui.components.TrendLineChart
import com.example.ui.components.WeekdayBarChart
import com.example.ui.components.YearlyHeatmapGrid
import com.example.ui.theme.AccentSage
import com.example.util.DateKey
import kotlin.math.roundToInt

@Composable
fun AnalyticsScreen(
    habits: List<Habit>,
    entries: List<HabitEntry>,
    dayNotes: List<DayNote>,
    selectedHabitId: String?,
    trendWindowDays: Int,
    selectedMonth: Pair<Int, Int>,
    selectedYear: Int,
    selectedDate: DateKey,
    simpleMode: Boolean,
    showTrendGraph: Boolean,
    showYearGrid: Boolean,
    onSelectHabit: (String?) -> Unit,
    onSelectTrendWindow: (Int) -> Unit,
    onShiftMonth: (Int) -> Unit,
    onShiftYear: (Int) -> Unit,
    onDayClick: (DateKey) -> Unit,
    onOpenHabitDetail: (Habit) -> Unit,
    modifier: Modifier = Modifier
) {
    var showMoreStats by remember { mutableStateOf(false) }

    val selectedHabit = remember(habits, selectedHabitId) {
        selectedHabitId?.let { id -> habits.firstOrNull { it.id == id } }
    }
    val accentColor = remember(selectedHabit) {
        selectedHabit?.let { Color(it.colorHex) } ?: AccentSage
    }

    val stats = remember(habits, entries, selectedHabit) {
        if (selectedHabit != null) {
            HabitAnalytics.computeHabitStats(selectedHabit, entries)
        } else {
            HabitAnalytics.computeAggregateStats(habits, entries)
        }
    }

    val trendPoints = remember(habits, entries, selectedHabitId, trendWindowDays) {
        HabitAnalytics.buildTrendSeries(habits, entries, selectedHabitId, trendWindowDays)
    }

    val activeHabits = remember(habits) { habits.filter { !it.archived } }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Show habit filter chips only when there are multiple habits
        if (activeHabits.size > 1) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedHabitId == null,
                        onClick = { onSelectHabit(null) },
                        label = { Text("All") },
                        modifier = Modifier.testTag("stats_filter_all")
                    )
                    activeHabits.forEach { habit ->
                        val hColor = Color(habit.colorHex)
                        FilterChip(
                            selected = selectedHabitId == habit.id,
                            onClick = { onSelectHabit(habit.id) },
                            leadingIcon = {
                                Icon(
                                    imageVector = HabitIconCatalog.resolve(habit.iconName),
                                    contentDescription = null,
                                    tint = hColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(habit.name, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                    }
                }
            }
        }

        // Clean 3-metric Summary Card
        item {
            MinimalCard(padding = 18.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SummaryStatColumn(
                            label = "Streak",
                            value = "${stats.currentStreak}d",
                            accent = accentColor,
                            modifier = Modifier.weight(1f)
                        )
                        SummaryStatColumn(
                            label = "Completion",
                            value = "${(stats.overallRate * 100).roundToInt()}%",
                            accent = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        SummaryStatColumn(
                            label = "Check-ins",
                            value = "${stats.totalCompletions}",
                            accent = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (!simpleMode) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

                        Surface(
                            onClick = { showMoreStats = !showMoreStats },
                            color = Color.Transparent,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (showMoreStats) "Hide details" else "More details",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Icon(
                                    imageVector = if (showMoreStats) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = if (showMoreStats) "Hide details" else "Show more details",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        AnimatedVisibility(visible = showMoreStats) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                DetailStatRow("Best streak", "${stats.longestStreak} days")
                                DetailStatRow("Last 7 days", "${(stats.rate7d * 100).roundToInt()}%")
                                DetailStatRow("Last 30 days", "${(stats.rate30d * 100).roundToInt()}%")
                                DetailStatRow("Last 90 days", "${(stats.rate90d * 100).roundToInt()}%")
                                DetailStatRow("Past year", "${(stats.rate365d * 100).roundToInt()}%")
                                DetailStatRow("Strongest day", stats.bestWeekdayLabel)
                                DetailStatRow("Needs focus", stats.weakestWeekdayLabel)
                            }
                        }
                    }
                }
            }
        }

        // Progress Graph (toggleable)
        if (showTrendGraph) {
            item {
                MinimalCard(padding = 18.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Progress",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (!simpleMode) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    listOf(14 to "2W", 30 to "1M", 90 to "3M", 365 to "1Y").forEach { (days, lbl) ->
                                        val active = trendWindowDays == days
                                        Surface(
                                            onClick = { onSelectTrendWindow(days) },
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (active) accentColor else MaterialTheme.colorScheme.surfaceVariant
                                        ) {
                                            Text(
                                                text = lbl,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        TrendLineChart(
                            points = trendPoints,
                            accentColor = accentColor
                        )
                    }
                }
            }
        }

        // Monthly Day Boxes
        item {
            MinimalCard(padding = 18.dp) {
                MonthlyBoxGrid(
                    year = selectedMonth.first,
                    month = selectedMonth.second,
                    habits = habits,
                    entries = entries,
                    dayNotes = dayNotes,
                    selectedHabit = selectedHabit,
                    selectedDate = selectedDate,
                    accentColor = accentColor,
                    onShiftMonth = onShiftMonth,
                    onDayClick = onDayClick
                )
            }
        }

        // Yearly Heatmap Boxes (toggleable)
        if (showYearGrid) {
            item {
                MinimalCard(padding = 18.dp) {
                    YearlyHeatmapGrid(
                        year = selectedYear,
                        habits = habits,
                        entries = entries,
                        dayNotes = dayNotes,
                        selectedHabit = selectedHabit,
                        selectedDate = selectedDate,
                        accentColor = accentColor,
                        onShiftYear = onShiftYear,
                        onDayClick = onDayClick
                    )
                }
            }
        }

        // Detailed Charts (only in Detailed Mode)
        if (!simpleMode) {
            item {
                MinimalCard(padding = 18.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(
                            text = "By Day of Week",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        WeekdayBarChart(
                            weekdayStats = stats.weekdayStats,
                            accentColor = accentColor
                        )
                    }
                }
            }

            if (activeHabits.isNotEmpty()) {
                item {
                    MinimalCard(padding = 18.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "Habits",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            activeHabits.forEachIndexed { idx, habit ->
                                val hStats = remember(habit, entries) { HabitAnalytics.computeHabitStats(habit, entries) }
                                val hColor = Color(habit.colorHex)
                                Surface(
                                    onClick = { onOpenHabitDetail(habit) },
                                    color = Color.Transparent
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(hColor.copy(alpha = 0.14f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = HabitIconCatalog.resolve(habit.iconName),
                                                contentDescription = null,
                                                tint = hColor,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = habit.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (hStats.totalCompletions == 0L) {
                                                    "No check-ins yet"
                                                } else {
                                                    "${hStats.currentStreak} day streak · ${hStats.totalCompletions} total"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(hColor)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "${(hStats.overallRate * 100).roundToInt()}%",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                                if (idx < activeHabits.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryStatColumn(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = accent,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DetailStatRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
