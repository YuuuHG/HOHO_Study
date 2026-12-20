package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandMore
import com.example.ui.motion.AlertDialog
import com.example.ui.motion.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.example.ui.motion.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ExamQuestionSnapshot
import com.example.data.model.MockExamResult
import com.example.data.model.Question
import com.example.data.model.StudyDay
import com.example.domain.StudyTotals
import com.example.domain.studyTotals
import com.example.ui.viewmodel.QuizTab
import com.example.ui.viewmodel.QuizViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun HomeScreen(viewModel: QuizViewModel, todayKey: String = rememberTodayKey()) {
    val bankRows by viewModel.currentBankQuestions.collectAsStateWithLifecycle()
    val practiceRows by viewModel.filteredQuestions.collectAsStateWithLifecycle()
    val selectedBank by viewModel.selectedBank.collectAsStateWithLifecycle()
    val banks by viewModel.allBanks.collectAsStateWithLifecycle()
    val currentIndex by viewModel.currentPracticeIndex.collectAsStateWithLifecycle()
    val examRows by viewModel.mockExamResultsFiltered.collectAsStateWithLifecycle()
    val allDays by viewModel.allStudyDays.collectAsStateWithLifecycle()
    // Room may still be emitting the previous bank during a switch.
    val bankQuestions = bankRows.takeIf { it.firstOrNull()?.bank == selectedBank }.orEmpty()
    val practiceCount = if (practiceRows.firstOrNull()?.bank == selectedBank) practiceRows.size else 0
    val examResults = examRows.takeIf { it.firstOrNull()?.bank == selectedBank }.orEmpty()
    val studyDays = remember(allDays, selectedBank) { allDays.filter { it.bank == selectedBank } }
    val totals = remember(studyDays, bankQuestions) { studyTotals(studyDays, bankQuestions) }
    val todayCount = studyDays.firstOrNull { it.dateKey == todayKey }?.answeredCount ?: 0
    var showBanks by rememberSaveable { mutableStateOf(false) }
    var showExamHistory by rememberSaveable { mutableStateOf(false) }
    var showResetExamHistory by rememberSaveable { mutableStateOf(false) }
    var selectedExamId by rememberSaveable { mutableStateOf<Int?>(null) }
    var showAllStatistics by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, FloatingTabBarClearance),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val compact = maxWidth < 312.dp * LocalDensity.current.fontScale
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "HOHO", modifier = Modifier.weight(1f), maxLines = 1,
                        style = if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold,
                    )
                    TextButton(onClick = { showExamHistory = true }) {
                        if (!compact) {
                            Icon(Icons.Rounded.History, null, Modifier.size(20.dp))
                            Spacer(Modifier.width(4.dp))
                        }
                        Text("考试记录")
                    }
                    TextButton(onClick = { showAllStatistics = true }) {
                        if (!compact) {
                            Icon(Icons.Rounded.BarChart, null, Modifier.size(20.dp))
                            Spacer(Modifier.width(4.dp))
                        }
                        Text("本库统计")
                    }
                }
            }
        }
        item {
            ResumeStudy(
                bank = selectedBank, hasQuestions = bankQuestions.isNotEmpty(),
                index = currentIndex, count = practiceCount, onPickBank = { showBanks = true },
                onContinue = { viewModel.selectTab(QuizTab.PRACTICE) },
                onImport = { viewModel.selectTab(QuizTab.SETTINGS) },
            )
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                StudyMetric("本库今日", "$todayCount 题", Modifier.weight(1f))
                StudyMetric("累计答题", "${totals.answered} 次", Modifier.weight(1f))
                StudyMetric("正确率", totals.accuracy, Modifier.weight(1f))
            }
        }
        item {
            HorizontalDivider()
            MonthlyStudyCalendar(
                studyDays = allDays, banks = banks, today = todayKey,
                selectedBank = selectedBank, onSelectBank = viewModel::selectBank,
            )
        }
    }

    if (showBanks) {
        GlobalBankPicker(viewModel, selectedBank) { showBanks = false }
    }

    if (showExamHistory) {
        AlertDialog(
            onDismissRequest = { showExamHistory = false },
            title = {
                Column {
                    Text("考试历史")
                    Text(
                        "$selectedBank · 共 ${examResults.size} 次",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            text = {
                if (examResults.isEmpty()) {
                    Text("还没有考试记录。完成第一次模拟考试后，成绩会出现在这里。")
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 520.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(examResults, key = { it.id }) { result ->
                            val score = remember(result) { result.getScore() }
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedExamId = result.id
                                        showExamHistory = false
                                    },
                                shape = InnerShape,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            SimpleDateFormat(
                                                "yyyy-MM-dd HH:mm",
                                                Locale.getDefault(),
                                            ).format(Date(result.date)),
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Text(
                                            "答对 ${result.correctAnswers}/${result.totalQuestions} · 用时 ${formatTime(result.durationSeconds)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                score.label,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                            Text(
                                                if (result.detailsJson.isBlank() || result.detailsJson == "[]") {
                                                    "成绩总览"
                                                } else {
                                                    "回看试卷"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Icon(Icons.Rounded.ChevronRight, null)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showExamHistory = false }) {
                    Text("完成")
                }
            },
            dismissButton = {
                if (examResults.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            showExamHistory = false
                            showResetExamHistory = true
                        },
                    ) {
                        Text("重置记录", color = MaterialTheme.colorScheme.error)
                    }
                }
            },
        )
    }

    if (showResetExamHistory) {
        AlertDialog(
            onDismissRequest = { showResetExamHistory = false },
            title = { Text("重置考试记录？") },
            text = {
                Text("将清空“$selectedBank”的全部考试成绩。练习进度、错题和收藏不会受到影响。")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.resetMockExamHistory()
                        showResetExamHistory = false
                        showExamHistory = false
                    },
                ) {
                    Text("确认重置", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetExamHistory = false }) {
                    Text("取消")
                }
            },
        )
    }

    examResults.firstOrNull { it.id == selectedExamId }?.let { result ->
        ExamHistoryDetailDialog(
            result = result,
            onDismiss = { selectedExamId = null },
        )
    }

    if (showAllStatistics) {
        AllStatisticsDialog(
            bank = selectedBank,
            questions = bankQuestions,
            studyDays = studyDays,
            examResults = examResults,
            totals = totals,
            monthKey = todayKey.take(7),
            todayCount = todayCount,
            onDismiss = { showAllStatistics = false },
        )
    }
}

