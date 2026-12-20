package com.example.domain

import com.example.data.model.Question
import com.example.data.model.StudyDay
import java.util.Calendar
import java.util.Locale

internal data class StudyTotals(val answered: Long, val correct: Long) {
    val accuracy: String get() = if (answered == 0L) "—" else "${correct * 100 / answered}%"
}

/** New day summaries include independent review attempts. Older backups may only have questions. */
internal fun studyTotals(days: List<StudyDay>, questions: List<Question>): StudyTotals {
    val daily = StudyTotals(days.sumOf { it.answeredCount.toLong() }, days.sumOf { it.correctCount.toLong() })
    val recorded = StudyTotals(questions.sumOf { it.answeredCount.toLong() }, questions.sumOf { it.correctCount.toLong() })
    return if (daily.answered >= recorded.answered) daily else recorded
}

/** Local yyyy-MM-dd keys match the Room primary key. null means all banks, not a bank name. */
internal class StudyCalendar(
    val date: String,
    records: List<StudyDay>,
    private val bank: String? = null,
) {
    val year = date.substring(0, 4).toInt()
    val month = date.substring(5, 7).toInt()
    val day = date.substring(8).toInt()
    private val first = Calendar.getInstance(Locale.US).apply {
        clear()
        set(year, month - 1, 1, 12, 0)
    }
    val firstColumn = (first.get(Calendar.DAY_OF_WEEK) + 5) % 7
    val daysInMonth = first.getActualMaximum(Calendar.DAY_OF_MONTH)
    val weekCount = (firstColumn + daysInMonth + 6) / 7

    // The month follows the selected bank. The daily ledger still compares every bank.
    private val dailyByBank = records.filter { it.dateKey == date }.associate { it.bank to it.answeredCount }
    private val byDate = records.filter {
        it.dateKey.startsWith(date.take(8)) && (bank == null || it.bank == bank)
    }.groupBy { it.dateKey }
    val counts = byDate.mapValues { (_, rows) -> rows.sumOf { it.answeredCount } }
    val total = counts.values.sum()
    val activeDays = byDate.values.count { rows -> rows.any { it.answeredCount > 0 || it.examCount > 0 } }
    val exams = byDate.values.sumOf { rows -> rows.sumOf { it.examCount } }

    fun dayKey(number: Int) = date.take(8) + number.toString().padStart(2, '0')

    fun breakdown(banks: List<String>): List<Pair<String, Int>> =
        (banks + dailyByBank.keys).distinct().map { it to (dailyByBank[it] ?: 0) }

    fun moveMonth(delta: Int, today: String): String {
        val target = (first.clone() as Calendar).apply { add(Calendar.MONTH, delta) }
        return String.format(
            Locale.US, "%04d-%02d-%02d", target.get(Calendar.YEAR),
            target.get(Calendar.MONTH) + 1, day.coerceAtMost(target.getActualMaximum(Calendar.DAY_OF_MONTH)),
        ).coerceAtMost(today)
    }
}
