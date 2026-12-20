package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import isr.offlineproject.bcsguru.service.SmartRoutineScheduler
import isr.offlineproject.bcsguru.service.TtsManager
import isr.offlineproject.bcsguru.ui.theme.AppFonts
import isr.offlineproject.bcsguru.ui.theme.buildCustomColorScheme
import isr.offlineproject.bcsguru.ui.theme.parseAccentColor
import isr.offlineproject.bcsguru.ui.theme.themeColorLabel
import isr.offlineproject.bcsguru.ui.theme.themeColorOptions
import isr.offlineproject.bcsguru.ui.theme.t
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.launch
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText
import isr.offlineproject.bcsguru.ui.theme.amoledDivider

private sealed class DbUpdateUiState {
    data object Idle : DbUpdateUiState()
    data object Checking : DbUpdateUiState()
    data object UpToDate : DbUpdateUiState()
    data class Available(
        val versionName: String,
        val downloadUrl: String,
        val sizeMb: Double = 0.0,
        val notes: String = ""
    ) : DbUpdateUiState()
    data class Downloading(val progress: Float = 0f) : DbUpdateUiState()
    data object Merging : DbUpdateUiState()
    data class Downloaded(val versionName: String, val addedCount: Int = 0) : DbUpdateUiState()
    data class Error(val message: String) : DbUpdateUiState()
}

private sealed class UpdateUiState {
    data object Idle : UpdateUiState()
    data object Checking : UpdateUiState()
    data object UpToDate : UpdateUiState()
    data class Available(
        val versionName: String,
        val versionCode: Int,
        val downloadUrl: String,
        val releaseNotes: String,
        val downloadSizeMb: Double = 0.0
    ) : UpdateUiState()
    data class Downloading(val progress: Float = 0f) : UpdateUiState()
    data object Installed : UpdateUiState()
    data class Error(val message: String, val canRetry: Boolean = true) : UpdateUiState()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: QuestionViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val isEnglish = uiState.userSettings.language == "English"

    // Snackbar host for confirmations (e.g. "Developer options reset").
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // 7-tap counter that reveals Developer Options (Android-style). Hoisted to
    // the screen body — inside a collapsible SettingsCategory the state would
    // be disposed when the category closes, losing taps mid-count.
    var versionTaps by rememberSaveable { mutableIntStateOf(0) }
    var showSettingsTour by rememberSaveable { mutableStateOf(!uiState.userSettings.settingsTourSeen) }

    if (showSettingsTour) {
        SettingsVisualIntroDialog(
            isEnglish = isEnglish,
            onDismiss = {
                showSettingsTour = false
                if (!uiState.userSettings.settingsTourSeen) {
                    viewModel.updateSettings(uiState.userSettings.copy(settingsTourSeen = true))
                }
            }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(t("সেটিংস")) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(MainScreen.HOME) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showSettingsTour = true }) {
                        Icon(
                            Icons.AutoMirrored.Filled.HelpOutline,
                            contentDescription = if (isEnglish) "Settings Guide" else "সেটিংস গাইড"
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 20.dp),


            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ── Always visible: Profile ──
            SettingsItem(
                icon = Icons.Default.Person,
                title = t("প্রোফাইল এডিট"),
                subtitle = t("আপনার নাম ও লক্ষ্য পরিবর্তন করুন"),
                onClick = { viewModel.navigateTo(MainScreen.PROFILE) }
            )

            val context = LocalContext.current

            // ── Category: নোটিফিকেশন ──
            SettingsCategory(
                icon = Icons.Default.NotificationsActive,
                title = t("নোটিফিকেশন"),
                subtitle = t("স্মার্ট ও ক্যালেন্ডারভিত্তিক নোটিফিকেশন"),
                contentColor = amoledAccent(Color(0xFF0891B2))
            ) {
                // Smart Notifications Master Toggle
                SettingsItem(
                    icon = Icons.Default.NotificationsActive,
                    title = t("স্মার্ট নোটিফিকেশন"),
                    subtitle = if (uiState.userSettings.smartNotificationsEnabled) t("৫টি স্লটের নোটিফিকেশন সক্রিয়") else t("সব স্মার্ট নোটিফিকেশন বন্ধ"),
                    action = {
                        Switch(
                            checked = uiState.userSettings.smartNotificationsEnabled,
                            onCheckedChange = { enabled ->
                                val updated = uiState.userSettings.copy(smartNotificationsEnabled = enabled)
                                viewModel.updateSettings(updated)
                                if (enabled) {
                                    viewModel.setupSmartRoutine()
                                } else {
                                    viewModel.cancelSmartRoutine()
                                }
                            }
                        )
                    }
                )

                if (uiState.userSettings.smartNotificationsEnabled) {
                    SmartRoutineSlotList(viewModel, uiState.userSettings)
                }

                SettingsItem(
                    icon = Icons.Default.CalendarMonth,
                    title = t("ক্যালেন্ডারভিত্তিক নোটিফিকেশন"),
                    subtitle = if (uiState.userSettings.calendarInsightEnabled) t("প্রতিদিন পড়ার অভ্যাস বিশ্লেষণ করে নোটিফিকেশন দেবে") else t("প্রতিদিনের পড়ার পার্সোনালাইজড নোটিফিকেশন বন্ধ"),
                    action = {
                        Switch(
                            checked = uiState.userSettings.calendarInsightEnabled,
                            onCheckedChange = { enabled ->
                                viewModel.toggleCalendarInsight(enabled)
                            }
                        )
                    }
                )
            }

            // ── Category: সেটিংস ও ডাটা ──
            SettingsCategory(
                icon = Icons.Default.Settings,
                title = t("সেটিংস ও ডাটা"),
                subtitle = t("ভাষা, চেহারা, ডাটা ও প্রশ্ন ব্যবস্থাপনা"),
                contentColor = amoledAccent(Color(0xFF7C3AED))
            ) {
                var showLanguagePicker by remember { mutableStateOf(false) }

                SettingsItem(
                    icon = Icons.Default.Translate,
                    title = t("ভাষা (Language)"),
                    subtitle = if (uiState.userSettings.language == "English")
                        "Current: ${uiState.userSettings.language}" else "বর্তমান: ${uiState.userSettings.language}",
                    onClick = { showLanguagePicker = true }
                )

                if (showLanguagePicker) {
                    LanguagePickerDialog(
                        currentLanguage = uiState.userSettings.language,
                        onSelect = { lang ->
                            viewModel.updateSettings(uiState.userSettings.copy(language = lang))
                            showLanguagePicker = false
                        },
                        onDismiss = { showLanguagePicker = false }
                    )
                }

                // ── Unicode Font Picker ──
                var showFontPicker by remember { mutableStateOf(false) }

                SettingsItem(
                    icon = Icons.Default.TextFields,
                    title = t("ফন্ট (Font)"),
                    subtitle = if (uiState.userSettings.language == "English")
                        "Current: ${AppFonts.optionByKey(uiState.userSettings.fontFamily).label}"
                    else
                        "বর্তমান: ${AppFonts.optionByKey(uiState.userSettings.fontFamily).labelBangla}",
                    onClick = { showFontPicker = true }
                )

                if (showFontPicker) {
                    FontPickerDialog(
                        currentFont = uiState.userSettings.fontFamily,
                        isEnglish = uiState.userSettings.language == "English",
                        onSelect = { fontKey ->
                            viewModel.updateSettings(uiState.userSettings.copy(fontFamily = fontKey))
                            showFontPicker = false
                        },
                        onDismiss = { showFontPicker = false }
                    )
                }

                // ── Font Size Picker ──
                var showFontSizePicker by remember { mutableStateOf(false) }

                SettingsItem(
                    icon = Icons.Default.FormatSize,
                    title = if (uiState.userSettings.language == "English") "Font Size" else t("ফন্ট সাইজ (Font Size)"),
                    subtitle = if (uiState.userSettings.language == "English")
                        "Current: ${AppFonts.fontSizeLabel(uiState.userSettings.fontSize, true)}"
                    else
                        "বর্তমান: ${AppFonts.fontSizeLabel(uiState.userSettings.fontSize, false)}",
                    onClick = { showFontSizePicker = true }
                )

                if (showFontSizePicker) {
                    FontSizePickerDialog(
                        currentSize = uiState.userSettings.fontSize,
                        isEnglish = uiState.userSettings.language == "English",
                        fontFamilyKey = uiState.userSettings.fontFamily,
                        onSelect = { sizeKey ->
                            viewModel.updateSettings(uiState.userSettings.copy(fontSize = sizeKey))
                            showFontSizePicker = false
                        },
                        onDismiss = { showFontSizePicker = false }
                    )
                }

                // ── Theme Color Picker ──
                var showThemeColorPicker by remember { mutableStateOf(false) }

                SettingsItem(
                    icon = Icons.Default.Palette,
                    title = if (uiState.userSettings.language == "English") "Theme Color" else t("থিম কালার (Theme Color)"),
                    subtitle = if (uiState.userSettings.language == "English")
                        "Current: ${themeColorLabel(uiState.userSettings.accentColor, true)}"
                    else
                        "বর্তমান: ${themeColorLabel(uiState.userSettings.accentColor, false)}",
                    onClick = { showThemeColorPicker = true }
                )

                if (showThemeColorPicker) {
                    ThemeColorPickerDialog(
                        currentAccent = uiState.userSettings.accentColor,
                        isEnglish = uiState.userSettings.language == "English",
                        onSelect = { accentKey ->
                            viewModel.updateSettings(uiState.userSettings.copy(accentColor = accentKey))
                            showThemeColorPicker = false
                        },
                        onDismiss = { showThemeColorPicker = false }
                    )
                }

                SettingsItem(
                    icon = Icons.Default.DarkMode,
                    title = t("ডার্ক মোড"),
                    subtitle = t("নাইট রিডিং মুড"),
                    action = {
                        Switch(
                            checked = uiState.userSettings.isDarkMode,
                            onCheckedChange = {
                                // Turning off dark mode also turns off AMOLED, which is a dark variant.
                                viewModel.updateSettings(
                                    uiState.userSettings.copy(
                                        isDarkMode = it,
                                        amoledDark = if (it) uiState.userSettings.amoledDark else false
                                    )
                                )
                            }
                        )
                    }
                )

                SettingsItem(
                    icon = Icons.Default.NightsStay,
                    title = t("AMOLED ডার্ক মোড"),
                    subtitle = t("খাঁটি কালো + সম্পূর্ণ একরঙা থিম"),
                    action = {
                        Switch(
                            checked = uiState.userSettings.amoledDark,
                            onCheckedChange = {
                                // Enabling AMOLED also forces dark mode on (it's a dark variant).
                                viewModel.updateSettings(
                                    uiState.userSettings.copy(
                                        amoledDark = it,
                                        isDarkMode = if (it) true else uiState.userSettings.isDarkMode
                                    )
                                )
                            }
                        )
                    }
                )

                SettingsItem(
                    icon = Icons.Default.Home,
                    title = if (uiState.userSettings.language == "English") "Simple Home Screen" else "সহজ হোম স্ক্রিন",
                    subtitle = if (uiState.userSettings.language == "English")
                        "Use a simpler, compact home screen layout"
                    else
                        "সরল ও কমপ্যাক্ট হোম স্ক্রিন ব্যবহার করুন",
                    action = {
                        Switch(
                            checked = uiState.userSettings.useSimpleHome,
                            onCheckedChange = {
                                viewModel.setUseSimpleHome(it)
                            }
                        )
                    }
                )

                // ── Customize Home Screen (only visible when simple home is active) ──
                if (uiState.userSettings.useSimpleHome) {
                    var showCustomizeDialog by remember { mutableStateOf(false) }

                    SettingsItem(
                        icon = Icons.Default.Tune,
                        title = if (uiState.userSettings.language == "English")
                            "Customize Home Sections"
                        else
                            "হোম স্ক্রিন কাস্টমাইজ করুন",
                        subtitle = if (uiState.userSettings.language == "English")
                            "Add, remove, and reorder sections"
                        else
                            "বিভাগ যোগ/বাদ/সাজান",
                        onClick = { showCustomizeDialog = true }
                    )

                    if (showCustomizeDialog) {
                        HomeCustomizeDialog(
                            enabledSections = viewModel.getSimpleHomeSections(),
                            onToggleSection = { section ->
                                viewModel.toggleSimpleHomeSection(section.name)
                            },
                            onMoveSection = { from, to ->
                                viewModel.moveSimpleHomeSection(from, to)
                            },
                            onSetShape = { section, shape ->
                                viewModel.setSectionShape(section.name, shape)
                            },
                            onSetColor = { section, colorLong ->
                                viewModel.setSectionColor(section.name, colorLong)
                            },
                            onSetGroup = { section, group ->
                                viewModel.setSectionGroup(section.name, group)
                            },
                            getStyle = { section ->
                                viewModel.getSectionStyle(section.name)
                            },
                            onReset = {
                                viewModel.resetSimpleHomeSections()
                            },
                            onDismiss = { showCustomizeDialog = false },
                            language = uiState.userSettings.language
                        )
                    }
                }

                // ── Dynamic splash screen ──
                SettingsItem(
                    icon = Icons.Default.Celebration,
                    title = if (isEnglish) "Dynamic Splash Screen" else "ডায়নামিক স্প্ল্যাশ স্ক্রিন",
                    subtitle = if (isEnglish)
                        "On launch, show today's date, this-day-in-history events & world days"
                    else
                        "অ্যাপ খোলার সময় আজকের তারিখ, ইতিহাসের এই দিনে ও আজকের দিবস দেখায়",
                    action = {
                        Switch(
                            checked = uiState.userSettings.showDynamicSplash,
                            onCheckedChange = {
                                viewModel.updateSettings(uiState.userSettings.copy(showDynamicSplash = it))
                            }
                        )
                    }
                )

                // ── Home story card (আজকের গল্প) ──
                SettingsItem(
                    icon = Icons.Default.History,
                    title = if (isEnglish) "Stories on Home" else "হোম স্ক্রিনে আজকের গল্প",
                    subtitle = if (isEnglish)
                        "Show the story strip: today's date, this-day-in-history events & world days"
                    else
                        "হোম স্ক্রিনে গল্প কার্ড দেখায় — আজকের তারিখ, ইতিহাসের এই দিনে ও আজকের দিবস",
                    action = {
                        Switch(
                            checked = uiState.userSettings.showStoryCard,
                            onCheckedChange = {
                                viewModel.updateSettings(uiState.userSettings.copy(showStoryCard = it))
                            }
                        )
                    }
                )

                SettingsItem(
                    icon = Icons.Default.ChatBubble,
                    title = t("উত্তরের পর মেসেজ"),
                    subtitle = t("সঠিক/ভুল উত্তরের পরে সংক্ষিপ্ত বার্তা দেখান (ডিফল্ট: বন্ধ)"),
                    action = {
                        Switch(
                            checked = uiState.userSettings.showXpToasts,
                            onCheckedChange = {
                                viewModel.updateSettings(uiState.userSettings.copy(showXpToasts = it))
                            }
                        )
                    }
                )

                SettingsItem(
                    icon = Icons.Default.Shuffle,
                    title = t("অপশন এলোমেলো করা"),
                    subtitle = t("পরীক্ষায় অপশনগুলো এলোমেলো করে দেখান (ডিফল্ট: চালু)। বন্ধ করলে আসল পরীক্ষার ক্রমে থাকবে — 'উপরের সবগুলো' জাতীয় অপশন সবসময় নিজের জায়গায় থাকে।"),
                    action = {
                        Switch(
                            checked = uiState.userSettings.shuffleOptions,
                            onCheckedChange = {
                                viewModel.updateSettings(uiState.userSettings.copy(shuffleOptions = it))
                            }
                        )
                    }
                )

                // ── Web-sheet explanation auto-save ──
                SettingsItem(
                    icon = Icons.Default.AutoAwesome,
                    title = if (isEnglish) "Auto-save explanation on selection" else "টেক্সট সিলেক্টে ব্যাখ্যা অটো-সেভ",
                    subtitle = if (isEnglish)
                        "Selecting 20+ characters in the web sheet saves them as your explanation instantly (default: on)"
                    else
                        "ওয়েব শিটে ২০+ অক্ষর সিলেক্ট করলেই ব্যাখ্যা হিসেবে সেভ হয়ে যাবে (ডিফল্ট: চালু)",
                    action = {
                        Switch(
                            checked = uiState.userSettings.autoSaveExplanation,
                            onCheckedChange = {
                                viewModel.updateSettings(uiState.userSettings.copy(autoSaveExplanation = it))
                            }
                        )
                    }
                )

                // ── Live Test Screen Preference ──
                var showLiveScreenPicker by remember { mutableStateOf(false) }

                SettingsItem(
                    icon = Icons.AutoMirrored.Filled.Dvr,
                    title = t("লাইভ টেস্ট স্ক্রিন"),
                    subtitle = when (uiState.userSettings.liveExamScreenPreference) {
                        "real" -> t("রিয়েল স্ক্রিন (বিষয় ট্যাব, টাইমার, সাবমিট)")
                        "instant" -> t("তাৎক্ষণিক উত্তরসহ প্র্যাকটিস স্ক্রিন")
                        else -> t("প্র্যাকটিস স্ক্রিন (একসাথে একটি প্রশ্ন)")
                    },
                    onClick = { showLiveScreenPicker = true }
                )

                if (showLiveScreenPicker) {
                    LiveExamScreenPickerDialog(
                        current = uiState.userSettings.liveExamScreenPreference,
                        isEnglish = isEnglish,
                        onSelect = { value ->
                            viewModel.updateSettings(uiState.userSettings.copy(liveExamScreenPreference = value))
                            showLiveScreenPicker = false
                        },
                        onDismiss = { showLiveScreenPicker = false }
                    )
                }

                // ── Job Solution & Question Bank Arrangement ──
                var showJobArrangePicker by remember { mutableStateOf(false) }

                SettingsItem(
                    icon = Icons.Default.Work,
                    title = if (isEnglish) "Job Solution & Question Bank Arrangement" else "জব সলিউশন ও প্রশ্ন ব্যাংক বিন্যাস",
                    subtitle = if (uiState.userSettings.jobSolutionArrangeMode == "FIELD") {
                        if (isEnglish) "Field wise (Bank, PSC, Ministry, University...)"
                        else "ক্ষেত্র অনুযায়ী (ব্যাংক, পিএসসি, মন্ত্রণালয়, বিশ্ববিদ্যালয়...)"
                    } else {
                        if (isEnglish) "Year wise (Default)" else "সাল অনুযায়ী (ডিফল্ট)"
                    },
                    onClick = { showJobArrangePicker = true }
                )

                if (showJobArrangePicker) {
                    JobSolutionArrangePickerDialog(
                        current = uiState.userSettings.jobSolutionArrangeMode,
                        isEnglish = isEnglish,
                        onSelect = { value ->
                            viewModel.updateSettings(uiState.userSettings.copy(jobSolutionArrangeMode = value))
                            if (uiState.selectedQuestionBankCategory == "জব সলিউশন") {
                                viewModel.selectPrimaryYear(null)
                            }
                            showJobArrangePicker = false
                        },
                        onDismiss = { showJobArrangePicker = false }
                    )
                }

                // ── Haptic feedback (exam option taps + learning/smart study) ──
                SettingsItem(
                    icon = Icons.Default.Vibration,
                    title = t("হ্যাপটিক ফিডব্যাক"),
                    subtitle = t("উত্তর বা শেখার ট্যাপে কম্পন — সঠিক ও ভুলে আলাদা (ডিফল্ট: চালু)"),
                    action = {
                        Switch(
                            checked = uiState.userSettings.hapticFeedback,
                            onCheckedChange = {
                                viewModel.updateSettings(uiState.userSettings.copy(hapticFeedback = it))
                            }
                        )
                    }
                )

                // ── Search Engine Preference ──
                var showSearchEnginePicker by remember { mutableStateOf(false) }
                fun engineName(key: String): String = when (key) {
                    "bing" -> "Bing"
                    "duckduckgo" -> "DuckDuckGo"
                    "brave" -> "Brave Search"
                    "perplexity" -> "Perplexity"
                    else -> "Google"
                }
                val searchEngineSubtitle = when (uiState.userSettings.searchEngineScope) {
                    "both" -> if (isEnglish) "Both (Global & Learning): ${engineName(uiState.userSettings.searchEngine)}"
                              else "উভয় শিট (গ্লোবাল ও লার্নিং): ${engineName(uiState.userSettings.searchEngine)}"
                    "global" -> if (isEnglish) "Global: ${engineName(uiState.userSettings.globalSearchEngine)} | Learning: Google"
                                else "শুধু গ্লোবাল: ${engineName(uiState.userSettings.globalSearchEngine)} | লার্নিং: Google"
                    "learning" -> if (isEnglish) "Learning: ${engineName(uiState.userSettings.learningSearchEngine)} | Global: Google"
                                  else "শুধু লার্নিং: ${engineName(uiState.userSettings.learningSearchEngine)} | গ্লোবাল: Google"
                    "separate" -> if (isEnglish) "Global: ${engineName(uiState.userSettings.globalSearchEngine)} | Learning: ${engineName(uiState.userSettings.learningSearchEngine)}"
                                  else "গ্লোবাল: ${engineName(uiState.userSettings.globalSearchEngine)} | লার্নিং: ${engineName(uiState.userSettings.learningSearchEngine)}"
                    else -> "ডিফল্ট: ${engineName(uiState.userSettings.searchEngine)}"
                }

                SettingsItem(
                    icon = Icons.Default.TravelExplore,
                    title = if (isEnglish) "Search Engine" else "সার্চ ইঞ্জিন",
                    subtitle = searchEngineSubtitle,
                    onClick = { showSearchEnginePicker = true }
                )

                if (showSearchEnginePicker) {
                    SearchEnginePickerDialog(
                        currentScope = uiState.userSettings.searchEngineScope,
                        currentEngine = uiState.userSettings.searchEngine,
                        currentGlobalEngine = uiState.userSettings.globalSearchEngine,
                        currentLearningEngine = uiState.userSettings.learningSearchEngine,
                        isEnglish = isEnglish,
                        onSave = { scope, engine, global, learning ->
                            viewModel.updateSettings(
                                uiState.userSettings.copy(
                                    searchEngineScope = scope,
                                    searchEngine = engine,
                                    globalSearchEngine = global,
                                    learningSearchEngine = learning
                                )
                            )
                            showSearchEnginePicker = false
                        },
                        onDismiss = { showSearchEnginePicker = false }
                    )
                }

                SettingsItem(
                    icon = Icons.Default.Storage,
                    title = t("ডেটাবেজ কন্ট্রোল"),
                    subtitle = t("ডেটা ম্যানেজমেন্ট ও রিসেট অপশন"),
                    onClick = { viewModel.navigateTo(MainScreen.DATABASE_MGMT) }
                )

                SettingsItem(
                    icon = Icons.Default.PictureAsPdf,
                    title = t("পিডিএফ জেনারেটর"),
                    subtitle = t("প্রশ্নপত্র পিডিএফ আকারে তৈরি ও সংরক্ষণ করুন"),
                    onClick = { viewModel.navigateTo(MainScreen.PDF_GENERATOR) }
                )

                SettingsItem(
                    icon = Icons.Default.SyncAlt,
                    title = "MCQ Postman স্বয়ংক্রিয় ইমপোর্ট",
                    subtitle = "MCQ Postman থেকে প্রশ্ন আসলে সরাসরি সংরক্ষণ করবে",
                    action = {
                        Switch(
                            checked = uiState.userSettings.autoImportMcqPostmanCsv,
                            onCheckedChange = { isChecked ->
                                viewModel.updateSettings(
                                    uiState.userSettings.copy(autoImportMcqPostmanCsv = isChecked)
                                )
                            }
                        )
                    }
                )

                // Re-Migrate Data Button
                var showReMigrateDialog by remember { mutableStateOf(false) }

                SettingsItem(
                    icon = Icons.Default.Refresh,
                    title = t("ডাটা পুনরায় মাইগ্রেট করুন"),
                    subtitle = t("সমস্ত প্রশ্ন পুনরায় SQLite ডাটাবেজে কপি করবে (প্রগ্রেস বার দেখাবে)"),
                    onClick = { showReMigrateDialog = true }
                )

                if (showReMigrateDialog) {
                    AlertDialog(
                        onDismissRequest = { showReMigrateDialog = false },
                        title = { Text(t("ডাটা পুনরায় মাইগ্রেট?")) },
                        text = { Text(t("এটি সব ডাটা মুছে ফেলে আবার প্রি-সিডেড ডাটাবেজ থেকে কপি করবে। আপনার প্রোফাইল ও ইতিহাস থাকবে কিন্তু প্রশ্ন ব্যাংক রিসেট হবে।")) },
                        confirmButton = {
                            TextButton(onClick = {
                                showReMigrateDialog = false
                                viewModel.totalReset()
                            }) {
                                Text(t("হ্যাঁ, মাইগ্রেট করুন"), color = MaterialTheme.colorScheme.error)
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showReMigrateDialog = false }) {
                                Text(t("বাতিল করুন"))
                            }
                        }
                    )
                }

                // Model Test Distribution
                var showDistEditor by remember { mutableStateOf(false) }

                SettingsItem(
                    icon = Icons.Default.Tune,
                    title = t("মডেল টেস্ট প্রশ্ন বন্টন"),
                    subtitle = if (isEnglish) "Customize question counts per subject (Current: ${uiState.userSettings.questionDistribution.values.sum()})" else "সিলেবাস পরিবর্তনে প্রশ্ন সংখ্যা কাস্টমাইজ করুন (বর্তমান: ${uiState.userSettings.questionDistribution.values.sum()}টি)",
                    onClick = { showDistEditor = true }
                )

                if (showDistEditor) {
                    QuestionDistributionEditorDialog(
                        currentDistribution = uiState.userSettings.questionDistribution.toMutableMap(),
                        onSave = { newDist ->
                            viewModel.updateSettings(uiState.userSettings.copy(questionDistribution = newDist))
                            showDistEditor = false
                        },
                        onReset = {
                            viewModel.updateSettings(uiState.userSettings.copy(questionDistribution = isr.offlineproject.bcsguru.model.defaultQuestionDistribution))
                            showDistEditor = false
                        },
                        onDismiss = { showDistEditor = false }
                    )
                }

                // Post-exam hint toggle
                SettingsItem(
                    icon = Icons.Default.Psychology,
                    title = t("পরীক্ষা-পরবর্তী টিপ"),
                    subtitle = if (!viewModel.isPostExamHintDisabled()) t("পরবর্তী পরীক্ষার পর সক্রিয় হবে") else t("প্রথম পরীক্ষার পর দুর্বল জায়গার টিপ দেখান"),
                    action = {
                        Switch(
                            checked = !viewModel.isPostExamHintDisabled(),
                            onCheckedChange = { enabled ->
                                if (enabled) viewModel.reEnablePostExamHint()
                                else viewModel.dismissPostExamHint()
                            }
                        )
                    }
                )

                // Re-watch tour
                var showReTourDialog by remember { mutableStateOf(false) }

                SettingsItem(
                    icon = Icons.Default.Explore,
                    title = t("পুনরায় ট্যুর দেখুন"),
                    subtitle = t("প্রথমবারের গাইডেড ট্যুর আবার দেখুন"),
                    onClick = { showReTourDialog = true }
                )

                if (showReTourDialog) {
                    AlertDialog(
                        onDismissRequest = { showReTourDialog = false },
                        title = { Text("পুনরায় ট্যুর দেখুন?") },
                        text = { Text("গাইডেড ট্যুর আবার দেখতে চান? এটি হোম স্ক্রিনের বিভিন্ন ফিচার ব্যাখ্যা করবে।") },
                        confirmButton = {
                            TextButton(onClick = {
                                showReTourDialog = false
                                viewModel.resetAndShowTour()
                            }) {
                                Text("হ্যাঁ, দেখুন", color = MaterialTheme.colorScheme.primary)
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showReTourDialog = false }) {
                                Text("বাতিল করুন")
                            }
                        }
                    )
                }

