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
)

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
                    )
                )
            }
        }
    }.getOrDefault(emptyList())
}
