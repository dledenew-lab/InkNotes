package com.example.inknotes.export

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.example.inknotes.ui.InkStroke
import com.example.inknotes.ui.drawInkStroke
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object PdfExporter {
    suspend fun export(
        context: Context,
        uri: Uri,
        strokes: List<InkStroke>,
        width: Int,
        height: Int
    ): Boolean = withContext(Dispatchers.IO) {
        val pdf = PdfDocument()
        try {
            val page = pdf.startPage(PdfDocument.PageInfo.Builder(width, height, 1).create())
            val canvas = page.canvas
            canvas.drawColor(Color.WHITE)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            for (s in strokes) drawInkStroke(canvas, s, paint)
            pdf.finishPage(page)
            val out = context.contentResolver.openOutputStream(uri) ?: return@withContext false
            out.use { pdf.writeTo(it) }
            true
        } catch (e: Exception) {
            false
        } finally {
            pdf.close()
        }
    }
}
