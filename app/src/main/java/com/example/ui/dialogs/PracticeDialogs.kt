package com.example.ui.dialogs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.PracticeOrder

@Composable
fun PracticeCategoryDialog(
    categories: List<String>,
    selectedCategories: Set<String>,
    onToggle: (String) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("选择练习分类") },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                item {
                    CategoryRow(
                        label = "全部分类",
                        checked = selectedCategories.isEmpty(),
                        onClick = onClear,
                    )
                }
                items(categories.filter { it != "全部" }, key = { it }) { category ->
                    CategoryRow(
                        label = category,
                        checked = category in selectedCategories,
                        onClick = { onToggle(category) },
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("完成") } },
        dismissButton = {
            TextButton(onClick = { onClear(); onDismiss() }) { Text("清除筛选") }
        },
    )
}

@Composable
private fun CategoryRow(label: String, checked: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = { onClick() })
        Spacer(Modifier.width(8.dp))
        Text(label, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun RestartPracticeDialog(
    order: PracticeOrder,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("重新开始本轮练习？") },
        text = {
            Text(
                if (order == PracticeOrder.RANDOM) {
                    "题目将重新随机排列；累计答题、正确率、错题和收藏记录都会保留。"
                } else {
                    "题目会回到当前题组的第 1 题；累计答题、正确率、错题和收藏记录都会保留。"
                }
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(if (order == PracticeOrder.RANDOM) "重新随机排列" else "从第 1 题开始")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}
