package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.ui.draw.clip
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.model.Question
import isr.offlineproject.bcsguru.utils.performActionTick
import isr.offlineproject.bcsguru.utils.performAnswerHaptic
import isr.offlineproject.bcsguru.utils.performLightTick
import isr.offlineproject.bcsguru.ui.components.CopyExplanationButton
import isr.offlineproject.bcsguru.ui.components.DictionarySheet
import isr.offlineproject.bcsguru.ui.components.SpeakButton
import isr.offlineproject.bcsguru.ui.components.MathTextRenderer
import isr.offlineproject.bcsguru.utils.rememberShuffledIndices
import isr.offlineproject.bcsguru.ui.screens.QuestionImage
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText
import isr.offlineproject.bcsguru.ui.theme.amoledDivider

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartStudyMcqItem(
    index: Int,
    question: Question,
    isRemembered: Boolean,
    isRead: Boolean,
    onRememberToggle: (String) -> Unit,
    onReadToggle: (String, Boolean) -> Unit,
    onOptionClick: (String) -> Unit,
    onToggleProblematic: ((Question) -> Unit)? = null,
    isProblematic: Boolean = false,
    isInSearchHistory: Boolean = false,
    onAddToSearchHistory: (() -> Unit)? = null,
    shuffleOptions: Boolean = true,
    // Haptic (vibration) tap feedback — gated by the settings toggle.
    hapticsEnabled: Boolean = true,
    duplicateVariants: List<Question> = emptyList(),
    onAnswerSelected: ((String, Boolean) -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    val hapticView = LocalView.current
    var showAnswer by remember { mutableStateOf(false) }
    var showExplanation by remember { mutableStateOf(false) }
    var showStatsPopup by remember { mutableStateOf(false) }
    var showDuplicateVariants by remember { mutableStateOf(false) }
    var selectedOption by remember { mutableStateOf<Int?>(null) }
    var searchQuery by remember { mutableStateOf<String?>(null) }
    var showDictionary by remember { mutableStateOf(false) }
    var showVariantsSheet by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }
    // Bumped when the user saves a note from the web sheet so the saved-note
    // card below re-reads the store and appears immediately.
    var noteVersion by remember { mutableIntStateOf(0) }

    val actualShowAnswer = showAnswer || selectedOption != null

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(3.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, amoledSurface(Color(0xFFEEEEEE)))
    ) {
        if (isRead) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(amoledSurface(Color(0xFFF5F5F5)))
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("পঠিত", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
            }
        }
        Column(modifier = Modifier.padding(16.dp)) {
            // Header: Index, Duplicate Variants Badge, and Read Checkbox
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${index + 1}.",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (duplicateVariants.isNotEmpty()) {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showDuplicateVariants = !showDuplicateVariants },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(13.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "একই প্রশ্ন (+${duplicateVariants.size})",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Icon(
                                    imageVector = if (showDuplicateVariants) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            haptic.performLightTick(hapticsEnabled)
                            showInfoDialog = true
                        },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = "প্রশ্নের তথ্য",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Checkbox(
                        checked = isRead,
                        onCheckedChange = {
                            onReadToggle(question.id, it)
                            haptic.performActionTick(hapticsEnabled)
                        },
                        colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Question Text
            MathTextRenderer(
                text = question.question,
                textStyle = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            
            QuestionImage(imageUrl = question.questionImg)

            AnimatedVisibility(visible = showDuplicateVariants && duplicateVariants.isNotEmpty()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            haptic.performLightTick(hapticsEnabled)
                            showVariantsSheet = true
                        },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "একই প্রশ্নের অন্যান্য রূপ (${duplicateVariants.size}টি):",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "সব দেখুন",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        duplicateVariants.forEach { variant ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "•",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                MathTextRenderer(
                                    text = variant.question,
                                    textStyle = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Options (shuffled to prevent position-based guessing)
            val optionsBangla = listOf("ক", "খ", "গ", "ঘ", "ঙ")
            val shuffledIndices = rememberShuffledIndices(question.id, question.options, shuffleOptions)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            shuffledIndices.forEachIndexed { displayIndex, originalIndex ->
                    val option = question.options[originalIndex]
                    val isCorrect = originalIndex == question.correctAnswer
                    val isSelected = selectedOption == originalIndex
                    
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                when {
                                    actualShowAnswer && isCorrect -> amoledSurface(Color(0xFFE8F5E9))
                                    isSelected && !isCorrect -> amoledSurface(Color(0xFFFFEBEE))
                                    else -> Color.Transparent
                                }
                            )
                            .border(
                                width = 1.dp,
                                color = when {
                                    actualShowAnswer && isCorrect -> amoledAccent(Color(0xFF4CAF50))
                                    isSelected && !isCorrect -> amoledAccent(Color(0xFFEF5350))
                                    else -> amoledSurface(Color(0xFFE0E0E0))
                                },
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable(enabled = selectedOption == null) {
                                selectedOption = originalIndex
                                showExplanation = true
                                onOptionClick(question.id)
                                onAnswerSelected?.invoke(question.id, isCorrect)
                                // Right vs wrong buzz — same Confirm/Reject
                                // distinction as the exam screens.
                                if (hapticsEnabled) {
                                    performAnswerHaptic(hapticView, isCorrect)
                                }
                            }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            modifier = Modifier.size(24.dp),
                            shape = CircleShape,
                            color = when {
                                actualShowAnswer && isCorrect -> amoledAccent(Color(0xFF4CAF50))
                                isSelected && !isCorrect -> amoledAccent(Color(0xFFEF5350))
                                else -> amoledSurface(Color(0xFFF5F5F5))
                            },
                            border = androidx.compose.foundation.BorderStroke(1.dp, amoledSurface(Color(0xFFBDBDBD)))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = optionsBangla[displayIndex],
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (actualShowAnswer && isCorrect || (isSelected && !isCorrect)) Color.White else Color.Black
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            MathTextRenderer(
                                text = option, 
                                textStyle = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val optImg = when (originalIndex) {
                                0 -> question.opt1Img
                                1 -> question.opt2Img
                                2 -> question.opt3Img
                                else -> question.opt4Img
                            }
                            QuestionImage(imageUrl = optImg)
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left Actions: Answer and Stats
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            showAnswer = !showAnswer
                            haptic.performActionTick(hapticsEnabled)
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier.height(36.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (actualShowAnswer) MaterialTheme.colorScheme.primary else amoledSurface(Color(0xFFF5F5F5))
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            "উত্তর", 
                            color = if (actualShowAnswer) Color.White else Color.Black,
                            fontSize = 13.sp
                        )
                    }

                    IconButton(
                        onClick = { showStatsPopup = true },
                        modifier = Modifier.size(36.dp).background(amoledSurface(Color(0xFFF5F5F5)), RoundedCornerShape(8.dp))
                    ) {
                        Icon(Icons.Default.PieChart, contentDescription = "Stats", tint = Color.Gray, modifier = Modifier.size(20.dp))
                    }
                }

                // Right Actions: Search, Dictionary, Explanation and Love/Bookmark
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    // Search button — opens SearchWebSheet with question text
                    IconButton(
                        onClick = { searchQuery = question.question },
                        modifier = Modifier.size(36.dp).background(amoledSurface(Color(0xFFE0F2FE)), RoundedCornerShape(8.dp))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "সার্চ",
                            tint = amoledText(Color(0xFF0284C7)),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Dictionary button
                    IconButton(
                        onClick = { showDictionary = true },
                        modifier = Modifier.size(36.dp).background(amoledSurface(Color(0xFFEDE9FE)), RoundedCornerShape(8.dp))
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = "অভিধান",
                            tint = amoledText(Color(0xFF7C3AED)), modifier =  Modifier.size(20.dp)
                        )
                    }

                    Button(
                        onClick = { showExplanation = !showExplanation },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier.height(36.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = amoledSurface(Color(0xFFF5F5F5))),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("ব্যাখ্যা", color = amoledText(Color.Black), fontSize = 13.sp)
                    }

                    // Love/Favorite icon
                    IconButton(
                        onClick = {
                            onRememberToggle(question.id)
                            haptic.performActionTick(hapticsEnabled)
                        },
                        modifier = Modifier.size(36.dp).background(amoledSurface(Color(0xFFF5F5F5)), RoundedCornerShape(8.dp))
                    ) {
                        Icon(
                            imageVector = if (isRemembered) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "মনে রাখুন",
                            tint = if (isRemembered) amoledText(Color(0xFFEF4444)) else Color(0xFF9CA3AF),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Subject Tag
            Surface(
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.05f),
                shape = RoundedCornerShape(4.dp),
                border = androidx.compose.foundation.BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
            ) {
                Text(
                    text = question.subject,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }

            // ── Correct-answer card: appears the moment the user answers
            // (option tapped or "উত্তর" pressed) — shows which option is right
            // before the explanation, so the reading flow always reveals it.
            AnimatedVisibility(visible = actualShowAnswer) {
                val correctDisplayIndex = shuffledIndices.indexOf(question.correctAnswer)
                val correctLetter = if (correctDisplayIndex in 0..3)
                    listOf("ক", "খ", "গ", "ঘ")[correctDisplayIndex] else ""
                val correctText = question.options.getOrNull(question.correctAnswer)
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = amoledSurface(Color(0xFFE8F5E9)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, amoledAccent(Color(0xFF4CAF50)))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = amoledAccent(Color(0xFF2E7D32)),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                "সঠিক উত্তর: $correctLetter",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = amoledText(Color(0xFF1B5E20))
                            )
                            if (correctText != null) {
                                Spacer(Modifier.height(2.dp))
                                MathTextRenderer(
                                    text = correctText,
                                    textStyle = MaterialTheme.typography.bodyMedium,
                                    color = amoledText(Color(0xFF2E7D32))
                                )
                            }
                        }
                    }
                }
            }

            // Animated Explanation
            AnimatedVisibility(visible = showExplanation) {
                Column(modifier = Modifier.padding(top = 16.dp)) {
                    HorizontalDivider(
 color = amoledDivider(Color(0xFFEEEEEE)))
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "ব্যাখ্যা:", 
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = amoledText(Color(0xFF424242))
                        )
                        // Copy keeps the exact formatting (bold/italic + $math$) —
                        // not a stripped, unformatted plain-text dump.
                        if (!question.explanation.isNullOrBlank()) {
                            CopyExplanationButton(text = question.explanation)
                            SpeakButton(text = question.explanation)
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    MathTextRenderer(
                        text = question.explanation ?: "কোনো ব্যাখ্যা নেই।",
                        textStyle = MaterialTheme.typography.bodyMedium,
                        color = amoledText(Color(0xFF424242))
                    )
                    QuestionImage(imageUrl = question.explanationImg)

                    // User's own saved explanation (copied from the web browser) —
                    // shown in addition to the database explanation, never instead.
                    Spacer(Modifier.height(10.dp))
                    SavedQuestionNote(questionId = question.id, version = noteVersion)
                }
            }
        }
    }

    if (showStatsPopup) {
        AlertDialog(
            onDismissRequest = { showStatsPopup = false },
            title = { 
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Insights, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("প্রশ্ন বিশ্লেষণ") 
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    val difficultyValue = when(question.difficulty?.lowercase()) {
                        "easy" -> 0.3f
                        "hard" -> 0.9f
                        else -> 0.6f
                    }
                    val importanceValue = when(question.importance?.lowercase()) {
                        "low" -> 0.3f
                        "high" -> 0.9f
                        else -> 0.6f
                    }

                    StatBar(
                        label = "কাঠিন্যতা: ${question.difficulty ?: "Medium"}",
                        progress = difficultyValue,
                        color = when {
                            difficultyValue < 0.4f -> amoledAccent(Color(0xFF4CAF50))
                            difficultyValue < 0.7f -> amoledAccent(Color(0xFFFFB300))
                            else -> amoledAccent(Color(0xFFF44336))
                        }
                    )

                    StatBar(
                        label = "গুরুত্ব: ${question.importance ?: "Normal"}",
                        progress = importanceValue,
                        color = amoledAccent(Color(0xFF2196F3))
                    )

                    // Simulated Correct Answer Rate
                    val simulatedRate = remember(question.id) {
                        val base = 0.5f
                        val diffMod = when(question.difficulty?.lowercase()) {
                            "easy" -> 0.2f
                            "hard" -> -0.15f
                            else -> 0.0f
                        }
                        val impMod = when(question.importance?.lowercase()) {
                            "low" -> 0.1f
                            "high" -> -0.1f
                            else -> 0.0f
                        }
                        // Deterministic random based on ID hash
                        val randomMod = (question.id.hashCode() % 20) / 100f - 0.1f // +/- 0.10
                        
                        (base + diffMod + impMod + randomMod).coerceIn(0.1f, 0.95f)
                    }

                    StatBar(
                        label = "সঠিক উত্তরের হার",
                        progress = simulatedRate,
                        color = amoledAccent(Color(0xFF9C27B0))
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showStatsPopup = false }) {
                    Text("বন্ধ করুন")
                }
            },
            shape = RoundedCornerShape(24.dp),
            containerColor = amoledSurface(Color.White)
        )
    }

    // ── Search Web Sheet ──
    searchQuery?.let { query ->
        SearchWebSheet(
            query = query,
            browserQuery = question.searchTextWithOptions(),
            onDismiss = { searchQuery = null },
            questionId = question.id,
            isProblematic = isProblematic,
            isInSearchHistory = isInSearchHistory,
            onToggleProblematic = onToggleProblematic?.let { { it(question) } },
            onAddToSearchHistory = onAddToSearchHistory,
            onExplanationSaved = { noteVersion++ }
        )
    }

    // ── Offline Dictionary Sheet ──
    if (showDictionary) {
        val allText = remember(question) {
            buildString {
                append(question.question).append(" ")
                question.options.forEach { append(it).append(" ") }
                question.explanation?.let { append(it).append(" ") }
            }
        }
        DictionarySheet(
            text = allText,
            onDismiss = { showDictionary = false }
        )
    }

    // ── Question Info Dialog ──
    if (showInfoDialog) {
        val context = androidx.compose.ui.platform.LocalContext.current
        val isDeveloperMode = remember(showInfoDialog) {
            isr.offlineproject.bcsguru.data.UserSettingsStore.isDeveloperModeEnabled(context)
        }
        val optionsBangla = listOf("ক", "খ", "গ", "ঘ", "ঙ")
        val examSourceText = question.examName?.takeIf { it.isNotBlank() }
            ?: listOfNotNull(question.category, question.subcategory)
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
                .joinToString(" › ")
                .ifBlank { "সাধারণ প্রশ্নব্যাংক" }

        val publicRows = buildList {
            add("পাবলিক পরীক্ষা / উৎস" to examSourceText)
            question.examDate?.takeIf { it.isNotBlank() }?.let { add("পরীক্ষার তারিখ" to it) }
            if (question.subject.isNotBlank()) add("বিষয়" to question.subject)
            question.topic?.takeIf { it.isNotBlank() }?.let { add("টপিক" to it) }
        }
        val developerMetadataRows = if (isDeveloperMode) {
            buildList {
                add("প্রশ্ন আইডি" to question.id)
                question.category?.takeIf { it.isNotBlank() }?.let { add("ক্যাটাগরি" to it) }
                question.subcategory?.takeIf { it.isNotBlank() }?.let { add("সাব-ক্যাটাগরি" to it) }
                if (question.difficulty.isNotBlank()) add("কঠিন্য" to question.difficulty)
                question.importance?.takeIf { it.isNotBlank() }?.let { add("গুরুত্ব" to it) }
                add("সঠিক অপশন" to optionsBangla.getOrElse(question.correctAnswer) { "${question.correctAnswer + 1}" })
                if (duplicateVariants.isNotEmpty()) add("একই প্রশ্নের রূপ" to "${duplicateVariants.size}টি")
            }
        } else emptyList()

        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = { Text("প্রশ্নের তথ্য", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    publicRows.forEach { (label, value) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(0.44f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = value,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(0.56f)
                            )
                        }
                    }
                    if (developerMetadataRows.isNotEmpty()) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Text(
                            text = "ডেভেলপার মেটাডেটা",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        developerMetadataRows.forEach { (label, value) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(0.44f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = value,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(0.56f)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showInfoDialog = false }) {
                    Text("বন্ধ করুন")
                }
            },
            dismissButton = if (isDeveloperMode) {
                {
                    TextButton(
                        onClick = {
                            val copyText = buildString {
                                appendLine("প্রশ্ন: ${question.question}")
                                (publicRows + developerMetadataRows).forEach { (k, v) ->
                                    appendLine("$k: $v")
                                }
                            }.trim()
                            val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                            cm.setPrimaryClip(android.content.ClipData.newPlainText("Question Info", copyText))
                            android.widget.Toast.makeText(context, "প্রশ্নের তথ্য কপি করা হয়েছে", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text("কপি করুন")
                    }
                }
            } else null,
            shape = RoundedCornerShape(22.dp),
            containerColor = amoledSurface(Color.White)
        )
    }

    // ── Duplicate / Same-Type Questions Sheet ──
    if (showVariantsSheet && duplicateVariants.isNotEmpty()) {
        val allVariants = remember(question, duplicateVariants) { listOf(question) + duplicateVariants }
        val optionsBangla = listOf("ক", "খ", "গ", "ঘ", "ঙ")
        ModalBottomSheet(
            onDismissRequest = { showVariantsSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "একই প্রশ্নের সকল রূপ (${allVariants.size}টি)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "উত্তর ও ব্যাখ্যাসহ",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = { showVariantsSheet = false }) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 560.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(allVariants, key = { idx, q -> "${q.id}_$idx" }) { idx, variant ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (idx == 0) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        color = if (idx == 0) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.secondaryContainer,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = if (idx == 0) "মূল প্রশ্ন" else "রূপ $idx",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (idx == 0) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    variant.examName?.takeIf { it.isNotBlank() }?.let { exam ->
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = exam,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }

                                MathTextRenderer(
                                    text = variant.question,
                                    textStyle = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                QuestionImage(imageUrl = variant.questionImg)

                                // Options with correct answer highlighted
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    variant.options.forEachIndexed { optIdx, optText ->
                                        val isCorrect = optIdx == variant.correctAnswer
                                        val label = optionsBangla.getOrElse(optIdx) { "${optIdx + 1}" }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(
                                                    if (isCorrect) amoledSurface(Color(0xFFE8F5E9))
                                                    else Color.Transparent
                                                )
                                                .padding(horizontal = 8.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = "$label.",
                                                fontWeight = FontWeight.Bold,
                                                color = if (isCorrect) amoledText(Color(0xFF1B5E20))
                                                else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Box(modifier = Modifier.weight(1f)) {
                                                MathTextRenderer(
                                                    text = optText,
                                                    textStyle = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = if (isCorrect) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (isCorrect) amoledText(Color(0xFF1B5E20))
                                                    else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                            if (isCorrect) {
                                                Icon(
                                                    imageVector = Icons.Default.CheckCircle,
                                                    contentDescription = "সঠিক উত্তর",
                                                    tint = amoledAccent(Color(0xFF10B981)),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                // Explanation
                                val expl = variant.explanation?.trim().orEmpty()
                                if (expl.isNotEmpty() || !variant.explanationImg.isNullOrBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "ব্যাখ্যা:",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            if (expl.isNotEmpty()) {
                                                MathTextRenderer(
                                                    text = expl,
                                                    textStyle = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                            QuestionImage(imageUrl = variant.explanationImg)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBar(label: String, progress: Float, color: Color) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = Color.DarkGray)
            Text("${(progress * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp)),
            color = color,
            trackColor = color.copy(alpha = 0.15f)
        )
    }
}

@Composable
fun ReadingScoreBanner(
    correctCount: Int,
    answeredCount: Int,
    totalCount: Int,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val safeTotal = totalCount.coerceAtLeast(1)
    val progress = (correctCount.toFloat() / safeTotal).coerceIn(0f, 1f)
    val accuracy = if (answeredCount > 0) ((correctCount * 100f) / answeredCount).toInt() else 0
    val green = amoledAccent(Color(0xFF10B981))

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = green,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "সঠিক উত্তর: $correctCount / $totalCount",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (answeredCount > 0) {
                        Text(
                            text = "উত্তর: $answeredCount • $accuracy%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        IconButton(
                            onClick = onReset,
                            modifier = Modifier.size(22.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "রিসেট",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = green,
                trackColor = green.copy(alpha = 0.15f)
            )
        }
    }
}
