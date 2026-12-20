package isr.offlineproject.bcsguru.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.ui.components.CopyExplanationButton
import isr.offlineproject.bcsguru.ui.components.MathTextRenderer
import isr.offlineproject.bcsguru.ui.components.SpeakButton
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.ui.theme.t
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import isr.offlineproject.bcsguru.utils.performAnswerHaptic
import isr.offlineproject.bcsguru.utils.rememberShuffledIndices
import isr.offlineproject.bcsguru.ui.screens.QuestionImage
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamScreen(
    viewModel: QuestionViewModel
) {
    val uiState by viewModel.uiState.collectAsState()
    val isEnglish = uiState.userSettings.language == "English"
    val questions = uiState.questions
    val currentIndex = uiState.currentQuestionIndex

    if (questions.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val question = questions[currentIndex]
    var searchQuery by remember { mutableStateOf<String?>(null) }
    var selectedOption by remember { mutableStateOf<Int?>(null) }
    var showExplanation by remember { mutableStateOf(false) }
    var showHint by remember { mutableStateOf(false) }
    var showExitConfirmation by remember { mutableStateOf(false) }
    // Bumped when a note is saved from the web sheet so the note card refreshes.
    var noteVersion by remember { mutableIntStateOf(0) }
    val isImmediateFeedback = uiState.showInstantFeedback
    // Haptic tap feedback — correct vs wrong buzz differently WITHOUT revealing
    // the answer, so even no-feedback exam modes still feel responsive.
    val hapticView = LocalView.current
    val hapticEnabled = uiState.userSettings.hapticFeedback

    BackHandler {
        showExitConfirmation = true
    }

    LaunchedEffect(currentIndex) {
        selectedOption = uiState.currentSelectedAnswers[questions[currentIndex].id]
        showExplanation = selectedOption != null && isImmediateFeedback
        showHint = false
    }

    // Animated, language-aware progress
    val progress = (currentIndex + 1).toFloat() / questions.size
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(350),
        label = "examProgress"
    )
    val letters = if (isEnglish) listOf("A", "B", "C", "D") else listOf("ক", "খ", "গ", "ঘ")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(uiState.examMode) },
                navigationIcon = {
                    IconButton(onClick = { showExitConfirmation = true }) {
                        Icon(Icons.Default.Close, contentDescription = "Exit")
                    }
                },
                actions = {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            "${currentIndex + 1}/${questions.size}",
                            Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(Modifier.width(16.dp))
                }
            )
        },
        bottomBar = {
            // Modern fixed action bar — no more scrolling to reach the buttons
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 10.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.previousQuestion() },
                        enabled = currentIndex > 0,
                        modifier = Modifier.weight(1f).height(54.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(t("পূর্ববর্তী"))
                    }
                    Button(
                        onClick = { viewModel.nextQuestion() },
                        enabled = selectedOption != null,
                        modifier = Modifier.weight(1.4f).height(54.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = amoledAccent(Color(0xFF10B981)))
                    ) {
                        Text(if (currentIndex == questions.size - 1) t("ফিনিশ") else t("পরবর্তী"), fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            if (currentIndex == questions.size - 1) Icons.Default.CheckCircle else Icons.AutoMirrored.Filled.ArrowForward,
                            null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Progress row: প্রশ্ন counter + percent
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${t("প্রশ্ন")} ${currentIndex + 1}/${questions.size}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "${(progress * 100).toInt()}%",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = amoledAccent(Color(0xFF10B981)),
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
            )

            Spacer(Modifier.height(16.dp))

            // ── Question card: subject chip + question + options ──
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(1.dp)
            ) {
                Column(Modifier.padding(18.dp)) {
                    // Subject tag + hint/search actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                                Text(
                                    text = question.subject,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                BanglaTag(question.subject)
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (!question.topic.isNullOrBlank()) {
                                IconButton(
                                    onClick = { showHint = !showHint },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Lightbulb,
                                        contentDescription = "Hint",
                                        tint = if (showHint) amoledAccent(Color(0xFFFFB300)) else MaterialTheme.colorScheme.outline
                                    )
                                }
                            }
                            // Search the web for the question (only after answering)
                            if (selectedOption != null) {
                                IconButton(
                                    onClick = { searchQuery = question.question },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = t("ওয়েবে খুঁজুন"),
                                        tint = amoledText(Color(0xFF6366F1)),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (showHint && !question.topic.isNullOrBlank()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            color = amoledSurface(Color(0xFFFFF9C4)),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, amoledAccent(Color(0xFFFFD54F)))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Lightbulb,
                                    contentDescription = null,
                                    tint = amoledAccent(Color(0xFFFFB300)),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (isEnglish) "Topic: ${question.topic}" else "টপিক: ${question.topic}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = amoledText(Color(0xFF827717)), fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    // Question Text - supports LaTeX math with $...$ delimiters
                    MathTextRenderer(
                        text = question.question,
                        textStyle = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )

                    QuestionImage(imageUrl = question.questionImg)

                    Spacer(Modifier.height(20.dp))

                    // Options (shuffled) with letter badges
                    val context = androidx.compose.ui.platform.LocalContext.current
                    val shuffledIndices = rememberShuffledIndices(question.id, question.options, uiState.userSettings.shuffleOptions)
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        shuffledIndices.forEachIndexed { displayIndex, originalIndex ->
                            val option = question.options[originalIndex]
                            val isSelected = selectedOption == originalIndex
                            val isCorrect = originalIndex == question.correctAnswer

                            val optionImg = when (originalIndex) {
                                0 -> question.opt1Img
                                1 -> question.opt2Img
                                2 -> question.opt3Img
                                else -> question.opt4Img
                            }

                            OptionItem(
                                letter = letters.getOrElse(displayIndex) { "${displayIndex + 1}" },
                                text = option,
                                imageUrl = optionImg,
                                isSelected = isSelected,
                                isCorrect = if (isImmediateFeedback && selectedOption != null) isCorrect else null,
                                onClick = {
                                    if (selectedOption == null && !uiState.currentSelectedAnswers.containsKey(question.id)) {
                                        selectedOption = originalIndex
                                        viewModel.answerQuestion(originalIndex)

                                        if (hapticEnabled) {
                                            performAnswerHaptic(hapticView, originalIndex == question.correctAnswer)
                                        }

                                        // XP Toast (controlled by settings, default OFF)
                                        if (isImmediateFeedback && uiState.userSettings.showXpToasts) {
                                            val isRight = originalIndex == question.correctAnswer
                                            val msg = if (isRight) "সঠিক উত্তর! (XP অর্জিত হয়েছে)" else "ভুল উত্তর! (+5 XP)"
                                            android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
                                        }

                                        if (isImmediateFeedback) {
                                            showExplanation = true
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Explanation
            AnimatedVisibility(visible = showExplanation) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSystemInDarkTheme()) amoledAccent(Color(0xFF064E3B)) else amoledSurface(Color(0xFFF0FDF4))
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (isSystemInDarkTheme()) amoledAccent(Color(0xFF065F46)) else amoledSurface(Color(0xFFBBF7D0))
                    )
                ) {

                    Column(Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(t("ব্যাখ্যা:"), fontWeight = FontWeight.Bold, color = amoledText(Color(0xFF166534)))
                            // Copy keeps the exact formatting (bold/italic +
                            // $math$) — not an unformatted plain-text dump.
                            if (!question.explanation.isNullOrBlank()) {
                                CopyExplanationButton(
                                    text = question.explanation,
                                    label = t("ব্যাখ্যা"),
                                    tint = amoledText(Color(0xFF166534))
                                )
                                SpeakButton(
                                    text = question.explanation,
                                    label = t("ব্যাখ্যা"),
                                    tint = amoledText(Color(0xFF166534)),
                                    activeTint = amoledAccent(Color(0xFF059669))
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        MathTextRenderer(
                            text = question.explanation.orEmpty(),
                            color = amoledText(Color(0xFF166534))
                        )
                        QuestionImage(imageUrl = question.explanationImg)

                        // User's own saved explanation (from the web browser) —
                        // shown in addition to the database explanation.
                        Spacer(Modifier.height(10.dp))
                        SavedQuestionNote(questionId = question.id, version = noteVersion)
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    if (showExitConfirmation) {
        AlertDialog(
            onDismissRequest = { showExitConfirmation = false },
            title = { Text(t("পরীক্ষা বন্ধ করুন"), fontWeight = FontWeight.Bold) },
            text = { Text("আপনি কি নিশ্চিত যে আপনি পরীক্ষাটি বন্ধ করতে চান? আপনার অগ্রগতি হারানো হবে।") },
            confirmButton = {
                Button(
                    onClick = {
                        // Record the partially-answered session so the smart
                        // calendar still sees the practice/quick sprint.
                        viewModel.recordAbandonedSession()
                        viewModel.navigateTo(MainScreen.HOME)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(t("হ্যাঁ, বন্ধ করুন"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirmation = false }) {
                    Text("না, চালিয়ে যান")
                }
            }
        )
    }

    // ── Search Web Sheet ──
    searchQuery?.let { query ->
        SearchWebSheet(
            query = query,
            browserQuery = question.searchTextWithOptions(),
            onDismiss = { searchQuery = null },
            questionId = question.id,
            isProblematic = uiState.problematicQuestionIds.contains(question.id),
            isInSearchHistory = uiState.searchHistoryQuestions.any { it.id == question.id },
            onToggleProblematic = { viewModel.toggleProblematic(question) },
            onAddToSearchHistory = { viewModel.addToSearchHistory(question) },
            onExplanationSaved = { noteVersion++ }
        )
    }
}

/**
 * Modern MCQ option row: a circular letter badge (ক/খ/গ/ঘ or A/B/C/D) on the
 * left, question-option text on the right. [letter] is optional so existing
 * callers (MultiplayerBattleScreen) keep working without a badge.
 */
@Composable
fun OptionItem(
    text: String,
    imageUrl: String? = null,
    isSelected: Boolean,
    isCorrect: Boolean?,
    onClick: () -> Unit,
    letter: String = ""
) {
    val borderColor = when {
        isCorrect == true -> amoledAccent(Color(0xFF10B981))
        isCorrect == false && isSelected -> amoledAccent(Color(0xFFEF4444))
        isSelected -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    // Solid, flat option styling — no translucent/glassy fills. The selected
    // option gets a full-strength container tint and the unselected options a
    // muted solid tone so they always read as clearly tappable chips.
    val backgroundColor = when {
        isCorrect == true -> if (isSystemInDarkTheme()) amoledAccent(Color(0xFF064E3B)) else amoledSurface(Color(0xFFF0FDF4))
        isCorrect == false && isSelected -> if (isSystemInDarkTheme()) amoledAccent(Color(0xFF7F1D1D)) else amoledSurface(Color(0xFFFEF2F2))
        isSelected -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }

    val badgeBg = when {
        isCorrect == true -> amoledAccent(Color(0xFF10B981))
        isCorrect == false && isSelected -> amoledAccent(Color(0xFFEF4444))
        isSelected -> MaterialTheme.colorScheme.primary
        else -> amoledSurface(Color(0xFFF1F5F9))
    }

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(if (isSelected || isCorrect != null) 1.5.dp else 1.dp, borderColor),
        color = backgroundColor
    ) {
        Row(
            Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (letter.isNotBlank()) {
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(badgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        letter,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = if (isSelected || isCorrect != null) Color.White else Color.Gray
                    )
                }
                Spacer(Modifier.width(12.dp))
            }
            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                MathTextRenderer(
                    text = text,
                    textStyle = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                )
                QuestionImage(imageUrl = imageUrl)
            }
        }
    }
}