                // ── Reset All Settings to Default ──
                var showResetSettingsDialog by remember { mutableStateOf(false) }

                SettingsItem(
                    icon = Icons.Default.RestorePage,
                    title = if (uiState.userSettings.language == "English") "Reset All Settings" else "সব সেটিংস রিসেট করুন",
                    subtitle = if (uiState.userSettings.language == "English")
                        "Restore all preferences to their original defaults"
                    else
                        "সব পছন্দ ও কনফিগারেশন ডিফল্টে ফিরিয়ে আনুন",
                    onClick = { showResetSettingsDialog = true }
                )

                if (showResetSettingsDialog) {
                    AlertDialog(
                        onDismissRequest = { showResetSettingsDialog = false },
                        icon = {
                            Icon(
                                Icons.Default.RestorePage,
                                contentDescription = null,
                                tint = amoledText(Color(0xFFDC2626)),
                                modifier = Modifier.size(24.dp)
                            )
                        },
                        title = {
                            Text(
                                if (uiState.userSettings.language == "English")
                                    "Reset All Settings?"
                                else
                                    "সব সেটিংস রিসেট করবেন?",
                                fontWeight = FontWeight.Bold
                            )
                        },
                        text = {
                            Text(
                                if (uiState.userSettings.language == "English")
                                    "This will restore ALL preferences to their factory defaults including:\n\n" +
                                    "• Language, Dark Mode, Font, Font Size & Theme Color\n" +
                                    "• Daily Goal & Reminder\n" +
                                    "• Model Test Distribution\n" +
                                    "• Notification & Calendar Settings\n" +
                                    "• Post-Exam Hint & Other Flags\n\n" +
                                    "Your exam history, saved questions, and other data will NOT be affected."
                                else
                                    "এটি সব সেটিংস ডিফল্টে রিসেট করবে যেমন:\n\n" +
                                    "• ভাষা, ডার্ক মোড, ফন্ট, ফন্ট সাইজ ও থিম কালার\n" +
                                    "• দৈনিক লক্ষ্য ও রিমাইন্ডার\n" +
                                    "• মডেল টেস্ট বন্টন\n" +
                                    "• নোটিফিকেশন ও ক্যালেন্ডার\n" +
                                    "• পরীক্ষা-পরবর্তী টিপ ও অন্যান্য\n\n" +
                                    "আপনার পরীক্ষার ইতিহাস, সেভ করা প্রশ্ন ইত্যাদি অপরিবর্তিত থাকবে।",
                                fontSize = 13.sp,
                                lineHeight = 20.sp
                            )
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    viewModel.updateSettings(isr.offlineproject.bcsguru.model.UserSettings())
                                    showResetSettingsDialog = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = amoledAccent(Color(0xFFDC2626))),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(
                                    Icons.Default.RestorePage,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (uiState.userSettings.language == "English") "Reset" else "রিসেট করুন",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showResetSettingsDialog = false }) {
                                Text(
                                    if (uiState.userSettings.language == "English") "Cancel" else "বাতিল",
                                    color = Color.Gray
                                )
                            }
                        },
                        shape = RoundedCornerShape(20.dp)
                    )
                }
            }

            // ── Category: স্পিচ কন্ট্রোল (TTS) — Beta ──
            SettingsCategory(
                icon = Icons.Default.RecordVoiceOver,
                title = t("স্পিচ কন্ট্রোল"),
                subtitle = t("ব্যাখ্যা পড়ে শোনানোর ভয়েস, গতি ও পিচ"),
                contentColor = amoledAccent(Color(0xFFDB2777)),
                badge = if (isEnglish) "Beta" else "বিটা"
            ) {
                val tts = uiState.userSettings
                val isDeviceDefault = tts.ttsVoice == "en"

                // ── Voice mode: Device Default vs Bengali Offline ──
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDeviceDefault)
                            amoledSurface(Color(0xFFF0FDF4))
                        else
                            amoledSurface(Color(0xFFFDF2F8))
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (isDeviceDefault)
                            amoledSurface(Color(0xFFBBF7D0))
                        else
                            amoledSurface(Color(0xFFFBCFE8))
                    )
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                if (isDeviceDefault) Icons.Default.PhoneAndroid
                                else Icons.Default.RecordVoiceOver,
                                contentDescription = null,
                                tint = if (isDeviceDefault)
                                    amoledAccent(Color(0xFF059669))
                                else
                                    amoledAccent(Color(0xFFDB2777)),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    if (isDeviceDefault)
                                        (if (isEnglish) "Voice: Device Default" else "ভয়েস: ডিভাইসের ডিফল্ট")
                                    else
                                        (if (isEnglish) "Voice: Bengali Offline" else "ভয়েস: বাংলা অফলাইন"),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = if (isDeviceDefault)
                                        amoledAccent(Color(0xFF166534))
                                    else
                                        amoledAccent(Color(0xFF9D174D))
                                )
                                Text(
                                    if (isDeviceDefault)
                                        (if (isEnglish)
                                            "Using your device's built-in TTS engine (any language)"
                                        else
                                            "আপনার ডিভাইসের ডিফল্ট TTS ইঞ্জিন ব্যবহার হচ্ছে (যেকোনো ভাষা)")
                                    else
                                        (if (isEnglish)
                                            "Bundled Bengali female voice — works offline"
                                        else
                                            "বান্ডল করা বাংলা নারী কণ্ঠ — অফলাইনে কাজ করে"),
                                    fontSize = 12.sp,
                                    color = if (isDeviceDefault)
                                        amoledAccent(Color(0xFF047857))
                                    else
                                        amoledAccent(Color(0xFF831843))
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                onClick = {
                                    viewModel.updateSettings(tts.copy(ttsVoice = "en"))
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isDeviceDefault)
                                    amoledAccent(Color(0xFF059669))
                                else
                                    amoledSurface(Color(0xFFF0FDF4)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        Icons.Default.PhoneAndroid,
                                        contentDescription = null,
                                        tint = if (isDeviceDefault) Color.White
                                        else amoledAccent(Color(0xFF059669)),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (isEnglish) "Device" else "ডিভাইস",
                                        color = if (isDeviceDefault) Color.White
                                        else amoledAccent(Color(0xFF059669)),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                            Surface(
                                onClick = {
                                    viewModel.updateSettings(tts.copy(ttsVoice = "bn"))
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (!isDeviceDefault)
                                    amoledAccent(Color(0xFFDB2777))
                                else
                                    amoledSurface(Color(0xFFFDF2F8)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        Icons.Default.RecordVoiceOver,
                                        contentDescription = null,
                                        tint = if (!isDeviceDefault) Color.White
                                        else amoledAccent(Color(0xFFDB2777)),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (isEnglish) "Bengali" else "বাংলা",
                                        color = if (!isDeviceDefault) Color.White
                                        else amoledAccent(Color(0xFFDB2777)),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }

                // ── Bengali voice download link (shown only when Bengali is selected) ──
                if (!isDeviceDefault) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = amoledSurface(Color(0xFFFDF2F8))
                        ),
                        border = BorderStroke(1.dp, amoledSurface(Color(0xFFFBCFE8)))
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    Icons.Default.Download,
                                    contentDescription = null,
                                    tint = amoledAccent(Color(0xFFDB2777)),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    if (isEnglish) "Bengali Voice Engine" else "বাংলা ভয়েস ইঞ্জিন",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = amoledAccent(Color(0xFF9D174D))
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                onClick = { openUrl(context, TtsManager.MODEL_APK_URL) },
                                shape = RoundedCornerShape(10.dp),
                                color = amoledAccent(Color(0xFFDB2777)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 9.dp, horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        if (isEnglish) "Download Bengali Voice APK" else "বাংলা ভয়েস APK ডাউনলোড করুন",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }

                // ── Suggestion / info card ──
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = amoledSurface(Color(0xFFF5F3FF))
                    ),
                    border = BorderStroke(1.dp, amoledSurface(Color(0xFFDDD6FE)))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            Icons.Default.Lightbulb,
                            contentDescription = null,
                            tint = amoledAccent(Color(0xFF7C3AED)),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            if (isEnglish)
                                "Device Default uses your phone's built-in TTS (Google, Samsung, etc.). " +
                                    "Bengali Offline uses the bundled sherpa voice for offline reading. " +
                                    "Adjust speed & pitch below, then tap \"Test Voice\"."
                            else
                                "ডিভাইস ডিফল্ট আপনার ফোনের তৈরি TTS ব্যবহার করে (Google, Samsung ইত্যাদি)। " +
                                    "বাংলা অফলাইন বান্ডল করা শেরপা ভয়েস ব্যবহার করে। " +
                                    "গতি ও পিচ নিচে সাজান, তারপর \"টেস্ট ভয়েস\" ট্যাপ করুন।",
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            color = amoledAccent(Color(0xFF5B21B6))
                        )
                    }
                }

                // ── Speech speed & pitch sliders (persisted on release so dragging stays smooth) ──
                var speechRate by remember(tts.ttsSpeechRate) { mutableStateOf(tts.ttsSpeechRate) }
                var speechPitch by remember(tts.ttsPitch) { mutableStateOf(tts.ttsPitch) }

                SpeechControlSlider(
                    title = t("কথা বলার গতি"),
                    value = speechRate,
                    onValueChange = { speechRate = it },
                    onValueChangeFinished = {
                        viewModel.updateSettings(tts.copy(ttsSpeechRate = speechRate))
                    },
                    isEnglish = isEnglish
                )

                SpeechControlSlider(
                    title = if (isEnglish) "Pitch" else t("পিচ (সুরের উচ্চতা)"),
                    value = speechPitch,
                    onValueChange = { speechPitch = it },
                    onValueChangeFinished = {
                        viewModel.updateSettings(tts.copy(ttsPitch = speechPitch))
                    },
                    isEnglish = isEnglish
                )

                // ── Test voice ──
                SettingsItem(
                    icon = Icons.AutoMirrored.Filled.VolumeUp,
                    title = t("টেস্ট ভয়েস"),
                    subtitle = t("বর্তমান সেটিংসে একটি নমুনা বাক্য পড়ে শোনাবে"),
                    onClick = {
                        // Persist any in-flight slider value, then speak with the fresh config.
                        viewModel.updateSettings(tts.copy(ttsSpeechRate = speechRate, ttsPitch = speechPitch))
                        val sample = if (isDeviceDefault)
                            "This is a voice test. Welcome to BCS Guru."
                        else
                            "এটি একটি ভয়েস পরীক্ষা। বিসিএস গুরু অ্যাপে স্বাগতম।"
                        when (TtsManager.speak(context, sample) { }) {
                            TtsManager.SpeakResult.NO_ENGINE ->
                                showToast(context, if (isEnglish) "No voice engine available" else "কোনো ভয়েস ইঞ্জিন পাওয়া যায়নি")
                            else -> Unit
                        }
                    }
                )
            }

            // ── Category: আপডেট ──
            SettingsCategory(
                icon = Icons.Default.SystemUpdate,
                title = t("আপডেট"),
                subtitle = t("অ্যাপ আপডেট চেক ও স্বয়ংক্রিয় নোটিফিকেশন"),
                contentColor = amoledAccent(Color(0xFF059669))
            ) {
                var updateState by remember { mutableStateOf<UpdateUiState>(UpdateUiState.Idle) }
                var bgCheckEnabled by remember { mutableStateOf(viewModel.isBackgroundUpdateCheckEnabled(context)) }

                when (val state = updateState) {
                    is UpdateUiState.Idle -> {
                        SettingsItem(
                            icon = Icons.Default.SystemUpdate,
                            title = t("আপডেট চেক করুন"),
                            subtitle = if (isEnglish) "Current: v${viewModel.getInstalledVersionName(context)}" else "বর্তমান: v${viewModel.getInstalledVersionName(context)}",
                            onClick = {
                                updateState = UpdateUiState.Checking
                                viewModel.checkForUpdates(context)
                            }
                        )
                    }
                    is UpdateUiState.Checking -> {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White))
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    strokeWidth = 3.dp,
                                    color = amoledAccent(Color(0xFF6366F1))
                                )
                                Spacer(Modifier.width(16.dp))
                                Column {
                                    Text(t("আপডেট চেক করা হচ্ছে..."), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text(t("অনুগ্রহ করে অপেক্ষা করুন"), fontSize = 11.sp, color = Color.Gray)
                                }
                            }
                        }
                        LaunchedEffect(Unit) {
                            viewModel.updateCheckResult.collect { result ->
                                if (result != null) {
                                    updateState = if (result.hasUpdate && result.manifest != null) {
                                        UpdateUiState.Available(
                                            versionName = result.manifest.versionName,
                                            versionCode = result.manifest.versionCode,
                                            downloadUrl = result.manifest.downloadUrl,
                                            releaseNotes = result.manifest.releaseNotes,
                                            downloadSizeMb = result.manifest.downloadSizeMb
                                        )
                                    } else if (result.error != null) {
                                        UpdateUiState.Error(result.error)
                                    } else {
                                        UpdateUiState.UpToDate
                                    }
                                    viewModel.dismissUpdateCheckResult()
                                }
                            }
                        }
                    }
                    is UpdateUiState.UpToDate -> {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = amoledSurface(Color(0xFFF0FDF4))),
                            border = BorderStroke(1.dp, amoledSurface(Color(0xFFBBF7D0)))
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.CheckCircle, null, tint = amoledText(Color(0xFF059669)), modifier = Modifier.size(24.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(t("আপনার ভার্সন সর্বশেষ"), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = amoledText(Color(0xFF166534)))
Text("v${viewModel.getInstalledVersionName(context)}", fontSize = 11.sp, color = amoledAccent(Color(0xFF047857)))
                                }
                            }
                        }
                        LaunchedEffect(Unit) {
                            kotlinx.coroutines.delay(3000)
                            updateState = UpdateUiState.Idle
                        }
                    }
                    is UpdateUiState.Available -> {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = amoledSurface(Color(0xFFF0FDF4))),
                            border = BorderStroke(1.dp, amoledSurface(Color(0xFFBBF7D0)))
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.SystemUpdate, null, tint = amoledAccent(Color(0xFF059669)), modifier = Modifier.size(28.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(t("📦 নতুন সংস্করণ"), fontWeight = FontWeight.Black, fontSize = 16.sp, color = amoledAccent(Color(0xFF166534)))
                                        Text("v${state.versionName}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = amoledAccent(Color(0xFF059669)))
                                    }
                                    if (state.downloadSizeMb > 0) {
                                        Surface(
                                            color = amoledSurface(Color(0xFFD1FAE5)),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                "${String.format("%.0f", state.downloadSizeMb)} MB",
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = amoledAccent(Color(0xFF166534))
                                            )
                                        }
                                    }
                                }
                                if (state.releaseNotes.isNotBlank()) {
                                    Spacer(Modifier.height(10.dp))
                                    HorizontalDivider(
 color = amoledDivider(Color(0xFFD1FAE5)).copy(alpha = 0.5f))
                                    Spacer(Modifier.height(8.dp))
                                    Text(state.releaseNotes, fontSize = 12.sp, color = amoledAccent(Color(0xFF047857)), lineHeight = 18.sp)
                                }
                                Spacer(Modifier.height(14.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            updateState = UpdateUiState.Downloading(progress = 0f)
                                            viewModel.downloadUpdate(context, state.downloadUrl, state.versionName)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = amoledAccent(Color(0xFF059669))),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Icon(Icons.Default.CloudDownload, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(t("ডাউনলোড"), fontSize = 13.sp)
                                    }
                                    OutlinedButton(
                                        onClick = { updateState = UpdateUiState.Idle },
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(t("পরে"), fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                    is UpdateUiState.Downloading -> {
                        val currentProgress = state.progress
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = if (currentProgress >= 1f) amoledSurface(Color(0xFFF0FDF4)) else Color.White),
                            border = if (currentProgress >= 1f) BorderStroke(1.dp, amoledSurface(Color(0xFFBBF7D0))) else null
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    if (currentProgress >= 1f) Icons.Default.CheckCircle else Icons.Default.CloudDownload,
                                    null,
                                    tint = if (currentProgress >= 1f) amoledAccent(Color(0xFF059669)) else amoledAccent(Color(0xFF6366F1)),
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        if (currentProgress >= 1f) t("ডাউনলোড সম্পন্ন!") else t("ডাউনলোড হচ্ছে..."),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = if (currentProgress >= 1f) amoledAccent(Color(0xFF166534)) else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (currentProgress < 1f) {
                                        Spacer(Modifier.height(6.dp))
                                        LinearProgressIndicator(
                                            progress = { currentProgress.coerceIn(0f, 1f) },
                                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                            color = amoledAccent(Color(0xFF6366F1)),
                                            trackColor = amoledSurface(Color(0xFFE0E7FF))
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            "${(currentProgress * 100).toInt()}%",
                                            fontSize = 10.sp,
                                            color = Color.Gray,
                                            modifier = Modifier.fillMaxWidth(),
                                            textAlign = androidx.compose.ui.text.style.TextAlign.End
                                        )
                                    }
                                }
                            }
                        }
                        LaunchedEffect(Unit) {
                            viewModel.updateDownloadProgress.collect { progress ->
                                if (progress != null) {
                                    updateState = if (progress >= 1f) {
                                        UpdateUiState.Installed
                                    } else {
                                        UpdateUiState.Downloading(progress = progress)
                                    }
                                }
                            }
                        }
                    }
                    is UpdateUiState.Installed -> {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = amoledSurface(Color(0xFFF0FDF4))),
                            border = BorderStroke(1.dp, amoledSurface(Color(0xFFBBF7D0)))
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.CheckCircle, null, tint = amoledAccent(Color(0xFF059669)), modifier = Modifier.size(24.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text("ডাউনলোড সম্পন্ন!", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = amoledAccent(Color(0xFF166534)))
                                        Text(t("এখন ইন্সটল করতে ক্লিক করুন"), fontSize = 11.sp, color = amoledAccent(Color(0xFF047857)))
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                                Button(
                                    onClick = {
                                        updateState = UpdateUiState.Idle
                                        viewModel.checkForUpdates(context)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = amoledAccent(Color(0xFF059669))),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(t("পুনরায় চেক করুন"), fontSize = 13.sp)
                                }
                            }
                        }
                        LaunchedEffect(Unit) {
                            kotlinx.coroutines.delay(5000)
                            updateState = UpdateUiState.Idle
                        }
                    }
                    is UpdateUiState.Error -> {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = amoledSurface(Color(0xFFFEF2F2))),
                            border = BorderStroke(1.dp, amoledSurface(Color(0xFFFECACA)))
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.ErrorOutline, null, tint = amoledAccent(Color(0xFFDC2626)), modifier = Modifier.size(24.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(t("আপডেট চেক ব্যর্থ"), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = amoledAccent(Color(0xFF991B1B)))
                                        Text(state.message, fontSize = 11.sp, color = amoledAccent(Color(0xFF7F1D1D)))
                                    }
                                }
                                if (state.canRetry) {
                                    Spacer(Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                updateState = UpdateUiState.Checking
                                                viewModel.checkForUpdates(context)
                                            },
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = amoledAccent(Color(0xFFDC2626))),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(t("পুনরায় চেষ্টা"), fontSize = 12.sp)
                                        }
                                        TextButton(
                                            onClick = { updateState = UpdateUiState.Idle },
                                            colors = ButtonDefaults.textButtonColors(contentColor = Color.Gray)
                                        ) {
                                            Text(t("বাদ দিন"), fontSize = 12.sp)
                                        }
                                    }
                                } else {
                                    Spacer(Modifier.height(8.dp))
                                    TextButton(
                                        onClick = { updateState = UpdateUiState.Idle },
                                        colors = ButtonDefaults.textButtonColors(contentColor = Color.Gray)
                                    ) {
                                        Text(t("ঠিক আছে"), fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                // Background auto-check toggle
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (bgCheckEnabled) Icons.Default.NotificationsActive else Icons.Default.NotificationsNone,
                            null,
                            tint = if (bgCheckEnabled) amoledAccent(Color(0xFF6366F1)) else Color.Gray,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(t("স্বয়ংক্রিয় আপডেট চেক"), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(
                                if (bgCheckEnabled) t("প্রতিদিন পটভূমিতে চেক করবে") else (if (isEnglish) "Off" else "বন্ধ"),
                                fontSize = 11.sp,
                                color = if (bgCheckEnabled) amoledAccent(Color(0xFF6366F1)) else Color.Gray
                            )
                        }
                        Switch(
                            checked = bgCheckEnabled,
                            onCheckedChange = { enabled ->
                                bgCheckEnabled = enabled
                                viewModel.setBackgroundUpdateCheckEnabled(context, enabled)
                            }
                        )
                    }
                }
            }

            // ── Category: ব্যাকআপ ও ডাটাবেজ ──
            SettingsCategory(
                icon = Icons.Default.CloudUpload,
                title = t("ব্যাকআপ ও ডাটাবেজ"),
                subtitle = t("ব্যাকআপ, রিস্টোর, ইউজার ডাটাবেজ ও স্টোরেজ"),
                contentColor = amoledAccent(Color(0xFF0891B2))
            ) {

            // Live Stats Summary Card
            val totalExamsCount = uiState.examHistory.size
            val savedCount = uiState.savedQuestionIds.size
            val readCount = uiState.readQuestionIds.size
            val completedDosesCount = uiState.completedDoseIds.size
            val completedSyllabusCount = uiState.completedSyllabusPaths.size
            val readTopicsCount = uiState.readTopicPaths.size
            val dictBookmarkCount = remember { isr.offlineproject.bcsguru.utils.DictionaryBookmarks.count(context) }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = amoledSurface(Color(0xFFECFEFF))),
                border = BorderStroke(1.dp, amoledSurface(Color(0xFFA5F3FC)))
            ) {
                Column(Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.CloudUpload,
                            contentDescription = null,
                            tint = amoledAccent(Color(0xFF0891B2)),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            t("বর্তমান ব্যাকআপযোগ্য ডাটা"),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = amoledAccent(Color(0xFF0E7490))
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(if (isEnglish) "📝 Exams: $totalExamsCount" else "📝 পরীক্ষা ফলাফল: ${totalExamsCount}টি", fontSize = 11.sp, color = amoledAccent(Color(0xFF155E75)), fontWeight = FontWeight.Medium)
                            Text(if (isEnglish) "⭐ Saved questions: $savedCount" else "⭐ সেভ করা প্রশ্ন: ${savedCount}টি", fontSize = 11.sp, color = amoledAccent(Color(0xFF155E75)), fontWeight = FontWeight.Medium)
                            Text(if (isEnglish) "📚 Dictionary bookmarks: $dictBookmarkCount" else "📚 ডিকশনারি বুকমার্ক: ${dictBookmarkCount}টি", fontSize = 11.sp, color = amoledAccent(Color(0xFF155E75)), fontWeight = FontWeight.Medium)
                        }
                        Column {
                            Text(if (isEnglish) "📖 Read questions: $readCount" else "📖 পড়া প্রশ্ন: ${readCount}টি", fontSize = 11.sp, color = amoledAccent(Color(0xFF155E75)), fontWeight = FontWeight.Medium)
                            Text(if (isEnglish) "⚡ Completed doses: $completedDosesCount" else "⚡ সম্পূর্ণ ডোজ: ${completedDosesCount}টি", fontSize = 11.sp, color = amoledAccent(Color(0xFF155E75)), fontWeight = FontWeight.Medium)
                            Text(if (isEnglish) "🎯 Syllabus & read topics: ${completedSyllabusCount + readTopicsCount}" else "🎯 সিলেবাস ও পড়া টপিক: ${completedSyllabusCount + readTopicsCount}টি", fontSize = 11.sp, color = amoledAccent(Color(0xFF155E75)), fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }

            // ── Last Backup Info ──
            val lastBackup = remember { viewModel.getLastBackupInfo() }
            if (lastBackup != null) {
                val lastBackupDate = remember(lastBackup) {
                    java.text.SimpleDateFormat("dd MMM yyyy, hh:mm a", java.util.Locale.getDefault())
                        .format(java.util.Date(lastBackup.timestamp))
                }
                val sizeStr = remember(lastBackup) {
                    when {
                        lastBackup.fileSize < 1024 -> "${lastBackup.fileSize} B"
                        lastBackup.fileSize < 1024 * 1024 -> "${String.format("%.1f", lastBackup.fileSize / 1024.0)} KB"
                        else -> "${String.format("%.2f", lastBackup.fileSize / (1024.0 * 1024.0))} MB"
                    }
                }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = amoledSurface(Color(0xFFF0FDF4))),
                    border = BorderStroke(1.dp, amoledSurface(Color(0xFFBBF7D0)))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.History,
                            contentDescription = null,
                            tint = amoledAccent(Color(0xFF059669)),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                t("শেষ ব্যাকআপ"),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = amoledAccent(Color(0xFF065F46))
                            )
                            Text(
                                "$lastBackupDate",
                                fontSize = 11.sp,
                                color = amoledAccent(Color(0xFF047857))
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "📁 $sizeStr",
                                    fontSize = 10.sp,
                                    color = amoledAccent(Color(0xFF047857)).copy(alpha = 0.7f)
                                )
                                Text(
                                    "  •  ${lastBackup.fileName}",
                                    fontSize = 10.sp,
                                    color = amoledAccent(Color(0xFF047857)).copy(alpha = 0.5f)
                                )
                            }
                        }
                    }
                }
            }

            var isBackingUp by remember { mutableStateOf(false) }
            var backupResultMsg by remember { mutableStateOf<String?>(null) }

            // Backup / Export
            SettingsItem(
                icon = Icons.Default.CloudUpload,
                title = t("ডাটা ব্যাকআপ করুন"),
                subtitle = t("আপনার সব পরীক্ষার ফলাফল, সিলেবাস প্রোগ্রেস, সেভ করা প্রশ্ন, ডিকশনারি বুকমার্ক সহ সব ডাটা JSON ফাইলে ব্যাকআপ করুন"),
                onClick = {
                    if (!isBackingUp) {
                        isBackingUp = true
                        backupResultMsg = null
                        viewModel.exportUserBackup(context) { backupFile ->
                            isBackingUp = false
                            if (backupFile != null) {
                                try {
                                    val uri = androidx.core.content.FileProvider.getUriForFile(
                                        context,
                                        "${context.packageName}.provider",
                                        backupFile
                                    )
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "application/json"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, if (isEnglish) "Share Backup File" else "ব্যাকআপ ফাইল শেয়ার করুন"))
                                    backupResultMsg = if (isEnglish) "✅ Backup successful!" else "✅ ব্যাকআপ সফল হয়েছে!"
                                } catch (e: Exception) {
                                    backupResultMsg = if (isEnglish) "❌ Share failed: ${e.message}" else "❌ শেয়ার করতে ব্যর্থ: ${e.message}"
                                }
                            } else {
                                backupResultMsg = if (isEnglish) "❌ Failed to create backup" else "❌ ব্যাকআপ তৈরি করতে ব্যর্থ হয়েছে"
                            }
                        }
                    }
                }
            )

            if (isBackingUp) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 3.dp,
                            color = amoledAccent(Color(0xFF0891B2))
                        )
                        Spacer(Modifier.width(16.dp))
                        Text(t("ব্যাকআপ তৈরি হচ্ছে..."), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }

            // Restore / Import backup
            var isRestoring by remember { mutableStateOf(false) }
            var restoreResultMsg by remember { mutableStateOf<String?>(null) }
            var showRestoreConfirm by remember { mutableStateOf(false) }

            val restoreLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.GetContent()
            ) { uri: android.net.Uri? ->
                if (uri != null) {
                    isRestoring = true
                    restoreResultMsg = null
                    viewModel.restoreUserBackup(context, uri) { result ->
                        isRestoring = false
                        if (result.success) {
                            val sdf = java.text.SimpleDateFormat("dd MMM yyyy, hh:mm a", java.util.Locale.getDefault())
                            val dateStr = if (result.timestamp > 0) sdf.format(java.util.Date(result.timestamp)) else "N/A"
                            restoreResultMsg = if (isEnglish) {
                                    "✅ Restore successful!\n" +
                                        "📅 Backup date: $dateStr\n" +
                                        "📝 Exams: ${result.examCount}\n" +
                                        "⭐ Saved questions: ${result.savedQuestionsCount}\n" +
                                        "📖 Read questions: ${result.readQuestionsCount}\n" +
                                        "🎯 Completed syllabus & read topics: ${result.completedSyllabusCount + result.readTopicsCount}" +
                                        (if (result.dictionaryBookmarksCount > 0) "\n📚 Dictionary bookmarks: ${result.dictionaryBookmarksCount}" else "") +
                                        (if (result.proBookProgressCount > 0) "\n📖 Book reading progress: ${result.proBookProgressCount}" else "") +
                                        (if (result.userQuestionsCount > 0) "\n📥 User questions: ${result.userQuestionsCount}" else "")
                                } else {
                                    "✅ রিস্টোর সফল!\n" +
                                        "📅 ব্যাকআপের তারিখ: $dateStr\n" +
                                        "📝 পরীক্ষার ফলাফল: ${result.examCount}টি\n" +
                                        "⭐ সেভ করা প্রশ্ন: ${result.savedQuestionsCount}টি\n" +
                                        "📖 পড়া প্রশ্ন: ${result.readQuestionsCount}টি\n" +
                                        "🎯 সম্পূর্ণ সিলেবাস ও পড়া টপিক: ${result.completedSyllabusCount + result.readTopicsCount}টি" +
                                        (if (result.dictionaryBookmarksCount > 0) "\n📚 ডিকশনারি বুকমার্ক: ${result.dictionaryBookmarksCount}টি" else "") +
                                        (if (result.proBookProgressCount > 0) "\n📖 বই পড়া অগ্রগতি: ${result.proBookProgressCount}টি" else "") +
                                        (if (result.userQuestionsCount > 0) "\n📥 ইউজার প্রশ্ন: ${result.userQuestionsCount}টি" else "")
                                }
                        } else {
                            restoreResultMsg = "❌ ${result.message}"
                        }
                    }
                }
            }

            if (showRestoreConfirm) {
                AlertDialog(
                    onDismissRequest = { showRestoreConfirm = false },
                    title = { Text(t("ডাটা রিস্টোর করুন")) },
                    text = {
                        Text(t("ব্যাকআপ ফাইল থেকে আপনার সব ডাটা পুনরুদ্ধার হবে। বর্তমান ডাটা ব্যাকআপের ডাটা দিয়ে প্রতিস্থাপিত হবে।\n\nআপনি কি নিশ্চিত?"))
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            showRestoreConfirm = false
                            restoreLauncher.launch("application/json")
                        }) {
                            Text(t("ফাইল নির্বাচন"), color = MaterialTheme.colorScheme.primary)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showRestoreConfirm = false }) {
                            Text("বাতিল")
                        }
                    }
                )
            }

            SettingsItem(
                icon = Icons.Default.CloudDownload,
                title = t("ডাটা রিস্টোর করুন"),
                subtitle = t("আগের ব্যাকআপ ফাইল থেকে আপনার সব ডাটা পুনরুদ্ধার করুন"),
                onClick = {
                    showRestoreConfirm = true
                }
            )

            if (isRestoring) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 3.dp,
                            color = amoledAccent(Color(0xFF0891B2))
                        )
                        Spacer(Modifier.width(16.dp))
                        Text(t("ডাটা রিস্টোর করা হচ্ছে..."), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }

            // Backup/Restore result cards
            backupResultMsg?.let { msg ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (msg.startsWith("✅")) amoledSurface(Color(0xFFF0FDF4)) else amoledSurface(Color(0xFFFEF2F2))
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (msg.startsWith("✅")) amoledSurface(Color(0xFFBBF7D0)) else amoledSurface(Color(0xFFFECACA))
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (msg.startsWith("✅")) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                            null,
                            tint = if (msg.startsWith("✅")) amoledAccent(Color(0xFF059669)) else amoledAccent(Color(0xFFDC2626)),
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            msg,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (msg.startsWith("✅")) amoledAccent(Color(0xFF166534)) else amoledAccent(Color(0xFF991B1B))
                        )
                    }
                }
                LaunchedEffect(msg) {
                    kotlinx.coroutines.delay(6000)
                    backupResultMsg = null
                }
            }

            restoreResultMsg?.let { msg ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (msg.startsWith("✅")) amoledSurface(Color(0xFFF0FDF4)) else amoledSurface(Color(0xFFFEF2F2))
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (msg.startsWith("✅")) amoledSurface(Color(0xFFBBF7D0)) else amoledSurface(Color(0xFFFECACA))
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            if (msg.startsWith("✅")) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                            null,
                            tint = if (msg.startsWith("✅")) amoledAccent(Color(0xFF059669)) else amoledAccent(Color(0xFFDC2626)),
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            msg,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (msg.startsWith("✅")) amoledAccent(Color(0xFF166534)) else amoledAccent(Color(0xFF991B1B))
                        )
                    }
                }
                LaunchedEffect(msg) {
                    kotlinx.coroutines.delay(10000)
                    restoreResultMsg = null
                }
            }

            // ── Auto-Backup & Password Section ──
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = amoledSurface(Color(0xFFF8FAFC))),
                border = BorderStroke(1.dp, amoledSurface(Color(0xFFE2E8F0)))
            ) {
                Column(Modifier.padding(14.dp)) {
                    // Auto-Backup toggle
                    var autoBackupEnabled by remember { mutableStateOf(viewModel.isAutoBackupEnabled()) }
                    var autoBackupDays by remember { mutableIntStateOf(viewModel.getAutoBackupIntervalDays()) }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Schedule,
                            null,
                            tint = if (autoBackupEnabled) amoledAccent(Color(0xFF0891B2)) else Color.Gray,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(t("স্বয়ংক্রিয় ব্যাকআপ রিমাইন্ডার"), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(
                                if (autoBackupEnabled) (if (isEnglish) "Reminds every $autoBackupDays days" else "প্রতি $autoBackupDays দিন পর রিমাইন্ডার দেবে") else (if (isEnglish) "Reminder off" else "রিমাইন্ডার বন্ধ"),
                                fontSize = 11.sp,
                                color = if (autoBackupEnabled) amoledAccent(Color(0xFF0891B2)) else Color.Gray
                            )
                        }
                        Switch(
                            checked = autoBackupEnabled,
                            onCheckedChange = { enabled ->
                                autoBackupEnabled = enabled
                                viewModel.setAutoBackupEnabled(context, enabled, autoBackupDays)
                                if (enabled) {
                                    showToast(context, if (isEnglish) "Backup reminder enabled every $autoBackupDays days" else "প্রতি $autoBackupDays দিন পর ব্যাকআপ রিমাইন্ডার সক্রিয়")
                                } else {
                                    showToast(context, if (isEnglish) "Backup reminder off" else "ব্যাকআপ রিমাইন্ডার বন্ধ")
                                }
                            }
                        )
                    }

                    if (autoBackupEnabled) {
                        Spacer(Modifier.height(10.dp))
                        // Interval selector
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(t("রিমাইন্ডার অন্তর:"), fontSize = 12.sp, color = Color(0xFF475569), fontWeight = FontWeight.Medium)
                            Spacer(Modifier.width(10.dp))
                            val intervals = if (isEnglish) listOf(3 to "3 days", 7 to "7 days", 14 to "14 days", 30 to "30 days") else listOf(3 to "৩ দিন", 7 to "৭ দিন", 14 to "১৪ দিন", 30 to "৩০ দিন")
                            intervals.forEach { (days, label) ->
                                val selected = autoBackupDays == days
                                Surface(
                                    onClick = {
                                        autoBackupDays = days
                                        viewModel.setAutoBackupIntervalDays(days)
                                        if (autoBackupEnabled) {
                                            viewModel.setAutoBackupEnabled(context, true, days)
                                            showToast(context, if (isEnglish) "Reminds every $days days" else "প্রতি $days দিন পর রিমাইন্ডার দেবে")
                                        }
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) amoledAccent(Color(0xFF0891B2)) else amoledSurface(Color(0xFFE2E8F0)),
                                    modifier = Modifier.padding(end = 6.dp)
                                ) {
                                    Text(
                                        label,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (selected) Color.White else Color(0xFF475569)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(
 color = amoledDivider(Color(0xFFE2E8F0)), thickness = 0.5.dp)
                    Spacer(Modifier.height(10.dp))

                    // Backup Password Protection
                    var showPasswordDialog by remember { mutableStateOf(false) }
                    val isPasswordSet = remember { viewModel.isBackupPasswordSet() }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (isPasswordSet) Icons.Default.Lock else Icons.Default.LockOpen,
                            null,
                            tint = if (isPasswordSet) amoledAccent(Color(0xFFD97706)) else Color.Gray,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(t("ব্যাকআপ পাসওয়ার্ড"), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(
                                if (isPasswordSet) t("পাসওয়ার্ড সেট করা আছে") else t("পাসওয়ার্ড সেট না"),
                                fontSize = 11.sp,
                                color = if (isPasswordSet) amoledAccent(Color(0xFFD97706)) else Color.Gray
                            )
                        }
                        TextButton(onClick = { showPasswordDialog = true }) {
                            Text(
                                if (isPasswordSet) t("পরিবর্তন") else t("সেট করুন"),
                                fontSize = 12.sp,
                                color = amoledAccent(Color(0xFF0891B2))
                            )
                        }
                    }

                    if (showPasswordDialog) {
                        var passwordInput by remember { mutableStateOf("") }
                        var confirmInput by remember { mutableStateOf("") }
                        var errorMsg by remember { mutableStateOf<String?>(null) }

                        AlertDialog(
                            onDismissRequest = {
                                showPasswordDialog = false
                                passwordInput = ""
                                confirmInput = ""
                                errorMsg = null
                            },
                            title = {
                                Text(if (isPasswordSet) t("পাসওয়ার্ড পরিবর্তন") else t("ব্যাকআপ পাসওয়ার্ড সেট করুন"))
                            },
                            text = {
                                Column {
                                    Text(
                                        t("পাসওয়ার্ড সেট করলে ব্যাকআপ রিস্টোর করার সময় পাসওয়ার্ড প্রয়োজন হবে।"),
                                        fontSize = 12.sp,
                                        color = Color.Gray
                                    )
                                    Spacer(Modifier.height(12.dp))
                                    OutlinedTextField(
                                        value = passwordInput,
                                        onValueChange = { passwordInput = it; errorMsg = null },
                                        label = { Text(t("নতুন পাসওয়ার্ড")) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedTextField(
                                        value = confirmInput,
                                        onValueChange = { confirmInput = it; errorMsg = null },
                                        label = { Text(t("পুনরায় পাসওয়ার্ড")) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    if (errorMsg != null) {
                                        Spacer(Modifier.height(8.dp))
                                        Text(errorMsg!!, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                                    }
                                }
                            },
                            confirmButton = {
                                TextButton(onClick = {
                                    when {
                                        passwordInput.length < 4 -> errorMsg = if (isEnglish) "Password must be at least 4 characters" else "পাসওয়ার্ড কমপক্ষে ৪ অক্ষরের হতে হবে"
                                        passwordInput != confirmInput -> errorMsg = if (isEnglish) "Passwords do not match" else "পাসওয়ার্ড মিলছে না"
                                        else -> {
                                            viewModel.setBackupPassword(passwordInput)
                                            showToast(context, if (isEnglish) "Password set successfully" else "পাসওয়ার্ড সফলভাবে সেট করা হয়েছে")
                                            showPasswordDialog = false
                                            passwordInput = ""
                                            confirmInput = ""
                                        }
                                    }
                                }) {
                                    Text("সেভ করুন", color = MaterialTheme.colorScheme.primary)
                                }
                            },
                            dismissButton = {
                                Row {
                                    if (isPasswordSet) {
                                        TextButton(onClick = {
                                            viewModel.clearBackupPassword()
                                            showToast(context, "পাসওয়ার্ড সরানো হয়েছে")
                                            showPasswordDialog = false
                                        }) {
                                            Text("মুছুন", color = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                    TextButton(onClick = {
                                        showPasswordDialog = false
                                        passwordInput = ""
                                        confirmInput = ""
                                    }) {
                                        Text("বাতিল")
                                    }
                                }
                            }
                        )
                    }
                }
            }

            // ── Export / Import User Database Section ──

            val dbIoScope = rememberCoroutineScope()

            // Export user database
            var isExporting by remember { mutableStateOf(false) }
            SettingsItem(
                icon = Icons.Default.Upload,
                title = t("ডাটাবেজ এক্সপোর্ট করুন"),
                subtitle = t("আপনার ইম্পোর্ট করা প্রশ্নগুলি একটি পোর্টেবল .db ফাইলে এক্সপোর্ট করে শেয়ার করুন"),
                onClick = {
                    if (!isExporting) {
                        isExporting = true
                        dbIoScope.launch {
                            val result = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                try {
                                    val exportDir = java.io.File(context.cacheDir, "exports")
                                    exportDir.mkdirs()
                                    val exportFile = java.io.File(exportDir, "bcs_guru_user_questions.db")
                                    val db = isr.offlineproject.bcsguru.data.QuestionDatabase.getInstance(context)
                                    val count = db.exportUserDb(exportFile.absolutePath)
                                    if (count > 0) {
                                        // Share the exported file
                                        val uri = androidx.core.content.FileProvider.getUriForFile(
                                            context,
                                            "${context.packageName}.provider",
                                            exportFile
                                        )
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "application/octet-stream"
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        val shareChooser = Intent.createChooser(shareIntent, if (isEnglish) "Share Database" else "ডাটাবেজ শেয়ার করুন")
                                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                            context.startActivity(shareChooser)
                                        }
                                    } else if (count == 0) {
                                        showToast(context, "এক্সপোর্ট করার মতো কোনো প্রশ্ন নেই")
                                    } else {
                                        showToast(context, "এক্সপোর্ট ব্যর্থ হয়েছে")
                                    }
                                } catch (e: Exception) {
                                    showToast(context, "এক্সপোর্ট ব্যর্থ: ${e.message}")
                                }
                            }
                            isExporting = false
                        }
                    }
                }
            )

            if (isExporting) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 3.dp,
                            color = amoledAccent(Color(0xFF7C3AED))
                        )
                        Spacer(Modifier.width(16.dp))
                        Text("ডাটাবেজ এক্সপোর্ট করা হচ্ছে...", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }

            // Import user database
            var showImportResult by remember { mutableStateOf<String?>(null) }
            val importLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.GetContent()
            ) { uri: android.net.Uri? ->
                if (uri != null) {
                    dbIoScope.launch {
                        val result = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            try {
                                // Copy the picked file to cache for processing
                                val importDir = java.io.File(context.cacheDir, "imports")
                                importDir.mkdirs()
                                val importFile = java.io.File(importDir, "imported_user_db_${System.currentTimeMillis()}.db")
                                context.contentResolver.openInputStream(uri)?.use { input ->
                                    importFile.outputStream().use { output ->
                                        input.copyTo(output)
                                    }
                                } ?: return@withContext if (isEnglish) "Import failed: could not read the file" else "ইম্পোর্ট ব্যর্থ: ফাইল পড়া যায়নি"

                                val db = isr.offlineproject.bcsguru.data.QuestionDatabase.getInstance(context)
                                val added = db.importUserDb(importFile.absolutePath)

                                // Clean up the temp file
                                importFile.delete()

                                when {
                                    added > 0 -> if (isEnglish) "✅ Success: $added new questions imported" else "✅ সফল: $added টি নতুন প্রশ্ন ইম্পোর্ট হয়েছে"
                                    added == 0 -> if (isEnglish) "ℹ️ No new questions (all already exist)" else "ℹ️ কোনো নতুন প্রশ্ন নেই (সব প্রশ্ন আগেই আছে)"
                                    else -> if (isEnglish) "❌ Import failed: not a valid user database" else "❌ ইম্পোর্ট ব্যর্থ: ফাইলটি সঠিক ব্যবহারকারী ডাটাবেজ নয়"
                                }
                            } catch (e: Exception) {
                                if (isEnglish) "❌ Import failed: ${e.message}" else "❌ ইম্পোর্ট ব্যর্থ: ${e.message}"
                            }
                        }
                        showImportResult = result
                    }
                }
            }

            // Confirm import dialog
            var showImportConfirm by remember { mutableStateOf(false) }

            if (showImportConfirm) {
                AlertDialog(
                    onDismissRequest = { showImportConfirm = false },
                    title = { Text("ডাটাবেজ ইম্পোর্ট") },
                    text = { Text("ব্যবহারকারী ডাটাবেজ ফাইল নির্বাচন করতে ফাইল পিকার খুলবে। ইম্পোর্ট করা প্রশ্নগুলি আপনার বিদ্যমান প্রশ্নের সাথে মার্জ হবে (একই আইডি থাকলে প্রতিস্থাপিত হবে)।") },
                    confirmButton = {
                        TextButton(onClick = {
                            showImportConfirm = false
                            importLauncher.launch("application/octet-stream")
                        }) {
                            Text("ফাইল নির্বাচন", color = MaterialTheme.colorScheme.primary)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showImportConfirm = false }) {
                            Text("বাতিল")
                        }
                    }
                )
            }

            SettingsItem(
                icon = Icons.Default.Download,
                title = t("ডাটাবেজ ইম্পোর্ট করুন"),
                subtitle = t("অন্য ডিভাইস থেকে এক্সপোর্ট করা .db ফাইল ইম্পোর্ট করুন (শুধুমাত্র user_questions টেবিল)"),
                onClick = {
                    showImportConfirm = true
                }
            )

            // Delete user database
            var showDeleteUserDbConfirm by remember { mutableStateOf(false) }

            if (showDeleteUserDbConfirm) {
                AlertDialog(
                    onDismissRequest = { showDeleteUserDbConfirm = false },
                    title = { Text(t("ইউজার ডাটাবেজ মুছে ফেলবেন?")) },
                    text = { Text("শেয়ার করা CSV বা ফাইল থেকে ইম্পোর্ট করা সব প্রশ্ন (user_questions) মুছে যাবে। অ্যাপের মূল ডাটাবেজ অপরিবর্তিত থাকবে।") },
                    confirmButton = {
                        TextButton(onClick = {
                            showDeleteUserDbConfirm = false
                            viewModel.deleteUserSharedDatabase {
                                showToast(context, "ইউজার ডাটাবেজ মুছে ফেলা হয়েছে")
                            }
                        }) {
                            Text("হ্যাঁ, মুছুন", color = MaterialTheme.colorScheme.error)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDeleteUserDbConfirm = false }) {
                            Text("বাতিল")
                        }
                    }
                )
            }

            SettingsItem(
                icon = Icons.Default.DeleteForever,
                title = t("ইউজার ডাটাবেজ মুছে ফেলুন"),
                subtitle = t("শেয়ার করা CSV বা ফাইল থেকে ডাটাবেজে যুক্ত করা সব প্রশ্ন মুছে ফেলুন"),
                onClick = {
                    showDeleteUserDbConfirm = true
                }
            )

            // Import result card
            showImportResult?.let { result ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (result.startsWith("✅")) amoledSurface(Color(0xFFF0FDF4))
                        else if (result.startsWith("ℹ️")) amoledSurface(Color(0xFFFEF9C3))
                        else amoledSurface(Color(0xFFFEF2F2))
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (result.startsWith("✅")) amoledSurface(Color(0xFFBBF7D0))
                        else if (result.startsWith("ℹ️")) amoledSurface(Color(0xFFFEF08A))
                        else amoledSurface(Color(0xFFFECACA))
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (result.startsWith("✅")) Icons.Default.CheckCircle
                            else if (result.startsWith("ℹ️")) Icons.Default.Info
                            else Icons.Default.ErrorOutline,
                            null,
                            tint = if (result.startsWith("✅")) amoledAccent(Color(0xFF059669))
                            else if (result.startsWith("ℹ️")) amoledAccent(Color(0xFFD97706))
                            else amoledAccent(Color(0xFFDC2626)),
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                result,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (result.startsWith("✅")) amoledAccent(Color(0xFF166534))
                                else if (result.startsWith("ℹ️")) amoledAccent(Color(0xFF92400E))
                                else amoledAccent(Color(0xFF991B1B))
                            )
                        }
                    }
                }
                LaunchedEffect(result) {
                    kotlinx.coroutines.delay(5000)
                    showImportResult = null
                }
            }

            // ── Database Update Section ──

            // Current database info — file size, last modified, and schema version
            var dbVersion by remember { mutableIntStateOf(0) }
            LaunchedEffect(Unit) {
                try {
                    val db = isr.offlineproject.bcsguru.data.QuestionDatabase.getInstance(context)
                    dbVersion = db.getUserVersion()
                } catch (_: Exception) {
                    dbVersion = 0
                }
            }

            val dbFileInfo = remember {
                // Use the actual database path managed by SQLiteOpenHelper
                val dbPath = context.getDatabasePath("bcs_guru_questions.db")
                if (dbPath.exists()) {
                    val sizeMb = dbPath.length() / (1024.0 * 1024.0)
                    val lastMod = java.text.SimpleDateFormat("dd-MM-yyyy", java.util.Locale.getDefault())
                        .format(java.util.Date(dbPath.lastModified()))
                    Triple(sizeMb, lastMod, dbPath.length())
                } else {
                    val bundledDb = java.io.File(context.filesDir, "databases/bcs_guru_seeded.db")
                    if (bundledDb.exists()) {
                        val sizeMb = bundledDb.length() / (1024.0 * 1024.0)
                        val lastMod = java.text.SimpleDateFormat("dd-MM-yyyy", java.util.Locale.getDefault())
                            .format(java.util.Date(bundledDb.lastModified()))
                        Triple(sizeMb, lastMod, bundledDb.length())
                    } else {
                        Triple(0.0, "—", 0L)
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = amoledSurface(Color(0xFFF0FDF4))),
                border = BorderStroke(1.dp, amoledSurface(Color(0xFFBBF7D0)))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Storage,
                        null,
                        tint = amoledAccent(Color(0xFF059669)),
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("বর্তমান ডাটাবেজ", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = amoledAccent(Color(0xFF065F46)))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                if (dbFileInfo.first > 0) "${String.format("%.1f", dbFileInfo.first)} MB" else "—",
                                fontSize = 11.sp,
                                color = amoledAccent(Color(0xFF047857))
                            )
                            if (dbVersion > 0) {
                                Text("  •  ", fontSize = 11.sp, color = amoledAccent(Color(0xFF047857)).copy(alpha = 0.5f))
                                Surface(
                                    color = amoledSurface(Color(0xFFD1FAE5)),
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        "v$dbVersion",
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = amoledAccent(Color(0xFF065F46))
                                    )
                                }
                            }
                            Text("  •  সর্বশেষ: ${dbFileInfo.second}", fontSize = 11.sp, color = amoledAccent(Color(0xFF047857)))
                        }
                    }
                }
            }

            // ── Direct download from Proton Drive ──
            SettingsItem(
                icon = Icons.Default.CloudDownload,
                title = t("ডাটাবেজ ডাউনলোড করুন"),
                subtitle = t("Proton Drive থেকে সর্বশেষ প্রশ্ন ডাটাবেজ ডাউনলোড করুন"),
                onClick = {
                    openUrl(
                        context,
                        isr.offlineproject.bcsguru.service.AppUpdateChecker.DATABASE_DOWNLOAD_URL
                    )
                }
            )

            // DB Update state
            val dbScope = rememberCoroutineScope()
            var dbUpdateState by remember { mutableStateOf<DbUpdateUiState>(DbUpdateUiState.Idle) }

            when (val dbState = dbUpdateState) {
                is DbUpdateUiState.Idle -> {
                    SettingsItem(
                        icon = Icons.Default.Search,
                        title = t("ডাটাবেজ আপডেট চেক করুন"),
                        subtitle = t("GitHub থেকে স্বয়ংক্রিয় আপডেট চেক করুন (ইন্টারনেট প্রয়োজন)"),
                        onClick = {
                            dbUpdateState = DbUpdateUiState.Checking
                            dbScope.launch {
                                val checker = isr.offlineproject.bcsguru.service.AppUpdateChecker(context)
                                val manifest = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                    checker.checkForDbUpdates()
                                }
                                if (manifest != null && manifest.downloadUrl.isNotBlank()) {
                                    // Show Available any time we get a manifest (user decides)
                                    dbUpdateState = DbUpdateUiState.Available(
                                        versionName = manifest.versionName,
                                        downloadUrl = manifest.downloadUrl,
                                        sizeMb = manifest.downloadSizeMb,
                                        notes = manifest.releaseNotes
                                    )
                                } else {
                                    dbUpdateState = DbUpdateUiState.UpToDate
                                }
                            }
                        }
                    )
                }
                is DbUpdateUiState.Checking -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White))
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 3.dp,
                                color = amoledAccent(Color(0xFF059669))
                            )
                            Spacer(Modifier.width(16.dp))
                            Column {
                                Text("ডাটাবেজ আপডেট চেক হচ্ছে...", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(t("অনুগ্রহ করে অপেক্ষা করুন"), fontSize = 11.sp, color = Color.Gray)
                            }
                        }
                    }
                }
                is DbUpdateUiState.UpToDate -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color(0xFFF0FDF4))),
                        border = BorderStroke(1.dp, amoledSurface(Color(0xFFBBF7D0)))
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.CheckCircle, null, tint = amoledAccent(Color(0xFF059669)), modifier = Modifier.size(24.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("ডাটাবেজ সর্বশেষ", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = amoledAccent(Color(0xFF166534)))
                                Text("${String.format("%.1f", dbFileInfo.first)} MB — নতুন কোনো আপডেট নেই", fontSize = 11.sp, color = amoledAccent(Color(0xFF047857)))
                            }
                        }
                    }
                    LaunchedEffect(Unit) {
                        kotlinx.coroutines.delay(3000)
                        dbUpdateState = DbUpdateUiState.Idle
                    }
                }
                is DbUpdateUiState.Available -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color(0xFFF0FDF4))),
                        border = BorderStroke(1.dp, amoledSurface(Color(0xFFBBF7D0)))
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.NewReleases, null, tint = amoledAccent(Color(0xFF059669)), modifier = Modifier.size(28.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("📦 নতুন ডাটাবেজ", fontWeight = FontWeight.Black, fontSize = 16.sp, color = amoledAccent(Color(0xFF166534)))
                                    Text("v${dbState.versionName}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = amoledAccent(Color(0xFF059669)))
                                }
                                if (dbState.sizeMb > 0) {
                                    Surface(color = amoledSurface(Color(0xFFD1FAE5)), shape = RoundedCornerShape(8.dp)) {
                                        Text(
                                            "${String.format("%.0f", dbState.sizeMb)} MB",
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = amoledAccent(Color(0xFF166534))
                                        )
                                    }
                                }
                            }
                            if (dbState.notes.isNotBlank()) {
                                Spacer(Modifier.height(10.dp))
                                HorizontalDivider(
 color = amoledDivider(Color(0xFFD1FAE5)).copy(alpha = 0.5f))
                                Spacer(Modifier.height(8.dp))
                                Text(dbState.notes, fontSize = 12.sp, color = amoledAccent(Color(0xFF047857)), lineHeight = 18.sp)
                            }
                            Spacer(Modifier.height(14.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        dbUpdateState = DbUpdateUiState.Downloading(progress = 0f)
                                        dbScope.launch {
                                            val checker = isr.offlineproject.bcsguru.service.AppUpdateChecker(context)
                                            // Phase 1: Download
                                            val file = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                                checker.downloadDatabase(dbState.downloadUrl) { current, total ->
                                                    if (total > 0) {
                                                        val pct = current.toFloat() / total.toFloat()
                                                        dbScope.launch {
                                                            dbUpdateState = DbUpdateUiState.Downloading(progress = pct)
                                                        }
                                                    }
                                                }
                                            }
                                            if (file == null || !file.exists()) {
                                                dbUpdateState = DbUpdateUiState.Error(if (isEnglish) "Download failed" else "ডাউনলোড ব্যর্থ হয়েছে")
                                                return@launch
                                            }
                                            // Phase 2: Live merge (no restart needed!)
                                            dbUpdateState = DbUpdateUiState.Merging
                                            val added = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                                val db = isr.offlineproject.bcsguru.data.QuestionDatabase.getInstance(context)
                                                db.mergeFromDownloadedDb(file.absolutePath)
                                            }
                                            // Clean up the downloaded file
                                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                                file.delete()
                                            }
                                            if (added < 0) {
                                                dbUpdateState = DbUpdateUiState.Error(if (isEnglish) "Merge failed: databases do not match" else "মার্জ ব্যর্থ: ডাটাবেস মিলছে না")
                                            } else if (added == 0) {
                                                dbUpdateState = DbUpdateUiState.UpToDate  // no new questions
                                            } else {
                                                dbUpdateState = DbUpdateUiState.Downloaded(
                                                    versionName = dbState.versionName,
                                                    addedCount = added
                                                )
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = amoledAccent(Color(0xFF059669))),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Icon(Icons.Default.CloudDownload, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("ডাউনলোড ও মার্জ", fontSize = 13.sp)
                                }
                                OutlinedButton(
                                    onClick = { dbUpdateState = DbUpdateUiState.Idle },
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("পরে", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
                is DbUpdateUiState.Downloading -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White))
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.CloudDownload,
                                null,
                                tint = amoledAccent(Color(0xFF059669)),
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("ডাটাবেজ ডাউনলোড হচ্ছে...", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Spacer(Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { dbState.progress.coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                    color = amoledAccent(Color(0xFF059669)),
                                    trackColor = amoledSurface(Color(0xFFD1FAE5))
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "${(dbState.progress * 100).toInt()}%",
                                    fontSize = 10.sp,
                                    color = Color.Gray,
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.End
                                )
                            }
                        }
                    }
                }
                is DbUpdateUiState.Merging -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color(0xFFF0FDF4))),
                        border = BorderStroke(1.dp, amoledSurface(Color(0xFFBBF7D0)))
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 3.dp,
                                color = amoledAccent(Color(0xFF059669))
                            )
                            Spacer(Modifier.width(16.dp))
                            Column {
                                Text("ডাটা মার্জ করা হচ্ছে...", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = amoledAccent(Color(0xFF065F46)))
                                Text("নতুন প্রশ্ন ডাটাবেজে যুক্ত হচ্ছে (রিস্টার্ট লাগবে না)", fontSize = 11.sp, color = amoledAccent(Color(0xFF047857)))
                            }
                        }
                    }
                }
                is DbUpdateUiState.Downloaded -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color(0xFFF0FDF4))),
                        border = BorderStroke(1.dp, amoledSurface(Color(0xFFBBF7D0)))
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CheckCircle, null, tint = amoledAccent(Color(0xFF059669)), modifier = Modifier.size(24.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(t("✅ ডাটাবেজ আপডেট সম্পন্ন!"), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = amoledAccent(Color(0xFF166534)))
                                    Text(
                                        if (isEnglish) "v${dbState.versionName} — ${dbState.addedCount} new questions added. No restart needed." else "v${dbState.versionName} — ${dbState.addedCount}টি নতুন প্রশ্ন যুক্ত হয়েছে। কোনো রিস্টার্ট লাগবে না।",
                                        fontSize = 11.sp,
                                        color = amoledAccent(Color(0xFF047857))
                                    )
                                }
                            }
                        }
                    }
                    LaunchedEffect(Unit) {
                        kotlinx.coroutines.delay(6000)
                        dbUpdateState = DbUpdateUiState.Idle
                    }
                }
                is DbUpdateUiState.Error -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color(0xFFFEF2F2))),
                        border = BorderStroke(1.dp, amoledSurface(Color(0xFFFECACA)))
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.ErrorOutline, null, tint = amoledAccent(Color(0xFFDC2626)), modifier = Modifier.size(24.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("ডাটাবেজ আপডেট ব্যর্থ", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = amoledAccent(Color(0xFF991B1B)))
                                    Text(dbState.message, fontSize = 11.sp, color = amoledAccent(Color(0xFF7F1D1D)))
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { dbUpdateState = DbUpdateUiState.Idle },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = amoledAccent(Color(0xFFDC2626)))
                                ) {
                                    Text("পুনরায় চেষ্টা", fontSize = 12.sp)
                                }
                                TextButton(
                                    onClick = { dbUpdateState = DbUpdateUiState.Idle },
                                    colors = ButtonDefaults.textButtonColors(contentColor = Color.Gray)
                                ) {
                                    Text("বাদ দিন", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
            }

            // ── Category: ইউটিউব ──
            SettingsCategory(
                icon = Icons.Default.PlayCircle,
                title = t("ইউটিউব"),
                subtitle = t("পছন্দের চ্যানেল ও ভিডিও সার্চ কাস্টমাইজেশন"),
                contentColor = amoledAccent(Color(0xFFDC2626))
            ) {
                // ── Preferred Channels Card with long-press delete ──
                var showChannelDialog by remember { mutableStateOf(false) }
                var channelToDelete by remember { mutableStateOf<String?>(null) }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
                    onClick = { showChannelDialog = true }
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.PersonSearch,
                                null,
                                tint = amoledAccent(Color(0xFFDC2626)),
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    t("পছন্দের চ্যানেল"),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                            Icon(Icons.Default.Add, null, tint = amoledAccent(Color(0xFFDC2626)), modifier = Modifier.size(20.dp))
                        }

                        Spacer(Modifier.height(8.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    t("ভিডিও সার্চে চ্যানেল প্রায়োরিটি"),
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    t("ইউটিউব সার্চের আগে চ্যানেলের নাম যুক্ত করে চ্যানেলটিকে প্রাধান্য দেবে"),
                                    fontSize = 11.sp,
                                    color = Color.Gray
                                )
                            }
                            Switch(
                                checked = uiState.userSettings.youtubeChannelPrefixEnabled,
                                onCheckedChange = {
                                    viewModel.updateSettings(
                                        uiState.userSettings.copy(youtubeChannelPrefixEnabled = it)
                                    )
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = amoledAccent(Color(0xFFDC2626))
                                )
                            )
                        }

                        Spacer(Modifier.height(8.dp))

                        if (uiState.userSettings.preferredYouTubeChannels.isEmpty()) {
                            Text(
                                "কোনো চ্যানেল সেট করা নেই — ভিডিও সার্চে চ্যানেল নাম যুক্ত হবে",
                                color = Color.Gray,
                                fontSize = 11.sp
                            )
                        } else {
                            // ── Drag-to-reorder channel list ──
                            val channels = uiState.userSettings.preferredYouTubeChannels
                            var displayChannels by remember { mutableStateOf(channels) }
                            var draggedIndex by remember { mutableIntStateOf(-1) }
                            var dragOffset by remember { mutableFloatStateOf(0f) }

                            // Sync with ViewModel state when NOT dragging
                            LaunchedEffect(channels, draggedIndex) {
                                if (draggedIndex == -1) displayChannels = channels
                            }

                            // Measure each row's total height (drag-swap threshold)
                            val rowHeights = remember { mutableMapOf<Int, Float>() }

                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.animateContentSize(tween(200))
                            ) {
                                displayChannels.forEachIndexed { index, channel ->
                                    val isDragging = index == draggedIndex

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .onGloballyPositioned { coords ->
                                                rowHeights[index] = coords.size.height.toFloat()
                                            }
                                            .graphicsLayer {
                                                if (isDragging) {
                                                    translationY = dragOffset
                                                    scaleX = 1.03f
                                                    scaleY = 1.03f
                                                    alpha = 0.92f
                                                    shadowElevation = 6f
                                                } else {
                                                    translationY = 0f
                                                }
                                            }
                                    ) {
                                        // ── Drag handle ──
                                        Icon(
                                            Icons.Default.DragIndicator,
                                            contentDescription = t("পুনর্বিন্যাস করতে টেনে আনুন"),
                                            tint = amoledAccent(Color(0xFFDC2626)).copy(alpha = 0.45f),
                                            modifier = Modifier
                                                .size(22.dp)
                                                .pointerInput(Unit) {
                                                    detectDragGesturesAfterLongPress(
                                                        onDragStart = {
                                                            draggedIndex = index
                                                            dragOffset = 0f
                                                        },
                                                        onDrag = { change, dragAmount ->
                                                            change.consume()
                                                            dragOffset += dragAmount.y

                                                            // Swap when dragged past halfway of neighbour
                                                            val height = rowHeights[index] ?: return@detectDragGesturesAfterLongPress
                                                            if (kotlin.math.abs(dragOffset) > height * 0.6f) {
                                                                val dir = if (dragOffset > 0) 1 else -1
                                                                val swapTarget = index + dir
                                                                if (swapTarget in displayChannels.indices) {
                                                                    val list = displayChannels.toMutableList()
                                                                    val removed = list.removeAt(index)
                                                                    list.add(swapTarget, removed)
                                                                    displayChannels = list
                                                                    draggedIndex = swapTarget
                                                                    dragOffset = 0f
                                                                    // Heights are updated automatically by onGloballyPositioned
                                                                }
                                                            }
                                                        },
                                                        onDragEnd = {
                                                            draggedIndex = -1
                                                            dragOffset = 0f
                                                            if (displayChannels != channels) {
                                                                viewModel.updateSettings(
                                                                    uiState.userSettings.copy(
                                                                        preferredYouTubeChannels = displayChannels
                                                                    )
                                                                )
                                                            }
                                                        },
                                                        onDragCancel = {
                                                            draggedIndex = -1
                                                            dragOffset = 0f
                                                            displayChannels = channels
                                                        }
                                                    )
                                                }
                                        )

                                        Spacer(Modifier.width(10.dp))

                                        // Channel name with active priority indicator
                                        val isDefault = channel == (uiState.userSettings.selectedYouTubeChannel ?: channels.firstOrNull())
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable {
                                                    viewModel.updateSettings(
                                                        uiState.userSettings.copy(selectedYouTubeChannel = channel)
                                                    )
                                                },
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                channel,
                                                fontSize = 14.sp,
                                                fontWeight = if (isDefault) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isDragging) amoledAccent(Color(0xFFDC2626)) else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (isDefault && uiState.userSettings.youtubeChannelPrefixEnabled) {
                                                Spacer(Modifier.width(6.dp))
                                                Surface(
                                                    color = amoledAccent(Color(0xFFDC2626)).copy(alpha = 0.12f),
                                                    shape = RoundedCornerShape(6.dp)
                                                ) {
                                                    Text(
                                                        t("সক্রিয় প্রায়োরিটি"),
                                                        fontSize = 10.sp,
                                                        color = amoledAccent(Color(0xFFDC2626)),
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }

                                        // Small X button to delete
                                        IconButton(
                                            onClick = { channelToDelete = channel },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Close,
                                                null,
                                                tint = amoledAccent(Color(0xFFDC2626)).copy(alpha = 0.5f),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        // Add/Change button
                        OutlinedButton(
                            onClick = { showChannelDialog = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = amoledAccent(Color(0xFFDC2626))
                            ),
                            border = BorderStroke(1.dp, amoledSurface(Color(0xFFFECACA)))
                        ) {
                            Icon(
                                Icons.Default.Add,
                                null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (uiState.userSettings.preferredYouTubeChannels.isEmpty()) t("চ্যানেল যোগ করুন") else t("আরও চ্যানেল যোগ করুন"),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        // ── Test button — only when channels exist ──
                        if (uiState.userSettings.preferredYouTubeChannels.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            OutlinedButton(
                                onClick = { viewModel.navigateToVideoWithTestQuery() },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = amoledAccent(Color(0xFFDC2626))
                                ),
                                border = BorderStroke(1.dp, amoledSurface(Color(0xFFFECACA)))
                            ) {
                                Icon(
                                    Icons.Default.PlayArrow,
                                    null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    t("পরীক্ষা করুন — ভিডিও ট্যাবে সার্চ দেখুন"),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                // ── Channel delete confirmation ──
                channelToDelete?.let { target ->
                    AlertDialog(
                        onDismissRequest = { channelToDelete = null },
                        icon = {
                            Icon(
                                Icons.Default.DeleteForever,
                                contentDescription = null,
                                tint = amoledAccent(Color(0xFFDC2626)),
                                modifier = Modifier.size(24.dp)
                            )
                        },
                        title = { Text(t("চ্যানেল সরান"), fontWeight = FontWeight.Bold) },
                        text = {
                            Text(
                                if (isEnglish) "Remove \"$target\" from your preferred list?" else "\"$target\" চ্যানেলটিকে পছন্দের তালিকা থেকে সরাতে চান?",
                                fontSize = 13.sp,
                                lineHeight = 20.sp
                            )
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    val updated = uiState.userSettings.preferredYouTubeChannels.toMutableList()
                                    updated.remove(target)
                                    viewModel.updateSettings(uiState.userSettings.copy(preferredYouTubeChannels = updated))
                                    channelToDelete = null
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = amoledAccent(Color(0xFFDC2626))),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("সরান", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { channelToDelete = null }) {
                                Text("বাতিল", color = Color.Gray)
                            }
                        },
                        shape = RoundedCornerShape(16.dp)
                    )
                }

                if (showChannelDialog) {
                    ChannelSettingsDialog(
                        channels = uiState.userSettings.preferredYouTubeChannels.toMutableList(),
                        onSave = { updatedChannels ->
                            viewModel.updateSettings(uiState.userSettings.copy(preferredYouTubeChannels = updatedChannels))
                            showChannelDialog = false
                        },
                        onDismiss = { showChannelDialog = false }
                    )
                }
            }

            // ── Category: অ্যাপ ও লিংক ──
            SettingsCategory(
                icon = Icons.Default.Info,
                title = t("অ্যাপ ও লিংক"),
                subtitle = t("লাইসেন্স, সোর্স কোড ও যোগাযোগ"),
                contentColor = amoledAccent(Color(0xFF8B5E3C))
            ) {
                // App version — Android-style hidden developer settings: tap it
                // 7 times to reveal the Developer Options section at the bottom.
                val devUnlocked = uiState.userSettings.developerOptionsUnlocked
                SettingsItem(
                    icon = Icons.Default.Info,
                    title = t("অ্যাপ সংস্করণ"),
                    subtitle = if (devUnlocked) {
                        "v${viewModel.getInstalledVersionName(context)}"
                    } else {
                        val remaining = 7 - versionTaps
                        if (remaining in 1 until 7)
                            "v${viewModel.getInstalledVersionName(context)} · $remaining${t(" টি ট্যাপ বাকি")}"
                        else
                            "v${viewModel.getInstalledVersionName(context)}"
                    },
                    onClick = {
                        if (devUnlocked) {
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    if (isEnglish) "Developer options already unlocked"
                                    else "ডেভেলপার অপশন ইতোমধ্যে আনলক করা আছে"
                                )
                            }
                        } else {
                            versionTaps++
                            if (versionTaps >= 7) {
                                viewModel.updateSettings(
                                    uiState.userSettings.copy(developerOptionsUnlocked = true)
                                )
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        if (isEnglish) "Developer options unlocked"
                                        else "ডেভেলপার অপশন আনলক হয়েছে"
                                    )
                                }
                            }
                        }
                    }
                )
                SettingsItem(
                    icon = Icons.Default.Info,
                    title = t("অ্যাপ সম্পর্কে"),
                    subtitle = t("ভার্সন ১.০.৬ — সম্পূর্ণ অফলাইন, টেলিমেট্রি-মুক্ত, ওপেন সোর্স (GPL v3)"),
                    onClick = { openUrl(context, "https://github.com/isr-offline/BCS-Guru") }
                )
                SettingsItem(
                    icon = Icons.Default.Description,
                    title = t("লাইসেন্স"),
                    subtitle = if (isEnglish)
                        "App: GNU GPL v3.0 · Bundled Database: Copyright © isroffline"
                    else
                        "অ্যাপ: GNU GPL v3.0 · প্রি-সিডেড ডাটাবেজ: Copyright © isroffline",
                    onClick = { openUrl(context, "https://www.gnu.org/licenses/gpl-3.0.html") }
                )
                SettingsItem(
                    icon = Icons.Default.PrivacyTip,
                    title = t("গোপনীয়তা নীতি"),
                    subtitle = t("Privacy Policy — কোনো ডাটা সংগ্রহ করা হয় না, সম্পূর্ণ অফলাইন"),
                    onClick = { openUrl(context, "https://github.com/isr-offline/BCS-Guru#privacy-policy") }
                )
                var showEulaDialog by remember { mutableStateOf(false) }
                SettingsItem(
                    icon = Icons.Default.Gavel,
                    title = if (isEnglish) "End User License Agreement (EULA)" else "ব্যবহারকারীর লাইসেন্স চুক্তি (EULA)",
                    subtitle = if (isEnglish)
                        "Terms of use, offline license & educational disclaimer"
                    else
                        "ব্যবহারের শর্তাবলী, অফলাইন লাইসেন্স ও শিক্ষামূলক নীতিমালা",
                    onClick = { showEulaDialog = true }
                )
                if (showEulaDialog) {
                    EulaDialog(
                        isEnglish = isEnglish,
                        onDismiss = { showEulaDialog = false }
                    )
                }
                SettingsItem(
                    icon = Icons.Default.Code,
                    title = t("সোর্স কোড"),
                    subtitle = t("github.com/isr-offline/BCS-Guru — কোড দেখুন ও কন্ট্রিবিউট করুন"),
                    onClick = { openUrl(context, "https://github.com/isr-offline/BCS-Guru") }
                )
                SettingsItem(
                    icon = Icons.Default.NewReleases,
                    title = t("রিলিজ ও আপডেট"),
                    subtitle = t("সর্বশেষ সংস্করণ ও রিলিজ নোট দেখুন"),
                    onClick = { openUrl(context, "https://github.com/isr-offline/BCS-Guru/releases") }
                )
            }

            Text("☕ Buy Me a Coffee", fontWeight = FontWeight.Bold, color = amoledAccent(Color(0xFF8B5E3C)), fontSize = 12.sp)

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = amoledSurface(Color(0xFFFEF3E7))),
                border = BorderStroke(1.dp, amoledSurface(Color(0xFFFDE5C8)))
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.FreeBreakfast,
                            null,
                            tint = amoledAccent(Color(0xFF8B5E3C)),
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(t("আমাকে এক কাপ চা খাওয়ান"), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = amoledText(Color(0xFF5C3A1E)))
                            Text(uiState.userSettings.getBuyMeACoffeeText(), fontSize = 11.sp, color = amoledAccent(Color(0xFF8B5E3C)))
                        }
                    }
                    Text(uiState.userSettings.getContactPromptText(), fontSize = 12.sp, color = amoledAccent(Color(0xFF92400E)))
                    Spacer(Modifier.height(8.dp))



                    // Contact Project
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable { openEmail(context, uiState.userSettings.contactProjectEmail) },
                        shape = RoundedCornerShape(8.dp),
                        color = amoledSurface(Color(0xFFFFEDD5))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Forum,
                                null,
                                modifier = Modifier.size(18.dp),
                                tint = amoledAccent(Color(0xFF92400E))
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(uiState.userSettings.getContactProjectLabel(), fontWeight = FontWeight.Bold, fontSize = 13.sp, color = amoledAccent(Color(0xFF7C2D12)))
                                Text(uiState.userSettings.contactProjectEmail, fontSize = 11.sp, color = amoledAccent(Color(0xFF92400E)))
                            }
                            Icon(
                                Icons.Default.Email,
                                null,
                                modifier = Modifier.size(14.dp),
                                tint = amoledAccent(Color(0xFF92400E)).copy(alpha = 0.6f)
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))

                    // GitHub link
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable { openUrl(context, "https://github.com/isr-offline") },
                        shape = RoundedCornerShape(8.dp),
                        color = amoledSurface(Color(0xFFFFEDD5))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Code,
                                null,
                                modifier = Modifier.size(18.dp),
                                tint = amoledAccent(Color(0xFF92400E))
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("GitHub", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = amoledAccent(Color(0xFF7C2D12)))
                                Text("github.com/isr-offline", fontSize = 11.sp, color = amoledAccent(Color(0xFF92400E)))
                            }
                            Icon(
                                Icons.AutoMirrored.Filled.OpenInNew,
                                null,
                                modifier = Modifier.size(14.dp),
                                tint = amoledAccent(Color(0xFF92400E)).copy(alpha = 0.6f)
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { openUrl(context, "https://github.com/isr-offline/BCS-Guru") },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = amoledAccent(Color(0xFF8B5E3C))),
                            border = BorderStroke(1.dp, amoledAccent(Color(0xFF8B5E3C)).copy(alpha = 0.4f))
                        ) {
                            Icon(Icons.Default.Star, null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(t("GitHub-এ স্টার দিন"), fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                val body = java.net.URLEncoder.encode(
                                    (if (isEnglish) "## Bug / Suggestion\n\n" +
                                        "**App Version:** ${viewModel.getInstalledVersionName(context)}\n" +
                                        "**Device:** ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}\n" +
                                        "**Android:** ${android.os.Build.VERSION.RELEASE}\n\n" +
                                        "### Issue / Idea\n\n" +
                                        "_Write in detail..._\n"
                                    else "## বাগ / পরামর্শ\n\n" +
                                        "**অ্যাপ ভার্সন:** ${viewModel.getInstalledVersionName(context)}\n" +
                                        "**ডিভাইস:** ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}\n" +
                                        "**Android:** ${android.os.Build.VERSION.RELEASE}\n\n" +
                                        "### সমস্যা / আইডিয়া\n\n" +
                                        "_বিস্তারিত লিখুন..._\n"),
                                    "UTF-8"
                                )
                                openUrl(context, "https://github.com/isr-offline/BCS-Guru/issues/new?body=$body")
                            },
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Flag, null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (uiState.userSettings.language == "English") "Report Issue" else t("রিপোর্ট ইস্যু"), fontSize = 11.sp)
                        }
                    }
                }
            }

            // ── Category: ডেভেলপার অপশন ──
            // Hidden developer settings (Android-style): only visible after the
            // user taps the app version row in "অ্যাপ ও লিংক" 7 times. Amber
            // tint + warning border signal "for debugging only".
            if (uiState.userSettings.developerOptionsUnlocked) {
                SettingsCategory(
                    icon = Icons.Default.Build,
                    title = if (isEnglish) "Developer Options" else "ডেভেলপার অপশন",
                    subtitle = if (isEnglish)
                        "Debugging & testing features — not meant for regular use"
                    else
                        "ডিবাগিং ও পরীক্ষার ফিচার — সাধারণ ব্যবহারের জন্য নয়",
                    defaultExpanded = false,
                    warning = true,
                    contentColor = amoledAccent(Color(0xFFB45309)),
                    badge = if (uiState.userSettings.hasActiveDeveloperOptions())
                        (if (isEnglish) "ON" else "চালু")
                    else null
                ) {
                    // ── Switch Developer Options OFF ──
                    SettingsItem(
                        icon = Icons.Default.DeveloperMode,
                        title = if (isEnglish) "Developer Mode" else "ডেভেলপার মোড",
                        subtitle = if (isEnglish)
                            "Turn off to hide developer options & metadata"
                        else
                            "ডেভেলপার অপশন ও মেটাডেটা লুকাতে এটি বন্ধ করুন",
                        action = {
                            Switch(
                                checked = uiState.userSettings.developerOptionsUnlocked,
                                onCheckedChange = { enabled ->
                                    if (!enabled) {
                                        viewModel.updateSettings(
                                            uiState.userSettings
                                                .resetDeveloperOptions()
                                                .copy(developerOptionsUnlocked = false)
                                        )
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                if (isEnglish) "Developer options turned off" else "ডেভেলপার অপশন বন্ধ করা হয়েছে"
                                            )
                                        }
                                    }
                                }
                            )
                        }
                    )

                    // ── Copy explanation button ──
                    SettingsItem(
                        icon = Icons.Default.CopyAll,
                        title = if (isEnglish) "Copy explanation button" else "ব্যাখ্যা কপি বাটন",
                        subtitle = if (isEnglish)
                            "Show the copy button next to explanation texts (default: off)"
                        else
                            "ব্যাখ্যার পাশে কপি বাটন দেখান (ডিফল্ট: বন্ধ)",
                        action = {
                            Switch(
                                checked = uiState.userSettings.showCopyExplanation,
                                onCheckedChange = {
                                    viewModel.updateSettings(uiState.userSettings.copy(showCopyExplanation = it))
                                }
                            )
                        }
                    )

                // ── Network kill switch: block every in-app network path ──
                SettingsItem(
                    icon = Icons.Default.WifiOff,
                    title = if (isEnglish) "Network kill switch" else "নেটওয়ার্ক কিল সুইচ",
                    subtitle = if (isEnglish)
                        "Fully disconnect the app from the internet (default: off)"
                    else
                        "অ্যাপটি ইন্টারনেট থেকে সম্পূর্ণ বিচ্ছিন্ন করুন (ডিফল্ট: বন্ধ)",
                    action = {
                        Switch(
                            checked = uiState.userSettings.networkKillSwitch,
                            onCheckedChange = {
                                viewModel.updateSettings(uiState.userSettings.copy(networkKillSwitch = it))
                            }
                        )
                    }
                )

                // ── Reset all developer toggles (one tap) ──
                SettingsItem(
                    icon = Icons.Default.RestartAlt,
                    title = if (isEnglish) "Reset Developer Options" else "ডেভেলপার অপশন রিসেট করুন",
                        subtitle = if (isEnglish)
                            "Turn all developer toggles off in one tap"
                        else
                            "এক ট্যাপেই সব ডেভেলপার সুইচ বন্ধ করুন",
                        onClick = {
                            viewModel.updateSettings(uiState.userSettings.resetDeveloperOptions())
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    if (isEnglish) "Developer options reset" else "ডেভেলপার অপশন রিসেট করা হয়েছে"
                                )
                            }
                        }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // ═══ What's New / Changelog Dialog ═══
            val changelogState by viewModel.changelogState.collectAsState()
            val changelog = changelogState
            if (changelog != null) {
                WhatsNewDialog(
                    releaseNotes = changelog.releaseNotes,
                    latestVersionName = changelog.latestVersionName,
                    onInstall = { viewModel.installPendingUpdate(context) },
                    onDismiss = { viewModel.dismissChangelog() }
                )
            }
            
            Spacer(Modifier.weight(1f))
            
            Text(
                "Made with ❤️ in Bangladesh",
                modifier = Modifier.fillMaxWidth(),
                color = Color.LightGray,
                fontSize = 11.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Text(
                t("যোগাযোগ: isroffline@proton.me"),
                modifier = Modifier.fillMaxWidth(),
                color = Color.LightGray,
                fontSize = 10.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

@Composable
fun SettingsItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    action: @Composable (() -> Unit)? = null,
    onClick: () -> Unit = {}
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Icon + text + chevron area — clickable (won't fire when action is tapped)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onClick),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                    }
                    // Chevron inside clickable area (only when there's no action)
                    if (action == null) {
                        Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }

            // Action slot — always outside the clickable Box (no click propagation)
            if (action != null) {
                action()
            }
        }
    }
}

