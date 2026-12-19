package com.example.android4quaderni

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.ViewCompat

import android.graphics.Color
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.widget.Button
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import android.os.Environment
import java.io.File
import java.io.FileOutputStream
import android.content.ContentValues
import android.content.ContentUris
import android.net.Uri
import android.provider.MediaStore
import android.os.Build
import android.widget.LinearLayout
import android.widget.FrameLayout
import android.widget.EditText
import android.content.res.ColorStateList
import android.content.SharedPreferences
import android.view.inputmethod.InputMethodManager
import android.graphics.pdf.PdfDocument
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: SharedPreferences

    enum class AppMode { TEXT, DRAWING, VIEW }
    private var currentMode = AppMode.TEXT

    data class FilofaxTab(
        val id: String,
        val name: String,
        val colorHex: String,
        val bgPastelHex: String
    )

    private val filofaxTabs = listOf(
        FilofaxTab("note", "NOTE", "#E53935", "#FFEBEE"),       // Rosso
        FilofaxTab("impegni", "IMPEGNI", "#FB8C00", "#FFF3E0"),   // Arancione
        FilofaxTab("idee", "IDEE", "#FDD835", "#FFFDE7"),       // Giallo
        FilofaxTab("contatti", "CONTATTI", "#43A047", "#E8F5E9"), // Verde
        FilofaxTab("progetti", "PROGETTI", "#1E88E5", "#E3F2FD"), // Blu
        FilofaxTab("spese", "SPESE", "#8E24AA", "#F3E5F5"),     // Viola
        FilofaxTab("diario", "DIARIO", "#D81B60", "#FCE4EC")     // Rosa
    )

    private var currentFilofaxTabIndex = 0
    private var currentPageIndex = 0
    private var pageCount = 1
    private var isUpdatingUI = false
    private var lastClickedTabIndex = -1

    private lateinit var startupLayout: LinearLayout
    private lateinit var paletteContainer: LinearLayout
    private lateinit var quaderniLayout: LinearLayout

    private lateinit var etPageTitle: EditText
    private lateinit var quaderniTopBar: LinearLayout
    private lateinit var notebookPageFrame: FrameLayout
    private lateinit var quaderniWatermarkView: WatermarkView
    private lateinit var quaderniDrawingView: DrawingView

    private lateinit var btnHome: Button
    private lateinit var btnModeText: Button
    private lateinit var btnModeDrawing: Button
    private lateinit var btnModeView: Button
    private lateinit var btnColor: Button
    private lateinit var btnBrush: Button
    private lateinit var btnWatermark: Button
    private lateinit var btnEraser: Button
    private lateinit var btnExit: Button

    private var scaleFactor = 1.0f
    private var scaleGestureDetector: android.view.ScaleGestureDetector? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        hideSystemUI()
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        
        prefs = getSharedPreferences("RemotePrefs", MODE_PRIVATE)

        startupLayout = findViewById(R.id.startupLayout)
        paletteContainer = findViewById(R.id.paletteContainer)
        quaderniLayout = findViewById(R.id.quaderniLayout)

        quaderniTopBar = findViewById(R.id.quaderniTopBar)
        etPageTitle = findViewById(R.id.etPageTitle)
        notebookPageFrame = findViewById(R.id.notebookPageFrame)
        quaderniWatermarkView = findViewById(R.id.quaderniWatermarkView)
        quaderniDrawingView = findViewById(R.id.quaderniDrawingView)

        btnHome = findViewById(R.id.btnHome)
        btnModeText = findViewById(R.id.btnModeText)
        btnModeDrawing = findViewById(R.id.btnModeDrawing)
        btnModeView = findViewById(R.id.btnModeView)
        btnColor = findViewById(R.id.btnColor)
        btnBrush = findViewById(R.id.btnBrush)
        btnWatermark = findViewById(R.id.btnWatermark)
        btnEraser = findViewById(R.id.btnEraser)
        btnExit = findViewById(R.id.btnExit)

        // Pinch-to-zoom detector in view mode
        scaleGestureDetector = android.view.ScaleGestureDetector(this, object : android.view.ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: android.view.ScaleGestureDetector): Boolean {
                if (currentMode == AppMode.VIEW) {
                    scaleFactor *= detector.scaleFactor
                    scaleFactor = Math.max(1.0f, Math.min(scaleFactor, 4.0f))
                    notebookPageFrame.scaleX = scaleFactor
                    notebookPageFrame.scaleY = scaleFactor
                }
                return true
            }
        })

        // Gestione tocchi su notebookPageFrame per zoom in VISTA o posizionamento testo in TESTO dove si tocca col pennino
        notebookPageFrame.setOnTouchListener { _, event ->
            if (currentMode == AppMode.VIEW) {
                scaleGestureDetector?.onTouchEvent(event)
                true
            } else if (currentMode == AppMode.TEXT) {
                if (event.action == android.view.MotionEvent.ACTION_DOWN) {
                    val touchX = event.x
                    val touchY = event.y
                    if (touchY > etPageTitle.bottom + 10) {
                        val activeTab = filofaxTabs[currentFilofaxTabIndex]
                        val textColor = prefs.getInt("quaderni_text_color_" + activeTab.id, Color.parseColor("#111111"))
                        createNewPlacedTextView(touchX, touchY, "", textColor)
                        true
                    } else {
                        false
                    }
                } else {
                    false
                }
            } else {
                false
            }
        }

        btnHome.setOnClickListener {
            saveCurrentPageState()
            showStartupPalette()
        }

        btnModeText.setOnClickListener {
            currentMode = AppMode.TEXT
            updateModeUI()
        }

        btnModeDrawing.setOnClickListener {
            currentMode = AppMode.DRAWING
            updateModeUI()
        }

        btnModeView.setOnClickListener {
            currentMode = AppMode.VIEW
            updateModeUI()
        }

        btnColor.setOnClickListener {
            showColorPickerDialog()
        }

        btnBrush.setOnClickListener {
            showBrushPickerDialog()
        }

        btnWatermark.setOnClickListener {
            showWatermarkPickerDialog()
        }

        // CANCELLAZIONE DELL'INTERA PAGINA CORRENTE
        btnEraser.setOnClickListener {
            val activeTab = filofaxTabs[currentFilofaxTabIndex]
            etPageTitle.setText("")
            prefs.edit()
                .remove("quaderni_title_" + activeTab.id + "_p" + currentPageIndex)
                .remove("quaderni_placed_texts_" + activeTab.id + "_p" + currentPageIndex)
                .remove("quaderni_watermark_" + activeTab.id + "_p" + currentPageIndex)
                .apply()

            removePlacedTextViews()

            quaderniDrawingView.clearAll()
            val drawingFile = File(filesDir, "drawing_${activeTab.id}_p$currentPageIndex.png")
            if (drawingFile.exists()) {
                drawingFile.delete()
            }
            Toast.makeText(this, "Pagina ${currentPageIndex + 1} cancellata", Toast.LENGTH_SHORT).show()
        }

        // SALVATAGGIO ESCLUSIVO E CHIUSURA ALLA PRESSIONE DEL TASTO X
        btnExit.setOnClickListener {
            saveCurrentPageState()
            if (currentFilofaxTabIndex in filofaxTabs.indices) {
                exportPageToDownloads(filofaxTabs[currentFilofaxTabIndex])
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                finishAndRemoveTask()
            } else {
                finishAffinity()
            }
        }

        // Avvio con la pagina di avvio
        showStartupPalette()
    }

    private fun createNewPlacedTextView(x: Float, y: Float, initialText: String, color: Int) {
        val editText = EditText(this).apply {
            setText(initialText)
            if (initialText.isNotEmpty()) setSelection(initialText.length)
            setTextColor(color)
            textSize = 18f
            background = null
            setPadding(2, 2, 2, 2)
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                leftMargin = x.toInt()
                topMargin = y.toInt()
            }
        }

        notebookPageFrame.addView(editText)
        editText.requestFocus()

        val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.showSoftInput(editText, InputMethodManager.SHOW_IMPLICIT)

        editText.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) {
                val content = editText.text.toString().trim()
                if (content.isEmpty()) {
                    notebookPageFrame.removeView(editText)
                }
                imm?.hideSoftInputFromWindow(editText.windowToken, 0)
            }
        }

        editText.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_DONE || actionId == android.view.inputmethod.EditorInfo.IME_ACTION_NEXT) {
                editText.clearFocus()
                true
            } else {
                false
            }
        }
    }

    private fun removePlacedTextViews() {
        val viewsToRemove = mutableListOf<View>()
        for (i in 0 until notebookPageFrame.childCount) {
            val child = notebookPageFrame.getChildAt(i)
            if (child is EditText && child != etPageTitle) {
                viewsToRemove.add(child)
            }
        }
        for (v in viewsToRemove) {
            notebookPageFrame.removeView(v)
        }
    }

    private fun saveCurrentPageState() {
        if (filofaxTabs.isEmpty()) return
        val activeTab = filofaxTabs[currentFilofaxTabIndex]
        val titleToSave = if (::etPageTitle.isInitialized) etPageTitle.text.toString() else ""

        val list = mutableListOf<String>()
        for (i in 0 until notebookPageFrame.childCount) {
            val child = notebookPageFrame.getChildAt(i)
            if (child is EditText && child != etPageTitle) {
                val text = child.text.toString()
                if (text.isNotEmpty()) {
                    val lp = child.layoutParams as? FrameLayout.LayoutParams
                    val px = lp?.leftMargin?.toFloat() ?: 0f
                    val py = lp?.topMargin?.toFloat() ?: 0f
                    val col = child.currentTextColor
                    list.add("$px,$py,$col,$text")
                }
            }
        }
        val serializedTexts = list.joinToString("\n---\n")

        prefs.edit()
            .putString("quaderni_title_" + activeTab.id + "_p" + currentPageIndex, titleToSave)
            .putString("quaderni_placed_texts_" + activeTab.id + "_p" + currentPageIndex, serializedTexts)
            .putString("quaderni_watermark_" + activeTab.id + "_p" + currentPageIndex, quaderniWatermarkView.watermarkType.name)
            .putInt("quaderni_page_count_" + activeTab.id, pageCount)
            .putInt("quaderni_current_page_" + activeTab.id, currentPageIndex)
            .apply()

        saveDrawingForPage(activeTab.id, currentPageIndex)
    }

    private fun saveDrawingForPage(tabId: String, pageIndex: Int) {
        val bitmap = quaderniDrawingView.getBitmap() ?: return
        val file = File(filesDir, "drawing_${tabId}_p$pageIndex.png")
        try {
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun loadDrawingForPage(tabId: String, pageIndex: Int) {
        val file = File(filesDir, "drawing_${tabId}_p$pageIndex.png")
        if (file.exists()) {
            try {
                val bitmap = BitmapFactory.decodeFile(file.absolutePath)
                if (bitmap != null) {
                    quaderniDrawingView.setBitmap(bitmap)
                } else {
                    quaderniDrawingView.clearAll()
                }
            } catch (e: Exception) {
                quaderniDrawingView.clearAll()
            }
        } else {
            quaderniDrawingView.clearAll()
        }
    }

    private fun showStartupPalette() {
        startupLayout.visibility = View.VISIBLE
        quaderniLayout.visibility = View.GONE
        paletteContainer.removeAllViews()

        val dpToPx = fun(dp: Int): Int {
            return (dp * resources.displayMetrics.density).toInt()
        }

        var currentRow: LinearLayout? = null

        for ((index, tab) in filofaxTabs.withIndex()) {
            if (index % 4 == 0) {
                currentRow = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = android.view.Gravity.CENTER
                    val params = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply {
                        setMargins(dpToPx(2), dpToPx(6), dpToPx(2), dpToPx(6))
                    }
                    layoutParams = params
                }
                paletteContainer.addView(currentRow)
            }

            val displayName = prefs.getString("quaderni_tab_name_" + tab.id, tab.name) ?: tab.name

            val coverColorHex = when (tab.id) {
                "note" -> "#8D4038"
                "impegni" -> "#A0522D"
                "idee" -> "#B8860B"
                "contatti" -> "#2E5A36"
                "progetti" -> "#1B365D"
                "spese" -> "#4B3869"
                else -> "#7A2E4E"
            }
            val coverColor = Color.parseColor(coverColorHex)
            val spineColor = Color.argb(220, (Color.red(coverColor) * 0.75f).toInt(), (Color.green(coverColor) * 0.75f).toInt(), (Color.blue(coverColor) * 0.75f).toInt())

            val cardLayout = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = android.view.Gravity.CENTER_HORIZONTAL
                val params = LinearLayout.LayoutParams(
                    dpToPx(74),
                    dpToPx(120)
                ).apply {
                    setMargins(dpToPx(6), dpToPx(4), dpToPx(6), dpToPx(4))
                }
                layoutParams = params

                val cardDrawable = android.graphics.drawable.GradientDrawable().apply {
                    shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                    cornerRadius = dpToPx(6).toFloat()
                    setColor(coverColor)
                }
                background = cardDrawable
                ViewCompat.setElevation(this, dpToPx(6).toFloat())
                isClickable = true
                isFocusable = true
            }

            val spineLayout = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.CENTER_VERTICAL
                val params = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dpToPx(16)
                )
                layoutParams = params
                val spineDrawable = android.graphics.drawable.GradientDrawable().apply {
                    shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                    cornerRadii = floatArrayOf(
                        dpToPx(6).toFloat(), dpToPx(6).toFloat(),
                        dpToPx(6).toFloat(), dpToPx(6).toFloat(),
                        0f, 0f,
                        0f, 0f
                    )
                    setColor(spineColor)
                }
                background = spineDrawable
                setPadding(dpToPx(4), 0, dpToPx(4), 0)
            }

            for (s in 0 until 3) {
                val stitch = View(this).apply {
                    val params = LinearLayout.LayoutParams(
                        dpToPx(1.5f.toInt()),
                        dpToPx(8)
                    ).apply {
                        setMargins(dpToPx(4), 0, dpToPx(4), 0)
                    }
                    layoutParams = params
                    setBackgroundColor(Color.argb(100, 255, 255, 255))
                }
                spineLayout.addView(stitch)
            }

            val labelCard = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = android.view.Gravity.CENTER
                val params = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    0,
                    1f
                ).apply {
                    setMargins(dpToPx(3), dpToPx(3), dpToPx(3), dpToPx(3))
                }
                layoutParams = params
                setPadding(dpToPx(2), dpToPx(2), dpToPx(2), dpToPx(2))

                val labelDrawable = android.graphics.drawable.GradientDrawable().apply {
                    shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                    cornerRadius = dpToPx(4).toFloat()
                    setColor(Color.parseColor("#FFFDD0"))
                    setStroke(dpToPx(1), Color.argb(60, 80, 60, 40))
                }
                background = labelDrawable
            }

            val iconView = android.widget.TextView(this).apply {
                text = "📖"
                textSize = 16f
                gravity = android.view.Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            }

            val titleView = android.widget.TextView(this).apply {
                text = displayName
                textSize = 10f
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                setTextColor(Color.parseColor("#2C221E"))
                gravity = android.view.Gravity.CENTER
                maxLines = 2
                setPadding(0, dpToPx(1), 0, 0)
            }

            labelCard.addView(iconView)
            labelCard.addView(titleView)

            cardLayout.addView(spineLayout)
            cardLayout.addView(labelCard)

            cardLayout.setOnClickListener {
                currentFilofaxTabIndex = index
                pageCount = prefs.getInt("quaderni_page_count_" + tab.id, 1)
                currentPageIndex = prefs.getInt("quaderni_current_page_" + tab.id, 0)
                if (currentPageIndex >= pageCount) currentPageIndex = 0
                startupLayout.visibility = View.GONE
                quaderniLayout.visibility = View.VISIBLE
                updateFilofaxUI()
            }

            cardLayout.setOnLongClickListener {
                showRenameTabDialog(tab, true)
                true
            }

            currentRow?.addView(cardLayout)
        }

        val remainder = filofaxTabs.size % 4
        if (remainder != 0) {
            val missing = 4 - remainder
            repeat(missing) {
                val dummyView = View(this).apply {
                    val params = LinearLayout.LayoutParams(
                        dpToPx(74),
                        dpToPx(120)
                    ).apply {
                        setMargins(dpToPx(6), dpToPx(4), dpToPx(6), dpToPx(4))
                    }
                    layoutParams = params
                    visibility = View.INVISIBLE
                }
                currentRow?.addView(dummyView)
            }
        }
    }

    private fun showWatermarkPickerDialog() {
        val activeTab = filofaxTabs[currentFilofaxTabIndex]
        val options = arrayOf(
            "Nessuna (Pagina Bianca)",
            "Righe",
            "Quadretti",
            "Calendario Mensile (${getFormattedCurrentMonth()})"
        )

        val currentWatermarkOrdinal = quaderniWatermarkView.watermarkType.ordinal

        AlertDialog.Builder(this)
            .setTitle("Scegli Sfondo / Filigrana")
            .setSingleChoiceItems(options, currentWatermarkOrdinal) { dialog, which ->
                val selectedType = when (which) {
                    1 -> WatermarkType.RIGHE
                    2 -> WatermarkType.QUADRETTI
                    3 -> WatermarkType.CALENDARIO
                    else -> WatermarkType.NONE
                }
                quaderniWatermarkView.watermarkType = selectedType
                prefs.edit().putString("quaderni_watermark_" + activeTab.id + "_p" + currentPageIndex, selectedType.name).apply()
                dialog.dismiss()
            }
            .setNegativeButton("Annulla", null)
            .show()
    }

    private fun showBrushPickerDialog() {
        val activeTab = filofaxTabs[currentFilofaxTabIndex]
        val options = arrayOf("Sottile (3pt)", "Normale (6pt)", "Spessa (12pt)", "Tratto Largo (20pt)")
        val currentWidth = prefs.getFloat("quaderni_stroke_width_" + activeTab.id, 6f)
        val currentIndex = when {
            currentWidth <= 3f -> 0
            currentWidth <= 6f -> 1
            currentWidth <= 12f -> 2
            else -> 3
        }

        AlertDialog.Builder(this)
            .setTitle("Scegli Tipo di Pennello")
            .setSingleChoiceItems(options, currentIndex) { dialog, which ->
                val selectedWidth = when (which) {
                    0 -> 3f
                    1 -> 6f
                    2 -> 12f
                    else -> 20f
                }
                quaderniDrawingView.setStrokeWidth(selectedWidth)
                prefs.edit().putFloat("quaderni_stroke_width_" + activeTab.id, selectedWidth).apply()
                dialog.dismiss()
                Toast.makeText(this, "Tratto aggiornato", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Annulla", null)
            .show()
    }

    private fun getFormattedCurrentMonth(): String {
        val cal = Calendar.getInstance()
        return SimpleDateFormat("MMMM yyyy", Locale.ITALIAN).format(cal.time)
    }

    private fun updateModeUI() {
        if (currentMode != AppMode.VIEW) {
            scaleFactor = 1.0f
            notebookPageFrame.scaleX = 1.0f
            notebookPageFrame.scaleY = 1.0f
        }

        when (currentMode) {
            AppMode.TEXT -> {
                quaderniDrawingView.isDrawingEnabled = false
                etPageTitle.isEnabled = true
                ViewCompat.setBackgroundTintList(btnModeText, ColorStateList.valueOf(Color.parseColor("#2196F3")))
                ViewCompat.setBackgroundTintList(btnModeDrawing, ColorStateList.valueOf(Color.parseColor("#424242")))
                ViewCompat.setBackgroundTintList(btnModeView, ColorStateList.valueOf(Color.parseColor("#424242")))
                btnModeText.setTypeface(null, android.graphics.Typeface.BOLD)
                btnModeDrawing.setTypeface(null, android.graphics.Typeface.NORMAL)
                btnModeView.setTypeface(null, android.graphics.Typeface.NORMAL)
            }
            AppMode.DRAWING -> {
                quaderniDrawingView.isDrawingEnabled = true
                etPageTitle.isEnabled = false
                ViewCompat.setBackgroundTintList(btnModeDrawing, ColorStateList.valueOf(Color.parseColor("#9C27B0")))
                ViewCompat.setBackgroundTintList(btnModeText, ColorStateList.valueOf(Color.parseColor("#424242")))
                ViewCompat.setBackgroundTintList(btnModeView, ColorStateList.valueOf(Color.parseColor("#424242")))
                btnModeDrawing.setTypeface(null, android.graphics.Typeface.BOLD)
                btnModeText.setTypeface(null, android.graphics.Typeface.NORMAL)
                btnModeView.setTypeface(null, android.graphics.Typeface.NORMAL)

                val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager
                imm?.hideSoftInputFromWindow(currentFocus?.windowToken, 0)
                etPageTitle.clearFocus()
            }
            AppMode.VIEW -> {
                quaderniDrawingView.isDrawingEnabled = false
                etPageTitle.isEnabled = false
                ViewCompat.setBackgroundTintList(btnModeView, ColorStateList.valueOf(Color.parseColor("#00897B")))
                ViewCompat.setBackgroundTintList(btnModeText, ColorStateList.valueOf(Color.parseColor("#424242")))
                ViewCompat.setBackgroundTintList(btnModeDrawing, ColorStateList.valueOf(Color.parseColor("#424242")))
                btnModeView.setTypeface(null, android.graphics.Typeface.BOLD)
                btnModeText.setTypeface(null, android.graphics.Typeface.NORMAL)
                btnModeDrawing.setTypeface(null, android.graphics.Typeface.NORMAL)

                val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager
                imm?.hideSoftInputFromWindow(currentFocus?.windowToken, 0)
                etPageTitle.clearFocus()
                Toast.makeText(this, "Modalità Vista: pizzica con le dita per ingrandire", Toast.LENGTH_SHORT).show()
            }
        }

        val activeTab = filofaxTabs[currentFilofaxTabIndex]
        val currentColor = if (currentMode == AppMode.DRAWING) {
            prefs.getInt("quaderni_draw_color_" + activeTab.id, Color.BLACK)
        } else {
            prefs.getInt("quaderni_text_color_" + activeTab.id, Color.parseColor("#111111"))
        }
        updateColorButtonTint(currentColor)
    }

    private fun updateColorButtonTint(color: Int) {
        ViewCompat.setBackgroundTintList(btnColor, ColorStateList.valueOf(color))
        val isLight = (Color.red(color) * 0.299 + Color.green(color) * 0.587 + Color.blue(color) * 0.114) > 128
        btnColor.setTextColor(if (isLight) Color.BLACK else Color.WHITE)
    }

    private fun updateFilofaxUI() {
        if (!::quaderniTopBar.isInitialized || !::notebookPageFrame.isInitialized) return

        isUpdatingUI = true
        try {
            quaderniTopBar.removeAllViews()
            val activeTab = filofaxTabs[currentFilofaxTabIndex]

            // Sfondo pagina impostato a #CFD39B
            notebookPageFrame.setBackgroundColor(Color.parseColor("#CFD39B"))

            // Carica e applica la filigrana specifica della pagina attiva
            val savedWatermark = prefs.getString("quaderni_watermark_" + activeTab.id + "_p" + currentPageIndex, WatermarkType.NONE.name) ?: WatermarkType.NONE.name
            val watermarkType = try {
                WatermarkType.valueOf(savedWatermark)
            } catch (e: Exception) {
                WatermarkType.NONE
            }
            quaderniWatermarkView.watermarkType = watermarkType

            // Pulisci subito il disegno residuo prima di caricare quello della pagina attiva
            quaderniDrawingView.clearAll()

            // Rimuovi eventuali testi posizionati precedenti
            removePlacedTextViews()

            // Carica titolo della pagina attiva
            val savedTitle = prefs.getString("quaderni_title_" + activeTab.id + "_p" + currentPageIndex, "") ?: ""
            etPageTitle.setText(savedTitle)

            // Carica testi posizionati della pagina attiva
            val savedTextsSerialized = prefs.getString("quaderni_placed_texts_" + activeTab.id + "_p" + currentPageIndex, "") ?: ""
            if (savedTextsSerialized.isNotEmpty()) {
                val items = savedTextsSerialized.split("\n---\n")
                for (item in items) {
                    val parts = item.split(",", limit = 4)
                    if (parts.size == 4) {
                        val x = parts[0].toFloatOrNull() ?: 0f
                        val y = parts[1].toFloatOrNull() ?: 0f
                        val color = parts[2].toIntOrNull() ?: Color.BLACK
                        val text = parts[3]
                        createNewPlacedTextView(x, y, text, color)
                    }
                }
            }

            val textColor = prefs.getInt("quaderni_text_color_" + activeTab.id, Color.parseColor("#111111"))
            val drawColor = prefs.getInt("quaderni_draw_color_" + activeTab.id, Color.BLACK)
            val strokeWidth = prefs.getFloat("quaderni_stroke_width_" + activeTab.id, 6f)

            etPageTitle.setTextColor(textColor)
            quaderniDrawingView.setColor(drawColor)
            quaderniDrawingView.setStrokeWidth(strokeWidth)

            // Carica il disegno specifico della pagina attiva
            loadDrawingForPage(activeTab.id, currentPageIndex)

            val dpToPx = fun(dp: Int): Int {
                return (dp * resources.displayMetrics.density).toInt()
            }

            // Costruisci la barra dei tab con le PAGINE del quaderno corrente
            for (i in 0 until pageCount) {
                val isSelected = (i == currentPageIndex)
                val pageNumText = "Pagina ${i + 1}"

                val pageTabView = android.widget.TextView(this).apply {
                    val tabHeight = if (isSelected) dpToPx(44) else dpToPx(36)
                    val params = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        tabHeight
                    ).apply {
                        setMargins(dpToPx(4), 0, dpToPx(4), 0)
                        gravity = android.view.Gravity.BOTTOM
                    }
                    layoutParams = params

                    text = pageNumText
                    textSize = if (isSelected) 13f else 11f
                    typeface = android.graphics.Typeface.DEFAULT_BOLD
                    gravity = android.view.Gravity.CENTER
                    setPadding(dpToPx(14), dpToPx(6), dpToPx(14), dpToPx(6))

                    val tabColor = Color.parseColor(activeTab.colorHex)
                    val tabDrawable = android.graphics.drawable.GradientDrawable().apply {
                        shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                        val topCorner = if (isSelected) dpToPx(12).toFloat() else dpToPx(10).toFloat()
                        cornerRadii = floatArrayOf(
                            topCorner, topCorner,
                            topCorner, topCorner,
                            0f, 0f,
                            0f, 0f
                        )
                        setColor(tabColor)
                        if (isSelected) {
                            setStroke(dpToPx(2), Color.WHITE)
                        }
                    }
                    background = tabDrawable
                    setTextColor(Color.WHITE)
                    alpha = if (isSelected) 1.0f else 0.85f
                    ViewCompat.setElevation(this, if (isSelected) dpToPx(6).toFloat() else 0f)

                    isClickable = true
                    isFocusable = true
                }

                pageTabView.setOnClickListener {
                    if (i != currentPageIndex) {
                        saveCurrentPageState()
                        currentPageIndex = i
                        prefs.edit().putInt("quaderni_current_page_" + activeTab.id, currentPageIndex).apply()
                        updateFilofaxUI()
                    }
                }

                quaderniTopBar.addView(pageTabView)
            }

            // Pulsante per aggiungere una nuova pagina (+ Nuova Pagina)
            val addPageView = android.widget.TextView(this).apply {
                val params = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    dpToPx(36)
                ).apply {
                    setMargins(dpToPx(8), 0, dpToPx(4), 0)
                    gravity = android.view.Gravity.BOTTOM
                }
                layoutParams = params

                text = "+ Nuova Pagina"
                textSize = 11f
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                gravity = android.view.Gravity.CENTER
                setPadding(dpToPx(14), dpToPx(6), dpToPx(14), dpToPx(6))

                val addDrawable = android.graphics.drawable.GradientDrawable().apply {
                    shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                    cornerRadius = dpToPx(8).toFloat()
                    setColor(Color.parseColor("#37474F"))
                }
                background = addDrawable
                setTextColor(Color.WHITE)
                isClickable = true
                isFocusable = true
            }

            addPageView.setOnClickListener {
                saveCurrentPageState()
                pageCount++
                currentPageIndex = pageCount - 1
                prefs.edit()
                    .putInt("quaderni_page_count_" + activeTab.id, pageCount)
                    .putInt("quaderni_current_page_" + activeTab.id, currentPageIndex)
                    .apply()
                updateFilofaxUI()
                Toast.makeText(this, "Creata Pagina $pageCount", Toast.LENGTH_SHORT).show()
            }

            quaderniTopBar.addView(addPageView)

        } finally {
            isUpdatingUI = false
        }

        updateModeUI()
    }

    private fun showRenameTabDialog(tab: FilofaxTab, fromPalette: Boolean) {
        val currentName = prefs.getString("quaderni_tab_name_" + tab.id, tab.name) ?: tab.name
        val input = EditText(this).apply {
            setText(currentName)
            setSelection(currentName.length)
            setSingleLine()
        }
        val container = FrameLayout(this).apply {
            val px = (16 * resources.displayMetrics.density).toInt()
            setPadding(px, px, px, px)
            addView(input)
        }

        AlertDialog.Builder(this)
            .setTitle("Rinomina Quaderno")
            .setMessage("Inserisci il nuovo nome per ${tab.name}:")
            .setView(container)
            .setPositiveButton("SALVA") { _, _ ->
                val newName = input.text.toString().trim()
                if (newName.isNotEmpty()) {
                    prefs.edit().putString("quaderni_tab_name_" + tab.id, newName).apply()
                    if (fromPalette) {
                        showStartupPalette()
                    } else {
                        updateFilofaxUI()
                    }
                    Toast.makeText(this, "Quaderno rinominato in: $newName", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Annulla", null)
            .show()
    }

    override fun onPause() {
        super.onPause()
    }

    private fun exportPageToDownloads(tab: FilofaxTab) {
        val frame = notebookPageFrame
        if (frame.width <= 0 || frame.height <= 0) return

        val displayName = prefs.getString("quaderni_tab_name_" + tab.id, tab.name) ?: tab.name
        val safeTabName = "${displayName}_Pagina_${currentPageIndex + 1}".replace(Regex("[^a-zA-Z0-9_-]"), "_")

        // 1. Esporta in PDF
        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(frame.width, frame.height, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        frame.draw(page.canvas)
        pdfDocument.finishPage(page)

        savePdfFileToQuaderniFolder("$safeTabName.pdf", pdfDocument)
        pdfDocument.close()

        // 2. Esporta in PNG
        savePngFileToQuaderniFolder("$safeTabName.png", frame)
    }

    private fun savePdfFileToQuaderniFolder(fileName: String, pdfDocument: PdfDocument) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val contentResolver = applicationContext.contentResolver
                val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)

                val selection = "${MediaStore.MediaColumns.DISPLAY_NAME} = ? AND ${MediaStore.MediaColumns.RELATIVE_PATH} = ?"
                val selectionArgs = arrayOf(fileName, "${Environment.DIRECTORY_DOWNLOADS}/quaderni/")

                var existingUri: Uri? = null
                contentResolver.query(collection, arrayOf(MediaStore.MediaColumns._ID), selection, selectionArgs, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val id = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID))
                        existingUri = ContentUris.withAppendedId(collection, id)
                    }
                }

                val targetUri = existingUri ?: run {
                    val values = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                        put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                        put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/quaderni")
                    }
                    contentResolver.insert(collection, values)
                }

                targetUri?.let { uri ->
                    contentResolver.openOutputStream(uri, "rwt")?.use { outStream ->
                        pdfDocument.writeTo(outStream)
                    }
                }
            } else {
                val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                val quaderniDir = File(downloadsDir, "quaderni")
                if (!quaderniDir.exists()) quaderniDir.mkdirs()
                val file = File(quaderniDir, fileName)
                FileOutputStream(file).use { outStream ->
                    pdfDocument.writeTo(outStream)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun savePngFileToQuaderniFolder(fileName: String, frame: View) {
        try {
            if (frame.width <= 0 || frame.height <= 0) return
            val bitmap = Bitmap.createBitmap(frame.width, frame.height, Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bitmap)
            frame.draw(canvas)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val contentResolver = applicationContext.contentResolver
                val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)

                val selection = "${MediaStore.MediaColumns.DISPLAY_NAME} = ? AND ${MediaStore.MediaColumns.RELATIVE_PATH} = ?"
                val selectionArgs = arrayOf(fileName, "${Environment.DIRECTORY_DOWNLOADS}/quaderni/")

                var existingUri: Uri? = null
                contentResolver.query(collection, arrayOf(MediaStore.MediaColumns._ID), selection, selectionArgs, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val id = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID))
                        existingUri = ContentUris.withAppendedId(collection, id)
                    }
                }

                val targetUri = existingUri ?: run {
                    val values = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                        put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
                        put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/quaderni")
                    }
                    contentResolver.insert(collection, values)
                }

                targetUri?.let { uri ->
                    contentResolver.openOutputStream(uri, "rwt")?.use { outStream ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, outStream)
                    }
                }
            } else {
                val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                val quaderniDir = File(downloadsDir, "quaderni")
                if (!quaderniDir.exists()) quaderniDir.mkdirs()
                val file = File(downloadsDir, fileName)
                FileOutputStream(file).use { outStream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, outStream)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemUI()
    }

    private fun hideSystemUI() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowCompat.setDecorFitsSystemWindows(window, false)
            val controller = WindowInsetsControllerCompat(window, window.decorView)
            controller.hide(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_FULLSCREEN)
        }
    }

    private fun showColorPickerDialog() {
        val activeTab = filofaxTabs[currentFilofaxTabIndex]
        val isDrawing = (currentMode == AppMode.DRAWING)
        var tempColor = if (isDrawing) {
            prefs.getInt("quaderni_draw_color_" + activeTab.id, Color.BLACK)
        } else {
            prefs.getInt("quaderni_text_color_" + activeTab.id, Color.parseColor("#111111"))
        }

        val colorPickerView = ColorPickerView(this)
        val rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(colorPickerView, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        }

        val titleText = if (isDrawing) "Scegli Colore Disegno" else "Scegli Colore Testo"

        AlertDialog.Builder(this)
            .setTitle(titleText)
            .setView(rootLayout)
            .setPositiveButton("OK") { _, _ ->
                if (isDrawing) {
                    quaderniDrawingView.setColor(tempColor)
                    prefs.edit().putInt("quaderni_draw_color_" + activeTab.id, tempColor).apply()
                } else {
                    etPageTitle.setTextColor(tempColor)
                    prefs.edit().putInt("quaderni_text_color_" + activeTab.id, tempColor).apply()
                    for (i in 0 until notebookPageFrame.childCount) {
                        val child = notebookPageFrame.getChildAt(i)
                        if (child is EditText && child != etPageTitle) {
                            child.setTextColor(tempColor)
                        }
                    }
                }
                updateColorButtonTint(tempColor)
            }
            .setNegativeButton("Annulla", null)
            .create().apply {
                colorPickerView.setOnColorSelectedListener { color -> tempColor = color }
                show()
            }
    }
}
