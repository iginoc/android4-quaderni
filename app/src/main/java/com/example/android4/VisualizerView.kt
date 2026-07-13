package com.example.android4

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View

class VisualizerView(context: Context, attrs: AttributeSet) : View(context, attrs) {
    private var data: ByteArray? = null
    private val barPaint = Paint()
    private val rect = RectF()

    init {
        barPaint.color = Color.parseColor("#2196F3")
        barPaint.style = Paint.Style.FILL
    }

    fun updateVisualizer(newData: ByteArray) {
        this.data = newData
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val currentData = data ?: return
        
        val w = width.toFloat()
        val h = height.toFloat()
        
        canvas.drawColor(Color.parseColor("#222222"))

        val numBars = 40
        val barWidth = w / numBars
        
        var i = 0
        while (i < numBars) {
            val step = currentData.size / numBars
            val index = if (i * step < currentData.size) i * step else currentData.size - 1
            
            // Per FFT, i dati sono coppie (reale, immaginaria)
            // Calcoliamo una magnitudo approssimativa
            val magnitude = Math.abs(currentData[index].toInt()).toFloat()
            val barHeight = (magnitude / 128f) * h
            
            val left = i.toFloat() * barWidth
            val right = left + barWidth - 2.0f
            val top = h - barHeight
            val bottom = h
            
            rect.set(left, top, right, bottom)
            canvas.drawRect(rect, barPaint)
            i++
        }
    }
}
