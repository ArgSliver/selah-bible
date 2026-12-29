package com.selah.bible

import android.Manifest
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.selah.bible.data.BackupManager
import com.selah.bible.data.BibleDatabase
import com.selah.bible.data.BibleVerse
import com.selah.bible.data.CustomFontManager
import com.selah.bible.data.ImportProgress
import com.selah.bible.data.ReadingPlanCatalog
import com.selah.bible.data.SeasonalCalendar
import com.selah.bible.data.SelahHoliday
import com.selah.bible.data.SettingsStore
import com.selah.bible.data.StarterKjvData
import com.selah.bible.data.Translation
import com.selah.bible.data.VotdEngine
import com.selah.bible.data.importer.BibleTextParser
import com.selah.bible.data.importer.EpubImporter
import com.selah.bible.data.importer.PdfImporter
import com.selah.bible.data.importer.SqliteImporter
import com.selah.bible.notify.ReminderReceiver
import com.selah.bible.notify.ReminderScheduler
import com.selah.bible.ui.components.HolidayDevotionalSheet
import com.selah.bible.ui.components.SeasonalAmbientOverlay
import com.selah.bible.ui.screens.HomeScreen
import com.selah.bible.ui.screens.PlansScreen
import com.selah.bible.ui.screens.ReaderScreen
import com.selah.bible.ui.screens.SearchLibraryScreen
import com.selah.bible.ui.screens.SecretTestingSheet
import com.selah.bible.ui.screens.SettingsScreen
import com.selah.bible.ui.theme.LocalSelahPalette
import com.selah.bible.ui.theme.SelahTheme
import com.selah.bible.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate

private enum class NavTab(val label: String) {
    HOME("Home"),
    READER("Bible"),
    PLANS("Plans"),
    LIBRARY("Search"),
    SETTINGS("Studio")
}

class MainActivity : ComponentActivity() {

    private lateinit var db: BibleDatabase
    private lateinit var settingsStore: SettingsStore
    private lateinit var votdEngine: VotdEngine

    private var currentTab by mutableStateOf(NavTab.HOME)
    private var readerBookId by mutableIntStateOf(19)
    private var readerChapter by mutableIntStateOf(23)
    private var readerFocusVerse by mutableStateOf<Int?>(null)
    private var refreshTick by mutableIntStateOf(0)

