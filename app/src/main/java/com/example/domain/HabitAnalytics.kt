package com.example.domain

import com.example.model.Habit
import com.example.model.HabitEntry
import com.example.util.DateKey
import java.util.Calendar
import kotlin.math.roundToInt

data class TrendPoint(
    val date: DateKey,
    val ratio: Float, // 0f..1f
    val completedCount: Int,
    val scheduledCount: Int
)

data class WeekdayStat(
    val isoDay: Int,
    val shortLabel: String,
    val completionRate: Float, // 0f..1f
    val completedDays: Int,
    val scheduledDays: Int
)

data class HabitStatsSummary(
    val currentStreak: Int,
    val longestStreak: Int,
    val overallRate: Float,
    val rate7d: Float,
    val rate30d: Float,
    val rate90d: Float,
    val rate365d: Float,
    val consistencyScore: Int, // 0..100
    val trendDelta14d: Int, // percentage point delta vs previous 14 days
    val totalCompletions: Long,
    val totalCompletedDays: Int,
    val weekdayStats: List<WeekdayStat>,
    val bestWeekdayLabel: String,
    val weakestWeekdayLabel: String
)

object HabitAnalytics {

    fun entryId(habitId: String, dateIso: String): String = "${habitId}_$dateIso"

    fun buildEntryLookup(entries: List<HabitEntry>): Map<String, HabitEntry> =
        entries.associateBy { entryId(it.habitId, it.date) }

    fun habitStartDate(
        habit: Habit,
        entries: List<HabitEntry>,
        today: DateKey = DateKey.today()
    ): DateKey {
        val createdDate = habit.createdAt?.let { ts ->
            val cal = Calendar.getInstance().apply { timeInMillis = ts.toDate().time }
            DateKey.fromCalendar(cal)
        }
        val earliestEntryDate = entries
            .asSequence()
            .filter { it.habitId == habit.id && (it.completedCount > 0L || it.note.isNotBlank()) }
            .mapNotNull { DateKey.parse(it.date) }
            .minOrNull()
        val earliest = listOfNotNull(createdDate, earliestEntryDate).minOrNull() ?: today
        return if (earliest > today) today else earliest
    }

    fun isHabitCompletedOn(
        habit: Habit,
        dateIso: String,
        entryMap: Map<String, HabitEntry>
    ): Boolean {
        val count = entryMap[entryId(habit.id, dateIso)]?.completedCount ?: 0L
        return count >= habit.targetPerDay.coerceAtLeast(1L)
    }

    fun completionRatioOn(
        habit: Habit,
        dateIso: String,
        entryMap: Map<String, HabitEntry>
    ): Float {
        val count = entryMap[entryId(habit.id, dateIso)]?.completedCount ?: 0L
        val target = habit.targetPerDay.coerceAtLeast(1L).toFloat()
        return (count.toFloat() / target).coerceIn(0f, 1f)
    }

    fun overallCompletionRatioOn(
        habits: List<Habit>,
        date: DateKey,
        entryMap: Map<String, HabitEntry>,
        startDates: Map<String, DateKey>? = null
    ): Pair<Int, Int> {
        val scheduled = habits.filter { habit ->
            if (habit.archived || !habit.isScheduledOn(date.isoDayOfWeek)) return@filter false
            val start = startDates?.get(habit.id)
            if (start != null && date < start) {
                // Only count pre-start date if user explicitly logged an entry on that date
                entryMap.containsKey(entryId(habit.id, date.iso))
            } else {
                true
            }
        }
        if (scheduled.isEmpty()) return 0 to 0
        val completed = scheduled.count { isHabitCompletedOn(it, date.iso, entryMap) }
        return completed to scheduled.size
    }

