package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import isr.offlineproject.bcsguru.ui.theme.LocalAppLanguage
import isr.offlineproject.bcsguru.ui.theme.t
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText
import isr.offlineproject.bcsguru.ui.theme.amoledDivider

private const val DEFAULT_FOLDER = "⭐ ফেভারিট"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedItemsScreen(viewModel: QuestionViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val isEnglish = uiState.userSettings.language == "English"
    var selectedTab by remember { mutableIntStateOf(0) }
    val folders = uiState.savedQuestionFolders
    val folderNames = remember(folders) {
        folders.entries
            .filter { it.value.isNotEmpty() || it.key == DEFAULT_FOLDER }
            .map { it.key }
            .sortedBy { if (it == DEFAULT_FOLDER) "" else it }
    }

    // Dialog states
    var showCreateFolder by remember { mutableStateOf(false) }
    var showRenameFolder by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf("") }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf("") }
    var expandedFolders by remember { mutableStateOf(setOf<String>()) }
    var showFolderPicker by remember { mutableStateOf(false) }
    var pickerQuestion by remember { mutableStateOf<isr.offlineproject.bcsguru.model.Question?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(t("সেভ করা আইটেম")) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(MainScreen.HOME) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
                actions = {
                    // Saved Wikipedia answers list
                    IconButton(onClick = { viewModel.navigateTo(MainScreen.SAVED_WIKI) }) {
                        Icon(
                            Icons.Default.AutoStories,
                            contentDescription = "সংরক্ষিত উইকিপিডিয়া",
                            tint = amoledAccent(Color(0xFF6366F1))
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
        ) {
            TabRow(selectedTabIndex = selectedTab, containerColor = MaterialTheme.colorScheme.surface) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Folder, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isEnglish) "Folders (${uiState.savedQuestionIds.size} total)" else "ফোল্ডার (মোট ${uiState.savedQuestionIds.size})")
                        }
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(if (isEnglish) "Notes (${uiState.savedTopicPaths.size})" else "নোটস (${uiState.savedTopicPaths.size})") }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Settings, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(t("পরিচালনা"))
                        }
                    }
                )
            }

            when (selectedTab) {
                // ── TAB 0: FOLDER VIEW ──
                0 -> {
                    if (folders.isEmpty() || folders.values.all { it.isEmpty() }) {
                        EmptySaved(Icons.Default.FolderOff, t("এখনো কোনো প্রশ্ন সেভ করা হয়নি"))
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(folderNames) { folderName ->
                                val questionIds = folders[folderName] ?: emptySet()
                                val folderQuestions = uiState.questions.filter { questionIds.contains(it.id) }
                                FolderCard(
                                    folderName = folderName,
                                    questionCount = questionIds.size,
                                    isExpanded = expandedFolders.contains(folderName),
                                    onToggleExpand = {
                                        expandedFolders = if (expandedFolders.contains(folderName))
                                            expandedFolders - folderName
                                        else expandedFolders + folderName
                                    },
                                    questions = folderQuestions,
                                    onQuestionClick = { question ->
                                        viewModel.navigateToQuestionDetail(question)
                                    },
                                    onRemoveQuestion = { questionId ->
                                        viewModel.removeQuestionFromFolder(questionId, folderName)
                                    },
                                    onRename = if (folderName != DEFAULT_FOLDER) {
                                        {
                                            renameTarget = folderName
                                            showRenameFolder = true
                                        }
                                    } else null,
                                    onDelete = if (folderName != DEFAULT_FOLDER) {
                                        {
                                            deleteTarget = folderName
                                            showDeleteConfirm = true
                                        }
                                    } else null
                                )
                            }
                        }
                    }
                }

                // ── TAB 1: TOPICS ──
                1 -> {
                    if (uiState.savedTopicPaths.isEmpty()) {
                        EmptySaved(Icons.Default.BookmarkBorder, t("এখনো কোনো টপিক সেভ করা হয়নি"))
                    } else {
                        LazyColumn(Modifier.fillMaxSize()) {
                            items(uiState.savedTopicPaths.toList()) { topic ->
                                TopicCard(topic) {
                                    val pathList = topic.split(" > ")
                                    viewModel.loadPdfLibrary(pathList)
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                            }
                        }
                    }
                }

                // ── TAB 2: FOLDER MANAGEMENT ──
                2 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    ) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            t("ফোল্ডার পরিচালনা"),
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            t("সেভ করা প্রশ্নগুলো ফোল্ডারে সাজানো হয়। প্রতিটি প্রশ্ন একাধিক ফোল্ডারে সংরক্ষণ করা যায়।"),
                            fontSize = 12.sp,
                            color = Color.Gray
                        )

                        Spacer(Modifier.height(20.dp))

                        // Saved Wikipedia answers entry
                        Card(
                            onClick = { viewModel.navigateTo(MainScreen.SAVED_WIKI) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
                            elevation = CardDefaults.cardElevation(1.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(
                                            Brush.linearGradient(
                                                listOf(
                                                    amoledAccent(Color(0xFF6366F1)).copy(alpha = 0.15f),
                                                    amoledAccent(Color(0xFF8B5CF6)).copy(alpha = 0.08f)
                                                )
                                            ),
                                            RoundedCornerShape(12.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.AutoStories,
                                        null,
                                        tint = amoledAccent(Color(0xFF6366F1)),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "সংরক্ষিত উইকিপিডিয়া",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = amoledText(Color(0xFF1E293B))
                                    )
                                    Text(
                                        "সেভ করা উইকিপিডিয়া উত্তর দেখুন",
                                        fontSize = 11.sp,
                                        color = Color(0xFF64748B)
                                    )
                                }
                                Icon(
                                    Icons.Default.ChevronRight,
                                    null,
                                    tint = Color(0xFF94A3B8)
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        // Create folder button
                        Button(
                            onClick = { showCreateFolder = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = amoledAccent(Color(0xFF6366F1)))
                        ) {
                            Icon(Icons.Default.CreateNewFolder, null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(t("নতুন ফোল্ডার তৈরি করুন"), fontWeight = FontWeight.Bold)
                        }

                        Spacer(Modifier.height(20.dp))

                        Text(
                            if (isEnglish) "Folder list (${folderNames.size})" else "ফোল্ডার তালিকা (${folderNames.size}টি)",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = Color(0xFF475569)
                        )
                        Spacer(Modifier.height(8.dp))

                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(folderNames) { folderName ->
                                val count = folders[folderName]?.size ?: 0
                                val isDefault = folderName == DEFAULT_FOLDER

                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
                                    elevation = CardDefaults.cardElevation(1.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            if (isDefault) Icons.Default.Star else Icons.Default.Folder,
                                            null,
                                            tint = if (isDefault) amoledText(Color(0xFFF59E0B)) else amoledText(Color(0xFF6366F1)), modifier =  Modifier.size(24.dp)
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(if (isEnglish && folderName == DEFAULT_FOLDER) "⭐ Favorites" else folderName, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                            Text(if (isEnglish) "$count questions" else "$count টি প্রশ্ন", fontSize = 11.sp, color = Color.Gray)
                                        }
                                        if (!isDefault) {
                                            IconButton(
                                                onClick = {
                                                    renameTarget = folderName
                                                    showRenameFolder = true
                                                },
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Icon(Icons.Default.Edit, null, tint = Color(0xFF64748B), modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(
                                                onClick = {
                                                    deleteTarget = folderName
                                                    showDeleteConfirm = true
                                                },
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Icon(Icons.Default.Delete, null, tint = amoledText(Color(0xFFEF4444)), modifier = Modifier.size(18.dp))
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

    // Create Folder Dialog
    if (showCreateFolder) {
        CreateFolderDialog(
            onDismiss = { showCreateFolder = false },
            onCreate = { name ->
                viewModel.createQuestionFolder(name)
                showCreateFolder = false
            }
        )
    }

    // Rename Folder Dialog
    if (showRenameFolder && renameTarget.isNotEmpty()) {
        RenameFolderDialog(
            currentName = renameTarget,
            onDismiss = {
                showRenameFolder = false
                renameTarget = ""
            },
            onRename = { newName ->
                viewModel.renameQuestionFolder(renameTarget, newName)
                showRenameFolder = false
                renameTarget = ""
            }
        )
    }

    // Delete Folder Confirmation
    if (showDeleteConfirm && deleteTarget.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = {
                showDeleteConfirm = false
                deleteTarget = ""
            },
            title = { Text(t("ফোল্ডার মুছুন"), fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    if (isEnglish) "Delete folder \"$deleteTarget\"? All questions in this folder will move to the default folder." else "\"$deleteTarget\" ফোল্ডারটি মুছুন? এই ফোল্ডারের সকল প্রশ্ন ডিফল্ট ফোল্ডারে সরবে।"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val ids = viewModel.deleteQuestionFolder(deleteTarget)
                        ids.forEach { id ->
                            viewModel.addQuestionToFolder(id, DEFAULT_FOLDER)
                        }
                        showDeleteConfirm = false
                        deleteTarget = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = amoledAccent(Color(0xFFEF4444)))
                ) {
                    Text(t("মুছুন"), color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    deleteTarget = ""
                }) {
                    Text(t("বাতিল"))
                }
            }
        )
    }
}

@Composable
private fun FolderCard(
    folderName: String,
    questionCount: Int,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    questions: List<isr.offlineproject.bcsguru.model.Question>,
    onQuestionClick: (isr.offlineproject.bcsguru.model.Question) -> Unit,
    onRemoveQuestion: (String) -> Unit,
    onRename: (() -> Unit)?,
    onDelete: (() -> Unit)?
) {
    val isEnglish = LocalAppLanguage.current == "English"
    val isDefault = folderName == DEFAULT_FOLDER

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
        elevation = CardDefaults.cardElevation(2.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isDefault) amoledAccent(Color(0xFFF59E0B)).copy(alpha = 0.2f) else amoledSurface(Color(0xFFE2E8F0))
        )
    ) {
        Column {
            // Folder header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpand() }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(
                            Brush.linearGradient(
                                if (isDefault) listOf(amoledAccent(Color(0xFFF59E0B)).copy(0.15f), amoledAccent(Color(0xFFFBBF24)).copy(0.08f))
                                else listOf(amoledAccent(Color(0xFF6366F1)).copy(0.15f), amoledAccent(Color(0xFF8B5CF6)).copy(0.08f))
                            ),
                            RoundedCornerShape(12.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (isDefault) Icons.Default.Star else Icons.Default.Folder,
                        null,
                        tint = if (isDefault) amoledAccent(Color(0xFFF59E0B)) else amoledAccent(Color(0xFF6366F1)),
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(if (isEnglish && folderName == DEFAULT_FOLDER) "⭐ Favorites" else folderName, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = amoledText(Color(0xFF1E293B)))
                    Text(if (isEnglish) "$questionCount questions" else "$questionCount টি প্রশ্ন", fontSize = 11.sp, color = Color(0xFF64748B))
                }
                if (onRename != null) {
                    IconButton(onClick = onRename, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Edit, null, tint = Color(0xFF94A3B8), modifier = Modifier.size(16.dp))
                    }
                }
                if (onDelete != null) {
                    IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Delete, null, tint = amoledAccent(Color(0xFFFCA5A5)), modifier = Modifier.size(16.dp))
                    }
                }
                Icon(
                    if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    null,
                    tint = Color(0xFF94A3B8)
                )
            }

            // Expanded questions
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column {
                    HorizontalDivider(
 color = amoledDivider(Color(0xFFF1F5F9)))
                    if (questions.isEmpty()) {
                        Text(
                            t("কোনো প্রশ্ন নেই"),
                            modifier = Modifier.padding(16.dp),
                            fontSize = 12.sp,
                            color = Color(0xFF94A3B8)
                        )
                    } else {
                        questions.forEach { question ->
                            FolderQuestionItem(
                                question = question,
                                onClick = { onQuestionClick(question) },
                                onRemove = { onRemoveQuestion(question.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FolderQuestionItem(
    question: isr.offlineproject.bcsguru.model.Question,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(amoledSurface(Color(0xFFF1F5F9)), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(question.question.firstOrNull()?.toString() ?: "?", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    question.question.take(80) + if (question.question.length > 80) "..." else "",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = amoledText(Color(0xFF334155)),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(question.subject, fontSize = 10.sp, color = Color(0xFF94A3B8))
                    BanglaTag(question.subject)
                }
            }
            IconButton(onClick = onRemove, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Default.Close, null, tint = amoledText(Color(0xFFCBD5E1)), modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun CreateFolderDialog(
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit
) {
    var folderName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t("নতুন ফোল্ডার"), fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text(t("ফোল্ডারের নাম লিখুন:"), fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = folderName,
                    onValueChange = { folderName = it },
                    placeholder = { Text(t("যেমন: কঠিন অঙ্ক")) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (folderName.isNotBlank()) onCreate(folderName.trim()) },
                enabled = folderName.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = amoledAccent(Color(0xFF6366F1)))
            ) {
                Text(t("তৈরি করুন"), color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(t("বাতিল"))
            }
        }
    )
}

@Composable
private fun RenameFolderDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onRename: (String) -> Unit
) {
    var newName by remember { mutableStateOf(currentName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t("ফোল্ডার নাম পরিবর্তন"), fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text(t("নতুন নাম লিখুন:"), fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (newName.isNotBlank() && newName != currentName) onRename(newName.trim()) },
                enabled = newName.isNotBlank() && newName != currentName,
                colors = ButtonDefaults.buttonColors(containerColor = amoledAccent(Color(0xFF6366F1)))
            ) {
                Text(t("সংশোধন করুন"), color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(t("বাতিল"))
            }
        }
    )
}

// ── Picker dialog for choosing a folder when bookmarking a question ──
@Composable
fun FolderPickerDialog(
    question: isr.offlineproject.bcsguru.model.Question,
    folders: Map<String, Set<String>>,
    currentFolders: List<String>,
    onDismiss: () -> Unit,
    onToggleFolder: (isr.offlineproject.bcsguru.model.Question, String) -> Unit,
    onCreateFolder: (String) -> Unit
) {
    var showCreateNew by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    val isEnglish = LocalAppLanguage.current == "English"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Folder, null, tint = amoledAccent(Color(0xFF6366F1)))
                Spacer(Modifier.width(8.dp))
                Text(t("ফোল্ডার নির্বাচন"), fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column {
                Text(t("প্রশ্নটি কোন ফোল্ডারে সংরক্ষণ করবেন?"), fontSize = 12.sp, color = Color.Gray)
                Spacer(Modifier.height(12.dp))

                folders.keys.sortedBy { if (it == DEFAULT_FOLDER) "" else it }.forEach { folderName ->
                    val isInFolder = currentFolders.contains(folderName)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleFolder(question, folderName) }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isInFolder,
                            onCheckedChange = { onToggleFolder(question, folderName) },
                            colors = CheckboxDefaults.colors(checkedColor = amoledAccent(Color(0xFF6366F1)))
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            if (folderName == DEFAULT_FOLDER) Icons.Default.Star else Icons.Default.Folder,
                            null,
                            tint = if (folderName == DEFAULT_FOLDER) amoledAccent(Color(0xFFF59E0B)) else amoledAccent(Color(0xFF6366F1)),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(if (isEnglish && folderName == DEFAULT_FOLDER) "⭐ Favorites" else folderName, fontSize = 14.sp)
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                if (showCreateNew) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newFolderName,
                            onValueChange = { newFolderName = it },
                            placeholder = { Text(t("নতুন ফোল্ডারের নাম")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        IconButton(
                            onClick = {
                                if (newFolderName.isNotBlank()) {
                                    onCreateFolder(newFolderName.trim())
                                    newFolderName = ""
                                    showCreateNew = false
                                }
                            }
                        ) {
                            Icon(Icons.Default.Check, null, tint = amoledAccent(Color(0xFF10B981)))
                        }
                    }
                } else {
                    TextButton(
                        onClick = { showCreateNew = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(t("নতুন ফোল্ডার তৈরি করুন"), fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(t("সম্পন্ন"))
            }
        }
    )
}

@Composable
fun EmptySaved(icon: ImageVector, message: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, null, modifier = Modifier.size(64.dp), tint = Color.Gray.copy(alpha = 0.5f))
        Spacer(Modifier.height(16.dp))
        Text(message, color = Color.Gray)
    }
}

@Composable
fun TopicCard(topic: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(8.dp)
                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp))
            )
            Spacer(Modifier.width(12.dp))
            Text(topic, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
        }
    }
}
