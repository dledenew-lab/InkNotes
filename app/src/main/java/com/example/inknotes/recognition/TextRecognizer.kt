package com.example.inknotes.recognition

import com.example.inknotes.ui.InkStroke
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.vision.digitalink.DigitalInkRecognition
import com.google.mlkit.vision.digitalink.DigitalInkRecognitionModel
import com.google.mlkit.vision.digitalink.DigitalInkRecognitionModelIdentifier
import com.google.mlkit.vision.digitalink.DigitalInkRecognizerOptions
import com.google.mlkit.vision.digitalink.Ink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class TextRecognizer {
    private val modelId = DigitalInkRecognitionModelIdentifier.fromLanguageTag("ru")
        ?: error("Русский язык не поддерживается")
    private val model = DigitalInkRecognitionModel.builder(modelId).build()
    private val client = DigitalInkRecognition.getClient(
        DigitalInkRecognizerOptions.builder(model).build()
    )
    private val mgr = RemoteModelManager.getInstance()

    /** Скачивает модель при первом запуске. true — модель готова. */
    suspend fun ensureModel(): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val downloaded: Boolean = Tasks.await(mgr.isModelDownloaded(model))
            if (!downloaded) {
                Tasks.await(mgr.download(model, DownloadConditions.Builder().build()))
            }
            true
        }.getOrDefault(false)
    }

    suspend fun recognize(strokes: List<InkStroke>): String = withContext(Dispatchers.IO) {
        val nonEmpty = strokes.filter { it.points.isNotEmpty() }
        if (nonEmpty.isEmpty()) return@withContext ""
        runCatching {
            val inkBuilder = Ink.builder()
            for (s in nonEmpty) {
                val sb = Ink.Stroke.builder()
                for (p in s.points) sb.addPoint(Ink.Point.create(p.x, p.y, p.t))
                inkBuilder.addStroke(sb.build())
            }
            val result = Tasks.await(client.recognize(inkBuilder.build()))
            result.candidates.firstOrNull()?.text ?: ""
        }.getOrDefault("")
    }
}
