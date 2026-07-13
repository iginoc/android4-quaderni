package com.example.android4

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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.content.ContentValues
import android.provider.MediaStore
import android.os.Build
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.ImageView
import android.widget.GridView
import android.widget.LinearLayout
import android.widget.AbsListView
import android.widget.EditText
import android.widget.ToggleButton
import android.Manifest
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import android.content.res.ColorStateList
import java.util.ArrayList
import android.content.Context
import android.hardware.ConsumerIrManager
import android.content.SharedPreferences
import android.media.audiofx.Visualizer
import android.media.AudioRecord
import android.media.AudioFormat
import android.media.MediaRecorder
import android.util.Log

import java.util.HashMap
import android.widget.SeekBar

class MainActivity : AppCompatActivity() {
    
    private val STORAGE_PERMISSION_CODE = 101
    private val AUDIO_PERMISSION_CODE = 102
    private var isEditRemoteMode = false
    private var irManager: ConsumerIrManager? = null
    private lateinit var prefs: SharedPreferences
    
    private var visualizer: Visualizer? = null
    private var audioRecord: AudioRecord? = null
    private var recordingThread: Thread? = null
    private var lastTransmissionTime = 0L
    private val TRANSMISSION_INTERVAL = 200L
    private var musicSensitivity = 1500 // Valore predefinito dello slider
    private var selectedMusicColorIndex = -1 // -1 per Multicolor, altrimenti indice di rgbCodes

    private val rgbNames = arrayOf(
        "Lum +", "Lum -", "OFF", "ON",
        "Rosso", "Verde", "Blu", "Bianco",
        "Arancione", "Verde Ch", "Blu Ch", "Flash",
        "Ambra", "Ciano", "Viola Ch", "Strobe",
        "Giallo", "Lime", "Fucsia", "Fade",
        "Giallo Ch", "Turchese", "Viola", "Smooth"
    )
    private val rgbCodes = longArrayOf(
        0x00F700FFL, 0x00F7807FL, 0x00F740BFL, 0x00F7C03FL,
        0x00F720DFL, 0x00F7A05FL, 0x00F7609FL, 0x00F7E01FL,
        0x00F710EFL, 0x00F7906FL, 0x00F750AFL, 0x00F7D02FL,
        0x00F730CFL, 0x00F7B04FL, 0x00F7708FL, 0x00F7F00FL,
        0x00F708F7L, 0x00F78877L, 0x00F748B7L, 0x00F7C837L,
        0x00F728D7L, 0x00F7A857L, 0x00F76897L, 0x00F7E817L
    )

    private var visualizerView: MusicVisualizerView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        hideSystemUI()
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        
        prefs = getSharedPreferences("RemotePrefs", Context.MODE_PRIVATE)
        irManager = getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager
        
        checkPermissions()

        visualizerView = findViewById(R.id.visualizerView)

        val selectionLayout = findViewById<View>(R.id.selectionLayout)
        val drawingContainer = findViewById<View>(R.id.drawingContainer)
        val remoteLayout = findViewById<View>(R.id.remoteLayout)
        val toggleLayout = findViewById<View>(R.id.toggleLayout)
        val roombaLayout = findViewById<View>(R.id.roombaLayout)

        val btnDrawingMode = findViewById<Button>(R.id.btnDrawingMode)
        val btnRemoteMode = findViewById<Button>(R.id.btnRemoteMode)
        val btnToggleMode = findViewById<Button>(R.id.btnToggleMode)
        val btnRoombaMode = findViewById<Button>(R.id.btnRoombaMode)

        val drawingView = findViewById<DrawingView>(R.id.drawingView)
        val btnClear = findViewById<Button>(R.id.btnClear)
        val btnColor = findViewById<Button>(R.id.btnColor)
        val btnSave = findViewById<Button>(R.id.btnSave)
        val btnLoad = findViewById<Button>(R.id.btnLoad)
        val btnExitDrawing = findViewById<Button>(R.id.btnExitDrawing)
        val btnExitRemote = findViewById<Button>(R.id.btnExitRemote)
        val btnEditRemote = findViewById<Button>(R.id.btnEditRemote)
        val btnExitToggle = findViewById<Button>(R.id.btnExitToggle)
        val btnExitRoomba = findViewById<Button>(R.id.btnExitRoomba)
        
