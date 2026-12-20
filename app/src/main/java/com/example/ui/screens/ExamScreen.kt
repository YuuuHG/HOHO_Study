package com.example.ui.screens
import com.example.ui.motion.Button
import com.example.ui.motion.TextButton
import com.example.ui.motion.OutlinedButton
import com.example.ui.motion.FilledTonalButton
import com.example.ui.motion.IconButton
import com.example.ui.motion.AlertDialog

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ExamScore
import com.example.data.model.formatPoints
import com.example.domain.ExamType
import com.example.ui.viewmodel.ExamState
import com.example.ui.viewmodel.QuizViewModel

@Composable
internal fun ExamScreen(viewModel: QuizViewModel) {
    val state by viewModel.examState.collectAsStateWithLifecycle()
    when (state) {
        ExamState.IDLE -> ExamSetupScreen(viewModel)
        ExamState.IN_PROGRESS -> ExamInProgressScreen(viewModel)
        ExamState.FINISHED -> {
            val bank by viewModel.selectedBank.collectAsStateWithLifecycle()
            if (bank == viewModel.activeExamPlan?.bank) ExamResultScreen(viewModel)
            else LaunchedEffect(bank) { viewModel.quitMockExam() }
        }
    }
}

@Composable
internal fun ExamInProgressScreen(viewModel: QuizViewModel) {
    val questions by viewModel.examQuestions.collectAsStateWithLifecycle()
    val answers by viewModel.examAnswers.collectAsStateWithLifecycle()
    val seconds by viewModel.examTimeLeftSeconds.collectAsStateWithLifecycle()
    val saving by viewModel.savingExam.collectAsStateWithLifecycle()
    val saveFailed by viewModel.examSaveFailed.collectAsStateWithLifecycle()
    var index by rememberSaveable { mutableIntStateOf(0) }
    var confirmQuit by remember { mutableStateOf(false) }
    var confirmSubmit by remember { mutableStateOf(false) }
    val plan = viewModel.activeExamPlan ?: return
    val question = questions.getOrNull(index) ?: return
    // Some stems and explanations explicitly refer to the original option letters.
    val options = remember(question) { question.getOptionsList() }
    val selected = answers[question.id].orEmpty()
    val haptics = LocalHohoHaptics.current
    var initialSelection by rememberSaveable(question.id) { mutableStateOf(selected) }
    fun leaveQuestion() {
        val finalSelection = viewModel.examAnswers.value[question.id].orEmpty()
        haptics.examAnswer(question, initialSelection, finalSelection, leaving = true)
        initialSelection = finalSelection
    }
    val colors = MaterialTheme.colorScheme
    BackHandler { if (!saving) confirmQuit = true }
    Column(
        Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(enabled = !saving, onClick = { confirmQuit = true }) {
                Icon(Icons.Rounded.Close, "放弃考试")
            }
            Text("${index + 1} / ${questions.size}", fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f))
            TextButton(enabled = !saving, onClick = { confirmSubmit = true }) { Text("提前交卷") }
            Surface(
                shape = CircleShape,
                color = if (seconds < 300) colors.errorContainer else colors.primaryContainer,
            ) {
                Text(formatTime(seconds), Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    color = if (seconds < 300) colors.onErrorContainer else colors.onPrimaryContainer,
                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"))
            }
        }
        LinearProgressIndicator(
            progress = questionProgress(index, questions.size),
            modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
        )
        val scroll = rememberScrollState()
        LaunchedEffect(question.id) { scroll.scrollTo(0) }
        Column(
            Modifier.weight(1f).questionEntry(question.id).verticalScroll(scroll),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val type = ExamType.entries.first { it.key == question.type }
            val points = formatPoints(plan.pointsFor(question.type).toLong())
            Text("${type.title} · $points 分", color = colors.primary, style = MaterialTheme.typography.labelLarge)
            Text(question.text, style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 4.dp))
            options.forEachIndexed { optionIndex, option ->
                val chosen = option in selected
                val interactions = remember(question.id) { MutableInteractionSource() }
                Surface(
                    modifier = Modifier.pressFeedback(interactions),
                    interactionSource = interactions,
                    selected = chosen,
                    enabled = !saving,
                    shape = MaterialTheme.shapes.medium,
                    color = optionColor(question.id, if (chosen) colors.primaryContainer else colors.surface),
                    contentColor = if (chosen) colors.onPrimaryContainer else colors.onSurface,
                    onClick = {
                        val before = viewModel.examAnswers.value[question.id].orEmpty()
                        viewModel.selectExamAnswer(question, option)
                        val after = viewModel.examAnswers.value[question.id].orEmpty()
                        haptics.examAnswer(question, before, after, leaving = false)
                    },
                ) {
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 50.dp).padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(('A' + optionIndex).toString(), color = if (chosen) colors.onPrimaryContainer else colors.primary,
                            fontWeight = FontWeight.Bold)
                        Text(option, Modifier.weight(1f))
                        if (chosen) Icon(Icons.Rounded.CheckCircle, null, Modifier.size(20.dp).optionEntry())
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(modifier = Modifier.weight(1f).heightIn(min = 48.dp), enabled = index > 0 && !saving,
                onClick = { leaveQuestion(); index-- }) { Text("上一题") }
            Button(modifier = Modifier.weight(1f).heightIn(min = 48.dp), enabled = !saving, onClick = {
                if (index == questions.lastIndex) confirmSubmit = true else {
                    leaveQuestion()
                    index++
                }
            }) { Text(if (saving) "正在交卷" else if (index == questions.lastIndex) "交卷" else "下一题") }
        }
    }
    if (saving) return
    when {
        confirmQuit -> AlertDialog(
            onDismissRequest = { confirmQuit = false },
            title = { Text("放弃这场考试？") },
            text = { Text("本次作答不会保存，也不会计入学习记录。") },
            confirmButton = { TextButton(onClick = viewModel::quitMockExam) { Text("放弃考试") } },
            dismissButton = { TextButton(onClick = { confirmQuit = false }) { Text("取消") } },
        )
        saveFailed -> AlertDialog(
            onDismissRequest = {},
            title = { Text("考试记录保存失败") },
            text = { Text("答题内容还在，请检查剩余存储空间后重试。") },
            confirmButton = { TextButton(onClick = viewModel::submitMockExam) { Text("重试保存") } },
            dismissButton = { TextButton(onClick = { confirmQuit = true }) { Text("放弃考试") } },
        )
        confirmSubmit -> AlertDialog(
            onDismissRequest = { confirmSubmit = false },
            title = { Text("确认交卷？") },
            text = {
                val unanswered = questions.count { answers[it.id].isNullOrEmpty() }
                Text(if (unanswered == 0) "已完成全部 ${questions.size} 道题。" else "还有 $unanswered 道题未作答，未答不得分。")
            },
            confirmButton = {
                TextButton(onClick = {
                    leaveQuestion()
                    viewModel.submitMockExam()
                }) { Text("确认交卷") }
            },
            dismissButton = { TextButton(onClick = { confirmSubmit = false }) { Text("继续答题") } },
        )
    }
}

