package com.tourterrain.septante30

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

class MainActivity : AppCompatActivity() {

    private lateinit var tvWeekLabel: TextView
    private lateinit var btnTimer: TextView
    private lateinit var llNavTabs: LinearLayout
    private lateinit var llCatFilters: LinearLayout
    private lateinit var llCommentDays: LinearLayout

    private lateinit var containerMeasures: View
    private lateinit var containerComments: View
    private lateinit var containerBilan: View
    private lateinit var containerToolbox: View

    private lateinit var tvKpiActions: TextView
    private lateinit var tvKpiConstats: TextView
    private lateinit var tvKpiOrange: TextView
    private lateinit var tvKpiRed: TextView

    private lateinit var etSearch: EditText
    private lateinit var btnClearSearch: TextView
    private lateinit var rvMeasures: RecyclerView
    private lateinit var fastScrollBar: FastScrollBarView
    private lateinit var measureAdapter: MeasureAdapter

    private lateinit var etNewComment: EditText
    private lateinit var rvComments: RecyclerView
    private lateinit var commentAdapter: CommentAdapter
    private lateinit var btnColorGreen: TextView
    private lateinit var btnColorYellow: TextView
    private lateinit var btnColorOrange: TextView
    private lateinit var btnColorRed: TextView

    private lateinit var etPoste: EditText
    private lateinit var etNom: EditText
    private lateinit var etDefaultEmail: EditText
    private lateinit var etParcours: EditText
    private lateinit var tvWeeklySummary: TextView

    private var items: MutableList<MeasureItem> = mutableListOf()
    private var meta: SheetMeta = SheetMeta()
    private lateinit var weekData: WeekData

    private val currentCal: Calendar = Calendar.getInstance(Locale.FRANCE).apply {
        firstDayOfWeek = Calendar.MONDAY
        minimalDaysInFirstWeek = 4
    }

    // 0..4 = Lun..Ven, 5 = Commentaires, 6 = Bilan, 7 = Boîte à outils
    private var activeTab = 0
    private var activeCommentDay = 0
    private var activeCategoryFilter = "TOUT"
    private var selectedCommentColor = "GREEN"

