package com.example.data.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

object QuestionParser {

    /**
     * Parse questions from a raw string content. Automatically detects JSON,
     * fallback to TXT/Markdown line-by-line smart parsing.
     */
    fun parse(content: String, defaultBank: String = "未命名题库"): List<Question> {
        val trimmed = content.trim()
        if (trimmed.isEmpty()) return emptyList()

        // 1. Check if it's a JSON content
        if (trimmed.startsWith("[") || trimmed.startsWith("{")) {
            try {
                return parseJson(trimmed, defaultBank)
            } catch (e: Exception) {
                // If JSON parsing failed, fallback to Text/Markdown parsing
                e.printStackTrace()
            }
        }

        // 2. Fallback to TXT/Markdown smart line-by-line parsing
        return parseTxtOrMarkdown(trimmed, defaultBank)
    }

    private fun parseJson(jsonStr: String, defaultBank: String): List<Question> {
        val questionsList = mutableListOf<Question>()
        
        val jsonArray = if (jsonStr.trim().startsWith("{")) {
            val obj = JSONObject(jsonStr)
            when {
                obj.has("questions") -> obj.getJSONArray("questions")
                obj.has("list") -> obj.getJSONArray("list")
                obj.has("data") -> {
                    val dataObj = obj.get("data")
                    if (dataObj is JSONArray) dataObj else if (dataObj is JSONObject && dataObj.has("questions")) dataObj.getJSONArray("questions") else null
                }
                else -> {
                    // Try to find any array key inside the root object
                    var foundArray: JSONArray? = null
                    val keys = obj.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        val valObj = obj.get(key)
                        if (valObj is JSONArray) {
                            foundArray = valObj
                            break
                        }
                    }
                    foundArray ?: throw IllegalArgumentException("Could not find questions array in JSON object")
                }
            }
        } else {
            JSONArray(jsonStr)
        } ?: return emptyList()

