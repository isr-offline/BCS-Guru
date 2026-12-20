package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.data.MathProgressStore
import isr.offlineproject.bcsguru.data.MathShortcutProgress
import isr.offlineproject.bcsguru.model.MathShortcut
import isr.offlineproject.bcsguru.ui.components.AutoMathText
import isr.offlineproject.bcsguru.ui.components.DraftPadFab
import isr.offlineproject.bcsguru.ui.components.DraftPadOverlay
import isr.offlineproject.bcsguru.ui.components.MathAnswerBox
import isr.offlineproject.bcsguru.ui.components.MathSolutionSteps
import isr.offlineproject.bcsguru.ui.components.rememberDraftPadState
import isr.offlineproject.bcsguru.utils.MathPracticeEngine
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MathShortcutDetailScreen(viewModel: QuestionViewModel, initialShortcut: MathShortcut) {
    val uiState by viewModel.uiState.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current
    var showDraftPad by remember { mutableStateOf(false) }
    val draftPadState = rememberDraftPadState()
    val allShortcuts = uiState.activeFilteredMathShortcuts ?: remember { isr.offlineproject.bcsguru.data.MathShortcutStore.getShortcuts(context) }

    val initialIndex = allShortcuts.indexOfFirst { it.id == initialShortcut.id }.coerceAtLeast(0)
    val pagerState = rememberPagerState(initialPage = initialIndex) { allShortcuts.size }

    LaunchedEffect(pagerState.currentPage) {
        viewModel.updateSelectedMathShortcut(allShortcuts[pagerState.currentPage])
    }

    val currentShortcut = allShortcuts[pagerState.currentPage]
    val isSaved = uiState.savedMathShortcutIds.contains(currentShortcut.id)
    val isRead = uiState.readMathShortcutIds.contains(currentShortcut.id)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(currentShortcut.title, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateBackFromDetail(MainScreen.MATH_SHORTCUT_LIST) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.toggleSavedMathShortcut(currentShortcut.id) }) {
                        Icon(
                            if (isSaved) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (isSaved) Color.Red else LocalContentColor.current
                        )
                    }
                    IconButton(onClick = { viewModel.toggleReadMathShortcut(currentShortcut.id) }) {
                        Icon(
                            if (isRead) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                            contentDescription = "Mark as Read",
                            tint = if (isRead) amoledText(Color(0xFF10B981)) else LocalContentColor.current
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        floatingActionButton = {
            if (!showDraftPad) {
                DraftPadFab(
                    onClick = { showDraftPad = true },
                    hasDraft = draftPadState.hasDraft
                )
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize()) {
            HorizontalPager(
                state = pagerState,
                key = { allShortcuts[it].id },
                modifier = Modifier.fillMaxSize().padding(padding)
            ) { pageIndex ->
                val shortcut = allShortcuts[pageIndex]
                MathShortcutDetailContent(
                    shortcut = shortcut,
                    onStartTopicPractice = { viewModel.startMathPracticeFor(shortcut.category) }
                )
            }

            DraftPadOverlay(
                state = draftPadState,
                visible = showDraftPad,
                onDismiss = { showDraftPad = false }
            )
        }
    }
}

@Composable
fun MathShortcutDetailContent(
    shortcut: MathShortcut,
    onStartTopicPractice: () -> Unit = {}
) {
    val solutionSteps = remember(shortcut.exampleSolution) {
        parseSolutionSteps(shortcut.exampleSolution)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(amoledSurface(Color(0xFFF8FAFC)))
            .verticalScroll(rememberScrollState())
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(amoledSurface(Color.White))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .background(Color(shortcut.color).copy(alpha = 0.15f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = shortcut.category,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(shortcut.color)
                )
            }

            Spacer(Modifier.height(16.dp))

            Text(
                text = shortcut.title,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = amoledText(Color(0xFF1E293B)),
                textAlign = TextAlign.Center
            )
        }

        Column(modifier = Modifier.padding(20.dp)) {
            DetailSectionTitle("সূত্র / শর্টকাট টেকনিক")

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = amoledSurface(Color(0xFFE0E7FF))),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                AutoMathText(
                    text = shortcut.formula,
                    modifier = Modifier.padding(16.dp),
                    textStyle = TextStyle(fontSize = 18.sp, lineHeight = 26.sp),
                    color = amoledText(Color(0xFF312E81)),
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(12.dp))

            UsageTipCard(category = shortcut.category)

            Spacer(Modifier.height(24.dp))

            DetailSectionTitle("উদাহরণ ও সমাধান")

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "প্রশ্ন:",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = amoledText(Color(0xFF1E293B))
                    )
                    Spacer(Modifier.height(4.dp))
                    AutoMathText(
                        text = shortcut.exampleProblem,
                        textStyle = TextStyle(fontSize = 15.sp, lineHeight = 22.sp),
                        color = amoledText(Color(0xFF334155))
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 16.dp),
                        color = amoledSurface(Color(0xFFF1F5F9))
                    )

                    Text(
                        text = "ধাপে ধাপে সমাধান:",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = amoledText(Color(0xFF10B981))
                    )
                    Spacer(Modifier.height(8.dp))

                    MathSolutionSteps(
                        steps = solutionSteps,
                        title = null,
                        accent = amoledAccent(Color(0xFF10B981)),
                        containerColor = amoledSurface(Color(0xFFF8FAFC)),
                        bodyColor = amoledText(Color(0xFF334155)),
                        titleColor = Color(0xFF64748B)
                    )

                    if (shortcut.answer.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        MathAnswerBox(
                            answer = shortcut.answer,
                            label = "উত্তর",
                            containerColor = Color(0xFFE0E7FF),
                            contentColor = Color(0xFF312E81),
                            answerColor = amoledText(Color(0xFF312E81))
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            InlinePracticeSection(
                shortcut = shortcut,
                onStartTopicPractice = onStartTopicPractice
            )

            // Room for the floating draft-pad button.
            Spacer(Modifier.height(88.dp))
        }
    }
}

