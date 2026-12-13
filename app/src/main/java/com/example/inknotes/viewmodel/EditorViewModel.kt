package com.example.inknotes.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.inknotes.InkNotesApp
import com.example.inknotes.data.Note
import com.example.inknotes.recognition.TextRecognizer
import com.example.inknotes.ui.InkStroke
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class EditorViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = (app as InkNotesApp).database.noteDao()
    private val recognizer = TextRecognizer()

    private val _note = MutableStateFlow<Note?>(null)
    val note: StateFlow<Note?> = _note.asStateFlow()

    fun load(id: Long) {
        viewModelScope.launch {
            _note.value = if (id == 0L) {
                Note(title = "", strokesJson = "", recognizedText = "")
            } else {
                dao.getById(id)
            }
        }
    }

    /** null — не удалось скачать модель; "" — ничего не распознано. */
    suspend fun recognize(strokes: List<InkStroke>): String? {
        if (!recognizer.ensureModel()) return null
        return recognizer.recognize(strokes)
    }

    fun save(n: Note, onDone: (Long) -> Unit) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            if (n.id == 0L) {
                val newId = dao.insert(n.copy(updatedAt = now))
                onDone(newId)
            } else {
                dao.update(n.copy(updatedAt = now))
                onDone(n.id)
            }
        }
    }
}