        for (i in 0 until jsonArray.length()) {
            try {
                val item = jsonArray.getJSONObject(i)
                
                // Map Question Text
                val text = when {
                    item.has("text") -> item.getString("text")
                    item.has("question") -> item.getString("question")
                    item.has("title") -> item.getString("title")
                    item.has("content") -> item.getString("content")
                    else -> continue // Skip invalid question
                }.trim()

                if (text.isEmpty()) continue

                // Map Options
                val optionsList = mutableListOf<String>()
                if (item.has("options")) {
                    val optObj = item.get("options")
                    if (optObj is JSONArray) {
                        for (j in 0 until optObj.length()) {
                            optionsList.add(optObj.getString(j).trim())
                        }
                    } else if (optObj is String) {
                        optionsList.addAll(optObj.split("///").map { it.trim() }.filter { it.isNotEmpty() })
                    }
                } else if (item.has("choices")) {
                    val choicesArray = item.getJSONArray("choices")
                    for (j in 0 until choicesArray.length()) {
                        optionsList.add(choicesArray.getString(j).trim())
                    }
                } else if (item.has("answers") && item.get("answers") is JSONArray) {
                    val ansArr = item.getJSONArray("answers")
                    for (j in 0 until ansArr.length()) {
                        optionsList.add(ansArr.getString(j).trim())
                    }
                }

                // Map Correct Answer
                val correctAnswer = when {
                    item.has("correctAnswer") -> item.getString("correctAnswer")
                    item.has("correct_answer") -> item.getString("correct_answer")
                    item.has("answer") -> item.getString("answer")
                    item.has("correct") -> item.getString("correct")
                    else -> ""
                }.trim()

                // Map Explanation
                val explanation = when {
                    item.has("explanation") -> item.getString("explanation")
                    item.has("analysis") -> item.getString("analysis")
                    item.has("desc") -> item.getString("desc")
                    item.has("description") -> item.getString("description")
                    else -> ""
                }.trim()

                // Map Category
                val category = when {
                    item.has("category") -> item.getString("category")
                    item.has("tag") -> item.getString("tag")
                    else -> "导入"
                }.trim()

                // Map Bank
                val bank = when {
                    item.has("bank") -> item.getString("bank")
                    item.has("db") -> item.getString("db")
                    else -> defaultBank
                }.trim()

                // Map Type
                var type = when {
                    item.has("type") -> item.getString("type")
                    else -> ""
                }.trim().lowercase(Locale.ROOT)

                // If type is empty, guess it
                if (type.isEmpty()) {
                    type = guessType(optionsList, correctAnswer)
                }

                // If options list is empty and it is true/false, fill defaults
                if (optionsList.isEmpty() && type == "true_false") {
                    optionsList.add("正确")
                    optionsList.add("错误")
                }

                val optionsRaw = optionsList.joinToString("///")

                val normalizedAnswer = normalizeCorrectAnswer(type, optionsList, correctAnswer)

                questionsList.add(
                    Question(
                        id = item.optInt("id", 0),
                        text = text,
                        optionsRaw = optionsRaw,
                        correctAnswer = normalizedAnswer,
                        explanation = explanation,
                        category = if (category.isEmpty()) "导入" else category,
                        type = type,
                        bank = if (bank.isEmpty()) defaultBank else bank,
                        tagsRaw = item.optString("tagsRaw", item.optString("tags", "")),
                        needsReview = item.optBoolean("needsReview", false),
                        isFavorite = item.optBoolean("isFavorite", false),
                        isError = item.optBoolean("isError", false),
                        isMastered = item.optBoolean("isMastered", false),
                        errorCount = item.optInt("errorCount", 0),
                        answeredCount = item.optInt("answeredCount", 0),
                        correctCount = item.optInt("correctCount", 0),
                        userSelectedAnswer = if (
                            item.has("userSelectedAnswer") &&
                            !item.isNull("userSelectedAnswer")
                        ) item.getString("userSelectedAnswer") else null,
                        isLastAnswerCorrect = if (item.isNull("isLastAnswerCorrect")) null else item.optBoolean("isLastAnswerCorrect"),
                        timestamp = item.optLong("timestamp", System.currentTimeMillis()),
                    )
                )
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        return questionsList
    }

    private fun parseTxtOrMarkdown(txt: String, defaultBank: String): List<Question> {
        val questions = mutableListOf<Question>()
        
        // Split text into blocks by blank lines or headers
        // We can do this by scanning lines and grouping them into Question-blocks.
        val lines = txt.split("\n")
        
        var currentText = ""
        val currentOptions = mutableListOf<String>()
        var currentAnswer = ""
        var currentExplanation = ""
        var currentCategory = ""
        var currentBank = ""
        var currentType = ""

        fun flushQuestion() {
            val textClean = currentText.trim()
            if (textClean.isNotEmpty()) {
                val finalBank = if (currentBank.isNotBlank()) currentBank.trim() else defaultBank
                val finalCategory = if (currentCategory.isNotBlank()) currentCategory.trim() else "导入"
                
                var guessedType = currentType.trim().lowercase(Locale.ROOT)
                if (guessedType.isEmpty() || guessedType !in listOf("single", "multiple", "true_false")) {
                    guessedType = guessType(currentOptions, currentAnswer)
                }

                // Clean options from prefix letters (e.g. "A. xxx" -> "xxx" is fine, but we keep option letter format or let Question handle it)
                // Let's strip letter prefixes from option body to standardize them
                val cleanedOptions = currentOptions.map { opt ->
                    val trimmedOpt = opt.trim()
                    if (trimmedOpt.matches(Regex("^[A-Fa-f][\\s\\.\\:\\：\\、].*$"))) {
                        trimmedOpt.substring(2).trim()
                    } else if (trimmedOpt.matches(Regex("^\\[[A-Fa-f]\\]\\s*.*$"))) {
                        trimmedOpt.substring(3).trim()
                    } else {
                        trimmedOpt
                    }
                }

                // If true/false and no options, populate automatically
                val finalOptions = if (cleanedOptions.isEmpty() && guessedType == "true_false") {
                    listOf("正确", "错误")
                } else {
                    cleanedOptions
                }

                // Clean the correctAnswer to match standard
                var finalAnswer = currentAnswer.trim()
                // If it is option letter, let's keep it or match it
                if (guessedType == "true_false") {
                    finalAnswer = if (finalAnswer in listOf("对", "正确", "T", "True", "true", "1")) "正确" else "错误"
                }

                val normalizedAnswer = normalizeCorrectAnswer(guessedType, finalOptions, finalAnswer)

                questions.add(
                    Question(
                        text = textClean,
                        optionsRaw = finalOptions.joinToString("///"),
                        correctAnswer = normalizedAnswer,
                        explanation = currentExplanation.trim(),
                        category = finalCategory,
                        type = guessedType,
                        bank = finalBank
                    )
                )
            }
            // Reset
            currentText = ""
            currentOptions.clear()
            currentAnswer = ""
            currentExplanation = ""
            currentCategory = ""
            currentBank = ""
            currentType = ""
        }

        for (lineRaw in lines) {
            val line = lineRaw.trim()
            if (line.isEmpty()) continue

            // Markdown header or number indicator for a new question starting, e.g. "### 1.", "1.", "题目："
            val isNewQuestionHeader = line.matches(Regex("^\\#+\\s*\\d+.*$")) ||
                    line.matches(Regex("^\\d+[\\.\\、\\s\\)\\：].*$")) ||
                    line.startsWith("题目：") || line.startsWith("题目:") ||
                    line.startsWith("题干：") || line.startsWith("题干:")

            if (isNewQuestionHeader) {
                // Save previous question before starting next
                flushQuestion()
                
                // Clean question prefixes from line
                var textOnly = line
                if (textOnly.startsWith("题目：") || textOnly.startsWith("题目:")) {
                    textOnly = textOnly.substring(3).trim()
                } else if (textOnly.startsWith("题干：") || textOnly.startsWith("题干:")) {
                    textOnly = textOnly.substring(3).trim()
                } else {
                    // Strip "### 1." or "1."
                    textOnly = textOnly.replaceFirst(Regex("^\\#+\\s*\\d+\\s*(\\.\\s*)?"), "").trim()
                    textOnly = textOnly.replaceFirst(Regex("^\\d+[\\.\\、\\s\\)\\：]\\s*"), "").trim()
                }

                // Extract tags like [单选题], [多选题], [判断题]
                if (textOnly.contains("单选")) {
                    currentType = "single"
                    textOnly = textOnly.replace(Regex("\\[单选题\\]|\\(单选\\)|【单选】"), "").trim()
                } else if (textOnly.contains("多选")) {
                    currentType = "multiple"
                    textOnly = textOnly.replace(Regex("\\[多选题\\]|\\(多选\\)|【多选】"), "").trim()
                } else if (textOnly.contains("判断")) {
                    currentType = "true_false"
                    textOnly = textOnly.replace(Regex("\\[判断题\\]|\\(判断\\)|【判断】"), "").trim()
                }

                currentText = textOnly
            } else {
                // Parse fields
                val cleanLine = line.replace(Regex("^\\*+\\s*"), "").replace(Regex("\\s*\\*+$"), "").trim() // strip markdown bold/italic
                
                when {
                    // Option lines starting with A, B, C, D
                    cleanLine.matches(Regex("^[A-Fa-f][\\.\\、\\s\\:\\：].*$")) || 
                    cleanLine.matches(Regex("^-[\\s]*[A-Fa-f][\\.\\、\\s\\:\\：].*$")) ||
                    cleanLine.matches(Regex("^\\[[A-Fa-f]\\].*$")) -> {
                        // Strip markdown bullet point symbol like "- " or "* "
                        var optValue = cleanLine
                        if (optValue.startsWith("-")) {
                            optValue = optValue.substring(1).trim()
                        }
                        currentOptions.add(optValue)
                    }

                    // Answer lines
                    cleanLine.startsWith("答案") || cleanLine.startsWith("正确答案") || cleanLine.startsWith("Answer:") || cleanLine.startsWith("Answer：") -> {
                        val parts = cleanLine.split(Regex("[:：]"), 2)
                        if (parts.size > 1) {
                            currentAnswer = parts[1].trim().replace(Regex("[\\*\\s]"), "")
                        }
                    }

                    // Explanation lines
                    cleanLine.startsWith("解析") || cleanLine.startsWith("Explanation:") || cleanLine.startsWith("Analysis:") || cleanLine.startsWith("详解") -> {
                        val parts = cleanLine.split(Regex("[:：]"), 2)
                        if (parts.size > 1) {
                            currentExplanation = parts[1].trim()
                        }
                    }

                    // Category lines
                    cleanLine.startsWith("分类") || cleanLine.startsWith("Category:") || cleanLine.startsWith("分类：") -> {
                        val parts = cleanLine.split(Regex("[:：]"), 2)
                        if (parts.size > 1) {
                            currentCategory = parts[1].trim()
                        }
                    }

                    // Bank lines
                    cleanLine.startsWith("题库") || cleanLine.startsWith("Bank:") || cleanLine.startsWith("题库：") -> {
                        val parts = cleanLine.split(Regex("[:：]"), 2)
                        if (parts.size > 1) {
                            currentBank = parts[1].trim()
                        }
                    }

                    // Type lines
                    cleanLine.startsWith("题型") || cleanLine.startsWith("Type:") || cleanLine.startsWith("题型：") -> {
                        val parts = cleanLine.split(Regex("[:：]"), 2)
                        if (parts.size > 1) {
                            val typeVal = parts[1].trim()
                            currentType = when {
                                typeVal.contains("单选") -> "single"
                                typeVal.contains("多选") -> "multiple"
                                typeVal.contains("判断") -> "true_false"
                                else -> ""
                            }
                        }
                    }

                    // If it is not a tag but currentText is not empty, append it to the question body
                    else -> {
                        if (currentText.isNotEmpty()) {
                            // If options list is empty and we haven't seen an answer, it might be extra line for question body
                            if (currentOptions.isEmpty() && currentAnswer.isEmpty() && currentExplanation.isEmpty()) {
                                currentText += "\n" + cleanLine
                            } else if (currentExplanation.isNotEmpty()) {
                                // Append to explanation
                                currentExplanation += "\n" + cleanLine
                            }
                        }
                    }
                }
            }
        }
        
        // Flush final question
        flushQuestion()

        return questions
    }

    private fun guessType(options: List<String>, answer: String): String {
        val count = options.size
        val ansUpper = answer.uppercase(Locale.ROOT).trim()
        
        // True/False
        if (count == 2 && (options.any { it.contains("对") || it.contains("错") || it.contains("正确") || it.contains("错误") } ||
                    ansUpper in listOf("对", "错", "正确", "错误", "T", "F", "TRUE", "FALSE", "1", "0"))) {
            return "true_false"
        }

        // Multiple
        val isMultiAnswer = ansUpper.contains(",") || ansUpper.contains("///") || ansUpper.contains("，") ||
                (ansUpper.length > 1 && ansUpper.all { it in 'A'..'Z' })
        if (isMultiAnswer) {
            return "multiple"
        }

        return "single"
    }

    private fun normalizeCorrectAnswer(type: String, optionsList: List<String>, rawAnswer: String): String {
        val trimmedAnswer = rawAnswer.trim()
        if (type != "multiple") {
            // For single choice or true/false, if rawAnswer matches "A", "B", "C", "D" etc. but option text doesn't,
            // we should try to resolve it to the corresponding option's text!
            if (trimmedAnswer.length == 1 && trimmedAnswer[0].uppercaseChar() in 'A'..'Z') {
                val index = trimmedAnswer[0].uppercaseChar() - 'A'
                if (index in optionsList.indices) {
                    return optionsList[index]
                }
            }
            return trimmedAnswer
        }

        // For multiple choice:
        // We want to return option letters like "ACD"
        // Let's first check if rawAnswer is already letters, e.g. "ACD", "A,C,D", "A, C, D"
        val cleanLetters = trimmedAnswer.replace(Regex("[\\s,，;；///]"), "").uppercase(Locale.ROOT)
        val isAllLetters = cleanLetters.isNotEmpty() && cleanLetters.all { it in 'A'..'Z' }
        if (isAllLetters && cleanLetters.all { (it - 'A') in optionsList.indices }) {
            // It's already letters!
            return cleanLetters.toCharArray().sorted().joinToString("")
        }

        // Otherwise, it might be option texts separated by commas/semicolons/slashes.
        // Let's split rawAnswer by common separators: ",", "，", ";", "；", "///", "|"
        val answerParts = trimmedAnswer.split(Regex("[,，;；/|]")).map { it.trim() }.filter { it.isNotEmpty() }
        val letters = mutableListOf<Char>()
        for (part in answerParts) {
            val idx = optionsList.indexOf(part)
            if (idx != -1) {
                letters.add('A' + idx)
            } else {
                // Try case insensitive or partial match
                val matchedIdx = optionsList.indexOfFirst { it.equals(part, ignoreCase = true) }
                if (matchedIdx != -1) {
                    letters.add('A' + matchedIdx)
                }
            }
        }

        if (letters.isNotEmpty()) {
            return letters.sorted().joinToString("")
        }

        // If nothing matches, but maybe it contains letters like "A, B" or similar?
        if (isAllLetters) {
            return cleanLetters.toCharArray().sorted().joinToString("")
        }

        return trimmedAnswer
    }
}
