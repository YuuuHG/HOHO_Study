package com.example

import com.example.data.backup.BackupCodec
import com.example.data.backup.BackupPayload
import com.example.data.backup.BackupSettings
import com.example.data.model.ExamScore
import com.example.data.model.ExamSnapshotCodec
import com.example.data.model.MockExamResult
import com.example.data.model.Question
import com.example.domain.ExamPlan
import com.example.domain.ExamSection
import com.example.domain.ExamType
import com.example.domain.parsePoints
import org.junit.Assert.*
import org.junit.Test

class ExamPlanTest {
    private val bank = "阅读练习"
    private val single = Question(id = 10, text = "单选", optionsRaw = "甲///乙", correctAnswer = "乙", bank = bank)
    private val judgment = single.copy(id = 11, type = "true_false", optionsRaw = "正确///错误", correctAnswer = "错误")
    private val multi = single.copy(id = 12, type = "multiple", optionsRaw = "a///b///c", correctAnswer = "AC")
    private val plan = ExamPlan(bank, listOf(
        ExamSection(ExamType.SINGLE, 1, 25),
        ExamSection(ExamType.JUDGMENT, 1, 75),
        ExamSection(ExamType.MULTIPLE, 1, 150),
    ), 60)

    @Test
    fun scoringAllowsTwoDecimalsAndRejectsMalformedOrZeroInput() {
        assertEquals(1, parsePoints("0.01"))
        assertEquals(50, parsePoints(".5"))
        assertEquals(150, parsePoints("1.5"))
        assertEquals(99999, parsePoints("999.99"))
        listOf("", ".", "0", "0.00", "-1", "1000", "0.001", "1.2.3", "1e2").forEach {
            assertNull(it, parsePoints(it))
        }
    }

    @Test
    fun paperUsesExactTypesAndBankNeverFillsMissingSlotsWithOtherTypes() {
        val pool = listOf(single, judgment, multi, single.copy(id = 13, bank = "示例题库"),
            single.copy(id = 14, correctAnswer = "V"))
        val paper = plan.draw(pool)
        assertEquals(setOf(10, 11, 12), paper.map { it.id }.toSet())
        assertEquals(3, plan.count)
        assertEquals(250L, plan.totalHundredths)
        assertEquals(listOf(multi), plan.copy(sections = listOf(plan.sections.last())).draw(pool))
        assertTrue(plan.copy(sections = listOf(ExamSection(ExamType.SINGLE, 2, 100))).draw(pool).isEmpty())
        assertTrue(plan.copy(sections = emptyList()).draw(pool).isEmpty())
        assertTrue(plan.copy(minutes = 0).draw(pool).isEmpty())
        assertTrue(plan.copy(minutes = 181).draw(pool).isEmpty())
        assertTrue(plan.copy(bank = "另一个题库").draw(pool).isEmpty())
    }

    @Test
    fun excludeIndistinguishableOptionsAndPreserveLettersInExplanations() {
        val ambiguous = single.copy(id = 21, optionsRaw = "甲///乙///甲")
        val noChoice = single.copy(id = 22, optionsRaw = "乙")
        val paper = plan.draw(listOf(single, ambiguous, noChoice, multi, judgment))
        assertEquals(setOf(10, 11, 12), paper.map { it.id }.toSet())
        assertEquals(listOf(single), ExamPlan.pools(bank, listOf(single, ambiguous, noChoice))["single"])
        assertEquals(listOf("a", "b", "c"), plan.grade(paper, emptyMap()).single { it.questionId == 12 }.options)
    }

    @Test
    fun fractionalPointsAndUnansweredQuestionsSurviveSnapshotAndFullBackup() {
        val paper = listOf(single, judgment, multi)
        val answers = mapOf(10 to listOf("甲"), 12 to listOf("c", "a"))
        val graded = plan.grade(paper, answers)
        assertEquals(listOf(false, false, true), graded.map { it.isCorrect })
        assertEquals("0.25 分", graded.first().pointsLabel)
        assertTrue(graded[1].selectedAnswers.isEmpty())
        val score = ExamScore.weighted(graded)
        assertEquals("1.5 / 2.5 分", score.label)
        assertEquals(60, score.percent)
        val exam = MockExamResult(totalQuestions = 3, correctAnswers = 1, durationSeconds = 180,
            bank = bank, detailsJson = ExamSnapshotCodec.encode(graded))
        val backup = BackupPayload(paper, listOf(exam), emptyList(), BackupSettings())
        val restored = BackupCodec.decode(BackupCodec.encode(backup)).examResults.single()
        assertEquals(graded, restored.getQuestionSnapshots())
        assertEquals(score, restored.getScore())
    }

    @Test
    fun oldRecordsWithOrWithoutDetailsKeepTruncatedPercentage() {
        val legacy = MockExamResult(totalQuestions = 3, correctAnswers = 2, durationSeconds = 30)
        assertEquals("66 / 100 分", legacy.getScore().label)
        val json = ExamSnapshotCodec.encode(plan.grade(listOf(single, judgment, multi),
            mapOf(10 to listOf("乙"), 11 to listOf("错误"))).map { it.copy(pointsHundredths = null) })
        assertFalse(json.contains("pointsHundredths"))
        val old = legacy.copy(detailsJson = json)
        assertEquals("66 / 100 分", old.getScore().label)
        assertNull(old.getQuestionSnapshots().first().pointsLabel)
    }
}
