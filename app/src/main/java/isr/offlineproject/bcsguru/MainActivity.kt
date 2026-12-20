package isr.offlineproject.bcsguru

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState

import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.Alignment
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*

import androidx.lifecycle.viewmodel.compose.viewModel

import isr.offlineproject.bcsguru.repository.QuestionRepository
import isr.offlineproject.bcsguru.repository.SyllabusRepository
import isr.offlineproject.bcsguru.ui.screens.*
import isr.offlineproject.bcsguru.ui.theme.AppFonts
import isr.offlineproject.bcsguru.ui.theme.BCSGuruTheme
import isr.offlineproject.bcsguru.ui.theme.LocalAppLanguage
import isr.offlineproject.bcsguru.ui.theme.t
import isr.offlineproject.bcsguru.viewmodel.*
import isr.offlineproject.bcsguru.service.AlarmHelper
import isr.offlineproject.bcsguru.utils.OfflineDictionary
import androidx.lifecycle.lifecycleScope
import android.content.Intent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File

class MainActivity : ComponentActivity() {
    private var pendingQuickTest = false
    // Observable so the LaunchedEffect re-fires when a notification tap arrives
    // via onNewIntent while the app is already running.
    private var pendingOpenTracker by mutableStateOf(false)
    // Set when the morning "আজকের প্ল্যান" smart-slot notification is tapped —
    // opens the Study Plan screen (today's topics at first glance) instead of
    // the tracker, since that slot is all about the daily plan.
    private var pendingOpenStudyPlan by mutableStateOf(false)
    // Topic path (syllabus path segments) carried by the "📖 পড়ুন" notification
    // action — deep-links straight into that topic's questions (Learning screen).
    private var pendingTopicPath by mutableStateOf<List<String>?>(null)
    // Date (yyyy-MM-dd) to open on the smart calendar when tapped from a
    // calendar-event notification.
    private var pendingOpenCalendarDate by mutableStateOf<String?>(null)
    // Screen requested by a home-screen widget quick action (e.g. the Smart
    // widget's "অনুশীলন শুরু" / "পরিসংখ্যান" buttons) — deep-links straight
    // to that screen instead of the home dashboard.
    private var pendingOpenWidgetScreen by mutableStateOf<MainScreen?>(null)
    private val pendingSharedCsv = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        val t0 = System.currentTimeMillis()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        android.util.Log.d("StartupTrace", "[${elapsedMs(t0)}ms] super.onCreate + enableEdgeToEdge done")

        // Preload offline English-Bengali dictionary on background thread (106K entries, ~4.5 MB)
        lifecycleScope.launch(Dispatchers.IO) {
            val dictT0 = System.currentTimeMillis()
            OfflineDictionary.ensureLoaded(this@MainActivity)
            android.util.Log.d("StartupTrace", "[${elapsedMs(t0)}ms] OfflineDictionary loaded (took ${elapsedMs(dictT0)}ms)")
        }