@Composable
internal fun ExamResultScreen(viewModel: QuizViewModel) {
    val snapshots by viewModel.examSnapshots.collectAsStateWithLifecycle()
    val score = remember(snapshots) { ExamScore.weighted(snapshots) }
    var wrongOnly by rememberSaveable { mutableStateOf(false) }
    val shown = remember(snapshots, wrongOnly) {
        snapshots.withIndex().filter { !wrongOnly || !it.value.isCorrect }
    }
    val correct = snapshots.count { it.isCorrect }
    val unanswered = snapshots.count { it.selectedAnswers.isEmpty() }
    BackHandler(onBack = viewModel::quitMockExam)
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("考试结果", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f))
                FilledTonalButton(onClick = viewModel::quitMockExam) { Text("返回考试首页") }
            }
            LazyColumn(
                Modifier.weight(1f),
                contentPadding = PaddingValues(top = 12.dp, bottom = FloatingTabBarClearance),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.primaryContainer) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            MotionStatistic(score.label, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                            Text("答对 $correct · 答错 ${snapshots.size - correct - unanswered} · 未答 $unanswered")
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = !wrongOnly, onClick = { wrongOnly = false },
                            label = { Text("全部 ${snapshots.size}") })
                        FilterChip(selected = wrongOnly, onClick = { wrongOnly = true },
                            enabled = correct != snapshots.size,
                            label = { Text("错题与未答 ${snapshots.size - correct}") })
                    }
                }
                items(shown, key = { it.index }) { indexed ->
                    ExamSnapshotCard(indexed.index, indexed.value)
                }
            }
        }
        ExamScoreCelebration(score = score.percent)
    }
}