@Composable
fun SmartRoutineSlotList(viewModel: QuestionViewModel, settings: isr.offlineproject.bcsguru.model.UserSettings) {
    val context = LocalContext.current
    
    SmartRoutineScheduler.allSlots.forEach { slot ->
        val isEnabled = settings.enabledNotificationSlots.contains(slot.slotId)
        val customSlotTime = settings.customSlotHours[slot.slotId]
        val displayHour = customSlotTime?.hour ?: slot.defaultHour
        val displayMinute = customSlotTime?.minute ?: slot.defaultMinute
        val timeDisplay = String.format("%02d:%02d", displayHour, displayMinute)

        val slotEmoji = when (slot.slotId) {
            0 -> "🌅"
            1 -> "☀️"
            2 -> "🌤️"
            3 -> "🌆"
            4 -> "🌙"
            5 -> "📅"
            else -> "🔔"
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (isEnabled)
                    MaterialTheme.colorScheme.surfaceContainerLow
                else
                    MaterialTheme.colorScheme.surfaceContainerLowest
            ),
            border = if (isEnabled)
                androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
            else null
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Toggle
                Switch(
                    checked = isEnabled,
                    onCheckedChange = { enabled ->
                        val newSlots = if (enabled) {
                            settings.enabledNotificationSlots + slot.slotId
                        } else {
                            settings.enabledNotificationSlots - slot.slotId
                        }
                        val updated = settings.copy(enabledNotificationSlots = newSlots)
                        viewModel.updateSettings(updated)
                        viewModel.setupSmartRoutine()
                    },
                    modifier = Modifier.padding(end = 8.dp)
                )

                // Slot info
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("$slotEmoji ", fontSize = 14.sp)
                        Text(slot.label, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    Text(
                        if (isEnabled) "$timeDisplay — ${slotLabel(slot.messageCategory, settings.language == "English")}"
                        else (if (settings.language == "English") "Off" else "বন্ধ"),
                        fontSize = 11.sp,
                        color = if (isEnabled) amoledAccent(Color(0xFF6366F1)) else Color.Gray
                    )
                }

                // Time picker button
                if (isEnabled) {
                    TextButton(
                        onClick = {
                            TimePickerDialog(
                                context,
                                { _, hour, minute ->
                                    val newCustomHours = settings.customSlotHours.toMutableMap()
                                    newCustomHours[slot.slotId] = isr.offlineproject.bcsguru.model.SlotTime(hour, minute)
                                    val updated = settings.copy(customSlotHours = newCustomHours)
                                    viewModel.updateSettings(updated)
                                    viewModel.setupSmartRoutine()
                                },
                                displayHour,
                                displayMinute,
                                false
                            ).show()
                        }
                    ) {
                        Text("সময়", fontSize = 11.sp, color = amoledAccent(Color(0xFF6366F1)))
                    }
                }
            }
        }
    }

    // Reset all button
    TextButton(
        onClick = {
            val resetSettings = settings.copy(
                enabledNotificationSlots = setOf(0, 1, 2, 3, 5),
                customSlotHours = emptyMap()
            )
            viewModel.updateSettings(resetSettings)
            viewModel.setupSmartRoutine()
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("ডিফল্ট রুটিন রিসেট করুন", color = amoledAccent(Color(0xFF6366F1)), fontSize = 12.sp)
    }
}