        val tRepo = System.currentTimeMillis()
        // Install lightweight crash logger before delegating to the system handler
        val prevCrashHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                java.io.File(filesDir, "last_crash.log").writeText(
                    "${java.util.Date()} [${thread.name}]\n${android.util.Log.getStackTraceString(throwable)}"
                )
            } catch (_: Throwable) {}
            prevCrashHandler?.uncaughtException(thread, throwable)
        }
        val questionRepository = QuestionRepository(this)
        val syllabusRepository = SyllabusRepository(this)
        val dailyDoseRepository = isr.offlineproject.bcsguru.repository.DailyDoseRepository(this)
        android.util.Log.d("StartupTrace", "[${elapsedMs(t0)}ms] Repositories created (took ${elapsedMs(tRepo)}ms)")

        val factory = QuestionViewModelFactory(this, null, questionRepository, syllabusRepository, dailyDoseRepository)

        // Stop any legacy periodic random-message notification worker that an
        // older build scheduled — notifications now come only from the smart
        // routine slots and calendar insights set up below.
        AlarmHelper.cancelLegacyNotifications(this)

        // Initialize Intelligent Routine Notifications (multi-slot smart scheduling)
        // Will adapt to user's study patterns over time
        var settings = questionRepository.getSettings()
        // One-time migration: existing users (whose saved slot set predates the
        // feature) should get the new morning "Today's Plan" slot (id 5) too.
        migrateNewNotificationSlots(questionRepository, settings)
        settings = questionRepository.getSettings()
        if (settings.smartNotificationsEnabled && settings.enabledNotificationSlots.isNotEmpty()) {
            AlarmHelper.setupSmartRoutine(
                context = this,
                enabledSlots = settings.enabledNotificationSlots,
                customHours = settings.customSlotHours
            )
        }

        // Initialize Calendar-Based Insight Notifications (daily study analysis)
        if (settings.calendarInsightEnabled) {
            AlarmHelper.setupCalendarInsight(this)
        }

        // Request Necessary Permissions
        val permissionsToRequest = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionsToRequest.add(android.Manifest.permission.POST_NOTIFICATIONS)
            permissionsToRequest.add(android.Manifest.permission.NEARBY_WIFI_DEVICES)
        } else {
            // Android 12 and below: location is required for Wi-Fi scanning / NsdManager
            permissionsToRequest.add(android.Manifest.permission.ACCESS_FINE_LOCATION)
            permissionsToRequest.add(android.Manifest.permission.ACCESS_COARSE_LOCATION)
        }

        val missingPermissions = permissionsToRequest.filter {
            checkSelfPermission(it) != android.content.pm.PackageManager.PERMISSION_GRANTED
        }
        if (missingPermissions.isNotEmpty()) {
            requestPermissions(missingPermissions.toTypedArray(), 101)
        }

        // Handle notification intent extras
        pendingQuickTest = intent.getBooleanExtra("start_quick_test", false)

        handleNotificationExtras(intent)
        handleWidgetExtras(intent)

        // Extract shared CSV content from intent
        processIncomingIntent(intent)

        val tSetContent = System.currentTimeMillis()
        setContent {
            val viewModel: QuestionViewModel = viewModel(factory = factory)
            val multiplayerViewModel: MultiplayerViewModel = viewModel()

            val sharedCsvContent by pendingSharedCsv

            // Navigate to CSV import screen or auto-import if content was shared from MCQ Postman
            LaunchedEffect(sharedCsvContent) {
                val content = sharedCsvContent
                if (!content.isNullOrBlank()) {
                    if (intent.hasExtra("extra_topic") || intent.hasExtra("extra_subject")) {
                        viewModel.importFromIncomingCsv(
                            contentResolver = contentResolver,
                            uri = null,
                            rawText = content,
                            subject = intent.getStringExtra("extra_subject"),
                            subcategory = intent.getStringExtra("extra_subcategory"),
                            topic = intent.getStringExtra("extra_topic")
                        )
                    } else {
                        viewModel.setSharedCsvContent(content)
                    }
                    pendingSharedCsv.value = null
                }
            }
            val uiState by viewModel.uiState.collectAsState()

            android.util.Log.d("StartupTrace", "[${elapsedMs(t0)}ms] setContent composed, ViewModel created (took ${elapsedMs(tSetContent)}ms)")

            // Auto-start quick test if flagged from notification action
            LaunchedEffect(pendingQuickTest) {
                if (pendingQuickTest) {
                    pendingQuickTest = false
                    viewModel.startExam("Quick Sprint", count = 10)
                }
            }

            // Open the smart calendar (preparation tracker) when the user taps a
            // calendar-insight, smart-slot, or calendar-event notification.
            LaunchedEffect(pendingOpenTracker) {
                if (pendingOpenTracker) {
                    pendingOpenTracker = false
                    viewModel.navigateTo(MainScreen.PREPARATION_TRACKER)
                }
            }

            // Morning "আজকের প্ল্যান" slot (or the পড়ুন fallback) → the Study Plan
            // screen, where today's topics sit at the very top.
            LaunchedEffect(pendingOpenStudyPlan) {
                if (pendingOpenStudyPlan) {
                    pendingOpenStudyPlan = false
                    viewModel.navigateTo(MainScreen.STUDY_PLAN)
                }
            }

            // "📖 পড়ুন" action → deep-link into today's first topic's questions.
            LaunchedEffect(pendingTopicPath) {
                val path = pendingTopicPath
                if (path != null) {
                    pendingTopicPath = null
                    viewModel.setLearningTopic(path)
                }
            }

            // Home-screen widget quick action → jump to the requested screen
            // (Practice Setup / Statistics Zone) instead of the dashboard.
            LaunchedEffect(pendingOpenWidgetScreen) {
                val screen = pendingOpenWidgetScreen
                if (screen != null) {
                    pendingOpenWidgetScreen = null
                    viewModel.navigateTo(screen)
                }
            }

            BCSGuruTheme(
                darkTheme = uiState.userSettings.isDarkMode,
                fontFamily = AppFonts.byKey(uiState.userSettings.fontFamily),
                accentColor = uiState.userSettings.accentColor ?: "auto",
                fontScale = AppFonts.fontSizeScaleByKey(uiState.userSettings.fontSize ?: "default"),
                amoledDark = uiState.userSettings.amoledDark
            ) {
                CompositionLocalProvider(
                    LocalAppLanguage provides (uiState.userSettings.language ?: "Bangla")
                ) {
                    MainContent(
                        viewModel,
                        multiplayerViewModel,
                        initialCalendarDate = pendingOpenCalendarDate,
                        onCalendarDateConsumed = { pendingOpenCalendarDate = null },
                        // Read synchronously so the splash never flashes for
                        // users who turned it off (settings file is tiny), and
                        // skip it on notification deep-link launches so the
                        // intended screen (tracker / plan / topic) isn't
                        // covered for the splash duration.
                        initialDynamicSplash = settings.showDynamicSplash &&
                            !intent.getBooleanExtra("from_notification", false) &&
                            !intent.getBooleanExtra("from_widget", false)
                    )
                }
            }
        }

        android.util.Log.d("StartupTrace", "[${elapsedMs(t0)}ms] onCreate complete (total: ${elapsedMs(t0)}ms)")
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationExtras(intent)
        handleWidgetExtras(intent)
        processIncomingIntent(intent)
    }

    /**
     * One-time migration that adds the new morning plan slot (id 5) to an
     * existing user's enabled slot set. Runs exactly once per install — the
     * flag is persisted so it never re-adds a slot the user later disables.
     */
    private fun migrateNewNotificationSlots(repository: QuestionRepository, settings: isr.offlineproject.bcsguru.model.UserSettings) {
        try {
            val prefs = getSharedPreferences("bcs_guru_prefs", MODE_PRIVATE)
            if (prefs.getBoolean("slot5_migrated", false)) return
            prefs.edit().putBoolean("slot5_migrated", true).apply()
            if (settings.smartNotificationsEnabled) {
                val updated = settings.copy(enabledNotificationSlots = settings.enabledNotificationSlots + 5)
                repository.saveSettings(updated)
            }
        } catch (_: Exception) { }
    }

    /**
     * Handle notification tap extras. Calendar-related notifications (the daily
     * insight worker or smart routine slots) deep-link straight to the smart
     * calendar so the user immediately sees their study heatmap — except the
     * morning "আজকের প্ল্যান" slot (5), which opens the Study Plan screen since
     * that slot is all about today's plan. The "📖 পড়ুন" action deep-links
     * straight into today's first topic's questions (or falls back to the plan).
     */
    private fun handleNotificationExtras(intent: Intent?) {
        if (intent == null) return
        val fromNotification = intent.getBooleanExtra("from_notification", false)
        if (fromNotification) {
            val type = intent.getStringExtra("notification_type")
            android.util.Log.d("NOTIFICATION_DEBUG", "Opened app from notification of type: $type")
            val slotId = intent.getIntExtra("notification_slot_id", -1)
            val calendarDate = intent.getStringExtra("open_calendar_date")
            if (calendarDate != null) {
                pendingOpenCalendarDate = calendarDate
            }

            // "📖 পড়ুন" action: jump into today's first planned topic's questions.
            if (intent.getBooleanExtra("open_today_topic", false)) {
                val path = intent.getStringArrayExtra("open_topic_path")
                if (!path.isNullOrEmpty()) {
                    pendingTopicPath = path.toList()
                } else {
                    // No plan/topic yet — the plan screen shows today's card + CTA.
                    pendingOpenStudyPlan = true
                }
            } else if (type == "MORNING_PLAN" || slotId == 5) {
                // Morning "আজকের প্ল্যান" slot → the Study Plan screen.
                pendingOpenStudyPlan = true
            } else if (type == "CALENDAR_INSIGHT" || slotId >= 0 || calendarDate != null) {
                // Every other smart slot / calendar insight → the tracker heatmap.
                pendingOpenTracker = true
            }
        }
    }

    /**
     * Handle home-screen widget deep-links: the Smart widget's quick actions
     * carry a "widget_open_screen" extra naming the MainScreen to jump to
     * (Practice Setup / Statistics Zone). Works on cold start (onCreate) and
     * when the app is already running (onNewIntent).
     */
    private fun handleWidgetExtras(intent: Intent?) {
        if (intent == null) return
        val screenName = intent.getStringExtra("widget_open_screen") ?: return
        try {
            pendingOpenWidgetScreen = MainScreen.valueOf(screenName)
        } catch (_: Exception) {
            android.util.Log.w("WIDGET_DEBUG", "Unknown widget target screen: $screenName")
        }
    }

    private fun processIncomingIntent(intent: Intent?) {
        val extracted = extractCsvContentFromIntent(intent)
        if (!extracted.isNullOrBlank()) {
            pendingSharedCsv.value = extracted
        }
    }

    private fun extractCsvContentFromIntent(intent: Intent?): String? {
        if (intent == null) return null
        val action = intent.action ?: return null

        if (action != Intent.ACTION_SEND && action != Intent.ACTION_VIEW && action != Intent.ACTION_SEND_MULTIPLE) {
            return null
        }

        // 1. Try EXTRA_TEXT (text sharing from note apps, chat apps, etc.)
        val fromText = intent.getStringExtra(Intent.EXTRA_TEXT)
            ?: intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()
        if (!fromText.isNullOrBlank()) {
            return fromText
        }

        // 2. Try Uri from EXTRA_STREAM or intent.data (file managers, Drive, Sheets, downloads)
        @Suppress("DEPRECATION")
        val streamUri: android.net.Uri? = intent.getParcelableExtra(Intent.EXTRA_STREAM) ?: intent.data

        val uriToRead = streamUri ?: intent.data
        if (uriToRead != null) {
            try {
                contentResolver.openInputStream(uriToRead)?.use { inputStream ->
                    val text = inputStream.bufferedReader(Charsets.UTF_8).readText().trim()
                    // Strip UTF-8 BOM if present
                    return if (text.startsWith("\uFEFF")) text.substring(1) else text
                }
            } catch (e: Exception) {
                android.util.Log.e("CSV_SHARE", "Failed to read shared file from $uriToRead", e)
            }
        }
        return null
    }

    companion object {
        /** Elapsed ms from the given base timestamp. */
        fun elapsedMs(base: Long): Long = System.currentTimeMillis() - base
    }
}

