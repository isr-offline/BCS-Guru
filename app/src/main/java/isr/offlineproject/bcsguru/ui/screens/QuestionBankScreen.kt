package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.ui.theme.t
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import isr.offlineproject.bcsguru.ui.components.UploadExamDialog
import isr.offlineproject.bcsguru.ui.components.UploadTopicDialog
import isr.offlineproject.bcsguru.ui.components.CreateTopicDialog
import isr.offlineproject.bcsguru.ui.components.ManualAddQuestionDialog
import isr.offlineproject.bcsguru.ui.components.UploadDoseDialog
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText
import isr.offlineproject.bcsguru.ui.theme.amoledDivider



@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuestionBankScreen(viewModel: QuestionViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val subjects = listOf("বাংলা ভাষা ও সাহিত্য", "English Language & Literature", "বাংলাদেশ বিষয়াবলী", "আন্তর্জাতিক বিষয়াবলী", "সাধারণ বিজ্ঞান", "কম্পিউটার ও তথ্যপ্রযুক্তি", "গাণিতিক যুক্তি", "মানসিক দক্ষতা", "ভূগোল (বাংলাদেশ ও বিশ্ব), পরিবেশ ও দুর্যোগ ব্যবস্থাপনা", "নৈতিকতা, মূল্যবোধ ও সুশাসন")
    val jobCategories = viewModel.jobCategories
    
    var selectedTab by remember { mutableIntStateOf(uiState.questionBankTab) }
    
    LaunchedEffect(uiState.questionBankTab) {
        selectedTab = uiState.questionBankTab
    }

    val selectionPath = remember { mutableStateListOf<String>() }
    val context = androidx.compose.ui.platform.LocalContext.current
    
    var showUploadDoseDialog by remember { mutableStateOf(false) }
    var showUploadDialog by remember { mutableStateOf(false) }
    var showCreateTopicDialog by remember { mutableStateOf(false) }
    var showManualAddDialog by remember { mutableStateOf(false) }
    var showAddMenuDialog by remember { mutableStateOf(false) }
    var categoryToDelete by remember { mutableStateOf<String?>(null) }

    if (categoryToDelete != null) {
        AlertDialog(
            onDismissRequest = { categoryToDelete = null },
            title = { Text(t("ক্যাটাগরি খালি করুন")) },
            text = { Text("আপনি কি নিশ্চিতভাবে '$categoryToDelete' ক্যাটাগরির সকল প্রশ্ন মুছে ফেলতে চান?") },
            confirmButton = {
                TextButton(
                    onClick = { 
                        val cat = categoryToDelete ?: return@TextButton
                        viewModel.deleteJobCategory(cat)
                        categoryToDelete = null 
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(t("মুছে ফেলুন"))
                }
            },
            dismissButton = {
                TextButton(onClick = { categoryToDelete = null }) {
                    Text(t("বাতিল"))
                }
            }
        )
    }

    if (showUploadDoseDialog) {

        isr.offlineproject.bcsguru.ui.components.UploadDoseDialog(
            onDismiss = { showUploadDoseDialog = false },
            onUpload = { type, uri ->
                viewModel.uploadDoseCSV(context, uri, type)
                showUploadDoseDialog = false
            }
        )
    }

    if (showUploadDialog) {
        if (selectedTab == 0) {
            UploadTopicDialog(
                path = selectionPath,
                onDismiss = { showUploadDialog = false },
                onUpload = { sub, subcat, top, stream ->
                    viewModel.uploadQuestionsForTopic(stream, sub, subcat, top)
                    showUploadDialog = false
                    // Refresh the questions list if we're viewing this topic
                    if (selectionPath.isNotEmpty()) {
                        val subject = selectionPath[0].replace(Regex("^[০-৯0-9]+\\.\\s*"), "")
                        val topic = selectionPath.last()
                        val subcat = if (selectionPath.size > 2) selectionPath[selectionPath.size - 2] else null
                        viewModel.loadQuestionsByMetadata(subject = subject, subcategory = subcat, topic = topic)
                    }
                }
            )
        } else if (selectedTab == 1) {
            UploadExamDialog(
                category = if (selectionPath.isNotEmpty()) selectionPath[0] else "General",
                onDismiss = { showUploadDialog = false },
                onUpload = { name, date, stream ->
                    viewModel.uploadQuestionsFromCsv(
                        stream, 
                        category = if (selectionPath.isNotEmpty()) selectionPath[0] else null, 
                        examName = name, 
                        examDate = date
                    )
                    showUploadDialog = false
                }
            )
        }
    }

    if (showCreateTopicDialog) {
        CreateTopicDialog(
            path = selectionPath.toList(),
            onDismiss = { showCreateTopicDialog = false },
            onCreate = { fullPath ->
                viewModel.addCustomTopic(fullPath)
                showCreateTopicDialog = false
            }
        )
    }

    if (showManualAddDialog) {
        ManualAddQuestionDialog(
            initialMode = if (selectedTab == 1) 1 else 0,
            initialPath = selectionPath.toList(),
            initialJobCategory = if (selectedTab == 1 && selectionPath.isNotEmpty()) selectionPath[0] else "জব সলিউশন",
            availableSubjects = subjects,
            jobCategories = jobCategories,
            onDismiss = { showManualAddDialog = false },
            onSaveQuestion = { question, syllabusPath ->
                viewModel.addManualUserQuestion(question, syllabusPath)
                if (selectedTab == 0 && selectionPath.isNotEmpty()) {
                    val subject = selectionPath[0].replace(Regex("^[০-৯0-9]+\\.\\s*"), "")
                    val topic = selectionPath.last()
                    val subcat = if (selectionPath.size > 2) selectionPath[selectionPath.size - 2] else null
                    viewModel.loadQuestionsByMetadata(subject = subject, subcategory = subcat, topic = topic)
                }
            }
        )
    }

    if (showAddMenuDialog) {
        AlertDialog(
            onDismissRequest = { showAddMenuDialog = false },
            title = { Text("প্রশ্ন ব্যাংকে যোগ করুন", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilledTonalButton(
                        onClick = {
                            showAddMenuDialog = false
                            showManualAddDialog = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.EditNote, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("ম্যানুয়ালি প্রশ্ন যোগ করুন", modifier = Modifier.weight(1f))
                    }
                    if (selectedTab == 0) {
                        FilledTonalButton(
                            onClick = {
                                showAddMenuDialog = false
                                showCreateTopicDialog = true
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.CreateNewFolder, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("নতুন বিষয় / টপিক তৈরি করুন", modifier = Modifier.weight(1f))
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            showAddMenuDialog = false
                            showUploadDialog = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.FileUpload, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("CSV ফাইল থেকে আপলোড করুন", modifier = Modifier.weight(1f))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddMenuDialog = false }) { Text("বন্ধ করুন") }
            }
        )
    }

    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            Column {
                TopAppBar(
                    title = { 
                        Text(if (selectionPath.isEmpty()) "প্রশ্ন ব্যাংক" else selectionPath.last()) 
                    },
                    navigationIcon = {
                        IconButton(onClick = { 
                            if (selectionPath.isNotEmpty()) selectionPath.removeAt(selectionPath.size - 1)
                            else viewModel.navigateTo(MainScreen.HOME) 
                        }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                        }
                    },
                    actions = {
                        IconButton(onClick = { viewModel.refreshQuestionBank() }) {
                             Icon(Icons.Default.Refresh, "Refresh")
                        }
                        if (selectedTab != 2) {
                            IconButton(onClick = { showManualAddDialog = true }) {
                                Icon(Icons.Default.EditNote, "Add Question Manually")
                            }
                        }
                        if (selectedTab == 0) {
                            IconButton(onClick = { showCreateTopicDialog = true }) {
                                Icon(Icons.Default.Add, "Create Topic")
                            }
                        }
                        IconButton(onClick = { 
                            if (selectedTab == 2) showUploadDoseDialog = true
                            else showUploadDialog = true 
                        }) {
                            Icon(Icons.Filled.FileUpload, "Upload")
                        }
                    },
                    scrollBehavior = scrollBehavior
                )
                if (selectionPath.isEmpty()) {
                    TabRow(selectedTabIndex = selectedTab) {
                        Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }) {
                            Text("বিষয় ভিত্তিক", modifier = Modifier.padding(16.dp))
                        }
                        Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }) {
                            Text(t("চাকরি ভিত্তিক"), modifier = Modifier.padding(16.dp))
                        }
                        Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }) {
                            Text("Daily Dose", modifier = Modifier.padding(16.dp))
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            if (selectedTab == 0 && selectionPath.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = { viewModel.startExam("Practice", path = selectionPath.toList()) },
                    icon = { Icon(Icons.Default.PlayArrow, null) },
                    text = { Text(t("প্র্যাকটিস")) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            } else {
                FloatingActionButton(
                    onClick = { 
                        if (selectedTab == 2) showUploadDoseDialog = true
                        else showAddMenuDialog = true 
                    },
                    containerColor = MaterialTheme.colorScheme.primary
                ) {
                    Icon(Icons.Default.Add, "Add")
                }
            }
        }
    ) { paddingValues ->
        var showRefreshProgress by remember { mutableStateOf(true) }
        
        // Reset visibility when a new refresh starts
        LaunchedEffect(uiState.isRefreshing) {
            if (uiState.isRefreshing) showRefreshProgress = true
        }

        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Dismissable Refresh Progress Bar
            if (uiState.isRefreshing && showRefreshProgress) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                    )
                ) {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "Refreshing Question Bank...",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                "${(uiState.refreshProgress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(8.dp))
                            IconButton(
                                onClick = { showRefreshProgress = false },
                                modifier = Modifier.size(20.dp)
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Hide",
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { uiState.refreshProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            uiState.refreshProgressMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                            maxLines = 1
                        )
                    }
                }
            }

        val modifier = Modifier
            .fillMaxSize()

        if (selectedTab == 2) {
             DailyDoseManagementView(viewModel, modifier)
        } else if (selectedTab == 1 && selectionPath.isEmpty()) {
            LaunchedEffect(selectedTab, uiState.refreshVersion) {
                if (selectedTab == 1) viewModel.loadJobStats(jobCategories)
            }

            LazyColumn(modifier, contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(jobCategories, key = { it }) { category ->
                    val stats = uiState.pathProgress[category] ?: Triple(0, 0, 0)
                    SubjectCard(
                        name = category, 
                        color = amoledAccent(Color(0xFF6366F1)), 
                        total = stats.first, 
                        value = stats.second, 
                        percentage = stats.third,
                        onDelete = { categoryToDelete = category }
                    ) { 
                        viewModel.navigateToJobCategory(category) 
                    }
                }
            }
        } else {
            // Subject-wise or Job depth
            val currentNodes = viewModel.getSyllabusNodeByPath(selectionPath)
            val isLeaf = viewModel.isLeafTopic(selectionPath)

            when {
                // If we have nodes at this level, show them
                currentNodes.isNotEmpty() && !isLeaf -> {
                     // Trigger Async Load
                     LaunchedEffect(selectionPath.toList(), currentNodes, uiState.refreshVersion) {
                         viewModel.loadDirectoryStats(currentNodes, selectionPath.toList())
                     }

                    LazyColumn(modifier, contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(currentNodes, key = { it.title }) { node ->
                            val color = when(selectionPath.size) {
                                0 -> amoledAccent(Color(0xFF10B981))
                                1 -> amoledAccent(Color(0xFFF59E0B))
                                2 -> amoledAccent(Color(0xFF3B82F6))
                                else -> amoledAccent(Color(0xFF6366F1))
                            }
                            
                            val fullPath = remember(selectionPath.toList(), node.title) { selectionPath + node.title }
                            val pathKey = fullPath.joinToString(">")
                            
                            // Use Cached Stats or Default
                            val stats = uiState.pathProgress[pathKey] ?: Triple(0, 0, 0)
                            val isStudied = viewModel.isSyllabusPathCompleted(fullPath)
                            
                            SubjectCard(
                                name = node.title, 
                                color = color, 
                                total = stats.first, 
                                value = stats.second, 
                                percentage = stats.third,
                                isCompleted = isStudied,
                                onToggleCompletion = { viewModel.toggleSyllabusCompletion(fullPath) }
                            ) { 
                                selectionPath.add(node.title)
                            }
                        }
                    }
                }

                // If it's a leaf node or no syllabus nodes, show questions
                else -> {
                    if (selectionPath.isEmpty()) {
                         // Fallback for empty root
                    } else {
                        LaunchedEffect(selectionPath.toList(), uiState.refreshVersion) {
                            viewModel.loadQuestionsByPath(selectionPath.toList())
                        }
                        
                        if (uiState.searchResults.isEmpty()) {
                            EmptyState(modifier, t("এই টপিকে কোনো প্রশ্ন পাওয়া যায়নি")) { showUploadDialog = true }
                        } else {
                            LazyColumn(modifier) {
                                items(uiState.searchResults, key = { it.id }) { question ->
                                    SearchQuestionItem(question)
                                    HorizontalDivider(
 color = amoledDivider(Color(0xFFF1F5F9)))
                                }
                                
                                // Pagination Loader
                                item {
                                    LaunchedEffect(Unit) {
                                         // Auto load more when reaching bottom?
                                         // Or simple button
                                    }
                                    Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                                        TextButton(onClick = { viewModel.loadMoreQuestions() }) {
                                            Text(t("আরও লোড করুন"))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        } // end Column wrapper
    }
}


@Composable
fun EmptyState(modifier: Modifier, message: String, onUpload: () -> Unit) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(16.dp))
            Button(onClick = onUpload) {
                Text(t("প্রশ্ন আপলোড করুন"))
            }
        }
    }
}



@Composable
fun DailyDoseManagementView(viewModel: QuestionViewModel, modifier: Modifier = Modifier) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    
    val doseTypes = isr.offlineproject.bcsguru.model.DoseType.values()

    Box(modifier) {
        if (selectedCategory == null) {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 80.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(doseTypes) { type ->
                    val category = type.getDisplayName()
                    val color = when {
                        category.contains(t("তথ্য")) -> amoledAccent(Color(0xFF10B981))
                        category.contains("English") || category.contains("Vocabulary") || category.contains("Sentence") -> amoledAccent(Color(0xFF3B82F6))
                        category.contains("গণিত") || category.contains(t("দক্ষতা")) -> amoledAccent(Color(0xFF8B5CF6))
                        category.contains(t("উক্তি")) || category.contains(t("টিপস")) -> amoledAccent(Color(0xFFF59E0B))
                        else -> amoledAccent(Color(0xFF6366F1))
                    }
                    val (total, completed, pct) = viewModel.getDoseTypeStats(type)
                    SubjectCard(category, color, total, completed, pct) {
                        selectedCategory = category
                    }
                }
            }
        } else {
            val doses = uiState.dailyDoses.filter { it.type.getDisplayName() == selectedCategory }

            Column(Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { selectedCategory = null }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Text(selectedCategory ?: "", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }

                if (doses.isEmpty()) {
                    EmptyState(Modifier.fillMaxSize(), t("এই ক্যাটাগরিতে কোনো Daily Dose পাওয়া যায়নি")) { /* handled by scaffold add button */ }
                } else {
                    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 80.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(doses) { dose ->
                            val isCompleted = uiState.completedDoseIds.contains(dose.id)
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { viewModel.toggleDoseCompletion(dose.id) },
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isCompleted) amoledSurface(Color(0xFFF0FDF4)) else MaterialTheme.colorScheme.surface
                                ),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp, 
                                    if (isCompleted) amoledAccent(Color(0xFF10B981)).copy(0.3f) else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Column(Modifier.padding(16.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            dose.type.getDisplayName(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                        Spacer(Modifier.weight(1f))
                                        if (isCompleted) {
                                            Icon(Icons.Default.CheckCircle, null, tint = amoledText(Color(0xFF10B981)), modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(dose.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(dose.content, style = MaterialTheme.typography.bodyLarge)
                                    if (dose.subContent != null) {
                                        Text(dose.subContent, style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
                                    }
                                    if (dose.explanation != null && dose.explanation.isNotBlank()) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(dose.explanation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubjectCard(
    name: String, 
    color: Color, 
    total: Int, 
    value: Int, 
    percentage: Int, 
    isCompleted: Boolean = false,
    onToggleCompletion: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isCompleted) color.copy(alpha = 0.05f) else MaterialTheme.colorScheme.surface
        ),
        modifier = Modifier.fillMaxWidth().border(
            1.dp, 
            if (isCompleted) color.copy(0.3f) else MaterialTheme.colorScheme.outlineVariant, 
            RoundedCornerShape(16.dp)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = color.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(name.take(1), color = color, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.width(12.dp))
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    BanglaTag(name)
                }
                
                if (onToggleCompletion != null) {
                    IconButton(onClick = onToggleCompletion, modifier = Modifier.size(24.dp)) {
                        Icon(
                            if (isCompleted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                            contentDescription = "Pora Hoyeche",
                            tint = if (isCompleted) color else Color.LightGray,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                }
                
                
                if (onDelete != null) {
                    IconButton(onClick = onDelete, modifier = Modifier.size(24.dp)) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Delete Category",
                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.5f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                }

                Text("$percentage%", fontWeight = FontWeight.Black, color = color, fontSize = 14.sp)
            }
            
            Spacer(Modifier.height(12.dp))
            
            LinearProgressIndicator(
                progress = { percentage / 100f },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                color = color,
                trackColor = color.copy(alpha = 0.1f)
            )
            
            Spacer(Modifier.height(8.dp))
            
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Total: $total", fontSize = 11.sp, color = Color.Gray)
                Text(if (name.contains("Dose") || total < 100) "Completed: $value" else "Practiced: $value", fontSize = 11.sp, color = Color.Gray)
            }
        }
    }
}

