package com.example.android4quaderni

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View

class DrawingView(context: Context, attrs: AttributeSet) : View(context, attrs) {

    private var drawPaint: Paint = Paint()
    private var canvasPaint: Paint = Paint(Paint.DITHER_FLAG)
    private var drawCanvas: Canvas? = null
    private var canvasBitmap: Bitmap? = null
    
    // Path temporaneo per calcolare la curva fluida
    private val drawPath = Path()
    
    private var lastX: Float = 0f
    private var lastY: Float = 0f

    init {
        drawPaint.color = Color.BLACK
        drawPaint.isAntiAlias = true
        drawPaint.style = Paint.Style.STROKE
        drawPaint.strokeJoin = Paint.Join.ROUND
        drawPaint.strokeCap = Paint.Cap.ROUND
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0 && h > 0) {
            canvasBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            drawCanvas = Canvas(canvasBitmap!!)
            // Inizializza lo sfondo bianco all'avvio
            canvasBitmap?.eraseColor(backgroundColor)
        }
    }

    override fun onDraw(canvas: Canvas) {
        canvasBitmap?.let {
            canvas.drawBitmap(it, 0f, 0f, canvasPaint)
        }
        // Il feedback visivo del tratto corrente è gestito scrivendo sulla bitmap
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        // Rimuoviamo il blocco isStylus per permettere il disegno anche con le dita
        // ma manteniamo la sensibilità alla pressione se disponibile.
        
        val touchX = event.x
        val touchY = event.y

        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                drawPath.reset()
                drawPath.moveTo(touchX, touchY)
                lastX = touchX
                lastY = touchY
            }
            MotionEvent.ACTION_MOVE -> {
                // Se la pressione non è supportata (es. dito su molti schermi), 
                // event.pressure potrebbe essere costante (es. 1.0).
                // Con 2f + (0 * 25f) = 2f (linea sottile).
                // Con 2f + (1.0 * 25f) = 27f (linea spessa).
                // Per il tocco leggero con penna (pressione ~0), avremo ~2f.
                drawPaint.strokeWidth = 2f + (event.pressure * 25f)

                val midX = (lastX + touchX) / 2
                val midY = (lastY + touchY) / 2

                drawPath.quadTo(lastX, lastY, midX, midY)
                drawCanvas?.drawPath(drawPath, drawPaint)
                
                drawPath.reset()
                drawPath.moveTo(midX, midY)
                
                lastX = touchX
                lastY = touchY
            }
            MotionEvent.ACTION_UP -> {
                drawPaint.strokeWidth = 2f + (event.pressure * 25f)
                drawPath.lineTo(touchX, touchY)
                drawCanvas?.drawPath(drawPath, drawPaint)
                drawPath.reset()
            }
        }

        invalidate()
        return true
    }

    private var backgroundColor: Int = Color.WHITE

    fun clearAll(newBackgroundColor: Int = backgroundColor) {
        backgroundColor = newBackgroundColor
        canvasBitmap?.eraseColor(backgroundColor)
        drawPath.reset()
        invalidate()
    }

    fun setColor(color: Int) {
        drawPaint.color = color
    }

    fun getBitmap(): Bitmap? = canvasBitmap

    fun setBitmap(bitmap: Bitmap) {
        // Creiamo una copia mutabile perché la bitmap caricata potrebbe essere immutabile
        val mutableBitmap = bitmap.copy(Bitmap.Config.ARGB_8888, true)
        
        // Ridimensioniamo se necessario per adattarla alla vista corrente
        val scaledBitmap = Bitmap.createScaledBitmap(mutableBitmap, width, height, true)
        
        canvasBitmap = scaledBitmap
        drawCanvas = Canvas(canvasBitmap!!)
        invalidate()
    }
}
