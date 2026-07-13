package com.example.android4

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View

class MusicVisualizerView(context: Context, attrs: AttributeSet) : View(context, attrs) {

    private val paint = Paint().apply {
        color = Color.parseColor("#4CAF50")
        style = Paint.Style.FILL
        isAntiAlias = true
    }

    private var amplitudes = FloatArray(32)
    private var maxAmplitude = 1000f

    fun updateAmplitudes(newAmplitudes: ShortArray, readCount: Int) {
        if (readCount <= 0) return
        
        val step = readCount / amplitudes.size
        for (i in amplitudes.indices) {
            val idx = (i * step).coerceAtMost(readCount - 1)
            amplitudes[i] = Math.abs(newAmplitudes[idx].toInt()).toFloat()
        }
        
        val currentMax = amplitudes.maxOrNull() ?: 1f
        if (currentMax > maxAmplitude) {
            maxAmplitude = currentMax
        } else {
            maxAmplitude = maxAmplitude * 0.95f + currentMax * 0.05f
        }
        
        if (maxAmplitude < 1000f) maxAmplitude = 1000f
        
        postInvalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        val barWidth = w / amplitudes.size

        for (i in amplitudes.indices) {
            val normalized = (amplitudes[i] / maxAmplitude).coerceIn(0.1f, 1f)
            val barHeight = normalized * h
            
            val left = i * barWidth + 4
            val right = (i + 1) * barWidth - 4
            val top = h - barHeight
            val bottom = h
            
            canvas.drawRect(left, top, right, bottom, paint)
        }
    }
}