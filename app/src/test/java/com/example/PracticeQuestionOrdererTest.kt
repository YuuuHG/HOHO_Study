package com.example

import com.example.data.model.Question
import com.example.domain.PracticeOrder
import com.example.domain.PracticeQuestionOrderer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class PracticeQuestionOrdererTest {
    private val questions = (1..20).map { id ->
        Question(id = id, text = "题目$id", optionsRaw = "是///否", correctAnswer = "是")
    }

    @Test
    fun randomOrderIsStableForTheSameSeed() {
        val first = PracticeQuestionOrderer.order(questions, PracticeOrder.RANDOM, 1234L, "题库")
        val second = PracticeQuestionOrderer.order(questions, PracticeOrder.RANDOM, 1234L, "题库")

        assertEquals(first.map { it.id }, second.map { it.id })
        assertNotEquals(questions.map { it.id }, first.map { it.id })
    }

    @Test
    fun sequentialOrderPreservesDatabaseOrder() {
        val ordered = PracticeQuestionOrderer.order(questions, PracticeOrder.SEQUENTIAL, 7L, "题库")
        assertEquals(questions, ordered)
    }
}
