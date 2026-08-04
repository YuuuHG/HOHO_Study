package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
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

    private fun question(id: Int, bank: String) = Question(
        id = id,
        text = "题目$id",
        optionsRaw = "是///否",
        correctAnswer = "是",
        bank = bank,
    )
}
