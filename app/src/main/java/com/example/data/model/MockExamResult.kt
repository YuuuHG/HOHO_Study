package com.example.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "mock_exam_results",
    indices = [Index(value = ["bank", "date"])],
)
data class MockExamResult(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val date: Long = System.currentTimeMillis(),
    val totalQuestions: Int,
    val correctAnswers: Int,
    val durationSeconds: Int,
    val category: String = "综合模拟",
    val bank: String = DEFAULT_BANK,
    @ColumnInfo(defaultValue = "'[]'") val detailsJson: String = "[]",
) {
    fun getQuestionSnapshots(): List<ExamQuestionSnapshot> =
        ExamSnapshotCodec.decode(detailsJson)

    fun getScore(snapshots: List<ExamQuestionSnapshot> = getQuestionSnapshots()): ExamScore {
        if (totalQuestions > 0 && snapshots.size == totalQuestions &&
            snapshots.all { it.pointsHundredths != null }
        ) return ExamScore.weighted(snapshots)
        // Older exams stored only counts and displayed a truncated percentage.
        val percent = correctAnswers.toLong() * 100 / totalQuestions.coerceAtLeast(1)
        return ExamScore(percent * 100, 10_000L)
    }
}
