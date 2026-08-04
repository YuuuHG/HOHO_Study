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
    val bank: String = "机器人题库",
    @ColumnInfo(defaultValue = "'[]'") val detailsJson: String = "[]",
) {
    fun getQuestionSnapshots(): List<ExamQuestionSnapshot> =
        ExamSnapshotCodec.decode(detailsJson)
}
