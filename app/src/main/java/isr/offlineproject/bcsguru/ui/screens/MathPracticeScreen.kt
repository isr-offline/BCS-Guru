package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.data.MathProgressStore
import isr.offlineproject.bcsguru.data.MathShortcutProgress
import isr.offlineproject.bcsguru.data.MathShortcutStore
import isr.offlineproject.bcsguru.data.toBengaliDigits
import isr.offlineproject.bcsguru.model.MathPracticeProblem
import isr.offlineproject.bcsguru.model.MathShortcut
import isr.offlineproject.bcsguru.ui.components.AutoMathText
import isr.offlineproject.bcsguru.ui.components.DraftPadFab
import isr.offlineproject.bcsguru.ui.components.DraftPadOverlay
import isr.offlineproject.bcsguru.ui.components.MathAnswerBox
import isr.offlineproject.bcsguru.ui.components.MathQuestionCard
import isr.offlineproject.bcsguru.ui.components.MathSolutionSteps
import isr.offlineproject.bcsguru.ui.components.rememberDraftPadState
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText
import isr.offlineproject.bcsguru.utils.MathPracticeEngine
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel

/** How many recently used shortcuts are skipped so the same topic does not repeat. */
private const val RECENT_SHORTCUT_WINDOW = 6

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MathPracticeScreen(viewModel: QuestionViewModel) {
    val context = LocalContext.current
    val allShortcuts = remember { MathShortcutStore.getShortcuts(context) }
    val categories = remember(allShortcuts) {
        listOf("সব") + allShortcuts.map { it.category }.distinct().sorted()
    }

    var selectedCategory by remember { mutableStateOf(viewModel.uiState.value.mathPracticeCategory ?: "সব") }
    var currentProblem by remember { mutableStateOf(MathPracticeEngine.generateRandom(allShortcuts)) }
    var recentShortcutIds by remember { mutableStateOf(emptyList<String>()) }
    var userAnswer by remember { mutableStateOf("") }
    var showSteps by remember { mutableStateOf(false) }
    var revealedSteps by remember { mutableIntStateOf(0) }
    var showFormulaHint by remember { mutableStateOf(false) }
    var answerState by remember { mutableStateOf<AnswerState?>(null) }
    var correctCount by remember { mutableIntStateOf(0) }
    var attemptedCount by remember { mutableIntStateOf(0) }
    var streak by remember { mutableIntStateOf(0) }
    var bestStreak by remember { mutableIntStateOf(0) }
    var showDraftPad by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }

    // Persistent, all-time progress (survives app restarts).
    var progress by remember { mutableStateOf(MathProgressStore.load(context)) }
    val draftPadState = rememberDraftPadState()

    // The shortcut behind the current problem — lets the screen show the formula and
    // link back to the shortcut page.
    val currentShortcut = remember(currentProblem, allShortcuts) {
        allShortcuts.firstOrNull { it.id == currentProblem.shortcutId }
    }

    fun loadNextProblem() {
        val problem = MathPracticeEngine.generateRandom(
            allShortcuts,
            if (selectedCategory == "সব") null else selectedCategory,
            excludeIds = recentShortcutIds.toSet()
        )
        currentProblem = problem
        recentShortcutIds = (recentShortcutIds + listOfNotNull(problem.shortcutId))
            .takeLast(RECENT_SHORTCUT_WINDOW)
        userAnswer = ""
        showSteps = false
        revealedSteps = 0
        showFormulaHint = false
        answerState = null
    }

    LaunchedEffect(Unit) {
        // Clear the one-shot preset so backing out and re-entering starts fresh
        viewModel.clearMathPracticeCategory()
    }

    LaunchedEffect(selectedCategory) {
        recentShortcutIds = emptyList()
        loadNextProblem()
    }

    val weakestCategory = remember(progress, allShortcuts) {
        MathProgressStore.weakestCategory(progress, allShortcuts)
    }
    // Shortcuts the user has attempted but never once solved — the highest-value revision list.
    val struggling = remember(progress, allShortcuts) {
        MathProgressStore.strugglingShortcutIds(progress, limit = 4)
            .mapNotNull { id -> allShortcuts.firstOrNull { it.id == id } }
    }
    val sessionStats = remember(attemptedCount, correctCount) {
        MathShortcutProgress(attempted = attemptedCount, correct = correctCount)
    }
    val overallTotals = remember(progress) {
        MathProgressStore.totals(progress)
    }
    val weakestAccuracy = remember(progress, allShortcuts, weakestCategory) {
        if (weakestCategory != null) {
            MathProgressStore.byCategory(progress, allShortcuts)[weakestCategory]?.accuracy
        } else null
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("গণিত অনুশীলন", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(MainScreen.MATH_SHORTCUT_LIST) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (progress.isNotEmpty()) {
                        IconButton(onClick = { showResetDialog = true }) {
                            Icon(
                                Icons.Default.RestartAlt,
                                contentDescription = "ফলাফল মুছুন",
                                tint = Color(0xFF64748B)
                            )
                        }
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
            Column(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .background(amoledSurface(Color(0xFFF8FAFC)))
                    .verticalScroll(rememberScrollState())
            ) {
                PracticeStatsBar(
                    session = sessionStats,
                    streak = streak,
                    bestStreak = bestStreak,
                    overall = overallTotals
                )

                CategoryChipRow(
                    categories = categories,
                    selected = selectedCategory,
                    onSelected = { selectedCategory = it }
                )

                if (weakestCategory != null && weakestCategory != selectedCategory) {
                    WeakTopicBanner(
                        category = weakestCategory,
                        accuracy = weakestAccuracy,
                        onPractice = { selectedCategory = weakestCategory }
                    )
                }

                if (struggling.isNotEmpty()) {
                    StrugglingShortcuts(
                        shortcuts = struggling,
                        progress = progress,
                        onOpen = { shortcut -> viewModel.selectMathShortcut(shortcut) }
                    )
                }

                MathPracticeCard(
                    problem = currentProblem,
                    shortcut = currentShortcut,
                    userAnswer = userAnswer,
                    onAnswerChange = { userAnswer = it },
                    showSteps = showSteps,
                    revealedSteps = revealedSteps,
                    showFormulaHint = showFormulaHint,
                    onToggleFormulaHint = { showFormulaHint = !showFormulaHint },
                    answerState = answerState,
                    onOpenShortcut = { shortcut -> viewModel.selectMathShortcut(shortcut) },
                    onCheck = {
                        attemptedCount++
                        val correct = if (currentProblem.numericAnswer != null) {
                            MathPracticeEngine.checkAnswer(currentProblem, userAnswer)
                        } else {
                            userAnswer.trim().isNotEmpty()
                        }
                        if (correct) {
                            correctCount++
                            streak++
                            if (streak > bestStreak) bestStreak = streak
                        } else {
                            streak = 0
                        }
                        progress = MathProgressStore.record(context, currentProblem.shortcutId, correct)
                        answerState = if (correct) AnswerState.Correct else AnswerState.Wrong
                        showSteps = true
                        // Right answers get the whole working; wrong ones step through it.
                        revealedSteps = if (correct) currentProblem.steps.size else 1
                    },
                    onReveal = {
                        showSteps = true
                        revealedSteps = currentProblem.steps.size
                        answerState = AnswerState.Revealed
                    },
                    onNextStep = {
                        revealedSteps = (revealedSteps + 1).coerceAtMost(currentProblem.steps.size)
                    },
                    onRevealAllSteps = { revealedSteps = currentProblem.steps.size },
                    onNext = { loadNextProblem() }
                )

                // Keep the draft-pad button from covering the last content.
                Spacer(Modifier.height(88.dp))
            }

            DraftPadOverlay(
                state = draftPadState,
                visible = showDraftPad,
                onDismiss = { showDraftPad = false }
            )
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            icon = { Icon(Icons.Default.RestartAlt, contentDescription = null) },
            title = { Text("সব ফলাফল মুছে ফেলবেন?") },
            text = {
                Text(
                    "আপনার সমাধান করা সমস্যা ও নির্ভুলতার হিসাব মুছে যাবে। " +
                        "অনুশীলন সেশন চলতে থাকবে, শুধু সংরক্ষিত ফলাফল রিসেট হবে।"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    MathProgressStore.reset(context)
                    progress = emptyMap()
                    showResetDialog = false
                }) {
                    Text("মুছে ফেলুন", color = Color(0xFFDC2626))
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("বাতিল") }
            }
        )
    }
}

