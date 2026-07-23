package com.example.data.repository

import android.content.Context
import com.example.data.dao.QuestionDao
import com.example.data.model.EncouragementMessageDefaults
import com.example.data.model.MockExamResult
import com.example.data.model.Question
import com.example.data.model.QuestionParser
import com.example.data.model.StudyDay
import kotlinx.coroutines.flow.Flow

class QuestionRepository(
    private val questionDao: QuestionDao,
    private val context: Context,
) {
    val allQuestions: Flow<List<Question>> = questionDao.getAllQuestions()
    val errorQuestions: Flow<List<Question>> = questionDao.getErrorQuestions()
    val favoriteQuestions: Flow<List<Question>> = questionDao.getFavoriteQuestions()
    val allCategories: Flow<List<String>> = questionDao.getAllCategories()
    val allBanks: Flow<List<String>> = questionDao.getAllBanks()
    val mockExamResults: Flow<List<MockExamResult>> = questionDao.getAllMockExamResults()
    val studyDays: Flow<List<StudyDay>> = questionDao.getAllStudyDays()

    suspend fun insertQuestion(question: Question) = questionDao.insertQuestion(question)
    suspend fun insertQuestions(questions: List<Question>) = questionDao.insertQuestions(questions)
    suspend fun updateQuestion(question: Question) = questionDao.updateQuestion(question)
    suspend fun deleteQuestion(question: Question) = questionDao.deleteQuestion(question)
    suspend fun deleteBank(bank: String) {
        questionDao.deleteBank(bank)
        questionDao.deleteMockExamResultsByBank(bank)
        questionDao.deleteStudyDaysByBank(bank)
    }

    suspend fun deleteBankQuestionsByType(bank: String, type: String) =
        questionDao.deleteBankQuestionsByType(bank, type)

    suspend fun insertMockExamResult(result: MockExamResult) =
        questionDao.insertMockExamResult(result)

    suspend fun replaceQuestions(questions: List<Question>) {
        questionDao.clearQuestions()
        questionDao.insertQuestions(questions)
    }

    suspend fun clearMockExamResults() = questionDao.clearMockExamResults()
    suspend fun clearMockExamResultsByBank(bank: String) {
        questionDao.deleteMockExamResultsByBank(bank)
        questionDao.resetStudyExamCount(bank)
    }
    suspend fun clearStudyDays() = questionDao.clearStudyDays()

    suspend fun recordStudy(
        dateKey: String,
        bank: String,
        answered: Int,
        correct: Int,
        exams: Int = 0,
    ) {
        questionDao.insertStudyDay(
            StudyDay(
                dateKey = dateKey,
                bank = bank,
            )
        )
        questionDao.incrementStudyDay(dateKey, bank, answered, correct, exams)
    }

    suspend fun resetPracticeProgress(bank: String) =
        questionDao.resetPracticeProgress(bank)

    suspend fun resetErrorProgress(bank: String) =
        questionDao.resetErrorProgress(bank)

    suspend fun resetFavorites(bank: String) =
        questionDao.resetFavorites(bank)

    suspend fun resetAllProgress(bank: String) =
        questionDao.resetAllProgress(bank)

    suspend fun prepopulateIfEmpty() {
        if (questionDao.getQuestionsCountByBank("机器人题库") != 0) return
        val raw = context.assets.open("robot_questions.json")
            .bufferedReader()
            .use { it.readText() }
        val questions = QuestionParser.parse(raw, "机器人题库")
        questionDao.insertQuestions(questions)
    }

    suspend fun prepopulateEncouragementsIfEmpty() {
        if (questionDao.getEncouragementCount() == 0) {
            questionDao.insertEncouragementMessages(EncouragementMessageDefaults.all)
        }
    }
}
