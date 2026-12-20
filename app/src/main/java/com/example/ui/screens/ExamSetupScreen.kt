package com.example.ui.screens
import com.example.ui.motion.Button
import com.example.ui.motion.IconButton

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.formatPoints
import com.example.domain.ExamPlan
import com.example.domain.ExamSection
import com.example.domain.ExamType
import com.example.domain.parsePoints
import com.example.ui.viewmodel.QuizViewModel

@Composable
internal fun ExamSetupScreen(viewModel: QuizViewModel) {
    val bank by viewModel.selectedBank.collectAsStateWithLifecycle()
    val questions by viewModel.currentBankQuestions.collectAsStateWithLifecycle()
    val inventory = remember(bank, questions) {
        ExamPlan.pools(bank, questions).mapValues { it.value.size }
    }
    if (ExamType.entries.none { inventory.containsKey(it.key) }) {
        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            ScreenHeader("模拟考试", bank)
            Text("当前题库暂无可判分的题目，请先切换题库或导入题目。")
        }
    } else {
        ExamSetupForm(bank, inventory, viewModel.lastExamPlan(bank), viewModel::startMockExam)
    }
}

private data class Draft(val enabled: Boolean, val count: String, val points: String)

private val draftsSaver = listSaver<List<Draft>, String>(
    save = { rows -> rows.flatMap { listOf(it.enabled.toString(), it.count, it.points) } },
    restore = { values -> values.chunked(3).map { Draft(it[0].toBoolean(), it[1], it[2]) } },
)

