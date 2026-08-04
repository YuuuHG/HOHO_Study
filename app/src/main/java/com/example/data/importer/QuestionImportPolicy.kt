package com.example.data.importer

import com.example.data.model.Question
import com.example.data.model.QuestionParser

object QuestionImportPolicy {
    fun parseForBank(content: String, targetBank: String): List<Question> =
        QuestionParser.parse(content, targetBank).map { imported ->
            imported.copy(id = 0, bank = targetBank)
        }
}
