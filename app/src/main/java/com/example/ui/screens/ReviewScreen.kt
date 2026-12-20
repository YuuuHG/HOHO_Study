package com.example.ui.screens
import com.example.ui.motion.Button
import com.example.ui.motion.TextButton
import com.example.ui.motion.OutlinedButton
import com.example.ui.motion.IconButton
import com.example.ui.motion.AlertDialog

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Question
import com.example.domain.ReviewQuestions
import com.example.domain.ReviewScope
import com.example.ui.viewmodel.QuizViewModel

@Composable
internal fun ReviewScreen(viewModel: QuizViewModel) {
    val bank by viewModel.selectedBank.collectAsStateWithLifecycle()
    val questions by viewModel.currentBankQuestions.collectAsStateWithLifecycle()
    // A bank switch can deliver the new name before the new Room result.
    val source = remember(questions, bank) {
        questions.filter { it.bank == bank && (it.isError || it.isFavorite) }
    }
    key(bank) {
        ReviewContent(
            bank = bank,
            source = source,
            onSubmit = viewModel::submitReviewAnswer,
            onResetErrors = viewModel::resetErrorProgress,
            onResetFavorites = viewModel::resetFavorites,
        )
    }
}

@Composable
internal fun ReviewContent(
    bank: String,
    source: List<Question>,
    onSubmit: (Question, List<String>) -> Unit,
    onResetErrors: () -> Unit,
    onResetFavorites: () -> Unit,
) {
    var scope by rememberSaveable { mutableStateOf(ReviewScope.PENDING) }
    var frequentFirst by rememberSaveable { mutableStateOf(false) }
    var searching by rememberSaveable { mutableStateOf(false) }
    var focusSearch by remember { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var showReset by rememberSaveable { mutableStateOf(false) }
    val favorites = scope == ReviewScope.FAVORITES
    val highFrequency = !favorites && frequentFirst
    val counts = remember(source) {
        val errors = source.count { it.isError }
        val mastered = source.count { it.isError && it.isMastered }
        mapOf(
            ReviewScope.PENDING to errors - mastered,
            ReviewScope.MASTERED to mastered,
            ReviewScope.ALL_ERRORS to errors,
            ReviewScope.FAVORITES to source.count { it.isFavorite },
        )
    }
    val questions = remember(source, scope, query, highFrequency) {
        ReviewQuestions.queue(source, scope, query, highFrequency)
    }
    // Keep each tab's viewport even when the detail screen replaces the entire list.
    val pendingState = rememberLazyListState()
    val masteredState = rememberLazyListState()
    val errorsState = rememberLazyListState()
    val favoritesState = rememberLazyListState()
    val searchState = rememberLazyListState()
    val listState = if (query.isNotBlank()) searchState else when (scope) {
        ReviewScope.PENDING -> pendingState
        ReviewScope.MASTERED -> masteredState
        ReviewScope.ALL_ERRORS -> errorsState
        ReviewScope.FAVORITES -> favoritesState
    }
    var reviewIds by rememberSaveable { mutableStateOf(emptyList<Int>()) }
    var reviewIndex by rememberSaveable { mutableIntStateOf(0) }
    val focus = LocalFocusManager.current
    fun startAt(index: Int) {
        focus.clearFocus()
        // Freeze IDs so a correct answer in 待巩固 does not remove the current item mid-review.
        reviewIds = questions.map { it.id }
        reviewIndex = index
    }
    fun closeReview() { reviewIds = emptyList() }
    if (reviewIds.isNotEmpty()) {
        val question = source.firstOrNull { it.id == reviewIds.getOrNull(reviewIndex) }
        if (question != null) {
            val answerStates = rememberSaveableStateHolder()
            answerStates.SaveableStateProvider(question.id) {
                ReviewQuestionScreen(
                    question = question,
                    index = reviewIndex,
                    total = reviewIds.size,
                    title = if (favorites) "收藏回顾" else "错题回顾",
                    onBack = ::closeReview,
                    onPrevious = { reviewIndex = (reviewIndex - 1).coerceAtLeast(0) },
                    onNext = { reviewIndex = (reviewIndex + 1).coerceAtMost(reviewIds.lastIndex) },
                    onSubmit = { onSubmit(question, it) },
                    frequentFirst = highFrequency,
                )
            }
        } else {
            BackHandler(onBack = ::closeReview)
            Column(Modifier.fillMaxSize().padding(16.dp)) {
                Text("这道题不在当前列表中。")
                TextButton(onClick = ::closeReview) { Text("返回复习列表") }
            }
        }
        return
    }

    fun closeSearch() {
        focus.clearFocus()
        searching = false
        query = ""
    }
    BackHandler(enabled = searching, onBack = ::closeSearch)
    Column(
        modifier = Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp, top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (searching) {
            ReviewSearch(
                query = query,
                onQuery = {
                    query = it
                    searchState.requestScrollToItem(0)
                },
                onClose = ::closeSearch,
                requestFocus = focusSearch,
                onFocused = { focusSearch = false },
            )
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { ScreenHeader("复习", bank) }
                IconButton(onClick = {
                    searching = true
                    focusSearch = true
                }) {
                    Icon(Icons.Rounded.Search, contentDescription = "搜索复习题目")
                }
                OutlinedButton(
                    onClick = { showReset = true },
                    enabled = counts.getValue(if (favorites) scope else ReviewScope.ALL_ERRORS) > 0,
                    contentPadding = PaddingValues(horizontal = 12.dp),
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (favorites) "重置收藏" else "重置错题", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        TabRow(
            selectedTabIndex = scope.ordinal,
            containerColor = Color.Transparent,
            divider = { HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant) },
        ) {
            ReviewScope.entries.forEach { tab ->
                Tab(
                    selected = scope == tab,
                    onClick = {
                        if (scope != tab && query.isNotBlank()) searchState.requestScrollToItem(0)
                        scope = tab
                        focus.clearFocus()
                    },
                    selectedContentColor = MaterialTheme.colorScheme.primary,
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ) {
                    Text(
                        counts.getValue(tab).toString(),
                        modifier = Modifier.padding(top = 4.dp),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        when (tab) {
                            ReviewScope.PENDING -> "待巩固"
                            ReviewScope.MASTERED -> "已掌握"
                            ReviewScope.ALL_ERRORS -> "全部错题"
                            ReviewScope.FAVORITES -> "收藏"
                        },
                        modifier = Modifier.padding(bottom = 10.dp),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth().imePadding(),
            contentPadding = PaddingValues(bottom = FloatingTabBarClearance),
        ) {
            if (questions.isEmpty()) {
                item(key = "empty") {
                    ReviewEmpty(scope, query, counts.getValue(ReviewScope.ALL_ERRORS) > 0) {
                        if (query.isNotBlank()) closeSearch() else scope = ReviewScope.ALL_ERRORS
                    }
                }
            } else {
                item(key = "actions") {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = { startAt(0) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        ) {
                            val action = when {
                                favorites -> "按顺序回顾收藏"
                                highFrequency -> "按错次回顾错题"
                                else -> "按顺序回顾错题"
                            }
                            Text(action + " · " + questions.size + " 道")
                        }
                        if (!favorites) {
                            FilterChip(
                                selected = highFrequency,
                                onClick = {
                                    frequentFirst = !frequentFirst
                                    listState.requestScrollToItem(0)
                                },
                                label = { Text("高频优先") },
                                leadingIcon = if (highFrequency) {
                                    { Icon(Icons.Rounded.Check, null, Modifier.size(18.dp)) }
                                } else null,
                                shape = MaterialTheme.shapes.extraLarge,
                            )
                        }
                    }
                }
                itemsIndexed(questions, key = { _, q -> q.id }) { index, question ->
                    ReviewListItem(question, favorites, onClick = { startAt(index) })
                    if (index < questions.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    }
    if (showReset) {
        AlertDialog(
            onDismissRequest = { showReset = false },
            title = { Text(if (favorites) "重置全部收藏？" else "重置全部错题？") },
            text = {
                Text(
                    if (favorites) "将取消「$bank」的全部收藏标记。题目、练习进度和错题记录会保留。"
                    else "将清除「$bank」的全部错题、错误次数和已掌握标记。题目、收藏和普通练习进度会保留。",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showReset = false
                        if (favorites) onResetFavorites() else onResetErrors()
                    },
                ) { Text("确认重置", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { showReset = false }) { Text("取消") } },
        )
    }
}

@Composable
private fun ReviewSearch(
    query: String,
    onQuery: (String) -> Unit,
    onClose: () -> Unit,
    requestFocus: Boolean,
    onFocused: () -> Unit,
) {
    val requester = remember { FocusRequester() }
    val focus = LocalFocusManager.current
    LaunchedEffect(requestFocus) {
        if (requestFocus) {
            requester.requestFocus()
            onFocused()
        }
    }
    OutlinedTextField(
        value = query,
        onValueChange = onQuery,
        modifier = Modifier.fillMaxWidth().focusRequester(requester),
        shape = MaterialTheme.shapes.extraLarge,
        singleLine = true,
        placeholder = { Text("搜索题干或分类") },
        leadingIcon = {
            IconButton(onClick = onClose) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "关闭搜索")
            }
        },
        trailingIcon = if (query.isNotEmpty()) {
            {
                IconButton(onClick = { onQuery("") }) {
                    Icon(Icons.Rounded.Close, contentDescription = "清空搜索")
                }
            }
        } else null,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
    )
}

@Composable
private fun ReviewListItem(question: Question, favorites: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val type = when (question.type) {
                    "multiple" -> "多选"
                    "true_false" -> "判断"
                    else -> "单选"
                }
                Text(
                    "$type · ${question.category}",
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                if (!favorites || question.isError) {
                    val times = "错 ${question.errorCount} 次"
                    Text(
                        if (question.isMastered) "已掌握 · $times" else times,
                        color = if (question.isMastered) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
            Text(
                question.text,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
            )
        }
        Icon(
            Icons.Rounded.ChevronRight, contentDescription = null,
            modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ReviewEmpty(scope: ReviewScope, query: String, hasErrors: Boolean, onShowAll: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            when {
                query.isNotBlank() -> "当前分组中没有匹配的题目"
                scope == ReviewScope.FAVORITES -> "还没有收藏题目"
                scope == ReviewScope.MASTERED -> "还没有已掌握的错题"
                scope == ReviewScope.PENDING && hasErrors -> "这组错题都已掌握"
                else -> "当前题库还没有错题"
            },
            style = MaterialTheme.typography.titleMedium,
        )
        when {
            query.isNotBlank() -> TextButton(onClick = onShowAll) { Text("清除搜索") }
            scope == ReviewScope.FAVORITES -> Text(
                "练习时轻点书签，就能在这里找回题目。",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            else -> {
                Text(
                    if (scope == ReviewScope.MASTERED) "在复习中答对错题后，会自动标记为已掌握。"
                    else if (hasErrors) "还可以回到全部错题再练一次。"
                    else "练习或考试中答错的题目会出现在这里。",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (hasErrors) TextButton(onClick = onShowAll) { Text("查看全部错题") }
            }
        }
    }
}