/**
 * Dialog for editing the BCS Model Test question distribution per subject.
 * Users can adjust the number of questions per subject to match current syllabus.
 */
@Composable
fun QuestionDistributionEditorDialog(
    currentDistribution: MutableMap<String, Int>,
    onSave: (Map<String, Int>) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    // Use immutable Map<String, Int> for Compose state — MutableMap's in-place
    // mutations are invisible to the state system because HashMap.equals() uses
    // structural equality (same entries == unchanged), so edited = HashMap(edited)
    // never triggers recomposition. Using Map + the + operator guarantees a new
    // object on every edit.
    // Canonicalize saved keys (old spellings like "English Language and Literature",
    // "আন্তজার্তিক", "সু-শাসন") onto the canonical syllabus keys so duplicate rows never
    // render and every subject matches cleanly on save.
    var edited by remember {
        mutableStateOf(isr.offlineproject.bcsguru.model.canonicalizeDistribution(currentDistribution))
    }
    var showResetConfirm by remember { mutableStateOf(false) }

    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .wrapContentHeight(),
            shape = RoundedCornerShape(24.dp),
            elevation = CardDefaults.cardElevation(8.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Header
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Tune, null, tint = amoledAccent(Color(0xFF6366F1)), modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(12.dp))
                    Text(t("প্রশ্ন বন্টন কাস্টমাইজ"), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, "Close")
                    }
                }
                Text("সিলেবাস পরিবর্তন অনুযায়ী প্রতিটি বিষয়ের প্রশ্ন সংখ্যা নির্ধারণ করুন", fontSize = 11.sp, color = Color.Gray)

                HorizontalDivider(Modifier.padding(vertical = 8.dp))

                // Scrollable list of subject count editors
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Merge the default subjects (in canonical order) with any extra keys
                    // the user may have saved from an older version, so EVERY subject always
                    // renders and stays editable — a saved map with unknown/renamed keys must
                    // never silently drop rows (which made the editor look "broken").
                    val defaultSubjects = isr.offlineproject.bcsguru.model.defaultQuestionDistribution.keys.toList()
                    val savedSubjects = edited.keys.toList()
                    val orderedSubjects = defaultSubjects + savedSubjects.filter { it !in defaultSubjects }
                    orderedSubjects.forEach { subject ->
                        val count = edited[subject]
                            ?: isr.offlineproject.bcsguru.model.defaultQuestionDistribution[subject]
                            ?: return@forEach
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Short label: extract the Bengali name after the number prefix
                            val shortName = subject.replace(Regex("^[০-৯0-9]+\\.\\s*"), "")
                            Text(
                                shortName,
                                modifier = Modifier.weight(1f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 2
                            )
                            // Decrement button (tap: -1, hold: rapid -5)
                            // Reads the LATEST edited value inside the handler so a long-press
                            // repeat actually accumulates (-5 each tick) instead of re-applying
                            // a stale count captured at composition time.
                            AdjustButton(
                                isIncrement = false,
                                currentValue = count,
                                onDelta = { delta ->
                                    val current = edited[subject] ?: 0
                                    if (current - delta >= 0) {
                                        edited = edited + (subject to (current - delta))
                                    }
                                }
                            )
                            // Count display
                            Surface(
                                color = amoledSurface(Color(0xFFEEF2FF)),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    "$count",
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = amoledAccent(Color(0xFF6366F1))
                                )
                            }
                            // Increment button (tap: +1, hold: rapid +5)
                            // Same latest-value read as decrement so long-press accumulates.
                            AdjustButton(
                                isIncrement = true,
                                currentValue = count,
                                onDelta = { delta ->
                                    val current = edited[subject] ?: 0
                                    if (current + delta <= 100) {
                                        edited = edited + (subject to (current + delta))
                                    }
                                }
                            )
                        }
                    }
                }

                HorizontalDivider(Modifier.padding(vertical = 4.dp))

                // Total count summary with color indicator
                val totalCount = edited.values.sum()
                val totalColor = when {
                    totalCount == 200 -> amoledAccent(Color(0xFF059669))   // exact — green
                    totalCount in 180..220 -> amoledAccent(Color(0xFFD97706)) // ±10% — amber
                    else -> amoledAccent(Color(0xFFDC2626))                 // off — red
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(t("মোট প্রশ্ন:"), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Small dot indicator
                        Surface(
                            modifier = Modifier.size(10.dp),
                            shape = RoundedCornerShape(5.dp),
                            color = totalColor
                        ) {}
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "$totalCount" + t(" টি"),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            color = totalColor
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showResetConfirm = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = amoledAccent(Color(0xFFDC2626)))
                    ) {
                        Text(t("রিসেট"), fontSize = 13.sp)
                    }
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("বাতিল", fontSize = 13.sp)
                    }
                    Button(
                        onClick = { onSave(edited.toMap()) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = amoledAccent(Color(0xFF6366F1))),
                        enabled = totalCount > 0
                    ) {
                        Text(t("সংরক্ষণ"), fontSize = 13.sp)
                    }
                }
            }
        }
    }

    // Reset confirmation dialog
    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(t("ডিফল্ট বন্টন রিসেট?")) },
            text = { Text("সব বিষয়ের প্রশ্ন সংখ্যা ডিফল্ট মানে (মোট ২০০) রিসেট হবে।") },
            confirmButton = {
                TextButton(onClick = { showResetConfirm = false; onReset() }) {
                    Text(t("হ্যাঁ, রিসেট"), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("বাতিল")
                }
            }
        )
    }
}

