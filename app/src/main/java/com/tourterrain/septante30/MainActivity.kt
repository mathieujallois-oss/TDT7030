package com.tourterrain.septante30

import android.content.Intent
import android.graphics.drawable.ClipDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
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
import android.view.WindowManager
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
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
import androidx.recyclerview.widget.LinearSnapHelper
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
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

    private lateinit var llSearchFilters: View
    private lateinit var frameMeasuresList: View
    private lateinit var containerCoverflow: View
    private lateinit var containerRestitution: View
    private lateinit var llCoverflow: LinearLayout
    private lateinit var llRestitution: LinearLayout
    private lateinit var btnViewList: TextView
    private lateinit var btnViewCoverflow: TextView
    private lateinit var btnViewRestitution: TextView

    // Vue du jour : 0 = liste, 1 = saisie coverflow par piliers,
    // 2 = restitution dans l'ordre 1 à 40. Coverflow par défaut :
    // c'est la saisie au fil du tour, item par item, sans ordre imposé.
    private var measureViewMode = 1
    private val coverflowAdapters = mutableListOf<MeasureAdapter>()
    private val coverflowRows = mutableMapOf<String, RecyclerView>()
    private val coverflowHeaderCounts = mutableMapOf<String, TextView>()
    private val coverflowCursors = mutableMapOf<String, SeekBar>()
    private val coverflowCursorLabels = mutableMapOf<String, TextView>()
    private val coverflowCursorDragging = mutableSetOf<String>()
    private var coverflowSignature = ""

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
        measureViewMode = prefs.getInt("measure_view_mode", 1).coerceIn(0, 2)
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
        // L'écoute peut continuer, mais sa position est mémorisée.
        Toolbox.savePodcastPosition(this)
    }

    override fun onDestroy() {
        timerRunning = false
        timerHandler.removeCallbacks(timerRunnable)
        Toolbox.releasePodcast(this)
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

        llSearchFilters = findViewById(R.id.llSearchFilters)
        frameMeasuresList = findViewById(R.id.frameMeasuresList)
        containerCoverflow = findViewById(R.id.containerCoverflow)
        containerRestitution = findViewById(R.id.containerRestitution)
        llCoverflow = findViewById(R.id.llCoverflow)
        llRestitution = findViewById(R.id.llRestitution)
        btnViewList = findViewById(R.id.btnViewList)
        btnViewCoverflow = findViewById(R.id.btnViewCoverflow)
        btnViewRestitution = findViewById(R.id.btnViewRestitution)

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

        // Bouton libellé, visible dans Liste / Coverflow / Restitution :
        // créer un nouvel item si nécessaire pendant le tour.
        findViewById<View>(R.id.btnCreateItem).setOnClickListener {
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
            onDelta = { item, isAction, delta -> handleDelta(item, isAction, delta) },
            onCycleStatus = { item -> handleCycleStatus(item) },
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

        setupViewModeButtons()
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
            renderMeasureViewMode()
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

    private fun showEditItemDialog(existing: MeasureItem?, defaultPillar: String? = null) {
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
        } else {
            if (activeCategoryFilter != "TOUT") {
                val catIdx = DefaultCatalog.CATEGORIES.indexOfFirst { it.equals(activeCategoryFilter, true) }.coerceAtLeast(0)
                spCat.setSelection(catIdx)
            }
            // Création depuis l'en-tête d'une rangée coverflow :
            // le pilier de la rangée est déjà choisi.
            if (defaultPillar != null) {
                val pilIdx = DefaultCatalog.PILLARS.indexOfFirst { it == defaultPillar }
                if (pilIdx >= 0) spPillar.setSelection(pilIdx)
            }
        }

        val builder = AlertDialog.Builder(this)
            .setTitle(if (existing == null) "Nouvel item 70/30" else "Modifier l'intitulé #${existing.number}")
            .setView(view)
            .setPositiveButton(if (existing == null) "Créer l'item" else "Enregistrer", null)
            .setNegativeButton("Annuler", null)

        if (existing != null) {
            builder.setNeutralButton("Supprimer") { _, _ ->
                items.removeAll { it.id == existing.id }
                StorageManager.saveItems(this, items)
                renderAll()
                Toast.makeText(this, "Intitulé supprimé", Toast.LENGTH_SHORT).show()
            }
        }
        val dialog = builder.show()
        // Validation manuelle : si l'intitulé est vide, le dialogue reste
        // ouvert et rien de ce qui est déjà saisi n'est perdu.
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val newTitle = etTitle.text.toString().trim()
            if (newTitle.isEmpty()) {
                Toast.makeText(this, "L'intitulé ne peut pas être vide", Toast.LENGTH_SHORT).show()
                etTitle.requestFocus()
                return@setOnClickListener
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
                StorageManager.saveItems(this, items)
                renderAll()
            } else {
                val nextNum = (items.maxOfOrNull { it.number } ?: 0) + 1
                val created = MeasureItem(
                    id = "custom_${System.currentTimeMillis()}",
                    number = nextNum,
                    category = newCat,
                    pillar = newPil,
                    title = newTitle,
                    orangeThreshold = newOr,
                    redThreshold = newRd
                )
                items.add(created)
                StorageManager.saveItems(this, items)
                renderAll()
                revealCreatedItem(created)
                Toast.makeText(
                    this,
                    "Item n°${created.number} créé (${pillarName(created.pillar)})",
                    Toast.LENGTH_SHORT
                ).show()
            }
            dialog.dismiss()
        }
        if (existing == null) {
            etTitle.requestFocus()
            dialog.window?.setSoftInputMode(
                WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE
            )
        }
    }

    // Après création, montrer le nouvel item dans la vue où l'on est :
    // centré dans sa rangée en coverflow, défilé en liste (recherche et
    // filtre qui le masqueraient sont levés), en bas de la restitution
    // où son numéro, le plus grand, le place en dernier.
    private fun revealCreatedItem(item: MeasureItem) {
        if (activeTab !in 0..4) return
        when (measureViewMode) {
            1 -> goToItemInCoverflow(item)
            0 -> {
                if (!etSearch.text.isNullOrEmpty()) etSearch.setText("")
                if (activeCategoryFilter != "TOUT" &&
                    !item.category.equals(activeCategoryFilter, ignoreCase = true)
                ) {
                    activeCategoryFilter = "TOUT"
                    renderCategoryChips()
                }
                applyMeasureFilter()
                // Position dans la liste affichée (filtre catégorie gardé
                // s'il laisse voir le nouvel item), pas dans le catalogue.
                val position = items.filter {
                    activeCategoryFilter == "TOUT" ||
                        it.category.equals(activeCategoryFilter, ignoreCase = true)
                }.indexOfFirst { it.id == item.id }
                if (position >= 0) {
                    rvMeasures.post {
                        (rvMeasures.layoutManager as? LinearLayoutManager)
                            ?.scrollToPositionWithOffset(position, 0)
                        updateFastScrollBar()
                    }
                }
            }
            2 -> {
                val scroll = containerRestitution as? ScrollView
                scroll?.post {
                    scroll.fullScroll(View.FOCUS_DOWN)
                    Unit
                }
            }
        }
    }


    // ------------------------------------------------------------------
    // Saisie coverflow par piliers + restitution ordonnée
    //
    // Idée de Mathieu : pendant le tour, chaque item peut être renseigné
    // à n'importe quel moment, sans suivre l'ordre 1 à 40. La saisie se
    // fait donc en coverflow : une rangée horizontale par pilier
    // (S Sécurité, puis Q Qualité en dessous, C, D, H), swipe
    // gauche-droite dans la rangée, carte centrale en avant. Ensuite,
    // la restitution remet tout dans l'ordre officiel 1 à 40, groupé
    // par catégorie, pour le débrief avec les collègues.
    // ------------------------------------------------------------------

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).roundToInt()

    private fun handleDelta(item: MeasureItem, isAction: Boolean, delta: Int) {
        vibrateLight()
        val dayIdx = activeTab.coerceIn(0, 4)
        val entry = weekData.days[dayIdx].getOrPut(item.id) { DayEntry() }
        if (isAction) {
            entry.actions = (entry.actions + delta).coerceAtLeast(0)
        } else {
            entry.constats = (entry.constats + delta).coerceAtLeast(0)
        }
        StorageManager.saveWeek(this, weekData)
        refreshMeasureViews()
    }

    private fun handleCycleStatus(item: MeasureItem) {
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
        refreshMeasureViews()
    }

    private fun refreshMeasureViews() {
        measureAdapter.notifyDataSetChanged()
        coverflowAdapters.forEach { it.notifyDataSetChanged() }
        updateCoverflowHeaders()
        updateDailyKpi()
        if (measureViewMode == 2 && activeTab in 0..4) buildRestitution()
    }

    private fun setupViewModeButtons() {
        val buttons = listOf(btnViewList to 0, btnViewCoverflow to 1, btnViewRestitution to 2)
        for ((btn, mode) in buttons) {
            btn.setOnClickListener {
                measureViewMode = mode
                getSharedPreferences("ui", MODE_PRIVATE).edit()
                    .putInt("measure_view_mode", mode).apply()
                renderMeasureViewMode()
            }
        }
    }

    private fun renderMeasureViewMode() {
        val buttons = listOf(btnViewList to 0, btnViewCoverflow to 1, btnViewRestitution to 2)
        for ((btn, mode) in buttons) {
            val selected = mode == measureViewMode
            btn.setBackgroundResource(
                if (selected) R.drawable.bg_pill_on else R.drawable.bg_pill_off
            )
            btn.setTextColor(
                if (selected) 0xFFFFFFFF.toInt()
                else ContextCompat.getColor(this, R.color.text_secondary)
            )
        }
        llSearchFilters.visibility = if (measureViewMode == 0) View.VISIBLE else View.GONE
        frameMeasuresList.visibility = if (measureViewMode == 0) View.VISIBLE else View.GONE
        containerCoverflow.visibility = if (measureViewMode == 1) View.VISIBLE else View.GONE
        containerRestitution.visibility = if (measureViewMode == 2) View.VISIBLE else View.GONE
        when (measureViewMode) {
            1 -> {
                buildCoverflowIfNeeded()
                coverflowAdapters.forEach { it.notifyDataSetChanged() }
                updateCoverflowHeaders()
                coverflowRows.forEach { (pillar, rv) ->
                    rv.post {
                        applyCoverflowTransform(rv)
                        val pillarItems = items.filter { it.pillar == pillar }
                            .sortedBy { it.number }
                        syncCoverflowCursor(pillar, pillarItems, rv)
                    }
                }
            }
            2 -> buildRestitution()
        }
    }

    private fun pillarName(p: String): String = when (p) {
        "S" -> "Sécurité"
        "Q" -> "Qualité"
        "C" -> "Coûts"
        "D" -> "Délais"
        "H" -> "Humain"
        else -> "Général"
    }

    private fun pillarColorOf(p: String): Int = when (p) {
        "S" -> 0xFF219653.toInt()
        "Q" -> 0xFF2F80ED.toInt()
        "C" -> 0xFFD97706.toInt()
        "D" -> 0xFF8E44AD.toInt()
        "H" -> 0xFF00838F.toInt()
        else -> 0xFF546E7A.toInt()
    }

    private fun makeText(
        text: String,
        sizeSp: Float,
        colorRes: Int,
        bold: Boolean = false
    ): TextView = TextView(this).apply {
        this.text = text
        textSize = sizeSp
        setTextColor(ContextCompat.getColor(this@MainActivity, colorRes))
        if (bold) typeface = android.graphics.Typeface.DEFAULT_BOLD
    }

    private fun buildCoverflowIfNeeded() {
        val signature = items.joinToString("|") { "${it.id}:${it.number}:${it.pillar}" }
        if (signature == coverflowSignature && llCoverflow.childCount > 0) return
        coverflowSignature = signature
        coverflowAdapters.clear()
        coverflowRows.clear()
        coverflowHeaderCounts.clear()
        coverflowCursors.clear()
        coverflowCursorLabels.clear()
        coverflowCursorDragging.clear()
        llCoverflow.removeAllViews()

        val intro = makeText(
            "Saisie au fil du tour : swipe chaque rangée de gauche à droite, " +
                "ou glisse le curseur sous la rangée pour sauter directement " +
                "à un item. Renseigne chaque item quand tu tombes dessus, " +
                "dans n'importe quel ordre. La restitution remettra tout " +
                "dans l'ordre 1 à 40.",
            12.5f, R.color.text_secondary
        ).apply {
            setPadding(dp(14), dp(2), dp(14), dp(10))
        }
        llCoverflow.addView(intro)

        val screenWidth = resources.displayMetrics.widthPixels
        val cardWidth = (screenWidth * 0.80f).toInt()
        val sidePadding = ((screenWidth - cardWidth) / 2).coerceAtLeast(dp(14))

        for (pillar in listOf("S", "Q", "C", "D", "H", "G")) {
            val pillarItems = items.filter { it.pillar == pillar }.sortedBy { it.number }
            if (pillarItems.isEmpty()) continue

            // En-tête de rangée : pastille pilier, nom, avancement.
            val header = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(14), dp(10), dp(14), dp(4))
            }
            val badge = TextView(this).apply {
                text = pillar
                textSize = 13f
                gravity = Gravity.CENTER
                setTextColor(0xFFFFFFFF.toInt())
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                background = GradientDrawable().apply {
                    cornerRadius = dp(12).toFloat()
                    setColor(pillarColorOf(pillar))
                }
                layoutParams = LinearLayout.LayoutParams(dp(34), dp(26)).apply {
                    marginEnd = dp(8)
                }
            }
            header.addView(badge)
            header.addView(makeText(pillarName(pillar), 16f, R.color.text_primary, bold = true))
            val count = makeText("", 12f, R.color.text_muted).apply {
                gravity = Gravity.END
                layoutParams = LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
                )
            }
            header.addView(count)
            coverflowHeaderCounts[pillar] = count
            // Créer un item directement dans ce pilier, si nécessaire
            // pendant le tour : le dialogue s'ouvre pilier déjà choisi
            // et le nouvel item arrive centré dans cette rangée.
            val addInPillar = TextView(this).apply {
                text = "＋ Item"
                textSize = 12.5f
                gravity = Gravity.CENTER
                setTextColor(0xFFFFFFFF.toInt())
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                background = GradientDrawable().apply {
                    cornerRadius = dp(18).toFloat()
                    setColor(pillarColorOf(pillar))
                }
                setPadding(dp(12), 0, dp(12), 0)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, dp(36)
                ).apply { marginStart = dp(8) }
                contentDescription = "Créer un nouvel item ${pillarName(pillar)}"
                setOnClickListener { showEditItemDialog(null, pillar) }
            }
            header.addView(addInPillar)
            llCoverflow.addView(header)

            // Rangée coverflow du pilier.
            val adapter = MeasureAdapter(
                items = pillarItems,
                coverflow = true,
                coverflowCardWidthPx = cardWidth,
                getEntry = { itemId ->
                    val dayIdx = activeTab.coerceIn(0, 4)
                    weekData.days[dayIdx][itemId] ?: DayEntry()
                },
                onDelta = { item, isAction, delta -> handleDelta(item, isAction, delta) },
                onCycleStatus = { item -> handleCycleStatus(item) },
                onEditItem = { item -> showEditItemDialog(item) }
            )
            val rv = RecyclerView(this).apply {
                layoutManager = LinearLayoutManager(
                    this@MainActivity, LinearLayoutManager.HORIZONTAL, false
                )
                this.adapter = adapter
                setPadding(sidePadding, dp(4), sidePadding, dp(10))
                clipToPadding = false
                overScrollMode = View.OVER_SCROLL_NEVER
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            }
            LinearSnapHelper().attachToRecyclerView(rv)
            rv.addOnScrollListener(object : RecyclerView.OnScrollListener() {
                override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                    applyCoverflowTransform(recyclerView)
                    if (pillar !in coverflowCursorDragging) {
                        syncCoverflowCursor(pillar, pillarItems, recyclerView)
                    }
                }
            })
            coverflowAdapters.add(adapter)
            coverflowRows[pillar] = rv
            llCoverflow.addView(rv)
            llCoverflow.addView(buildCoverflowCursor(pillar, pillarItems, rv))
            rv.post {
                applyCoverflowTransform(rv)
                syncCoverflowCursor(pillar, pillarItems, rv)
            }
        }
    }


    // Curseur sous chaque rangée coverflow : glisser la poignée saute
    // directement à l'item voulu dans le pilier (plus rapide que de
    // swiper carte par carte), et le curseur suit le swipe en retour.
    // Le libellé donne le numéro officiel et la place dans la rangée.
    private fun buildCoverflowCursor(
        pillar: String,
        pillarItems: List<MeasureItem>,
        rv: RecyclerView
    ): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), 0, dp(14), dp(10))
        }
        val label = makeText("", 12f, R.color.text_primary, bold = true).apply {
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(dp(82), dp(36))
            background = GradientDrawable().apply {
                cornerRadius = dp(18).toFloat()
                setColor(ContextCompat.getColor(this@MainActivity, R.color.bg_surface))
                setStroke(dp(1), pillarColorOf(pillar))
            }
        }
        row.addView(label)
        coverflowCursorLabels[pillar] = label

        val track = GradientDrawable().apply {
            cornerRadius = dp(3).toFloat()
            setColor(ContextCompat.getColor(this@MainActivity, R.color.border_subtle))
        }
        val progress = GradientDrawable().apply {
            cornerRadius = dp(3).toFloat()
            setColor(pillarColorOf(pillar))
        }
        val progressDrawable = LayerDrawable(
            arrayOf(track, ClipDrawable(progress, Gravity.START, ClipDrawable.HORIZONTAL))
        ).apply {
            setId(0, android.R.id.background)
            setId(1, android.R.id.progress)
            setLayerHeight(0, dp(6))
            setLayerHeight(1, dp(6))
            setLayerGravity(0, Gravity.CENTER_VERTICAL)
            setLayerGravity(1, Gravity.CENTER_VERTICAL)
        }
        val cursor = SeekBar(this).apply {
            max = (pillarItems.size - 1).coerceAtLeast(0)
            setProgress(0)
            isEnabled = pillarItems.size > 1
            setSplitTrack(false)
            setProgressDrawable(progressDrawable)
            thumb = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setSize(dp(24), dp(24))
                setColor(pillarColorOf(pillar))
                setStroke(dp(2), 0xFFFFFFFF.toInt())
            }
            setPadding(dp(14), 0, dp(14), 0)
            layoutParams = LinearLayout.LayoutParams(
                0, dp(40), 1f
            )
            contentDescription = "Curseur ${pillarName(pillar)} : glisser pour aller à un item"
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar, value: Int, fromUser: Boolean) {
                    if (!fromUser) return
                    val position = value.coerceIn(0, pillarItems.lastIndex)
                    updateCoverflowCursorLabel(pillar, pillarItems, position)
                    scrollCoverflowTo(rv, position)
                }

                override fun onStartTrackingTouch(seekBar: SeekBar) {
                    coverflowCursorDragging.add(pillar)
                }

                override fun onStopTrackingTouch(seekBar: SeekBar) {
                    coverflowCursorDragging.remove(pillar)
                    val position = seekBar.progress.coerceIn(0, pillarItems.lastIndex)
                    scrollCoverflowTo(rv, position)
                    rv.post {
                        applyCoverflowTransform(rv)
                        syncCoverflowCursor(pillar, pillarItems, rv)
                    }
                }
            })
        }
        row.addView(cursor)
        coverflowCursors[pillar] = cursor
        updateCoverflowCursorLabel(pillar, pillarItems, 0)
        return row
    }

    private fun updateCoverflowCursorLabel(
        pillar: String,
        pillarItems: List<MeasureItem>,
        position: Int
    ) {
        if (pillarItems.isEmpty()) return
        val pos = position.coerceIn(0, pillarItems.lastIndex)
        coverflowCursorLabels[pillar]?.text =
            "n°${pillarItems[pos].number} · ${pos + 1}/${pillarItems.size}"
    }

    private fun scrollCoverflowTo(rv: RecyclerView, position: Int) {
        val cardWidth = (resources.displayMetrics.widthPixels * 0.80f).toInt()
        val offset = ((rv.width - cardWidth) / 2).coerceAtLeast(0)
        (rv.layoutManager as? LinearLayoutManager)
            ?.scrollToPositionWithOffset(position, offset)
    }

    // Position de la carte la plus proche du centre de la rangée :
    // c'est elle que le curseur doit indiquer après un swipe.
    private fun centeredCoverflowPosition(rv: RecyclerView): Int {
        if (rv.childCount == 0) return 0
        val center = rv.width / 2f
        var bestPosition = 0
        var bestDistance = Float.MAX_VALUE
        for (i in 0 until rv.childCount) {
            val child = rv.getChildAt(i)
            val position = rv.getChildAdapterPosition(child)
            if (position == RecyclerView.NO_POSITION) continue
            val distance = abs(center - (child.left + child.right) / 2f)
            if (distance < bestDistance) {
                bestDistance = distance
                bestPosition = position
            }
        }
        return bestPosition
    }

    private fun syncCoverflowCursor(
        pillar: String,
        pillarItems: List<MeasureItem>,
        rv: RecyclerView
    ) {
        if (pillarItems.isEmpty() || pillar in coverflowCursorDragging) return
        val position = centeredCoverflowPosition(rv)
            .coerceIn(0, pillarItems.lastIndex)
        val cursor = coverflowCursors[pillar] ?: return
        if (cursor.max != pillarItems.lastIndex) cursor.max = pillarItems.lastIndex
        if (cursor.progress != position) cursor.progress = position
        updateCoverflowCursorLabel(pillar, pillarItems, position)
    }

    // Effet coverflow : carte centrale pleine taille et de face,
    // voisines réduites, inclinées et légèrement transparentes.
    private fun applyCoverflowTransform(rv: RecyclerView) {
        val center = rv.width / 2f
        for (i in 0 until rv.childCount) {
            val child = rv.getChildAt(i)
            val childCenter = (child.left + child.right) / 2f
            val distance = if (child.width > 0) {
                (abs(center - childCenter) / child.width).coerceIn(0f, 1f)
            } else 0f
            val scale = 1f - 0.14f * distance
            child.scaleX = scale
            child.scaleY = scale
            child.alpha = 1f - 0.35f * distance
            child.cameraDistance = 12000f
            child.rotationY = if (childCenter < center) 20f * distance else -20f * distance
            child.elevation = (1f - distance) * dp(8)
        }
    }

    private fun updateCoverflowHeaders() {
        if (coverflowHeaderCounts.isEmpty()) return
        val dayIdx = activeTab.coerceIn(0, 4)
        for ((pillar, tv) in coverflowHeaderCounts) {
            val pillarItems = items.filter { it.pillar == pillar }
            var filled = 0
            var orange = 0
            var red = 0
            for (item in pillarItems) {
                val entry = weekData.days[dayIdx][item.id] ?: DayEntry()
                if (entry.actions + entry.constats > 0 || entry.manualStatus != "AUTO") filled++
                when (ThresholdEvaluator.evaluate(item, entry)) {
                    ThresholdEvaluator.STATUS_ORANGE -> orange++
                    ThresholdEvaluator.STATUS_RED -> red++
                }
            }
            val sb = StringBuilder("$filled/${pillarItems.size} renseignés")
            if (orange > 0) sb.append("  ·  🟠 $orange")
            if (red > 0) sb.append("  ·  🔴 $red")
            tv.text = sb.toString()
        }
    }

    private fun goToItemInCoverflow(item: MeasureItem) {
        measureViewMode = 1
        getSharedPreferences("ui", MODE_PRIVATE).edit()
            .putInt("measure_view_mode", 1).apply()
        renderMeasureViewMode()
        val rv = coverflowRows[item.pillar] ?: return
        val pillarItems = items.filter { it.pillar == item.pillar }.sortedBy { it.number }
        val position = pillarItems.indexOfFirst { it.id == item.id }
        if (position < 0) return
        rv.post {
            scrollCoverflowTo(rv, position)
            rv.post {
                applyCoverflowTransform(rv)
                syncCoverflowCursor(item.pillar, pillarItems, rv)
            }
        }
    }

    // ------------------------------------------------------------------
    // Restitution : ordre officiel 1 à 40, groupé par catégorie.
    // ------------------------------------------------------------------

    private fun buildRestitution() {
        llRestitution.removeAllViews()
        val dayIdx = activeTab.coerceIn(0, 4)
        val st = ExportManager.computeDayStats(items, weekData, dayIdx)

        llRestitution.addView(
            makeText(
                "Restitution — ${DefaultCatalog.DAY_NAMES[dayIdx]} ${weekData.weekKey}",
                17f, R.color.text_primary, bold = true
            )
        )
        llRestitution.addView(
            makeText(
                "Dans l'ordre officiel 1 à 40, groupé par catégorie, " +
                    "quel que soit l'ordre de saisie pendant le tour. " +
                    "Touche un item pour revenir dessus en coverflow.",
                12.5f, R.color.text_secondary
            ).apply { setPadding(0, dp(4), 0, dp(8)) }
        )
        llRestitution.addView(
            makeText(
                "Act: ${st.totalActions}   ·   Const: ${st.totalConstats}   ·   " +
                    "🟠 ${st.orangeCount}   ·   🔴 ${st.redCount}   ·   " +
                    "Durée: ${weekData.durationsMin[dayIdx]} min",
                13f, R.color.text_primary, bold = true
            ).apply { setPadding(0, 0, 0, dp(12)) }
        )

        // Ce qui doit ressortir d'abord devant les collègues,
        // toujours dans l'ordre des numéros.
        val ordered = items.sortedBy { it.number }
        val alerts = ordered.filter {
            val entry = weekData.days[dayIdx][it.id] ?: DayEntry()
            ThresholdEvaluator.evaluate(it, entry) != ThresholdEvaluator.STATUS_NONE
        }.sortedWith(
            compareBy<MeasureItem> {
                val entry = weekData.days[dayIdx][it.id] ?: DayEntry()
                if (ThresholdEvaluator.evaluate(it, entry) == ThresholdEvaluator.STATUS_RED) 0 else 1
            }.thenBy { it.number }
        )
        llRestitution.addView(
            makeText("À faire ressortir", 15f, R.color.text_primary, bold = true)
                .apply { setPadding(0, dp(4), 0, dp(6)) }
        )
        if (alerts.isEmpty()) {
            llRestitution.addView(
                makeText(
                    "Rien en orange ni en rouge pour le moment.",
                    13f, R.color.text_secondary
                ).apply { setPadding(0, 0, 0, dp(10)) }
            )
        } else {
            for (item in alerts) llRestitution.addView(restitutionRow(item, dayIdx))
        }

        // Puis la liste complète, catégorie par catégorie, 1 à 40.
        val categories = DefaultCatalog.CATEGORIES.toList() +
            items.map { it.category }.distinct()
                .filter { cat -> DefaultCatalog.CATEGORIES.none { it.equals(cat, true) } }
        for (category in categories) {
            val catItems = ordered.filter { it.category.equals(category, ignoreCase = true) }
            if (catItems.isEmpty()) continue
            llRestitution.addView(
                makeText(category, 15f, R.color.text_primary, bold = true)
                    .apply { setPadding(0, dp(14), 0, dp(6)) }
            )
            for (item in catItems) llRestitution.addView(restitutionRow(item, dayIdx))
        }

        // Commentaires du jour, à la fin de la restitution.
        val dayComments = weekData.comments[dayIdx]
        if (dayComments.isNotEmpty()) {
            llRestitution.addView(
                makeText("Commentaires du jour", 15f, R.color.text_primary, bold = true)
                    .apply { setPadding(0, dp(14), 0, dp(6)) }
            )
            for (note in dayComments) {
                val dot = when (note.color) {
                    "GREEN" -> "🟢"
                    "YELLOW" -> "🟡"
                    "ORANGE" -> "🟠"
                    "RED" -> "🔴"
                    else -> "•"
                }
                llRestitution.addView(
                    makeText(
                        "$dot ${note.time}  ${note.text}",
                        13f, R.color.text_primary
                    ).apply {
                        setBackgroundResource(R.drawable.bg_card)
                        setPadding(dp(12), dp(10), dp(12), dp(10))
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        ).apply { bottomMargin = dp(8) }
                    }
                )
            }
        }

        val share = TextView(this).apply {
            text = "📤 Partager la restitution (ordre 1 à 40)"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(0xFFFFFFFF.toInt())
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setBackgroundResource(R.drawable.bg_pill_on)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(48)
            ).apply { topMargin = dp(16) }
            setOnClickListener { shareRestitution() }
        }
        llRestitution.addView(share)
    }

    private fun restitutionRow(item: MeasureItem, dayIdx: Int): View {
        val entry = weekData.days[dayIdx][item.id] ?: DayEntry()
        val status = ThresholdEvaluator.evaluate(item, entry)

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(10), dp(10), dp(10))
            setBackgroundResource(
                when (status) {
                    ThresholdEvaluator.STATUS_RED -> R.drawable.bg_card_red
                    ThresholdEvaluator.STATUS_ORANGE -> R.drawable.bg_card_orange
                    else -> R.drawable.bg_card
                }
            )
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(8) }
            setOnClickListener { goToItemInCoverflow(item) }
        }

        val illustration = ItemIllustrationView(this).apply {
            scene = ItemIllustrationView.sceneFor(item)
            accent = pillarColorOf(item.pillar)
            contentDescription = "Illustration : ${item.title}"
            layoutParams = LinearLayout.LayoutParams(dp(58), dp(44)).apply {
                marginEnd = dp(8)
            }
        }
        row.addView(illustration)

        val badge = TextView(this).apply {
            text = "${item.number} • ${item.pillar}"
            textSize = 11f
            gravity = Gravity.CENTER
            setTextColor(0xFFFFFFFF.toInt())
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(pillarColorOf(item.pillar))
            }
            minWidth = dp(44)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, dp(24)
            ).apply {
                marginEnd = dp(8)
            }
            setPadding(dp(6), 0, dp(6), 0)
        }
        row.addView(badge)

        val middle = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
            )
        }
        middle.addView(makeText(item.title, 13.5f, R.color.text_primary, bold = true))
        val meta = StringBuilder(pillarName(item.pillar))
        if (item.orangeThreshold.isNotEmpty()) meta.append("  ·  🟠 ${item.orangeThreshold}")
        if (item.redThreshold.isNotEmpty()) meta.append("  ·  🔴 ${item.redThreshold}")
        meta.append("  ·  Act ${entry.actions}  ·  Const ${entry.constats}")
        middle.addView(
            makeText(meta.toString(), 11.5f, R.color.text_muted)
                .apply { setPadding(0, dp(2), 0, 0) }
        )
        row.addView(middle)

        val statusText = when (status) {
            ThresholdEvaluator.STATUS_RED -> "[ROUGE]"
            ThresholdEvaluator.STATUS_ORANGE -> "ORANGE"
            else -> if (entry.actions + entry.constats > 0) "OK" else "—"
        }
        val statusColor = when (status) {
            ThresholdEvaluator.STATUS_RED -> R.color.count_red_text
            ThresholdEvaluator.STATUS_ORANGE -> R.color.count_orange_text
            else -> R.color.text_muted
        }
        row.addView(
            makeText(statusText, 11.5f, statusColor, bold = true)
                .apply { setPadding(dp(8), 0, 0, 0) }
        )
        return row
    }

    private fun shareRestitution() {
        val dayIdx = activeTab.coerceIn(0, 4)
        val st = ExportManager.computeDayStats(items, weekData, dayIdx)
        val sb = StringBuilder()
        sb.appendLine("70/30 Tour de terrain — Restitution")
        sb.appendLine("${DefaultCatalog.DAY_NAMES[dayIdx]} ${weekData.weekKey}")
        sb.appendLine(
            "Act: ${st.totalActions} · Const: ${st.totalConstats} · " +
                "Orange: ${st.orangeCount} · Rouge: ${st.redCount} · " +
                "Durée: ${weekData.durationsMin[dayIdx]} min"
        )
        val ordered = items.sortedBy { it.number }
        val categories = DefaultCatalog.CATEGORIES.toList() +
            items.map { it.category }.distinct()
                .filter { cat -> DefaultCatalog.CATEGORIES.none { it.equals(cat, true) } }
        for (category in categories) {
            val catItems = ordered.filter { it.category.equals(category, ignoreCase = true) }
            if (catItems.isEmpty()) continue
            sb.appendLine()
            sb.appendLine(category)
            for (item in catItems) {
                val entry = weekData.days[dayIdx][item.id] ?: DayEntry()
                val status = when (ThresholdEvaluator.evaluate(item, entry)) {
                    ThresholdEvaluator.STATUS_RED -> " [ROUGE]"
                    ThresholdEvaluator.STATUS_ORANGE -> " ORANGE"
                    else -> ""
                }
                sb.appendLine(
                    "${item.number}. ${item.title} — Act ${entry.actions}, " +
                        "Const ${entry.constats}$status"
                )
            }
        }
        val dayComments = weekData.comments[dayIdx]
        if (dayComments.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("Commentaires du jour")
            for (note in dayComments) sb.appendLine("${note.time} ${note.text}")
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Restitution 70/30 ${weekData.weekKey}")
            putExtra(Intent.EXTRA_TEXT, sb.toString())
        }
        startActivity(Intent.createChooser(intent, "Partager la restitution"))
    }

    @Suppress("DEPRECATION")
    private fun vibrateLight() {
        try {
            val vib = getSystemService(VIBRATOR_SERVICE) as? Vibrator ?: return
            vib.vibrate(VibrationEffect.createOneShot(12, VibrationEffect.DEFAULT_AMPLITUDE))
        } catch (_: Exception) {}
    }
}