/**
 * Splits an example solution into display steps. Prefers explicit line breaks;
 * falls back to sentence splitting only when the whole payload is one long line.
 */
internal fun parseSolutionSteps(raw: String): List<String> {
    val byLine = raw.split("\n")
        .map { it.trim().trimStart('-', '•', '*').trim() }
        .filter { it.isNotEmpty() }
    if (byLine.size > 1) return byLine

    return raw.split(Regex("[।.]\\s+"))
        .map { it.trim() }
        .filter { it.isNotEmpty() }
}

@Composable
private fun DetailSectionTitle(title: String) {
    Text(
        text = title,
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        color = Color(0xFF64748B)
    )
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun UsageTipCard(category: String) {
    val tip = when (category) {
        "পাটিগণিত" -> "পরীক্ষায় সময় বাঁচাতে সূত্র মুখস্থ না করে অনুপাত-সমীকরণ দিয়ে সমাধান করুন।"
        "জ্যামিতি" -> "চিত্র আঁকলে সমস্যাটি দ্রুত বোঝা যায় — ভূমি, উচ্চতা, ব্যাসার্ধ চিহ্নিত করুন।"
        "বীজগণিত" -> "প্রতিস্থাপন পদ্ধতি ব্যবহার করে ধাপে ধাপে সরলীকরণ করুন।"
        "সংখ্যা তত্ত্ব" -> "ছোট সংখ্যার জন্য ভাগ করে যাচাই করুন; বড় সংখ্যার জন্য সূত্র প্রয়োগ করুন।"
        "ত্রিকোণমিতি" -> "Standard angles (৩০°, ৪৫°, ৬০°) এর মান মুখস্থ রাখুন।"
        "পরিমিতি" -> "একক একই রাখুন — সেমি, মি, বর্গ সেমি মিশাবেন না।"
        "পরিসংখ্যান" -> "গড় = যোগফল/সংখ্যা; মধ্যক = মাঝের মান।"
        else -> "সূত্র প্রয়োগের আগে প্রশ্নে কী দেওয়া আছে তা চিহ্নিত করুন।"
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF3C7))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(Icons.Default.Lightbulb, null, tint = Color(0xFFD97706), modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text(tip, fontSize = 13.sp, color = Color(0xFF92400E), lineHeight = 20.sp)
        }
    }
}

