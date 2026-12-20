package com.example

import com.example.data.model.Question
import com.example.domain.ReviewQuestions
import com.example.domain.ReviewScope
import org.junit.Assert.assertEquals
import org.junit.Test

class ReviewQuestionsTest {
    private fun question(id: Int) = Question(
        id = id, text = "题目$id", optionsRaw = "甲///乙///丙///丁", correctAnswer = "乙",
    )

    @Test
    fun orderIsOriginalSequenceRegardlessOfErrorRecency() {
        val source = listOf(question(21), question(3), question(12))
        val ordered = ReviewQuestions.ordered(source)
        assertEquals(listOf(3, 12, 21), ordered.map { it.id })
        assertEquals(listOf(21, 3, 12), source.map { it.id })
    }

    @Test
    fun scopesKeepMasteredQuestionsAndFavoritesIndependent() {
        val source = listOf(
            question(8).copy(isError = true, isFavorite = true),
            question(3).copy(isError = true, isMastered = true),
            question(2).copy(isFavorite = true),
            question(9),
        )
        fun ids(scope: ReviewScope) = ReviewQuestions.queue(source, scope).map { it.id }
        assertEquals(listOf(8), ids(ReviewScope.PENDING))
        assertEquals(listOf(3), ids(ReviewScope.MASTERED))
        assertEquals(listOf(3, 8), ids(ReviewScope.ALL_ERRORS))
        assertEquals(listOf(2, 8), ids(ReviewScope.FAVORITES))
    }

    @Test
    fun keywordAndErrorPriorityPreserveStableTieBreakAndOriginalBank() {
        val source = listOf(
            question(22).copy(text = "编程 PLC", errorCount = 2),
            question(2).copy(category = "plc", errorCount = 2),
            question(40).copy(category = "PLC 维护", errorCount = 4),
            question(5).copy(text = "焊接", errorCount = 10),
        ).map { it.copy(isError = true, isFavorite = true) }
        fun queue(scope: ReviewScope, frequent: Boolean) =
            ReviewQuestions.queue(source, scope, "  pLc  ", frequent).map { it.id }
        assertEquals(listOf(40, 2, 22), queue(ReviewScope.PENDING, true))
        assertEquals(listOf(2, 22, 40), queue(ReviewScope.PENDING, false))
        assertEquals(listOf(2, 22, 40), queue(ReviewScope.FAVORITES, true))
        assertEquals(listOf(22, 2, 40, 5), source.map { it.id })
    }

    @Test
    fun answerLabelSupportsSingleMultipleAndJudgment() {
        assertEquals("B. 乙", ReviewQuestions.answerLabel(question(1)))
        assertEquals("A. 甲\nC. 丙", ReviewQuestions.answerLabel(question(2).copy(type = "multiple", correctAnswer = "AC")))
        assertEquals("A. 正确", ReviewQuestions.answerLabel(question(3).copy(type = "true_false", optionsRaw = "正确///错误", correctAnswer = "正确")))
    }

    @Test
    fun invalidAnswersAreNotPresentedAsReliableSolutions() {
        assertEquals("答案待核对（原记录：V）", ReviewQuestions.answerLabel(question(195).copy(correctAnswer = "V")))
        assertEquals("答案待核对（原记录：AZ）", ReviewQuestions.answerLabel(question(1).copy(type = "multiple", correctAnswer = "AZ")))
    }

    @Test
    fun duplicateSourceOptionsShowBothLetters() {
        assertEquals("A / D. 甲", ReviewQuestions.answerLabel(question(2).copy(optionsRaw = "甲///乙///丙///甲", correctAnswer = "甲")))
    }
}