    // Live Tour Timer
    private var timerRunning = false
    private var timerSeconds = 0
    private val timerHandler = Handler(Looper.getMainLooper())
    private val timerRunnable = object : Runnable {
        override fun run() {
            if (!timerRunning) return
            timerSeconds++
            val dayIdx = activeTab.coerceIn(0, 4)
            val mins = (timerSeconds + 59) / 60
            if (mins > weekData.durationsMin[dayIdx]) {
                weekData.durationsMin[dayIdx] = mins
                StorageManager.saveWeek(this@MainActivity, weekData)
            }
            updateTimerButton()
            timerHandler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Mode jour / nuit : choix mémorisé, sinon suit le système.
        val prefs = getSharedPreferences("ui", MODE_PRIVATE)
        AppCompatDelegate.setDefaultNightMode(
            prefs.getInt("night_mode", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        )
        super.onCreate(savedInstanceState)
        if (android.os.Build.VERSION.SDK_INT >= 28) {
            window.attributes.layoutInDisplayCutoutMode =
                android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_main)
        // Plein écran encoche comprise, mais l'en-tête est calé sous la
        // barre de statut / la caméra grâce aux insets réels de l'appareil :
        // la rangée de la semaine ne doit plus jamais être coupée en haut.
        val rootLayout = findViewById<View>(R.id.rootLayout)
        val headerLayout = findViewById<View>(R.id.headerLayout)
        ViewCompat.setOnApplyWindowInsetsListener(rootLayout) { _, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or
                    WindowInsetsCompat.Type.displayCutout()
            )
            val density = resources.displayMetrics.density
            headerLayout.setPadding(
                (12 * density).toInt(),
                bars.top + (10 * density).toInt(),
                (12 * density).toInt(),
                (8 * density).toInt()
            )
            rootLayout.setPadding(0, 0, 0, bars.bottom)
            insets
        }
        ViewCompat.requestApplyInsets(rootLayout)
        val btnTheme = findViewById<TextView>(R.id.btnThemeToggle)
        val nightNow = (resources.configuration.uiMode and
            android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
        btnTheme.text = if (nightNow) "☀" else "☾"
        btnTheme.setOnClickListener {
            val next = if (nightNow) AppCompatDelegate.MODE_NIGHT_NO
                       else AppCompatDelegate.MODE_NIGHT_YES
            getSharedPreferences("ui", MODE_PRIVATE).edit().putInt("night_mode", next).apply()
            AppCompatDelegate.setDefaultNightMode(next)
        }

        items = StorageManager.loadItems(this)
        meta = StorageManager.loadMeta(this)

        // Default to today's weekday (Mon=0..Fri=4)
        val dow = currentCal.get(Calendar.DAY_OF_WEEK)
        activeTab = when (dow) {
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            else -> 0
        }
        activeCommentDay = activeTab

        bindViews()
        loadCurrentWeek()
        setupTopControls()
        setupMeasuresSection()
        setupCommentsSection()
        setupBilanSection()
        Toolbox.build(this, findViewById(R.id.llToolbox)) {
            val dow = currentCal.get(Calendar.DAY_OF_WEEK)
            activeTab = when (dow) {
                Calendar.TUESDAY -> 1
                Calendar.WEDNESDAY -> 2
                Calendar.THURSDAY -> 3
                Calendar.FRIDAY -> 4
                else -> 0
            }
            activeCommentDay = activeTab
            renderAll()
        }
        renderAll()
    }

    override fun onPause() {
        super.onPause()
        saveMetaFromInputs()
        StorageManager.saveWeek(this, weekData)
    }

    override fun onDestroy() {
        timerRunning = false
        timerHandler.removeCallbacks(timerRunnable)
        super.onDestroy()
    }

    private fun bindViews() {
        tvWeekLabel = findViewById(R.id.tvWeekLabel)
        btnTimer = findViewById(R.id.btnTimer)
        llNavTabs = findViewById(R.id.llNavTabs)
        llCatFilters = findViewById(R.id.llCatFilters)
        llCommentDays = findViewById(R.id.llCommentDays)

        containerMeasures = findViewById(R.id.containerMeasures)
        containerComments = findViewById(R.id.containerComments)
        containerBilan = findViewById(R.id.containerBilan)
        containerToolbox = findViewById(R.id.containerToolbox)

        tvKpiActions = findViewById(R.id.tvKpiActions)
        tvKpiConstats = findViewById(R.id.tvKpiConstats)
        tvKpiOrange = findViewById(R.id.tvKpiOrange)
        tvKpiRed = findViewById(R.id.tvKpiRed)

        etSearch = findViewById(R.id.etSearch)
        btnClearSearch = findViewById(R.id.btnClearSearch)
        rvMeasures = findViewById(R.id.rvMeasures)
        fastScrollBar = findViewById(R.id.fastScrollBar)

        etNewComment = findViewById(R.id.etNewComment)
        rvComments = findViewById(R.id.rvComments)
        btnColorGreen = findViewById(R.id.btnColorGreen)
        btnColorYellow = findViewById(R.id.btnColorYellow)
        btnColorOrange = findViewById(R.id.btnColorOrange)
        btnColorRed = findViewById(R.id.btnColorRed)

        etPoste = findViewById(R.id.etPoste)
        etNom = findViewById(R.id.etNom)
        etDefaultEmail = findViewById(R.id.etDefaultEmail)
        etParcours = findViewById(R.id.etParcours)
        tvWeeklySummary = findViewById(R.id.tvWeeklySummary)
    }

    private fun currentWeekKey(): String {
        val w = currentCal.get(Calendar.WEEK_OF_YEAR)
        val y = currentCal.get(Calendar.YEAR)
        return String.format(Locale.FRANCE, "S%02d-%d", w, y)
    }

    private fun loadCurrentWeek() {
        val key = currentWeekKey()
        tvWeekLabel.text = key
        weekData = StorageManager.loadWeek(this, key)
        timerRunning = false
        timerHandler.removeCallbacks(timerRunnable)
        timerSeconds = weekData.durationsMin[activeTab.coerceIn(0, 4)] * 60
        updateTimerButton()
    }

    private fun setupTopControls() {
        findViewById<View>(R.id.btnPrevWeek).setOnClickListener {
            StorageManager.saveWeek(this, weekData)
            currentCal.add(Calendar.WEEK_OF_YEAR, -1)
            loadCurrentWeek()
            renderAll()
        }

        findViewById<View>(R.id.btnNextWeek).setOnClickListener {
            StorageManager.saveWeek(this, weekData)
            currentCal.add(Calendar.WEEK_OF_YEAR, 1)
            loadCurrentWeek()
            renderAll()
        }

        btnTimer.setOnClickListener {
            val dayIdx = activeTab.coerceIn(0, 4)
            if (timerRunning) {
                timerRunning = false
                timerHandler.removeCallbacks(timerRunnable)
                val mins = (timerSeconds + 59) / 60
                weekData.durationsMin[dayIdx] = mins
                StorageManager.saveWeek(this, weekData)
            } else {
                timerSeconds = weekData.durationsMin[dayIdx] * 60
                timerRunning = true
                timerHandler.postDelayed(timerRunnable, 1000)
            }
            updateTimerButton()
            refreshWeeklySummary()
        }

        btnTimer.setOnLongClickListener {
            showManualDurationDialog()
            true
        }

        findViewById<View>(R.id.btnAddItem).setOnClickListener {
            showEditItemDialog(null)
        }
    }

    private fun updateTimerButton() {
        val dayIdx = activeTab.coerceIn(0, 4)
        if (timerRunning) {
            val m = timerSeconds / 60
            val s = timerSeconds % 60
            btnTimer.text = String.format(Locale.FRANCE, "⏸ %02d:%02d", m, s)
            btnTimer.setBackgroundResource(R.drawable.bg_badge_orange)
        } else {
            val mins = weekData.durationsMin[dayIdx]
            btnTimer.text = "▶ ${mins}m"
            btnTimer.setBackgroundResource(R.drawable.bg_btn_plus_action)
        }
    }

    private fun showManualDurationDialog() {
        val dayIdx = activeTab.coerceIn(0, 4)
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(weekData.durationsMin[dayIdx].toString())
            hint = "Durée en minutes"
        }
        AlertDialog.Builder(this)
            .setTitle("Durée du tour (${DefaultCatalog.DAY_NAMES[dayIdx]})")
            .setMessage("Entrez la durée en minutes (appui court sur le bouton pour le chronomètre) :")
            .setView(input)
            .setPositiveButton("Enregistrer") { _, _ ->
                val v = input.text.toString().toIntOrNull()?.coerceAtLeast(0) ?: 0
                timerRunning = false
                timerHandler.removeCallbacks(timerRunnable)
                weekData.durationsMin[dayIdx] = v
                timerSeconds = v * 60
                StorageManager.saveWeek(this, weekData)
                updateTimerButton()
                refreshWeeklySummary()
            }
            .setNegativeButton("Annuler", null)
            .show()
    }

    private fun setupMeasuresSection() {
        rvMeasures.layoutManager = LinearLayoutManager(this)
        measureAdapter = MeasureAdapter(
            items = emptyList(),
            getEntry = { itemId ->
                val dayIdx = activeTab.coerceIn(0, 4)
                weekData.days[dayIdx][itemId] ?: DayEntry()
            },
            onDelta = { item, isAction, delta ->
                vibrateLight()
                val dayIdx = activeTab.coerceIn(0, 4)
                val entry = weekData.days[dayIdx].getOrPut(item.id) { DayEntry() }
                if (isAction) {
                    entry.actions = (entry.actions + delta).coerceAtLeast(0)
                } else {
                    entry.constats = (entry.constats + delta).coerceAtLeast(0)
                }
                StorageManager.saveWeek(this, weekData)
                measureAdapter.notifyDataSetChanged()
                updateDailyKpi()
            },
            onCycleStatus = { item ->
                vibrateLight()
                val dayIdx = activeTab.coerceIn(0, 4)
                val entry = weekData.days[dayIdx].getOrPut(item.id) { DayEntry() }
                entry.manualStatus = when (entry.manualStatus) {
                    "AUTO" -> ThresholdEvaluator.STATUS_ORANGE
                    ThresholdEvaluator.STATUS_ORANGE -> ThresholdEvaluator.STATUS_RED
                    ThresholdEvaluator.STATUS_RED -> ThresholdEvaluator.STATUS_NONE
                    else -> "AUTO"
                }
                StorageManager.saveWeek(this, weekData)
                measureAdapter.notifyDataSetChanged()
                updateDailyKpi()
            },
            onEditItem = { item -> showEditItemDialog(item) }
        )
        rvMeasures.adapter = measureAdapter

        // Barre de défilement rapide : toucher ou glisser le rail saute
        // directement à l'item correspondant (1 à 40 sur la liste complète).
        fastScrollBar.onScrub = { fraction ->
            val count = measureAdapter.itemCount
            if (count > 0) {
                val position = (fraction * (count - 1)).roundToInt()
                    .coerceIn(0, count - 1)
                (rvMeasures.layoutManager as? LinearLayoutManager)
                    ?.scrollToPositionWithOffset(position, 0)
                fastScrollBar.setProgress(fraction, position + 1, count)
            }
        }
        rvMeasures.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                updateFastScrollBar()
            }
        })

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                btnClearSearch.visibility = if (s.isNullOrEmpty()) View.GONE else View.VISIBLE
                applyMeasureFilter()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        btnClearSearch.setOnClickListener { etSearch.setText("") }
    }

    private fun setupCommentsSection() {
        rvComments.layoutManager = LinearLayoutManager(this)
        commentAdapter = CommentAdapter(emptyList()) { note ->
            weekData.comments[activeCommentDay].removeAll { it.id == note.id }
            StorageManager.saveWeek(this, weekData)
            renderComments()
        }
        rvComments.adapter = commentAdapter

        val colorButtons = listOf(
            btnColorGreen to "GREEN",
            btnColorYellow to "YELLOW",
            btnColorOrange to "ORANGE",
            btnColorRed to "RED"
        )
        for ((btn, code) in colorButtons) {
            btn.setOnClickListener {
                selectedCommentColor = code
                updateCommentColorButtons()
            }
        }
        updateCommentColorButtons()

        findViewById<View>(R.id.btnSaveComment).setOnClickListener {
            val txt = etNewComment.text.toString().trim()
            if (txt.isEmpty()) return@setOnClickListener
            val timeStr = SimpleDateFormat("HH:mm", Locale.FRANCE).format(Date())
            weekData.comments[activeCommentDay].add(
                0,
                CommentNote(UUID.randomUUID().toString(), selectedCommentColor, txt, timeStr)
            )
            etNewComment.setText("")
            StorageManager.saveWeek(this, weekData)
            renderComments()
        }
    }

    private fun updateCommentColorButtons() {
        val pairs = listOf(
            btnColorGreen to "GREEN",
            btnColorYellow to "YELLOW",
            btnColorOrange to "ORANGE",
            btnColorRed to "RED"
        )
        for ((btn, code) in pairs) {
            val selected = code == selectedCommentColor
            btn.setBackgroundResource(if (selected) R.drawable.bg_pill_on else R.drawable.bg_pill_off)
            btn.setTextColor(if (selected) 0xFFFFFFFF.toInt() else ContextCompat.getColor(this, R.color.text_secondary))
        }
    }

    private fun setupBilanSection() {
        etPoste.setText(meta.poste)
        etNom.setText(meta.nom)
        etDefaultEmail.setText(meta.defaultEmail)
        etParcours.setText(meta.parcours)

        findViewById<Button>(R.id.btnExportEmail).setOnClickListener {
            saveMetaFromInputs()
            try {
                val bundle = ExportManager.generateAll(this, meta, items, weekData)
                val emailIntent = ExportManager.buildEmailIntent(this, meta, items, weekData, bundle)
                startActivity(Intent.createChooser(emailIntent, "Envoyer le Tour 70/30 par e-mail"))
            } catch (e: Exception) {
                Toast.makeText(this, "Erreur d'export : ${e.message}", Toast.LENGTH_LONG).show()
            }
        }

        findViewById<Button>(R.id.btnPrintPdf).setOnClickListener {
            saveMetaFromInputs()
            try {
                val bundle = ExportManager.generateAll(this, meta, items, weekData)
                ExportManager.printPdf(this, bundle.pdfFile, "Tour_7030_${weekData.weekKey}")
            } catch (e: Exception) {
                Toast.makeText(this, "Erreur d'impression : ${e.message}", Toast.LENGTH_LONG).show()
            }
        }

        findViewById<Button>(R.id.btnSaveDownloads).setOnClickListener {
            saveMetaFromInputs()
            try {
                val bundle = ExportManager.generateAll(this, meta, items, weekData)
                val folder = ExportManager.saveBundleToDownloads(this, bundle)
                Toast.makeText(this, "Enregistré dans $folder", Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Toast.makeText(this, "Erreur d'enregistrement : ${e.message}", Toast.LENGTH_LONG).show()
            }
        }

        findViewById<Button>(R.id.btnResetItems).setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Réinitialiser les 40 intitulés ?")
                .setMessage("Les intitulés et seuils d'origine du fichier Tour_de_terrain_V3 seront restaurés.")
                .setPositiveButton("Réinitialiser") { _, _ ->
                    items = DefaultCatalog.createDefaultItems()
                    StorageManager.saveItems(this, items)
                    renderAll()
                    Toast.makeText(this, "40 intitulés d'origine restaurés", Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton("Annuler", null)
                .show()
        }

        findViewById<Button>(R.id.btnClearWeek).setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Vider la semaine ${weekData.weekKey} ?")
                .setMessage("Toutes les bûchettes, durées et commentaires de cette semaine seront remis à zéro.")
                .setPositiveButton("Vider") { _, _ ->
                    weekData = WeekData(weekData.weekKey)
                    StorageManager.saveWeek(this, weekData)
                    renderAll()
                    Toast.makeText(this, "Semaine vidée", Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton("Annuler", null)
                .show()
        }
    }

    private fun saveMetaFromInputs() {
        meta = SheetMeta(
            poste = etPoste.text.toString().trim(),
            nom = etNom.text.toString().trim(),
            defaultEmail = etDefaultEmail.text.toString().trim(),
            parcours = etParcours.text.toString().trim()
        )
        StorageManager.saveMeta(this, meta)
    }

    private fun renderAll() {
        renderNavTabs()
        renderCategoryChips()
        renderCommentDayTabs()

        containerMeasures.visibility = if (activeTab in 0..4) View.VISIBLE else View.GONE
        containerComments.visibility = if (activeTab == 5) View.VISIBLE else View.GONE
        containerBilan.visibility = if (activeTab == 6) View.VISIBLE else View.GONE
        containerToolbox.visibility = if (activeTab == 7) View.VISIBLE else View.GONE

        if (activeTab in 0..4) {
            if (!timerRunning) {
                timerSeconds = weekData.durationsMin[activeTab] * 60
            }
            updateTimerButton()
            applyMeasureFilter()
            updateDailyKpi()
        } else if (activeTab == 5) {
            renderComments()
        } else if (activeTab == 7) {
            // Boîte à outils : contenu statique, rien à rafraîchir.
        } else {
            refreshWeeklySummary()
        }
    }

    private fun renderNavTabs() {
        llNavTabs.removeAllViews()
        val tabLabels = listOf("Lun", "Mar", "Mer", "Jeu", "Ven", "💬 Comm.", "📊 Bilan / Export", "🧰 Boîte à outils")
        tabLabels.forEachIndexed { idx, label ->
            val tv = createChipView(label, idx == activeTab)
            tv.setOnClickListener {
                if (activeTab == 6) saveMetaFromInputs()
                if (timerRunning && idx in 0..4 && idx != activeTab) {
                    timerRunning = false
                    timerHandler.removeCallbacks(timerRunnable)
                }
                activeTab = idx
                if (idx in 0..4) activeCommentDay = idx
                renderAll()
            }
            llNavTabs.addView(tv)
        }
    }

    private fun renderCategoryChips() {
        llCatFilters.removeAllViews()
        val chips = listOf(
            "TOUT" to "Tout (${items.size})",
            "RESULTATS - BUREAU" to "Bureau",
            "INCONTOURNABLES" to "Incontournables",
            "SPECIFIQUES" to "Spécifiques",
            "VARIABLES" to "Variables"
        )
        for ((key, label) in chips) {
            val tv = createChipView(label, key == activeCategoryFilter)
            tv.setOnClickListener {
                activeCategoryFilter = key
                renderCategoryChips()
                applyMeasureFilter()
            }
            llCatFilters.addView(tv)
        }
    }

    private fun renderCommentDayTabs() {
        llCommentDays.removeAllViews()
        for (d in 0 until 5) {
            val cnt = weekData.comments[d].size
            val label = if (cnt > 0) "${DefaultCatalog.DAY_SHORT[d]} ($cnt)" else DefaultCatalog.DAY_SHORT[d]
            val tv = createChipView(label, d == activeCommentDay)
            tv.setOnClickListener {
                activeCommentDay = d
                renderCommentDayTabs()
                renderComments()
            }
            llCommentDays.addView(tv)
        }
    }

    private fun createChipView(text: String, selected: Boolean): TextView {
        val density = resources.displayMetrics.density
        return TextView(this).apply {
            this.text = text
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(if (selected) 0xFFFFFFFF.toInt() else ContextCompat.getColor(this@MainActivity, R.color.text_secondary))
            setBackgroundResource(if (selected) R.drawable.bg_pill_on else R.drawable.bg_pill_off)
            val padH = (12 * density).toInt()
            val padV = (6 * density).toInt()
            setPadding(padH, padV, padH, padV)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                marginEnd = (6 * density).toInt()
            }
        }
    }

    private fun applyMeasureFilter() {
        val q = etSearch.text?.toString()?.trim() ?: ""
        val filtered = items.filter { it ->
            val matchCat = activeCategoryFilter == "TOUT" || it.category.equals(activeCategoryFilter, ignoreCase = true)
            val matchQ = q.isEmpty() ||
                it.title.contains(q, ignoreCase = true) ||
                it.number.toString() == q
            matchCat && matchQ
        }
        measureAdapter.update(filtered)
        fastScrollBar.itemCount = filtered.size
        rvMeasures.post { updateFastScrollBar() }
    }

    private fun updateFastScrollBar() {
        val count = measureAdapter.itemCount
        if (count == 0) {
            fastScrollBar.setProgress(0f, 1, 0)
            return
        }
        val offset = rvMeasures.computeVerticalScrollOffset()
        val range = rvMeasures.computeVerticalScrollRange()
        val extent = rvMeasures.computeVerticalScrollExtent()
        val maxOffset = (range - extent).coerceAtLeast(1)
        val fraction = (offset.toFloat() / maxOffset.toFloat()).coerceIn(0f, 1f)
        val firstVisible = (rvMeasures.layoutManager as? LinearLayoutManager)
            ?.findFirstVisibleItemPosition() ?: 0
        val position = if (firstVisible == RecyclerView.NO_POSITION) 1
            else firstVisible + 1
        fastScrollBar.setProgress(fraction, position, count)
    }

    private fun updateDailyKpi() {
        val dayIdx = activeTab.coerceIn(0, 4)
        val st = ExportManager.computeDayStats(items, weekData, dayIdx)
        tvKpiActions.text = "Act: ${st.totalActions}"
        tvKpiConstats.text = "Const: ${st.totalConstats}"
        tvKpiOrange.text = "🟠 ${st.orangeCount}/9"
        tvKpiRed.text = "🔴 ${st.redCount}/1"
    }

    private fun renderComments() {
        renderCommentDayTabs()
        commentAdapter.update(weekData.comments[activeCommentDay].toList())
    }

    private fun refreshWeeklySummary() {
        tvWeeklySummary.text = ExportManager.buildWeeklyTextSummary(meta, items, weekData)
    }

    private fun showEditItemDialog(existing: MeasureItem?) {
        val view = LayoutInflater.from(this).inflate(R.layout.dialog_edit_item, null)
        val etTitle = view.findViewById<EditText>(R.id.etEditTitle)
        val spCat = view.findViewById<Spinner>(R.id.spEditCategory)
        val spPillar = view.findViewById<Spinner>(R.id.spEditPillar)
        val etOrange = view.findViewById<EditText>(R.id.etEditOrange)
        val etRed = view.findViewById<EditText>(R.id.etEditRed)

        spCat.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, DefaultCatalog.CATEGORIES)
        spPillar.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, DefaultCatalog.PILLARS)

        if (existing != null) {
            etTitle.setText(existing.title)
            val catIdx = DefaultCatalog.CATEGORIES.indexOfFirst { it.equals(existing.category, true) }.coerceAtLeast(0)
            spCat.setSelection(catIdx)
            val pilIdx = DefaultCatalog.PILLARS.indexOfFirst { it == existing.pillar }.coerceAtLeast(0)
            spPillar.setSelection(pilIdx)
            etOrange.setText(existing.orangeThreshold)
            etRed.setText(existing.redThreshold)
        } else if (activeCategoryFilter != "TOUT") {
            val catIdx = DefaultCatalog.CATEGORIES.indexOfFirst { it.equals(activeCategoryFilter, true) }.coerceAtLeast(0)
            spCat.setSelection(catIdx)
        }

        val builder = AlertDialog.Builder(this)
            .setTitle(if (existing == null) "Nouvel intitulé 70/30" else "Modifier l'intitulé #${existing.number}")
            .setView(view)
            .setPositiveButton("Enregistrer") { _, _ ->
                val newTitle = etTitle.text.toString().trim()
                if (newTitle.isEmpty()) {
                    Toast.makeText(this, "L'intitulé ne peut pas être vide", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val newCat = spCat.selectedItem.toString()
                val newPil = spPillar.selectedItem.toString()
                val newOr = etOrange.text.toString().trim()
                val newRd = etRed.text.toString().trim()

                if (existing != null) {
                    existing.title = newTitle
                    existing.category = newCat
                    existing.pillar = newPil
                    existing.orangeThreshold = newOr
                    existing.redThreshold = newRd
                } else {
                    val nextNum = (items.maxOfOrNull { it.number } ?: 0) + 1
                    items.add(
                        MeasureItem(
                            id = "custom_${System.currentTimeMillis()}",
                            number = nextNum,
                            category = newCat,
                            pillar = newPil,
                            title = newTitle,
                            orangeThreshold = newOr,
                            redThreshold = newRd
                        )
                    )
                }
                StorageManager.saveItems(this, items)
                renderAll()
            }
            .setNegativeButton("Annuler", null)

        if (existing != null) {
            builder.setNeutralButton("Supprimer") { _, _ ->
                items.removeAll { it.id == existing.id }
                StorageManager.saveItems(this, items)
                renderAll()
                Toast.makeText(this, "Intitulé supprimé", Toast.LENGTH_SHORT).show()
            }
        }
        builder.show()
    }

    @Suppress("DEPRECATION")
    private fun vibrateLight() {
        try {
            val vib = getSystemService(VIBRATOR_SERVICE) as? Vibrator ?: return
            vib.vibrate(VibrationEffect.createOneShot(12, VibrationEffect.DEFAULT_AMPLITUDE))
        } catch (_: Exception) {}
    }
}
