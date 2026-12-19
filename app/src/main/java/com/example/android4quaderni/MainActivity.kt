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
import android.widget.Button
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import android.os.Environment
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.content.ContentValues
import android.provider.MediaStore
import android.os.Build
import android.widget.LinearLayout
import android.widget.FrameLayout
import android.widget.EditText
import android.content.res.ColorStateList
import android.content.SharedPreferences

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: SharedPreferences

    // Quaderni Agenda Filofax con sfondi pastello coordinati
    data class FilofaxTab(
        val id: String,
        val name: String,
        val colorHex: String,
        val bgPastelHex: String
    )

    private val filofaxTabs = listOf(
        FilofaxTab("note", "NOTE", "#E53935", "#FFEBEE"),       // Rosso -> Rosa tenue pastello
        FilofaxTab("impegni", "IMPEGNI", "#FB8C00", "#FFF3E0"),   // Arancione -> Pesca pastello
        FilofaxTab("idee", "IDEE", "#FDD835", "#FFFDE7"),       // Giallo -> Giallo burro pastello
        FilofaxTab("contatti", "CONTATTI", "#43A047", "#E8F5E9"), // Verde -> Menta pastello
        FilofaxTab("progetti", "PROGETTI", "#1E88E5", "#E3F2FD"), // Blu -> Ghiaccio pastello
        FilofaxTab("spese", "SPESE", "#8E24AA", "#F3E5F5"),     // Viola -> Lavanda pastello
        FilofaxTab("diario", "DIARIO", "#D81B60", "#FCE4EC")     // Rosa -> Rosa cipria pastello
    )

    private var currentFilofaxTabIndex = 0
    private var isDrawingMode = false
    private var lastTabClickTime = 0L
    private var lastClickedTabIndex = -1

    private lateinit var etQuaderniContent: EditText
    private lateinit var quaderniTopBar: LinearLayout
    private lateinit var notebookPageFrame: FrameLayout
    private lateinit var quaderniDrawingView: DrawingView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        hideSystemUI()
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        
        prefs = getSharedPreferences("RemotePrefs", MODE_PRIVATE)

        quaderniTopBar = findViewById(R.id.quaderniTopBar)
        etQuaderniContent = findViewById(R.id.etQuaderniContent)
        notebookPageFrame = findViewById(R.id.notebookPageFrame)
        quaderniDrawingView = findViewById(R.id.quaderniDrawingView)

        val drawingControlsBar = findViewById<LinearLayout>(R.id.drawingControlsBar)
        val btnToggleDrawingMode = findViewById<Button>(R.id.btnToggleDrawingMode)

        val btnDrawingColor = findViewById<Button>(R.id.btnDrawingColor)
        val btnDrawingClear = findViewById<Button>(R.id.btnDrawingClear)
        val btnDrawingSave = findViewById<Button>(R.id.btnDrawingSave)

        // Salvataggio automatico continuo ad ogni modifica del testo
        etQuaderniContent.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                saveCurrentFilofaxNote()
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })

        fun updateDrawingModeUI() {
            if (isDrawingMode) {
                quaderniDrawingView.visibility = View.VISIBLE
                drawingControlsBar.visibility = View.VISIBLE
                btnToggleDrawingMode.text = "TESTO"
                ViewCompat.setBackgroundTintList(btnToggleDrawingMode, ColorStateList.valueOf(Color.parseColor("#9C27B0")))
            } else {
                quaderniDrawingView.visibility = View.GONE
                drawingControlsBar.visibility = View.GONE
                btnToggleDrawingMode.text = "DISEGNO"
                ViewCompat.setBackgroundTintList(btnToggleDrawingMode, ColorStateList.valueOf(Color.parseColor("#2196F3")))
            }
        }

        btnToggleDrawingMode.setOnClickListener {
            isDrawingMode = !isDrawingMode
            updateDrawingModeUI()
        }

        btnDrawingColor.setOnClickListener {
            showColorPickerDialog(quaderniDrawingView)
        }

        btnDrawingClear.setOnClickListener {
            val activeTab = filofaxTabs[currentFilofaxTabIndex]
            val pastelColor = Color.parseColor(activeTab.bgPastelHex)
            quaderniDrawingView.clearAll(pastelColor)
            Toast.makeText(this, "Disegno cancellato", Toast.LENGTH_SHORT).show()
        }

        btnDrawingSave.setOnClickListener {
            saveDrawing(quaderniDrawingView)
        }

        // Avvio diretto con Quaderni
        updateFilofaxUI()
        updateDrawingModeUI()
    }

    private fun saveCurrentFilofaxNote() {
        if (!::etQuaderniContent.isInitialized || filofaxTabs.isEmpty()) return
        val activeTab = filofaxTabs[currentFilofaxTabIndex]
        val textToSave = etQuaderniContent.text.toString()
        prefs.edit().putString("quaderni_note_" + activeTab.id, textToSave).apply()
    }

    private fun updateFilofaxUI() {
        if (!::quaderniTopBar.isInitialized || !::etQuaderniContent.isInitialized || !::notebookPageFrame.isInitialized) return
        quaderniTopBar.removeAllViews()
        val activeTab = filofaxTabs[currentFilofaxTabIndex]

        // Imposta lo sfondo pastello coordinato alla categoria
        val pastelColor = Color.parseColor(activeTab.bgPastelHex)
        notebookPageFrame.setBackgroundColor(pastelColor)
        quaderniDrawingView.clearAll(pastelColor)

        val savedNote = prefs.getString("quaderni_note_" + activeTab.id, "") ?: ""
        etQuaderniContent.setText(savedNote)
        etQuaderniContent.setSelection(savedNote.length)

        val dpToPx = fun(dp: Int): Int {
            return (dp * resources.displayMetrics.density).toInt()
        }

        for ((index, tab) in filofaxTabs.withIndex()) {
            val isSelected = (index == currentFilofaxTabIndex)

            val displayName = prefs.getString("quaderni_tab_name_" + tab.id, tab.name) ?: tab.name

            val tabView = android.widget.TextView(this).apply {
                val tabHeight = if (isSelected) dpToPx(44) else dpToPx(36)
                val params = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    tabHeight
                ).apply {
                    setMargins(dpToPx(4), 0, dpToPx(4), 0)
                    gravity = android.view.Gravity.BOTTOM
                }
                layoutParams = params

                text = displayName
                textSize = if (isSelected) 13f else 11f
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                gravity = android.view.Gravity.CENTER
                setPadding(dpToPx(16), dpToPx(6), dpToPx(16), dpToPx(6))

                val tabColor = Color.parseColor(tab.colorHex)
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

                val isLightBg = (tab.name == "IDEE" || tab.colorHex == "#FDD835")
                setTextColor(if (isLightBg) Color.BLACK else Color.WHITE)

                alpha = if (isSelected) 1.0f else 0.85f
                ViewCompat.setElevation(this, if (isSelected) dpToPx(6).toFloat() else 0f)

                isClickable = true
                isFocusable = true
            }

            tabView.setOnClickListener {
                val now = System.currentTimeMillis()
                if (index == lastClickedTabIndex && (now - lastTabClickTime) < 350) {
                    // Doppio tocco: apri dialog per rinominare il tab
                    lastTabClickTime = 0L
                    lastClickedTabIndex = -1
                    showRenameTabDialog(tab)
                } else {
                    lastTabClickTime = now
                    lastClickedTabIndex = index
                    saveCurrentFilofaxNote()
                    currentFilofaxTabIndex = index
                    updateFilofaxUI()
                }
            }

            quaderniTopBar.addView(tabView)
        }
    }

    private fun showRenameTabDialog(tab: FilofaxTab) {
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
            .setTitle("Rinomina Tab")
            .setMessage("Inserisci il nuovo nome per la sezione ${tab.name}:")
            .setView(container)
            .setPositiveButton("SALVA") { _, _ ->
                val newName = input.text.toString().trim()
                if (newName.isNotEmpty()) {
                    prefs.edit().putString("quaderni_tab_name_" + tab.id, newName).apply()
                    updateFilofaxUI()
                    Toast.makeText(this, "Sezione rinominata in: $newName", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Annulla", null)
            .show()
    }

    override fun onPause() {
        super.onPause()
        saveCurrentFilofaxNote()
    }

    private fun saveDrawing(drawingView: DrawingView) {
        val bitmap = drawingView.getBitmap() ?: return
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val fileName = "Disegno_" + timeStamp + ".png"
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "DCIM/disegni")
                }
                val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                uri?.let {
                    contentResolver.openOutputStream(it)?.use { stream ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                    }
                    Toast.makeText(this, "Salvato in Galleria", Toast.LENGTH_SHORT).show()
                }
            } else {
                val directory = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM), "disegni")
                if (!directory.exists()) directory.mkdirs()
                val file = File(directory, fileName)
                FileOutputStream(file).use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                }
                Toast.makeText(this, "Salvato in Galleria", Toast.LENGTH_SHORT).show()
                android.media.MediaScannerConnection.scanFile(this, arrayOf(file.absolutePath), null, null)
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Errore salvataggio disegno", Toast.LENGTH_SHORT).show()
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

    private fun showColorPickerDialog(drawingView: DrawingView) {
        val colorPickerView = ColorPickerView(this)
        val rootLayout = LinearLayout(this)
        rootLayout.orientation = LinearLayout.VERTICAL
        rootLayout.addView(colorPickerView, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        var tempColor = Color.BLACK
        AlertDialog.Builder(this).setTitle("Scegli Colore Disegno").setView(rootLayout)
            .setPositiveButton("OK") { _, _ -> drawingView.setColor(tempColor) }
            .setNegativeButton("Annulla", null)
            .create().apply {
                colorPickerView.setOnColorSelectedListener { color -> tempColor = color }
                show()
            }
    }
}
