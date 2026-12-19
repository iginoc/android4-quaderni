package com.example.android4quaderni

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View

class ColorPickerView(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {

    private val huePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val satValPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    
    private var onColorSelectedListener: ((Int) -> Unit)? = null

    private val hsv = floatArrayOf(0f, 1f, 1f)
    
    private var hueRect = RectF()
    private var satValRect = RectF()

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val width = w.toFloat()
        val height = h.toFloat()
        
        val hueHeight = height * 0.15f
        hueRect.set(0f, 0f, width, hueHeight)
        
        val spacing = 20f
        satValRect.set(0f, hueHeight + spacing, width, height)
    }

    override fun onDraw(canvas: Canvas) {
        // 1. Disegna lo spettro delle tonalità (Hue) in alto
        for (i in 0 until width) {
            huePaint.color = Color.HSVToColor(floatArrayOf(i * 360f / width, 1f, 1f))
            canvas.drawLine(i.toFloat(), hueRect.top, i.toFloat(), hueRect.bottom, huePaint)
        }

        // 2. Disegna il quadrato Saturazione/Valore
        
        // Gradiente orizzontale: da Bianco a Colore Tonalità (Saturazione)
        val hueColor = Color.HSVToColor(floatArrayOf(hsv[0], 1f, 1f))
        val satShader = LinearGradient(
            satValRect.left, satValRect.top, satValRect.right, satValRect.top,
            Color.WHITE, hueColor, Shader.TileMode.CLAMP
        )
        
        // Gradiente verticale: da Trasparente a Nero (Valore/Luminosità)
        val valShader = LinearGradient(
            satValRect.left, satValRect.top, satValRect.left, satValRect.bottom,
            Color.TRANSPARENT, Color.BLACK, Shader.TileMode.CLAMP
        )
        
        // Prima disegniamo il gradiente della saturazione
        satValPaint.shader = satShader
        canvas.drawRect(satValRect, satValPaint)
        
        // Poi sovrapponiamo il gradiente del valore (luminosità) 
        // Usando SRC_OVER con un gradiente da Trasparente a Nero otteniamo l'effetto HSV corretto
        satValPaint.shader = valShader
        canvas.drawRect(satValRect, satValPaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val x = event.x.coerceIn(0f, width.toFloat())
        val y = event.y.coerceIn(0f, height.toFloat())

        if (hueRect.contains(x, y)) {
            hsv[0] = x * 360f / width
        } else if (satValRect.contains(x, y)) {
            hsv[1] = (x - satValRect.left) / satValRect.width()
            // Invertiamo Y perché in Android 0 è in alto, ma in HSV 0 (nero) è in basso
            hsv[2] = 1f - (y - satValRect.top) / satValRect.height()
        }

        val selectedColor = Color.HSVToColor(hsv)
        onColorSelectedListener?.invoke(selectedColor)
        invalidate()
        return true
    }

    fun setOnColorSelectedListener(listener: (Int) -> Unit) {
        onColorSelectedListener = listener
    }
}