    fun computeHabitStats(
        habit: Habit,
        entries: List<HabitEntry>,
        today: DateKey = DateKey.today()
    ): HabitStatsSummary {
        val habitEntries = entries.filter { it.habitId == habit.id }
        val entryByDate = habitEntries.associateBy { it.date }
        val target = habit.targetPerDay.coerceAtLeast(1L)
        val startDate = habitStartDate(habit, entries, today)

        fun isDone(d: DateKey): Boolean = (entryByDate[d.iso]?.completedCount ?: 0L) >= target

        // Current streak (scheduled-day aware)
        var currentStreak = 0
        var cursor = today
        if (habit.isScheduledOn(today.isoDayOfWeek) && !isDone(today)) {
            cursor = today.minusDays(1)
        }
        var lookback = 0
        while (lookback < 730) {
            if (cursor < startDate && !isDone(cursor)) break
            if (habit.isScheduledOn(cursor.isoDayOfWeek)) {
                if (isDone(cursor)) {
                    currentStreak++
                } else {
                    break
                }
            }
            cursor = cursor.minusDays(1)
            lookback++
        }

        // Longest streak from startDate up to today
        var longestStreak = 0
        var running = 0
        var scan = startDate
        val totalSpan = DateKey.daysBetween(startDate, today).coerceIn(0, 1825)
        for (i in 0..totalSpan) {
            if (habit.isScheduledOn(scan.isoDayOfWeek)) {
                if (isDone(scan)) {
                    running++
                    if (running > longestStreak) longestStreak = running
                } else {
                    running = 0
                }
            }
            scan = scan.plusDays(1)
        }

        fun rateOver(days: Int): Float {
            val windowStart = today.minusDays(days - 1)
            val effectiveStart = if (startDate > windowStart) startDate else windowStart
            val span = DateKey.daysBetween(effectiveStart, today).coerceAtLeast(0)
            var scheduledCount = 0
            var doneCount = 0
            for (i in 0..span) {
                val d = effectiveStart.plusDays(i)
                if (habit.isScheduledOn(d.isoDayOfWeek)) {
                    scheduledCount++
                    if (isDone(d)) doneCount++
                }
            }
            return if (scheduledCount == 0) 0f else doneCount.toFloat() / scheduledCount.toFloat()
        }

        val overall = rateOver(totalSpan + 1)
        val r7 = rateOver(7)
        val r30 = rateOver(30)
        val r90 = rateOver(90)
        val r365 = rateOver(365)

        fun rangeRate(fromOffset: Int, toOffset: Int): Float {
            var sched = 0
            var done = 0
            for (i in fromOffset until toOffset) {
                val d = today.minusDays(i)
                if (d < startDate && !isDone(d)) continue
                if (habit.isScheduledOn(d.isoDayOfWeek)) {
                    sched++
                    if (isDone(d)) done++
                }
            }
            return if (sched == 0) 0f else done.toFloat() / sched.toFloat()
        }
        val recent14 = rangeRate(0, 14)
        val prev14 = rangeRate(14, 28)
        val trendDelta = ((recent14 - prev14) * 100f).roundToInt()

        val window90Start = today.minusDays(89)
        val effective90Start = if (startDate > window90Start) startDate else window90Start
        val span90 = DateKey.daysBetween(effective90Start, today).coerceAtLeast(0)
        val weekdayCounts = Array(8) { intArrayOf(0, 0) } // [done, sched]
        for (i in 0..span90) {
            val d = effective90Start.plusDays(i)
            val dow = d.isoDayOfWeek
            if (habit.isScheduledOn(dow)) {
                weekdayCounts[dow][1]++
                if (isDone(d)) weekdayCounts[dow][0]++
            }
        }
        val weekdayStats = (1..7).map { isoDow ->
            val done = weekdayCounts[isoDow][0]
            val sched = weekdayCounts[isoDow][1]
            WeekdayStat(
                isoDay = isoDow,
                shortLabel = DateKey.DOW_SHORT[isoDow - 1],
                completionRate = if (sched == 0) 0f else done.toFloat() / sched.toFloat(),
                completedDays = done,
                scheduledDays = sched
            )
        }
        val scheduledWeekdays = weekdayStats.filter { it.scheduledDays > 0 }
        val bestDay = scheduledWeekdays.maxByOrNull { it.completionRate }
        val weakDay = scheduledWeekdays.minByOrNull { it.completionRate }

        val consistencyScore = (overall * 100f).roundToInt().coerceIn(0, 100)
        val totalCompletions = habitEntries.sumOf { it.completedCount }
        val totalCompletedDays = habitEntries.count { it.completedCount >= target }

        return HabitStatsSummary(
            currentStreak = currentStreak,
            longestStreak = longestStreak,
            overallRate = overall,
            rate7d = r7,
            rate30d = r30,
            rate90d = r90,
            rate365d = r365,
            consistencyScore = consistencyScore,
            trendDelta14d = trendDelta,
            totalCompletions = totalCompletions,
            totalCompletedDays = totalCompletedDays,
            weekdayStats = weekdayStats,
            bestWeekdayLabel = bestDay?.let { "${it.shortLabel} (${(it.completionRate * 100).roundToInt()}%)" } ?: "—",
            weakestWeekdayLabel = weakDay?.let { "${it.shortLabel} (${(it.completionRate * 100).roundToInt()}%)" } ?: "—"
        )
    }

