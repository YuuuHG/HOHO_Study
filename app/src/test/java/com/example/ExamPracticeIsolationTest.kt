package com.example

import android.app.Application
import android.content.Context
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.model.Question
import com.example.data.model.StudyDay
import com.example.domain.ExamPlan
import com.example.domain.ExamSection
import com.example.domain.ExamType
import com.example.domain.ReviewQuestions
import com.example.domain.ReviewScope
import com.example.ui.viewmodel.ExamState
import com.example.ui.viewmodel.QuizTab
import com.example.ui.viewmodel.QuizViewModel
import java.util.concurrent.Executors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class ExamPracticeIsolationTest {
    @Test
    fun examMistakePreservesPracticeAnswerAndOnlyCountsAttemptedQuestionsInItsBank() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = app.getSharedPreferences("hoho_preferences", Context.MODE_PRIVATE)
        // The production constructor reads the Room singleton. Only swap it inside this sandbox.
        val instance = AppDatabase::class.java.getDeclaredField("INSTANCE").apply { isAccessible = true }
        val previous = instance.get(null)
        val db = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java).build()
        // Use a real dispatcher: the VM grades on Default and Room uses its own executors.
        Executors.newSingleThreadExecutor().asCoroutineDispatcher().use { main ->
            Dispatchers.setMain(main)
            try {
                instance.set(null, db)
                prefs.edit().putString("selected_bank", "A")
                    .commit()
                runBlocking(main) {
                    val original = Question(
                        id = 1, bank = "A", text = "已掌握的错题", optionsRaw = "甲///乙",
                        correctAnswer = "乙", userSelectedAnswer = "乙", isLastAnswerCorrect = true,
                        isError = true, isMastered = true, errorCount = 1, answeredCount = 2,
                        correctCount = 1, isFavorite = true,
                    )
                    val skipped = Question(id = 2, bank = "A", text = "未答", optionsRaw = "甲///乙", correctAnswer = "甲")
                    val otherBank = original.copy(id = 3, bank = "B")
                    val dao = db.questionDao()
                    dao.insertQuestions(listOf(original, skipped, otherBank))
                    val vm = QuizViewModel(app)
                    try {
                        withTimeout(10_000) {
                            vm.currentBankQuestions.first { it.size == 2 }
                            vm.selectTab(QuizTab.EXAM)
                            val plan = ExamPlan("A", listOf(ExamSection(ExamType.SINGLE, 2, 125)), 10)
                            assertTrue(vm.startMockExam(plan))
                            vm.selectBank("B")
                            vm.selectTab(QuizTab.HOME)
                            assertEquals("A", vm.selectedBank.value)
                            assertEquals(QuizTab.EXAM, vm.currentTab.value)
                            val question = vm.examQuestions.value.single { it.id == original.id }
                            vm.selectExamAnswer(question, "甲")
                            vm.submitMockExam()
                            vm.submitMockExam()
                            vm.savingExam.first { !it }
                            assertFalse(vm.examSaveFailed.value)
                            assertEquals(ExamState.FINISHED, vm.examState.value)
                        }

                        val rows = dao.readBackupQuestions()
                        val updated = rows.single { it.id == original.id }
                        assertEquals(original.copy(
                            answeredCount = 3, errorCount = 2, isMastered = false, timestamp = updated.timestamp,
                        ), updated)
                        assertTrue(vm.shouldRestorePracticeAnswer(updated))
                        assertEquals(listOf(updated), ReviewQuestions.queue(rows, ReviewScope.PENDING))
                        assertEquals(skipped, rows.single { it.id == skipped.id })
                        assertEquals(otherBank, rows.single { it.id == otherBank.id })

                        val result = dao.readBackupExams().single()
                        assertEquals("A", result.bank)
                        assertEquals("0 / 2.5 分", result.getScore().label)
                        val snapshots = result.getQuestionSnapshots().associateBy { it.questionId }
                        assertEquals(listOf("甲"), snapshots.getValue(original.id).selectedAnswers)
                        assertTrue(snapshots.getValue(skipped.id).selectedAnswers.isEmpty())
                        val day = dao.readBackupDays().single()
                        assertEquals(StudyDay(day.dateKey, "A", answeredCount = 1, correctCount = 0, examCount = 1), day)

                        vm.quitMockExam()
                        vm.selectBank("B")
                        assertEquals(listOf(otherBank), withTimeout(10_000) {
                            vm.currentBankQuestions.first { it.firstOrNull()?.bank == "B" }
                        })
                    } finally {
                        vm.viewModelScope.coroutineContext.job.cancelAndJoin()
                    }
                }
            } finally {
                Dispatchers.resetMain()
                instance.set(null, previous)
                db.close()
                prefs.edit().clear().commit()
            }
        }
    }
}