        val btnRoombaPower = findViewById<Button>(R.id.btnRoombaPower)
        val btnRoombaClean = findViewById<Button>(R.id.btnRoombaClean)
        val btnRoombaSpot = findViewById<Button>(R.id.btnRoombaSpot)
        val btnRoombaDock = findViewById<Button>(R.id.btnRoombaDock)
        val btnRoombaUp = findViewById<Button>(R.id.btnRoombaUp)
        val btnRoombaLeft = findViewById<Button>(R.id.btnRoombaLeft)
        val btnRoombaRight = findViewById<Button>(R.id.btnRoombaRight)
        val mainToggleButton = findViewById<ToggleButton>(R.id.mainToggleButton)
        val sensitivitySeekBar = findViewById<android.widget.SeekBar>(R.id.sensitivitySeekBar)
        val musicColorGrid = findViewById<GridView>(R.id.musicColorGrid)

        // Setup della griglia colori per la modalità musica
        val musicColors = ArrayList<String>()
        musicColors.add("MULTI")
        // Aggiungiamo solo i nomi dei colori statici (saltando indici 0, 1, 2, 3 e automatismi)
        for (i in 4..22) {
            if (i != 11 && i != 15 && i != 19) {
                musicColors.add(rgbNames[i])
            }
        }

        val musicCodesMap = ArrayList<Int>()
        musicCodesMap.add(-1) // Indice speciale per Multicolor
        for (i in 4..22) {
            if (i != 11 && i != 15 && i != 19) {
                musicCodesMap.add(i)
            }
        }

        // Mappa dei colori per lo sfondo dei bottoni usando HashMap per compatibilità
        val colorValueMap = HashMap<String, String>()
        colorValueMap.put("Rosso", "#FF0000"); colorValueMap.put("Verde", "#00FF00")
        colorValueMap.put("Blu", "#0000FF"); colorValueMap.put("Bianco", "#FFFFFF")
        colorValueMap.put("Arancione", "#FFA500"); colorValueMap.put("Verde Ch", "#90EE90")
        colorValueMap.put("Blu Ch", "#ADD8E6"); colorValueMap.put("Ambra", "#FFBF00")
        colorValueMap.put("Ciano", "#00FFFF"); colorValueMap.put("Viola Ch", "#EE82EE")
        colorValueMap.put("Giallo", "#FFFF00"); colorValueMap.put("Lime", "#32CD32")
        colorValueMap.put("Fucsia", "#FF00FF"); colorValueMap.put("Giallo Ch", "#FFFACD")
        colorValueMap.put("Turchese", "#40E0D0"); colorValueMap.put("Viola", "#800080")

