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

    // Flag per abilitare/disabilitare l'intercettazione dei tocchi
    var isDrawingEnabled: Boolean = false

    private var onStrokeFinishedListener: (() -> Unit)? = null

    init {
        drawPaint.color = Color.BLACK
        drawPaint.isAntiAlias = true
        drawPaint.style = Paint.Style.STROKE
        drawPaint.strokeJoin = Paint.Join.ROUND
        drawPaint.strokeCap = Paint.Cap.ROUND
        // Tratto di larghezza costante come una penna (non come un pennello)
        drawPaint.strokeWidth = 6f
    }

    fun setOnStrokeFinishedListener(listener: () -> Unit) {
        onStrokeFinishedListener = listener
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0 && h > 0) {
            val existing = canvasBitmap
            val newBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val newCanvas = Canvas(newBitmap)
            newBitmap.eraseColor(Color.TRANSPARENT)
            if (existing != null && !existing.isRecycled) {
                newCanvas.drawBitmap(existing, 0f, 0f, canvasPaint)
            }
            canvasBitmap = newBitmap
            drawCanvas = newCanvas
        }
    }

    override fun onDraw(canvas: Canvas) {
        canvasBitmap?.let {
            canvas.drawBitmap(it, 0f, 0f, canvasPaint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!isDrawingEnabled) {
            return false
        }

        // Filtro per accettare ESCLUSIVAMENTE la penna/stilo e ignorare tocchi di dita e palmo
        var stylusIndex = -1
        for (i in 0 until event.pointerCount) {
            val toolType = event.getToolType(i)
            if (toolType == MotionEvent.TOOL_TYPE_STYLUS || toolType == MotionEvent.TOOL_TYPE_ERASER) {
                stylusIndex = i
                break
            }
        }

        // Se nessun tocco proviene da stilo/penna, ignora l'evento per evitare tratti indesiderati con dita/palmo
        if (stylusIndex == -1) {
            return false
        }

        val touchX = event.getX(stylusIndex)
        val touchY = event.getY(stylusIndex)

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                drawPath.reset()
                drawPath.moveTo(touchX, touchY)
                lastX = touchX
                lastY = touchY
            }
            MotionEvent.ACTION_MOVE -> {
                val midX = (lastX + touchX) / 2
                val midY = (lastY + touchY) / 2

                drawPath.quadTo(lastX, lastY, midX, midY)
                drawCanvas?.drawPath(drawPath, drawPaint)
                
                drawPath.reset()
                drawPath.moveTo(midX, midY)
                
                lastX = touchX
                lastY = touchY
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                drawPath.lineTo(touchX, touchY)
                drawCanvas?.drawPath(drawPath, drawPaint)
                drawPath.reset()
                onStrokeFinishedListener?.invoke()
            }
        }

        invalidate()
        return true
    }

    fun clearAll() {
        canvasBitmap?.eraseColor(Color.TRANSPARENT)
        drawPath.reset()
        invalidate()
        onStrokeFinishedListener?.invoke()
    }

    fun setColor(color: Int) {
        drawPaint.color = color
    }

    fun setStrokeWidth(width: Float) {
        drawPaint.strokeWidth = width
    }

    fun getColor(): Int = drawPaint.color

    fun getBitmap(): Bitmap? = canvasBitmap

    fun setBitmap(bitmap: Bitmap?) {
        if (bitmap == null) {
            canvasBitmap?.eraseColor(Color.TRANSPARENT)
            invalidate()
            return
        }
        val mutableBitmap = bitmap.copy(Bitmap.Config.ARGB_8888, true)
        val targetWidth = if (width > 0) width else mutableBitmap.width
        val targetHeight = if (height > 0) height else mutableBitmap.height
        val scaledBitmap = Bitmap.createScaledBitmap(mutableBitmap, targetWidth, targetHeight, true)
        
        canvasBitmap = scaledBitmap
        drawCanvas = Canvas(canvasBitmap!!)
        invalidate()
    }
}
