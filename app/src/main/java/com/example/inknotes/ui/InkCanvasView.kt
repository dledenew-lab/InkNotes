package com.example.inknotes.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

data class InkPoint(val x: Float, val y: Float, val pressure: Float, val t: Long)
data class InkStroke(val points: List<InkPoint>, val color: Int, val width: Float)

/** Рисует один штрих. Общая функция для экрана и для PDF. */
fun drawInkStroke(canvas: Canvas, s: InkStroke, paint: Paint) {
    if (s.points.isEmpty()) return
    paint.color = s.color
    paint.strokeWidth = s.width
    if (s.points.size == 1) {
        val p = s.points[0]
        paint.style = Paint.Style.FILL
        canvas.drawCircle(p.x, p.y, s.width / 2f, paint)
        paint.style = Paint.Style.STROKE
        return
    }
    val path = Path()
    path.moveTo(s.points[0].x, s.points[0].y)
    for (i in 1 until s.points.size) {
        val p = s.points[i - 1]
        val c = s.points[i]
        path.quadTo(p.x, p.y, (p.x + c.x) / 2f, (p.y + c.y) / 2f)
    }
    path.lineTo(s.points.last().x, s.points.last().y)
    canvas.drawPath(path, paint)
}

class InkCanvasView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val strokes = mutableListOf<InkStroke>()
    private var current: MutableList<InkPoint>? = null
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    var penColor: Int = Color.BLACK
    var penWidth: Float = 6f

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        for (s in strokes) drawInkStroke(canvas, s, paint)
        current?.let { drawInkStroke(canvas, InkStroke(it.toList(), penColor, penWidth), paint) }
    }

    private fun pressureOf(p: Float): Float = p.takeIf { it > 0f } ?: 1f

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                current = mutableListOf(InkPoint(e.x, e.y, pressureOf(e.pressure), e.eventTime))
            }
            MotionEvent.ACTION_MOVE -> {
                current?.let { list ->
                    for (h in 0 until e.historySize) {
                        list.add(
                            InkPoint(
                                e.getHistoricalX(h), e.getHistoricalY(h),
                                pressureOf(e.getHistoricalPressure(h)), e.getHistoricalEventTime(h)
                            )
                        )
                    }
                    list.add(InkPoint(e.x, e.y, pressureOf(e.pressure), e.eventTime))
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                current?.takeIf { it.isNotEmpty() }?.let {
                    strokes.add(InkStroke(it.toList(), penColor, penWidth))
                }
                current = null
            }
        }
        invalidate()
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    fun clear() {
        strokes.clear()
        current = null
        invalidate()
    }

    fun toJson(): String = Gson().toJson(strokes.toList())

    fun getStrokes(): List<InkStroke> = strokes.toList()

    fun fromJson(json: String) {
        strokes.clear()
        if (json.isNotBlank()) {
            runCatching {
                val type = object : TypeToken<List<InkStroke>>() {}.type
                val loaded: List<InkStroke> = Gson().fromJson(json, type) ?: emptyList()
                strokes.addAll(loaded)
            }
        }
        invalidate()
    }
}
