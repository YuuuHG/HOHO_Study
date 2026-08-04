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
import com.example.ui.dialogs.PracticeCategoryDialog
import com.example.ui.dialogs.RestartPracticeDialog
import com.example.ui.theme.ThemeMode
import com.example.ui.viewmodel.ExamState
import com.example.domain.PracticeOrder
import com.example.ui.viewmodel.QuizTab
import com.example.ui.viewmodel.QuizViewModel
import java.text.SimpleDateFormat
import java.util.Calendar

@Composable
internal fun PracticeScreen(viewModel: QuizViewModel) {
    val questions by viewModel.filteredQuestions.collectAsStateWithLifecycle()
    val currentIndex by viewModel.currentPracticeIndex.collectAsStateWithLifecycle()
    val selectedBank by viewModel.selectedBank.collectAsStateWithLifecycle()
    val categories by viewModel.allCategoriesFiltered.collectAsStateWithLifecycle()
    val selectedCategories by viewModel.selectedCategories.collectAsStateWithLifecycle()
    val errorsOnly by viewModel.practiceErrorsOnly.collectAsStateWithLifecycle()
    val practiceOrder by viewModel.practiceOrder.collectAsStateWithLifecycle()
    val question = questions.getOrNull(currentIndex.coerceAtMost((questions.size - 1).coerceAtLeast(0)))
    var showCategoryDialog by remember { mutableStateOf(false) }
    var showRestartDialog by remember { mutableStateOf(false) }
    var practiceRoundKey by rememberSaveable { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = 18.dp,
                top = 10.dp,
                end = 18.dp,
                bottom = FloatingTabBarClearance,
            ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("练习", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(
                    selectedBank,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            FilledTonalButton(onClick = { showCategoryDialog = true }) {
                Icon(Icons.Rounded.Tune, null)
                Spacer(Modifier.width(6.dp))
                Text(if (selectedCategories.isEmpty()) "分类" else "${selectedCategories.size} 个分类")
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            FilterChip(
                selected = practiceOrder == PracticeOrder.SEQUENTIAL,
                onClick = { viewModel.setPracticeOrder(PracticeOrder.SEQUENTIAL) },
                label = {
                    Text(
                        "顺序练习",
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                },
                modifier = Modifier.weight(1f),
            )
            FilterChip(
                selected = practiceOrder == PracticeOrder.RANDOM,
                onClick = { viewModel.setPracticeOrder(PracticeOrder.RANDOM) },
                label = {
                    Text(
                        "随机练习",
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                },
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (errorsOnly) {
                FilledTonalButton(
                    onClick = viewModel::exitErrorPractice,
                    shape = InnerShape,
                ) {
                    Icon(Icons.Rounded.Close, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("错题专项 · ${questions.size} 道")
                }
            } else {
                Text(
                    "当前题组 · ${questions.size} 道",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = { showRestartDialog = true }) {
                Icon(Icons.Rounded.RestartAlt, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(5.dp))
                Text("重新开始")
            }
        }

        if (question == null) {
            EmptyState(
                emoji = "🦦",
                title = if (errorsOnly) "当前题库还没有错题" else "这个筛选下还没有题目",
                subtitle = if (errorsOnly) {
                    "先去完成一些练习，答错的题会自动加入错题专项。"
                } else {
                    "换个分类，或在设置里导入题库。"
                },
            )
        } else {
            QuestionPracticeContent(
                modifier = Modifier.weight(1f),
                roundKey = practiceRoundKey * 2 + if (errorsOnly) 1 else 0,
                question = question,
                index = currentIndex,
                total = questions.size,
                onPrevious = viewModel::prevPracticeQuestion,
                onNext = viewModel::nextPracticeQuestion,
                onSubmit = { viewModel.submitPracticeAnswer(question, it) },
                onFavorite = { viewModel.toggleFavorite(question) },
                onUpdate = viewModel::updateQuestion,
                onDelete = { viewModel.deleteQuestion(question) },
            )
        }
    }

    if (showCategoryDialog) {
        PracticeCategoryDialog(
            categories = categories,
            selectedCategories = selectedCategories,
            onToggle = viewModel::toggleCategory,
            onClear = viewModel::clearCategories,
            onDismiss = { showCategoryDialog = false },
        )
    }
    if (showRestartDialog) {
        RestartPracticeDialog(
            order = practiceOrder,
            onConfirm = {
                if (practiceOrder == PracticeOrder.RANDOM) viewModel.reshufflePractice()
                else viewModel.restartPracticeRound()
                practiceRoundKey++
                showRestartDialog = false
            },
            onDismiss = { showRestartDialog = false },
        )
    }
}

@Composable
internal fun QuestionPracticeContent(
    modifier: Modifier = Modifier,
    roundKey: Int,
    question: Question,
    index: Int,
    total: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSubmit: (List<String>) -> Unit,
    onFavorite: () -> Unit,
    onUpdate: (Question) -> Unit,
    onDelete: () -> Unit,
) {
    var selected by remember(question.id, roundKey) { mutableStateOf(setOf<String>()) }
    var submitted by remember(question.id, roundKey) { mutableStateOf(false) }
    var showEdit by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var showFullQuestion by remember(question.id, roundKey) { mutableStateOf(false) }
    var showFullExplanation by remember(question.id, roundKey) { mutableStateOf(false) }
    val isMultiple = question.type == "multiple"
    val correct = submitted && question.isAnswerCorrect(selected.toList())
    val options = remember(question.id, question.optionsRaw) { question.getOptionsList() }
    val optionsScrollState = rememberScrollState()
    LaunchedEffect(question.id, roundKey) {
        optionsScrollState.scrollTo(0)
    }
    val correctAnswerLabel = remember(question.id, question.correctAnswer, question.optionsRaw) {
        if (question.type == "multiple") {
            question.correctAnswer.uppercase()
        } else {
            val answerIndex = options.indexOf(question.correctAnswer)
            if (answerIndex >= 0) ('A' + answerIndex).toString() else question.correctAnswer
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(question.id) {
                var drag = 0f
                detectHorizontalDragGestures(
                    onDragStart = { drag = 0f },
                    onHorizontalDrag = { _, amount -> drag += amount },
                    onDragEnd = {
                        if (drag < -90f) onNext()
                        if (drag > 90f) onPrevious()
                    },
                )
            },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "第 ${index + 1} / $total 题",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row {
                IconButton(onClick = onFavorite, modifier = Modifier.size(38.dp)) {
                    Icon(
                        if (question.isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = "收藏题目",
                        tint = if (question.isFavorite) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = { showEdit = true }, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Rounded.Edit, contentDescription = "编辑题目")
                }
                IconButton(onClick = { showDelete = true }, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除题目")
                }
            }
        }

        LinearProgressIndicator(
            progress = { (index + 1).toFloat() / total.coerceAtLeast(1) },
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(CircleShape),
        )

        HohoGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showFullQuestion = true },
            shape = OuterShape,
        ) {
            Row(
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 13.dp)
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            when (question.type) {
                                "multiple" -> "多选题"
                                "true_false" -> "判断题"
                                else -> "单选题"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            "·  ${question.category}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (question.needsReview) {
                            Text(
                                "待核对",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                    Text(
                        question.text,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(optionsScrollState),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            options.forEachIndexed { optionIndex, option ->
                QuestionOption(
                    letter = ('A' + optionIndex).toString(),
                    option = option,
                    question = question,
                    selected = option in selected,
                    submitted = submitted,
                    onClick = {
                        if (submitted) return@QuestionOption
                        if (isMultiple) {
                            selected = if (option in selected) selected - option else selected + option
                        } else {
                            selected = setOf(option)
                            submitted = true
                            onSubmit(selected.toList())
                        }
                    },
                )
            }
        }

        if (isMultiple && !submitted) {
            Button(
                onClick = {
                    submitted = true
                    onSubmit(selected.toList())
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = selected.isNotEmpty(),
                shape = InnerShape,
            ) {
                Text("确认答案")
            }
        }

        if (submitted) {
            Surface(
                shape = OuterShape,
                color = if (correct) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.errorContainer
                },
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            if (correct) "回答正确" else "回答错误 · 正确答案 $correctAnswerLabel",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (correct) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.error,
                        )
                        if (question.explanation.length > 46) {
                            TextButton(onClick = { showFullExplanation = true }) {
                                Text("完整解析")
                            }
                        }
                    }
                    Text(
                        question.explanation.ifBlank { "这道题暂时没有解析。" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedButton(
                onClick = onPrevious,
                modifier = Modifier.weight(1f),
                shape = InnerShape,
            ) {
                Icon(Icons.Rounded.ChevronLeft, null)
                Text("上一题")
            }
            Button(
                onClick = onNext,
                modifier = Modifier.weight(1f),
                shape = InnerShape,
            ) {
                Text(if (index == total - 1) "完成本轮" else "下一题")
                Icon(Icons.Rounded.ChevronRight, null)
            }
        }
    }

    if (showFullQuestion) {
        AlertDialog(
            onDismissRequest = { showFullQuestion = false },
            title = { Text("题目全文") },
            text = {
                Text(
                    question.text,
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                )
            },
            confirmButton = {
                TextButton(onClick = { showFullQuestion = false }) { Text("知道了") }
            },
        )
    }
    if (showFullExplanation) {
        AlertDialog(
            onDismissRequest = { showFullExplanation = false },
            title = { Text("完整解析") },
            text = {
                Text(
                    question.explanation.ifBlank { "这道题暂时没有解析。" },
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                )
            },
            confirmButton = {
                TextButton(onClick = { showFullExplanation = false }) { Text("知道了") }
            },
        )
    }
    if (showEdit) {
        EditQuestionDialog(
            question = question,
            onDismiss = { showEdit = false },
            onSave = {
                onUpdate(it)
                showEdit = false
            },
        )
    }
    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text("删除这道题？") },
            text = { Text("删除后无法从错题和收藏记录中恢复。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete()
                        showDelete = false
                    }
                ) { Text("删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDelete = false }) { Text("取消") }
            },
        )
    }
}

@Composable
internal fun QuestionOption(
    modifier: Modifier = Modifier,
    letter: String,
    option: String,
    question: Question,
    selected: Boolean,
    submitted: Boolean,
    onClick: () -> Unit,
) {
    val correctOptions = remember(question.id) {
        if (question.type == "multiple") {
            question.correctAnswer.uppercase().mapNotNull { letterChar ->
                question.getOptionsList().getOrNull(letterChar - 'A')
            }.toSet()
        } else {
            setOf(question.correctAnswer)
        }
    }
    val containerColor by animateColorAsState(
        targetValue = when {
            submitted && option in correctOptions -> MaterialTheme.colorScheme.primaryContainer
            submitted && selected -> MaterialTheme.colorScheme.errorContainer
            selected -> MaterialTheme.colorScheme.secondaryContainer
            else -> MaterialTheme.colorScheme.surface
        },
        label = "answer option color",
    )
    val markerColor = when {
        submitted && option in correctOptions -> MaterialTheme.colorScheme.primary
        submitted && selected -> MaterialTheme.colorScheme.error
        selected -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val markerContentColor = if (selected || (submitted && option in correctOptions)) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                if (selected || (submitted && option in correctOptions)) 7.dp else 3.dp,
                InnerShape,
                ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.20f),
            )
            .clip(InnerShape)
            .background(containerColor)
            .border(
                1.dp,
                when {
                    submitted && option in correctOptions ->
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)
                    submitted && selected ->
                        MaterialTheme.colorScheme.error.copy(alpha = 0.42f)
                    selected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.32f)
                    else -> Color.White.copy(alpha = 0.38f)
                },
                InnerShape,
            )
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                modifier = Modifier.size(30.dp),
                shape = CircleShape,
                color = markerColor,
                contentColor = markerContentColor,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        letter,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Text(
                option,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
            )
            if (submitted && option in correctOptions) {
                Icon(
                    Icons.Rounded.CheckCircle,
                    null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            } else if (submitted && selected) {
                Icon(
                    Icons.Rounded.Close,
                    null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
internal fun EditQuestionDialog(
    question: Question,
    onDismiss: () -> Unit,
    onSave: (Question) -> Unit,
) {
    var text by remember { mutableStateOf(question.text) }
    var explanation by remember { mutableStateOf(question.explanation) }
    var category by remember { mutableStateOf(question.category) }
    val originalOptions = remember(question.id, question.optionsRaw) {
        question.getOptionsList()
    }
    var optionDrafts by remember(question.id, question.optionsRaw) {
        mutableStateOf(originalOptions)
    }
    val optionsValid = optionDrafts.isNotEmpty() &&
        optionDrafts.all { it.isNotBlank() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("编辑题目") },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("题干") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("分类") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    "选项文字",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                optionDrafts.forEachIndexed { index, option ->
                    OutlinedTextField(
                        value = option,
                        onValueChange = { updated ->
                            optionDrafts = optionDrafts.toMutableList().also {
                                it[index] = updated
                            }
                        },
                        label = { Text("选项 ${'A' + index}") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 1,
                        maxLines = 4,
                    )
                }
                OutlinedTextField(
                    value = explanation,
                    onValueChange = { explanation = it },
                    label = { Text("解析") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                )
                Text(
                    "题型、选项顺序和永久编号保持不变；修改正确选项文字时，正确答案会同步更新。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = text.isNotBlank() && optionsValid,
                onClick = {
                    val cleanedOptions = optionDrafts.map { it.trim() }
                    val originalCorrectIndex = originalOptions.indexOf(
                        question.correctAnswer
                    )
                    val updatedCorrectAnswer = if (
                        question.type != "multiple" &&
                        originalCorrectIndex in cleanedOptions.indices
                    ) {
                        cleanedOptions[originalCorrectIndex]
                    } else {
                        question.correctAnswer
                    }
                    onSave(
                        question.copy(
                            text = text.trim(),
                            optionsRaw = cleanedOptions.joinToString("///"),
                            correctAnswer = updatedCorrectAnswer,
                            category = category.trim().ifBlank { "未分类" },
                            explanation = explanation.trim(),
                        )
                    )
                },
            ) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}
