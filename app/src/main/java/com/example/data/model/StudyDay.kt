package com.example.data.model

import androidx.room.Entity

@Entity(
    tableName = "study_days",
    primaryKeys = ["dateKey", "bank"],
)
data class StudyDay(
    val dateKey: String,
    val bank: String,
    val answeredCount: Int = 0,
    val correctCount: Int = 0,
    val examCount: Int = 0,
)
