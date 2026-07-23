package com.example.data.dao

import androidx.room.*
import com.example.data.model.MockExamResult
import com.example.data.model.Question
import kotlinx.coroutines.flow.Flow

@Dao
interface QuestionDao {
    @Query("SELECT * FROM questions ORDER BY id ASC")
    fun getAllQuestions(): Flow<List<Question>>

    @Query("SELECT * FROM questions WHERE isError = 1 ORDER BY timestamp DESC")
    fun getErrorQuestions(): Flow<List<Question>>

    @Query("SELECT * FROM questions WHERE isFavorite = 1 ORDER BY timestamp DESC")
    fun getFavoriteQuestions(): Flow<List<Question>>

    @Query("SELECT DISTINCT category FROM questions WHERE category IS NOT NULL AND category != ''")
    fun getAllCategories(): Flow<List<String>>

    @Query("SELECT DISTINCT bank FROM questions WHERE bank IS NOT NULL AND bank != ''")
    fun getAllBanks(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestion(question: Question)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestions(questions: List<Question>)

    @Update
    suspend fun updateQuestion(question: Question)

    @Delete
    suspend fun deleteQuestion(question: Question)

    @Query("DELETE FROM questions")
    suspend fun clearQuestions()

    @Query("SELECT COUNT(*) FROM questions")
    suspend fun getQuestionsCount(): Int

    @Query("SELECT COUNT(*) FROM questions WHERE bank = :bank")
    suspend fun getQuestionsCountByBank(bank: String): Int

    @Query("UPDATE questions SET bank = '高压电工题库' WHERE bank = '电工题库'")
    suspend fun renameElectricianBank()

    // Mock Exam Results
    @Query("SELECT * FROM mock_exam_results ORDER BY date DESC")
    fun getAllMockExamResults(): Flow<List<MockExamResult>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMockExamResult(result: MockExamResult)

    @Query("DELETE FROM mock_exam_results")
    suspend fun clearMockExamResults()

    @Query("DELETE FROM questions WHERE bank = :bank")
    suspend fun deleteBank(bank: String)

    @Query("DELETE FROM questions WHERE bank = :bank AND type = :type")
    suspend fun deleteBankQuestionsByType(bank: String, type: String)

    // Reset progress
    @Query("UPDATE questions SET answeredCount = 0, correctCount = 0, userSelectedAnswer = null, isLastAnswerCorrect = null WHERE bank = :bank")
    suspend fun resetPracticeProgress(bank: String)

    @Query("UPDATE questions SET isError = 0, isMastered = 0, errorCount = 0 WHERE bank = :bank")
    suspend fun resetErrorProgress(bank: String)

    @Query("UPDATE questions SET answeredCount = 0, correctCount = 0, userSelectedAnswer = null, isLastAnswerCorrect = null, isError = 0, isMastered = 0, errorCount = 0 WHERE bank = :bank")
    suspend fun resetAllProgress(bank: String)
}
