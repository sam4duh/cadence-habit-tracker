package com.example

import com.example.domain.HabitAnalytics
import com.example.model.Habit
import com.example.model.HabitEntry
import com.example.util.DateKey
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Test

class HabitAnalyticsTest {

    @Test
    fun habitStartedTodayAndCompletedTodayIs100Percent() {
        val today = DateKey(2026, 12, 8)
        val todayTs = Timestamp(today.toCalendar().time)
        val habit = Habit(
            id = "h1",
            name = "Read",
            targetPerDay = 1L,
            frequencyDays = listOf(1L, 2L, 3L, 4L, 5L, 6L, 7L),
            createdAt = todayTs
        )
        val entry = HabitEntry(
            id = "h1_${today.iso}",
            habitId = "h1",
            date = today.iso,
            completedCount = 1L
        )

        val single = HabitAnalytics.computeHabitStats(habit, listOf(entry), today)
        assertEquals(1, single.currentStreak)
        assertEquals(1f, single.overallRate, 0.001f)
        assertEquals(1f, single.rate30d, 0.001f)
        assertEquals(100, single.consistencyScore)

        val aggregate = HabitAnalytics.computeAggregateStats(listOf(habit), listOf(entry), today)
        assertEquals(1, aggregate.currentStreak)
        assertEquals(1f, aggregate.overallRate, 0.001f)
        assertEquals(1f, aggregate.rate30d, 0.001f)

        val trend = HabitAnalytics.buildTrendSeries(listOf(habit), listOf(entry), null, 30, today)
        assertEquals(1, trend.size)
        assertEquals(1f, trend.first().ratio, 0.001f)
    }

    @Test
    fun habitStartedThreeDaysAgoCountsFromStartDate() {
        val today = DateKey(2026, 12, 8)
        val start = today.minusDays(2) // 3 days inclusive: Dec 6, 7, 8
        val startTs = Timestamp(start.toCalendar().time)
        val habit = Habit(
            id = "h2",
            name = "Walk",
            targetPerDay = 1L,
            frequencyDays = listOf(1L, 2L, 3L, 4L, 5L, 6L, 7L),
            createdAt = startTs
        )
        val entries = listOf(
            HabitEntry(id = "h2_${start.iso}", habitId = "h2", date = start.iso, completedCount = 1L),
            HabitEntry(id = "h2_${today.iso}", habitId = "h2", date = today.iso, completedCount = 1L)
        )

        val stats = HabitAnalytics.computeHabitStats(habit, entries, today)
        assertEquals(2f / 3f, stats.overallRate, 0.01f)
        assertEquals(1, stats.currentStreak)
    }
}