@Composable
internal fun ExamSetupForm(
    bank: String,
    inventory: Map<String, Int>,
    previous: ExamPlan?,
    onStart: (ExamPlan) -> Boolean,
) {
    var drafts by rememberSaveable(bank, stateSaver = draftsSaver) {
        mutableStateOf(ExamType.entries.map { type ->
            val available = inventory[type.key] ?: 0
            val last = previous?.sections?.firstOrNull { it.type == type }
            Draft(
                enabled = available > 0 && (previous == null || last != null),
                count = minOf(last?.count ?: type.defaultCount, available).toString(),
                points = last?.let { formatPoints(it.pointsHundredths.toLong()) } ?: type.defaultPoints,
            )
        })
    }
    var duration by rememberSaveable(bank) { mutableStateOf((previous?.minutes ?: 120).toString()) }
    var startFailed by remember(bank, drafts, duration) { mutableStateOf(false) }
    val minutes = duration.toIntOrNull() ?: 0
    val sections = ExamType.entries.mapIndexedNotNull { index, type ->
        val draft = drafts[index]
        if (!draft.enabled || (inventory[type.key] ?: 0) == 0 || draft.count.toIntOrNull() == 0) null
        else ExamSection(type, draft.count.toIntOrNull() ?: -1, parsePoints(draft.points) ?: 0)
    }
    val badCounts = sections.any { it.count !in 1..(inventory[it.type.key] ?: 0) }
    val badScores = sections.any { it.pointsHundredths == 0 }
    val plan = ExamPlan(bank, sections, minutes)
    val valid = !badCounts && !badScores && sections.isNotEmpty() && minutes in 1..180
    val focus = LocalFocusManager.current
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxSize().imePadding().padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState())
            .padding(top = 12.dp, bottom = FloatingTabBarClearance),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader("模拟考试", "$bank · 随机抽题")
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val compact = maxWidth < 326.dp || LocalDensity.current.fontScale > 1.1f
            val countWidth = if (compact) 154.dp else 156.dp
            val scoreWidth = if (compact) 96.dp else 76.dp
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!compact) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ColumnLabel("题型", Modifier.weight(1f), TextAlign.Start)
                        ColumnLabel("题量", Modifier.width(countWidth))
                        ColumnLabel("每题分值", Modifier.width(scoreWidth))
                    }
                }
                ExamType.entries.forEachIndexed { index, type ->
                    val draft = drafts[index]
                    fun change(next: Draft) {
                        drafts = drafts.toMutableList().also { it[index] = next }
                    }
                    val stock = inventory[type.key] ?: 0
                    val enabled = draft.enabled && stock > 0
                    val count = draft.count.toIntOrNull() ?: -1
                    val countError = enabled && count !in 0..stock
                    val scoreError = enabled && count > 0 && parsePoints(draft.points) == null
                    @Composable fun Choice(modifier: Modifier) {
                        Row(
                            modifier.heightIn(min = 48.dp).clip(InnerShape)
                                .toggleable(enabled, enabled = stock > 0, role = Role.Checkbox) {
                                    change(draft.copy(enabled = it))
                                },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Checkbox(checked = enabled, enabled = stock > 0, onCheckedChange = null)
                            Column {
                                Text(type.title, style = MaterialTheme.typography.titleSmall)
                                Text("可选 $stock", color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    if (compact) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Choice(Modifier.weight(1f))
                            ColumnLabel("题量", Modifier.padding(horizontal = 8.dp))
                            ColumnLabel("每题分值", Modifier.width(scoreWidth))
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = if (compact) 48.dp else 64.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (!compact) Choice(Modifier.weight(1f))
                        NumberStepper(type.title + "题量", draft.count, 0, stock, enabled, countError,
                            if (compact) Modifier.weight(1f) else Modifier.width(countWidth)
                        ) { change(draft.copy(count = it)) }
                        NumberBox(
                            title = type.title + "每题分值", text = draft.points, enabled = enabled,
                            invalid = scoreError, decimal = true, modifier = Modifier.width(scoreWidth),
                        ) { change(draft.copy(points = it)) }
                    }
                    if (countError) InputError("${type.title}可输入 0～$stock 题")
                    if (scoreError) InputError("每题 0.01～999.99 分，最多两位小数")
                    HorizontalDivider(color = colors.outlineVariant)
                }
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 60.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("考试时长", style = MaterialTheme.typography.titleSmall)
                        Text("1～180 分钟", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                    NumberStepper("考试时长", duration, 1, 180, true, minutes !in 1..180,
                        Modifier.width(countWidth)) { duration = it }
                }
                if (minutes !in 1..180) InputError("请输入 1～180 分钟")
            }
        }
        Surface(
            color = colors.primaryContainer, contentColor = colors.onPrimaryContainer,
            shape = MaterialTheme.shapes.large,
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val count = if (badCounts) "—" else plan.count.toString()
                val points = if (badCounts || badScores) "—" else formatPoints(plan.totalHundredths)
                MotionStatistic("共 $count 题 · 总分 $points 分", style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold)
                Text(
                    if (sections.isEmpty()) "请至少选择一种题型并设置题量" else "题目随机抽取，到时自动交卷",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        if (startFailed) InputError("题库已变化，请核对各题型数量后重试")
        Button(
            onClick = {
                focus.clearFocus()
                startFailed = !onStart(plan)
            },
            enabled = valid,
            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
        ) {
            Text("开始考试", style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun ColumnLabel(label: String, modifier: Modifier, align: TextAlign = TextAlign.Center) {
    Text(label, modifier, color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.labelLarge, textAlign = align)
}

@Composable
private fun InputError(message: String) {
    Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun NumberStepper(
    label: String, value: String, minimum: Int, maximum: Int, enabled: Boolean, invalid: Boolean,
    modifier: Modifier, onEdit: (String) -> Unit,
) {
    val number = value.toIntOrNull()
    val focus = LocalFocusManager.current
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        IconButton(
            onClick = {
                focus.clearFocus()
                onEdit(((number ?: minimum) - 1).coerceIn(minimum, maximum).toString())
            }, enabled = enabled && number != null && number > minimum,
        ) {
            Icon(Icons.Rounded.Remove, "减少$label", Modifier.size(20.dp))
        }
        NumberBox(label, value, enabled, invalid, false, Modifier.weight(1f), onEdit)
        IconButton(
            onClick = {
                focus.clearFocus()
                onEdit(((number ?: 0) + 1).coerceIn(minimum, maximum).toString())
            }, enabled = enabled && (number ?: 0) < maximum,
        ) {
            Icon(Icons.Rounded.Add, "增加$label", Modifier.size(20.dp))
        }
    }
}

@Composable
private fun NumberBox(
    title: String, text: String, enabled: Boolean, invalid: Boolean,
    decimal: Boolean, modifier: Modifier, onEdit: (String) -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val colors = MaterialTheme.colorScheme
    val outline = when {
        invalid -> colors.error
        focused -> colors.primary
        else -> colors.outlineVariant
    }
    val shape = RoundedCornerShape(12.dp)
    BasicTextField(
        value = text,
        onValueChange = { raw ->
            val next = raw.replace(',', '.').replace('。', '.')
            if (next.length <= 9 && next.all { it in '0'..'9' || decimal && it == '.' }) onEdit(next)
        },
        modifier = modifier.heightIn(min = 48.dp).semantics { contentDescription = title }
            .onFocusChanged { focused = it.isFocused }
            .background(colors.surface, shape).border(if (focused) 2.dp else 1.dp, outline, shape),
        enabled = enabled,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(
            fontWeight = FontWeight.Medium, textAlign = TextAlign.Center,
            color = if (enabled) colors.onSurface else colors.onSurfaceVariant.copy(alpha = 0.6f),
            fontFeatureSettings = "tnum",
        ),
        cursorBrush = SolidColor(colors.primary),
        keyboardOptions = KeyboardOptions(
            keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
        decorationBox = { field -> Box(Modifier.padding(horizontal = 4.dp), contentAlignment = Alignment.Center) { field() } },
    )
}
