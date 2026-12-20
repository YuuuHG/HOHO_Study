package com.example.data.dao

import androidx.room.*
import com.example.data.backup.BackupPayload
import com.example.data.backup.BackupSettings
import com.example.data.model.EncouragementMessage
import com.example.data.model.MockExamResult
import com.example.data.model.Question
import com.example.data.model.StudyDay
import kotlinx.coroutines.flow.Flow

@Dao
interface QuestionDao {
    // Retry updates mastery only: never remove errors or rewrite ordinary practice history.
    @Query("UPDATE questions SET isMastered = :mastered WHERE id = :id AND bank = :bank AND isError = 1")
    suspend fun updateReviewMastery(id: Int, bank: String, mastered: Boolean): Int

    @Query("SELECT * FROM questions ORDER BY id ASC")
    suspend fun readBackupQuestions(): List<Question>

    @Query("SELECT * FROM mock_exam_results ORDER BY date DESC, id DESC")
    suspend fun readBackupExams(): List<MockExamResult>

    @Query("SELECT * FROM study_days ORDER BY dateKey DESC, bank")
    suspend fun readBackupDays(): List<StudyDay>

    // Snapshots must not depend on which pages happen to be collecting UI flows.
    @Transaction
    suspend fun readBackup(settings: BackupSettings) =
        BackupPayload(readBackupQuestions(), readBackupExams(), readBackupDays(), settings)

    @Query("SELECT * FROM questions ORDER BY id ASC")
    fun getAllQuestions(): Flow<List<Question>>

    @Query("SELECT * FROM questions WHERE bank = :bank ORDER BY id ASC")
    fun getQuestionsByBank(bank: String): Flow<List<Question>>

    @Query("SELECT * FROM questions WHERE isError = 1 ORDER BY timestamp DESC")
    fun getErrorQuestions(): Flow<List<Question>>

    @Query("SELECT * FROM questions WHERE bank = :bank AND isError = 1 ORDER BY timestamp DESC")
    fun getErrorQuestionsByBank(bank: String): Flow<List<Question>>

    @Query("SELECT * FROM questions WHERE isFavorite = 1 ORDER BY timestamp DESC")
    fun getFavoriteQuestions(): Flow<List<Question>>

    @Query("SELECT * FROM questions WHERE bank = :bank AND isFavorite = 1 ORDER BY timestamp DESC")
    fun getFavoriteQuestionsByBank(bank: String): Flow<List<Question>>

    @Query("SELECT DISTINCT category FROM questions WHERE category IS NOT NULL AND category != ''")
    fun getAllCategories(): Flow<List<String>>

    @Query("SELECT DISTINCT bank FROM questions WHERE bank IS NOT NULL AND bank != ''")
    fun getAllBanks(): Flow<List<String>>

    @Query("SELECT * FROM study_days ORDER BY dateKey DESC")
    fun getAllStudyDays(): Flow<List<StudyDay>>

    @Query("SELECT * FROM study_days WHERE bank = :bank ORDER BY dateKey DESC")
    fun getStudyDaysByBank(bank: String): Flow<List<StudyDay>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertStudyDay(studyDay: StudyDay)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudyDays(studyDays: List<StudyDay>)

    @Query(
        """
        UPDATE study_days
        SET answeredCount = answeredCount + :answered,
            correctCount = correctCount + :correct,
            examCount = examCount + :exams
        WHERE dateKey = :dateKey AND bank = :bank
        """
    )
    suspend fun incrementStudyDay(
        dateKey: String,
        bank: String,
        answered: Int,
        correct: Int,
        exams: Int,
    )

    @Transaction
    suspend fun recordStudy(
        dateKey: String,
        bank: String,
        answered: Int,
        correct: Int,
        exams: Int,
    ) {
        insertStudyDay(StudyDay(dateKey = dateKey, bank = bank))
        incrementStudyDay(dateKey, bank, answered, correct, exams)
    }

    @Transaction
    suspend fun recordPractice(question: Question, dateKey: String, correct: Boolean) {
        updateQuestion(question)
        recordStudy(dateKey, question.bank, 1, if (correct) 1 else 0, 0)
    }

    // Reattempts count toward the day, without replacing the original practice answer.
    @Transaction
    suspend fun recordReview(question: Question, dateKey: String, correct: Boolean) {
        updateReviewMastery(question.id, question.bank, correct)
        recordStudy(dateKey, question.bank, 1, if (correct) 1 else 0, 0)
    }

    @Query("DELETE FROM study_days WHERE bank = :bank")
    suspend fun deleteStudyDaysByBank(bank: String)

    @Query("DELETE FROM study_days")
    suspend fun clearStudyDays()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestion(question: Question)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestions(questions: List<Question>)

    @Update
    suspend fun updateQuestion(question: Question)

    @Update
    suspend fun updateQuestions(questions: List<Question>)

