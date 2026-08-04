package com.example.ui.screens

import android.Manifest
import android.app.TimePickerDialog
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.core.content.ContextCompat
import com.example.data.model.ExamQuestionSnapshot
import com.example.data.model.MockExamResult
import com.example.data.model.Question
import com.example.data.model.StudyDay
import com.example.reminder.ReminderScheduler
import com.example.ui.theme.ThemeMode
import com.example.ui.viewmodel.ExamState
import com.example.ui.viewmodel.QuizTab
import com.example.ui.viewmodel.QuizViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
internal fun HomeScreen(viewModel: QuizViewModel) {
    val bankQuestions by viewModel.currentBankQuestions.collectAsStateWithLifecycle()
    val selectedBank by viewModel.selectedBank.collectAsStateWithLifecycle()
    val currentIndex by viewModel.currentPracticeIndex.collectAsStateWithLifecycle()
    val examResults by viewModel.mockExamResultsFiltered.collectAsStateWithLifecycle()
    val studyDays by viewModel.studyDaysFiltered.collectAsStateWithLifecycle()
    val answered = bankQuestions.sumOf { it.answeredCount }
    val correct = bankQuestions.sumOf { it.correctCount }
    val accuracy = if (answered == 0) 0 else correct * 100 / answered
    val todayKey = remember {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }
    val todayCount = studyDays.firstOrNull { it.dateKey == todayKey }?.answeredCount ?: 0
    var showExamHistory by rememberSaveable { mutableStateOf(false) }
    var showResetExamHistory by rememberSaveable { mutableStateOf(false) }
    var selectedExamId by rememberSaveable { mutableStateOf<Int?>(null) }
    var showAllStatistics by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp, 18.dp, 20.dp, 124.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = "HOHO",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "好好刷题，慢慢变强",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    modifier = Modifier.size(58.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("🦦", fontSize = 31.sp)
                    }
                }
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(3.dp, OuterShape, ambientColor = Color(0x2A0F172A))
                    .clip(OuterShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .border(1.dp, MaterialTheme.colorScheme.primary, OuterShape),
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        text = "继续上次练习",
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f),
                    )
                    Text(
                        text = selectedBank,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    val total = bankQuestions.size.coerceAtLeast(1)
                    LinearProgressIndicator(
                        progress = { currentIndex.toFloat() / total },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                        color = MaterialTheme.colorScheme.onPrimary,
                        trackColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.24f),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "上次做到第 ${currentIndex + 1} 题",
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        FilledTonalButton(
                            onClick = { viewModel.selectTab(QuizTab.PRACTICE) },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.onPrimary,
                                contentColor = MaterialTheme.colorScheme.primary,
                            ),
                        ) {
                            Text("继续")
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, null)
                        }
                    }
                }
            }
        }

        item {
            SectionTitle(
                title = "今日概览",
                trailing = "查看全部统计",
                onTrailingClick = { showAllStatistics = true },
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("今日题量", todayCount.toString(), "题", Modifier.weight(1f))
                StatCard("累计答题", answered.toString(), "次", Modifier.weight(1f))
                StatCard("正确率", accuracy.toString(), "%", Modifier.weight(1f))
            }
        }

        item {
            MonthlyStudyCalendar(
                studyDays = studyDays,
                bank = selectedBank,
            )
        }

        item {
            HohoGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showExamHistory = true },
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("本题库学习情况", fontWeight = FontWeight.SemiBold)
                            Text(
                                "$selectedBank · ${bankQuestions.size} 道题",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            Icons.Rounded.BarChart,
                            null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    HorizontalDivider()
                    Text(
                        if (examResults.isEmpty()) {
                            "完成第一次模拟考试后，这里会显示成绩趋势。"
                        } else {
                            "最近考试 ${examResults.first().correctAnswers * 100 / examResults.first().totalQuestions.coerceAtLeast(1)} 分 · 共 ${examResults.size} 次"
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "查看全部考试记录",
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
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
                            val score = result.correctAnswers * 100 /
                                result.totalQuestions.coerceAtLeast(1)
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
                                                "$score 分",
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
    val score = result.correctAnswers * 100 / result.totalQuestions.coerceAtLeast(1)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("考试回看 · $score 分")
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
                                "答对 ${result.correctAnswers} · 答错 $wrong · 未答 $unanswered · 共 ${result.totalQuestions} 题"
                            )
                            Text(
                                "用时 ${formatTime(result.durationSeconds)} · 正确率 $score%",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                examEncouragement(score),
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
                if (snapshots.isEmpty()) {
                    item {
                        Text(
                            "这条记录由旧版本创建，只保存了成绩总览。升级到 v0.1.6 后产生的新考试会完整保存题目、作答和解析。",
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
                                label = { Text("错题 ${snapshots.count { !it.isCorrect }}") },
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
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(statusText, color = statusColor, fontWeight = FontWeight.SemiBold)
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
                Text(
                    "解析：${snapshot.explanation}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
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
    todayCount: Int,
    onDismiss: () -> Unit,
) {
    val totalAnswered = questions.sumOf { it.answeredCount }
    val totalCorrect = questions.sumOf { it.correctCount }
    val accuracy = if (totalAnswered == 0) 0 else totalCorrect * 100 / totalAnswered
    val monthKey = remember {
        SimpleDateFormat("yyyy-MM", Locale.US).format(Date())
    }
    val monthCount = studyDays.filter { it.dateKey.startsWith(monthKey) }
        .sumOf { it.answeredCount }
    val activeDays = studyDays.count { it.answeredCount > 0 }
    val errorCount = questions.count { it.isError }
    val favoriteCount = questions.count { it.isFavorite }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("全部学习统计")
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
                    "累计答题" to "$totalAnswered 次",
                    "累计正确率" to "$accuracy%",
                    "学习天数" to "$activeDays 天",
                    "模拟考试" to "${examResults.size} 次",
                    "历史错题" to "$errorCount 道",
                    "收藏题目" to "$favoriteCount 道",
                )
                items(rows) { (label, value) ->
                    Card(shape = InnerShape) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(15.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(value, fontWeight = FontWeight.Bold)
                        }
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
internal fun StatCard(
    label: String,
    value: String,
    unit: String,
    modifier: Modifier = Modifier,
) {
    HohoGlassInnerSurface(modifier = modifier) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    value,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    unit,
                    modifier = Modifier.padding(bottom = 2.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
internal fun MonthlyStudyCalendar(
    studyDays: List<StudyDay>,
    bank: String,
) {
    var monthOffset by rememberSaveable { mutableIntStateOf(0) }
    val month = remember(monthOffset) {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, monthOffset)
        }
    }
    val year = month.get(Calendar.YEAR)
    val monthNumber = month.get(Calendar.MONTH) + 1
    val daysInMonth = month.getActualMaximum(Calendar.DAY_OF_MONTH)
    val firstDayOffset = (month.get(Calendar.DAY_OF_WEEK) + 5) % 7
    val monthPrefix = String.format(Locale.US, "%04d-%02d", year, monthNumber)
    val dayData = remember(studyDays, monthPrefix) {
        studyDays
            .filter { it.dateKey.startsWith(monthPrefix) }
            .associateBy { it.dateKey }
    }
    val monthlyAnswered = dayData.values.sumOf { it.answeredCount }
    val activeDays = dayData.values.count { it.answeredCount > 0 || it.examCount > 0 }
    val monthlyExams = dayData.values.sumOf { it.examCount }
    val todayKey = remember {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }
    val weeks = ((firstDayOffset + daysInMonth + 6) / 7).coerceAtLeast(5)

    HohoGlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 17.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("本月学习", fontWeight = FontWeight.SemiBold)
                    Text(
                        bank,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { monthOffset-- },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "上个月")
                    }
                    Text(
                        "$year 年 $monthNumber 月",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    IconButton(
                        onClick = { monthOffset++ },
                        modifier = Modifier.size(36.dp),
                        enabled = monthOffset < 0,
                    ) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "下个月")
                    }
                }
            }

            Surface(
                shape = InnerShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        "本月 $monthlyAnswered 题",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        "学习 $activeDays 天 · 考试 $monthlyExams 次",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("一", "二", "三", "四", "五", "六", "日").forEach { weekday ->
                    Text(
                        weekday,
                        modifier = Modifier.weight(1f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                repeat(weeks) { week ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        repeat(7) { weekday ->
                            val day = week * 7 + weekday - firstDayOffset + 1
                            if (day !in 1..daysInMonth) {
                                Spacer(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp),
                                )
                            } else {
                                val dateKey =
                                    String.format(Locale.US, "%s-%02d", monthPrefix, day)
                                val answeredCount = dayData[dateKey]?.answeredCount ?: 0
                                CalendarDayCell(
                                    day = day,
                                    answeredCount = answeredCount,
                                    isToday = dateKey == todayKey,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CalendarDayCell(
    day: Int,
    answeredCount: Int,
    isToday: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.height(44.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        Surface(
            modifier = Modifier.size(27.dp),
            shape = CircleShape,
            color = when {
                isToday -> MaterialTheme.colorScheme.primary
                answeredCount > 0 -> MaterialTheme.colorScheme.primaryContainer
                else -> Color.Transparent
            },
            contentColor = when {
                isToday -> MaterialTheme.colorScheme.onPrimary
                answeredCount > 0 -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.onSurface
            },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    day.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isToday || answeredCount > 0) {
                        FontWeight.Bold
                    } else {
                        FontWeight.Normal
                    },
                )
            }
        }
        if (answeredCount > 0) {
            Text(
                "$answeredCount 题",
                fontSize = 9.sp,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
            )
        }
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