@Composable
fun MainContent(
    viewModel: QuestionViewModel,
    multiplayerViewModel: MultiplayerViewModel,
    initialCalendarDate: String? = null,
    onCalendarDateConsumed: () -> Unit = {},
    initialDynamicSplash: Boolean = true
) {
    val uiState by viewModel.uiState.collectAsState()
    val importedMcqResult by viewModel.importedMcqResult.collectAsState()

    if (importedMcqResult != null) {
        val res = importedMcqResult!!
        AlertDialog(
            onDismissRequest = { viewModel.clearImportedMcqResult() },
            title = { Text("নতুন প্রশ্ন পাওয়া গেছে!") },
            text = {
                Text("MCQ Postman থেকে '${res.topic}' বিষয়ে ${res.count} টি প্রশ্ন সফলভাবে যোগ করা হয়েছে। আপনি কি এখনই অনুশীলন বা পরীক্ষা শুরু করতে চান?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        val t = res.topic
                        val s = res.subject
                        viewModel.clearImportedMcqResult()
                        viewModel.startExam(mode = "Practice", subject = s, topic = t)
                    }
                ) {
                    Text("অনুশীলন করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.clearImportedMcqResult() }) {
                    Text("পরে করব")
                }
            }
        )
    }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var backCallback by remember { mutableLongStateOf(0L) }
    var dopaminBackCallback by remember { mutableLongStateOf(0L) }
    // Persistent scroll states for HomeScreen and SimpleHomeScreen so backing to
    // Home retains the exact scroll position without resetting or jumping.
    val homeListState = androidx.compose.foundation.lazy.rememberLazyListState(
        initialFirstVisibleItemIndex = uiState.homeScrollPosition,
        initialFirstVisibleItemScrollOffset = uiState.homeScrollOffset
    )
    val simpleHomeListState = androidx.compose.foundation.lazy.rememberLazyListState(
        initialFirstVisibleItemIndex = uiState.homeScrollPosition,
        initialFirstVisibleItemScrollOffset = uiState.homeScrollOffset
    )
    val dopaminListState = androidx.compose.foundation.lazy.rememberLazyListState()
    val syllabusListState = androidx.compose.foundation.lazy.rememberLazyListState()
    // Global floating search bar state
    var showGlobalSearchBar by remember { mutableStateOf(false) }
    var globalSearchQuery by remember { mutableStateOf<String?>(null) }
    // Dynamic splash: shown once per cold start (rememberSaveable survives
    // rotation but resets on a fresh process launch). The initial value comes
    // from the persisted setting read synchronously in onCreate, so users who
    // turned the splash off never see even a flash of it.
    var showDynamicSplash by rememberSaveable { mutableStateOf(initialDynamicSplash) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val activity = (context as? android.app.Activity)
    
    // Sync XP from Multiplayer to User Profile
    LaunchedEffect(Unit) {
        multiplayerViewModel.onGameFinished = { gainedXp ->
            viewModel.addMultiplayerXp(gainedXp)
        }
    }

    val detailScreens = remember {
        setOf(
            MainScreen.AUTHOR_DETAIL,
            MainScreen.LITERARY_WORK_DETAIL,
            MainScreen.HISTORY_TIMELINE,
            MainScreen.HISTORY_DETAIL,
            MainScreen.WAR_CRISIS_TREATY_DETAIL,
            MainScreen.ORGANIZATION_DETAIL,
            MainScreen.EQUIPMENT_DETAIL,
            MainScreen.CONFUSED_TERM_DETAIL,
            MainScreen.ACRONYM_DETAIL,
            MainScreen.MATH_SHORTCUT_DETAIL,
            MainScreen.DID_YOU_KNOW_DETAIL,
            MainScreen.BANGLA_GRAMMAR_DETAIL,
            MainScreen.ENGLISH_GRAMMAR_DETAIL,
            MainScreen.WORD_DETAIL
        )
    }

    androidx.activity.compose.BackHandler(enabled = true) {
        if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        } else if (uiState.currentScreen in detailScreens && uiState.detailBackTarget != null) {
            viewModel.navigateBackFromDetail(uiState.detailBackTarget)
        } else if (uiState.currentScreen == MainScreen.DOPAMIN) {
            val currentTime = System.currentTimeMillis()
            if (currentTime - dopaminBackCallback < 2000) {
                viewModel.navigateTo(MainScreen.HOME)
            } else {
                dopaminBackCallback = currentTime
                android.widget.Toast.makeText(context, "ডোপামিন ফিড থেকে বের হতে আবার ব্যাক বাটন চাপুন", android.widget.Toast.LENGTH_SHORT).show()
            }
        } else if (uiState.currentScreen != MainScreen.HOME) {
            viewModel.navigateTo(MainScreen.HOME)
        } else {
            val currentTime = System.currentTimeMillis()
            if (currentTime - backCallback < 2000) {
                activity?.finish()
            } else {
                backCallback = currentTime
                android.widget.Toast.makeText(context, "অ্যাপ বন্ধ করতে আবার ব্যাক বাটন চাপুন", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Disable drawer swipe gesture on full-screen content screens to prevent
    // accidental sidebar opening during fast scrolling
    val gesturesEnabled = uiState.currentScreen !in listOf(
        MainScreen.PRO_BOOK_VIEWER,
        MainScreen.WIKI_READER,
        MainScreen.PDF_VIEWER,
        MainScreen.EXAM,
        MainScreen.REAL_EXAM,
        MainScreen.CSV_IMPORT,
        MainScreen.VIDEO
    )

    // Outer box lets the global milestone celebration overlay render on top of
    // any screen (confetti + XP breakdown when a plan-day streak milestone hits).
    Box(modifier = Modifier.fillMaxSize()) {
    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = gesturesEnabled,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .background(
                            // Follow the user-selected theme accent color
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.tertiary
                                )
                            )
                        )
                        .padding(16.dp),
                    contentAlignment = Alignment.BottomStart
                ) {
                    Column {
                        Text(
                            "BCS Guru",
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            t("আপনার সাফল্যের সাথী"),
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                            fontSize = 14.sp
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                NavigationDrawerItem(
                    icon = { Icon(Icons.Default.Home, contentDescription = null) },
                    label = { Text(t("হোম")) },
                    selected = uiState.currentScreen == MainScreen.HOME,
                    onClick = {
                        viewModel.navigateTo(MainScreen.HOME)
                        scope.launch { drawerState.close() }
                    }
                )
                NavigationDrawerItem(
                    icon = { Icon(Icons.Default.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    label = { Text(t("ডোপামিন ফিড (সোশ্যাল লার্নিং)")) },
                    selected = uiState.currentScreen == MainScreen.DOPAMIN,
                    onClick = {
                        viewModel.navigateTo(MainScreen.DOPAMIN)
                        scope.launch { drawerState.close() }
                    }
                )
                NavigationDrawerItem(
                    icon = { Icon(Icons.Default.AutoStories, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    label = { Text(t("নোটস ও জ্ঞানভাণ্ডার")) },
                    selected = uiState.currentScreen == MainScreen.NOTES,
                    onClick = {
                        viewModel.navigateTo(MainScreen.NOTES)
                        scope.launch { drawerState.close() }
                    }
                )
                NavigationDrawerItem(
                    icon = { Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    label = { Text(t("পরীক্ষা ও অনুশীলন")) },
                    selected = uiState.currentScreen == MainScreen.EXAM_SELECTION,
                    onClick = {
                        viewModel.navigateTo(MainScreen.EXAM_SELECTION)
                        scope.launch { drawerState.close() }
                    }
                )
                NavigationDrawerItem(
                    icon = { Icon(Icons.Default.Bookmark, contentDescription = null) },
                    label = { Text(t("সংরক্ষিত তথ্য")) },
                    selected = uiState.currentScreen == MainScreen.SAVED_ITEMS,
                    onClick = {
                        viewModel.navigateTo(MainScreen.SAVED_ITEMS)
                        scope.launch { drawerState.close() }
                    }
                )
                NavigationDrawerItem(
                    icon = { Icon(Icons.Default.History, contentDescription = null) },
                    label = { Text(t("পরীক্ষার ইতিহাস")) },
                    selected = uiState.currentScreen == MainScreen.HISTORY,
                    onClick = {
                        viewModel.navigateTo(MainScreen.HISTORY)
                        scope.launch { drawerState.close() }
                    }
                )
                NavigationDrawerItem(
                    icon = { Icon(Icons.AutoMirrored.Filled.LibraryBooks, contentDescription = null) },
                    label = { Text(t("প্রশ্ন ব্যাংক")) },
                    selected = uiState.currentScreen == MainScreen.QUESTION_BANK && uiState.questionBankTab == 0,
                    onClick = {
                        viewModel.navigateToQuestionBank(0)
                        scope.launch { drawerState.close() }
                    }
                )
                NavigationDrawerItem(
                    icon = { Icon(Icons.Default.Edit, contentDescription = null) },
                    label = { Text("Daily Dose Updater") },
                    selected = uiState.currentScreen == MainScreen.QUESTION_BANK && uiState.questionBankTab == 2,
                    onClick = {
                        viewModel.navigateToQuestionBank(2)
                        scope.launch { drawerState.close() }
                    }
                )

                NavigationDrawerItem(
                    icon = { Icon(Icons.Default.CloudUpload, contentDescription = null) },
                    label = { Text(t("প্রশ্ন আপলোড")) },
                    selected = uiState.currentScreen == MainScreen.UPLOAD,
                    onClick = {
                        viewModel.navigateTo(MainScreen.UPLOAD)
                        scope.launch { drawerState.close() }
                    }
                )
                NavigationDrawerItem(
                    icon = { Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null) },
                    label = { Text(t("স্টাডি প্ল্যান")) },
                    selected = uiState.currentScreen == MainScreen.ADVANCED_STUDY_PLAN || uiState.currentScreen == MainScreen.STUDY_PLAN,
                    onClick = {
                        viewModel.navigateTo(MainScreen.ADVANCED_STUDY_PLAN)
                        scope.launch { drawerState.close() }
                    }
                )
                NavigationDrawerItem(
                    icon = { Icon(Icons.Default.BarChart, contentDescription = null) },
                    label = { Text(t("প্রিপারেশন ট্র্যাকার")) },
                    selected = uiState.currentScreen == MainScreen.PREPARATION_TRACKER,
                    onClick = {
                        viewModel.navigateTo(MainScreen.PREPARATION_TRACKER)
                        scope.launch { drawerState.close() }
                    }
                )
                NavigationDrawerItem(
                    icon = { Icon(Icons.Default.Map, contentDescription = null) },
                    label = { Text(t("ইন্টারঅ্যাক্টিভ ম্যাপ")) },
                    selected = uiState.currentScreen == MainScreen.INTERACTIVE_MAP,
                    onClick = {
                        viewModel.navigateTo(MainScreen.INTERACTIVE_MAP)
                        scope.launch { drawerState.close() }
                    }
                )
                NavigationDrawerItem(
                    icon = { Icon(Icons.AutoMirrored.Filled.CompareArrows, contentDescription = null) },
                    label = { Text(t("পার্থক্য জেনে নিন")) },
                    selected = uiState.currentScreen == MainScreen.CONFUSED_TERM_LIST || uiState.currentScreen == MainScreen.CONFUSED_TERM_DETAIL,
                    onClick = {
                        viewModel.navigateToConfusedTerms()
                        scope.launch { drawerState.close() }
                    }
                )
                NavigationDrawerItem(
                    icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                    label = { Text(t("সেটিংস")) },
                    selected = uiState.currentScreen == MainScreen.SETTINGS,
                    onClick = {
                        viewModel.navigateTo(MainScreen.SETTINGS)
                        scope.launch { drawerState.close() }
                    }
                )

                // Divider
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)

                NavigationDrawerItem(
                    icon = { Icon(Icons.Default.Security, contentDescription = null) },
                    label = { Text(t("অ্যাডমিন"), fontWeight = FontWeight.Bold) },
                    selected = uiState.currentScreen == MainScreen.ADMIN_PANEL,
                    colors = NavigationDrawerItemDefaults.colors(
                        selectedIconColor = Color(0xFFFBBF24),
                        selectedTextColor = Color(0xFFFBBF24),
                        unselectedIconColor = Color(0xFFFBBF24),
                        unselectedTextColor = Color(0xFFFBBF24)
                    ),
                    onClick = {
                        viewModel.navigateTo(MainScreen.ADMIN_PANEL)
                        scope.launch { drawerState.close() }
                    }
                )

                Spacer(Modifier.height(28.dp))
            }
        }
    ) {
        Scaffold(
            bottomBar = {
                if (shouldShowBottomBar(uiState)) {
                    NavigationBar(
                        modifier = Modifier.detectSwipeUpGesture(thresholdPx = 35f) {
                            showGlobalSearchBar = true
                        },
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        NavigationBarItem(
                            icon = { Icon(Icons.Default.Home, contentDescription = null) },
                            label = { Text(t("হোম")) },
                            selected = uiState.currentScreen == MainScreen.HOME,
                            onClick = {
                                if (uiState.currentScreen == MainScreen.HOME) {
                                    scope.launch {
                                        if (uiState.userSettings.useSimpleHome) {
                                            simpleHomeListState.animateScrollToItem(0)
                                        } else {
                                            homeListState.animateScrollToItem(0)
                                        }
                                    }
                                } else {
                                    viewModel.navigateTo(MainScreen.HOME)
                                }
                            }
                        )
                        NavigationBarItem(
                            icon = { Icon(Icons.Default.Book, contentDescription = null) },
                            label = { Text(if (uiState.userSettings.language == "English") "Study" else "পড়ুন") },
                            selected = uiState.currentScreen == MainScreen.STUDY,
                            onClick = { viewModel.navigateTo(MainScreen.STUDY) }
                        )
                        NavigationBarItem(
                            icon = { Icon(Icons.AutoMirrored.Filled.LibraryBooks, contentDescription = null) },
                            label = { Text(t("ব্যাংক")) },
                            selected = uiState.currentScreen == MainScreen.QUESTION_BANK,
                            onClick = { viewModel.navigateTo(MainScreen.QUESTION_BANK) }
                        )
                        NavigationBarItem(
                            icon = { Icon(Icons.Default.BarChart, contentDescription = null) },
                            label = { Text(t("ট্র্যাকার")) },
                            selected = uiState.currentScreen == MainScreen.PREPARATION_TRACKER,
                            onClick = { viewModel.navigateTo(MainScreen.PREPARATION_TRACKER) }
                        )
                        NavigationBarItem(
                            icon = { Icon(Icons.Default.VideoLibrary, contentDescription = null) },
                            label = { Text(t("ভিডিও")) },
                            selected = uiState.currentScreen == MainScreen.VIDEO,
                            onClick = { viewModel.navigateTo(MainScreen.VIDEO) }
                        )
                    }
                } else if (!uiState.isVideoPlayerActive) {
                    NeutralBottomSwipeBar(
                        onSwipeUp = { showGlobalSearchBar = true }
                    )
                }
            },
            modifier = Modifier.fillMaxSize()
        ) { paddingValues ->
            // Use Box without internal padding from Scaffold to avoid double gaps.
            // Screens like HomeScreen already use systemBarsPadding() and their own Scaffold.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = paddingValues.calculateBottomPadding())
            ) {
                AnimatedContent(
                    targetState = uiState.currentScreen,
                    transitionSpec = {
                        val isBack = uiState.isNavigatingBack
                        val target = targetState
                        val initial = initialState

                        if (target == MainScreen.LOADING || initial == MainScreen.LOADING) {
                            // Use crossfade for any transition involving LOADING to avoid layout jumps
                            (fadeIn(animationSpec = tween(250)) + scaleIn(initialScale = 0.98f, animationSpec = tween(250)))
                                .togetherWith(fadeOut(animationSpec = tween(200)))
                        } else if (isBack) {
                            (slideInHorizontally(initialOffsetX = { -it }, animationSpec = tween(300)) + fadeIn())
                                .togetherWith(slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(300)) + fadeOut())
                        } else {
                            (slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(300)) + fadeIn())
                                .togetherWith(slideOutHorizontally(targetOffsetX = { -it }, animationSpec = tween(300)) + fadeOut())
                        }
                    },
                    label = "ScreenTransition"
                ) { targetScreen ->
                    @Suppress("REDUNDANT_ELSE_IN_WHEN")
                    when (targetScreen) {
                        MainScreen.HOME -> {
                            if (uiState.userSettings.useSimpleHome) {
                                SimpleHomeScreen(
                                    viewModel = viewModel,
                                    onOpenDrawer = { scope.launch { drawerState.open() } },
                                    listState = simpleHomeListState
                                )
                            } else {
                                HomeScreen(
                                    viewModel = viewModel,
                                    onOpenDrawer = { scope.launch { drawerState.open() } },
                                    listState = homeListState
                                )
                            }
                        }
                        MainScreen.SYLLABUS, MainScreen.STUDY -> SyllabusScreen(viewModel, listState = syllabusListState)
                        MainScreen.NOTES -> NotesScreen(viewModel)
                        MainScreen.EXAM_SELECTION -> ExamSelectionScreen(viewModel)
                        MainScreen.PRACTICE -> PracticeSetupScreen(viewModel)
                        MainScreen.QUESTION_BANK -> QuestionBankScreen(viewModel)
                        MainScreen.PROFILE -> ProfileScreen(viewModel)
                        MainScreen.HISTORY -> HistoryScreen(viewModel)
                        MainScreen.SEARCH -> SearchScreen(viewModel)
                        MainScreen.SEARCH_HISTORY -> SearchHistoryScreen(viewModel)
                        MainScreen.PROBLEMATIC -> ProblematicQuestionsScreen(viewModel)
                        MainScreen.DICTIONARY -> DictionarySearchScreen(viewModel)
                        MainScreen.LEARNING -> LearningScreen(viewModel)
                        MainScreen.EXAM -> ExamScreen(viewModel)
                        MainScreen.RESULT -> ResultScreen(viewModel)
                        MainScreen.SAVED_ITEMS -> SavedItemsScreen(viewModel)
                        MainScreen.PRACTICE_SETUP -> PracticeSetupScreen(viewModel)
                        MainScreen.JOB_EXAMS -> JobExamsScreen(viewModel)
                        MainScreen.JOB_QUESTIONS -> JobQuestionsScreen(viewModel)
                        MainScreen.CURRENT_AFFAIRS -> CurrentAffairsScreen(viewModel)
                        MainScreen.JOB_CIRCULARS -> JobCircularsScreen(viewModel)
                        MainScreen.SETTINGS -> SettingsScreen(viewModel)
                        MainScreen.STUDY_PLAN, MainScreen.ADVANCED_STUDY_PLAN -> StudyPlanScreen(viewModel)
                        MainScreen.PREPARATION_TRACKER -> PreparationTrackerScreen(
                            viewModel,
                            initialDateKey = initialCalendarDate,
                            onInitialDateConsumed = onCalendarDateConsumed
                        )
                        MainScreen.HISTORY_DETAIL -> HistoryDetailScreen(viewModel)
                        MainScreen.REAL_EXAM -> RealExamScreen(viewModel)
                        MainScreen.LOADING -> LoadingScreen(message = t("লোডিং..."))
                        MainScreen.PDF_GENERATOR -> PdfGeneratorScreen(viewModel)
                        MainScreen.OMR_GENERATOR -> OmrPdfGeneratorScreen(viewModel)
                        MainScreen.OMR_SCANNER -> OmrScannerScreen(viewModel)
                        MainScreen.STATISTICS_ZONE -> StatisticsZoneScreen(viewModel)
                        MainScreen.DATABASE_MGMT -> DatabaseMgmtScreen(viewModel)
                        MainScreen.LEADERBOARD -> LeaderboardScreen(viewModel)
                        MainScreen.INTERACTIVE_MAP -> InteractiveMapScreen(viewModel)
                        MainScreen.XP_TASKS -> XpTasksScreen(viewModel)
                        MainScreen.WEAK_AREA_ANALYSIS -> WeakAreaAnalysisScreen(viewModel)
                        MainScreen.WEAK_AREA_SELECTION -> WeakAreaSelectionScreen(viewModel)
                        MainScreen.QUESTION_DETAIL -> QuestionDetailScreen(viewModel)
                        MainScreen.UPLOAD -> QuestionUploadScreen(viewModel)
                        MainScreen.PDF_VIEWER -> {
                            val path = uiState.selectedPdfPath
                            if (path != null) {
                                PdfViewerScreen(filePath = path, startPage = uiState.selectedPdfPage, onBack = { 
                                    if (uiState.selectedLibrarySubject != null) {
                                        viewModel.navigateTo(MainScreen.PDF_BOOK_LIST)
                                    } else {
                                        viewModel.navigateTo(MainScreen.LEARNING)
                                    }
                                })
                            }
                        }
                        MainScreen.PDF_LIBRARY -> PdfLibraryScreen(viewModel)
                         MainScreen.PDF_BOOK_LIST -> PdfBookListScreen(viewModel)
                        MainScreen.WIKI_READER -> WikiReadingScreen(viewModel)
                        MainScreen.SAVED_WIKI -> SavedWikiScreen(viewModel)
                        MainScreen.PRO_BOOK_VIEWER -> {
                            val htmlContent = uiState.proBookHtmlContent
                            val title = uiState.proBookTitle
                            val bookId = uiState.proBookId
                            if (htmlContent != null) {
                                ProBookViewerScreen(
                                    htmlContent = htmlContent,
                                    title = title ?: "প্রো বুক",
                                    bookId = bookId,
                                    fontFamilyKey = uiState.userSettings.fontFamily,
                                    fontScale = AppFonts.fontSizeScaleByKey(uiState.userSettings.fontSize ?: "default"),
                                    onBack = {
                                        if (uiState.selectedLibrarySubject != null) {
                                            viewModel.navigateTo(MainScreen.PDF_BOOK_LIST)
                                        } else {
                                            viewModel.navigateTo(MainScreen.PDF_LIBRARY)
                                        }
                                    }
                                )
                            }
                        }
                        MainScreen.HISTORY_DISCOVERY -> HistoryDiscoveryScreen(viewModel)
                        MainScreen.HISTORY_TIMELINE -> HistoryTimelineScreen(viewModel)
                        MainScreen.DID_YOU_KNOW_LIST -> DidYouKnowListScreen(viewModel)
                        MainScreen.DID_YOU_KNOW_DETAIL -> DidYouKnowDetailScreen(viewModel)
                        MainScreen.AUTHOR_LIST -> AuthorListScreen(viewModel)
                        MainScreen.AUTHOR_DETAIL -> {
                            val author = uiState.selectedAuthor
                            if (author != null) {
                                AuthorDetailScreen(viewModel, author)
                            } else {
                                AuthorListScreen(viewModel)
                            }
                        }
                        MainScreen.MATH_SHORTCUT_LIST -> MathShortcutListScreen(viewModel)
                        MainScreen.MATH_SHORTCUT_DETAIL -> {
                            val shortcut = uiState.selectedMathShortcut
                            if (shortcut != null) {
                                MathShortcutDetailScreen(viewModel, shortcut)
                            } else {
                                MathShortcutListScreen(viewModel)
                            }
                        }
                        MainScreen.MATH_PRACTICE -> MathPracticeScreen(viewModel)
                        MainScreen.WORD_LIST -> WordListScreen(viewModel)
                        MainScreen.WORD_DETAIL -> {
                            val word = uiState.selectedWord
                            if (word != null) {
                                WordDetailScreen(viewModel, word)
                            } else {
                                viewModel.navigateTo(MainScreen.WORD_LIST)
                            }
                        }
                        MainScreen.BANGLA_GRAMMAR_LIST -> BanglaGrammarListScreen(viewModel)
                        MainScreen.BANGLA_GRAMMAR_DETAIL -> BanglaGrammarDetailScreen(viewModel)
                        MainScreen.ENGLISH_GRAMMAR_LIST -> EnglishGrammarListScreen(viewModel)
                        MainScreen.ENGLISH_GRAMMAR_DETAIL -> EnglishGrammarDetailScreen(viewModel)
                        MainScreen.CURRENT_AFFAIRS_DETAIL -> {
                            val affair = uiState.selectedCurrentAffair
                            if (affair != null) {
                                CurrentAffairsDetailScreen(viewModel, affair)
                            } else {
                                CurrentAffairsScreen(viewModel)
                            }
                        }
                        MainScreen.LITERARY_WORK_LIST -> LiteraryWorkListScreen(viewModel)
                        MainScreen.LITERARY_WORK_DETAIL -> LiteraryWorkDetailScreen(viewModel)
                        MainScreen.MULTIPLAYER_SETUP -> MultiplayerSetupScreen(
                            multiplayerViewModel = multiplayerViewModel,
                            questionViewModel = viewModel,
                            onBack = { viewModel.navigateTo(MainScreen.HOME) },
                            onStartBattle = { viewModel.navigateTo(MainScreen.MULTIPLAYER_BATTLE) }
                        )
                        MainScreen.MULTIPLAYER_BATTLE -> MultiplayerBattleScreen(
                            viewModel = multiplayerViewModel,
                            onExit = { 
                                multiplayerViewModel.resetToIdle()
                                viewModel.navigateTo(MainScreen.HOME) 
                            },
                            shuffleOptions = uiState.userSettings.shuffleOptions
                        )
                        MainScreen.WAR_CRISIS_TREATY_LIST -> WarCrisisTreatyListScreen(viewModel)
                        MainScreen.WAR_CRISIS_TREATY_DETAIL -> WarCrisisTreatyDetailScreen(viewModel)
                        MainScreen.ORGANIZATION_LIST -> OrganizationListScreen(viewModel)
                        MainScreen.ORGANIZATION_DETAIL -> OrganizationDetailScreen(viewModel)
                        MainScreen.EQUIPMENT_LIST -> EquipmentListScreen(viewModel)
                        MainScreen.EQUIPMENT_DETAIL -> EquipmentDetailScreen(viewModel)
                        MainScreen.CONFUSED_TERM_LIST -> ConfusedTermsScreen(viewModel)
                        MainScreen.CONFUSED_TERM_DETAIL -> ConfusedTermDetailScreen(viewModel)
                        MainScreen.ACRONYM_LIST -> AcronymsScreen(viewModel)
                        MainScreen.ACRONYM_DETAIL -> AcronymDetailScreen(viewModel)
                        MainScreen.ADMIN_PANEL -> AdminPanelScreen(viewModel)
                        MainScreen.CSV_IMPORT -> {
                            val csvContent = uiState.sharedCsvContent ?: ""
                            if (csvContent.isNotBlank()) {
                                CsvImportScreen(
                                    viewModel = viewModel,
                                    sharedCsvContent = csvContent
                                )
                            } else {
                                if (uiState.userSettings.useSimpleHome) {
                                    SimpleHomeScreen(viewModel, onOpenDrawer = { scope.launch { drawerState.open() } }, listState = simpleHomeListState)
                                } else {
                                    HomeScreen(viewModel, onOpenDrawer = { scope.launch { drawerState.open() } }, listState = homeListState)
                                }
                            }
                        }
                        MainScreen.VIDEO -> VideoScreen(viewModel)
                        MainScreen.DOPAMIN -> DopaminScreen(
                            viewModel = viewModel,
                            onBack = { viewModel.navigateTo(MainScreen.HOME) },
                            listState = dopaminListState
                        )
                        else -> {
                            if (uiState.userSettings.useSimpleHome) {
                                SimpleHomeScreen(viewModel, onOpenDrawer = { scope.launch { drawerState.open() } }, listState = simpleHomeListState)
                            } else {
                                HomeScreen(viewModel, onOpenDrawer = { scope.launch { drawerState.open() } }, listState = homeListState)
                            }
                        }
                    }
                }
            }
        }

    }
        // ── Global Floating Search ──
        // Swipe-up gesture zone at the very bottom edge of the screen
        SwipeUpGestureZone(
            onSwipeUp = { showGlobalSearchBar = true },
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        // Floating search bar (slides up from bottom when triggered)
        GlobalSearchBar(
            visible = showGlobalSearchBar,
            searchEngine = uiState.userSettings.effectiveGlobalEngine(),
            searchEngineScope = uiState.userSettings.searchEngineScope,
            onDismiss = { showGlobalSearchBar = false },
            onSearch = { query ->
                globalSearchQuery = query
                showGlobalSearchBar = false
            },
            onUpdateEngine = { newEngine, newScope ->
                val current = uiState.userSettings
                val updated = when (newScope) {
                    "both" -> current.copy(
                        searchEngineScope = "both",
                        searchEngine = newEngine,
                        globalSearchEngine = newEngine,
                        learningSearchEngine = newEngine
                    )
                    "global" -> current.copy(
                        searchEngineScope = "global",
                        globalSearchEngine = newEngine
                    )
                    else -> current.copy(
                        searchEngine = newEngine,
                        globalSearchEngine = newEngine
                    )
                }
                viewModel.updateSettings(updated)
            }
        )

        // Google search web sheet (opens when a search is submitted)
        globalSearchQuery?.let { query ->
            GoogleSearchWebSheet(
                query = query,
                searchEngine = uiState.userSettings.effectiveGlobalEngine(),
                onDismiss = { globalSearchQuery = null }
            )
        }

        MilestoneCelebrationOverlay(viewModel)

        // Dynamic splash overlay — last child so it draws on top of EVERYTHING
        // (drawer, screens, milestone overlay). Shown once per cold start; hides
        // itself if the user turns the feature off while it is showing (settings
        // load asynchronously at startup).
        if (showDynamicSplash && uiState.userSettings.showDynamicSplash) {
            DynamicSplashScreen(
                isEnglish = uiState.userSettings.language == "English",
                onDismiss = { showDynamicSplash = false }
            )
        }
        LaunchedEffect(uiState.userSettings.showDynamicSplash) {
            if (!uiState.userSettings.showDynamicSplash) showDynamicSplash = false
        }
    }
}



fun shouldShowBottomBar(uiState: isr.offlineproject.bcsguru.viewmodel.UIState): Boolean {
    if ((uiState.currentScreen == MainScreen.SYLLABUS || uiState.currentScreen == MainScreen.STUDY) && 
        uiState.syllabusTab == 1 && uiState.selectedSyllabusBcsSet != null) {
        return false
    }
    return when (uiState.currentScreen) {
        MainScreen.HOME, MainScreen.SYLLABUS, MainScreen.STUDY, MainScreen.SEARCH, MainScreen.PROFILE, MainScreen.QUESTION_BANK,
        MainScreen.CURRENT_AFFAIRS, MainScreen.JOB_CIRCULARS, MainScreen.PREPARATION_TRACKER, MainScreen.ADVANCED_STUDY_PLAN,
        MainScreen.PDF_LIBRARY, MainScreen.HISTORY_DISCOVERY, MainScreen.AUTHOR_LIST, MainScreen.MATH_SHORTCUT_LIST, MainScreen.MATH_PRACTICE, MainScreen.WORD_LIST,
        MainScreen.BANGLA_GRAMMAR_LIST, MainScreen.ENGLISH_GRAMMAR_LIST, MainScreen.LITERARY_WORK_LIST, MainScreen.WAR_CRISIS_TREATY_LIST, MainScreen.ORGANIZATION_LIST, MainScreen.EQUIPMENT_LIST,
        MainScreen.CONFUSED_TERM_LIST, MainScreen.ACRONYM_LIST, MainScreen.DOPAMIN,
        MainScreen.VIDEO -> !uiState.isVideoPlayerActive
        else -> false
    }
}