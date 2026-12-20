package com.example.ui.documents

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.ui.viewmodel.QuizViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsDocumentActions internal constructor(
    val exportBackup: () -> Unit,
    val restoreBackup: () -> Unit,
    val importQuestions: () -> Unit,
)

@Composable
fun rememberSettingsDocumentActions(
    viewModel: QuizViewModel,
    selectedBank: String,
    context: Context = LocalContext.current,
): SettingsDocumentActions {
    val currentBank by rememberUpdatedState(selectedBank)
    val scope = rememberCoroutineScope()
    var backupContent by remember { mutableStateOf("") }
    val backupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let {
            scope.launch(Dispatchers.IO) {
                context.contentResolver.openOutputStream(it)?.bufferedWriter()?.use { writer ->
                    writer.write(backupContent)
                }
            }
        }
    }
    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            scope.launch(Dispatchers.IO) {
                val content = context.contentResolver.openInputStream(it)
                    ?.bufferedReader()?.use { reader -> reader.readText() }
                    ?: return@launch
                withContext(Dispatchers.Main) { viewModel.restoreBackup(content) }
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            // Keep the import bound to the bank shown when the user picked the file.
            val targetBank = currentBank
            scope.launch(Dispatchers.IO) {
                val content = context.contentResolver.openInputStream(it)
                    ?.bufferedReader()?.use { reader -> reader.readText() }
                    ?: return@launch
                withContext(Dispatchers.Main) {
                    viewModel.importQuestions(content, targetBank)
                }
            }
        }
    }

    return SettingsDocumentActions(
        exportBackup = {
            viewModel.createBackup { content ->
                backupContent = content
                val date = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())
                backupLauncher.launch("HOHO-backup-$date.json")
            }
        },
        restoreBackup = { restoreLauncher.launch(arrayOf("application/json")) },
        importQuestions = {
            importLauncher.launch(arrayOf("application/json", "text/plain", "text/markdown"))
        },
    )
}