    private var importProgress by mutableStateOf<ImportProgress?>(null)
    private var importStatusMessage by mutableStateOf<String?>(null)
    private var pendingMergeTarget: Translation? = null
    private var pendingNotifToggle: String? = null

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            val target = pendingNotifToggle
            pendingNotifToggle = null
            if (granted && target != null) {
                if (target == "daily") {
                    settingsStore.update { it.copy(notifyDailyVerseStreak = true) }
                } else if (target == "challenge") {
                    settingsStore.update { it.copy(notifyReadingChallenge = true) }
                }
                ReminderScheduler.syncSchedule(this)
                val s = settingsStore.current()
                Toast.makeText(
                    this,
                    "Daily reminder set for ${ReminderScheduler.formatTime(s.reminderHour, s.reminderMinute)}",
                    Toast.LENGTH_SHORT
                ).show()
            } else if (!granted && target != null) {
                Toast.makeText(
                    this,
                    "Enable notification permission in Android Settings to use reminders.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    private val multiFilePicker = registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        val target = pendingMergeTarget
        pendingMergeTarget = null
        if (!uris.isNullOrEmpty()) runMultiBibleImport(uris, forcedKind = null, targetTranslation = target)
    }
    private val epubPicker = registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (!uris.isNullOrEmpty()) runMultiBibleImport(uris, forcedKind = "epub", targetTranslation = null)
    }
    private val pdfPicker = registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (!uris.isNullOrEmpty()) runMultiBibleImport(uris, forcedKind = "pdf", targetTranslation = null)
    }
    private val sqlitePicker = registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (!uris.isNullOrEmpty()) runMultiBibleImport(uris, forcedKind = "sqlite", targetTranslation = null)
    }

    private val fontPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val fileName = resolveDisplayName(uri) ?: "custom.ttf"
            lifecycleScope.launch(Dispatchers.IO) {
                val res = runCatching {
                    CustomFontManager.importFontFromUri(this@MainActivity, uri, fileName)
                }
                withContext(Dispatchers.Main) {
                    res.onSuccess { entry ->
                        settingsStore.update { it.copy(customFontFileName = entry.fileName) }
                        refreshTick++
                        Toast.makeText(
                            this@MainActivity,
                            "Imported font \"${entry.displayName}\" (${entry.originalFormat})",
                            Toast.LENGTH_SHORT
                        ).show()
                    }.onFailure { err ->
                        Toast.makeText(
                            this@MainActivity,
                            "Font import failed: ${err.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        }
    }

    private val backupExportLauncher =
        registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            if (uri != null) {
                lifecycleScope.launch(Dispatchers.IO) {
                    val result = runCatching {
                        val json = BackupManager.exportUserDataJson(db)
                        contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                    }
                    withContext(Dispatchers.Main) {
                        Toast.makeText(
                            this@MainActivity,
                            if (result.isSuccess) "Offline backup saved!" else "Backup failed: ${result.exceptionOrNull()?.message}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }

    private val backupImportLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                lifecycleScope.launch(Dispatchers.IO) {
                    val result = runCatching {
                        val text = contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                            ?: error("Could not read backup file")
                        BackupManager.importUserDataJson(db, text)
                    }
                    withContext(Dispatchers.Main) {
                        if (result.isSuccess) {
                            refreshTick++
                            WidgetUpdater.updateAllWidgets(this@MainActivity)
                            Toast.makeText(this@MainActivity, "Restored ${result.getOrNull()} records!", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(this@MainActivity, "Restore failed: ${result.exceptionOrNull()?.message}", Toast.LENGTH_LONG).show()
                        }
                    }
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as SelahApp
        db = app.database
        settingsStore = app.settingsStore
        votdEngine = VotdEngine(db, settingsStore)

        val initial = settingsStore.current()
        // Seamless migration: preserve active challenge ONLY if the user already completed chapters in it
        if (!initial.hasStartedPlan && db.getCompletedChaptersForPlan(initial.activePlanId).isNotEmpty()) {
            settingsStore.update { it.copy(hasStartedPlan = true) }
        }
        readerBookId = initial.lastBookId
        readerChapter = initial.lastChapter

        handleWidgetIntent(intent)
        importBundledAssetBiblesIfAny()
        ReminderScheduler.syncSchedule(this)

        setContent {
            val settings by settingsStore.state.collectAsState()

            LaunchedEffect(settings.keepScreenOn) {
                if (settings.keepScreenOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            SelahTheme(settings = settings) {
                SelahRootContent(settings = settings)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Two-way sync between in-app VOTD/streak and home screen widgets
        refreshTick++
        WidgetUpdater.updateAllWidgets(this, forceNewVotd = false)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleWidgetIntent(intent)
    }

    private fun handleWidgetIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.getStringExtra(ReminderScheduler.EXTRA_OPEN_TAB)) {
            "plans" -> {
                currentTab = NavTab.PLANS
                return
            }
            "home" -> {
                currentTab = NavTab.HOME
                return
            }
        }
        val b = intent.getIntExtra(WidgetUpdater.EXTRA_BOOK_ID, -1)
        val c = intent.getIntExtra(WidgetUpdater.EXTRA_CHAPTER, -1)
        val v = intent.getIntExtra(WidgetUpdater.EXTRA_VERSE, -1)
        if (b in 1..66 && c >= 1) {
            readerBookId = b
            readerChapter = c
            readerFocusVerse = if (v >= 1) v else null
            currentTab = NavTab.READER
        }
    }

    private fun handleToggleNotification(target: String, enabled: Boolean) {
        if (!enabled) {
            if (target == "daily") {
                settingsStore.update { it.copy(notifyDailyVerseStreak = false) }
            } else {
                settingsStore.update { it.copy(notifyReadingChallenge = false) }
            }
            ReminderScheduler.syncSchedule(this)
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !ReminderScheduler.hasNotificationPermission(this)
        ) {
            pendingNotifToggle = target
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }
        if (target == "daily") {
            settingsStore.update { it.copy(notifyDailyVerseStreak = true) }
        } else {
            settingsStore.update { it.copy(notifyReadingChallenge = true) }
        }
        ReminderScheduler.syncSchedule(this)
        val s = settingsStore.current()
        Toast.makeText(
            this,
            "Daily reminder set for ${ReminderScheduler.formatTime(s.reminderHour, s.reminderMinute)}",
            Toast.LENGTH_SHORT
        ).show()
    }

    /**
     * If the user placed pre-converted .sqlite Bibles in app/src/main/assets/bibles/
     * before compiling their own APK, auto-import them seamlessly on first launch.
     */
    private fun importBundledAssetBiblesIfAny() {
        lifecycleScope.launch(Dispatchers.IO) {
            val files = runCatching { assets.list("bibles")?.toList().orEmpty() }.getOrDefault(emptyList())
                .filter { it.endsWith(".sqlite", true) || it.endsWith(".db", true) }
            if (files.isEmpty()) return@launch

            val existingIds = db.getTranslations().map { it.id }.toSet()
            var importedAny = false
            for (name in files) {
                val (inferredId, inferredCode, inferredName) = BibleTextParser.inferTranslationMeta(name)
                if (inferredId in existingIds) continue

                val temp = File(cacheDir, "asset_$name")
                runCatching {
                    assets.open("bibles/$name").use { input ->
                        FileOutputStream(temp).use { output -> input.copyTo(output) }
                    }
                    var trId = inferredId
                    var trCode = inferredCode
                    var trName = inferredName
                    val verses = ArrayList<BibleVerse>(32000)
                    SQLiteDatabase.openDatabase(temp.absolutePath, null, SQLiteDatabase.OPEN_READONLY).use { src ->
                        runCatching {
                            src.rawQuery("SELECT key, value FROM meta", null).use { c ->
                                while (c.moveToNext()) {
                                    when (c.getString(0)) {
                                        "id" -> trId = c.getString(1)
                                        "code" -> trCode = c.getString(1)
                                        "name" -> trName = c.getString(1)
                                    }
                                }
                            }
                        }
                        if (trId !in existingIds) {
                            src.rawQuery("SELECT book_id, chapter, verse, text FROM verses ORDER BY book_id, chapter, verse", null).use { c ->
                                while (c.moveToNext()) {
                                    verses.add(BibleVerse(trId, c.getInt(0), c.getInt(1), c.getInt(2), c.getString(3)))
                                }
                            }
                        }
                    }
                    if (verses.isNotEmpty()) {
                        db.saveImportedTranslation(trId, trCode, trName, verses)
                        importedAny = true
                    }
                }
                temp.delete()
            }
            if (importedAny) {
                withContext(Dispatchers.Main) {
                    refreshTick++
                    WidgetUpdater.updateAllWidgets(this@MainActivity)
                }
            }
        }
    }

    private fun detectFileKind(fileName: String, forcedKind: String?): String {
        if (forcedKind != null) return forcedKind
        val lower = fileName.lowercase()
        return when {
            lower.endsWith(".sqlite") || lower.endsWith(".sqlite3") || lower.endsWith(".db") -> "sqlite"
            lower.endsWith(".epub") -> "epub"
            lower.endsWith(".pdf") -> "pdf"
            else -> "epub"
        }
    }

    private fun runMultiBibleImport(
        uris: List<Uri>,
        forcedKind: String?,
        targetTranslation: Translation?
    ) {
        importStatusMessage = null
        lifecycleScope.launch(Dispatchers.IO) {
            val entries = uris.map { uri ->
                val name = resolveDisplayName(uri) ?: "bible.${forcedKind ?: "epub"}"
                val kind = detectFileKind(name, forcedKind)
                val priority = when (kind) {
                    "sqlite" -> 0
                    "epub" -> 1
                    else -> 2
                }
                Triple(uri, name, kind) to priority
            }.sortedBy { it.second }.map { it.first }

            val summaries = LinkedHashMap<String, Triple<Translation, Int, Int>>() // trId -> (tr, addedTotal, upgradedTotal)
            val errors = mutableListOf<String>()
            var lastTranslation: Translation? = null

            entries.forEachIndexed { fileIdx, (uri, fileName, kind) ->
                val fileLabel = "[${fileIdx + 1}/${entries.size}] $fileName"

                val parsedResult = runCatching {
                    when (kind) {
                        "sqlite" -> {
                            val parsed = SqliteImporter.parseFromUri(
                                this@MainActivity, uri, fileName, overrideTranslationId = targetTranslation?.id
                            ) { p ->
                                lifecycleScope.launch(Dispatchers.Main) {
                                    importProgress = p.copy(stage = "$fileLabel • ${p.stage}")
                                }
                            }
                            Triple(
                                targetTranslation?.id ?: parsed.translationId,
                                targetTranslation?.code ?: parsed.code,
                                targetTranslation?.name ?: parsed.name
                            ) to parsed.verses
                        }
                        "pdf" -> {
                            val batch = PdfImporter.parseFromUri(
                                this@MainActivity, uri, fileName, overrideTranslationId = targetTranslation?.id
                            ) { p ->
                                lifecycleScope.launch(Dispatchers.Main) {
                                    importProgress = p.copy(stage = "$fileLabel • ${p.stage}")
                                }
                            }
                            Triple(
                                targetTranslation?.id ?: batch.detected.id,
                                targetTranslation?.code ?: batch.detected.code,
                                targetTranslation?.name ?: batch.detected.name
                            ) to batch.verses
                        }
                        else -> {
                            val batch = EpubImporter.parseFromUri(
                                this@MainActivity, uri, fileName, overrideTranslationId = targetTranslation?.id
                            ) { p ->
                                lifecycleScope.launch(Dispatchers.Main) {
                                    importProgress = p.copy(stage = "$fileLabel • ${p.stage}")
                                }
                            }
                            Triple(
                                targetTranslation?.id ?: batch.detected.id,
                                targetTranslation?.code ?: batch.detected.code,
                                targetTranslation?.name ?: batch.detected.name
                            ) to batch.verses
                        }
                    }
                }

                parsedResult.onSuccess { (meta, verses) ->
                    if (verses.isEmpty()) {
                        errors.add("$fileName: no verses detected")
                    } else {
                        lifecycleScope.launch(Dispatchers.Main) {
                            importProgress = ImportProgress(
                                stage = "$fileLabel • Merging ${verses.size} verses into ${meta.second}…",
                                fraction = 0.94f,
                                versesParsed = verses.size
                            )
                        }
                        val merge = db.mergeImportedTranslation(meta.first, meta.second, meta.third, verses)
                        lastTranslation = merge.translation
                        val prev = summaries[meta.first]
                        summaries[meta.first] = Triple(
                            merge.translation,
                            (prev?.second ?: 0) + merge.addedVerses,
                            (prev?.third ?: 0) + merge.upgradedVerses
                        )
                    }
                }.onFailure { err ->
                    errors.add("$fileName: ${err.message}")
                }
            }

            withContext(Dispatchers.Main) {
                importProgress = null
                lastTranslation?.let { tr ->
                    settingsStore.update { it.copy(activeTranslationId = tr.id) }
                }
                val parts = mutableListOf<String>()
                summaries.values.forEach { (tr, added, upgraded) ->
                    val cov = db.getBookCoverage(tr.id)
                    val full = cov.count { it.isComplete }
                    val partial = cov.count { it.isPartial }
                    val missing = cov.count { it.isMissing }
                    val delta = buildString {
                        if (added > 0) append("+$added new")
                        if (upgraded > 0) {
                            if (isNotEmpty()) append(", ")
                            append("$upgraded improved")
                        }
                        if (isEmpty()) append("already up to date")
                    }
                    val covSummary = buildString {
                        append("$full/66 full")
                        if (partial > 0) append(", $partial partial")
                        if (missing > 0) append(", $missing missing")
                    }
                    parts.add("${tr.code}: $covSummary • ${tr.verseCount} verses ($delta)")
                }
                if (errors.isNotEmpty()) {
                    parts.add("Issues: ${errors.joinToString("; ")}")
                }
                importStatusMessage = if (parts.isNotEmpty()) {
                    parts.joinToString("\n")
                } else {
                    "No verses imported."
                }
                refreshTick++
                WidgetUpdater.updateAllWidgets(this@MainActivity)
            }
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) return c.getString(0)
        }
        return uri.lastPathSegment
    }

    private var holidayModalTarget by mutableStateOf<SelahHoliday?>(null)
    private var showSecretTestingSheet by mutableStateOf(false)

    @Composable
    private fun SelahRootContent(settings: com.selah.bible.data.UserSettings) {
        val palette = LocalSelahPalette.current
        // Read refreshTick to trigger lightweight recomposition after local SQLite mutations
        val tick = refreshTick

        val translations = db.getTranslations()
        val activeTranslation = translations.find { it.id == settings.activeTranslationId } ?: translations.firstOrNull()
        val activeTranslationCode = activeTranslation?.code ?: StarterKjvData.TRANSLATION_CODE
        val effectiveDate = SeasonalCalendar.effectiveDate(settings)
        val activeHoliday = SeasonalCalendar.detectHoliday(effectiveDate)
        val votd = votdEngine.getTodayVotd(forceNew = false)
        val isVotdFav = db.isFavorite(votd.bookId, votd.chapter, votd.startVerse)
        val streak = db.getStreakStats()
        val availablePlans = ReadingPlanCatalog.visiblePlans(effectiveDate)
        val activePlan = ReadingPlanCatalog.resolveActivePlan(settings.activePlanId, effectiveDate)
        val isActivePlanInSeason = ReadingPlanCatalog.isSeasonalPlanAvailable(settings.activePlanId, effectiveDate)
        val completedPlanKeys = if (settings.hasStartedPlan && isActivePlanInSeason) {
            db.getCompletedChaptersForPlan(activePlan.id)
        } else {
            emptySet()
        }

        // Automatically retire expired seasonal challenges (e.g. Christmas Devotional after Dec 25)
        // without auto-starting Bible in a Year.
        LaunchedEffect(effectiveDate, settings.activePlanId, settings.hasStartedPlan) {
            if (!ReadingPlanCatalog.isSeasonalPlanAvailable(settings.activePlanId, effectiveDate)) {
                settingsStore.update { cur ->
                    cur.copy(
                        activePlanId = "canonical_365",
                        hasStartedPlan = false,
                        notifyReadingChallenge = false
                    )
                }
                ReminderScheduler.syncSchedule(this@MainActivity)
            }
        }

        // Always keep the Home Screen VOTD widget locked in sync with the in-app VOTD
        LaunchedEffect(votd.epochDay, votd.bookId, votd.chapter, votd.startVerse, settings.activeTranslationId) {
            WidgetUpdater.updateVotdWidgets(this@MainActivity, forceNew = false)
        }

        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = palette.background,
                bottomBar = {
                    NavigationBar(
                        containerColor = palette.surface,
                        tonalElevation = 0.dp
                    ) {
                        val items = listOf(
                            NavTab.HOME to Icons.Outlined.Home,
                            NavTab.READER to Icons.Outlined.AutoStories,
                            NavTab.PLANS to Icons.Outlined.CalendarMonth,
                            NavTab.LIBRARY to Icons.Outlined.Search,
                            NavTab.SETTINGS to Icons.Outlined.Tune
                        )
                        items.forEach { (tab, icon) ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = { Icon(icon, contentDescription = tab.label) },
                                label = if (settings.showNavLabels) {
                                    { Text(tab.label, fontSize = 11.sp) }
                                } else null,
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = palette.accent,
                                    selectedTextColor = palette.accent,
                                    unselectedIconColor = palette.textSecondary,
                                    unselectedTextColor = palette.textSecondary,
                                    indicatorColor = palette.accent.copy(alpha = 0.14f)
                                )
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    // Keep tick referenced cleanly so DB mutations refresh screens immediately
                    val _sync = tick
                    when (currentTab) {
                        NavTab.HOME -> HomeScreen(
                            settings = settings,
                            votd = votd,
                            isVotdFavorite = isVotdFav,
                            streak = streak,
                            activePlan = activePlan,
                            planCompletedKeys = completedPlanKeys,
                            translations = translations,
                            onRefreshVotd = {
                                votdEngine.getTodayVotd(forceNew = true)
                                refreshTick++
                                WidgetUpdater.updateVotdWidgets(this@MainActivity, forceNew = false)
                            },
                            onToggleVotdFavorite = {
                                db.toggleFavorite(
                                    BibleVerse(
                                        translationId = settings.activeTranslationId,
                                        bookId = votd.bookId,
                                        chapter = votd.chapter,
                                        verse = votd.startVerse,
                                        text = votd.text
                                    )
                                )
                                refreshTick++
                                WidgetUpdater.updateFavoritesWidgets(this@MainActivity, delta = 0)
                            },
                            onOpenReader = { b, c, v ->
                                readerBookId = b
                                readerChapter = c
                                readerFocusVerse = v
                                settingsStore.update { it.copy(lastBookId = b, lastChapter = c) }
                                currentTab = NavTab.READER
                            },
                            onMarkTodayRead = {
                                db.recordReadingActivity(1)
                                refreshTick++
                                WidgetUpdater.updateVotdWidgets(this@MainActivity)
                            },
                            onOpenPlans = { currentTab = NavTab.PLANS },
                            onOpenChristmasChallenge = {
                                settingsStore.update { it.copy(activePlanId = ReadingPlanCatalog.PLAN_ID_CHRISTMAS_ADVENT) }
                                currentTab = NavTab.PLANS
                            },
                            onOpenHolidayDevotional = { holiday -> holidayModalTarget = holiday },
                            onToggleSeasonalVisuals = { enabled ->
                                settingsStore.update { it.copy(seasonalVisualsEnabled = enabled) }
                            },
                            onResetSimulatedDate = {
                                settingsStore.update { it.copy(debugSimulatedHoliday = SeasonalCalendar.SIM_AUTO) }
                                votdEngine.getTodayVotd(forceNew = false)
                                refreshTick++
                                WidgetUpdater.updateVotdWidgets(this@MainActivity, forceNew = false)
                            },
                            onOpenImport = { currentTab = NavTab.SETTINGS },
                            onQuickToggleTheme = {
                                settingsStore.update { cur ->
                                    val nextTheme = if (palette.isDark) "warm_paper" else "amoled_black"
                                    cur.copy(
                                        followSystemTheme = false,
                                        themeId = nextTheme,
                                        accentOverrideId = "default"
                                    )
                                }
                            }
                        )

                        NavTab.READER -> {
                            val verses = db.getChapterVerses(settings.activeTranslationId, readerBookId, readerChapter)
                            val favsInCh = db.getFavoriteVersesInChapter(readerBookId, readerChapter)
                            val hlInCh = db.getChapterHighlights(readerBookId, readerChapter)
                            val notesInCh = db.getChapterNoteObjects(readerBookId, readerChapter)
                            val coverage = db.getBookCoverage(settings.activeTranslationId)
                            val bookChapterCounts = coverage.associate { it.book.id to it.chaptersLoaded }
                            val availBooks = coverage.filter { it.chaptersLoaded > 0 }.map { it.book.id }.toSet()
                            val chKey = "$readerBookId:$readerChapter"

                            ReaderScreen(
                                bookId = readerBookId,
                                chapter = readerChapter,
                                focusVerse = readerFocusVerse,
                                verses = verses,
                                favoritesInChapter = favsInCh,
                                highlightsInChapter = hlInCh,
                                notesInChapter = notesInCh,
                                availableBookIds = availBooks,
                                bookChapterCounts = bookChapterCounts,
                                availableChaptersForBook = { b -> db.getAvailableChaptersForBook(settings.activeTranslationId, b) },
                                translations = translations,
                                settings = settings,
                                isChapterCompletedInPlan = settings.hasStartedPlan && chKey in completedPlanKeys,
                                onNavigateChapter = { b, c ->
                                    readerBookId = b
                                    readerChapter = c
                                    readerFocusVerse = null
                                    settingsStore.update { it.copy(lastBookId = b, lastChapter = c) }
                                },
                                onSelectTranslation = { id ->
                                    settingsStore.update { it.copy(activeTranslationId = id) }
                                    WidgetUpdater.updateAllWidgets(this@MainActivity)
                                },
                                onSetFavorites = { selectedVerses, favorite ->
                                    db.setFavorites(selectedVerses, favorite)
                                    refreshTick++
                                    WidgetUpdater.updateFavoritesWidgets(this@MainActivity, delta = 0)
                                },
                                onSetHighlights = { b, c, verseNums, colorKey ->
                                    db.setHighlights(b, c, verseNums, colorKey)
                                    refreshTick++
                                },
                                onSavePassageNote = { b, c, verseNums, note, replaceAnchor ->
                                    db.savePassageNote(b, c, verseNums, note, replaceAnchor)
                                    refreshTick++
                                },
                                onCompareVerses = { b, c, verseNums ->
                                    db.compareVersesAcrossTranslations(b, c, verseNums)
                                },
                                onMarkChapterRead = { b, c ->
                                    db.recordReadingActivity(1)
                                    if (settings.hasStartedPlan) {
                                        db.setPlanChapterCompleted(activePlan.id, "$b:$c", true)
                                    }
                                    refreshTick++
                                    WidgetUpdater.updateVotdWidgets(this@MainActivity)
                                },
                                onUpdateSettings = { transform -> settingsStore.update(transform) },
                                onOpenImport = { currentTab = NavTab.SETTINGS }
                            )
                        }

                        NavTab.PLANS -> PlansScreen(
                            settings = settings,
                            availablePlans = availablePlans,
                            activePlan = activePlan,
                            completedKeys = completedPlanKeys,
                            onStartPlan = { planId ->
                                settingsStore.update {
                                    it.copy(
                                        activePlanId = planId,
                                        hasStartedPlan = true,
                                        planStartEpochDay = LocalDate.now().toEpochDay()
                                    )
                                }
                                ReminderScheduler.syncSchedule(this@MainActivity)
                                refreshTick++
                            },
                            onStopPlan = {
                                settingsStore.update {
                                    it.copy(
                                        hasStartedPlan = false,
                                        notifyReadingChallenge = false
                                    )
                                }
                                ReminderScheduler.syncSchedule(this@MainActivity)
                                refreshTick++
                            },
                            onSelectPlan = { planId ->
                                settingsStore.update { it.copy(activePlanId = planId) }
                                ReminderScheduler.syncSchedule(this@MainActivity)
                                refreshTick++
                            },
                            onToggleChapterDone = { planId, chKey, completed ->
                                db.setPlanChapterCompleted(planId, chKey, completed)
                                refreshTick++
                                WidgetUpdater.updateVotdWidgets(this@MainActivity)
                            },
                            onResetPlan = { planId ->
                                db.resetPlan(planId)
                                settingsStore.update {
                                    it.copy(
                                        hasStartedPlan = true,
                                        planStartEpochDay = LocalDate.now().toEpochDay()
                                    )
                                }
                                ReminderScheduler.syncSchedule(this@MainActivity)
                                refreshTick++
                            },
                            onOpenChapter = { b, c ->
                                readerBookId = b
                                readerChapter = c
                                readerFocusVerse = null
                                settingsStore.update { it.copy(lastBookId = b, lastChapter = c) }
                                currentTab = NavTab.READER
                            }
                        )

                        NavTab.LIBRARY -> SearchLibraryScreen(
                            settings = settings,
                            favorites = db.getFavorites(),
                            highlights = db.getAllHighlights(),
                            notes = db.getAllNotes(),
                            onSearch = { q, t -> db.searchVerses(settings.activeTranslationId, q, t) },
                            onLoadVerseText = { b, c, v -> db.getPassageText(settings.activeTranslationId, b, c, v, v) },
                            onRemoveFavorite = { fav ->
                                db.removeFavorite(fav.bookId, fav.chapter, fav.verse)
                                refreshTick++
                                WidgetUpdater.updateFavoritesWidgets(this@MainActivity, delta = 0)
                            },
                            onOpenVerse = { b, c, v ->
                                readerBookId = b
                                readerChapter = c
                                readerFocusVerse = v
                                settingsStore.update { it.copy(lastBookId = b, lastChapter = c) }
                                currentTab = NavTab.READER
                            }
                        )

                        NavTab.SETTINGS -> SettingsScreen(
                            settings = settings,
                            translations = translations,
                            customFonts = CustomFontManager.listCustomFonts(this@MainActivity),
                            importProgress = importProgress,
                            importStatusMessage = importStatusMessage,
                            onSelectTranslation = { id ->
                                settingsStore.update { it.copy(activeTranslationId = id) }
                                WidgetUpdater.updateAllWidgets(this@MainActivity)
                            },
                            onDeleteTranslation = { id ->
                                db.deleteTranslation(id)
                                val remaining = db.getTranslations()
                                if (settings.activeTranslationId == id) {
                                    val nextId = remaining.firstOrNull()?.id ?: StarterKjvData.TRANSLATION_ID
                                    settingsStore.update { it.copy(activeTranslationId = nextId) }
                                }
                                refreshTick++
                                WidgetUpdater.updateAllWidgets(this@MainActivity)
                            },
                            onRenameTranslation = { id, code, name ->
                                db.renameTranslation(id, code, name)
                                refreshTick++
                                WidgetUpdater.updateAllWidgets(this@MainActivity)
                            },
                            onRestoreStarterKjv = {
                                db.restoreStarterKjv()
                                settingsStore.update { it.copy(activeTranslationId = StarterKjvData.TRANSLATION_ID) }
                                refreshTick++
                                WidgetUpdater.updateAllWidgets(this@MainActivity)
                            },
                            onLoadBookCoverage = { trId -> db.getBookCoverage(trId) },
                            onPickMultipleFiles = { target ->
                                pendingMergeTarget = target
                                multiFilePicker.launch(arrayOf("*/*"))
                            },
                            onPickEpub = {
                                epubPicker.launch(arrayOf("application/epub+zip", "application/octet-stream", "*/*"))
                            },
                            onPickPdf = {
                                pdfPicker.launch(arrayOf("application/pdf", "*/*"))
                            },
                            onPickSqlite = {
                                sqlitePicker.launch(arrayOf("application/x-sqlite3", "application/octet-stream", "*/*"))
                            },
                            onPickCustomFont = {
                                fontPicker.launch(arrayOf("*/*"))
                            },
                            onDeleteCustomFont = { fileName ->
                                CustomFontManager.deleteFont(this@MainActivity, fileName)
                                if (settings.customFontFileName == fileName) {
                                    settingsStore.update { it.copy(customFontFileName = null) }
                                }
                                refreshTick++
                            },
                            onUpdateSettings = { transform -> settingsStore.update(transform) },
                            onToggleDailyStreakNotif = { enabled -> handleToggleNotification("daily", enabled) },
                            onToggleChallengeNotif = { enabled -> handleToggleNotification("challenge", enabled) },
                            onUpdateReminderTime = { h, m ->
                                settingsStore.update { it.copy(reminderHour = h, reminderMinute = m) }
                                ReminderScheduler.syncSchedule(this@MainActivity)
                            },
                            onRefreshWidgets = {
                                WidgetUpdater.updateAllWidgets(this@MainActivity)
                                Toast.makeText(this@MainActivity, "Home screen widgets synced!", Toast.LENGTH_SHORT).show()
                            },
                            onExportBackup = {
                                backupExportLauncher.launch("selah_bible_backup.json")
                            },
                            onImportBackup = {
                                backupImportLauncher.launch(arrayOf("application/json", "*/*"))
                            },
                            onOpenSecretTestingLab = {
                                showSecretTestingSheet = true
                            }
                        )
                    }
                }
            }

            // Lightweight, battery-friendly seasonal ambient overlay (ONLY active on holidays when toggled on)
            SeasonalAmbientOverlay(
                holiday = activeHoliday,
                enabled = settings.seasonalVisualsEnabled
            )
        }

        // Holiday Devotional Modal (Thanksgiving, Christmas, Palm Sunday, Easter)
        holidayModalTarget?.let { targetHoliday ->
            HolidayDevotionalSheet(
                holiday = targetHoliday,
                isHolidayActiveToday = activeHoliday == targetHoliday,
                seasonalVisualsEnabled = settings.seasonalVisualsEnabled,
                activeTranslationCode = activeTranslationCode,
                loadPassageText = { loc ->
                    db.getPassageText(
                        settings.activeTranslationId,
                        loc.bookId,
                        loc.chapter,
                        loc.startVerse,
                        loc.endVerse
                    )
                },
                onToggleSeasonalVisuals = { enabled ->
                    settingsStore.update { it.copy(seasonalVisualsEnabled = enabled) }
                },
                onOpenReader = { b, c, v ->
                    readerBookId = b
                    readerChapter = c
                    readerFocusVerse = v
                    settingsStore.update { it.copy(lastBookId = b, lastChapter = c) }
                    currentTab = NavTab.READER
                },
                onOpenChristmasChallenge = {
                    settingsStore.update { cur ->
                        val sim = if (SeasonalCalendar.isAdventCountdownSeason(effectiveDate)) {
                            cur.debugSimulatedHoliday
                        } else {
                            SeasonalCalendar.SIM_ADVENT
                        }
                        cur.copy(
                            debugSimulatedHoliday = sim,
                            activePlanId = ReadingPlanCatalog.PLAN_ID_CHRISTMAS_ADVENT
                        )
                    }
                    currentTab = NavTab.PLANS
                },
                onDismiss = { holidayModalTarget = null }
            )
        }

        // Secret 5-Tap Feature Testing Lab
        if (showSecretTestingSheet) {
            SecretTestingSheet(
                settings = settings,
                currentVotd = votd,
                onSetSimulatedHoliday = { simId ->
                    settingsStore.update { it.copy(debugSimulatedHoliday = simId) }
                    votdEngine.getTodayVotd(forceNew = false)
                    refreshTick++
                    WidgetUpdater.updateVotdWidgets(this@MainActivity, forceNew = false)
                },
                onToggleSeasonalVisuals = { enabled ->
                    settingsStore.update { it.copy(seasonalVisualsEnabled = enabled) }
                },
                onPreviewHolidayModal = { holiday ->
                    showSecretTestingSheet = false
                    holidayModalTarget = holiday
                },
                onDrawFreshVotd = {
                    votdEngine.getTodayVotd(forceNew = true)
                    refreshTick++
                    WidgetUpdater.updateVotdWidgets(this@MainActivity, forceNew = false)
                },
                onOpenChristmasChallenge = {
                    settingsStore.update { cur ->
                        val sim = if (SeasonalCalendar.isAdventCountdownSeason(effectiveDate)) {
                            cur.debugSimulatedHoliday
                        } else {
                            SeasonalCalendar.SIM_ADVENT
                        }
                        cur.copy(
                            debugSimulatedHoliday = sim,
                            activePlanId = ReadingPlanCatalog.PLAN_ID_CHRISTMAS_ADVENT
                        )
                    }
                    currentTab = NavTab.PLANS
                },
                onOpenHomePreview = {
                    currentTab = NavTab.HOME
                },
                onSendTestDailyNotif = {
                    val sent = ReminderReceiver.sendTestNotification(this@MainActivity, "daily")
                    Toast.makeText(
                        this@MainActivity,
                        if (sent) "Sent test Daily Verse notification!" else "Grant notification permission first in Daily Reminders.",
                        Toast.LENGTH_SHORT
                    ).show()
                },
                onSendTestChallengeNotif = {
                    val sent = ReminderReceiver.sendTestNotification(this@MainActivity, "challenge")
                    Toast.makeText(
                        this@MainActivity,
                        if (sent) "Sent test Reading Challenge notification!" else "Grant notification permission first in Daily Reminders.",
                        Toast.LENGTH_SHORT
                    ).show()
                },
                onRefreshWidgets = {
                    WidgetUpdater.updateAllWidgets(this@MainActivity)
                    Toast.makeText(this@MainActivity, "Home screen widgets synced!", Toast.LENGTH_SHORT).show()
                },
                onDismiss = { showSecretTestingSheet = false }
            )
        }
    }
}
