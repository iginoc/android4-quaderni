package com.example.android4quaderni

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

enum class WatermarkType {
    NONE,
    RIGHE,
    QUADRETTI,
    CALENDARIO
}

class WatermarkView(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {

    var watermarkType: WatermarkType = WatermarkType.NONE
        set(value) {
            field = value
            invalidate()
        }

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(65, 30, 30, 50)
        strokeWidth = 2f
        style = Paint.Style.STROKE
    }

    private val marginPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(80, 229, 57, 53)
        strokeWidth = 2.5f
        style = Paint.Style.STROKE
    }

    private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(180, 40, 40, 60)
        textSize = 15f * resources.displayMetrics.density
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }

    private val dayHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(150, 50, 50, 70)
        textSize = 11f * resources.displayMetrics.density
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }

    private val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(160, 30, 30, 40)
        textSize = 12f * resources.displayMetrics.density
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.LEFT
    }

    private val todayHighlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(55, 33, 150, 243)
        style = Paint.Style.FILL
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0 || h <= 0) return

        val density = resources.displayMetrics.density

        when (watermarkType) {
            WatermarkType.NONE -> {
                // Nessuna filigrana
            }
            WatermarkType.RIGHE -> {
                // Righe allargate
                val startY = 48 * density
                val spacingY = 46 * density
                var y = startY
                while (y < h) {
                    canvas.drawLine(0f, y, w, y, linePaint)
                    y += spacingY
                }
                // Linea di margine verticale rossa a sinistra
                val marginX = 42 * density
                canvas.drawLine(marginX, 0f, marginX, h, marginPaint)
            }
            WatermarkType.QUADRETTI -> {
                // Quadretti allargati
                val gridSize = 38 * density
                var x = gridSize
                while (x < w) {
                    canvas.drawLine(x, 0f, x, h, linePaint)
                    x += gridSize
                }
                var y = gridSize
                while (y < h) {
                    canvas.drawLine(0f, y, w, y, linePaint)
                    y += gridSize
                }
            }
            WatermarkType.CALENDARIO -> {
                // Calendario a piena pagina
                drawFullPageMonthlyCalendar(canvas, w, h, density)
            }
        }
    }

    private fun drawFullPageMonthlyCalendar(canvas: Canvas, w: Float, h: Float, density: Float) {
        val calendar = Calendar.getInstance()
        val todayDayOfMonth = calendar.get(Calendar.DAY_OF_MONTH)

        // Imposta al primo giorno del mese corrente
        calendar.set(Calendar.DAY_OF_MONTH, 1)
        val monthNameYear = SimpleDateFormat("MMMM yyyy", Locale.ITALIAN).format(calendar.time).uppercase(Locale.ITALIAN)

        val maxDays = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
        var firstDayOfWeek = calendar.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY
        if (firstDayOfWeek < 0) firstDayOfWeek += 7

        val paddingX = 8 * density
        val topY = 8 * density

        // Titolo Mese
        canvas.drawText(monthNameYear, w / 2f, topY + (16 * density), titlePaint)

        // Intestazione giorni della settimana
        val dayNames = arrayOf("LUN", "MAR", "MER", "GIO", "VEN", "SAB", "DOM")
        val gridWidth = w - (paddingX * 2)
        val colWidth = gridWidth / 7f
        val headerY = topY + (36 * density)

        for (i in 0 until 7) {
            val cx = paddingX + (i * colWidth) + (colWidth / 2f)
            canvas.drawText(dayNames[i], cx, headerY, dayHeaderPaint)
        }

        // Linea sotto intestazione giorni
        val lineY = headerY + (6 * density)
        canvas.drawLine(paddingX, lineY, w - paddingX, lineY, linePaint)

        // Calcola l'altezza disponibile per espandere la griglia a PIENA PAGINA
        val availableHeight = h - lineY - (8 * density)
        val numRows = if (firstDayOfWeek + maxDays > 35) 6 else 5
        val rowHeight = Math.max(availableHeight / numRows, 40 * density)

        var currentCol = firstDayOfWeek
        var currentRow = 0
        var dayNum = 1

        while (dayNum <= maxDays) {
            val cellLeft = paddingX + (currentCol * colWidth)
            val cellRight = cellLeft + colWidth
            val currentCellTop = lineY + (currentRow * rowHeight)
            val currentCellBottom = currentCellTop + rowHeight

            // Riquadro per la cella del giorno
            canvas.drawRect(cellLeft, currentCellTop, cellRight, currentCellBottom, linePaint)

            // Evidenzia il giorno corrente (Oggi)
            if (dayNum == todayDayOfMonth) {
                canvas.drawRect(cellLeft + 2f, currentCellTop + 2f, cellRight - 2f, currentCellBottom - 2f, todayHighlightPaint)
            }

            // Numero giorno (in alto a sinistra della cella del calendario)
            val dateX = cellLeft + (6 * density)
            val dateY = currentCellTop + (16 * density)
            canvas.drawText(dayNum.toString(), dateX, dateY, datePaint)

            dayNum++
            currentCol++
            if (currentCol > 6) {
                currentCol = 0
                currentRow++
            }
        }
    }
}
