package com.example

import com.example.data.model.Question
import com.example.data.model.EncouragementMessageDefaults
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuestionTest {
    @Test
    fun multipleChoiceAnswerIgnoresSelectionOrder() {
        val question = Question(
            text = "测试多选题",
            optionsRaw = "选项一///选项二///选项三///选项四",
            correctAnswer = "BD",
            type = "multiple",
        )

        assertTrue(question.isAnswerCorrect(listOf("选项四", "选项二")))
        assertFalse(question.isAnswerCorrect(listOf("选项二")))
    }

    @Test
    fun singleChoiceAnswerRequiresExactOption() {
        val question = Question(
            text = "测试单选题",
            optionsRaw = "正确///错误",
            correctAnswer = "正确",
            type = "single",
        )

        assertTrue(question.isAnswerCorrect(listOf("正确")))
        assertFalse(question.isAnswerCorrect(listOf("错误")))
    }

    @Test
    fun encouragementLibraryContainsOneHundredUniqueMessages() {
        val messages = EncouragementMessageDefaults.all

        assertEquals(100, messages.size)
        assertEquals(100, messages.map { it.text }.distinct().size)
        assertEquals(100, messages.map { it.id }.distinct().size)
    }
}