/**
 * Revision list built from practice history: shortcuts that were attempted but never
 * solved, busiest first. Tapping one opens its shortcut page, where the worked example
 * and the inline practice block are one scroll away.
 */
@Composable
private fun StrugglingShortcuts(
    shortcuts: List<MathShortcut>,
    progress: Map<String, MathShortcutProgress>,
    onOpen: (MathShortcut) -> Unit
) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Default.Repeat,
                contentDescription = null,
                tint = Color(0xFFEF4444),
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                "আবার দেখুন",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF334155)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                "${toBengaliDigits(shortcuts.size)}টি শর্টকাট এখনো একবারও সঠিক হয়নি",
                fontSize = 11.sp,
                color = Color(0xFF94A3B8),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(6.dp))
        androidx.compose.foundation.lazy.LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(shortcuts.size, key = { shortcuts[it].id }) { index ->
                val shortcut = shortcuts[index]
                val attempts = progress[shortcut.id]?.attempted ?: 0
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFFEF2F2),
                    modifier = Modifier.clickable { onOpen(shortcut) }
                ) {
                    Text(
                        text = "${shortcut.title} · ${toBengaliDigits(attempts)}টি চেষ্টা",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        fontSize = 12.sp,
                        color = Color(0xFFB91C1C),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

internal enum class AnswerState { Correct, Wrong, Revealed }

@Composable
private fun PracticeStatsBar(
    session: MathShortcutProgress,
    streak: Int,
    bestStreak: Int,
    overall: MathShortcutProgress
) {
    val bn: (Number) -> String = { toBengaliDigits(it) }
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StatChip(Icons.Default.CheckCircle, "সঠিক", bn(session.correct), Color(0xFF10B981), Modifier.weight(1f))
            StatChip(Icons.Default.Quiz, "চেষ্টা", bn(session.attempted), Color(0xFF3B82F6), Modifier.weight(1f))
            @Suppress("DEPRECATION")
            StatChip(
                Icons.Default.TrendingUp,
                "নির্ভুলতা",
                "${bn(session.accuracy)}%",
                Color(0xFF8B5CF6),
                Modifier.weight(1f)
            )
            StatChip(Icons.Default.LocalFireDepartment, "স্ট্রিক", bn(streak), Color(0xFFF97316), Modifier.weight(1f))
            StatChip(Icons.Default.EmojiEvents, "সেরা", bn(bestStreak), Color(0xFFEAB308), Modifier.weight(1f))
        }
        if (overall.hasAttempts) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "সর্বমোট ফল: ${bn(overall.correct)}/${bn(overall.attempted)} সঠিক · নির্ভুলতা ${bn(overall.accuracy)}%",
                fontSize = 11.sp,
                color = Color(0xFF64748B),
                modifier = Modifier.padding(start = 2.dp)
            )
        }
    }
}