/**
 * A small circular button that supports:
 * - **Tap**: adjust by 1
 * - **Long press & hold**: rapidly adjust by 5 every ~150ms
 *
 * Uses `withTimeoutOrNull` + `tryAwaitRelease` inside `detectTapGestures`'
 * `onPress` callback. The key insight:
 *
 * - `withTimeoutOrNull(400L) { tryAwaitRelease() }` waits up to 400ms for
 *   the finger to lift. If the timer fires first, the timeout expires and
 *   returns `null` → we enter long-press repeat mode.
 * - Inside the repeat loop, `withTimeoutOrNull(150L) { tryAwaitRelease() }`
 *   either catches the up-event (returns non-null → break) or the 150ms
 *   timer expires (returns null → keep repeating).
 * - This avoids the race condition where `delay(150)` finishes after the
 *   finger has already lifted.
 */
@Composable
private fun AdjustButton(
    isIncrement: Boolean,
    currentValue: Int,
    onDelta: (Int) -> Unit
) {
    val icon = if (isIncrement) Icons.Default.Add else Icons.Default.Remove
    val color = if (isIncrement) amoledAccent(Color(0xFF059669)) else amoledAccent(Color(0xFFDC2626))

    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.1f))
            .pointerInput(isIncrement) {
                detectTapGestures(
                    onTap = { onDelta(1) },
                    onPress = {
                        // Wait up to 400ms for the finger to lift.
                        // If the timeout fires first, the user is holding.
                        val released = kotlinx.coroutines.withTimeoutOrNull(400L) {
                            tryAwaitRelease()
                        }
                        if (released == null) {
                            // ── Long press activated ──
                            // Start repeating by 5, then wait 150ms between each
                            // repeat. Use withTimeoutOrNull so if the finger
                            // lifts mid-delay we catch the up-event immediately.
                            onDelta(5)
                            while (true) {
                                val up = kotlinx.coroutines.withTimeoutOrNull(150L) {
                                    tryAwaitRelease()
                                }
                                if (up != null) break // Finger lifted → stop
                                onDelta(5)           // Still down → repeat
                            }
                        }
                        // If released != null, finger went up within 400ms.
                        // `onTap` fires separately and handles the +1.
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(18.dp))
    }
}

/** Open the default email client with a mailto: URI. */
private fun openEmail(context: android.content.Context, email: String) {
    try {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:$email")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        // silently ignore — no email app available
    }
}

/** Open a URL in the device browser. Shared with HomeScreen's engine prompt. */
internal fun openUrl(context: android.content.Context, url: String) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        // silently ignore — no browser available
    }
}

private fun slotLabel(category: String, isEnglish: Boolean): String = when (category) {
    "MOTIVATIONAL" -> if (isEnglish) "Motivation" else "প্রেরণা"
    "PROGRESS" -> if (isEnglish) "Progress" else "অগ্রগতি"
    "FUNNY" -> if (isEnglish) "Funny" else "মজার"
    "URGENT" -> if (isEnglish) "Urgent" else "জরুরি"
    "QUIET" -> if (isEnglish) "Quiet" else "নীরব"
    "MORNING_PLAN" -> if (isEnglish) "Today's Plan" else "আজকের প্ল্যান"
    else -> category
}

/**
 * What's New — Changelog dialog shown after an update APK is downloaded.
 * Displays release notes for the last 3 versions with an Install Now button.
 */
@Composable
fun WhatsNewDialog(
    releaseNotes: List<isr.offlineproject.bcsguru.service.AppUpdateChecker.ReleaseNote>,
    latestVersionName: String,
    onInstall: () -> Unit,
    onDismiss: () -> Unit
) {
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .wrapContentHeight(),
            shape = RoundedCornerShape(24.dp),
            elevation = CardDefaults.cardElevation(8.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.NewReleases,
                        null,
                        tint = amoledAccent(Color(0xFF6366F1)),
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("🎉 নতুন কী আছে?", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Text("What's New in v$latestVersionName", fontSize = 12.sp, color = Color.Gray)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, "Close")
                    }
                }

                HorizontalDivider()

                // Release notes list (scrollable)
                if (releaseNotes.isEmpty()) {
                    Text(
                        t("রিলিজ নোট পাওয়া যায়নি। ইন্সটল করে সরাসরি দেখুন।"),
                        fontSize = 14.sp,
                        color = Color.Gray,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        releaseNotes.forEachIndexed { index, note ->
                            ReleaseNoteCard(
                                versionName = note.versionName,
                                releaseNotes = note.releaseNotes,
                                releaseDate = note.releaseDate,
                                isLatest = index == 0
                            )
                        }
                    }
                }

                HorizontalDivider()

                // Action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("পরে", fontSize = 14.sp)
                    }
                    Button(
                        onClick = onInstall,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = amoledAccent(Color(0xFF6366F1)))
                    ) {
                        Icon(Icons.Default.CloudDownload, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(t("ইন্সটল করুন"), fontSize = 14.sp)
                    }
                }
            }
        }
    }
}

/** A single release note card within the What's New dialog. */
@Composable
private fun ReleaseNoteCard(
    versionName: String,
    releaseNotes: String,
    releaseDate: String,
    isLatest: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isLatest) amoledSurface(Color(0xFFEEF2FF)) else MaterialTheme.colorScheme.surface
        ),
        border = if (isLatest) androidx.compose.foundation.BorderStroke(1.dp, amoledAccent(Color(0xFF6366F1)).copy(alpha = 0.3f)) else null
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "v$versionName",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = if (isLatest) amoledAccent(Color(0xFF6366F1)) else MaterialTheme.colorScheme.onSurface
                )
                if (isLatest) {
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        color = amoledAccent(Color(0xFF6366F1)),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            t("সর্বশেষ"),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                if (releaseDate.isNotBlank()) {
                    Text(releaseDate, fontSize = 10.sp, color = Color.Gray)
                }
            }
            if (releaseNotes.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    releaseNotes,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 18.sp
                )
            }
        }
    }
}

// ── Expandable Settings Category ──
@Composable
private fun SettingsCategory(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String = "",
    defaultExpanded: Boolean = false,
    contentColor: Color = amoledAccent(Color(0xFF6366F1)),
    // Highlights the whole card with a subtle amber tint + border and tints the
    // subtitle like a warning — used by Developer Options to signal "hidden
    // settings, for debugging" even while collapsed (Material's low-key style
    // for developer menus).
    warning: Boolean = false,
    // Small amber pill shown in the header next to the title when set — used by
    // Developer Options to show "চালু/ON" whenever a developer toggle is active.
    badge: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    var expanded by remember { mutableStateOf(defaultExpanded) }

    val cardColor = if (warning) amoledSurface(Color(0xFFFFFBEB)) else MaterialTheme.colorScheme.surface
    val cardBorder = if (warning) BorderStroke(1.dp, amoledAccent(Color(0xFFF59E0B)).copy(alpha = 0.6f)) else null

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = tween(300)),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = cardColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (warning) 0.dp else 1.dp),
        border = cardBorder
    ) {
        Column {
            // Clickable header
            Surface(
                onClick = { expanded = !expanded },
                color = cardColor,
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            title,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (subtitle.isNotEmpty()) {
                            Text(
                                subtitle,
                                fontSize = 10.sp,
                                color = if (warning) amoledAccent(Color(0xFFB45309)).copy(alpha = 0.9f)
                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                    }
                    badge?.let {
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            color = amoledAccent(Color(0xFFF59E0B)).copy(alpha = 0.15f),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, amoledAccent(Color(0xFFF59E0B)).copy(alpha = 0.5f))
                        ) {
                            Text(
                                it,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = amoledAccent(Color(0xFFB45309))
                            )
                        }
                    }
                    Icon(
                        if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Collapse" else "Expand",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Expandable content
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(animationSpec = tween(250)),
                exit = shrinkVertically(animationSpec = tween(250))
            ) {
                Column(
                    modifier = Modifier.padding(
                        start = 12.dp,
                        end = 12.dp,
                        bottom = 12.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    content = content
                )
            }
        }
    }
}

/** Compact 0.5x..2.0x slider for the speech rate / pitch rows. */
@Composable
private fun SpeechControlSlider(
    title: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    isEnglish: Boolean
) {
    val accent = amoledAccent(Color(0xFFDB2777))
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color(0xFFFDF2F8))),
        border = BorderStroke(1.dp, amoledSurface(Color(0xFFFBCFE8)))
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = amoledAccent(Color(0xFF9D174D))
                )
                Text(
                    ttsValueLabel(value),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = accent
                )
            }
            Spacer(Modifier.height(4.dp))
            Slider(
                value = value,
                onValueChange = onValueChange,
                onValueChangeFinished = onValueChangeFinished,
                valueRange = 0.5f..2.0f,
                steps = 5,
                colors = SliderDefaults.colors(
                    thumbColor = accent,
                    activeTrackColor = accent,
                    inactiveTrackColor = amoledSurface(Color(0xFFFBCFE8))
                )
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f).forEach { preset ->
                    val selected = kotlin.math.abs(value - preset) < 0.001f
                    Surface(
                        onClick = {
                            onValueChange(preset)
                            onValueChangeFinished()
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) accent.copy(alpha = 0.14f) else amoledSurface(Color(0xFFFCE7F3)),
                        border = if (selected) BorderStroke(1.dp, accent) else null
                    ) {
                        Text(
                            ttsValueLabel(preset),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            color = if (selected) amoledAccent(Color(0xFF9D174D)) else Color(0xFF831843)
                        )
                    }
                }
            }
        }
    }
}

/** "1x", "0.75x", "1.25x"… — compact multiplier label for TTS sliders. */
private fun ttsValueLabel(v: Float): String {
    val trimmed = String.format("%.2f", v).trimEnd('0').trimEnd('.')
    return "${trimmed}x"
}


@Composable
private fun LiveExamScreenPickerDialog(
    current: String,
    isEnglish: Boolean,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val options = listOf(
        Triple(
            "real",
            if (isEnglish) "Real Exam Screen" else "রিয়েল স্ক্রিন",
            if (isEnglish) "Subject tabs, a timer and a final submit — closest to the real BCS exam."
            else "বিষয়ভিত্তিক ট্যাব, টাইমার ও সাবমিট — আসল বিসিএস পরীক্ষার মতো।"
        ),
        Triple(
            "practice",
            if (isEnglish) "Practice Screen" else "প্র্যাকটিস স্ক্রিন",
            if (isEnglish) "One question at a time; no feedback until you submit."
            else "একসাথে একটি প্রশ্ন; সাবমিটের আগে ফলাফল দেখায় না।"
        ),
        Triple(
            "instant",
            if (isEnglish) "Practice with Instant Answer" else "তাৎক্ষণিক উত্তরসহ প্র্যাকটিস",
            if (isEnglish) "Shows correct/wrong and the explanation right after each answer."
            else "প্রতি উত্তরের সাথে সাথে সঠিক/ভুল ও ব্যাখ্যা দেখায়।"
        )
    )
    var selected by remember { mutableStateOf(current) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.AutoMirrored.Filled.Dvr,
                contentDescription = null,
                tint = amoledAccent(Color(0xFF6366F1)),
                modifier = Modifier.size(24.dp)
            )
        },
        title = {
            Column {
                Text(
                    if (isEnglish) "Live Test Screen" else "লাইভ টেস্ট স্ক্রিন",
                    fontWeight = FontWeight.Bold
                )
                Text(
                    if (isEnglish) "Where should your Live Test open?"
                    else "লাইভ টেস্ট কোন স্ক্রিনে খুলবে?",
                    fontSize = 13.sp,
                    color = Color.Gray,
                    fontWeight = FontWeight.Normal
                )
            }
        },
        text = {
            Column {
                options.forEach { (value, label, desc) ->
                    val isSelected = selected == value
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selected = value }
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = { selected = value },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = amoledAccent(Color(0xFF6366F1))
                            )
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = label,
                                fontSize = 15.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isSelected) amoledAccent(Color(0xFF6366F1)) else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = desc,
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                        }
                        if (isSelected) {
                            Spacer(Modifier.weight(1f))
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = amoledAccent(Color(0xFF6366F1)),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    if (value != options.last().first) {
                        HorizontalDivider(
                            color = amoledDivider(Color(0xFFE5E7EB)).copy(alpha = 0.5f),
                            thickness = 0.5.dp
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSelect(selected) },
                colors = ButtonDefaults.buttonColors(containerColor = amoledAccent(Color(0xFF6366F1)))
            ) {
                Text(if (isEnglish) "Save" else "সংরক্ষণ করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isEnglish) "Cancel" else "বাতিল")
            }
        }
    )
}