        musicColorGrid.adapter = object : BaseAdapter() {
            override fun getCount(): Int = musicColors.size
            override fun getItem(position: Int): Any = musicColors[position]
            override fun getItemId(position: Int): Long = position.toLong()
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val btn = (convertView as? Button) ?: Button(this@MainActivity).apply {
                    textSize = 7f
                    setPadding(0, 0, 0, 0)
                }
                val name = musicColors[position]
                btn.text = name
                
                // Applica lo sfondo colorato
                val bgColorHex = colorValueMap.get(name) ?: "#444444"
                val bgColor = Color.parseColor(bgColorHex)
                btn.setBackgroundColor(bgColor)
                
                // Testo leggibile
                if (name == "Bianco" || name == "Giallo Ch" || name == "MULTI" || name == "Giallo" || name == "Lime" || name == "Ciano" || name == "Turchese") {
                    btn.setTextColor(Color.BLACK)
                } else {
                    btn.setTextColor(Color.WHITE)
                }

                if (musicCodesMap[position] == selectedMusicColorIndex) {
                    btn.alpha = 0.5f
                    btn.text = "●"
                } else {
                    btn.alpha = 1.0f
                }
                
                btn.setOnClickListener {
                    selectedMusicColorIndex = musicCodesMap[position]
                    if (selectedMusicColorIndex != -1) {
                        transmitRaw(hexToNec(rgbCodes[selectedMusicColorIndex]), name)
                    }
                    notifyDataSetChanged()
                }
                return btn
            }
        }

        sensitivitySeekBar.setOnSeekBarChangeListener(object : android.widget.SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: android.widget.SeekBar?, progress: Int, fromUser: Boolean) {
                // Invertiamo il valore: più alto è lo slider, più è "sensibile" (soglia più bassa)
                // Max slider 3000 -> Soglia 0 (massima sensibilità)
                // Min slider 0 -> Soglia 3000 (minima sensibilità)
                musicSensitivity = 3000 - progress
            }
            override fun onStartTrackingTouch(seekBar: android.widget.SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: android.widget.SeekBar?) {}
        })

        for (i in 1..34) {
            val resId = resources.getIdentifier("btnR" + i, "id", packageName)
            if (resId != 0) {
                val btn = findViewById<Button>(resId)
                if (btn != null) {
                    if (i > 10) {
                        val rgbIndex = i - 11
                        if (!prefs.contains("btn_name_" + btn.id)) {
                            prefs.edit().putString("btn_name_" + btn.id, rgbNames[rgbIndex]).apply()
                            prefs.edit().putString("btn_ir_" + btn.id, hexToNec(rgbCodes[rgbIndex])).apply()
                        }
                    }

                    val savedName = prefs.getString("btn_name_" + btn.id, null)
                    if (savedName != null) {
                        btn.text = savedName
                    }

                    btn.setOnClickListener {
                        if (isEditRemoteMode) {
                            showRenameAndIrDialog(btn)
                        } else {
                            transmitIrSignal(btn)
                        }
                    }
                }
            }
        }

        btnDrawingMode.setOnClickListener {
            selectionLayout.visibility = View.GONE
            drawingContainer.visibility = View.VISIBLE
        }

        btnRemoteMode.setOnClickListener {
            selectionLayout.visibility = View.GONE
            remoteLayout.visibility = View.VISIBLE
        }

        btnToggleMode.setOnClickListener {
            selectionLayout.visibility = View.GONE
            toggleLayout.visibility = View.VISIBLE
        }

        btnRoombaMode.setOnClickListener {
            selectionLayout.visibility = View.GONE
            roombaLayout.visibility = View.VISIBLE
        }

        btnExitDrawing.setOnClickListener {
            drawingContainer.visibility = View.GONE
            selectionLayout.visibility = View.VISIBLE
        }

        val originalEditBtnColor = ViewCompat.getBackgroundTintList(btnEditRemote)

        btnExitRemote.setOnClickListener {
            remoteLayout.visibility = View.GONE
            selectionLayout.visibility = View.VISIBLE
            isEditRemoteMode = false
            ViewCompat.setBackgroundTintList(btnEditRemote, originalEditBtnColor)
        }

        btnExitToggle.setOnClickListener {
            stopVisualizer()
            mainToggleButton.isChecked = false
            toggleLayout.visibility = View.GONE
            selectionLayout.visibility = View.VISIBLE
        }

        btnExitRoomba.setOnClickListener {
            roombaLayout.visibility = View.GONE
            selectionLayout.visibility = View.VISIBLE
        }

        btnRoombaPower.setOnClickListener { transmitRaw(roombaCodeToPattern(138), "Roomba POWER") }
        btnRoombaClean.setOnClickListener { transmitRaw(roombaCodeToPattern(136), "Roomba CLEAN") }
        btnRoombaSpot.setOnClickListener { transmitRaw(roombaCodeToPattern(132), "Roomba SPOT") }
        btnRoombaDock.setOnClickListener { transmitRaw(roombaCodeToPattern(143), "Roomba DOCK") }
        btnRoombaUp.setOnClickListener { transmitRaw(roombaCodeToPattern(130), "Roomba AVANTI") }
        btnRoombaLeft.setOnClickListener { transmitRaw(roombaCodeToPattern(129), "Roomba SINISTRA") }
        btnRoombaRight.setOnClickListener { transmitRaw(roombaCodeToPattern(131), "Roomba DESTRA") }

        btnEditRemote.setOnClickListener {
            isEditRemoteMode = !isEditRemoteMode
            if (isEditRemoteMode) {
                ViewCompat.setBackgroundTintList(btnEditRemote, ColorStateList.valueOf(Color.YELLOW))
                Toast.makeText(this, "Tocca un pulsante per configurare", Toast.LENGTH_SHORT).show()
            } else {
                ViewCompat.setBackgroundTintList(btnEditRemote, originalEditBtnColor)
            }
        }

        mainToggleButton.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                    // Invia codice ON (indice 3 nell'array rgbCodes) prima di iniziare
                    transmitRaw(hexToNec(rgbCodes[3]), "ON")
                    startVisualizer()
                } else {
                    ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), AUDIO_PERMISSION_CODE)
                    mainToggleButton.isChecked = false
                }
            } else {
                stopVisualizer()
                // Invia codice OFF (indice 2 nell'array rgbCodes) dopo aver fermato
                transmitRaw(hexToNec(rgbCodes[2]), "OFF")
            }
        }

        val stylusTouchListener = View.OnTouchListener { view, event ->
            val isStylus = event.getToolType(0) == android.view.MotionEvent.TOOL_TYPE_STYLUS
            if (isStylus) {
                if (event.action == android.view.MotionEvent.ACTION_UP) {
                    view.performClick()
                }
                true
            } else {
                false
            }
        }

        btnClear.setOnTouchListener(stylusTouchListener)
        btnColor.setOnTouchListener(stylusTouchListener)
        btnSave.setOnTouchListener(stylusTouchListener)
        btnLoad.setOnTouchListener(stylusTouchListener)
        btnExitDrawing.setOnTouchListener(stylusTouchListener)

        btnClear.setOnClickListener { showBackgroundColorPickerDialog(drawingView) }
        btnColor.setOnClickListener { showColorPickerDialog(drawingView) }
        
        btnSave.setOnClickListener { saveDrawing(drawingView) }
        btnLoad.setOnClickListener { showImageGridDialog(drawingView) }
    }

    private fun startVisualizer() {
        Log.d("MusicIR", "Avvio processamento audio con visualizzazione...")
        try {
            stopVisualizer()
            
            val sampleRate = 44100
            val channelConfig = AudioFormat.CHANNEL_IN_MONO
            val audioFormat = AudioFormat.ENCODING_PCM_16BIT
            val minBufSize = AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat)
            
            if (minBufSize <= 0) return

            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                return
            }

            val ar = AudioRecord(MediaRecorder.AudioSource.MIC, sampleRate, channelConfig, audioFormat, minBufSize)
            if (ar.state != AudioRecord.STATE_INITIALIZED) {
                ar.release()
                Toast.makeText(this, "Microfono non disponibile", Toast.LENGTH_SHORT).show()
                return
            }
            audioRecord = ar
            
            ar.startRecording()
            
            visualizer = null 
            
            val thread = Thread {
                val buffer = ShortArray(minBufSize)
                while (audioRecord != null && audioRecord?.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    try {
                        val read = audioRecord?.read(buffer, 0, buffer.size) ?: 0
                        if (read > 0) {
                            // Aggiorna la vista del visualizzatore a schermo
                            visualizerView?.updateAmplitudes(buffer, read)

                            processManualAudio(buffer, read)
                        }
                    } catch (e: Exception) {
                        break
                    }
                }
            }
            recordingThread = thread
            thread.start()

            Toast.makeText(this, "Sincronizzazione Musica Attiva", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Log.e("MusicIR", "Errore avvio", e)
            stopVisualizer()
        }
    }

    private fun stopVisualizer() {
        try {
            val v = visualizer
            if (v != null) {
                try { v.setEnabled(false) } catch (e: Exception) {}
                v.release()
            }
            visualizer = null
            
            val ar = audioRecord
            if (ar != null) {
                if (ar.state == AudioRecord.STATE_INITIALIZED) {
                    try { ar.stop() } catch (e: Exception) {}
                }
                ar.release()
            }
            audioRecord = null
            recordingThread = null
        } catch (e: Exception) {
            Log.e("MusicIR", "Error stopping visualizer", e)
        }
    }

    private fun roombaCodeToPattern(code: Int): String {
        val pattern = ArrayList<Int>()
        // Header
        pattern.add(3000)
        pattern.add(1000)
        
        // 8 bits MSB first
        for (i in 7 downTo 0) {
            val bit = (code shr i) and 1
            if (bit == 1) {
                pattern.add(3000)
                pattern.add(1000)
            } else {
                pattern.add(1000)
                pattern.add(3000)
            }
        }
        
        val sb = StringBuilder()
        for (i in 0 until pattern.size) {
            sb.append(pattern[i])
            if (i < pattern.size - 1) sb.append(",")
        }
        return sb.toString()
    }

    private fun hexToNec(hex: Long): String {
        val pattern = ArrayList<Int>()
        pattern.add(9000)
        pattern.add(4500)
        for (i in 0..31) {
            val bit = (hex ushr (31 - i)) and 1L
            pattern.add(560)
            if (bit == 1L) pattern.add(1690) else pattern.add(560)
        }
        pattern.add(560)
        
        val sb = StringBuilder()
        for (i in 0 until pattern.size) {
            sb.append(pattern.get(i))
            if (i < pattern.size - 1) sb.append(",")
        }
        return sb.toString()
    }

    private fun transmitRaw(patternStr: String?, label: String? = null) {
        if (patternStr == null || patternStr.trim().isEmpty()) {
            if (label != null) Toast.makeText(this, "Vuoto", Toast.LENGTH_SHORT).show()
            return
        }
        val manager = irManager
        if (manager == null || !manager.hasIrEmitter()) {
            if (label != null) Toast.makeText(this, "No IR", Toast.LENGTH_SHORT).show()
            Log.e("MusicIR", "Trasmissione fallita: Nessun emettitore IR trovato")
            return
        }
        try {
            val parts = patternStr.split(",")
            val pattern = IntArray(parts.size)
            for (i in parts.indices) {
                pattern[i] = parts[i].trim().toInt()
            }
            manager.transmit(38000, pattern)
            Log.d("MusicIR", "IR TRASMESSO: ${label ?: "Musica Sync"}")
            if (label != null) {
                runOnUiThread {
                    Toast.makeText(this, "Inviato: $label", Toast.LENGTH_SHORT).show()
                }
            }
        } catch (e: Exception) {
            Log.e("MusicIR", "Errore trasmissione IR", e)
            if (label != null) {
                runOnUiThread {
                    Toast.makeText(this, "Errore", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun transmitIrSignal(button: Button) {
        transmitRaw(prefs.getString("btn_ir_" + button.id, null), button.text.toString())
    }

    private fun processMusicAndTransmit(fft: ByteArray) {
        val now = System.currentTimeMillis()
        if (now - lastTransmissionTime < TRANSMISSION_INTERVAL) return

        var maxMag = 0f
        var maxIndex = -1
        
        val limit = fft.size / 2
        for (i in 1 until limit) {
            val re = fft[2 * i].toInt().toFloat()
            val im = fft[2 * i + 1].toInt().toFloat()
            val mag = Math.sqrt((re * re + im * im).toDouble()).toFloat()
            if (mag > maxMag) {
                maxMag = mag
                maxIndex = i
            }
        }

        if (maxMag < 8) return 

        Log.d("MusicIR", "Triggering IR. MaxMag: $maxMag, Index: $maxIndex")

        // Usa i codici definiti nell'array rgbCodes
        val code: Long = when {
            maxIndex < 5 -> rgbCodes[4]  // Rosso (Rosso nell'array)
            maxIndex < 12 -> rgbCodes[5] // Verde (Verde nell'array)
            maxIndex < 25 -> rgbCodes[6] // Blu (Blu nell'array)
            else -> rgbCodes[23]         // Smooth (Smooth nell'array)
        }

        transmitRaw(hexToNec(code))
        lastTransmissionTime = now
    }

    private fun processManualAudio(buffer: ShortArray, read: Int) {
        val now = System.currentTimeMillis()
        if (now - lastTransmissionTime < TRANSMISSION_INTERVAL) return

        var maxAmp = 0
        var sumAbs = 0L
        for (i in 0 until read) {
            val abs = Math.abs(buffer[i].toInt())
            if (abs > maxAmp) maxAmp = abs
            sumAbs += abs
        }
        
        val avgAmp = if (read > 0) sumAbs / read else 0

        // Usa il valore della sensibilità impostato dallo slider
        // maxAmp è il picco, lo compariamo con musicSensitivity
        if (maxAmp > musicSensitivity || avgAmp > (musicSensitivity / 3)) { 
            Log.d("MusicIR", "Rilevato suono - Max: $maxAmp, Soglia: $musicSensitivity")
            
            val code = if (selectedMusicColorIndex == -1) {
                // Modalità Multicolor: cicla tra i colori (Rosso, Verde, Blu, e altri statici)
                val colors = intArrayOf(4, 5, 6, 8, 9, 10, 12, 13, 14, 16, 17, 18, 20, 21, 22)
                val colorIndex = ((now / TRANSMISSION_INTERVAL) % colors.size).toInt()
                rgbCodes[colors[colorIndex]]
            } else {
                // Modalità Colore Unico: invia ON per far lampeggiare il colore precedentemente impostato
                rgbCodes[3] // Codice ON
            }
            
            val necPattern = hexToNec(code)
            
            try {
                transmitRaw(necPattern)
                // Se siamo in modalità colore unico, inviamo OFF dopo un brevissimo tempo per creare il lampeggio
                if (selectedMusicColorIndex != -1) {
                    val offThread = Thread {
                        try { Thread.sleep(100) } catch (e: Exception) {}
                        runOnUiThread { transmitRaw(hexToNec(rgbCodes[2])) } // Codice OFF
                    }
                    offThread.start()
                }
            } catch (e: Exception) {
                runOnUiThread { transmitRaw(necPattern) }
            }
            lastTransmissionTime = now
        }
    }

    private fun showRenameAndIrDialog(button: Button) {
        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(50, 20, 50, 20)
        val nameInput = EditText(this)
        nameInput.hint = "Nome"
        nameInput.setText(button.text)
        layout.addView(nameInput)
        val irInput = EditText(this)
        irInput.hint = "Pattern IR"
        irInput.setText(prefs.getString("btn_ir_" + button.id, ""))
        layout.addView(irInput)
        
        val btnRow = LinearLayout(this)
        val btnV1 = Button(this)
        btnV1.text = "Vortice P1"
        btnV1.setOnClickListener { irInput.setText("1250,450,1250,450,450,1250,450,1250,1250,450,450,1250,450,1250,1250,450,450,1250,1250,450,450,1250,1250,450,450,1250,450,1250,450,1250,450,1250,450") }
        
        val btnRGB = Button(this)
        btnRGB.text = "RGB LED 24"
        btnRGB.setOnClickListener { showRGBMenu(nameInput, irInput) }
        
        btnRow.addView(btnV1)
        btnRow.addView(btnRGB)
        layout.addView(btnRow)

        AlertDialog.Builder(this).setTitle("Configura").setView(layout)
            .setPositiveButton("Salva") { _, _ ->
                button.text = nameInput.text.toString()
                prefs.edit().putString("btn_name_" + button.id, button.text.toString()).apply()
                prefs.edit().putString("btn_ir_" + button.id, irInput.text.toString()).apply()
            }.setNegativeButton("Annulla", null).show()
    }

    private fun showRGBMenu(nameInput: EditText, irInput: EditText) {
        val options = arrayOf("Luminosità +", "Luminosità -", "OFF", "ON", "Rosso", "Verde", "Blu", "Bianco", "Arancione", "Verde Chiaro", "Blu Chiaro", "Flash", "Ambra", "Ciano", "Viola Chiaro", "Strobe", "Giallo", "Lime", "Fucsia", "Fade", "Giallo Chiaro", "Turchese", "Viola", "Smooth")
        val codes = longArrayOf(0x00F700FFL, 0x00F7807FL, 0x00F740BFL, 0x00F7C03FL, 0x00F720DFL, 0x00F7A05FL, 0x00F7609FL, 0x00F7E01FL, 0x00F710EFL, 0x00F7906FL, 0x00F750AFL, 0x00F7D02FL, 0x00F730CFL, 0x00F7B04FL, 0x00F7708FL, 0x00F7F00FL, 0x00F708F7L, 0x00F78877L, 0x00F748B7L, 0x00F7C837L, 0x00F728D7L, 0x00F7A857L, 0x00F76897L, 0x00F7E817L
        )
        AlertDialog.Builder(this).setTitle("Scegli").setItems(options) { _, which ->
            nameInput.setText(options[which])
            irInput.setText(hexToNec(codes[which]))
        }.show()
    }

    private fun checkPermissions() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            val permissions = ArrayList<String>()
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                permissions.add(Manifest.permission.READ_EXTERNAL_STORAGE)
                permissions.add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
            if (permissions.size > 0) {
                val array = arrayOfNulls<String>(permissions.size)
                for (i in 0 until permissions.size) array[i] = permissions.get(i)
                ActivityCompat.requestPermissions(this, array as Array<String>, STORAGE_PERMISSION_CODE)
            }
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == AUDIO_PERMISSION_CODE) {
            if (grantResults.size > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startVisualizer()
            } else {
                Toast.makeText(this, "Permesso microfono negato", Toast.LENGTH_SHORT).show()
            }
        }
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
                    Toast.makeText(this, "Salvato", Toast.LENGTH_SHORT).show()
                }
            } else {
                val directory = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM), "disegni")
                if (!directory.exists()) directory.mkdirs()
                val file = File(directory, fileName)
                FileOutputStream(file).use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                }
                Toast.makeText(this, "Salvato", Toast.LENGTH_SHORT).show()
                android.media.MediaScannerConnection.scanFile(this, arrayOf(file.absolutePath), null, null)
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Errore", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showImageGridDialog(drawingView: DrawingView) {
        val directory = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM), "disegni")
        val listFiles = directory.listFiles()
        if (listFiles == null) return
        val files = ArrayList<File>()
        for (f in listFiles) {
            val name = f.name
            if (name != null) {
                val lowerName = name.toLowerCase(Locale.US)
                if (lowerName.endsWith(".png") || lowerName.endsWith(".jpg")) files.add(f)
            }
        }
        val gridView = GridView(this).apply {
            numColumns = 3
            verticalSpacing = 20
            horizontalSpacing = 20
            setPadding(20, 20, 20, 20)
            setBackgroundColor(Color.LTGRAY)
        }
        val adapter = object : BaseAdapter() {
            override fun getCount(): Int = files.size
            override fun getItem(position: Int): File = files[position]
            override fun getItemId(position: Int): Long = position.toLong()
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val imageView = (convertView as? ImageView) ?: ImageView(this@MainActivity).apply {
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    setBackgroundColor(Color.WHITE)
                    adjustViewBounds = true
                }
                val file = getItem(position)
                val optionsOnlyBounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, optionsOnlyBounds)
                val columnWidth = (resources.displayMetrics.widthPixels / 3) - 40
                val calculatedHeight = if (optionsOnlyBounds.outWidth > 0) (columnWidth * optionsOnlyBounds.outHeight) / optionsOnlyBounds.outWidth else columnWidth
                imageView.layoutParams = AbsListView.LayoutParams(columnWidth, calculatedHeight)
                val options = BitmapFactory.Options().apply { inSampleSize = 4 }
                val bitmap = BitmapFactory.decodeFile(file.absolutePath, options)
                if (bitmap != null) imageView.setImageBitmap(bitmap)
                return imageView
            }
        }
        gridView.adapter = adapter
        val dialog = AlertDialog.Builder(this).setView(gridView).create()
        gridView.setOnItemClickListener { _, _, position, _ ->
            val bitmap = BitmapFactory.decodeFile(files[position].absolutePath)
            if (bitmap != null) {
                drawingView.setBitmap(bitmap)
            }
            dialog.dismiss()
        }
        dialog.show()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemUI()
    }

    override fun onDestroy() {
        super.onDestroy()
        stopVisualizer()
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

    private fun showBackgroundColorPickerDialog(drawingView: DrawingView) {
        val colorPickerView = ColorPickerView(this)
        val rootLayout = LinearLayout(this)
        rootLayout.orientation = LinearLayout.VERTICAL
        rootLayout.addView(colorPickerView, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        var selectedBgColor = Color.WHITE
        AlertDialog.Builder(this).setTitle("Sfondo").setView(rootLayout)
            .setPositiveButton("CAMBIA") { _, _ -> drawingView.clearAll(selectedBgColor) }
            .setNegativeButton("Annulla", null)
            .create().apply {
                colorPickerView.setOnColorSelectedListener { color -> selectedBgColor = color }
                show()
            }
    }

    private fun showColorPickerDialog(drawingView: DrawingView) {
        val colorPickerView = ColorPickerView(this)
        val rootLayout = LinearLayout(this)
        rootLayout.orientation = LinearLayout.VERTICAL
        rootLayout.addView(colorPickerView, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        var tempColor = Color.BLACK
        AlertDialog.Builder(this).setTitle("Colore").setView(rootLayout)
            .setPositiveButton("OK") { _, _ -> drawingView.setColor(tempColor) }
            .setNegativeButton("Annulla", null)
            .create().apply {
                colorPickerView.setOnColorSelectedListener { color -> tempColor = color }
                show()
            }
    }
}
