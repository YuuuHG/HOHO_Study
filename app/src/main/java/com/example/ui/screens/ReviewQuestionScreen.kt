package com.example.ui.screens
import com.example.ui.motion.Button
import com.example.ui.motion.TextButton
import com.example.ui.motion.OutlinedButton
import com.example.ui.motion.IconButton

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Question
import com.example.domain.ReviewQuestions

/** Retry stays in Review and never submits an ordinary practice answer. */
@Composable
internal fun ReviewQuestionScreen(
    question: Question,
    index: Int,
    total: Int,
    title: String,
    onBack: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSubmit: (List<String>) -> Unit,
    frequentFirst: Boolean = false,
) {
    BackHandler(onBack = onBack)
    var showAnswer by rememberSaveable(question.id) { mutableStateOf(false) }
    var selected by rememberSaveable(question.id) { mutableStateOf(emptyList<String>()) }
    var submitted by rememberSaveable(question.id) { mutableStateOf(false) }
    var previewed by rememberSaveable(question.id) { mutableStateOf(false) }
    var freshAnswer by remember(question.id) { mutableStateOf(false) }
    val correct = submitted && question.isAnswerCorrect(selected)
    val feedback = rememberCorrectFeedback(freshAnswer && correct)
    var revealRequested by remember(question.id) { mutableStateOf(false) }
    val canGrade = ReviewQuestions.canGrade(question)
    val haptics = LocalHohoHaptics.current
    val isMultiple = question.type == "multiple"
    fun submit(answers: List<String>) {
        if (submitted || answers.isEmpty() || !canGrade) return
        submitted = true
        freshAnswer = true
        showAnswer = true
        revealRequested = true
        if (!previewed) onSubmit(answers)
        haptics.answer(question, answers)
    }
    val listState = rememberLazyListState()
    val options = question.getOptionsList()
    LaunchedEffect(revealRequested) {
        if (revealRequested && showAnswer) listState.scrollToItem(options.size + 1)
        revealRequested = false
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(
            start = 16.dp, top = 8.dp, end = 16.dp, bottom = FloatingTabBarClearance,
        ),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回复习列表")
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    "${index + 1} / $total · " + if (frequentFirst) "按错次排序" else "按原题顺序",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(
                onClick = {
                    if (!submitted) previewed = true
                    showAnswer = !showAnswer
                    revealRequested = showAnswer
                },
                contentPadding = PaddingValues(horizontal = 6.dp),
            ) {
                Text(if (showAnswer) "收起答案与解析" else "查看答案与解析")
            }
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth().questionEntry(question.id),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 12.dp),
        ) {
            item(key = "question") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "${question.category} · ${when (question.type) {
                            "multiple" -> "多选题"
                            "true_false" -> "判断题"
                            else -> "单选题"
                        }}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    if (!canGrade || question.needsReview || question.explanation.startsWith("【待核对】")) {
                        Text(
                            if (!canGrade) "答案数据待核对，本题暂不判分。" else "题源待核对，请谨慎参考答案。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(question.text, style = MaterialTheme.typography.titleMedium)
                }
            }
            itemsIndexed(options) { optionIndex, option ->
                val interactions = remember(question.id) { MutableInteractionSource() }
                Surface(
                    modifier = Modifier.fillMaxWidth().pressFeedback(interactions).selectable(
                        interactionSource = interactions,
                        indication = ripple(),
                        selected = option in selected,
                        enabled = !submitted && canGrade,
                        role = if (isMultiple) Role.Checkbox else Role.RadioButton,
                        onClick = {
                            val nextSelection = if (isMultiple) {
                                if (option in selected) selected - option else selected + option
                            } else listOf(option)
                            selected = nextSelection
                            if (!isMultiple) submit(nextSelection)
                        },
                    ),
                    shape = InnerShape,
                    color = optionColor(question.id, if (option in selected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant),
                    contentColor = if (option in selected) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                ) {
                    Row(
                        Modifier.heightIn(min = 48.dp).padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(('A' + optionIndex).toString(), fontWeight = FontWeight.Bold)
                        Text(option, modifier = Modifier.weight(1f))
                        if (option in selected) Icon(Icons.Rounded.Check, null, Modifier.size(20.dp).optionEntry())
                    }
                }
            }
            if (showAnswer) {
                item(key = "answer") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        HorizontalDivider()
                        if (submitted) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (correct) CorrectAnswerMark(feedback)
                                Text(
                                    if (correct) "回答正确" else "回答错误",
                                    fontWeight = FontWeight.Bold,
                                    color = if (correct) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                )
                            }
                            Text("你的答案：${options.indices.filter { options[it] in selected }.joinToString("、") { ('A' + it).toString() }}")
                        }
                        Text("参考答案", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text(ReviewQuestions.answerLabel(question))
                        QuestionExplanation(question.explanation)
                        RelatedLesson(question.text, question.explanation)
                        Text(
                            when {
                                !canGrade -> "原答案与选项不匹配，本次不更新掌握状态。"
                                previewed -> "本轮已查看答案，本次作答不更新掌握状态。"
                                !question.isError -> "仅复习收藏题目，不影响普通练习进度。"
                                question.isAnswerCorrect(selected) -> "已掌握。错题记录和错误次数会保留。"
                                else -> "留在待巩固，错误次数不会增加。"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (submitted) {
                            TextButton(
                                onClick = {
                                    previewed = true
                                    submitted = false
                                    selected = emptyList()
                                    showAnswer = false
                                    listState.requestScrollToItem(0)
                                },
                                modifier = Modifier.align(Alignment.End),
                            ) { Text("再试一次") }
                        }
                    }
                }
            }
        }
        if (isMultiple && !submitted && canGrade) {
            Button(
                onClick = { submit(selected) },
                enabled = selected.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = InnerShape,
            ) { Text("确认答案") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = onPrevious, enabled = index > 0,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp), shape = InnerShape,
            ) {
                Icon(Icons.Rounded.ChevronLeft, contentDescription = null)
                Text("上一题")
            }
            Button(
                onClick = if (index == total - 1) onBack else onNext,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp), shape = InnerShape,
            ) {
                Text(if (index == total - 1) "完成回顾" else "下一题")
                Icon(Icons.Rounded.ChevronRight, contentDescription = null)
            }
        }
    }
}
