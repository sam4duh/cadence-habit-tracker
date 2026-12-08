package com.example.domain

import android.util.Base64
import com.example.model.DayNote
import com.example.model.Habit
import com.example.model.HabitEntry
import com.example.util.DateKey
import org.json.JSONArray
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.util.Locale
import kotlin.math.roundToInt

data class ImportedHabitBundle(
    val habits: List<Habit>,
    val entries: List<HabitEntry>,
    val dayNotes: List<DayNote>
)

object ExportImportManager {

    private const val TRANSFER_PREFIX = "CADENCE1:"

    fun exportToJson(
        habits: List<Habit>,
        entries: List<HabitEntry>,
        dayNotes: List<DayNote>,
        pretty: Boolean = true
    ): String {
        val root = JSONObject().apply {
            put("app", "Cadence")
            put("version", 1)
            put("exportedAt", DateKey.today().iso)
            put("habits", JSONArray().apply {
                habits.forEach { h ->
                    put(JSONObject().apply {
                        put("id", h.id)
                        put("name", h.name)
                        put("description", h.description)
                        put("iconName", h.iconName)
                        put("colorHex", String.format(Locale.US, "#%08X", h.colorHex))
                        put("targetPerDay", h.targetPerDay)
                        put("frequencyDays", JSONArray(h.frequencyDays))
                        put("archived", h.archived)
                        put("sortOrder", h.sortOrder)
                    })
                }
            })
            put("entries", JSONArray().apply {
                entries.forEach { e ->
                    put(JSONObject().apply {
                        put("habitId", e.habitId)
                        put("date", e.date)
                        put("completedCount", e.completedCount)
                        if (e.note.isNotBlank()) put("note", e.note)
                    })
                }
            })
            put("dayNotes", JSONArray().apply {
                dayNotes.forEach { n ->
                    put(JSONObject().apply {
                        put("date", n.date)
                        put("note", n.note)
                        if (n.mood.isNotBlank()) put("mood", n.mood)
                    })
                }
            })
        }
        return if (pretty) root.toString(2) else root.toString()
    }

    fun exportToTransferString(
        habits: List<Habit>,
        entries: List<HabitEntry>,
        dayNotes: List<DayNote>
    ): String {
        val compactJson = exportToJson(habits, entries, dayNotes, pretty = false)
        val encoded = Base64.encodeToString(
            compactJson.toByteArray(StandardCharsets.UTF_8),
            Base64.NO_WRAP
        )
        return "$TRANSFER_PREFIX$encoded"
    }

