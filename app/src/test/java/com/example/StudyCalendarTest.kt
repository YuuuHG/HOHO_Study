package com.example

import com.example.data.model.StudyDay
import com.example.data.model.Question
import com.example.domain.StudyCalendar
import com.example.domain.studyTotals
import org.junit.Assert.assertEquals
import org.junit.Test

class StudyCalendarTest {
    private val today = "2026-12-19"
    private val banks = listOf("示例题库", "阅读练习", "空题库")
    private val records = listOf(
        StudyDay(today, banks[0], 18, 14),
        StudyDay(today, banks[1], 31, 23, 1),
        StudyDay("2026-12-05", banks[1], 8, 6),
        StudyDay("2026-12-01", banks[0], examCount = 1),
        StudyDay("2026-11-30", banks[0], 16),
    )

    @Test fun reviewCountsTowardsAccuracyWithoutInventingDatesForLegacyAttempts() {
        val legacy = Question(text = "旧练习", optionsRaw = "甲///乙", correctAnswer = "甲", answeredCount = 1)
        val questions = listOf(legacy)
        assertEquals("—", studyTotals(emptyList(), emptyList()).accuracy)
        assertEquals("0%", studyTotals(emptyList(), questions).accuracy)
        val withReview = studyTotals(listOf(StudyDay(today, legacy.bank, 2, 1)), questions)
        assertEquals(2L, withReview.answered)
        assertEquals("50%", withReview.accuracy)
    }

    @Test fun groupsSameDayAcrossBanksAndDisplaysEmptyBanks() {
        val calendar = StudyCalendar(today, records)
        assertEquals(49, calendar.counts[today])
        assertEquals(57, calendar.total)
        assertEquals(3, calendar.activeDays)
        assertEquals(2, calendar.exams)
        assertEquals(listOf(banks[0] to 18, banks[1] to 31, banks[2] to 0), calendar.breakdown(banks))
    }

    @Test fun filteringAndSelectingDaysRetainsScope() {
        val filtered = StudyCalendar("2026-12-05", records, banks[0])
        assertEquals(18, filtered.total)
        assertEquals(listOf(banks[0] to 0, banks[1] to 8, banks[2] to 0), filtered.breakdown(banks))
        assertEquals(1, filtered.exams)
        assertEquals(0, StudyCalendar(today, records, banks[2]).total)
        assertEquals(16, StudyCalendar("2026-11-30", records).total)
        assertEquals("全部题库" to 5, StudyCalendar(
            today, records + StudyDay(today, "全部题库", 5), "全部题库",
        ).breakdown(banks).last())
    }

    @Test fun movesAcrossYearAndLeapMonthWithoutCreatingFutureDays() {
        val march = StudyCalendar("2024-03-31", emptyList())
        assertEquals("2024-02-29", march.moveMonth(-1, today))
        assertEquals("2023-12-31", march.moveMonth(-3, today))
        assertEquals(today, StudyCalendar("2026-11-30", records).moveMonth(1, today))
        assertEquals("2024-03-03", march.dayKey(3))
        assertEquals(4, march.firstColumn)
        assertEquals(4, StudyCalendar("2021-02-01", emptyList()).weekCount)
        assertEquals(6, StudyCalendar("2026-03-01", emptyList()).weekCount)
    }
}
