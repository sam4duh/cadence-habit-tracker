package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.HabitAnalytics
import com.example.domain.TrendPoint
import com.example.domain.WeekdayStat
import com.example.model.DayNote
import com.example.model.Habit
import com.example.model.HabitEntry
import com.example.util.DateKey
import kotlin.math.roundToInt

@Composable
fun TrendLineChart(
    points: List<TrendPoint>,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val gridColor = MaterialTheme.colorScheme.outline
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val hasAnyActivity = remember(points) { points.any { it.ratio > 0f } }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val activePoint = points.lastOrNull()
        if (activePoint != null && hasAnyActivity) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = activePoint.date.shortLabel(),
                    style = MaterialTheme.typography.labelMedium,
                    color = labelColor
                )
                Text(
                    text = "${(activePoint.ratio * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = accentColor,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        if (points.isEmpty() || !hasAnyActivity) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Check off a habit to start seeing your progress.",
                    style = MaterialTheme.typography.bodySmall,
                    color = labelColor,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
            ) {
                val padLeft = 8.dp.toPx()
                val padRight = 8.dp.toPx()
                val padTop = 10.dp.toPx()
                val padBottom = 12.dp.toPx()
                val chartW = (size.width - padLeft - padRight).coerceAtLeast(1f)
                val chartH = (size.height - padTop - padBottom).coerceAtLeast(1f)

                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                listOf(0f, 0.5f, 1f).forEach { level ->
                    val y = padTop + chartH * (1f - level)
                    drawLine(
                        color = gridColor.copy(alpha = 0.7f),
                        start = Offset(padLeft, y),
                        end = Offset(padLeft + chartW, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = if (level == 0f) null else dashEffect
                    )
                }

                val smoothed = points.mapIndexed { idx, _ ->
                    val window = if (points.size > 21) 3 else 1
                    val start = (idx - window + 1).coerceAtLeast(0)
                    val slice = points.subList(start, idx + 1)
                    slice.map { it.ratio }.average().toFloat()
                }

                val stepX = if (smoothed.size > 1) chartW / (smoothed.size - 1) else 0f
                val coords = smoothed.mapIndexed { idx, value ->
                    val x = if (smoothed.size == 1) padLeft + chartW / 2f else padLeft + idx * stepX
                    val y = padTop + chartH * (1f - value.coerceIn(0f, 1f))
                    Offset(x, y)
                }

                if (coords.size == 1) {
                    val only = coords.first()
                    drawLine(
                        color = accentColor.copy(alpha = 0.25f),
                        start = Offset(only.x, padTop + chartH),
                        end = only,
                        strokeWidth = 10.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = accentColor,
                        radius = 6.dp.toPx(),
                        center = only
                    )
                } else if (coords.size >= 2) {
                    val linePath = Path().apply {
                        moveTo(coords.first().x, coords.first().y)
                        for (i in 1 until coords.size) {
                            val prev = coords[i - 1]
                            val curr = coords[i]
                            val midX = (prev.x + curr.x) / 2f
                            cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                        }
                    }

                    val fillPath = Path().apply {
                        addPath(linePath)
                        lineTo(coords.last().x, padTop + chartH)
                        lineTo(coords.first().x, padTop + chartH)
                        close()
                    }

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                accentColor.copy(alpha = 0.24f),
                                accentColor.copy(alpha = 0.01f)
                            ),
                            startY = padTop,
                            endY = padTop + chartH
                        )
                    )

                    drawPath(
                        path = linePath,
                        color = accentColor,
                        style = Stroke(
                            width = 2.5.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )

                    coords.lastOrNull()?.let { last ->
                        drawCircle(
                            color = accentColor,
                            radius = 4.dp.toPx(),
                            center = last
                        )
                    }
                }
            }

            if (points.size == 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = points.first().date.shortLabel(),
                        style = MaterialTheme.typography.labelSmall,
                        color = labelColor
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = points.first().date.shortLabel(),
                        style = MaterialTheme.typography.labelSmall,
                        color = labelColor
                    )
                    if (points.size >= 5) {
                        Text(
                            text = points[points.size / 2].date.shortLabel(),
                            style = MaterialTheme.typography.labelSmall,
                            color = labelColor
                        )
                    }
                    Text(
                        text = points.last().date.shortLabel(),
                        style = MaterialTheme.typography.labelSmall,
                        color = labelColor
                    )
                }
            }
        }
    }
}