@Composable
internal fun ExamHistoryDetailDialog(
    result: MockExamResult,
    onDismiss: () -> Unit,
) {
    val snapshots = remember(result.detailsJson) { result.getQuestionSnapshots() }
    var wrongOnly by rememberSaveable(result.id) { mutableStateOf(false) }
    val shown = snapshots.withIndex().filter { !wrongOnly || !it.value.isCorrect }
    val unanswered = snapshots.count { it.selectedAnswers.isEmpty() }
    val wrong = result.totalQuestions - result.correctAnswers - unanswered
    val score = remember(result) { result.getScore(snapshots) }
    val accuracy = result.correctAnswers * 100 / result.totalQuestions.coerceAtLeast(1)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("考试回看", style = MaterialTheme.typography.titleLarge)
                Text(score.label, color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.headlineSmall)
                Text(
                    SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
                        .format(Date(result.date)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 620.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Card(shape = InnerShape) {
                        Column(
                            modifier = Modifier.padding(15.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            Text("考试总览", fontWeight = FontWeight.SemiBold)
                            Text(
                                if (snapshots.size == result.totalQuestions)
                                    "答对 ${result.correctAnswers} · 答错 $wrong · 未答 $unanswered · 共 ${result.totalQuestions} 题"
                                else "答对 ${result.correctAnswers} · 共 ${result.totalQuestions} 题"
                            )
                            Text(
                                "用时 ${formatTime(result.durationSeconds)} · 正确率 $accuracy%",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                examEncouragement(score.percent),
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
                if (snapshots.isEmpty()) {
                    item {
                        Text(
                            "这场考试由旧版本保存，仅有成绩总览。",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FilterChip(
                                selected = !wrongOnly,
                                onClick = { wrongOnly = false },
                                label = { Text("全部 ${snapshots.size}") },
                            )
                            FilterChip(
                                selected = wrongOnly,
                                onClick = { wrongOnly = true },
                                label = { Text("错题与未答 ${snapshots.count { !it.isCorrect }}") },
                            )
                        }
                    }
                    items(shown, key = { it.index }) { indexed ->
                        ExamSnapshotCard(index = indexed.index, snapshot = indexed.value)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("完成") }
        },
    )
}

@Composable
internal fun ExamSnapshotCard(index: Int, snapshot: ExamQuestionSnapshot) {
    val unanswered = snapshot.selectedAnswers.isEmpty()
    val statusText = when {
        unanswered -> "未作答"
        snapshot.isCorrect -> "回答正确"
        else -> "回答错误"
    }
    val statusColor = if (snapshot.isCorrect) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.error
    }
    Card(shape = InnerShape) {
        Column(
            modifier = Modifier.padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    "第 ${index + 1} 题 · ${snapshot.category}",
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(statusText, color = statusColor, fontWeight = FontWeight.SemiBold)
            }
            snapshot.pointsLabel?.let { points ->
                Text("本题 $points", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(snapshot.text, fontWeight = FontWeight.SemiBold)
            Text(
                "你的答案：${snapshot.selectedAnswers.joinToString("、").ifBlank { "未作答" }}",
                color = if (snapshot.isCorrect) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.error
                },
            )
            Text("正确答案：${snapshotCorrectAnswer(snapshot)}")
            if (snapshot.explanation.isNotBlank()) {
                HorizontalDivider()
                QuestionExplanation(snapshot.explanation)
            }
            RelatedLesson(snapshot.text, snapshot.explanation)
        }
    }
}

internal fun snapshotCorrectAnswer(snapshot: ExamQuestionSnapshot): String {
    if (snapshot.type != "multiple") return snapshot.correctAnswer
    val letters = snapshot.correctAnswer.uppercase(Locale.ROOT)
    val answers = letters.mapNotNull { letter ->
        snapshot.options.getOrNull(letter - 'A')
    }
    return answers.joinToString("、").ifBlank { snapshot.correctAnswer }
}

internal fun examEncouragement(score: Int): String = when {
    score == 100 -> "满分！HOHO 为你鼓掌，继续保持这份稳定。"
    score >= 90 -> "做得很棒，已经非常接近满分啦！"
    score >= 80 -> "基础很稳，再复盘几道错题就更好了。"
    score >= 70 -> "方向是对的，针对错题再加固一下吧。"
    score >= 60 -> "已经及格，再接再厉，下一次会更好。"
    else -> "不要灰心，每一道错题都在帮你找到提升方向。"
}

@Composable
internal fun AllStatisticsDialog(
    bank: String,
    questions: List<Question>,
    studyDays: List<StudyDay>,
    examResults: List<MockExamResult>,
    totals: StudyTotals,
    monthKey: String,
    todayCount: Int,
    onDismiss: () -> Unit,
) {
    val monthCount = studyDays.filter { it.dateKey.startsWith(monthKey) }
        .sumOf { it.answeredCount }
    val activeDays = studyDays.count { it.answeredCount > 0 || it.examCount > 0 }
    val errorCount = questions.count { it.isError }
    val favoriteCount = questions.count { it.isFavorite }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("本库学习统计")
                Text(
                    bank,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val rows = listOf(
                    "今日题量" to "$todayCount 题",
                    "本月题量" to "$monthCount 题",
                    "累计答题" to "${totals.answered} 次",
                    "累计正确率" to totals.accuracy,
                    "学习天数" to "$activeDays 天",
                    "模拟考试" to "${examResults.size} 次",
                    "最近成绩" to (examResults.firstOrNull()?.getScore()?.label ?: "—"),
                    "历史错题" to "$errorCount 道",
                    "收藏题目" to "$favoriteCount 道",
                )
                items(rows) { (label, value) ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(value, fontWeight = FontWeight.SemiBold)
                    }
                }
                item {
                    Text("统计按实际作答次数计算，包含练习、独立重做和已交卷的考试作答。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("完成") }
        },
    )
}

@Composable
private fun ResumeStudy(
    bank: String,
    hasQuestions: Boolean,
    index: Int,
    count: Int,
    onPickBank: () -> Unit,
    onContinue: () -> Unit,
    onImport: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.extraLarge, color = colors.primaryContainer,
        contentColor = colors.onPrimaryContainer,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BankName(
                    name = bank, modifier = Modifier.weight(1f).padding(end = 8.dp),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                )
                TextButton(
                    onClick = onPickBank,
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.onPrimaryContainer),
                ) {
                    Text("选择题库")
                    Icon(Icons.Rounded.ExpandMore, null, Modifier.size(20.dp))
                }
            }
            if (count > 0) {
                LinearProgressIndicator(
                    progress = questionProgress(index, count),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).height(5.dp).clip(CircleShape),
                    color = colors.primary,
                    trackColor = colors.onPrimaryContainer.copy(alpha = 0.12f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    when {
                        !hasQuestions -> "此题库还没有题目"
                        count == 0 -> "当前筛选暂无题目"
                        else -> "第 ${(index + 1).coerceAtMost(count)} / $count 题"
                    },
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Button(
                    onClick = if (hasQuestions) onContinue else onImport,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Text(when {
                        !hasQuestions -> "去导入"
                        count == 0 -> "调整筛选"
                        else -> "继续学习"
                    })
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun StudyMetric(label: String, value: String, modifier: Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        MotionStatistic(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(
            label, style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
internal fun SectionTitle(
    title: String,
    trailing: String? = null,
    onTrailingClick: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        if (trailing != null) {
            Text(
                trailing,
                modifier = if (onTrailingClick != null) {
                    Modifier.clickable(onClick = onTrailingClick)
                } else {
                    Modifier
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