/** Nudges the user towards the topic they keep getting wrong. */
@Composable
private fun WeakTopicBanner(category: String, accuracy: Int?, onPractice: () -> Unit) {
    val bn: (Number) -> String = { toBengaliDigits(it) }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 2.dp)
            .clickable(onClick = onPractice),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF7ED))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            @Suppress("DEPRECATION")
            Icon(
                Icons.Default.TrendingDown,
                contentDescription = null,
                tint = Color(0xFFEA580C),
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "দুর্বল বিষয়: $category",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF9A3412)
                )
                Text(
                    if (accuracy != null) {
                        "নির্ভুলতা ${bn(accuracy)}% — এখানে অনুশীলন করুন"
                    } else {
                        "এখানে অনুশীলন করুন"
                    },
                    fontSize = 11.sp,
                    color = Color(0xFFB45309)
                )
            }
            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = Color(0xFFF97316),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun StatChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, null, tint = color, modifier = Modifier.size(16.dp))
            Text(label, fontSize = 10.sp, color = Color.Gray, maxLines = 1)
            Text(value, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = amoledText(Color(0xFF1E293B)))
        }
    }
}

@Composable
fun CategoryChipRow(
    categories: List<String>,
    selected: String,
    onSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    counts: Map<String, Int>? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp)
) {
    val bn: (Number) -> String = { toBengaliDigits(it) }
    androidx.compose.foundation.lazy.LazyRow(
        modifier = modifier,
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(
            count = categories.size,
            key = { categories[it] }
        ) { index ->
            val category = categories[index]
            val label = counts?.get(category)?.let { count -> "$category (${bn(count)})" } ?: category
            FilterChip(
                selected = category == selected,
                onClick = { onSelected(category) },
                label = { Text(label, fontSize = 13.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = amoledAccent(Color(0xFF3B82F6)).copy(alpha = 0.15f),
                    selectedLabelColor = amoledAccent(Color(0xFF3B82F6))
                )
            )
        }
    }
    Spacer(Modifier.height(12.dp))
}

@Composable
internal fun MathPracticeCard(
    problem: MathPracticeProblem,
    shortcut: MathShortcut?,
    userAnswer: String,
    onAnswerChange: (String) -> Unit,
    showSteps: Boolean,
    revealedSteps: Int,
    showFormulaHint: Boolean,
    onToggleFormulaHint: () -> Unit,
    answerState: AnswerState?,
    onOpenShortcut: (MathShortcut) -> Unit,
    onCheck: () -> Unit,
    onReveal: () -> Unit,
    onNextStep: () -> Unit,
    onRevealAllSteps: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.padding(16.dp)) {
        MathQuestionCard(
            question = problem.question,
            label = "সমস্যা",
            hint = if (showFormulaHint) shortcut?.formula else problem.answerHint,
            containerColor = amoledSurface(Color.White),
            textColor = amoledText(Color(0xFF1E293B)),
            labelColor = Color(0xFF64748B),
            fontSize = 17.sp
        )

        if (shortcut != null) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFF1F5F9), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Lightbulb,
                    contentDescription = null,
                    tint = Color(0xFF64748B),
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = shortcut.title,
                    fontSize = 11.sp,
                    color = Color(0xFF475569),
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                    maxLines = 1
                )
                TextButton(onClick = onToggleFormulaHint, contentPadding = PaddingValues(horizontal = 6.dp)) {
                    Text(
                        if (showFormulaHint) "সূত্র লুকান" else "সূত্র দেখুন",
                        fontSize = 11.sp,
                        color = amoledAccent(Color(0xFF3B82F6))
                    )
                }
                TextButton(onClick = { onOpenShortcut(shortcut) }, contentPadding = PaddingValues(horizontal = 6.dp)) {
                    Text("শর্টকাট", fontSize = 11.sp, color = amoledAccent(Color(0xFF6366F1)))
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
            value = userAnswer,
            onValueChange = onAnswerChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("আপনার উত্তর") },
            placeholder = {
                Text(problem.answerHint ?: "সংখ্যা লিখুন (যেমন: ২৫ বা 25)")
            },
            shape = RoundedCornerShape(12.dp),
            singleLine = true,
            enabled = answerState == null,
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = Color.White,
                focusedContainerColor = Color.White
            )
        )

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onCheck,
                modifier = Modifier.weight(1f),
                enabled = userAnswer.isNotBlank() && answerState == null,
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Done, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("যাচাই")
            }
            OutlinedButton(
                onClick = onReveal,
                modifier = Modifier.weight(1f),
                enabled = answerState == null,
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Visibility, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("উত্তর দেখুন")
            }
        }

        AnimatedVisibility(visible = answerState != null) {
            Column(modifier = Modifier.padding(top = 12.dp)) {
                val (bgColor, textColor, message) = when (answerState) {
                    AnswerState.Correct -> Triple(Color(0xFFDCFCE7), Color(0xFF166534), "✓ সঠিক উত্তর!")
                    AnswerState.Wrong -> Triple(Color(0xFFFEE2E2), Color(0xFF991B1B), "✗ ভুল — ধাপে ধাপে সমাধান দেখুন")
                    else -> Triple(Color(0xFFE0E7FF), Color(0xFF312E81), "সঠিক উত্তর")
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = bgColor),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(message, fontWeight = FontWeight.Bold, color = textColor)
                    }
                }
            }
        }

        AnimatedVisibility(visible = showSteps) {
            Column(modifier = Modifier.padding(top = 16.dp)) {
                val visibleSteps = problem.steps.take(revealedSteps.coerceAtLeast(1))
                val allStepsShown = visibleSteps.size >= problem.steps.size
                MathSolutionSteps(
                    steps = visibleSteps,
                    title = "ধাপে ধাপে সমাধান (${toBengaliDigits(visibleSteps.size)}/${toBengaliDigits(problem.steps.size)})",
                    accent = amoledAccent(Color(0xFF10B981)),
                    containerColor = amoledSurface(Color.White),
                    bodyColor = amoledText(Color(0xFF334155)),
                    titleColor = Color(0xFF64748B),
                    footer = if (allStepsShown) {
                        {
                            MathAnswerBox(
                                answer = problem.answer,
                                label = "চূড়ান্ত উত্তর",
                                containerColor = amoledSurface(Color(0xFFE0E7FF)),
                                contentColor = Color(0xFF312E81),
                                answerColor = amoledText(Color(0xFF312E81))
                            )
                        }
                    } else {
                        null
                    }
                )

                if (!allStepsShown) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onNextStep,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.SkipNext, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("পরের ধাপ", fontSize = 13.sp)
                        }
                        OutlinedButton(
                            onClick = onRevealAllSteps,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("সব ধাপ", fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        FilledTonalButton(
            onClick = onNext,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.Refresh, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("নতুন সমস্যা", fontWeight = FontWeight.Bold)
        }
    }
}