@Composable
fun MonthlyBoxGrid(
    year: Int,
    month: Int,
    habits: List<Habit>,
    entries: List<HabitEntry>,
    dayNotes: List<DayNote>,
    selectedHabit: Habit?,
    selectedDate: DateKey,
    accentColor: Color,
    onShiftMonth: (Int) -> Unit,
    onDayClick: (DateKey) -> Unit,
    modifier: Modifier = Modifier
) {
    val today = remember { DateKey.today() }
    val entryMap = remember(entries) { HabitAnalytics.buildEntryLookup(entries) }
    val noteDates = remember(dayNotes) { dayNotes.filter { it.note.isNotBlank() }.map { it.date }.toSet() }
    val activeHabits = remember(habits) { habits.filter { !it.archived } }

    val firstDay = DateKey.firstDayOfMonth(year, month)
    val daysCount = DateKey.daysInMonth(year, month)
    val leadingBlanks = firstDay.isoDayOfWeek - 1 // Mon=0..Sun=6
    val totalCells = ((leadingBlanks + daysCount + 6) / 7) * 7

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = firstDay.monthYearLabel(),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { onShiftMonth(-1) },
                    modifier = Modifier.testTag("month_prev_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Previous month"
                    )
                }
                IconButton(
                    onClick = { onShiftMonth(1) },
                    modifier = Modifier.testTag("month_next_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Next month"
                    )
                }
            }
        }

        // Weekday header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            DateKey.DOW_SINGLE.forEach { d ->
                Text(
                    text = d,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        val weeks = totalCells / 7
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (week in 0 until weeks) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (col in 0..6) {
                        val cellIndex = week * 7 + col
                        val dayNum = cellIndex - leadingBlanks + 1
                        if (dayNum !in 1..daysCount) {
                            Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                        } else {
                            val d = DateKey(year, month, dayNum)
                            val ratio = if (selectedHabit != null) {
                                HabitAnalytics.completionRatioOn(selectedHabit, d.iso, entryMap)
                            } else {
                                val (done, sched) = HabitAnalytics.overallCompletionRatioOn(activeHabits, d, entryMap)
                                if (sched == 0) 0f else done.toFloat() / sched.toFloat()
                            }
                            val hasNote = noteDates.contains(d.iso) ||
                                (selectedHabit != null && !entryMap[HabitAnalytics.entryId(selectedHabit.id, d.iso)]?.note.isNullOrBlank())
                            val isSelected = d == selectedDate
                            val isToday = d == today

                            val boxColor = when {
                                ratio <= 0f -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                ratio < 0.35f -> accentColor.copy(alpha = 0.28f)
                                ratio < 0.70f -> accentColor.copy(alpha = 0.58f)
                                else -> accentColor
                            }
                            val textColor = if (ratio >= 0.70f) {
                                Color.White
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(boxColor)
                                    .then(
                                        when {
                                            isSelected -> Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, RoundedCornerShape(8.dp))
                                            isToday -> Modifier.border(1.5.dp, accentColor, RoundedCornerShape(8.dp))
                                            else -> Modifier
                                        }
                                    )
                                    .clickable { onDayClick(d) }
                                    .testTag("month_cell_${d.iso}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$dayNum",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = textColor
                                )
                                if (hasNote) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .padding(bottom = 3.dp)
                                            .size(4.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (ratio >= 0.70f) Color.White else MaterialTheme.colorScheme.onSurface
                                            )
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

@Composable
fun YearlyHeatmapGrid(
    year: Int,
    habits: List<Habit>,
    entries: List<HabitEntry>,
    dayNotes: List<DayNote>,
    selectedHabit: Habit?,
    selectedDate: DateKey,
    accentColor: Color,
    onShiftYear: (Int) -> Unit,
    onDayClick: (DateKey) -> Unit,
    modifier: Modifier = Modifier
) {
    val entryMap = remember(entries) { HabitAnalytics.buildEntryLookup(entries) }
    val activeHabits = remember(habits) { habits.filter { !it.archived } }
    val noteDates = remember(dayNotes) { dayNotes.filter { it.note.isNotBlank() }.map { it.date }.toSet() }

    val jan1 = remember(year) { DateKey(year, 1, 1) }
    val startOffset = jan1.isoDayOfWeek - 1 // 0..6
    val totalDays = DateKey.daysInYear(year)
    val totalWeeks = ((startOffset + totalDays + 6) / 7).coerceAtLeast(52)

    val scrollState = rememberScrollState()
    LaunchedEffect(year) {
        val today = DateKey.today()
        if (today.year == year) {
            val dayOfYear = DateKey.daysBetween(jan1, today).coerceAtLeast(0)
            val weekIdx = (startOffset + dayOfYear) / 7
            scrollState.scrollTo((weekIdx * 36).coerceAtLeast(0))
        }
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$year Overview",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { onShiftYear(-1) },
                    modifier = Modifier.testTag("year_prev_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous year")
                }
                IconButton(
                    onClick = { onShiftYear(1) },
                    modifier = Modifier.testTag("year_next_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next year")
                }
            }
        }

        val cellSize = 13.dp
        val cellGap = 3.dp

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Fixed weekday labels on left
            Column(
                modifier = Modifier.padding(top = 18.dp),
                verticalArrangement = Arrangement.spacedBy(cellGap)
            ) {
                listOf("M", "", "W", "", "F", "", "S").forEach { lbl ->
                    Box(
                        modifier = Modifier.height(cellSize),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = lbl,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Scrollable 53-week matrix
            Column(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Month markers row
                Row(horizontalArrangement = Arrangement.spacedBy(cellGap)) {
                    var lastMonthMarked = -1
                    for (week in 0 until totalWeeks) {
                        val firstDayInCol = jan1.plusDays((week * 7 - startOffset).coerceIn(0, totalDays - 1))
                        val showMonth = firstDayInCol.year == year && firstDayInCol.month != lastMonthMarked && firstDayInCol.day <= 7
                        if (showMonth) lastMonthMarked = firstDayInCol.month
                        Box(modifier = Modifier.width(cellSize)) {
                            if (showMonth) {
                                Text(
                                    text = DateKey.MONTH_SHORT[firstDayInCol.month - 1],
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                // 7 rows x totalWeeks columns
                Row(horizontalArrangement = Arrangement.spacedBy(cellGap)) {
                    for (week in 0 until totalWeeks) {
                        Column(verticalArrangement = Arrangement.spacedBy(cellGap)) {
                            for (row in 0..6) {
                                val dayIdx = week * 7 + row - startOffset
                                if (dayIdx !in 0 until totalDays) {
                                    Spacer(modifier = Modifier.size(cellSize))
                                } else {
                                    val d = jan1.plusDays(dayIdx)
                                    val ratio = if (selectedHabit != null) {
                                        HabitAnalytics.completionRatioOn(selectedHabit, d.iso, entryMap)
                                    } else {
                                        val (done, sched) = HabitAnalytics.overallCompletionRatioOn(activeHabits, d, entryMap)
                                        if (sched == 0) 0f else done.toFloat() / sched.toFloat()
                                    }
                                    val hasNote = noteDates.contains(d.iso)
                                    val isSelected = d == selectedDate
                                    val boxColor = when {
                                        ratio <= 0f -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                        ratio < 0.35f -> accentColor.copy(alpha = 0.30f)
                                        ratio < 0.70f -> accentColor.copy(alpha = 0.62f)
                                        else -> accentColor
                                    }

                                    Box(
                                        modifier = Modifier
                                            .size(cellSize)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(boxColor)
                                            .then(
                                                if (isSelected) {
                                                    Modifier.border(1.5.dp, MaterialTheme.colorScheme.onSurface, RoundedCornerShape(3.dp))
                                                } else if (hasNote) {
                                                    Modifier.border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f), RoundedCornerShape(3.dp))
                                                } else {
                                                    Modifier
                                                }
                                            )
                                            .clickable { onDayClick(d) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Legend
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Less",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(6.dp))
            listOf(
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                accentColor.copy(alpha = 0.30f),
                accentColor.copy(alpha = 0.62f),
                accentColor
            ).forEach { color ->
                Box(
                    modifier = Modifier
                        .padding(horizontal = 2.dp)
                        .size(11.dp)
                        .clip(RoundedCornerShape(2.5.dp))
                        .background(color)
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "More",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun WeekdayBarChart(
    weekdayStats: List<WeekdayStat>,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        weekdayStats.forEach { stat ->
            val pct = (stat.completionRate * 100).roundToInt()
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "$pct%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(84.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    val barHeightFraction = stat.completionRate.coerceIn(0.04f, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(84.dp * barHeightFraction)
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if (stat.completionRate > 0f) accentColor
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                    )
                }
                Text(
                    text = stat.shortLabel.take(2),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun MinimalCard(
    modifier: Modifier = Modifier,
    padding: Dp = 16.dp,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Box(modifier = Modifier.padding(padding)) {
            content()
        }
    }
}
