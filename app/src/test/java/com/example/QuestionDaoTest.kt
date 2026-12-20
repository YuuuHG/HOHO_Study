package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.backup.BackupSettings
import com.example.data.model.MockExamResult
import com.example.data.model.Question
import com.example.data.model.StudyDay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class QuestionDaoTest {
    private lateinit var database: AppDatabase

    @Before
    fun createDatabase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun closeDatabase() = database.close()

    @Test
    fun fullBackupAndCalendarAreIndependentOfTheVisibleBankAndOpenScreens() = runTest {
        val dao = database.questionDao()
        val original = question(1, "A").copy(
            answeredCount = 1, isError = true, errorCount = 1,
            userSelectedAnswer = "乙", isLastAnswerCorrect = false,
        )
        val second = question(2, "B")
        val day = "2026-12-19"
        dao.insertQuestions(listOf(original, second))
        dao.recordPractice(original, day, false)
        dao.recordReview(original, day, true)
        dao.saveExam(
            questions = listOf(second.copy(answeredCount = 1, correctCount = 1)),
            result = MockExamResult(totalQuestions = 2, correctAnswers = 1, bank = "B", durationSeconds = 15),
            studyDay = StudyDay(day, "B", answeredCount = 1, correctCount = 1, examCount = 1),
        )
        val data = dao.readBackup(BackupSettings(customBanks = setOf("B", "空库")))
        assertEquals(2, data.questions.size)
        assertEquals(original.copy(isMastered = true), data.questions.first())
        assertEquals("B", data.examResults.single().bank)
        assertEquals(listOf(StudyDay(day, "A", 2, 1, 0), StudyDay(day, "B", 1, 1, 1)), data.studyDays)
        assertEquals(setOf("B", "空库"), data.settings.customBanks)
    }

    @Test
    fun renameMovesAllHistoryAndRejectsDestinationWithQuestionsOrOrphanedRecords() = runTest {
        val dao = database.questionDao()
        val original = question(1, "A").copy(isError = true, isFavorite = true, errorCount = 3)
        dao.insertQuestions(listOf(original, question(2, "B")))
        dao.insertMockExamResult(MockExamResult(totalQuestions = 2, correctAnswers = 1, durationSeconds = 5, bank = "A"))
        dao.recordStudy("2026-12-19", "A", 2, 1, 1)
        dao.recordStudy("2026-12-19", "历史", 3, 1, 0)
        assertEquals(false, dao.renameBank("A", "B"))
        assertEquals(false, dao.renameBank("A", "历史"))
        assertEquals(true, dao.renameBank("A", "古诗词"))
        assertEquals(false, dao.hasBankData("A"))
        assertEquals(original.copy(bank = "古诗词"), dao.getQuestionsByBank("古诗词").first().single())
        assertEquals("古诗词", dao.readBackupExams().single().bank)
        assertEquals(StudyDay("2026-12-19", "古诗词", 2, 1, 1), dao.getStudyDaysByBank("古诗词").first().single())
        assertEquals(3, dao.getStudyDaysByBank("历史").first().single().answeredCount)
    }

    @Test
    fun deleteBankRemovesAllRelatedDataInOneOperation() = runTest {
        val dao = database.questionDao()
        dao.insertQuestion(question(id = 1, bank = "A"))
        dao.insertQuestion(question(id = 2, bank = "B"))
        dao.insertMockExamResult(
            MockExamResult(totalQuestions = 1, correctAnswers = 1, durationSeconds = 10, bank = "A")
        )
        dao.recordStudy("2026-08-04", "A", answered = 1, correct = 1, exams = 1)

        dao.deleteBankWithData("A")

        assertEquals(emptyList<Question>(), dao.getQuestionsByBank("A").first())
        assertEquals(listOf(2), dao.getQuestionsByBank("B").first().map { it.id })
        assertEquals(0, dao.getMockExamResultsByBank("A").first().size)
        assertEquals(0, dao.getStudyDaysByBank("A").first().size)
    }

    @Test
    fun saveExamUpdatesQuestionsResultAndStudySummary() = runTest {
        val dao = database.questionDao()
        dao.insertQuestion(question(id = 1, bank = "A"))
        val updated = question(id = 1, bank = "A").copy(answeredCount = 1, correctCount = 1)

        dao.saveExam(
            questions = listOf(updated),
            result = MockExamResult(
                totalQuestions = 1,
                correctAnswers = 1,
                durationSeconds = 30,
                bank = "A",
            ),
            studyDay = StudyDay("2026-08-04", "A", answeredCount = 1, correctCount = 1, examCount = 1),
        )

        assertEquals(1, dao.getQuestionsByBank("A").first().single().answeredCount)
        assertEquals(1, dao.getMockExamResultsByBank("A").first().size)
        assertEquals(1, dao.getStudyDaysByBank("A").first().single().examCount)
    }

    @Test
    fun resetErrorProgressOnlyClearsErrorsInSelectedBank() = runTest {
        val dao = database.questionDao()
        dao.insertQuestion(
            question(id = 1, bank = "A").copy(
                answeredCount = 4,
                isError = true,
                isMastered = true,
                errorCount = 3,
                isFavorite = true,
            )
        )
        dao.insertQuestion(
            question(id = 2, bank = "B").copy(isError = true, errorCount = 2)
        )

        dao.resetErrorProgress("A")

        val resetQuestion = dao.getQuestionsByBank("A").first().single()
        assertEquals(false, resetQuestion.isError)
        assertEquals(false, resetQuestion.isMastered)
        assertEquals(0, resetQuestion.errorCount)
        assertEquals(4, resetQuestion.answeredCount)
        assertEquals(true, resetQuestion.isFavorite)
        assertEquals(true, dao.getQuestionsByBank("B").first().single().isError)
    }

    @Test
    fun reviewRetryPreservesErrorHistoryAndOrdinaryPracticeFields() = runTest {
        val dao = database.questionDao()
        val original = question(9, "A").copy(
            isError = true, errorCount = 8, answeredCount = 14, correctCount = 6,
            userSelectedAnswer = "否", isLastAnswerCorrect = false, timestamp = 123L,
            isFavorite = true,
        )
        dao.insertQuestion(original)
        assertEquals(1, dao.updateReviewMastery(9, "A", true))
        assertEquals(original.copy(isMastered = true), dao.getAllQuestions().first().single())
        assertEquals(1, dao.updateReviewMastery(9, "A", false))
        assertEquals(original, dao.getAllQuestions().first().single())
        assertEquals(0, dao.updateReviewMastery(9, "B", true))
        assertEquals(original, dao.getAllQuestions().first().single())
    }

    private fun question(id: Int, bank: String) = Question(
        id = id,
        text = "题目$id",
        optionsRaw = "是///否",
        correctAnswer = "是",
        bank = bank,
    )
}