    fun parseImportPayload(rawInput: String): Result<ImportedHabitBundle> {
        return try {
            val trimmed = rawInput.trim()
            require(trimmed.isNotEmpty()) { "Input is empty." }

            val jsonText = if (trimmed.startsWith(TRANSFER_PREFIX)) {
                val b64 = trimmed.removePrefix(TRANSFER_PREFIX).trim()
                val decoded = Base64.decode(b64, Base64.DEFAULT)
                String(decoded, StandardCharsets.UTF_8)
            } else {
                trimmed
            }

            val root = JSONObject(jsonText)
            val habitsArr = root.optJSONArray("habits") ?: JSONArray()
            val entriesArr = root.optJSONArray("entries") ?: JSONArray()
            val notesArr = root.optJSONArray("dayNotes") ?: JSONArray()

            val habits = mutableListOf<Habit>()
            for (i in 0 until habitsArr.length()) {
                val obj = habitsArr.optJSONObject(i) ?: continue
                val name = obj.optString("name", "").trim()
                if (name.isEmpty()) continue
                val id = obj.optString("id", "").trim()
                    .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                    .take(100)
                val colorRaw = obj.opt("colorHex")
                val colorHex = parseColorLong(colorRaw)
                val freqArr = obj.optJSONArray("frequencyDays")
                val freqDays = if (freqArr != null && freqArr.length() > 0) {
                    (0 until freqArr.length())
                        .mapNotNull { idx -> freqArr.optLong(idx, -1L).takeIf { it in 1L..7L } }
                        .distinct()
                        .ifEmpty { listOf(1L, 2L, 3L, 4L, 5L, 6L, 7L) }
                } else {
                    listOf(1L, 2L, 3L, 4L, 5L, 6L, 7L)
                }
                habits.add(
                    Habit(
                        id = id,
                        name = name.take(80),
                        description = obj.optString("description", "").take(240),
                        iconName = obj.optString("iconName", "check_circle").ifBlank { "check_circle" }.take(64),
                        colorHex = colorHex,
                        targetPerDay = obj.optLong("targetPerDay", 1L).coerceIn(1L, 99L),
                        frequencyDays = freqDays,
                        archived = obj.optBoolean("archived", false),
                        sortOrder = obj.optLong("sortOrder", i.toLong()).coerceIn(0L, 10000L)
                    )
                )
            }

            val entries = mutableListOf<HabitEntry>()
            for (i in 0 until entriesArr.length()) {
                val obj = entriesArr.optJSONObject(i) ?: continue
                val habitId = obj.optString("habitId", "").trim()
                    .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                    .take(100)
                val date = obj.optString("date", "").trim()
                if (habitId.isEmpty() || DateKey.parse(date) == null) continue
                entries.add(
                    HabitEntry(
                        id = HabitAnalytics.entryId(habitId, date),
                        habitId = habitId,
                        date = date,
                        completedCount = obj.optLong("completedCount", 1L).coerceIn(0L, 999L),
                        note = obj.optString("note", "").take(1000)
                    )
                )
            }

            val dayNotes = mutableListOf<DayNote>()
            for (i in 0 until notesArr.length()) {
                val obj = notesArr.optJSONObject(i) ?: continue
                val date = obj.optString("date", "").trim()
                if (DateKey.parse(date) == null) continue
                dayNotes.add(
                    DayNote(
                        id = date,
                        date = date,
                        note = obj.optString("note", "").take(2000),
                        mood = obj.optString("mood", "").take(32)
                    )
                )
            }

            require(habits.isNotEmpty() || entries.isNotEmpty() || dayNotes.isNotEmpty()) {
                "No valid habits, entries, or day notes found in payload."
            }

            Result.success(ImportedHabitBundle(habits, entries, dayNotes))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseColorLong(raw: Any?): Long {
        return when (raw) {
            is Number -> raw.toLong()
            is String -> {
                val hex = raw.trim().removePrefix("#")
                val parsed = hex.toLongOrNull(16)
                when {
                    parsed == null -> 0xFF4D9E7A
                    hex.length <= 6 -> 0xFF000000L or parsed
                    else -> parsed
                }
            }
            else -> 0xFF4D9E7A
        }
    }

    fun exportYearSvg(
        year: Int,
        habits: List<Habit>,
        entries: List<HabitEntry>,
        selectedHabit: Habit? = null
    ): String {
        val entryMap = HabitAnalytics.buildEntryLookup(entries)
        val activeHabits = habits.filter { !it.archived }
        val accentHex = String.format(
            Locale.US,
            "#%06X",
            ((selectedHabit?.colorHex ?: 0xFF4D9E7A) and 0xFFFFFFL)
        )
        val title = escapeXml(selectedHabit?.name ?: "Cadence Overview")
        val stats = if (selectedHabit != null) {
            HabitAnalytics.computeHabitStats(selectedHabit, entries)
        } else {
            HabitAnalytics.computeAggregateStats(habits, entries)
        }

        val jan1 = DateKey(year, 1, 1)
        val startOffset = jan1.isoDayOfWeek - 1 // 0=Mon..6=Sun
        val totalDays = DateKey.daysInYear(year)
        val totalWeeks = ((startOffset + totalDays + 6) / 7).coerceAtLeast(52)

        val cellSize = 11
        val gap = 3
        val padX = 28
        val padTop = 64
        val width = padX * 2 + totalWeeks * (cellSize + gap)
        val height = padTop + 7 * (cellSize + gap) + 32

        val sb = StringBuilder()
        sb.append("""<svg xmlns="http://www.w3.org/2000/svg" width="$width" height="$height" viewBox="0 0 $width $height">""")
        sb.append("""<rect width="100%" height="100%" rx="12" fill="#FAF9F6" stroke="#E5E2DC" stroke-width="1"/>""")
        sb.append("""<text x="$padX" y="28" font-family="sans-serif" font-size="15" font-weight="600" fill="#16181A">$title · $year</text>""")
        sb.append(
            """<text x="$padX" y="46" font-family="monospace" font-size="10" fill="#5D6268">Streak ${stats.currentStreak}d · Best ${stats.longestStreak}d · 30d ${(stats.rate30d * 100).roundToInt()}% · Total ${stats.totalCompletions}</text>"""
        )

        for (dayIndex in 0 until totalDays) {
            val d = jan1.plusDays(dayIndex)
            val slot = startOffset + dayIndex
            val col = slot / 7
            val row = slot % 7
            val x = padX + col * (cellSize + gap)
            val y = padTop + row * (cellSize + gap)

            val ratio = if (selectedHabit != null) {
                HabitAnalytics.completionRatioOn(selectedHabit, d.iso, entryMap)
            } else {
                val (done, sched) = HabitAnalytics.overallCompletionRatioOn(activeHabits, d, entryMap)
                if (sched == 0) 0f else done.toFloat() / sched.toFloat()
            }

            val fill = if (ratio <= 0f) "#ECEAE4" else accentHex
            val opacity = when {
                ratio <= 0f -> "1.0"
                ratio < 0.35f -> "0.35"
                ratio < 0.70f -> "0.65"
                else -> "1.0"
            }
            sb.append("""<rect x="$x" y="$y" width="$cellSize" height="$cellSize" rx="2.5" fill="$fill" fill-opacity="$opacity"><title>${d.iso}</title></rect>""")
        }

        sb.append("</svg>")
        return sb.toString()
    }

    private fun escapeXml(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")
}
