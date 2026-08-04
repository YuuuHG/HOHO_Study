package com.example

import com.example.data.backup.BackupCodec
import com.example.data.backup.BackupPayload
import com.example.data.backup.BackupSettings
import com.example.data.model.MockExamResult
import com.example.data.model.Question
import com.example.data.model.StudyDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class BackupCodecTest {
    @Test
    fun roundTripPreservesDataAndEmptyBanks() {
        val payload = BackupPayload(
            questions = listOf(
                Question(id = 8, text = "题目", optionsRaw = "是///否", correctAnswer = "是", bank = "A")
            ),
            examResults = listOf(
                MockExamResult(id = 3, totalQuestions = 1, correctAnswers = 1, durationSeconds = 12, bank = "A")
            ),
            studyDays = listOf(StudyDay("2026-08-04", "A", 1, 1, 1)),
            settings = BackupSettings(customBanks = setOf("空题库", "A")),
        )

        val restored = BackupCodec.decode(BackupCodec.encode(payload))

        assertEquals(payload.questions, restored.questions)
        assertEquals(payload.examResults, restored.examResults)
        assertEquals(payload.studyDays, restored.studyDays)
        assertEquals(payload.settings.customBanks, restored.settings.customBanks)
    }

    @Test
    fun futureSchemaIsRejectedBeforeDatabaseReplacement() {
        val invalid = """{"schemaVersion":999,"questions":[]}"""
        assertThrows(IllegalArgumentException::class.java) { BackupCodec.decode(invalid) }
    }
}