@Composable
private fun JobSolutionArrangePickerDialog(
    current: String,
    isEnglish: Boolean,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val options = listOf(
        Triple(
            "YEAR",
            if (isEnglish) "Year wise (Default)" else "সাল অনুযায়ী (ডিফল্ট)",
            if (isEnglish) "Arrange Job Solution sets by exam year (2026, 2025, 2024...)."
            else "জব সলিউশন ও প্রশ্ন ব্যাংকের সেটগুলো পরীক্ষার সাল অনুযায়ী সাজিয়ে দেখায়।"
        ),
        Triple(
            "FIELD",
            if (isEnglish) "Field wise" else "ক্ষেত্র অনুযায়ী",
            if (isEnglish) "Group sets by field — Bank, PSC/Cadre, Ministry, Directorate, Power/Gas, Medical, University, etc."
            else "ব্যাংক, পিএসসি/ক্যাডার, মন্ত্রণালয়, অধিদপ্তর, বিদ্যুৎ-গ্যাস, স্বাস্থ্য, বিশ্ববিদ্যালয় ইত্যাদি ক্ষেত্র অনুযায়ী সাজিয়ে দেখায়।"
        )
    )
    var selected by remember { mutableStateOf(current) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Default.Work,
                contentDescription = null,
                tint = amoledAccent(Color(0xFF6366F1)),
                modifier = Modifier.size(24.dp)
            )
        },
        title = {
            Column {
                Text(
                    if (isEnglish) "Job Solution Arrangement" else "জব সলিউশন ও প্রশ্ন ব্যাংক বিন্যাস",
                    fontWeight = FontWeight.Bold
                )
                Text(
                    if (isEnglish) "Choose how question bank sets are grouped"
                    else "প্রশ্ন ব্যাংকের সেটগুলো কীভাবে সাজানো হবে?",
                    fontSize = 13.sp,
                    color = Color.Gray,
                    fontWeight = FontWeight.Normal
                )
            }
        },
        text = {
            Column {
                options.forEach { (value, label, desc) ->
                    val isSelected = selected == value
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selected = value }
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = { selected = value },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = amoledAccent(Color(0xFF6366F1))
                            )
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = label,
                                fontSize = 15.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isSelected) amoledAccent(Color(0xFF6366F1)) else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = desc,
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                        }
                        if (isSelected) {
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = amoledAccent(Color(0xFF6366F1)),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    if (value != options.last().first) {
                        HorizontalDivider(
                            color = amoledDivider(Color(0xFFE5E7EB)).copy(alpha = 0.5f),
                            thickness = 0.5.dp
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSelect(selected) },
                colors = ButtonDefaults.buttonColors(containerColor = amoledAccent(Color(0xFF6366F1)))
            ) {
                Text(if (isEnglish) "Save" else "সংরক্ষণ করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isEnglish) "Cancel" else "বাতিল")
            }
        }
    )
}


@Composable
private fun LanguagePickerDialog(
    currentLanguage: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val languages = listOf(
        "Bangla" to "বাংলা",
        "English" to "English"
    )
    var selectedLang by remember { mutableStateOf(currentLanguage) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Default.Translate,
                contentDescription = null,
                tint = amoledAccent(Color(0xFF6366F1)),
                modifier = Modifier.size(24.dp)
            )
        },
        title = {
            Column {
                Text(
                    if (currentLanguage == "English") "App Language" else "অ্যাপের ভাষা",
                    fontWeight = FontWeight.Bold
                )
                Text(
                    if (currentLanguage == "English")
                        "Choose your preferred language"
                    else
                        "আপনার পছন্দের ভাষা নির্বাচন করুন",
                    fontSize = 13.sp,
                    color = Color.Gray,
                    fontWeight = FontWeight.Normal
                )
            }
        },
        text = {
            Column {
                languages.forEach { (value, label) ->
                    val isSelected = selectedLang == value
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedLang = value }
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = { selectedLang = value },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = amoledAccent(Color(0xFF6366F1))
                            )
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = label,
                                fontSize = 15.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isSelected) amoledAccent(Color(0xFF6366F1)) else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (value == "Bangla") "বাংলা ভাষা" else "English language",
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                        }
                        if (isSelected) {
                            Spacer(Modifier.weight(1f))
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = amoledAccent(Color(0xFF6366F1)),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    if (value != languages.last().first) {
                        HorizontalDivider(
 color = amoledDivider(Color(0xFFE5E7EB)).copy(alpha = 0.5f),
                            thickness = 0.5.dp
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSelect(selectedLang) },
                colors = ButtonDefaults.buttonColors(containerColor = amoledAccent(Color(0xFF6366F1))),
                shape = RoundedCornerShape(10.dp),
                enabled = selectedLang != currentLanguage
            ) {
                Text(
                    if (currentLanguage == "English") "Apply" else "প্রয়োগ করুন",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    if (currentLanguage == "English") "Cancel" else "বাতিল",
                    color = Color.Gray
                )
            }
        },
        shape = RoundedCornerShape(20.dp)
    )
}

// ──────────────────────────────────────────────
//  FontPickerDialog — Choose a Unicode font for the app
// ──────────────────────────────────────────────

@Composable
private fun FontPickerDialog(
    currentFont: String,
    isEnglish: Boolean,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedFont by remember { mutableStateOf(currentFont) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Default.TextFields,
                contentDescription = null,
                tint = amoledAccent(Color(0xFF7C3AED)),
                modifier = Modifier.size(24.dp)
            )
        },
        title = {
            Column {
                Text(
                    if (isEnglish) "App Font" else "অ্যাপের ফন্ট",
                    fontWeight = FontWeight.Bold
                )
                Text(
                    if (isEnglish)
                        "Choose the font used for Bangla & English text"
                    else
                        if (isEnglish) "Choose a font for Bangla and English text" else "বাংলা ও ইংরেজি টেক্সটের জন্য ফন্ট নির্বাচন করুন",
                    fontSize = 13.sp,
                    color = Color.Gray,
                    fontWeight = FontWeight.Normal
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                AppFonts.options.forEach { option ->
                    val isSelected = selectedFont == option.key
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedFont = option.key }
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = { selectedFont = option.key },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = amoledAccent(Color(0xFF7C3AED))
                            )
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = if (isEnglish) option.label else option.labelBangla,
                                fontSize = 15.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isSelected) amoledAccent(Color(0xFF7C3AED)) else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "আমার সোনার বাংলা — ${option.label}",
                                fontSize = 13.sp,
                                fontFamily = option.fontFamily,
                                color = Color.Gray
                            )
                        }
                    }
                    if (option != AppFonts.options.last()) {
                        HorizontalDivider(
 color = amoledDivider(Color(0xFFE5E7EB)).copy(alpha = 0.5f),
                            thickness = 0.5.dp
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSelect(selectedFont) },
                colors = ButtonDefaults.buttonColors(containerColor = amoledAccent(Color(0xFF7C3AED))),
                shape = RoundedCornerShape(10.dp),
                enabled = selectedFont != currentFont
            ) {
                Text(
                    if (isEnglish) "Apply" else "প্রয়োগ করুন",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    if (isEnglish) "Cancel" else "বাতিল",
                    color = Color.Gray
                )
            }
        },
        shape = RoundedCornerShape(20.dp)
    )
}

// ──────────────────────────────────────────────
//  ThemeColorPickerDialog — pick a Material accent color (works on any device)
// ──────────────────────────────────────────────

@Composable
private fun ThemeColorPickerDialog(
    currentAccent: String?,
    isEnglish: Boolean,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val safeCurrent = currentAccent?.takeIf { it.isNotBlank() } ?: "auto"
    var selectedKey by remember { mutableStateOf(safeCurrent) }
    var customHex by remember { mutableStateOf(if (safeCurrent.startsWith("#")) safeCurrent else "") }

    // Resolve the currently selected seed color for the live preview
    val selectedSeed: Color? = when {
        selectedKey == "auto" -> null
        else -> themeColorOptions.firstOrNull { it.key == selectedKey }?.seed
            ?: parseAccentColor(selectedKey)
    }
    val previewScheme = selectedSeed?.let { buildCustomColorScheme(it, darkTheme = false) }

    // Normalize typed hex input: "7C3AED" / "#7c3aed" -> "#7C3AED" (or null if invalid)
    fun normalizeHex(input: String): String? {
        val cleaned = input.trim().removePrefix("#")
        if (cleaned.length != 6) return null
        val upper = cleaned.uppercase()
        if (!upper.all { it.isDigit() || it in 'A'..'F' }) return null
        return "#$upper"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Default.Palette,
                contentDescription = null,
                tint = amoledAccent(Color(0xFF7C3AED)),
                modifier = Modifier.size(24.dp)
            )
        },
        title = {
            Column {
                Text(
                    if (isEnglish) "Theme Color" else "থিম কালার",
                    fontWeight = FontWeight.Bold
                )
                Text(
                    if (isEnglish)
                        "A Material theme is built from your chosen color — works on any device"
                    else
                        if (isEnglish) "A Material theme will be built from your chosen color — works on any device" else "আপনার পছন্দের রং থেকে Material থিম তৈরি হবে — যেকোনো ডিভাইসে কাজ করবে",
                    fontSize = 13.sp,
                    color = Color.Gray,
                    fontWeight = FontWeight.Normal
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // ── Live preview of the derived Material scheme ──
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = previewScheme?.primaryContainer ?: amoledSurface(Color(0xFFE7F5E9))
                    )
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text(
                            "আমার সোনার বাংলা",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = previewScheme?.onPrimaryContainer ?: amoledText(Color(0xFF0D3B12))
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (isEnglish) "Theme preview — tap a color to try it"
                            else (if (isEnglish) "Theme preview — pick a color to see it" else "থিম প্রিভিউ — রং নির্বাচন করে দেখুন"),
                            fontSize = 12.sp,
                            color = previewScheme?.onPrimaryContainer?.copy(alpha = 0.7f) ?: amoledAccent(Color(0xFF166534))
                        )
                        Spacer(Modifier.height(10.dp))
                        // Palette swatches derived from the seed color
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            listOf(
                                previewScheme?.primary,
                                previewScheme?.secondary,
                                previewScheme?.tertiary,
                                previewScheme?.surfaceContainerHighest
                            ).filterNotNull().forEach { color ->
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                        .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                                )
                                Spacer(Modifier.width(8.dp))
                            }
                            Spacer(Modifier.weight(1f))
                            // Seed color ring
                            if (selectedSeed != null) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(selectedSeed)
                                        .border(2.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // ── Auto (default: Material You dynamic color) ──
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { selectedKey = "auto"; customHex = "" }
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selectedKey == "auto",
                        onClick = { selectedKey = "auto"; customHex = "" },
                        colors = RadioButtonDefaults.colors(selectedColor = amoledAccent(Color(0xFF7C3AED)))
                    )
                    Spacer(Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(amoledAccent(Color(0xFF16A34A)), amoledAccent(Color(0xFF10B981)), amoledAccent(Color(0xFF0EA5E9)))
                                )
                            )
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = themeColorLabel("auto", isEnglish),
                            fontSize = 15.sp,
                            fontWeight = if (selectedKey == "auto") FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selectedKey == "auto") amoledAccent(Color(0xFF7C3AED)) else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isEnglish)
                                "Wallpaper-based color on Android 12+, default green below"
                            else
                                if (isEnglish) "Wallpaper colors on Android 12+, default green below" else "Android 12+ এ ওয়ালপেপারের রং, নিচে ডিফল্ট সবুজ",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    }
                }

                HorizontalDivider(
 color = amoledDivider(Color(0xFFE5E7EB)).copy(alpha = 0.5f), thickness = 0.5.dp)

                // ── Preset colors ──
                themeColorOptions.filter { it.key != "auto" }.forEach { option ->
                    val isSelected = selectedKey == option.key
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedKey = option.key; customHex = "" }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = { selectedKey = option.key; customHex = "" },
                            colors = RadioButtonDefaults.colors(selectedColor = amoledAccent(Color(0xFF7C3AED)))
                        )
                        Spacer(Modifier.width(12.dp))
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(option.seed ?: Color.Gray)
                                .border(if (isSelected) 2.dp else 1.dp, if (isSelected) amoledAccent(Color(0xFF7C3AED)) else amoledSurface(Color(0xFFE5E7EB)), CircleShape)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = themeColorLabel(option.key, isEnglish),
                            fontSize = 15.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) amoledAccent(Color(0xFF7C3AED)) else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                HorizontalDivider(
 color = amoledDivider(Color(0xFFE5E7EB)).copy(alpha = 0.5f), thickness = 0.5.dp)

                // ── Custom hex color input ──
                val isCustomSelected =
                    selectedKey != "auto" && themeColorOptions.none { it.key == selectedKey }
                val hexIsCompleteButInvalid =
                    customHex.isNotBlank() &&
                        customHex.trim().removePrefix("#").length >= 6 &&
                        normalizeHex(customHex) == null
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isCustomSelected) amoledSurface(Color(0xFFEDE9FE)) else Color.Transparent)
                        .border(
                            width = if (isCustomSelected) 1.dp else 0.dp,
                            color = amoledAccent(Color(0xFF7C3AED)),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Colorize,
                        contentDescription = null,
                        tint = amoledAccent(Color(0xFF7C3AED)),
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(14.dp))
                    OutlinedTextField(
                        value = customHex,
                        onValueChange = { input ->
                            customHex = input
                            normalizeHex(input)?.let { selectedKey = it }
                        },
                        modifier = Modifier.weight(1f),
                        label = { Text(if (isEnglish) "Custom color (#RRGGBB)" else t("কাস্টম রং (#RRGGBB)")) },
                        placeholder = { Text("#7C3AED") },
                        singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                        ),
                        isError = hexIsCompleteButInvalid,
                        supportingText = {
                            if (hexIsCompleteButInvalid) {
                                Text(if (isEnglish) "Invalid hex — try #RRGGBB" else "ভুল হেক্স — #RRGGBB ফরম্যাট দিন")
                            }
                        }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSelect(selectedKey) },
                colors = ButtonDefaults.buttonColors(containerColor = amoledAccent(Color(0xFF7C3AED))),
                shape = RoundedCornerShape(10.dp),
                enabled = selectedKey != safeCurrent
            ) {
                Text(
                    if (isEnglish) "Apply" else "প্রয়োগ করুন",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    if (isEnglish) "Cancel" else "বাতিল",
                    color = Color.Gray
                )
            }
        },
        shape = RoundedCornerShape(20.dp)
    )
}

// ──────────────────────────────────────────────
//  FontSizePickerDialog — choose the app-wide text size scale
// ──────────────────────────────────────────────

@Composable
private fun FontSizePickerDialog(
    currentSize: String?,
    isEnglish: Boolean,
    fontFamilyKey: String? = "default",
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val safeCurrent = currentSize?.takeIf { it.isNotBlank() } ?: "default"
    var selectedKey by remember { mutableStateOf(safeCurrent) }
    val previewFont = remember(fontFamilyKey) { AppFonts.byKey(fontFamilyKey ?: "default") }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Default.FormatSize,
                contentDescription = null,
                tint = amoledAccent(Color(0xFF7C3AED)),
                modifier = Modifier.size(24.dp)
            )
        },
        title = {
            Column {
                Text(
                    if (isEnglish) "Font Size" else "ফন্ট সাইজ",
                    fontWeight = FontWeight.Bold
                )
                Text(
                    if (isEnglish)
                        "Adjust the size of all text in the app"
                    else
                        if (isEnglish) "Changes the size of all text in the app" else "অ্যাপের সব লেখার আকার পরিবর্তন করুন",
                    fontSize = 13.sp,
                    color = Color.Gray,
                    fontWeight = FontWeight.Normal
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // ── Live preview of the selected size ──
                val previewScale = AppFonts.fontSizeScaleByKey(selectedKey)
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = amoledSurface(Color(0xFFF5F3FF)))
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text(
                            "আমার সোনার বাংলা",
                            fontSize = (20 * previewScale).sp,
                            fontFamily = previewFont,
                            fontWeight = FontWeight.Bold,
                            color = amoledAccent(Color(0xFF4C1D95))
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (isEnglish)
                                "Body text preview at this size — BCS Guru"
                            else
                                if (isEnglish) "Preview of this text size — BCS Guru" else "এই সাইজে লেখার প্রিভিউ — BCS Guru",
                            fontSize = (14 * previewScale).sp,
                            fontFamily = previewFont,
                            color = amoledAccent(Color(0xFF6D28D9))
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                // ── Size options, each rendered at its own scale ──
                AppFonts.fontSizeOptions.forEach { option ->
                    val isSelected = selectedKey == option.key
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedKey = option.key }
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = { selectedKey = option.key },
                            colors = RadioButtonDefaults.colors(selectedColor = amoledAccent(Color(0xFF7C3AED)))
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = if (isEnglish) option.label else option.labelBangla,
                                fontSize = (16 * option.scale).sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isSelected) amoledAccent(Color(0xFF7C3AED)) else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isEnglish)
                                    "${(option.scale * 100).toInt()}% of default size"
                                else
                                    "ডিফল্ট সাইজের ${(option.scale * 100).toInt()}%",
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSelect(selectedKey) },
                colors = ButtonDefaults.buttonColors(containerColor = amoledAccent(Color(0xFF7C3AED))),
                shape = RoundedCornerShape(10.dp),
                enabled = selectedKey != safeCurrent
            ) {
                Text(
                    if (isEnglish) "Apply" else "প্রয়োগ করুন",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    if (isEnglish) "Cancel" else "বাতিল",
                    color = Color.Gray
                )
            }
        },
        shape = RoundedCornerShape(20.dp)
    )
}

// ──────────────────────────────────────────────
//  ChannelSettingsDialog — Add/remove preferred YouTube channels
// ──────────────────────────────────────────────

// Popular BCS/Govt. job prep YouTube channels — shown as one-tap presets
private val POPULAR_CHANNELS = listOf(
    "10 Minute School",
    "BCS Study",
    "Munzereen Shahid",
    "Shikkha Bichitra",
    "BCS Preparation",
    "Job Preparation Bangladesh",
    "Academic & BCS",
    "English & BCS"
)

