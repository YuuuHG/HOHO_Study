package com.example

import com.example.data.importer.QuestionImportPolicy
import org.junit.Assert.assertEquals
import org.junit.Test

class QuestionImportPolicyTest {
    @Test
    fun regularImportDropsExternalIdsAndForcesSelectedBank() {
        val content = """
            [
              {
                "id": 42,
                "text": "测试题",
                "options": ["A选项", "B选项"],
                "correctAnswer": "A",
                "bank": "外部题库"
              }
            ]
        """.trimIndent()

        val imported = QuestionImportPolicy.parseForBank(content, "当前题库").single()

        assertEquals(0, imported.id)
        assertEquals("当前题库", imported.bank)
        assertEquals("A选项", imported.correctAnswer)
    }
}
