package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import com.example.ui.motion.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.viewmodel.QuizViewModel

@Composable
internal fun GlobalBankPicker(viewModel: QuizViewModel, selected: String, onDismiss: () -> Unit) {
    val banks by viewModel.allBanks.collectAsStateWithLifecycle()
    var rename by rememberSaveable(selected) { mutableStateOf(false) }
    if (!rename) {
        BankPickerDialog(
            banks = banks, selected = selected,
            onSelect = { name ->
                onDismiss()
                if (name != null && name != selected) viewModel.selectBank(name)
            },
            onRename = { rename = true },
            onDismiss = onDismiss,
        )
        return
    }
    var name by rememberSaveable(selected) { mutableStateOf(selected) }
    var saving by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val candidate = name.trim()
    val error = when {
        candidate.isBlank() -> "请输入题库名称"
        candidate != selected && candidate in banks -> "已有同名题库，请换一个名称"
        else -> message
    }
    AlertDialog(
        onDismissRequest = { if (!saving) rename = false },
        title = { Text("重命名当前题库") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it; message = null },
                label = { Text("题库名称") },
                singleLine = true,
                enabled = !saving,
                isError = error != null,
                supportingText = { Text(error ?: "保留练习进度、错题和历史统计。") },
            )
        },
        confirmButton = {
            TextButton(
                enabled = !saving && error == null && candidate != selected,
                onClick = {
                    saving = true
                    viewModel.renameBank(selected, candidate) { failure ->
                        saving = false
                        if (failure == null) onDismiss() else message = failure
                    }
                },
            ) { Text(if (saving) "保存中" else "保存") }
        },
        dismissButton = {
            TextButton(enabled = !saving, onClick = { rename = false }) { Text("取消") }
        },
    )
}

/** Returns null only when the optional calendar-wide scope is chosen. */
@Composable
internal fun BankPickerDialog(
    banks: List<String>,
    selected: String?,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit,
    calendar: Boolean = false,
    onRename: (() -> Unit)? = null,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (calendar) "日历显示范围" else "选择题库") },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).selectableGroup(),
            ) {
                if (calendar) {
                    item { BankOption("全部题库", selected == null) { onSelect(null) } }
                }
                items(banks, key = { it }) { bank ->
                    val title = if (calendar && bank == "全部题库") "单库：$bank" else bank
                    BankOption(title, selected == bank) { onSelect(bank) }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        },
        dismissButton = {
            if (onRename != null) TextButton(onClick = onRename) { Text("重命名当前题库") }
        },
    )
}

@Composable
private fun BankOption(title: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .heightIn(min = 52.dp)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        BankName(
            title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
    }
}
