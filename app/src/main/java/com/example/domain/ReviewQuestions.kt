package com.example.domain

import com.example.data.model.Question

enum class ReviewScope { PENDING, MASTERED, ALL_ERRORS, FAVORITES }

/** Filters and ordering only affect the current review queue, never the bank itself. */
object ReviewQuestions {
    fun canGrade(question: Question, options: List<String> = question.getOptionsList()): Boolean {
        return if (question.type == "multiple") {
            val answer = question.correctAnswer.uppercase()
            answer.isNotEmpty() && answer.all { it - 'A' in options.indices } &&
                answer.toSet().size == answer.length && options.distinct().size == options.size
        } else question.correctAnswer in options
    }

    fun ordered(questions: List<Question>): List<Question> = questions.sortedBy { it.id }

    fun queue(
        source: List<Question>,
        scope: ReviewScope,
        query: String = "",
        frequentFirst: Boolean = false,
    ): List<Question> {
        val keyword = query.trim()
        val matching = source.filter { question ->
            val included = when (scope) {
                ReviewScope.PENDING -> question.isError && !question.isMastered
                ReviewScope.MASTERED -> question.isError && question.isMastered
                ReviewScope.ALL_ERRORS -> question.isError
                ReviewScope.FAVORITES -> question.isFavorite
            }
            included && (keyword.isEmpty() || question.text.contains(keyword, ignoreCase = true) ||
                question.category.contains(keyword, ignoreCase = true))
        }
        return if (frequentFirst && scope != ReviewScope.FAVORITES) {
            matching.sortedWith(compareByDescending<Question> { it.errorCount }.thenBy { it.id })
        } else ordered(matching)
    }

    fun answerLabel(question: Question): String {
        val options = question.getOptionsList()
        if (question.type == "multiple") {
            val letters = question.correctAnswer.uppercase()
            if (letters.isEmpty() || letters.any { it - 'A' !in options.indices }) {
                return "答案待核对（原记录：${question.correctAnswer}）"
            }
            return letters.map { "$it. ${options[it - 'A']}" }.joinToString("\n")
        }
        val matches = options.indices.filter { options[it] == question.correctAnswer }
        if (matches.isEmpty()) return "答案待核对（原记录：${question.correctAnswer}）"
        return "${matches.joinToString(" / ") { ('A' + it).toString() }}. ${question.correctAnswer}"
    }
}