@Composable
fun ChannelSettingsDialog(
    channels: MutableList<String>,
    onSave: (List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var channelList by remember { mutableStateOf(channels) }
    var newChannelName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Default.PersonSearch,
                contentDescription = null,
                tint = amoledAccent(Color(0xFFDC2626)),
                modifier = Modifier.size(24.dp)
            )
        },
        title = {
            Text(
                t("পছন্দের ইউটিউব চ্যানেল"),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                Text(
                    t("ভিডিও সার্চের সময় এই চ্যানেলগুলোর নাম অনুসন্ধান শুরুর সাথে যুক্ত হবে, যাতে পছন্দের চ্যানেলের ভিডিও আগে দেখানো হয়।"),
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = Color.Gray
                )
                Spacer(Modifier.height(12.dp))

                // ── Popular BCS/Govt. job prep channel presets ──
                val uncappedPopular = POPULAR_CHANNELS.filter { it !in channelList }

                if (uncappedPopular.isNotEmpty()) {
                    Text(
                        t("পপুলার চ্যানেল"),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = amoledAccent(Color(0xFFDC2626)).copy(alpha = 0.7f)
                    )
                    Spacer(Modifier.height(6.dp))
                    // Wrap in a FlowRow-like layout using multiple rows
                    val chunked = uncappedPopular.chunked(2)
                    chunked.forEach { rowChannels ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowChannels.forEach { channelName ->
                                Surface(
                                    onClick = {
                                        channelList = (channelList + channelName).toMutableList()
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    color = amoledSurface(Color(0xFFFEF2F2)),
                                    border = BorderStroke(1.dp, amoledSurface(Color(0xFFFECACA))),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Default.AddCircleOutline,
                                            null,
                                            tint = amoledAccent(Color(0xFFDC2626)),
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            channelName,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = amoledAccent(Color(0xFF991B1B)),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                    if (channelList.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        HorizontalDivider(
 color = amoledDivider(Color(0xFFFECACA)).copy(alpha = 0.3f), thickness = 0.5.dp)
                        Spacer(Modifier.height(12.dp))
                    }
                }

                // Existing channel chips
                if (channelList.isNotEmpty()) {
                    Text(
                        "আপনার চ্যানেল",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = amoledAccent(Color(0xFFDC2626)).copy(alpha = 0.7f)
                    )
                    Spacer(Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        channelList.forEachIndexed { index, channel ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = amoledSurface(Color(0xFFFEF2F2)),
                                border = BorderStroke(1.dp, amoledSurface(Color(0xFFFECACA)))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.Person,
                                        null,
                                        tint = amoledAccent(Color(0xFFDC2626)),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        channel,
                                        modifier = Modifier.weight(1f),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = amoledAccent(Color(0xFF991B1B))
                                    )
                                    IconButton(
                                        onClick = {
                                            channelList = channelList.toMutableList().apply { removeAt(index) }
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Close,
                                            null,
                                            tint = amoledAccent(Color(0xFFDC2626)).copy(alpha = 0.6f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }

                // Add new channel input
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newChannelName,
                        onValueChange = { newChannelName = it },
                        placeholder = { Text("চ্যানেলের নাম", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = amoledAccent(Color(0xFFDC2626)),
                            cursorColor = amoledAccent(Color(0xFFDC2626))
                        )
                    )
                    Spacer(Modifier.width(8.dp))
                    FilledTonalIconButton(
                        onClick = {
                            val trimmed = newChannelName.trim()
                            if (trimmed.isNotEmpty() && !channelList.contains(trimmed)) {
                                channelList = (channelList + trimmed).toMutableList()
                                newChannelName = ""
                            }
                        },
                        enabled = newChannelName.isNotBlank(),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = amoledAccent(Color(0xFFDC2626)).copy(alpha = 0.1f),
                            contentColor = amoledAccent(Color(0xFFDC2626))
                        )
                    ) {
                        Icon(Icons.Default.Add, null, modifier = Modifier.size(20.dp))
                    }
                }

                if (newChannelName.isNotBlank() && channelList.contains(newChannelName.trim())) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "এই চ্যানেলটি আগেই যোগ করা হয়েছে",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(channelList) },
                colors = ButtonDefaults.buttonColors(containerColor = amoledAccent(Color(0xFFDC2626))),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(t("সংরক্ষণ"), color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল", color = Color.Gray)
            }
        },
        shape = RoundedCornerShape(20.dp)
    )
}

// ─── Home Screen Customize Dialog ───

@Composable
private fun HomeCustomizeDialog(
    enabledSections: List<isr.offlineproject.bcsguru.model.HomeSection>,
    onToggleSection: (isr.offlineproject.bcsguru.model.HomeSection) -> Unit,
    onMoveSection: (fromIndex: Int, toIndex: Int) -> Unit,
    onSetShape: (isr.offlineproject.bcsguru.model.HomeSection, String) -> Unit,
    onSetColor: (isr.offlineproject.bcsguru.model.HomeSection, Long) -> Unit,
    onSetGroup: (isr.offlineproject.bcsguru.model.HomeSection, String) -> Unit,
    getStyle: (isr.offlineproject.bcsguru.model.HomeSection) -> isr.offlineproject.bcsguru.model.HomeSectionStyle,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
    language: String
) {
    val sections = remember {
        isr.offlineproject.bcsguru.model.HomeSection.entries.sortedBy { it.defaultOrdinal }
    }
    var showResetConfirm by remember { mutableStateOf(false) }
    // Track which section's detail expander is open
    var expandedSection by remember { mutableStateOf<String?>(null) }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            icon = {
                Icon(Icons.Default.RestorePage, null, tint = amoledAccent(Color(0xFFDC2626)), modifier = Modifier.size(24.dp))
            },
            title = {
                Text(
                    if (language == "English") "Reset Home Sections?" else "হোম স্ক্রিন রিসেট করবেন?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    if (language == "English")
                        "Restore all sections to their default order and enable them all."
                    else
                        "সব বিভাগ ডিফল্ট ক্রমে ফিরিয়ে এনে সব সক্রিয় করুন।"
                )
            },
            confirmButton = {
                TextButton(onClick = { showResetConfirm = false; onReset() }) {
                    Text(if (language == "English") "Reset" else t("রিসেট"), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text(if (language == "English") "Cancel" else "বাতিল", color = Color.Gray)
                }
            },
            shape = RoundedCornerShape(20.dp)
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Tune, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp)) },
        title = {
            Text(
                if (language == "English") "Customize Home Screen" else "হোম স্ক্রিন কাস্টমাইজ করুন",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    if (language == "English")
                        "Toggle sections on/off. Tap a section to customize its shape, color, and group."
                    else
                        "বিভাগ চালু/বন্ধ করুন। স্টাইল পরিবর্তনের জন্য একটি বিভাগ ট্যাপ করুন।",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                sections.forEachIndexed { index, section ->
                    val isEnabled = enabledSections.contains(section)
                    val displayName = if (language == "English") section.displayNameEn else section.displayNameBn
                    val style = remember(section, getStyle(section)) { getStyle(section) }
                    val currentShape = isr.offlineproject.bcsguru.model.HomeCardShape.entries.find { it.name == style.cardShape } ?: isr.offlineproject.bcsguru.model.HomeCardShape.ROUNDED
                    val currentColor = Color(style.accentColor)
                    val isExpanded = expandedSection == section.name

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isEnabled)
                                MaterialTheme.colorScheme.surface
                            else
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
                        ),
                        elevation = CardDefaults.cardElevation(if (isEnabled) 1.dp else 0.dp)
                    ) {
                        Column {
                            // Main row: drag handle, badge, name (clickable), up/down, toggle
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("⠿", fontSize = 18.sp, color = MaterialTheme.colorScheme.outlineVariant, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(10.dp))

                                val orderNumber = enabledSections.indexOf(section) + 1
                                Surface(
                                    shape = CircleShape,
                                    color = if (isEnabled) currentColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            if (isEnabled) "$orderNumber" else "—",
                                            fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White
                                        )
                                    }
                                }
                                Spacer(Modifier.width(10.dp))

                                // Section name — clickable to expand/collapse styling options
                                Column(
                                    Modifier
                                        .weight(1f)
                                        .clickable(enabled = isEnabled) {
                                            expandedSection = if (isExpanded) null else section.name
                                        }
                                ) {
                                    Text(
                                        displayName,
                                        fontSize = 13.sp,
                                        fontWeight = if (isEnabled) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (isEnabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant
                                    )
                                    if (isEnabled) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text("#$orderNumber", fontSize = 10.sp, color = MaterialTheme.colorScheme.outlineVariant)
                                            if (style.groupName.isNotBlank()) {
                                                Spacer(Modifier.width(6.dp))
                                                Surface(
                                                    color = currentColor.copy(alpha = 0.15f),
                                                    shape = RoundedCornerShape(4.dp)
                                                ) {
                                                    Text(
                                                        style.groupName,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                        fontSize = 9.sp,
                                                        color = currentColor,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.width(6.dp))
                                            Surface(
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f),
                                                shape = RoundedCornerShape(4.dp)
                                            ) {
                                                Text(
                                                    currentShape.displayNameBn.take(3),
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                    fontSize = 9.sp,
                                                    color = MaterialTheme.colorScheme.outlineVariant
                                                )
                                            }
                                        }
                                    }
                                }

                                if (isEnabled && enabledSections.size > 1) {
                                    val currentPos = enabledSections.indexOf(section)
                                    IconButton(onClick = { if (currentPos > 0) onMoveSection(currentPos, currentPos - 1) }, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Default.KeyboardArrowUp, null, modifier = Modifier.size(18.dp),
                                            tint = if (currentPos > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
                                    }
                                    IconButton(onClick = { if (currentPos < enabledSections.size - 1) onMoveSection(currentPos, currentPos + 1) }, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Default.KeyboardArrowDown, null, modifier = Modifier.size(18.dp),
                                            tint = if (currentPos < enabledSections.size - 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
                                    }
                                } else {
                                    Spacer(Modifier.width(56.dp))
                                }

                                Switch(
                                    checked = isEnabled,
                                    onCheckedChange = { onToggleSection(section) },
                                    modifier = Modifier.padding(start = 4.dp)
                                )
                            }

                            // ── Expanded style options (only for enabled sections) ──
                            if (isEnabled && isExpanded) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                )
                                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                                    // Shape picker
                                    Text(
                                        if (language == "English") "Card Shape" else t("কার্ডের আকৃতি"),
                                        fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        isr.offlineproject.bcsguru.model.HomeCardShape.entries.forEach { shape ->
                                            val selected = currentShape == shape
                                            val shapeLabel = if (language == "English") shape.displayNameEn else shape.displayNameBn
                                            Surface(
                                                onClick = { onSetShape(section, shape.name) },
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (selected) currentColor else currentColor.copy(alpha = 0.08f),
                                                border = if (selected) null else androidx.compose.foundation.BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text(
                                                    shapeLabel.take(4),
                                                    modifier = Modifier.padding(vertical = 6.dp).fillMaxWidth(),
                                                    fontSize = 10.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                                )
                                            }
                                        }
                                    }

                                    Spacer(Modifier.height(12.dp))

                                    // Color picker
                                    Text(
                                        if (language == "English") "Accent Color" else "রঙ",
                                        fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        isr.offlineproject.bcsguru.model.homeAccentColors.forEach { color ->
                                            val isSelected = color.value == currentColor.value
                                            val borderColor = if (isSelected) color else Color.Transparent
                                            Surface(
                                                onClick = { onSetColor(section, color.value.toLong()) },
                                                shape = CircleShape,
                                                color = color,
                                                modifier = Modifier.size(26.dp),
                                                border = BorderStroke(
                                                    if (isSelected) 2.dp else 0.dp,
                                                    if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent
                                                )
                                            ) {}
                                        }
                                    }

                                    Spacer(Modifier.height(12.dp))

                                    // Group name
                                    Text(
                                        if (language == "English") "Group" else t("গ্রুপ"),
                                        fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        // Predefined group chips
                                        val predefinedGroups = listOf(t("অগ্রগতি"), "শুরু করুন", "পড়াশোনা", "রিসোর্স", "জ্ঞান", "লার্নিং", "প্র্যাকটিস", "ড্যাশবোর্ড")
                                        predefinedGroups.take(4).forEach { group ->
                                            val isGroupSelected = style.groupName == group
                                            Surface(
                                                onClick = {
                                                    onSetGroup(section, if (isGroupSelected) "" else group)
                                                },
                                                shape = RoundedCornerShape(6.dp),
                                                color = if (isGroupSelected) currentColor else currentColor.copy(alpha = 0.08f),
                                                border = if (!isGroupSelected) androidx.compose.foundation.BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)) else null
                                            ) {
                                                Text(
                                                    group.take(5),
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    fontSize = 10.sp,
                                                    fontWeight = if (isGroupSelected) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (isGroupSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { showResetConfirm = true }) {
                    Icon(Icons.Default.RestorePage, null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (language == "English") "Reset" else t("রিসেট"), fontSize = 12.sp, color = amoledAccent(Color(0xFFDC2626)))
                }
                Spacer(Modifier.width(8.dp))
                TextButton(onClick = onDismiss) {
                    Text(if (language == "English") "Done" else t("সম্পন্ন"), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
            }
        },
        shape = RoundedCornerShape(24.dp)
    )
}

@Composable
private fun SearchEnginePickerDialog(
    currentScope: String,
    currentEngine: String,
    currentGlobalEngine: String,
    currentLearningEngine: String,
    isEnglish: Boolean,
    onSave: (scope: String, engine: String, global: String, learning: String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedScope by remember { mutableStateOf(currentScope) }
    var selectedEngine by remember { mutableStateOf(currentEngine) }
    var selectedGlobal by remember { mutableStateOf(currentGlobalEngine) }
    var selectedLearning by remember { mutableStateOf(currentLearningEngine) }

    val engines = listOf(
        "google" to "Google",
        "bing" to "Bing",
        "duckduckgo" to "DuckDuckGo",
        "brave" to "Brave Search",
        "perplexity" to "Perplexity"
    )

    val scopes = listOf(
        "both" to if (isEnglish) "Both (Global & Learning)" else "উভয় শিট (গ্লোবাল ও লার্নিং)",
        "global" to if (isEnglish) "Global Search only" else "শুধু গ্লোবাল সার্চ",
        "learning" to if (isEnglish) "Learning Sheet only" else "শুধু লার্নিং শিট",
        "separate" to if (isEnglish) "Separate Engines" else "আলাদা আলাদা ইঞ্জিন"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isEnglish) "Search Engine Configuration" else "সার্চ ইঞ্জিন কনফিগারেশন",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Section 1: Scope selection
                Text(
                    text = if (isEnglish) "Apply to:" else "প্রয়োগের ক্ষেত্র:",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(4.dp))
                scopes.forEach { (scopeKey, scopeTitle) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedScope = scopeKey }
                            .padding(vertical = 6.dp)
                    ) {
                        RadioButton(
                            selected = selectedScope == scopeKey,
                            onClick = { selectedScope = scopeKey }
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(scopeTitle, fontSize = 14.sp)
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                // Section 2: Engine selection based on scope
                when (selectedScope) {
                    "both" -> {
                        Text(
                            text = if (isEnglish) "Select engine for both sheets:" else "উভয় শিটের জন্য সার্চ ইঞ্জিন:",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(4.dp))
                        engines.forEach { (key, name) ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedEngine = key }
                                    .padding(vertical = 6.dp)
                            ) {
                                RadioButton(
                                    selected = selectedEngine == key,
                                    onClick = { selectedEngine = key }
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(name, fontSize = 14.sp)
                            }
                        }
                    }
                    "global" -> {
                        Text(
                            text = if (isEnglish) "Global Search Bar Engine (Learning stays Google):" else "গ্লোবাল সার্চের ইঞ্জিন (লার্নিং থাকবে Google):",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(4.dp))
                        engines.forEach { (key, name) ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedGlobal = key }
                                    .padding(vertical = 6.dp)
                            ) {
                                RadioButton(
                                    selected = selectedGlobal == key,
                                    onClick = { selectedGlobal = key }
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(name, fontSize = 14.sp)
                            }
                        }
                    }
                    "learning" -> {
                        Text(
                            text = if (isEnglish) "Learning Sheet Engine (Global stays Google):" else "লার্নিং শিটের ইঞ্জিন (গ্লোবাল থাকবে Google):",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(4.dp))
                        engines.forEach { (key, name) ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedLearning = key }
                                    .padding(vertical = 6.dp)
                            ) {
                                RadioButton(
                                    selected = selectedLearning == key,
                                    onClick = { selectedLearning = key }
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(name, fontSize = 14.sp)
                            }
                        }
                    }
                    "separate" -> {
                        Text(
                            text = if (isEnglish) "Global Search Engine:" else "গ্লোবাল সার্চ ইঞ্জিন:",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(4.dp))
                        engines.forEach { (key, name) ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedGlobal = key }
                                    .padding(vertical = 4.dp)
                            ) {
                                RadioButton(
                                    selected = selectedGlobal == key,
                                    onClick = { selectedGlobal = key }
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(name, fontSize = 13.sp)
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = if (isEnglish) "Learning Sheet Engine:" else "লার্নিং শিট ইঞ্জিন:",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(4.dp))
                        engines.forEach { (key, name) ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedLearning = key }
                                    .padding(vertical = 4.dp)
                            ) {
                                RadioButton(
                                    selected = selectedLearning == key,
                                    onClick = { selectedLearning = key }
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(name, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val effectiveEngine = when (selectedScope) {
                    "global" -> selectedGlobal
                    "learning" -> selectedLearning
                    else -> selectedEngine
                }
                onSave(selectedScope, effectiveEngine, selectedGlobal, selectedLearning)
            }) {
                Text(if (isEnglish) "Save" else "সংরক্ষণ করুন", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isEnglish) "Cancel" else "বাতিল")
            }
        }
    )
}

private fun showToast(context: android.content.Context, message: String) {
    android.os.Handler(android.os.Looper.getMainLooper()).post {
        android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun EulaDialog(
    isEnglish: Boolean,
    onDismiss: () -> Unit
) {
    val accent = amoledAccent(Color(0xFF6366F1))
    val sections = remember(isEnglish) {
        if (isEnglish) {
            listOf(
                "1. Definitions, Acceptance & Eligibility" to
                    "This End User License Agreement ('EULA') is a binding legal agreement between you ('User', 'you') and the BCS Guru open-source project maintained by isr-offline ('Maintainer', 'we'). 'Software' refers to the BCS Guru Android application (v1.0.6 and updates), its bundled pre-seeded question database, offline dictionary, OMR utilities, Bengali TTS model, and associated documentation. By installing, opening, or using BCS Guru, you confirm that you have read, understood, and agreed to this EULA. Users under 13 years of age may use the Software only under parent or legal guardian supervision. If you do not agree, discontinue use and uninstall the Software immediately.",
                "2. App License (GNU GPL v3.0) & Database Copyright (© isroffline)" to
                    "The BCS Guru application source code is free, open-source software licensed under the GNU General Public License v3.0 ('GPL v3.0'). Subject to GPL v3.0 compliance, you may run, study, modify, and redistribute the application code while preserving copyright notices and source availability.\n\nHOWEVER, the bundled pre-seeded question database, curated explanations, topic taxonomy, offline dictionary, and compiled study datasets ('Bundled Database') are separate intellectual property and are Copyright © isroffline. All rights reserved. Full or bulk distribution, extraction, scraping, mirroring, resale, or commercial repackaging of the Bundled Database is strictly prohibited without prior written permission from isroffline.\n\nPersonal Educational Sharing Exception: You ARE permitted to share individual/specific questions, personal notes, study excerpts, or generated single-topic/custom PDFs separately with peers or study groups for non-commercial educational discussion, provided it does not amount to bulk or full-database redistribution.",
                "3. Offline-First Architecture & Zero Telemetry" to
                    "BCS Guru is engineered as an offline-first application with zero advertising SDKs, zero third-party analytics, zero crash-reporting trackers, zero behavioral profiling, and zero remote user-account servers. Your study plans, daily goals, topic completion, exam scores, bookmarks, dictionary favorites, OMR scans, custom notes, and preferences are stored strictly in local device storage. Optional internet-enabled features (YouTube video playback/search, web search sheet, Teletalk job circular sync, and GitHub release/database update checks) never run in the background without your explicit trigger and can be disabled globally at any time via Settings → Developer Options → Network Kill Switch.",
                "4. Device Permissions & Local Data Processing" to
                    "BCS Guru follows strict data minimization and requests permissions only for user-initiated features: (a) Notifications (POST_NOTIFICATIONS) & Exact Alarms (SCHEDULE_EXACT_ALARM) — strictly to deliver local study routine reminders and calendar insights scheduled by you; (b) Camera — solely for live scanning of printed OMR answer sheets on-device (captured frames are processed in memory and never uploaded); (c) Wi-Fi / Nearby Devices — solely for local peer-to-peer multiplayer quiz sessions between nearby devices on the same network; (d) Storage / Document Picker — solely to import your CSV/PDF files and export generated PDFs, OMR sheets, or JSON backups.",
                "5. Educational Content & Non-Affiliation Disclaimer" to
                    "All MCQs, answer keys, explanations, model tests, smart study plans, flashcards, and offline dictionary entries are provided exclusively for personal educational practice (BCS, Primary, NTRCA, Bank, and other recruitment exams). While carefully compiled and reviewed, occasional typographical, translation, or factual inaccuracies may exist, and official syllabi or exam patterns may change. BCS Guru is an independent open-source project and is NOT affiliated with, endorsed by, sponsored by, or an official product of BPSC, the Ministry of Public Administration, DPE, NTRCA, or any government body. Do not rely solely on the Software for high-stakes academic, legal, or career decisions.",
                "6. Job Circulars & Teletalk Sync Disclaimer" to
                    "Offline job circular listings and optional Teletalk AllJobs synchronization summarize publicly available recruitment notices for convenience. Vacancy counts, application deadlines, age limits, fee amounts, and eligibility criteria may be amended or corrected by hiring authorities at any time. Always verify complete official circulars, corrigenda, and admit card instructions directly on the respective official authority website or Teletalk portal before applying.",
                "7. OMR Answer Sheet Generator & Scanner Accuracy" to
                    "The OMR PDF generator and camera-based OMR optical scanner are practice simulation tools. Recognition accuracy depends on ambient lighting, paper flatness, print contrast, camera focus, and clean bubble shading. BCS Guru does not guarantee 100% optical grading accuracy; always inspect scanned bubble detections manually before finalizing practice scores.",
                "8. Built-in Offline Bengali Voice (TTS) & Study Utilities" to
                    "The bundled in-app Bengali speech synthesis model (and optional external sherpa-onnx TTS engine APK) converts question explanations to audio locally on your device CPU without transmitting text to external cloud speech servers. Generated PDFs, watermarks, and study schedules are produced locally.",
                "9. User-Generated Content, Copyright & JSON Backups" to
                    "You retain full ownership and sole legal responsibility for all CSV question sets, PDF documents, custom topics, notes, and watermarks you import, create, or export. You warrant that you hold necessary rights or permissions for any third-party materials imported into the Software. Because all user data lives locally on your device, uninstalling the app, clearing app storage, or factory-resetting your phone permanently deletes local progress unless you have exported a backup beforehand via Settings → Backup & Restore (JSON).",
                "10. Third-Party Services & External Links" to
                    "When you choose to open external resources—such as GitHub Releases, web search engines (Google, Bing, DuckDuckGo, Brave, Perplexity), YouTube embeds or external YouTube/Litube apps, or external TTS APKs—your connection and data handling are governed exclusively by those third parties' terms of service and privacy policies. BCS Guru has no control over, and assumes no responsibility for, third-party websites, availability, or content.",
                "11. Acceptable Use, Anti-Circumvention, AI Opt-Out & IP" to
                    "You agree NOT to: (a) misrepresent BCS Guru or any modified build as an official government, BPSC, or Teletalk application; (b) remove GPL v3.0 license notices or Copyright © isroffline database notices when redistributing app code; (c) extract, scrape, dump, resell, or redistribute the full or bulk Copyright © isroffline Bundled Database without written permission (sharing individual questions, personal notes, or specific study excerpts separately for non-commercial study is allowed); (d) reverse-engineer, decompile, disassemble, decrypt, bypass encryption/obfuscation, or circumvent any technical protection, integrity check, or access control protecting the Copyright © isroffline Bundled Database (except strictly to the extent expressly permitted by mandatory applicable law or GPL v3.0 for the open-source app code itself), as unauthorized circumvention or decryption violates the Bangladesh Copyright Act 2023, Bangladesh Cyber Security Act 2023, WIPO Copyright Treaty (Art. 11–12), Berne Convention, and DMCA § 1201 anti-circumvention principles; (e) use the Bundled Database for AI/LLM training, fine-tuning, RAG indexing, embedding generation, or automated text/data mining (TDM rights reserved under EU Directive 2019/790 Art. 4(3), noai/noimageai); or (f) use the Software to distribute unlawful or infringing content. All third-party names, logos, and trademarks remain the property of their respective owners.",
                "12. Security, Integrity & Legal Remedies" to
                    "Tampering with, removing, or altering the Copyright © isroffline notices or AI-resistive Rights Management Information (db_metadata) embedded in the Bundled Database, or distributing unauthorized cracked, scraped, or repackaged database builds, is strictly prohibited under the Bangladesh Copyright Act 2023, WIPO Copyright Treaty Art. 12, and DMCA § 1202. Upon any breach, your license to use the Bundled Database terminates immediately, and isroffline reserves the right to pursue copyright takedown notices (including DMCA § 512 / platform takedowns), injunctive relief, and all available civil and statutory remedies.",
                "13. Study Plans, Gamification (XP/Streaks) & Local Analytics" to
                    "Smart study plans, daily targets, preparation-level indicators, XP points, badges, and streak counters are motivational self-study metrics calculated locally on your device from your practice activity. They carry no official academic or examination credit and do not guarantee selection or scores in any competitive exam.",
                "14. Simulated Leaderboard & Dummy Ranking Breakdown" to
                    "Because BCS Guru operates 100% offline with zero user-account servers, the National Leaderboard, Level Leaderboard, and Rivals rankings are simulated locally on-device using generated dummy/bot candidate profiles (no real human users' scores are uploaded or shared). Your simulated national rank, level-based rank, and rival comparisons are computed deterministically from your locally earned XP and study level purely for motivational benchmarking—not as an actual live ranking against real candidates.",
                "15. Updates, Database Changes & Termination" to
                    "The Maintainer may release software updates, security patches, or updated question databases via GitHub Releases without prior notice, and reserves the right to modify or discontinue features. This EULA remains effective until terminated. You may terminate it at any time by clearing local app data and uninstalling the Software. Your rights under GPL v3.0 terminate automatically upon breach of GPL v3.0 conditions, though downstream recipients in compliance retain their licenses.",
                "16. Disclaimer of Warranties & Limitation of Liability" to
                    "TO THE MAXIMUM EXTENT PERMITTED BY APPLICABLE LAW, BCS GURU IS PROVIDED 'AS IS' AND 'AS AVAILABLE', WITH ALL FAULTS AND WITHOUT WARRANTY OF ANY KIND, EXPRESS, IMPLIED, OR STATUTORY—INCLUDING IMPLIED WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE, ACCURACY OF ANSWERS, OR EXAM SUCCESS. IN NO EVENT SHALL THE MAINTAINER OR CONTRIBUTORS BE LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES (INCLUDING DATA LOSS, MISSED EXAM DEADLINES, OR DEVICE ISSUES) ARISING OUT OF OR IN CONNECTION WITH USE OF THE SOFTWARE.",
                "17. Governing Acts, Severability & Contact" to
                    "This EULA is governed by and construed in accordance with the Bangladesh Copyright Act 2023, Bangladesh Cyber Security Act 2023, Contract Act 1872, WIPO Copyright Treaty (WCT), Berne Convention, EU Directive 2019/790 Art. 4(3) (TDM reservation), and applicable international anti-circumvention principles (DMCA §§ 512, 1201–1202) without regard to conflict-of-law rules. If any provision of this EULA is held unenforceable, the remaining provisions continue in full force and effect. Together with the GNU GPL v3.0 license, this EULA constitutes the entire agreement regarding your use of BCS Guru. For support, bug reports, data/license questions, or takedown/correction requests, contact: isroffline@proton.me · Repository: github.com/isr-offline/BCS-Guru."
            )
        } else {
            listOf(
                "১. সংজ্ঞা, সম্মতি ও ব্যবহারের যোগ্যতা" to
                    "এই ব্যবহারকারীর লাইসেন্স চুক্তি ('EULA') আপনার ('ব্যবহারকারী', 'আপনি') এবং isr-offline পরিচালিত ওপেন-সোর্স BCS Guru প্রকল্পের ('পরিচালক', 'আমরা') মধ্যকার একটি আইনগতভাবে বাধ্যতামূলক চুক্তি। 'সফটওয়্যার' বলতে BCS Guru অ্যান্ড্রয়েড অ্যাপ (সংস্করণ ১.০.৬ ও পরবর্তী আপডেট), প্রি-সিডেড প্রশ্ন ডাটাবেজ, অফলাইন অভিধান, OMR টুলস, বাংলা TTS মডেল এবং সংশ্লিষ্ট ডকুমেন্টেশনকে বোঝায়। অ্যাপটি ডাউনলোড, ইনস্টল বা ব্যবহার করার মাধ্যমে আপনি এই EULA-এর সকল শর্ত পড়েছেন, বুঝেছেন এবং মেনে নিয়েছেন বলে গণ্য হবে। ১৩ বছরের কম বয়সী ব্যবহারকারীরা কেবল অভিভাবকের তত্ত্বাবধানে অ্যাপটি ব্যবহার করতে পারবেন। শর্তাবলীতে সম্মত না হলে অ্যাপটি ব্যবহার বন্ধ করে অবিলম্বে আনইনস্টল করুন।",
                "২. অ্যাপ লাইসেন্স (GNU GPL v3.0) ও ডাটাবেজ কপিরাইট (© isroffline)" to
                    "BCS Guru অ্যাপ্লিকেশনের সোর্স কোড GNU General Public License v3.0 ('GPL v3.0')-এর অধীনে উন্মুক্ত ও ওপেন-সোর্স। GPL v3.0-এর শর্ত মেনে আপনি অ্যাপের কোড ব্যবহার, পর্যবেক্ষণ, পরিবর্তন ও পুনরায় বিতরণ করতে পারবেন — তবে কপিরাইট নোটিশ ও সোর্স কোডের প্রাপ্যতা বজায় রাখতে হবে।\n\nতবে অ্যাপের সাথে যুক্ত প্রি-সিডেড প্রশ্ন ডাটাবেজ, সংকলিত ব্যাখ্যা, টপিক কাঠামো ও অফলাইন অভিধান ('বান্ডেলড ডাটাবেজ') স্বতন্ত্র মেধাস্বত্ব এবং এটি Copyright © isroffline দ্বারা সংরক্ষিত (সর্বস্বত্ব সংরক্ষিত)। isroffline-এর পূর্বলিখিত অনুমতি ছাড়া সম্পূর্ণ বা বাল্ক আকারে ডাটাবেজ এক্সট্র্যাক্ট, স্ক্র্যাপ, মিরর, বিক্রি, রিপ্যাকেজ বা পুনরায় বিতরণ করা সম্পূর্ণ নিষিদ্ধ।\n\nব্যক্তিগত শিক্ষামূলক শেয়ারিং: অবাণিজ্যিক পড়াশোনা ও আলোচনার জন্য আপনি আলাদাভাবে নির্দিষ্ট কোনো প্রশ্ন, ব্যক্তিগত নোট, স্টাডি অংশ বা সীমিত PDF সহপাঠীদের সাথে শেয়ার করতে পারবেন — যতক্ষণ না তা সম্পূর্ণ বা বাল্ক ডাটাবেজ বিতরণের পর্যায়ে পড়ে।",
                "৩. সম্পূর্ণ অফলাইন-ফার্স্ট ও শূন্য টেলিমেট্রি নীতি" to
                    "BCS Guru ১০০% অফলাইন-ফার্স্ট আর্কিটেকচারে নির্মিত। এতে কোনো বিজ্ঞাপন SDK, তৃতীয় পক্ষের অ্যানালিটিক্স, ক্র্যাশ-রিপোর্টিং ট্র্যাকার, ব্যবহারকারী প্রোফাইলিং বা ক্লাউড অ্যাকাউন্ট সার্ভার নেই। আপনার স্টাডি প্ল্যান, ডেইলি গোল, টপিক প্রোগ্রেস, পরীক্ষার নম্বর, বুকমার্ক, অভিধান, OMR স্ক্যান, কাস্টম নোটস ও সেটিংস কেবল আপনার ডিভাইসের স্থানীয় স্টোরেজেই সংরক্ষিত থাকে। ঐচ্ছিক ইন্টারনেট-নির্ভর ফিচার (YouTube ভিডিও, ওয়েব সার্চ শিট, টেলিটক জব সার্কুলার সিঙ্ক ও GitHub আপডেট চেক) আপনার স্পষ্ট নির্দেশ ছাড়া ব্যাকগ্রাউন্ডে চলে না এবং Settings → Developer Options → Network Kill Switch ব্যবহার করে যেকোনো সময় সম্পূর্ণ বন্ধ করা যায়।",
                "৪. ডিভাইস পারমিশন ও লোকাল ডাটা প্রসেসিং" to
                    "BCS Guru কেবল নির্দিষ্ট ফিচারের প্রয়োজনেই ন্যূনতম পারমিশন চায়: (ক) নোটিফিকেশন (POST_NOTIFICATIONS) ও অ্যালার্ম (SCHEDULE_EXACT_ALARM) — কেবল আপনার সেট করা স্টাডি রুটিন রিমাইন্ডার ও ক্যালেন্ডার ইনসাইট দেখানোর জন্য; (খ) ক্যামেরা — কেবল ডিভাইসের ভেতরেই প্রিন্টেড OMR উত্তরপত্র স্ক্যান করার জন্য (কোনো ছবি সার্ভারে পাঠানো বা সংরক্ষণ করা হয় না); (গ) Wi-Fi / Nearby Devices — কেবল একই নেটওয়ার্কে কাছাকাছি ডিভাইসগুলোর মধ্যে লোকাল মাল্টিপ্লেয়ার কুইজের জন্য; (ঘ) স্টোরেজ / ডকুমেন্ট পিকার — কেবল আপনার CSV/PDF ফাইল ইম্পোর্ট এবং PDF, OMR উত্তরপত্র বা JSON ব্যাকআপ সংরক্ষণের জন্য।",
                "৫. শিক্ষামূলক তথ্য ও প্রাতিষ্ঠানিক দায়মুক্তি" to
                    "অ্যাপের সকল MCQ, উত্তর, ব্যাখ্যা, মডেল টেস্ট, স্মার্ট স্টাডি প্ল্যান, ফ্ল্যাশকার্ড এবং অফলাইন অভিধান কেবল বিসিএস, প্রাইমারি, এনটিআরসিএ, ব্যাংক ও অন্যান্য প্রতিযোগিতামূলক পরীক্ষার ব্যক্তিগত অনুশীলনের জন্য দেওয়া হয়েছে। সর্বোচ্চ যত্ন সহকারে যাচাই করা হলেও মুদ্রণ, অনুবাদ বা তথ্যগত ত্রুটি থাকতে পারে এবং অফিশিয়াল সিলেবাস বা পরীক্ষার ধরন পরিবর্তিত হতে পারে। BCS Guru একটি স্বাধীন ওপেন-সোর্স প্রকল্প; এর সাথে BPSC, জনপ্রশাসন মন্ত্রণালয়, প্রাথমিক শিক্ষা অধিদপ্তর, NTRCA বা কোনো সরকারি প্রতিষ্ঠানের কোনো প্রাতিষ্ঠানিক সম্পর্ক বা অনুমোদন নেই। গুরুত্বপূর্ণ কোনো সিদ্ধান্তের জন্য এককভাবে এই অ্যাপের ওপর নির্ভর করবেন না।",
                "৬. জব সার্কুলার ও টেলিটক সিঙ্ক সংক্রান্ত সতর্কতা" to
                    "অফলাইন চাকরির বিজ্ঞপ্তি এবং ঐচ্ছিক টেলিটক AllJobs সিঙ্ক ফিচারটি সুবিধার্থে উন্মুক্ত সরকারি নিয়োগ বিজ্ঞপ্তির সারসংক্ষেপ দেখায়। শূন্যপদ, আবেদনের শেষ তারিখ, বয়সসীমা, ফি এবং যোগ্যতার শর্তাবলী নিয়োগকারী কর্তৃপক্ষ যেকোনো সময় সংশোধন বা পরিবর্তন করতে পারে। আবেদন করার আগে সর্বদা সংশ্লিষ্ট কর্তৃপক্ষের মূল ওয়েবসাইট বা টেলিটক পোর্টাল থেকে সম্পূর্ণ অফিশিয়াল সার্কুলার ও সংশোধনী যাচাই করুন।",
                "৭. OMR উত্তরপত্র জেনারেটর ও স্ক্যানারের নির্ভুলতা" to
                    "OMR PDF জেনারেটর এবং ক্যামেরা-ভিত্তিক OMR অপটিক্যাল স্ক্যানার পরীক্ষা অনুশীলনের সহায়ক টুল। স্ক্যানিংয়ের নির্ভুলতা আলোর পরিমাণ, কাগজের সমতলতা, প্রিন্টের মান, ক্যামেরার ফোকাস ও বৃত্ত ভরাটের স্পষ্টতার ওপর নির্ভর করে। অ্যাপটি ১০০% নির্ভুল অটো-গ্রেডিংয়ের নিশ্চয়তা দেয় না; চূড়ান্ত ফলাফল ধরার আগে স্ক্যান করা উত্তর ম্যানুয়ালি যাচাই করার পরামর্শ দেওয়া হচ্ছে।",
                "৮. ইন-অ্যাপ বাংলা ভয়েস (TTS) ও স্টাডি টুলস" to
                    "অ্যাপের ভেতরে যুক্ত বাংলা ভয়েস মডেল (এবং ঐচ্ছিক বাহ্যিক sherpa-onnx TTS ইঞ্জিন APK) আপনার ডিভাইসের CPU ব্যবহার করে সম্পূর্ণ অফলাইনে প্রশ্নের ব্যাখ্যা অডিওতে রূপান্তর করে — কোনো লেখা বাইরের ক্লাউড সার্ভারে পাঠানো হয় না। PDF, ওয়াটারমার্ক ও স্টাডি শিডিউলও সম্পূর্ণ ডিভাইসেই তৈরি হয়।",
                "৯. ব্যবহারকারীর কনটেন্ট, কপিরাইট ও JSON ব্যাকআপ" to
                    "অ্যাপে আপনার ইম্পোর্ট, সম্পাদনা বা তৈরি করা সকল CSV প্রশ্ন ব্যাংক, PDF ফাইল, কাস্টম টপিক, নোটস ও ওয়াটারমার্কের পূর্ণ মালিকানা ও আইনি দায়িত্ব আপনার। তৃতীয় পক্ষের কোনো উপকরণ ইম্পোর্ট করার আগে সেটির বৈধ ব্যবহারের অধিকার আপনার রয়েছে তা নিশ্চিত করতে হবে। যেহেতু সকল ডাটা কেবল ডিভাইসেই থাকে, তাই অ্যাপ আনইনস্টল, স্টোরেজ ক্লিয়ার বা ফোন রিসেট করলে আপনার অগ্রগতি স্থায়ীভাবে মুছে যাবে — এর আগে অবশ্যই Settings → ব্যাকআপ ও রিস্টোর থেকে JSON ব্যাকআপ এক্সপোর্ট করুন।",
                "১০. তৃতীয় পক্ষের সেবা ও বহিঃসংযোগ" to
                    "আপনি যখন অ্যাপের মাধ্যমে বাইরের কোনো সেবা বা লিংক ব্যবহার করেন—যেমন GitHub Releases, ওয়েব সার্চ ইঞ্জিন (Google, Bing, DuckDuckGo, Brave, Perplexity), YouTube এম্বেড বা অ্যাপ, কিংবা বাহ্যিক TTS APK—তখন সেগুলোর ব্যবহার ও ডাটা নীতি সম্পূর্ণভাবে সংশ্লিষ্ট প্রতিষ্ঠানের নিজস্ব শর্তাবলী ও গোপনীয়তা নীতি দ্বারা পরিচালিত হয়। তৃতীয় পক্ষের ওয়েবসাইট বা কনটেন্টের প্রাপ্যতা ও মানের জন্য BCS Guru দায়ী নয়।",
                "১১. গ্রহণযোগ্য ব্যবহার, রিভার্স-ইঞ্জিনিয়ারিং নিষেধাজ্ঞা, AI অপ্ট-আউট ও মেধাস্বত্ব" to
                    "আপনি সম্মত হচ্ছেন যে আপনি: (ক) BCS Guru বা এর পরিবর্তিত কোনো সংস্করণকে সরকারি, BPSC বা Teletalk-এর অফিশিয়াল অ্যাপ হিসেবে উপস্থাপন করবেন না; (খ) কোড পুনঃবিতরণের সময় GPL v3.0 লাইসেন্স নোটিশ বা Copyright © isroffline ডাটাবেজ কপিরাইট নোটিশ মুছে ফেলবেন না; (গ) লিখিত অনুমতি ছাড়া সম্পূর্ণ বা বাল্ক Copyright © isroffline বান্ডেলড ডাটাবেজ এক্সট্র্যাক্ট, স্ক্র্যাপ, বিক্রি বা পুনরায় বিতরণ করবেন না (তবে অবাণিজ্যিক পড়াশোনার জন্য নির্দিষ্ট প্রশ্ন, ব্যক্তিগত নোট বা অংশবিশেষ আলাদাভাবে শেয়ার করা যাবে); (ঘ) Copyright © isroffline বান্ডেলড ডাটাবেজের সুরক্ষা ব্যবস্থা, এনক্রিপশন, অখণ্ডতা যাচাই বা অ্যাক্সেস কন্ট্রোল রিভার্স-ইঞ্জিনিয়ারিং, ডিকম্পাইল, ডিসঅ্যাসেম্বল, ডিক্রিপ্ট, এনক্রিপশন ভাঙা (Encryption Breaking) বা বাইপাস করবেন না (প্রযোজ্য বাধ্যতামূলক আইন বা ওপেন-সোর্স অ্যাপ কোডের ক্ষেত্রে GPL v3.0-এর সুনির্দিষ্ট সীমা ব্যতীত) — অনুমোদনহীন রিভার্স-ইঞ্জিনিয়ারিং, এনক্রিপশন ভাঙা বা সুরক্ষা ব্যবস্থা বাইপাস করা বাংলাদেশ কপিরাইট আইন ২০২৩, সাইবার নিরাপত্তা আইন ২০২৩, WIPO কপিরাইট চুক্তি (অনুচ্ছেদ ১১–১২), বার্ন কনভেনশন এবং DMCA § 1201 অনুযায়ী সম্পূর্ণ বেআইনি ও দণ্ডনীয় অপরাধ হিসেবে গণ্য হবে; (ঙ) বান্ডেলড ডাটাবেজটি কোনো AI/LLM ট্রেনিং, ফাইন-টিউনিং, RAG ইনডেক্সিং, এমবেডিং তৈরি বা স্বয়ংক্রিয় টেক্সট/ডাটা মাইনিংয়ে (noai/noimageai, EU Directive 2019/790 Art. 4(3) সংরক্ষিত) ব্যবহার করবেন না; এবং (চ) অবৈধ বা কপিরাইট-লঙ্ঘনকারী কনটেন্ট ছড়াতে অ্যাপটি ব্যবহার করবেন না। সকল তৃতীয় পক্ষের নাম ও ট্রেডমার্ক তাদের নিজ নিজ মালিকের সম্পত্তি।",
                "১২. নিরাপত্তা, ডাটাবেজের অখণ্ডতা ও আইনি প্রতিকার" to
                    "বান্ডেলড ডাটাবেজে সংযুক্ত Copyright © isroffline কপিরাইট নোটিশ বা AI-প্রতিরোধী মেটাডাটা (db_metadata) পরিবর্তন, অপসারণ বা বিকৃত করা কিংবা অনুমোদনহীনভাবে স্ক্র্যাপকৃত বা রিপ্যাকেজকৃত ডাটাবেজ বিতরণ করা বাংলাদেশ কপিরাইট আইন ২০২৩, WIPO কপিরাইট চুক্তি (অনুচ্ছেদ ১২) এবং DMCA § 1202 অনুযায়ী সম্পূর্ণ নিষিদ্ধ। কোনো শর্ত ভঙ্গ করলে বান্ডেলড ডাটাবেজ ব্যবহারের আপনার লাইসেন্স তাৎক্ষণিকভাবে বাতিল হবে এবং isroffline কপিরাইট টেকডাউন নোটিশ (DMCA § 512 / প্ল্যাটফর্ম টেকডাউন), নিষেধাজ্ঞামূলক প্রতিকার এবং প্রযোজ্য সকল দেওয়ানি ও বিধিবদ্ধ আইনি ব্যবস্থা গ্রহণের অধিকার সংরক্ষণ করে।",
                "১৩. স্টাডি প্ল্যান, গ্যামিফিকেশন (XP/ব্যাজ) ও লোকাল অ্যানালিটিক্স" to
                    "স্মার্ট স্টাডি প্ল্যান, দৈনিক লক্ষ্য, প্রস্তুতির স্তর (Preparation Level), XP পয়েন্ট, ব্যাজ এবং স্ট্রিক কাউন্টার কেবল আপনার অনুশীলন থেকে ডিভাইসে স্থানীয়ভাবে গণনাকৃত উৎসাহমূলক স্ব-মূল্যায়ন সূচক। এগুলো কোনো প্রাতিষ্ঠানিক একাডেমিক ক্রেডিট বহন করে না এবং কোনো প্রতিযোগিতামূলক পরীক্ষায় সাফল্য বা নির্দিষ্ট নম্বরের নিশ্চয়তা দেয় না।",
                "১৪. সিমুলেটেড লিডারবোর্ড ও ডামি র‍্যাংকিং বিবরণ" to
                    "যেহেতু BCS Guru ১০০% অফলাইনে কাজ করে এবং কোনো ব্যবহারকারীর অ্যাকাউন্ট সার্ভার নেই, তাই অ্যাপের ন্যাশনাল লিডারবোর্ড, লেভেল লিডারবোর্ড এবং রাইভালস (Rivals) র‍্যাংকিং সম্পূর্ণভাবে ডিভাইসের ভেতরেই জেনারেট করা ডামি/সিমুলেটেড প্রার্থীর প্রোফাইলের ওপর ভিত্তি করে প্রদর্শিত হয় (এখানে কোনো বাস্তব মানুষের স্কোর আপলোড বা শেয়ার করা হয় না)। আপনার সিমুলেটেড জাতীয় র‍্যাংক, লেভেল-ভিত্তিক অবস্থান ও প্রতিদ্বন্দ্বী তুলনা কেবল আপনার অর্জিত XP এবং স্টাডি লেভেল থেকে গণনা করা হয় — যা কেবল অনুপ্রেরণামূলক আত্ম-মূল্যায়নের জন্য, কোনো বাস্তব পরীক্ষার মেধাতালিকা নয়।",
                "১৫. আপডেট, ডাটাবেজ পরিবর্তন ও চুক্তির সমাপ্তি" to
                    "পরিচালক পূর্ব ঘোষণা ছাড়াই GitHub Releases-এর মাধ্যমে সফটওয়্যার আপডেট, বাগ ফিক্স বা প্রশ্ন ডাটাবেজ আপডেট প্রকাশ করতে পারেন এবং যেকোনো ফিচার পরিবর্তন বা বন্ধ করার অধিকার সংরক্ষণ করেন। এই EULA চুক্তি বাতিল না হওয়া পর্যন্ত কার্যকর থাকবে। আপনি যেকোনো সময় অ্যাপের ডাটা ক্লিয়ার ও আনইনস্টল করে চুক্তির অবসান ঘটাতে পারেন। GPL v3.0-এর শর্ত ভঙ্গ করলে আপনার লাইসেন্সের অধিকার স্বয়ংক্রিয়ভাবে বাতিল হবে।",
                "১৬. ওয়ারেন্টি বর্জন ও সীমিত দায়বদ্ধতা" to
                    "প্রযোজ্য আইন দ্বারা অনুমোদিত সর্বোচ্চ সীমা পর্যন্ত, BCS Guru কোনো ধরনের প্রত্যক্ষ, পরোক্ষ বা বিধিবদ্ধ ওয়ারেন্টি ছাড়াই (যেমন বাণিজ্যিক উপযোগিতা, নির্দিষ্ট উদ্দেশ্যে কার্যকারিতা, উত্তরের নির্ভুলতা বা পরীক্ষায় সাফল্যের নিশ্চয়তা ব্যতীত) 'যেমন আছে' এবং 'যেভাবে উপলব্ধ' ভিত্তিতে প্রদান করা হয়েছে। অ্যাপ ব্যবহার বা এর তথ্যের ওপর নির্ভরতার কারণে সৃষ্ট কোনো প্রত্যক্ষ, পরোক্ষ, আনুষঙ্গিক বা পরিণামগত ক্ষতির (ডাটা হারানো, পরীক্ষার সময়সীমা মিস হওয়া বা ডিভাইস সংক্রান্ত সমস্যা সহ) জন্য পরিচালক বা কন্ট্রিবিউটরগণ কোনোভাবেই দায়ী থাকবেন না।",
                "১৭. প্রযোজ্য আইনসমূহ, পৃথকীকরণযোগ্যতা ও যোগাযোগ" to
                    "এই EULA বাংলাদেশ কপিরাইট আইন ২০২৩, সাইবার নিরাপত্তা আইন ২০২৩, চুক্তি আইন ১৮৭২, WIPO কপিরাইট চুক্তি (WCT), বার্ন কনভেনশন, EU Directive 2019/790 Art. 4(3) (TDM সংরক্ষণ) এবং প্রযোজ্য আন্তর্জাতিক অ্যান্টি-সার্কামভেনশন নীতিমালা (DMCA §§ 512, 1201–1202) অনুযায়ী পরিচালিত ও ব্যাখ্যাত হবে। এই EULA-এর কোনো একটি ধারা অকার্যকর বিবেচিত হলেও অবশিষ্ট সকল ধারা সম্পূর্ণরূপে কার্যকর থাকবে। GNU GPL v3.0 লাইসেন্সের সাথে মিলিতভাবে এই EULA আপনার BCS Guru ব্যবহারের সম্পূর্ণ চুক্তি হিসেবে গণ্য হবে। সহায়তা, বাগ রিপোর্ট, তথ্য সংশোধন বা লাইসেন্স সংক্রান্ত যেকোনো যোগাযোগের জন্য ইমেইল করুন: isroffline@proton.me · সোর্স কোড: github.com/isr-offline/BCS-Guru।"
            )
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Default.Gavel,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(26.dp)
            )
        },
        title = {
            Column {
                Text(
                    text = if (isEnglish) "End User License Agreement" else "ব্যবহারকারীর লাইসেন্স চুক্তি (EULA)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
                Text(
                    text = "BCS Guru · v1.0.6 (GPL v3.0)",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Normal
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                sections.forEach { (heading, body) ->
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = heading,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                        Text(
                            text = body,
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = accent)
            ) {
                Text(if (isEnglish) "Close" else "বন্ধ করুন")
            }
        }
    )
}

private data class SettingsIntroSlide(
    val category: String,
    val title: String,
    val description: String,
    val previewChip: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val accentColor: Color
)

@Composable
private fun SettingsVisualIntroDialog(
    isEnglish: Boolean,
    onDismiss: () -> Unit
) {
    val slides = remember(isEnglish) {
        listOf(
            SettingsIntroSlide(
                category = if (isEnglish) "1 · Study Goal" else "১ · পড়াশোনার লক্ষ্য",
                title = if (isEnglish) "Daily Goal & Exam Target" else "ডেইলি গোল ও পরীক্ষার লক্ষ্য",
                description = if (isEnglish)
                    "Set your daily question target and exam date so your smart study plan stays on track."
                else
                    "প্রতিদিন কতটি প্রশ্ন পড়বেন এবং পরীক্ষার তারিখ নির্ধারণ করুন — স্টাডি প্ল্যান সেই অনুযায়ী চলবে।",
                previewChip = if (isEnglish) "50 Qs / Day · Auto Target" else "৫০ প্রশ্ন / দিন · অটো গোল",
                icon = Icons.Default.Flag,
                accentColor = Color(0xFF6366F1)
            ),
            SettingsIntroSlide(
                category = if (isEnglish) "2 · Notifications" else "২ · নোটিফিকেশন",
                title = if (isEnglish) "Smart Routine Reminders" else "স্মার্ট রুটিন রিমাইন্ডার",
                description = if (isEnglish)
                    "Get study reminders across 5 customizable daily slots plus calendar-based insights."
                else
                    "সকাল, দুপুর, বিকেল ও সন্ধ্যাসহ ৫টি কাস্টম স্লটে পড়ার রিমাইন্ডার ও ক্যালেন্ডার ইনসাইট পান।",
                previewChip = if (isEnglish) "5 Custom Slots · Insight Alerts" else "৫টি স্লট · ক্যালেন্ডার ইনসাইট",
                icon = Icons.Default.NotificationsActive,
                accentColor = Color(0xFF0891B2)
            ),
            SettingsIntroSlide(
                category = if (isEnglish) "3 · Appearance" else "৩ · থিম ও ডিজাইন",
                title = if (isEnglish) "Dark, AMOLED & Accent Colors" else "ডার্ক, AMOLED ও অ্যাকসেন্ট রঙ",
                description = if (isEnglish)
                    "Switch between Light, Dark, pure-black AMOLED mode, or pick your favorite Material accent color."
                else
                    "লাইট, ডার্ক, পিওর-ব্ল্যাক AMOLED মোড বা পছন্দের রঙ বেছে নিয়ে পুরো অ্যাপ সাজান।",
                previewChip = if (isEnglish) "Light · Dark · AMOLED · Dynamic" else "লাইট · ডার্ক · AMOLED · কালার",
                icon = Icons.Default.Palette,
                accentColor = Color(0xFF8B5CF6)
            ),
            SettingsIntroSlide(
                category = if (isEnglish) "4 · Typography" else "৪ · ফন্ট ও সাইজ",
                title = if (isEnglish) "Unicode Font & Text Size" else "ইউনিকোড ফন্ট ও লেখার সাইজ",
                description = if (isEnglish)
                    "Choose comfortable Bengali/English fonts and scale question text from Small to XX-Large."
                else
                    "চোখের আরামের জন্য পছন্দের বাংলা/ইংরেজি ফন্ট ও ছোট থেকে XX-Large সাইজ বেছে নিন।",
                previewChip = if (isEnglish) "Font Style · Small → XXLarge" else "পছন্দের ফন্ট · ছোট → বড়",
                icon = Icons.Default.FormatSize,
                accentColor = Color(0xFF0EA5E9)
            ),
            SettingsIntroSlide(
                category = if (isEnglish) "5 · Live Test" else "৫ · লাইভ পরীক্ষা",
                title = if (isEnglish) "Live Exam Screen Mode" else "লাইভ টেস্ট স্ক্রিন মোড",
                description = if (isEnglish)
                    "Pick Real Exam Screen (subject tabs & timer), Practice Screen, or Instant Answer feedback."
                else
                    "রিয়েল স্ক্রিন (বিষয় ট্যাব ও টাইমার), প্র্যাকটিস স্ক্রিন অথবা তাৎক্ষণিক উত্তরসহ পরীক্ষা বেছে নিন।",
                previewChip = if (isEnglish) "Real Exam · Practice · Instant" else "রিয়েল স্ক্রিন · প্র্যাকটিস · তাৎক্ষণিক",
                icon = Icons.AutoMirrored.Filled.Dvr,
                accentColor = Color(0xFF10B981)
            ),
            SettingsIntroSlide(
                category = if (isEnglish) "6 · Shuffle" else "৬ · শাফেল",
                title = if (isEnglish) "Smart Option & Batch Shuffle" else "অপশন ও ব্যাচ শাফেল",
                description = if (isEnglish)
                    "Shuffle MCQ options during exams while keeping catch-all options like 'All of the above' pinned."
                else
                    "পরীক্ষা ও ব্যাচ রিডিংয়ে অপশন এলোমেলো রাখুন — 'উপরের সবগুলো' অপশন সবসময় ঠিক জায়গায় থাকবে।",
                previewChip = if (isEnglish) "Smart Shuffle ON · Catch-all Pinned" else "স্মার্ট শাফেল · উত্তর মুখস্থ রোধ",
                icon = Icons.Default.Shuffle,
                accentColor = Color(0xFFF59E0B)
            ),
            SettingsIntroSlide(
                category = if (isEnglish) "7 · Question Bank" else "৭ · প্রশ্ন ব্যাংক",
                title = if (isEnglish) "Year-wise or Field-wise Sets" else "জব সলিউশন সাল বা ক্ষেত্র অনুযায়ী",
                description = if (isEnglish)
                    "Arrange Job Solution & Question Bank sets by exam year (default) or by field like Bank, PSC & Ministry."
                else
                    "জব সলিউশন সাল অনুযায়ী (ডিফল্ট) অথবা ব্যাংক, পিএসসি, মন্ত্রণালয়, বিশ্ববিদ্যালয় ইত্যাদি ক্ষেত্র অনুযায়ী সাজান।",
                previewChip = if (isEnglish) "Year-wise (2026…) ⇄ Field-wise" else "সাল অনুযায়ী ⇄ ক্ষেত্র অনুযায়ী",
                icon = Icons.Default.Work,
                accentColor = Color(0xFFEC4899)
            ),
            SettingsIntroSlide(
                category = if (isEnglish) "8 · Explanations" else "৮ · ব্যাখ্যা ও সার্চ",
                title = if (isEnglish) "Auto-save Notes & Search Engine" else "ব্যাখ্যা অটো-সেভ ও সার্চ ইঞ্জিন",
                description = if (isEnglish)
                    "Selecting 20+ chars in the web sheet auto-saves your explanation; customize Google, Bing, DuckDuckGo & more."
                else
                    "ওয়েব শিটে ২০+ অক্ষর সিলেক্ট করলেই ব্যাখ্যা সেভ হবে এবং গুগল, বিং বা ডাকডাকগো বেছে নিতে পারবেন।",
                previewChip = if (isEnglish) "20+ Chars Auto-Save · Web Engine" else "অটো-সেভ ব্যাখ্যা · সার্চ ইঞ্জিন",
                icon = Icons.Default.AutoAwesome,
                accentColor = Color(0xFF6366F1)
            ),
            SettingsIntroSlide(
                category = if (isEnglish) "9 · Audio & Touch" else "৯ · অডিও ও ভাইব্রেশন",
                title = if (isEnglish) "Haptics & Bengali Voice TTS" else "হ্যাপটিক ফিডব্যাক ও বাংলা ভয়েস",
                description = if (isEnglish)
                    "Feel distinct vibrations for right/wrong answers and listen to explanations with the bundled Bengali voice."
                else
                    "সঠিক ও ভুল উত্তরে আলাদা কম্পন পান এবং ইন-অ্যাপ বাংলা ভয়েসে ব্যাখ্যা শুনুন।",
                previewChip = if (isEnglish) "Confirm/Reject Haptics · Bangla TTS" else "হ্যাপটিক · বাংলা TTS স্পিকার",
                icon = Icons.Default.RecordVoiceOver,
                accentColor = Color(0xFF14B8A6)
            ),
            SettingsIntroSlide(
                category = if (isEnglish) "10 · Offline & Pro" else "১০ · অফলাইন ও ডেভেলপার",
                title = if (isEnglish) "Offline DB & Developer Options" else "অফলাইন ডাটাবেজ ও ডেভেলপার মোড",
                description = if (isEnglish)
                    "Check offline DB updates, export/reset data, or tap App Version 7 times to unlock Developer Options."
                else
                    "ডাটাবেজ আপডেট/ব্যাকআপ নিন এবং অ্যাপ ভার্সনে ৭ বার ট্যাপ করে ডেভেলপার অপশন আনলক করুন।",
                previewChip = if (isEnglish) "100% Offline Ready · 7-Tap Dev Mode" else "সম্পূর্ণ অফলাইন · ৭-ট্যাপ ডেভ মোড",
                icon = Icons.Default.Storage,
                accentColor = Color(0xFFEF4444)
            )
        )
    }

    var currentStep by remember { mutableIntStateOf(0) }
    val slide = slides[currentStep]
    val accent = amoledAccent(slide.accentColor)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(28.dp),
            color = amoledSurface(MaterialTheme.colorScheme.surface),
            tonalElevation = 6.dp,
            shadowElevation = 12.dp
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = accent.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = if (isEnglish) "Settings Guide · ${currentStep + 1}/10"
                            else "সেটিংস পরিচিতি · ${currentStep + 1}/১০",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                    }
                    TextButton(onClick = onDismiss) {
                        Text(
                            if (isEnglish) "Skip" else "এড়িয়ে যান",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Animated Visual Slide Content
                AnimatedContent(
                    targetState = currentStep,
                    transitionSpec = {
                        val forward = targetState >= initialState
                        (slideInHorizontally { if (forward) it / 3 else -it / 3 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally { if (forward) -it / 3 else it / 3 } + fadeOut(tween(180)))
                    },
                    label = "settings_intro_slide"
                ) { step ->
                    val item = slides[step]
                    val itemAccent = amoledAccent(item.accentColor)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .clip(CircleShape)
                                .background(itemAccent.copy(alpha = 0.10f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(68.dp)
                                    .clip(CircleShape)
                                    .background(itemAccent.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = null,
                                    tint = itemAccent,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        Text(
                            text = item.category,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = itemAccent
                        )

                        Spacer(Modifier.height(4.dp))

                        Text(
                            text = item.title,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = amoledText(MaterialTheme.colorScheme.onSurface),
                            textAlign = TextAlign.Center
                        )

                        Spacer(Modifier.height(10.dp))

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = itemAccent.copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, itemAccent.copy(alpha = 0.25f))
                        ) {
                            Text(
                                text = item.previewChip,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = itemAccent,
                                textAlign = TextAlign.Center
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        Text(
                            text = item.description,
                            fontSize = 13.5.sp,
                            lineHeight = 20.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))

                // Step Dots Indicator
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    slides.indices.forEach { index ->
                        val isCurrent = index == currentStep
                        Box(
                            modifier = Modifier
                                .height(7.dp)
                                .width(if (isCurrent) 20.dp else 7.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isCurrent) accent
                                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                )
                                .clickable { currentStep = index }
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))

                // Bottom Navigation Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (currentStep > 0) {
                        OutlinedButton(
                            onClick = { currentStep-- },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(if (isEnglish) "Previous" else "আগেরটি")
                        }
                    }
                    Button(
                        onClick = {
                            if (currentStep < slides.lastIndex) {
                                currentStep++
                            } else {
                                onDismiss()
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accent)
                    ) {
                        Text(
                            text = if (currentStep < slides.lastIndex) {
                                if (isEnglish) "Next" else "পরবর্তী"
                            } else {
                                if (isEnglish) "Get Started" else "শুরু করুন"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