    fun computeAggregateStats(
        habits: List<Habit>,
        entries: List<HabitEntry>,
        today: DateKey = DateKey.today()
    ): HabitStatsSummary {
        val activeHabits = habits.filter { !it.archived }
        if (activeHabits.isEmpty()) {
            return HabitStatsSummary(
                currentStreak = 0,
                longestStreak = 0,
                overallRate = 0f,
                rate7d = 0f,
                rate30d = 0f,
                rate90d = 0f,
                rate365d = 0f,
                consistencyScore = 0,
                trendDelta14d = 0,
                totalCompletions = 0L,
                totalCompletedDays = 0,
                weekdayStats = (1..7).map {
                    WeekdayStat(it, DateKey.DOW_SHORT[it - 1], 0f, 0, 0)
                },
                bestWeekdayLabel = "—",
                weakestWeekdayLabel = "—"
            )
        }
        val entryMap = buildEntryLookup(entries)
        val startDates = activeHabits.associate { it.id to habitStartDate(it, entries, today) }
        val globalStart = startDates.values.minOrNull() ?: today

        fun dayRatio(d: DateKey): Pair<Int, Int> =
            overallCompletionRatioOn(activeHabits, d, entryMap, startDates)

        fun rateOver(days: Int, offset: Int = 0): Float {
            val windowEnd = today.minusDays(offset)
            val windowStart = today.minusDays(offset + days - 1)
            val effectiveStart = if (globalStart > windowStart) globalStart else windowStart
            if (effectiveStart > windowEnd) return 0f
            val span = DateKey.daysBetween(effectiveStart, windowEnd).coerceAtLeast(0)
            var totalSched = 0
            var totalDone = 0
            for (i in 0..span) {
                val (done, sched) = dayRatio(effectiveStart.plusDays(i))
                totalDone += done
                totalSched += sched
            }
            return if (totalSched == 0) 0f else totalDone.toFloat() / totalSched.toFloat()
        }

        // Aggregate streak
        var currentStreak = 0
        var cursor = today
        val (todayDone, todaySched) = dayRatio(today)
        if (todaySched > 0 && todayDone == 0) {
            cursor = today.minusDays(1)
        }
        for (i in 0 until 730) {
            if (cursor < globalStart) break
            val (done, sched) = dayRatio(cursor)
            if (sched > 0) {
                if (done > 0) currentStreak++ else break
            }
            cursor = cursor.minusDays(1)
        }

        var longestStreak = 0
        var running = 0
        val totalSpan = DateKey.daysBetween(globalStart, today).coerceIn(0, 1825)
        for (i in 0..totalSpan) {
            val (done, sched) = dayRatio(globalStart.plusDays(i))
            if (sched > 0) {
                if (done > 0) {
                    running++
                    if (running > longestStreak) longestStreak = running
                } else {
                    running = 0
                }
            }
        }

        val overall = rateOver(totalSpan + 1)
        val r7 = rateOver(7)
        val r30 = rateOver(30)
        val r90 = rateOver(90)
        val r365 = rateOver(365)
        val recent14 = rateOver(14, 0)
        val prev14 = rateOver(14, 14)
        val delta = ((recent14 - prev14) * 100f).roundToInt()

        val window90Start = today.minusDays(89)
        val effective90Start = if (globalStart > window90Start) globalStart else window90Start
        val span90 = DateKey.daysBetween(effective90Start, today).coerceAtLeast(0)
        val weekdayCounts = Array(8) { intArrayOf(0, 0) }
        for (i in 0..span90) {
            val d = effective90Start.plusDays(i)
            val (dDone, dSched) = dayRatio(d)
            val dow = d.isoDayOfWeek
            weekdayCounts[dow][0] += dDone
            weekdayCounts[dow][1] += dSched
        }

        val weekdayStats = (1..7).map { isoDow ->
            val done = weekdayCounts[isoDow][0]
            val sched = weekdayCounts[isoDow][1]
            WeekdayStat(
                isoDay = isoDow,
                shortLabel = DateKey.DOW_SHORT[isoDow - 1],
                completionRate = if (sched == 0) 0f else done.toFloat() / sched.toFloat(),
                completedDays = done,
                scheduledDays = sched
            )
        }
        val validWeekdays = weekdayStats.filter { it.scheduledDays > 0 }
        val bestDay = validWeekdays.maxByOrNull { it.completionRate }
        val weakDay = validWeekdays.minByOrNull { it.completionRate }

        val score = (overall * 100f).roundToInt().coerceIn(0, 100)
        val totalCompletions = entries.sumOf { it.completedCount }
        val activeDays = entries.filter { it.completedCount > 0 }.map { it.date }.distinct().size

        return HabitStatsSummary(
            currentStreak = currentStreak,
            longestStreak = longestStreak,
            overallRate = overall,
            rate7d = r7,
            rate30d = r30,
            rate90d = r90,
            rate365d = r365,
            consistencyScore = score,
            trendDelta14d = delta,
            totalCompletions = totalCompletions,
            totalCompletedDays = activeDays,
            weekdayStats = weekdayStats,
            bestWeekdayLabel = bestDay?.let { "${it.shortLabel} (${(it.completionRate * 100).roundToInt()}%)" } ?: "—",
            weakestWeekdayLabel = weakDay?.let { "${it.shortLabel} (${(it.completionRate * 100).roundToInt()}%)" } ?: "—"
        )
    }