    @Delete
    suspend fun deleteQuestion(question: Question)

    @Query("DELETE FROM questions")
    suspend fun clearQuestions()

    @Query("SELECT COUNT(*) FROM questions")
    suspend fun getQuestionsCount(): Int

    @Query("SELECT COUNT(*) FROM questions WHERE bank = :bank")
    suspend fun getQuestionsCountByBank(bank: String): Int

    @Query("""
        SELECT EXISTS(SELECT 1 FROM questions WHERE bank = :bank)
            OR EXISTS(SELECT 1 FROM study_days WHERE bank = :bank)
            OR EXISTS(SELECT 1 FROM mock_exam_results WHERE bank = :bank)
    """)
    suspend fun hasBankData(bank: String): Boolean

    @Query("UPDATE questions SET bank = :target WHERE bank = :source")
    suspend fun renameQuestions(source: String, target: String)

    @Query("UPDATE study_days SET bank = :target WHERE bank = :source")
    suspend fun renameStudyDays(source: String, target: String)

    @Query("UPDATE mock_exam_results SET bank = :target WHERE bank = :source")
    suspend fun renameExamResults(source: String, target: String)

    @Transaction
    suspend fun renameBank(source: String, target: String): Boolean {
        if (source.isBlank() || target.isBlank() || source == target || hasBankData(target)) return false
        renameQuestions(source, target)
        renameStudyDays(source, target)
        renameExamResults(source, target)
        return true
    }

    // Mock Exam Results
    @Query("SELECT * FROM mock_exam_results ORDER BY date DESC")
    fun getAllMockExamResults(): Flow<List<MockExamResult>>

    @Query("SELECT * FROM mock_exam_results WHERE bank = :bank ORDER BY date DESC")
    fun getMockExamResultsByBank(bank: String): Flow<List<MockExamResult>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMockExamResult(result: MockExamResult)

    @Query("DELETE FROM mock_exam_results")
    suspend fun clearMockExamResults()

    @Query("DELETE FROM mock_exam_results WHERE bank = :bank")
    suspend fun deleteMockExamResultsByBank(bank: String)

    @Query("UPDATE study_days SET examCount = 0 WHERE bank = :bank")
    suspend fun resetStudyExamCount(bank: String)

    @Query("DELETE FROM questions WHERE bank = :bank")
    suspend fun deleteBank(bank: String)

    @Transaction
    suspend fun deleteBankWithData(bank: String) {
        deleteBank(bank)
        deleteMockExamResultsByBank(bank)
        deleteStudyDaysByBank(bank)
    }

    @Transaction
    suspend fun restoreBackup(
        questions: List<Question>,
        results: List<MockExamResult>,
        studyDays: List<StudyDay>,
    ) {
        clearQuestions()
        clearMockExamResults()
        clearStudyDays()
        insertQuestions(questions)
        results.forEach { insertMockExamResult(it) }
        insertStudyDays(studyDays)
    }

    @Transaction
    suspend fun saveExam(
        questions: List<Question>,
        result: MockExamResult,
        studyDay: StudyDay,
    ) {
        updateQuestions(questions)
        insertMockExamResult(result)
        recordStudy(
            dateKey = studyDay.dateKey,
            bank = studyDay.bank,
            answered = studyDay.answeredCount,
            correct = studyDay.correctCount,
            exams = studyDay.examCount,
        )
    }

    @Query("DELETE FROM questions WHERE bank = :bank AND type = :type")
    suspend fun deleteBankQuestionsByType(bank: String, type: String)

    // Reset progress
    @Query("UPDATE questions SET answeredCount = 0, correctCount = 0, userSelectedAnswer = null, isLastAnswerCorrect = null WHERE bank = :bank")
    suspend fun resetPracticeProgress(bank: String)

    @Query("UPDATE questions SET isError = 0, isMastered = 0, errorCount = 0 WHERE bank = :bank")
    suspend fun resetErrorProgress(bank: String)

    @Query("UPDATE questions SET isFavorite = 0 WHERE bank = :bank")
    suspend fun resetFavorites(bank: String)

    @Query("UPDATE questions SET answeredCount = 0, correctCount = 0, userSelectedAnswer = null, isLastAnswerCorrect = null, isError = 0, isMastered = 0, errorCount = 0 WHERE bank = :bank")
    suspend fun resetAllProgress(bank: String)

    @Query("SELECT COUNT(*) FROM encouragement_messages")
    suspend fun getEncouragementCount(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEncouragementMessages(messages: List<EncouragementMessage>)

    @Query("SELECT * FROM encouragement_messages WHERE isEnabled = 1 AND id NOT IN (:excludedIds) ORDER BY RANDOM() LIMIT 1")
    suspend fun getRandomEncouragement(excludedIds: List<Int>): EncouragementMessage?
}
