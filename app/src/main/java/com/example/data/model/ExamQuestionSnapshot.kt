package com.example.data.model

import org.json.JSONArray
import org.json.JSONObject

data class ExamQuestionSnapshot(
    val questionId: Int,
    val text: String,
    val options: List<String>,
    val correctAnswer: String,
    val explanation: String,
    val category: String,
    val type: String,
    val selectedAnswers: List<String>,
    val isCorrect: Boolean,
    // Null identifies historical percentage-based exams. Fixed precision avoids rounding per item.
    val pointsHundredths: Int? = null,
) {
    val pointsLabel: String? get() = pointsHundredths?.let { "${formatPoints(it.toLong())} 分" }
}

internal fun formatPoints(hundredths: Long): String =
    java.math.BigDecimal.valueOf(hundredths, 2).stripTrailingZeros().toPlainString()

data class ExamScore(val earnedHundredths: Long, val totalHundredths: Long) {
    val label: String get() = "${formatPoints(earnedHundredths)} / ${formatPoints(totalHundredths)} 分"
    val percent: Int get() = (earnedHundredths * 100 / totalHundredths.coerceAtLeast(1)).toInt()

    companion object {
        fun weighted(items: List<ExamQuestionSnapshot>): ExamScore {
            val total = items.sumOf { requireNotNull(it.pointsHundredths).toLong() }
            val earned = items.sumOf { if (it.isCorrect) requireNotNull(it.pointsHundredths).toLong() else 0L }
            return ExamScore(earned, total)
        }
    }
}

object ExamSnapshotCodec {
    fun encode(items: List<ExamQuestionSnapshot>): String {
        val array = JSONArray()
        items.forEach { item ->
            array.put(
                JSONObject()
                    .put("questionId", item.questionId)
                    .put("text", item.text)
                    .put("options", JSONArray(item.options))
                    .put("correctAnswer", item.correctAnswer)
                    .put("explanation", item.explanation)
                    .put("category", item.category)
                    .put("type", item.type)
                    .put("selectedAnswers", JSONArray(item.selectedAnswers))
                    .put("isCorrect", item.isCorrect)
                    .apply { item.pointsHundredths?.let { put("pointsHundredths", it) } }
            )
        }
        return array.toString()
    }

    fun decode(raw: String): List<ExamQuestionSnapshot> = runCatching {
        val array = JSONArray(raw)
        buildList {
            for (index in 0 until array.length()) {
                val item = array.getJSONObject(index)
                val options = item.optJSONArray("options") ?: JSONArray()
                val selected = item.optJSONArray("selectedAnswers") ?: JSONArray()
                add(
                    ExamQuestionSnapshot(
                        questionId = item.optInt("questionId"),
                        text = item.optString("text"),
                        options = List(options.length()) { options.optString(it) },
                        correctAnswer = item.optString("correctAnswer"),
                        explanation = item.optString("explanation"),
                        category = item.optString("category", "未分类"),
                        type = item.optString("type", "single"),
                        selectedAnswers = List(selected.length()) { selected.optString(it) },
                        isCorrect = item.optBoolean("isCorrect"),
                        pointsHundredths = item.optInt("pointsHundredths").takeIf { it > 0 },
                    )
                )
            }
        }
    }.getOrDefault(emptyList())
}
