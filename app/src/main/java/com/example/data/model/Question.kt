package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

const val DEFAULT_BANK = "我的题库"

@Entity(
    tableName = "questions",
    indices = [
        Index(value = ["bank", "id"]),
        Index(value = ["bank", "category"]),
        Index(value = ["bank", "isError", "timestamp"]),
        Index(value = ["bank", "isFavorite", "timestamp"]),
    ],
)
data class Question(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val text: String,
    val optionsRaw: String, // Split by "///"
    val correctAnswer: String, // Exact text for single/true_false, or letters like "BCDE" for multiple choice
    val explanation: String = "",
    val category: String = "未分类",
    val type: String = "single", // "single", "multiple", "true_false"
    val bank: String = DEFAULT_BANK,
    val tagsRaw: String = "", // Split by ","
    val needsReview: Boolean = false,
    val isFavorite: Boolean = false,
    val isError: Boolean = false,
    val isMastered: Boolean = false,
    val errorCount: Int = 0,
    val answeredCount: Int = 0,
    val correctCount: Int = 0,
    val userSelectedAnswer: String? = null, // Split by "///" for multiple choice selections
    val isLastAnswerCorrect: Boolean? = null,
    val timestamp: Long = System.currentTimeMillis()
) {
    fun getOptionsList(): List<String> {
        return optionsRaw.split("///").map { it.trim() }.filter { it.isNotEmpty() }
    }

    fun getTagsList(): List<String> {
        if (tagsRaw.isBlank()) return emptyList()
        return tagsRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    }

    fun getUserSelectedAnswersList(): List<String> {
        val raw = userSelectedAnswer ?: return emptyList()
        return raw.split("///").map { it.trim() }.filter { it.isNotEmpty() }
    }

    fun isAnswerCorrect(selectedOptions: List<String>): Boolean {
        if (type == "multiple") {
            val options = getOptionsList()
            // Map selected options to letters (A, B, C, D, E...)
            val selectedLetters = selectedOptions.map { option ->
                val index = options.indexOf(option)
                if (index in 0..25) ('A' + index).toString() else ""
            }.filter { it.isNotEmpty() }.sorted().joinToString("")
            
            return selectedLetters.uppercase() == correctAnswer.uppercase()
        } else {
            return selectedOptions.firstOrNull() == correctAnswer
        }
    }
}
