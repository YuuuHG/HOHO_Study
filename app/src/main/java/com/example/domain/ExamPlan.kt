package com.example.domain

import com.example.data.model.ExamQuestionSnapshot
import com.example.data.model.Question

enum class ExamType(val key: String, val title: String, val defaultCount: Int, val defaultPoints: String) {
    SINGLE("single", "单选题", 50, "0.8"),
    JUDGMENT("true_false", "判断题", 50, "0.8"),
    MULTIPLE("multiple", "多选题", 20, "1"),
}

private val pointsPattern = Regex("""(?:[0-9]{1,3}(?:\.[0-9]{0,2})?|\.[0-9]{1,2})""")

// Keep partial edits (including an empty field) out of the validated exam plan.
internal fun parsePoints(text: String): Int? {
    if (!pointsPattern.matches(text)) return null
    return text.toBigDecimal().movePointRight(2).toInt().takeIf { it > 0 }
}

data class ExamSection(val type: ExamType, val count: Int, val pointsHundredths: Int)

data class ExamPlan(val bank: String, val sections: List<ExamSection>, val minutes: Int) {
    val count: Int get() = sections.sumOf { it.count }
    val totalHundredths: Long get() = sections.sumOf { it.count.toLong() * it.pointsHundredths }

    fun pointsFor(key: String): Int = sections.first { it.type.key == key }.pointsHundredths

    /** Return no paper on stale inventory; never silently substitute another question type. */
    fun draw(questions: List<Question>): List<Question> {
        if (minutes !in 1..180 || sections.isEmpty() ||
            sections.distinctBy { it.type }.size != sections.size
        ) return emptyList()
        val available = pools(bank, questions)
        val paper = mutableListOf<Question>()
        for (section in sections) {
            val pool = available[section.type.key].orEmpty()
            if (section.count !in 1..pool.size || section.pointsHundredths !in 1..99_999) return emptyList()
            paper += pool.shuffled().take(section.count)
        }
        return paper.shuffled()
    }

    fun grade(questions: List<Question>, answers: Map<Int, List<String>>): List<ExamQuestionSnapshot> =
        questions.map { question ->
            val selections = answers[question.id].orEmpty()
            ExamQuestionSnapshot(
                questionId = question.id, text = question.text, options = question.getOptionsList(),
                correctAnswer = question.correctAnswer, explanation = question.explanation,
                category = question.category, type = question.type, selectedAnswers = selections,
                isCorrect = selections.isNotEmpty() && question.isAnswerCorrect(selections),
                pointsHundredths = pointsFor(question.type),
            )
        }

    companion object {
        // A mismatched key (e.g. V for A–D) must not cost the student points.
        fun pools(bank: String, questions: List<Question>): Map<String, List<Question>> =
            questions.asSequence().filter { question ->
                if (question.bank != bank) return@filter false
                val options = question.getOptionsList()
                options.size >= 2 && options.distinct().size == options.size &&
                    ReviewQuestions.canGrade(question, options)
            }
                .groupBy { it.type }
    }
}
