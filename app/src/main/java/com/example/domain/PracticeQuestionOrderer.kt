package com.example.domain

import com.example.data.model.Question
import kotlin.random.Random

object PracticeQuestionOrderer {
    fun order(
        questions: List<Question>,
        mode: PracticeOrder,
        seed: Long,
        bank: String,
    ): List<Question> = when (mode) {
        PracticeOrder.SEQUENTIAL -> questions
        PracticeOrder.RANDOM -> questions.shuffled(Random(seed xor bank.hashCode().toLong()))
    }
}
