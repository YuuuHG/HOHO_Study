package com.example.data.backup

import com.example.data.model.DEFAULT_BANK
import com.example.data.model.MockExamResult
import com.example.data.model.Question
import com.example.data.model.QuestionParser
import com.example.data.model.StudyDay
import org.json.JSONArray
import org.json.JSONObject

data class BackupSettings(
    val themeMode: String = "SYSTEM",
    val fontScale: Float = 1f,
    val dailyReminder: Boolean = true,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 30,
    val customReminderMessage: String = "",
    val customBanks: Set<String> = emptySet(),
)

data class BackupPayload(
    val questions: List<Question>,
    val examResults: List<MockExamResult>,
    val studyDays: List<StudyDay>,
    val settings: BackupSettings,
)

object BackupCodec {
    private const val SchemaVersion = 4

    fun encode(payload: BackupPayload): String {
        val questions = JSONArray().apply {
            payload.questions.forEach { question ->
                put(JSONObject()
                    .put("id", question.id)
                    .put("type", question.type)
                    .put("text", question.text)
                    .put("options", JSONArray(question.getOptionsList()))
                    .put("correctAnswer", question.correctAnswer)
                    .put("explanation", question.explanation)
                    .put("category", question.category)
                    .put("bank", question.bank)
                    .put("tagsRaw", question.tagsRaw)
                    .put("needsReview", question.needsReview)
                    .put("isFavorite", question.isFavorite)
                    .put("isError", question.isError)
                    .put("isMastered", question.isMastered)
                    .put("errorCount", question.errorCount)
                    .put("answeredCount", question.answeredCount)
                    .put("correctCount", question.correctCount)
                    .put("userSelectedAnswer", question.userSelectedAnswer)
                    .put("isLastAnswerCorrect", question.isLastAnswerCorrect)
                    .put("timestamp", question.timestamp))
            }
        }
        val results = JSONArray().apply {
            payload.examResults.forEach { result ->
                put(JSONObject()
                    .put("id", result.id)
                    .put("date", result.date)
                    .put("totalQuestions", result.totalQuestions)
                    .put("correctAnswers", result.correctAnswers)
                    .put("durationSeconds", result.durationSeconds)
                    .put("category", result.category)
                    .put("bank", result.bank)
                    .put("detailsJson", result.detailsJson))
            }
        }
        val days = JSONArray().apply {
            payload.studyDays.forEach { day ->
                put(JSONObject()
                    .put("dateKey", day.dateKey)
                    .put("bank", day.bank)
                    .put("answeredCount", day.answeredCount)
                    .put("correctCount", day.correctCount)
                    .put("examCount", day.examCount))
            }
        }
        val settings = payload.settings
        return JSONObject()
            .put("schemaVersion", SchemaVersion)
            .put("exportedAt", System.currentTimeMillis())
            .put("questions", questions)
            .put("examResults", results)
            .put("studyDays", days)
            .put("settings", JSONObject()
                .put("themeMode", settings.themeMode)
                .put("fontScale", settings.fontScale.toDouble())
                .put("dailyReminder", settings.dailyReminder)
                .put("reminderHour", settings.reminderHour)
                .put("reminderMinute", settings.reminderMinute)
                .put("customReminderMessage", settings.customReminderMessage)
                .put("customBanks", JSONArray(settings.customBanks.sorted())))
            .toString(2)
    }

    fun decode(content: String): BackupPayload {
        val root = JSONObject(content)
        val version = root.optInt("schemaVersion", 1)
        require(version in 1..SchemaVersion) { "不支持的备份版本：$version" }
        val sourceQuestions = root.optJSONArray("questions")
            ?: throw IllegalArgumentException("备份缺少 questions 字段")
        val questions = QuestionParser.parse(content, DEFAULT_BANK)
        require(questions.isNotEmpty()) { "备份中没有可恢复的题目" }
        require(questions.size == sourceQuestions.length()) {
            "备份题目不完整：应有 ${sourceQuestions.length()} 道，实际解析 ${questions.size} 道"
        }
        val results = root.optJSONArray("examResults") ?: JSONArray()
        val examResults = (0 until results.length()).map { index ->
            val item = results.getJSONObject(index)
            MockExamResult(
                id = item.optInt("id", 0),
                date = item.optLong("date", System.currentTimeMillis()),
                totalQuestions = item.optInt("totalQuestions", 0),
                correctAnswers = item.optInt("correctAnswers", 0),
                durationSeconds = item.optInt("durationSeconds", 0),
                category = item.optString("category", "综合模拟"),
                bank = item.optString("bank", DEFAULT_BANK),
                detailsJson = item.optString("detailsJson", "[]"),
            )
        }
        val days = root.optJSONArray("studyDays") ?: JSONArray()
        val studyDays = (0 until days.length()).map { index ->
            val item = days.getJSONObject(index)
            StudyDay(
                dateKey = item.getString("dateKey"),
                bank = item.optString("bank", DEFAULT_BANK),
                answeredCount = item.optInt("answeredCount", 0),
                correctCount = item.optInt("correctCount", 0),
                examCount = item.optInt("examCount", 0),
            )
        }
        val settings = root.optJSONObject("settings") ?: JSONObject()
        val customBanks = settings.optJSONArray("customBanks")?.let { banks ->
            (0 until banks.length()).map(banks::getString).toSet()
        }.orEmpty()
        return BackupPayload(
            questions = questions,
            examResults = examResults,
            studyDays = studyDays,
            settings = BackupSettings(
                themeMode = settings.optString("themeMode", "SYSTEM"),
                fontScale = settings.optDouble("fontScale", 1.0).toFloat(),
                dailyReminder = settings.optBoolean("dailyReminder", true),
                reminderHour = settings.optInt("reminderHour", 20),
                reminderMinute = settings.optInt("reminderMinute", 30),
                customReminderMessage = settings.optString("customReminderMessage", ""),
                customBanks = customBanks,
            ),
        )
    }
}
