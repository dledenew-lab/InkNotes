package com.example.inknotes.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.inknotes.data.Note
import com.example.inknotes.export.PdfExporter
import com.example.inknotes.viewmodel.EditorViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(id: Long, onBack: () -> Unit, vm: EditorViewModel = viewModel()) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val canvas = remember { InkCanvasView(context) }
    var title by remember { mutableStateOf("") }
    var recognized by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(id) { vm.load(id) }
    val note by vm.note.collectAsState()
    LaunchedEffect(note) {
        note?.let {
            title = it.title
            recognized = it.recognizedText
            canvas.fromJson(it.strokesJson)
        }
    }

    val pdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = PdfExporter.export(
                    context, uri, canvas.getStrokes(),
                    canvas.width.coerceAtLeast(1), canvas.height.coerceAtLeast(1)
                )
                snackbar.showSnackbar(if (ok) "PDF сохранён" else "Ошибка сохранения PDF")
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text("Редактор") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    IconButton(enabled = !busy, onClick = {
                        scope.launch {
                            busy = true
                            val result = vm.recognize(canvas.getStrokes())
                            busy = false
                            when {
                                result == null ->
                                    snackbar.showSnackbar("Не удалось скачать модель. Проверьте интернет")
                                result.isBlank() ->
                                    snackbar.showSnackbar("Не удалось распознать")
                                else -> {
                                    recognized = result
                                    snackbar.showSnackbar("Распознано")
                                }
                            }
                        }
                    }) { Icon(Icons.Default.TextFields, contentDescription = "Распознать") }

                    IconButton(onClick = {
                        if (canvas.getStrokes().isEmpty()) {
                            scope.launch { snackbar.showSnackbar("Холст пуст") }
                        } else {
                            pdfLauncher.launch(title.ifBlank { "note" } + ".pdf")
                        }
                    }) { Icon(Icons.Default.PictureAsPdf, contentDescription = "PDF") }

                    IconButton(onClick = {
                        val base = note ?: Note(title = "", strokesJson = "", recognizedText = "")
                        vm.save(
                            base.copy(
                                title = title.ifBlank { "Заметка" },
                                strokesJson = canvas.toJson(),
                                recognizedText = recognized
                            )
                        ) { onBack() }
                    }) { Icon(Icons.Default.Check, contentDescription = "Сохранить") }
                }
            )
        }
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad)) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Название") },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
            )
            if (recognized.isNotBlank()) {
                Text(
                    recognized,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
            Box(Modifier.fillMaxWidth().weight(1f).background(Color.White)) {
                AndroidView(factory = { canvas }, modifier = Modifier.fillMaxSize())
                if (busy) CircularProgressIndicator(Modifier.align(Alignment.Center))
            }
            Row(
                Modifier.fillMaxWidth().padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(onClick = { canvas.clear() }) { Text("Очистить") }
                OutlinedButton(onClick = { canvas.penColor = android.graphics.Color.BLACK }) { Text("Чёрный") }
                OutlinedButton(onClick = { canvas.penColor = android.graphics.Color.RED }) { Text("Красный") }
            }
        }
    }
}
