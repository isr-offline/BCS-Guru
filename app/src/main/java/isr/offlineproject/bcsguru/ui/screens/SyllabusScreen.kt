package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*

import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.*
import androidx.activity.compose.BackHandler
import androidx.compose.ui.platform.LocalContext


import isr.offlineproject.bcsguru.model.SyllabusNode
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.ui.theme.t
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import isr.offlineproject.bcsguru.utils.BanglaSearchUtils
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledText

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun SyllabusScreen(
    viewModel: QuestionViewModel,
    listState: LazyListState = rememberLazyListState()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    
    // Syllabus Tree State (Persisted in ViewModel so returning from Learning
    // lands back on the exact topic folder instead of resetting to root)
    val (pathStack, syllabusNodes) = remember(uiState.syllabusTree, uiState.syllabusDrillPath) {
        val stack = mutableListOf<SyllabusNode>()
        var current = uiState.syllabusTree
        for (title in uiState.syllabusDrillPath) {
            val match = current.firstOrNull { it.title == title }
            if (match?.children != null) {
                stack.add(match)
                current = match.children
            } else {
                break
            }
        }
        stack.toList() to current
    }
    
    var showOnlyRemembered by remember { mutableStateOf(false) }
    var showPostmanInstallDialog by remember { mutableStateOf(false) }

    // Batch selection state
    var isBatchMode by remember { mutableStateOf(false) }
    var selectedTopicPaths by remember { mutableStateOf(emptySet<String>()) }
    var selectedTopicFullPaths by remember { mutableStateOf(emptyMap<String, List<String>>()) }
    var showBatchCountDialog by remember { mutableStateOf(false) }
    var showBatchReadingDialog by remember { mutableStateOf(false) }




    BackHandler(enabled = true) {
        if (isBatchMode) {
            isBatchMode = false
            selectedTopicPaths = emptySet()
            selectedTopicFullPaths = emptyMap()
        } else if (uiState.syllabusTab == 0 && pathStack.isNotEmpty()) {
            viewModel.popSyllabusNode()
        } else if (uiState.syllabusTab == 1 && uiState.selectedSyllabusBcsSet != null) {
            viewModel.selectSyllabusBcsSet(null)
        } else if (uiState.syllabusTab == 1 && uiState.selectedPrimaryYear != null) {
            viewModel.selectPrimaryYear(null)
        } else if (uiState.syllabusTab == 1 && uiState.selectedQuestionBankCategory != null) {
            viewModel.setQuestionBankCategory(null)
        } else if (uiState.syllabusTab != 0) {
            viewModel.setSyllabusTab(0)
        } else {
            // Root back: return to the smart study planner this screen was
            // reached from (planner → topic → Learning → syllabus), or Home.
            viewModel.navigateBackFromSyllabus()
        }
    }

    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            Column {
                TopAppBar(
                    title = { 
                        Column {
                            Text(
                                text = if (uiState.syllabusTab == 0) t("সিলেবাস ও পড়াশোনা") else t("প্রশ্ন ব্যাংক"),
                                style = MaterialTheme.typography.titleMedium
                            )
                            if (uiState.syllabusTab == 0 && pathStack.isNotEmpty()) {
                                Text(
                                    text = pathStack.joinToString(" > ") { it.title },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1
                                )
                            } else if (uiState.syllabusTab == 1 && uiState.selectedSyllabusBcsSet != null) {
                                val selectedSet = uiState.selectedSyllabusBcsSet ?: ""
                                Text(
                                    text = selectedSet,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else if (uiState.syllabusTab == 1 && uiState.selectedPrimaryYear != null) {
                                Text(
                                    text = "${uiState.selectedPrimaryYear}" + t(" সালের পরীক্ষা"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = {
                            if (uiState.syllabusTab == 0 && pathStack.isNotEmpty()) {
                                viewModel.popSyllabusNode()
                            } else if (uiState.syllabusTab == 1 && uiState.selectedSyllabusBcsSet != null) {
                                viewModel.selectSyllabusBcsSet(null)
                            } else if (uiState.syllabusTab == 1 && uiState.selectedPrimaryYear != null) {
                                viewModel.selectPrimaryYear(null)
                            } else if (uiState.syllabusTab == 1 && uiState.selectedQuestionBankCategory != null) {
                                viewModel.setQuestionBankCategory(null)
                            } else {
                                viewModel.navigateBackFromSyllabus()
                            }
                        }) {
                            Icon(
                                if ((uiState.syllabusTab == 0 && pathStack.isNotEmpty()) || 
                                    (uiState.syllabusTab == 1 && (uiState.selectedSyllabusBcsSet != null || uiState.selectedPrimaryYear != null || uiState.selectedQuestionBankCategory != null))) 
                                    Icons.AutoMirrored.Filled.ArrowBack else Icons.Default.Menu,
                                contentDescription = "Back"
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    scrollBehavior = scrollBehavior
                )
                
                // Tabs moved into topBar so they scroll away with it
                if (!(uiState.syllabusTab == 1 && uiState.selectedSyllabusBcsSet != null)) {
                    TabRow(
                        selectedTabIndex = uiState.syllabusTab,
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.primary,
                        divider = {}
                    ) {
                        Tab(
                            selected = uiState.syllabusTab == 0,
                            onClick = { viewModel.setSyllabusTab(0) },
                            text = { Text(t("সিলেবাস")) }
                        )
                        Tab(
                            selected = uiState.syllabusTab == 1,
                            onClick = { viewModel.setSyllabusTab(1) },
                            text = { Text(t("প্রশ্ন ব্যাংক")) }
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
                .background(MaterialTheme.colorScheme.background)
        ) {
            if (uiState.syllabusTab == 0) {
                // --- Syllabus View ---
                // Filter Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = showOnlyRemembered,
                        onClick = { showOnlyRemembered = !showOnlyRemembered },
                        label = { Text(t("মনে রাখা টপিক")) },
                        leadingIcon = {
                            if (showOnlyRemembered) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    )
                    FilterChip(
                        selected = isBatchMode,
                        onClick = {
                            isBatchMode = !isBatchMode
                            if (!isBatchMode) {
                                selectedTopicPaths = emptySet()
                                selectedTopicFullPaths = emptyMap()
                            }
                        },
                        label = { Text(t("ব্যাচ নির্বাচন")) },
                        leadingIcon = {
                            Icon(
                                if (isBatchMode) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                }

                // Select All / Deselect All row when in batch mode
                if (isBatchMode) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val topicNodes = remember(syllabusNodes) {
                            syllabusNodes.filter { it.isTopic }
                        }
                        AssistChip(
                            onClick = {
                                val newPaths = mutableSetOf<String>()
                                val newFullPaths = mutableMapOf<String, List<String>>()
                                topicNodes.forEach { node ->
                                    val fullPathStr = (pathStack + node).joinToString(" > ") { it.title }
                                    val fullPath = (pathStack + node).map { it.title }
                                    newPaths.add(fullPathStr)
                                    newFullPaths[fullPathStr] = fullPath
                                }
                                selectedTopicPaths = selectedTopicPaths + newPaths
                                selectedTopicFullPaths = selectedTopicFullPaths + newFullPaths
                            },
                            label = { Text(t("সব নির্বাচন")) },
                            leadingIcon = { Icon(Icons.Default.SelectAll, null, modifier = Modifier.size(16.dp)) }
                        )
                        AssistChip(
                            onClick = {
                                selectedTopicPaths = emptySet()
                                selectedTopicFullPaths = emptyMap()
                            },
                            label = { Text(t("সব বাতিল")) },
                            leadingIcon = { Icon(Icons.Default.Deselect, null, modifier = Modifier.size(16.dp)) }
                        )
                        Spacer(Modifier.weight(1f))
                        if (selectedTopicPaths.isNotEmpty()) {
                            Text(
                                text = "${selectedTopicPaths.size}" + t("টি টপিক নির্বাচিত"),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                }

                Box(
                    Modifier
                        .fillMaxSize()
                        .weight(1f)
                ) {
                    androidx.compose.animation.AnimatedContent(
                        targetState = pathStack,
                        transitionSpec = {
                            if (targetState.size >= initialState.size) {
                                (slideInHorizontally { width -> width } + fadeIn()).togetherWith(slideOutHorizontally { width -> -width } + fadeOut())
                            } else {
                                (slideInHorizontally { width -> -width } + fadeIn()).togetherWith(slideOutHorizontally { width -> width } + fadeOut())
                            }.using(SizeTransform(clip = false))
                        }, label = "syllabusTransition"
                    ) { targetPathStack ->
                        val targetNodes = targetPathStack.lastOrNull()?.children ?: uiState.syllabusTree
                        val filteredNodes = remember(targetNodes, targetPathStack, showOnlyRemembered, uiState.rememberedTopicPaths) {
                            if (showOnlyRemembered) {
                                targetNodes.filter { node ->
                                    if (node.isTopic) {
                                        val fullPathStr = (targetPathStack + node).joinToString(" > ") { it.title }
                                        uiState.rememberedTopicPaths.contains(fullPathStr)
                                    } else {
                                        true
                                    }
                                }
                            } else {
                                targetNodes
                            }
                        }

                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 16.dp, end = 16.dp, top = 16.dp,
                                bottom = if (isBatchMode && selectedTopicPaths.isNotEmpty()) 80.dp else 16.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(filteredNodes) { node ->
                                val fullPathStr = (targetPathStack + node).joinToString(" > ") { it.title }
                                val fullPath = (targetPathStack + node).map { it.title }
                                SyllabusNodeCard(
                                    node = node,
                                    isRemembered = uiState.rememberedTopicPaths.contains(fullPathStr),
                                    isRead = uiState.readTopicPaths.contains(fullPathStr),
                                    isSelectionMode = isBatchMode,
                                    isSelected = selectedTopicPaths.contains(fullPathStr),
                                    onRememberToggle = { viewModel.toggleRememberTopic(fullPathStr) },
                                    onReadToggle = { viewModel.toggleReadTopic(fullPathStr) },
                                    onGenerateMcq = if (node.isTopic) {
                                        {
                                            isr.offlineproject.bcsguru.utils.McqPostmanUtils.launchMcqPostmanForTopic(
                                                context = context,
                                                path = fullPath,
                                                onNotInstalled = { showPostmanInstallDialog = true }
                                            )
                                        }
                                    } else null,
                                    onSelectionToggle = {
                                        if (selectedTopicPaths.contains(fullPathStr)) {
                                            selectedTopicPaths = selectedTopicPaths - fullPathStr
                                            selectedTopicFullPaths = selectedTopicFullPaths - fullPathStr
                                        } else {
                                            selectedTopicPaths = selectedTopicPaths + fullPathStr
                                            selectedTopicFullPaths = selectedTopicFullPaths + (fullPathStr to fullPath)
                                        }
                                    },
                                    onLongClick = {
                                        isBatchMode = true
                                        selectedTopicPaths = setOf(fullPathStr)
                                        selectedTopicFullPaths = mapOf(fullPathStr to fullPath)
                                    }
                                ) {
                                    if (node.isTopic) {
                                        viewModel.loadPdfLibrary(fullPath)
                                    } else if (node.children != null) {
                                        viewModel.pushSyllabusNode(node.title)
                                    }
                                }
                            }
                        }
                    }

                    // Bottom action bar for batch mode
                    if (isBatchMode && selectedTopicPaths.isNotEmpty()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomCenter),
                            shadowElevation = 8.dp,
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 3.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Batch Practice button
                                Button(
                                    onClick = { showBatchCountDialog = true },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Quiz, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(t("ব্যাচ অনুশীলন"))
                                }
                                // Batch Reading button
                                OutlinedButton(
                                    onClick = { showBatchReadingDialog = true },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.MenuBook, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(t("একত্রে পড়ুন"))
                                }
                            }
                        }
                    }
                }

                // Batch question count dialog
                if (showBatchCountDialog) {
                    AlertDialog(
                        onDismissRequest = { showBatchCountDialog = false },
                        title = { Text(t("কয়টি প্রশ্ন?")) },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(20, 30, 50, -1).forEach { questionCount ->
                                    OutlinedButton(
                                        onClick = {
                                            showBatchCountDialog = false
                                            viewModel.startBatchExam(
                                                paths = selectedTopicFullPaths.values.toList(),
                                                count = if (questionCount == -1) Int.MAX_VALUE else questionCount
                                            )
                                            isBatchMode = false
                                            selectedTopicPaths = emptySet()
                                            selectedTopicFullPaths = emptyMap()
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(if (questionCount == -1) t("সব") else "$questionCount")
                                    }
                                }
                            }
                        },
                        confirmButton = {},
                        dismissButton = {
                            TextButton(onClick = { showBatchCountDialog = false }) {
                                Text(t("বাতিল"))
                            }
                        }
                    )
                }

                // Batch reading options dialog — seeded from the persisted
                // prefs (only overwritten when "remember my choice" is checked).
                if (showBatchReadingDialog) {
                    var shuffleQuestions by remember(showBatchReadingDialog) {
                        mutableStateOf(uiState.userSettings.batchReadingShuffle)
                    }
                    var shuffleOptions by remember(showBatchReadingDialog) {
                        mutableStateOf(uiState.userSettings.batchReadingShuffleOptions)
                    }
                    var rememberChoice by remember(showBatchReadingDialog) { mutableStateOf(false) }

                    AlertDialog(
                        onDismissRequest = { showBatchReadingDialog = false },
                        icon = { Icon(Icons.AutoMirrored.Filled.MenuBook, null) },
                        title = { Text(t("একত্রে পড়ুন")) },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { shuffleQuestions = !shuffleQuestions }
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.Shuffle,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        t("প্রশ্ন শাফেল করুন"),
                                        modifier = Modifier.weight(1f),
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Switch(
                                        checked = shuffleQuestions,
                                        onCheckedChange = { shuffleQuestions = it }
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { shuffleOptions = !shuffleOptions }
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.SwapVert,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        t("অপশন শাফেল করুন"),
                                        modifier = Modifier.weight(1f),
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Switch(
                                        checked = shuffleOptions,
                                        onCheckedChange = { shuffleOptions = it }
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { rememberChoice = !rememberChoice }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = rememberChoice,
                                        onCheckedChange = { rememberChoice = it },
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        t("আমার পছন্দ মনে রাখুন"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        },
                        confirmButton = {
                            Button(onClick = {
                                showBatchReadingDialog = false
                                if (rememberChoice) {
                                    viewModel.updateSettings(
                                        uiState.userSettings.copy(
                                            batchReadingShuffle = shuffleQuestions,
                                            batchReadingShuffleOptions = shuffleOptions
                                        )
                                    )
                                }
                                viewModel.loadBatchTopicsReading(
                                    paths = selectedTopicFullPaths.values.toList(),
                                    shuffle = shuffleQuestions,
                                    shuffleOptions = shuffleOptions
                                )
                                isBatchMode = false
                                selectedTopicPaths = emptySet()
                                selectedTopicFullPaths = emptyMap()
                            }) {
                                Text(t("শুরু করুন"))
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showBatchReadingDialog = false }) {
                                Text(t("বাতিল"))
                            }
                        }
                    )
                }
            } else {
                // --- Question Bank View ---
                if (uiState.selectedQuestionBankCategory == null) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        item {
                            Text(t("ক্যাটাগরি নির্বাচন করুন"), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        item {
                            CategoryCard(
                                title = t("বিসিএস ব্যাংক"),
                                icon = Icons.AutoMirrored.Filled.LibraryBooks,
                                description = t("১০ম থেকে ৫১তম বিসিএস পরীক্ষার সকল প্রশ্ন"),
                                onClick = { viewModel.setQuestionBankCategory("বিসিএস") }
                            )
                        }
                        item {
                            CategoryCard(
                                title = t("প্রাইমারি শিক্ষক নিয়োগ"),
                                icon = Icons.Default.School,
                                description = t("প্রাইমারি শিক্ষক নিয়োগ পরীক্ষার বিগত বছরের প্রশ্ন"),
                                onClick = { viewModel.setQuestionBankCategory("প্রাইমারি") }
                            )
                        }
                        item {
                            CategoryCard(
                                title = t("এনটিআরসিএ শিক্ষক নিবন্ধন"),
                                icon = Icons.AutoMirrored.Filled.Assignment,
                                description = t("বেসরকারি শিক্ষক নিবন্ধন পরীক্ষার বিগত বছরের প্রশ্ন"),
                                onClick = { viewModel.setQuestionBankCategory("এনটিআরসিএ") }
                            )
                        }
                        item {
                            CategoryCard(
                                title = t("জব সলিউশন"),
                                icon = Icons.Default.Work,
                                description = t("মন্ত্রণালয়, অধিদপ্তর, ব্যাংক ও পিএসসি নিয়োগ পরীক্ষার প্রশ্ন"),
                                onClick = { viewModel.setQuestionBankCategory("জব সলিউশন") }
                            )
                        }
                    }
                } else if ((uiState.selectedQuestionBankCategory == "প্রাইমারি" || uiState.selectedQuestionBankCategory == "এনটিআরসিএ" || uiState.selectedQuestionBankCategory == "জব সলিউশন") && uiState.selectedPrimaryYear == null) {
                    // Step 2: Year/Field/Division Selection for Primary, NTRCA, and Job Solution
                    val isJobFieldWise = uiState.selectedQuestionBankCategory == "জব সলিউশন" &&
                        uiState.userSettings.jobSolutionArrangeMode == "FIELD"
                    val (selectionCategories, categoryCounts) = remember(
                        uiState.primaryExams,
                        uiState.ntrcaExams,
                        uiState.jobSolutionExams,
                        uiState.selectedQuestionBankCategory,
                        isJobFieldWise
                    ) {
                        if (uiState.selectedQuestionBankCategory == "এনটিআরসিএ") {
                            val base = mutableListOf("কলেজ", "স্কুল", "স্কুল (পর্যায়-২)")
                            if (uiState.ntrcaExams.any { !it.contains("কলেজ") && !it.contains("স্কুল") }) {
                                base.add("প্রধান শিক্ষক ও অধ্যক্ষ")
                            }
                            val counts = base.associateWith { cat ->
                                uiState.ntrcaExams.count {
                                    when (cat) {
                                        "স্কুল" -> it.contains("স্কুল") && !it.contains("পর্যায়-২")
                                        "প্রধান শিক্ষক ও অধ্যক্ষ" -> !it.contains("কলেজ") && !it.contains("স্কুল")
                                        else -> it.contains(cat)
                                    }
                                }
                            }
                            base.toList() to counts
                        } else if (isJobFieldWise) {
                            val counts = HashMap<String, Int>()
                            uiState.jobSolutionExams.forEach { name ->
                                val field = classifyJobSolutionField(name)
                                counts[field] = (counts[field] ?: 0) + 1
                            }
                            val ordered = JOB_SOLUTION_FIELD_ORDER.filter { counts.containsKey(it) }
                            val extra = counts.keys.filterNot { it in JOB_SOLUTION_FIELD_ORDER }.sorted()
                            (ordered + extra) to counts
                        } else {
                            val exams = if (uiState.selectedQuestionBankCategory == "জব সলিউশন") uiState.jobSolutionExams else uiState.primaryExams
                            val counts = HashMap<String, Int>()
                            exams.forEach { name ->
                                val matches = FOUR_DIGIT_YEAR_REGEX.findAll(name).toList()
                                if (matches.isEmpty()) {
                                    counts["অন্যান্য"] = (counts["অন্যান্য"] ?: 0) + 1
                                } else {
                                    val yearsInName = HashSet<String>()
                                    matches.forEach { m ->
                                        yearsInName.add(BanglaSearchUtils.normalizeDigits(m.value))
                                    }
                                    yearsInName.forEach { yr ->
                                        counts[yr] = (counts[yr] ?: 0) + 1
                                    }
                                }
                            }
                            val years = counts.keys.filter { it != "অন্যান্য" }.sortedDescending()
                            val ordered = if (counts.containsKey("অন্যান্য")) years + "অন্যান্য" else years
                            ordered to counts
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Text(
                                when {
                                    uiState.selectedQuestionBankCategory == "এনটিআরসিএ" -> t("বিভাগ নির্বাচন করুন")
                                    isJobFieldWise -> t("ক্ষেত্র নির্বাচন করুন")
                                    else -> t("সাল নির্বাচন করুন")
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        }
                        items(selectionCategories, key = { it }) { item ->
                            val titleText = if (uiState.selectedQuestionBankCategory == "এনটিআরসিএ" || isJobFieldWise) {
                                t(item)
                            } else {
                                if (item == "অন্যান্য") t("অন্যান্য") else "$item" + t(" সালের পরীক্ষা")
                            }
                            CategoryCard(
                                title = titleText,
                                icon = if (uiState.selectedQuestionBankCategory == "এনটিআরসিএ" || isJobFieldWise) Icons.Default.Category else Icons.Default.CalendarToday,
                                description = "${categoryCounts[item] ?: 0}" + t(" টি সেট পাওয়া গেছে"),
                                onClick = { viewModel.selectPrimaryYear(item) } // Reusing selectedPrimaryYear state
                            )
                        }
                    }
                } else if (uiState.selectedSyllabusBcsSet == null) {
                    // Step 3: List of Sets for selected category/year/field
                    val isJobFieldWise = uiState.selectedQuestionBankCategory == "জব সলিউশন" &&
                        uiState.userSettings.jobSolutionArrangeMode == "FIELD"
                    val bcsFallback1 = t("১০ম-৫১তম বিসিএস")
                    val bcsFallback2 = t("লোডিং...")
                    val currentList = remember(
                        uiState.selectedQuestionBankCategory,
                        uiState.selectedPrimaryYear,
                        uiState.primaryExams,
                        uiState.ntrcaExams,
                        uiState.jobSolutionExams,
                        uiState.bcsExams,
                        isJobFieldWise,
                        bcsFallback1,
                        bcsFallback2
                    ) {
                        if (uiState.selectedQuestionBankCategory == "এনটিআরসিএ") {
                            val selectedCategory = uiState.selectedPrimaryYear ?: ""
                            uiState.ntrcaExams.filter { name ->
                                when (selectedCategory) {
                                    "স্কুল" -> name.contains("স্কুল") && !name.contains("পর্যায়-২")
                                    "প্রধান শিক্ষক ও অধ্যক্ষ" -> !name.contains("কলেজ") && !name.contains("স্কুল")
                                    else -> name.contains(selectedCategory)
                                }
                            }
                        } else if (isJobFieldWise) {
                            val selectedField = uiState.selectedPrimaryYear ?: ""
                            uiState.jobSolutionExams.filter { classifyJobSolutionField(it) == selectedField }
                        } else if (uiState.selectedQuestionBankCategory == "প্রাইমারি" || uiState.selectedQuestionBankCategory == "জব সলিউশন") {
                            val exams = if (uiState.selectedQuestionBankCategory == "জব সলিউশন") uiState.jobSolutionExams else uiState.primaryExams
                            val selectedYear = uiState.selectedPrimaryYear ?: ""
                            exams.filter { name ->
                                if (selectedYear == "অন্যান্য") {
                                    !FOUR_DIGIT_YEAR_REGEX.containsMatchIn(name)
                                } else {
                                    BanglaSearchUtils.normalizeDigits(name).contains(selectedYear)
                                }
                            }
                        } else {
                            uiState.bcsExams.ifEmpty {
                                listOf(bcsFallback1, bcsFallback2)
                            }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Text(
                                text = if (uiState.selectedQuestionBankCategory == "এনটিআরসিএ" || isJobFieldWise) {
                                           "${t(uiState.selectedPrimaryYear ?: "")}" + t(" এর সেটসমূহ")
                                       } else if (uiState.selectedQuestionBankCategory == "প্রাইমারি" || uiState.selectedQuestionBankCategory == "জব সলিউশন") {
                                           if (uiState.selectedPrimaryYear == "অন্যান্য") t("অন্যান্য সেটসমূহ") else "${uiState.selectedPrimaryYear}" + t(" সালের সেটসমূহ")
                                       } else t("বিসিএস সেটসমূহ"),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        }
                        items(currentList, key = { it }) { setName ->
                            Card(
                                onClick = { viewModel.selectSyllabusBcsSet(setName) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier.size(40.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), RoundedCornerShape(10.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val setIcon = when (uiState.selectedQuestionBankCategory) {
                                            "প্রাইমারি", "এনটিআরসিএ" -> Icons.Default.School
                                            "জব সলিউশন" -> Icons.Default.Work
                                            else -> Icons.Default.Quiz
                                        }
                                        Icon(setIcon, null, tint = MaterialTheme.colorScheme.primary)
                                    }
                                    Spacer(Modifier.width(16.dp))
                                    Text(setName, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.outlineVariant)
                                }
                            }
                        }
                    }
                } else {
                    // Smart Study View for Questions
                    if (uiState.searchResults.isEmpty() && uiState.dbStats.totalQuestions > 0) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    } else {
                        val bankMcqListState = rememberLazyListState()

                        LaunchedEffect(uiState.pendingReadingScroll, uiState.searchResults.size) {
                            val pending = uiState.pendingReadingScroll
                            if (pending != null && uiState.searchResults.isNotEmpty()) {
                                bankMcqListState.scrollToItem(
                                    pending.first.coerceIn(0, uiState.searchResults.lastIndex),
                                    pending.second.coerceAtLeast(0)
                                )
                                viewModel.clearPendingReadingScroll()
                            }
                        }

                        LaunchedEffect(
                            bankMcqListState.firstVisibleItemIndex,
                            bankMcqListState.firstVisibleItemScrollOffset,
                            uiState.searchResults.size
                        ) {
                            if (uiState.searchResults.isNotEmpty()) {
                                kotlinx.coroutines.delay(250)
                                viewModel.updateContinueReadingScroll(
                                    bankMcqListState.firstVisibleItemIndex,
                                    bankMcqListState.firstVisibleItemScrollOffset,
                                    uiState.searchResults.size
                                )
                            }
                        }

                        DisposableEffect(uiState.searchResults.size) {
                            onDispose {
                                if (uiState.searchResults.isNotEmpty()) {
                                    viewModel.updateContinueReadingScroll(
                                        bankMcqListState.firstVisibleItemIndex,
                                        bankMcqListState.firstVisibleItemScrollOffset,
                                        uiState.searchResults.size
                                    )
                                }
                            }
                        }

                        val bankCorrectCount = remember(uiState.readingAnswerResults, uiState.searchResults) {
                            uiState.searchResults.count { uiState.readingAnswerResults[it.id] == true }
                        }
                        val bankAnsweredCount = remember(uiState.readingAnswerResults, uiState.searchResults) {
                            uiState.searchResults.count { uiState.readingAnswerResults.containsKey(it.id) }
                        }

                        Column(modifier = Modifier.fillMaxSize()) {
                            ReadingScoreBanner(
                                correctCount = bankCorrectCount,
                                answeredCount = bankAnsweredCount,
                                totalCount = uiState.searchResults.size,
                                onReset = { viewModel.resetReadingAnswers() },
                                modifier = Modifier.padding(top = 6.dp)
                            )

                            LazyColumn(
                                state = bankMcqListState,
                                modifier = Modifier.fillMaxSize().weight(1f),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(uiState.searchResults.withIndex().toList(), key = { it.value.id }) { (index, question) ->
                                    SmartStudyMcqItem(
                                        index = index,
                                        question = question,
                                        isRemembered = uiState.rememberedQuestionIds.contains(question.id),
                                        isRead = uiState.readQuestionIds.contains(question.id),
                                        onRememberToggle = { id -> viewModel.toggleRememberQuestion(id) },
                                        onReadToggle = { id, _ -> viewModel.toggleReadQuestion(id) },
                                        onOptionClick = { id -> viewModel.markQuestionAsRead(id) },
                                        shuffleOptions = uiState.userSettings.shuffleOptions,
                                        hapticsEnabled = uiState.userSettings.hapticFeedback,
                                        onAnswerSelected = { id, isCorrect -> viewModel.recordReadingAnswer(id, isCorrect) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPostmanInstallDialog) {
        isr.offlineproject.bcsguru.ui.components.McqPostmanInstallDialog(
            onDismiss = { showPostmanInstallDialog = false }
        )
    }
}

@Composable
fun CategoryCard(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, description: String, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(52.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                Text(description, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForwardIos, null, tint = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.size(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun SyllabusNodeCard(
    node: SyllabusNode, 
    isRemembered: Boolean = false,
    isRead: Boolean = false,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    onRememberToggle: () -> Unit = {},
    onReadToggle: () -> Unit = {},
    onGenerateMcq: (() -> Unit)? = null,
    onSelectionToggle: () -> Unit = {},
    onLongClick: () -> Unit = {},
    onClick: () -> Unit
) {
    val subjectInfo = getSubjectInfo(node.title)
    
    val cardColor = if (isSelectionMode && isSelected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
    } else {
        MaterialTheme.colorScheme.surface
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (node.isTopic) {
                    Modifier.combinedClickable(
                        onClick = {
                            if (isSelectionMode) onSelectionToggle() else onClick()
                        },
                        onLongClick = {
                            if (!isSelectionMode) onLongClick()
                        }
                    )
                } else {
                    Modifier.clickable { onClick() }
                }
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isSelectionMode && isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Checkbox in selection mode for topics
            if (isSelectionMode && node.isTopic) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = { onSelectionToggle() },
                    modifier = Modifier.size(24.dp)
                )
                Spacer(Modifier.width(12.dp))
            }

            // Subject/Category Icon and background
            Surface(
                modifier = Modifier.size(48.dp),
                shape = RoundedCornerShape(12.dp),
                color = (subjectInfo?.color ?: MaterialTheme.colorScheme.primary).copy(alpha = 0.1f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = subjectInfo?.icon ?: if (node.isTopic) Icons.Default.Description else Icons.Default.Folder,
                        contentDescription = null,
                        tint = subjectInfo?.color ?: MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = node.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!node.isTopic) {
                    Text(
                        text = "${node.children?.size ?: 0}" + t(" টি টপিক"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            if (!isSelectionMode && node.isTopic) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onGenerateMcq != null) {
                        IconButton(onClick = onGenerateMcq) {
                            Icon(
                                imageVector = Icons.Default.PostAdd,
                                contentDescription = "Generate CSV (MCQ Postman)",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    IconButton(onClick = onReadToggle) {
                        Icon(
                            imageVector = if (isRead) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                            contentDescription = "Mark as Read",
                            tint = if (isRead) amoledText(Color(0xFF10B981)) else MaterialTheme.colorScheme.outlineVariant
                        )
                    }
                    IconButton(onClick = onRememberToggle) {
                        Icon(
                            imageVector = if (isRemembered) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = "Remember",
                            tint = if (isRemembered) amoledAccent(Color(0xFFFFB300)) else MaterialTheme.colorScheme.outlineVariant
                        )
                    }
                }
            } else if (!node.isTopic) {
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}


data class SubjectVisual(val icon: androidx.compose.ui.graphics.vector.ImageVector, val color: Color)

@Composable
fun getSubjectInfo(title: String): SubjectVisual? {
    return when {
        title.contains("বাংলা") -> SubjectVisual(Icons.Default.Book, amoledAccent(Color(0xFFEF4444)))
        title.contains("English") -> SubjectVisual(Icons.Default.Book, amoledAccent(Color(0xFF3B82F6)))
        title.contains("বাংলাদেশ") -> SubjectVisual(Icons.Default.Info, amoledAccent(Color(0xFF10B981)))
        title.contains("আন্তর্জাতিক") -> SubjectVisual(Icons.Default.Public, amoledAccent(Color(0xFF6366F1)))
        title.contains("বিজ্ঞান") -> SubjectVisual(Icons.Default.Science, amoledAccent(Color(0xFFF59E0B)))
        title.contains("কম্পিউটার") -> SubjectVisual(Icons.Default.Computer, amoledAccent(Color(0xFF06B6D4)))
        title.contains("গণিত") -> SubjectVisual(Icons.Default.Edit, amoledAccent(Color(0xFF8B5CF6)))
        title.contains("মানসিক দক্ষতা") -> SubjectVisual(Icons.Default.Info, amoledAccent(Color(0xFFEC4899)))
        title.contains("ভূগোল") -> SubjectVisual(Icons.Default.Public, amoledAccent(Color(0xFF84CC16)))
        title.contains("নৈতিকতা") -> SubjectVisual(Icons.Default.Star, Color(0xFF64748B))
        title.contains("পেশাগত") -> SubjectVisual(Icons.Default.Work, amoledAccent(Color(0xFF0EA5E9)))
        else -> null
    }
}

private val FOUR_DIGIT_YEAR_REGEX = Regex("[0-9০-৯]{4}")

private val JOB_SOLUTION_FIELD_ORDER = listOf(
    "ব্যাংক ও আর্থিক প্রতিষ্ঠান",
    "পিএসসি ও বিসিএস/ক্যাডার",
    "মন্ত্রণালয় ও সরকারি বিভাগ",
    "অধিদপ্তর, সংস্থা ও প্রকল্প",
    "অডিট, হিসাব ও রাজস্ব",
    "বিদ্যুৎ, গ্যাস ও জ্বালানি",
    "প্রতিরক্ষা, নিরাপত্তা ও আইনশৃঙ্খলা",
    "স্বাস্থ্য, নার্সিং ও মেডিকেল",
    "বিশ্ববিদ্যালয় ও ভর্তি পরীক্ষা",
    "প্র্যাকটিস ও মডেল টেস্ট",
    "অন্যান্য চাকরি ও নিয়োগ"
)

private fun classifyJobSolutionField(examName: String): String {
    val n = examName.lowercase()
    return when {
        listOf(
            "bank", "ব্যাংক", "bangladesh bank", "sonali", "janata", "agrani",
            "rupali", "krishi", "pkb", "probashi", "financial institution", "ব্যাংকার্স"
        ).any { n.contains(it) } -> "ব্যাংক ও আর্থিক প্রতিষ্ঠান"

        listOf(
            "psc", "bpsc", "পিএসসি", "বিপিএসসি", "ক্যাডার", "সহকারী সচিব", "নন-ক্যাডার", "non-cadre"
        ).any { n.contains(it) } -> "পিএসসি ও বিসিএস/ক্যাডার"

        listOf(
            "audit", "cga", "cgdf", "ocga", "অডিট", "কম্পট্রোলার", "হিসাব",
            "কর ", "ভ্যাট", "কাস্টমস", "customs", "tax", "nbr", "রাজস্ব"
        ).any { n.contains(it) } -> "অডিট, হিসাব ও রাজস্ব"

        listOf(
            "desco", "ডেসকো", "nesco", "dpdc", "pgcb", "bpdb", "breb", "reb", "wzpdcl",
            "egcb", "cpgcbl", "apscl", "nwpcl", "rpcl", "gas", "গ্যাস", "পেট্রোবাংলা",
            "petrobangla", "পাওয়ার", "বিদ্যুৎ", "ইলেকট্রিসিটি", "ইলেকট্রিক", "তিতাস",
            "বাখরাবাদ", "কর্ণফুলী গ্যাস", "জালালাবাদ", "পশ্চিমাঞ্চল"
        ).any { n.contains(it) } -> "বিদ্যুৎ, গ্যাস ও জ্বালানি"

        listOf(
            "nurse", "nursing", "নার্স", "স্বাস্থ্য", "medical", "mat:", "dat:",
            "মেডিকেল", "ডেন্টাল", "হসপিটাল", "হাসপাতাল", "ibn sina", "ফার্মাসিস্ট",
            "পরিবার পরিকল্পনা", "কোভিড"
        ).any { n.contains(it) } -> "স্বাস্থ্য, নার্সিং ও মেডিকেল"

        listOf(
            "nsi", "dgfi", "police", "পুলিশ", "আনসার", "ansar", "bgb", "বিজিবি",
            "সেনা", "নৌ", "বিমান", "কারা", "ফায়ার", "fire service", "দুদক", "acc",
            "এনএসআই", "প্রতিরক্ষা", "bncc", "নিরাপত্তা"
        ).any { n.contains(it) } -> "প্রতিরক্ষা, নিরাপত্তা ও আইনশৃঙ্খলা"

        listOf(
            "du-", "ru-", "cu-", "ju-", "jnu-", "ku-", "ku:", "gst", "cou:", "agri:",
            "গুচ্ছ", "ভর্তি পরীক্ষা", "বিশ্ববিদ্যালয়", "ইউনিভার্সিটি", "এইচএসসি", "hsc"
        ).any { n.contains(it) } -> "বিশ্ববিদ্যালয় ও ভর্তি পরীক্ষা"

        listOf(
            "practice test", "more questions", "master question bank", "মডেল টেস্ট"
        ).any { n.contains(it) } -> "প্র্যাকটিস ও মডেল টেস্ট"

        listOf(
            "মন্ত্রণালয়", "ministry", "বিভাগ", "সচিবালয়", "প্রধানমন্ত্রীর কার্যালয়"
        ).any { n.contains(it) } -> "মন্ত্রণালয় ও সরকারি বিভাগ"

        listOf(
            "অধিদপ্তর", "পরিষদ", "কমিশন", "ব্যুরো", "কর্তৃপক্ষ", "কর্পোরেশন", "করপোরেশন",
            "বোর্ড", "সংস্থা", "ইনস্টিটিউট", "প্রকল্প", "ফাউন্ডেশন", "lged", "এলজিইডি",
            "brta", "বিআরটিএ", "রেলওয়ে", "railway", "বন্দর", "port", "btcl", "বিসিআইসি",
            "বিসিক", "bscic", "বিএডিসি", "ইমিগ্রেশন", "পাসপোর্ট", "খাদ্য", "গণপূর্ত",
            "সমাজসেবা", "তথ্য", "নির্বাচন", "ডাক", "পোস্টমাস্টার", "পোস্ট মাস্টার", "পোস্টাল",
            "কৃষি", "মৎস্য", "প্রাণিসম্পদ", "পরিবেশ", "বন", "ভূমি", "শিক্ষা", "প্রাথমিক", "ওয়াসা"
        ).any { n.contains(it) } -> "অধিদপ্তর, সংস্থা ও প্রকল্প"

        else -> "অন্যান্য চাকরি ও নিয়োগ"
    }
}