    fun buildTrendSeries(
        habits: List<Habit>,
        entries: List<HabitEntry>,
        selectedHabitId: String?,
        days: Int,
        today: DateKey = DateKey.today()
    ): List<TrendPoint> {
        val entryMap = buildEntryLookup(entries)
        val targetHabit = selectedHabitId?.let { id -> habits.firstOrNull { it.id == id } }
        val activeHabits = habits.filter { !it.archived }
        if (targetHabit == null && activeHabits.isEmpty()) return emptyList()

        val startDates = activeHabits.associate { it.id to habitStartDate(it, entries, today) }
        val effectiveGlobalStart = if (targetHabit != null) {
            habitStartDate(targetHabit, entries, today)
        } else {
            startDates.values.minOrNull() ?: today
        }
        val windowStart = today.minusDays(days - 1)
        val seriesStart = if (effectiveGlobalStart > windowStart) effectiveGlobalStart else windowStart
        val span = DateKey.daysBetween(seriesStart, today).coerceAtLeast(0)

        return (0..span).map { i ->
            val date = seriesStart.plusDays(i)
            if (targetHabit != null) {
                val scheduled = if (targetHabit.isScheduledOn(date.isoDayOfWeek)) 1 else 0
                val ratio = if (scheduled == 0) 0f else completionRatioOn(targetHabit, date.iso, entryMap)
                val done = if (isHabitCompletedOn(targetHabit, date.iso, entryMap)) 1 else 0
                TrendPoint(date, ratio, done, scheduled)
            } else {
                val (done, sched) = overallCompletionRatioOn(activeHabits, date, entryMap, startDates)
                val ratio = if (sched == 0) 0f else done.toFloat() / sched.toFloat()
                TrendPoint(date, ratio, done, sched)
            }
        }
    }
}
