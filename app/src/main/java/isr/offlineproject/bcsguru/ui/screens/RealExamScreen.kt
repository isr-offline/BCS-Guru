package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import isr.offlineproject.bcsguru.utils.performAnswerHaptic
import isr.offlineproject.bcsguru.utils.rememberShuffledIndices
import isr.offlineproject.bcsguru.ui.screens.QuestionImage
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun RealExamScreen(viewModel: QuestionViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val questions = uiState.questions
    val remainingTime = uiState.remainingTimeSeconds ?: 0
    val scope = rememberCoroutineScope()
    // Haptic tap feedback — correct vs wrong buzz differently WITHOUT revealing
    // the answer (Real mode never shows it until submit).
    val hapticView = LocalView.current
    val hapticEnabled = uiState.userSettings.hapticFeedback
    
    // Screen is shared by Real BCS and (per the Live Test screen preference)
    // Live Tests — show the actual mode so the title never mislabels it.
    val modeLabel = when (uiState.examMode) {
        "Real" -> "Real BCS Exam"
        "Live" -> "Live Test"
        "Model" -> "Model Test"
        else -> uiState.examMode
    }

    // Group questions by subject
    val groupedQuestions = remember(questions) {
        questions.groupBy { it.subject }
    }
    val subjects = remember(groupedQuestions) {
        groupedQuestions.keys.toList()
    }
    // Optimization: limit offscreen pages to 1 to reduce memory usage and initial load time
    val pagerState = androidx.compose.foundation.pager.rememberPagerState(
        initialPage = 0,
        initialPageOffsetFraction = 0f,
        pageCount = { subjects.size }
    )
    
    var showExitDialog by remember { mutableStateOf(false) }
    var showSubmitDialog by remember { mutableStateOf(false) }

    androidx.activity.compose.BackHandler {
        showExitDialog = true
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text("পরীক্ষা থেকে বের হতে চান?") },
            text = { Text("আপনি কি নিশ্চিত যে আপনি পরীক্ষাটি শেষ না করেই বের হতে চান? আপনার বর্তমান অগ্রগতি সংরক্ষিত হবে না।") },
            confirmButton = {
                TextButton(onClick = { viewModel.navigateTo(MainScreen.HOME) }) {
                    Text("বের হয়ে যান", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text("ফিরে যান")
                }
            }
        )
    }

    if (showSubmitDialog) {
        val answeredCount = uiState.currentSelectedAnswers.size
        val unansweredCount = questions.size - answeredCount
        
        AlertDialog(
            onDismissRequest = { showSubmitDialog = false },
            title = { Text("পরীক্ষা সাবমিট করতে চান?") },
            text = { 
                Column {
                    Text("আপনি কি নিশ্চিত যে আপনি আপনার উত্তরপত্র জমা দিতে চান?")
                    Spacer(Modifier.height(16.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("মোট প্রশ্ন:", style = MaterialTheme.typography.bodyMedium)
                                Text("${questions.size}", fontWeight = FontWeight.Bold)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("উত্তর দিয়েছেন:", style = MaterialTheme.typography.bodyMedium)
                                Text("$answeredCount", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("বাকি আছে:", style = MaterialTheme.typography.bodyMedium)
                                Text("$unansweredCount", fontWeight = FontWeight.Bold, color = if (unansweredCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { 
                    showSubmitDialog = false
                    viewModel.submitExam() 
                }) {
                    Text("সাবমিট করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSubmitDialog = false }) {
                    Text("বাতিল")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Column {
                        Text(modeLabel, style = MaterialTheme.typography.titleMedium)
                        Text("${questions.size} Questions", style = MaterialTheme.typography.labelSmall)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { showExitDialog = true }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
                actions = {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 16.dp)) {
                        Icon(Icons.Default.Timer, null, tint = if (remainingTime < 300) Color.Red else MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = String.format("%02d:%02d", remainingTime / 60, remainingTime % 60),
                            fontWeight = FontWeight.Bold,
                            color = if (remainingTime < 300) Color.Red else MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.width(16.dp))
                        Button(
                            onClick = { showSubmitDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text("Submit")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            // Scrollable Tab Row
            if (subjects.isNotEmpty()) {
                ScrollableTabRow(
                    selectedTabIndex = pagerState.currentPage,
                    edgePadding = 16.dp,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.primary,
                    indicator = { tabPositions ->
                        if (pagerState.currentPage < tabPositions.size) {
                            TabRowDefaults.SecondaryIndicator(
                                Modifier.tabIndicatorOffset(tabPositions[pagerState.currentPage]),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                ) {
                    subjects.forEachIndexed { index, subject ->
                        Tab(
                            selected = pagerState.currentPage == index,
                            onClick = { 
                                scope.launch {
                                    pagerState.animateScrollToPage(index)
                                }
                            },
                            text = { 
                                val count = groupedQuestions[subject]?.size ?: 0
                                Text("$subject ($count)") 
                            }
                        )
                    }
                }

                // Horizontal Pager for Subject Content
                androidx.compose.foundation.pager.HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.weight(1f),
                    beyondViewportPageCount = 1 // Keep 1 page on either side for smoother swiping, but not too many
                ) { page ->
                    val subject = subjects.getOrNull(page)
                    if (subject != null) {
                        val subjectQs = groupedQuestions[subject] ?: emptyList()
                        
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            itemsIndexed(subjectQs, key = { _, q -> q.id }) { _, question ->
                                val globalIndex = questions.indexOf(question)
                                RealQuestionItem(
                                    index = globalIndex + 1,
                                    question = question,
                                    selectedOption = uiState.currentSelectedAnswers[question.id],
                                    onOptionSelected = { opIndex -> 
                                        viewModel.answerQuestion(opIndex, globalIndex)
                                        if (hapticEnabled) {
                                            performAnswerHaptic(hapticView, opIndex == question.correctAnswer)
                                        }
                                    },
                                    shuffleOptions = uiState.userSettings.shuffleOptions
                                )
                            }
                            
                            item {
                                Spacer(Modifier.height(80.dp)) // Bottom padding for FAB/Navigation
                            }
                        }
                    }
                }
            } else {
                 Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                     Text("No questions available")
                 }
            }
        }
    }
}

@Composable
fun RealQuestionItem(
    index: Int,
    question: isr.offlineproject.bcsguru.model.Question,
    selectedOption: Int?,
    onOptionSelected: (Int) -> Unit,
    shuffleOptions: Boolean = true
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            // Updated to use MathTextRenderer for question text
            isr.offlineproject.bcsguru.ui.components.MathTextRenderer(
                text = "$index. ${question.question}",
                textStyle = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            
            QuestionImage(imageUrl = question.questionImg)

            Spacer(Modifier.height(12.dp))
            
            // Options (shuffled)
            val shuffledIndices = rememberShuffledIndices(question.id, question.options, shuffleOptions)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                shuffledIndices.forEachIndexed { displayIndex, originalIndex ->
                    val option = question.options[originalIndex]
                    val isSelected = selectedOption == originalIndex
                    
                    Surface(
                        onClick = { if (selectedOption == null) onOptionSelected(originalIndex) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        border = if (isSelected) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = null, // Handled by Surface
                                colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary)
                            )
                            Spacer(Modifier.width(8.dp))
                            // Updated to use MathTextRenderer for options
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                                isr.offlineproject.bcsguru.ui.components.MathTextRenderer(
                                    text = option,
                                    textStyle = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                                val optionImg = when (originalIndex) {
                                    0 -> question.opt1Img
                                    1 -> question.opt2Img
                                    2 -> question.opt3Img
                                    else -> question.opt4Img
                                }
                                QuestionImage(imageUrl = optionImg)
                            }
                        }
                    }
                }
            }
        }
    }
}