@Composable
private fun InlinePracticeSection(
    shortcut: MathShortcut,
    onStartTopicPractice: () -> Unit
) {
    var problemSeed by remember(shortcut.id) { mutableIntStateOf(0) }
    val problem = remember(shortcut.id, problemSeed) {
        MathPracticeEngine.generateForShortcut(shortcut, seed = problemSeed)
    }
    var userAnswer by remember(problem) { mutableStateOf("") }
    var showSteps by remember(problem) { mutableStateOf(false) }
    var isCorrect by remember(problem) { mutableStateOf<Boolean?>(null) }

    // Per-topic session stats
    var attempted by remember(shortcut.id) { mutableIntStateOf(0) }
    var correct by remember(shortcut.id) { mutableIntStateOf(0) }
    var streak by remember(shortcut.id) { mutableIntStateOf(0) }
    var bestStreak by remember(shortcut.id) { mutableIntStateOf(0) }

    // All-time result for this shortcut, persisted across sessions.
    val context = androidx.compose.ui.platform.LocalContext.current
    var overall by remember(shortcut.id) {
        mutableStateOf(MathProgressStore.load(context)[shortcut.id])
    }

    DetailSectionTitle("নিজে সমাধান করুন")

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            AutoMathText(
                text = problem.question,
                textStyle = TextStyle(fontSize = 15.sp, lineHeight = 22.sp),
                color = amoledText(Color(0xFF1E293B)),
                fontWeight = FontWeight.SemiBold
            )

            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = userAnswer,
                onValueChange = { userAnswer = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("আপনার উত্তর") },
                placeholder = { Text(problem.answerHint ?: "উত্তর লিখুন (যেমন: ২৫ বা 25)") },
                singleLine = true,
                enabled = isCorrect == null,
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = Color(0xFFF8FAFC),
                    focusedContainerColor = Color(0xFFF8FAFC)
                )
            )

            Spacer(Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val ok = MathPracticeEngine.checkAnswer(problem, userAnswer)
                        isCorrect = ok
                        showSteps = true
                        attempted++
                        overall = MathProgressStore.record(context, shortcut.id, ok)[shortcut.id]
                        if (ok) {
                            correct++
                            streak++
                            if (streak > bestStreak) bestStreak = streak
                        } else {
                            streak = 0
                        }
                    },
                    enabled = userAnswer.isNotBlank() && isCorrect == null,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("যাচাই করুন")
                }
                OutlinedButton(
                    onClick = {
                        problemSeed++
                        userAnswer = ""
                        showSteps = false
                        isCorrect = null
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Refresh, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("নতুন")
                }
            }

            AnimatedVisibility(visible = isCorrect != null) {
                val color = if (isCorrect == true) Color(0xFF10B981) else Color(0xFFEF4444)
                Column {
                    AutoMathText(
                        text = if (isCorrect == true) "✓ সঠিক উত্তর!" else "✗ ভুল — সঠিক সমাধান নিচে দেখুন",
                        modifier = Modifier.padding(top = 8.dp),
                        textStyle = TextStyle(fontSize = 14.sp),
                        color = color,
                        fontWeight = FontWeight.Bold
                    )
                    if (isCorrect == true && streak >= 3) {
                        Text(
                            text = "🔥 টানা ${streak}টি সঠিক!",
                            color = Color(0xFFF97316),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(visible = showSteps) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    HorizontalDivider(color = Color(0xFFF1F5F9))
                    Spacer(Modifier.height(12.dp))
                    MathSolutionSteps(
                        steps = problem.steps,
                        title = "ধাপে ধাপে সমাধান",
                        accent = amoledAccent(Color(0xFF10B981)),
                        containerColor = Color(0xFFF8FAFC),
                        bodyColor = amoledText(Color(0xFF334155)),
                        titleColor = Color(0xFF64748B),
                        footer = {
                            MathAnswerBox(
                                answer = problem.answer,
                                label = "চূড়ান্ত উত্তর",
                                containerColor = Color(0xFFE0E7FF),
                                contentColor = Color(0xFF312E81),
                                answerColor = amoledText(Color(0xFF312E81))
                            )
                        }
                    )
                }
            }

            if (attempted > 0 || overall?.hasAttempts == true) {
                Spacer(Modifier.height(12.dp))
                InlineStatsRow(
                    attempted = attempted,
                    correct = correct,
                    streak = streak,
                    bestStreak = bestStreak,
                    overall = overall
                )
            }

            Spacer(Modifier.height(12.dp))

            OutlinedButton(
                onClick = onStartTopicPractice,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.FitnessCenter, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("এই বিষয়ে আরও অনুশীলন করুন (${shortcut.category})")
            }
        }
    }
}

@Composable
private fun InlineStatsRow(
    attempted: Int,
    correct: Int,
    streak: Int,
    bestStreak: Int,
    overall: MathShortcutProgress?
) {
    val bn: (Number) -> String = { isr.offlineproject.bcsguru.data.toBengaliDigits(it) }
    val accuracy = if (attempted > 0) correct * 100 / attempted else 0
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFF1F5F9), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        InlineStat("চেষ্টা", bn(attempted), Color(0xFF3B82F6))
        InlineStat("সঠিক", bn(correct), Color(0xFF10B981))
        InlineStat("নির্ভুলতা", "${bn(accuracy)}%", Color(0xFF8B5CF6))
        InlineStat("স্ট্রিক", "${bn(streak)} (সেরা ${bn(bestStreak)})", Color(0xFFF97316))
        if (overall != null && overall.hasAttempts) {
            InlineStat(
                "সর্বমোট",
                "${bn(overall.correct)}/${bn(overall.attempted)}",
                Color(0xFF0EA5E9)
            )
        }
    }
}

@Composable
private fun InlineStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = color)
        Text(label, fontSize = 11.sp, color = Color(0xFF64748B))
    }
}
