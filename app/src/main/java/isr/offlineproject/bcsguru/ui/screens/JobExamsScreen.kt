package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import isr.offlineproject.bcsguru.ui.components.ManualAddQuestionDialog
import isr.offlineproject.bcsguru.ui.components.UploadExamDialog
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledText


@Composable

fun JobSetItem(
    name: String, 
    category: String,
    questionCount: Int,
    onStartExam: () -> Unit, 
    onBrowseQuestions: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(48.dp).background(amoledAccent(Color(0xFFF59E0B)).copy(alpha = 0.1f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.HistoryEdu, null, tint = amoledText(Color(0xFFF59E0B)))
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    val categoryLabel = when (category) {
                        "প্রাইমারি" -> "প্রাইমারি শিক্ষক নিয়োগ"
                        "এনটিআরসিএ" -> "এনটিআরসিএ"
                        "জব সলিউশন" -> "জব সলিউশন"
                        else -> "বিসিএস প্রিলিমিনারি"
                    }
                    Text("$categoryLabel • $questionCount নম্বর", fontSize = 12.sp, color = Color.Gray)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, "Delete", tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f))
                }
            }
            
            Spacer(Modifier.height(16.dp))
            
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = onStartExam,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = amoledAccent(Color(0xFF10B981)))
                ) {
                    Icon(Icons.Default.PlayArrow, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("পরীক্ষা দিন")
                }
                
                OutlinedButton(
                    onClick = onBrowseQuestions,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(Icons.AutoMirrored.Filled.List, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("প্রশ্ন দেখুন")
                }
            }
        }
    }
}

@Composable
fun ExamModeSelectionDialog(
    onDismiss: () -> Unit,
    onModeSelected: (String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("পরীক্ষার ধরন নির্বাচন করুন", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                ModeCard(
                    title = "অনুশীলন (Practice)",
                    desc = "ধারাবাহিক প্রশ্ন, কোনো সময়সীমা নেই। শিখার জন্য সেরা।",
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    color = amoledAccent(Color(0xFF6366F1)),
                    onClick = { onModeSelected("Job Solution") }
                )
                ModeCard(
                    title = "বাস্তব পরীক্ষা (Real Exam)",
                    desc = "এলোমেলো প্রশ্ন এবং নির্দিষ্ট সময়সীমা। প্রস্তুতির হার যাচাই করুন।",
                    icon = Icons.Default.Timer,
                    color = amoledAccent(Color(0xFFE11D48)),
                    onClick = { onModeSelected("Real") }
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        },
        shape = RoundedCornerShape(24.dp)
    )
}

@Composable
private fun ModeCard(
    title: String,
    desc: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.08f)),
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.2f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(40.dp).background(color.copy(alpha = 0.1f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = color, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(16.dp))
            Column {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = color)
                Text(desc, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JobExamsScreen(viewModel: QuestionViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val category = uiState.selectedJobCategory ?: "BCS"
    val jobSets = uiState.jobSets
    
    val context = androidx.compose.ui.platform.LocalContext.current
    val superUserManager = remember { isr.offlineproject.bcsguru.model.SuperUserManager(context) }
    val deletedSets = remember { superUserManager.getDeletedSets() }
    // Filter out deleted sets from the list
    val visibleJobSets = remember(jobSets, deletedSets) {
        jobSets.filter { !deletedSets.contains(it) }
    }
    var showUploadDialog by remember { mutableStateOf(false) }
    var showManualAddDialog by remember { mutableStateOf(false) }
    var showAddChoiceDialog by remember { mutableStateOf(false) }
    var selectedSetForMode by remember { mutableStateOf<String?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var deleteTargetSet by remember { mutableStateOf<String?>(null) }
    var deletePassword by remember { mutableStateOf("") }
    var deleteError by remember { mutableStateOf<String?>(null) }
    
    val currentSetForMode = selectedSetForMode
    if (currentSetForMode != null) {
        ExamModeSelectionDialog(
            onDismiss = { selectedSetForMode = null },
            onModeSelected = { mode ->
                viewModel.startExam(
                    mode = mode, 
                    category = category, 
                    examName = currentSetForMode,
                    count = 0 
                )
                selectedSetForMode = null
            }
        )
    }

    if (showUploadDialog) {
        UploadExamDialog(
            category = category,
            onDismiss = { showUploadDialog = false },
            onUpload = { name, date, stream ->
                viewModel.uploadQuestionsFromCsv(stream, category = category, examName = name, examDate = date)
                showUploadDialog = false
            }
        )
    }

    if (showManualAddDialog) {
        ManualAddQuestionDialog(
            initialMode = 1,
            initialJobCategory = category,
            jobCategories = viewModel.jobCategories,
            onDismiss = { showManualAddDialog = false },
            onSaveQuestion = { question, syllabusPath ->
                viewModel.addManualUserQuestion(question, syllabusPath)
            }
        )
    }

    if (showAddChoiceDialog) {
        AlertDialog(
            onDismissRequest = { showAddChoiceDialog = false },
            title = { Text("$category প্রশ্ন যোগ করুন", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilledTonalButton(
                        onClick = {
                            showAddChoiceDialog = false
                            showManualAddDialog = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.EditNote, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("ম্যানুয়ালি প্রশ্ন ও সেট যোগ করুন", modifier = Modifier.weight(1f))
                    }
                    OutlinedButton(
                        onClick = {
                            showAddChoiceDialog = false
                            showUploadDialog = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.CloudUpload, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("CSV ফাইল আপলোড করুন", modifier = Modifier.weight(1f))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddChoiceDialog = false }) { Text("বন্ধ করুন") }
            }
        )
    }
    // Super User Delete Dialog
    if (showDeleteDialog && deleteTargetSet != null) {
        if (!superUserManager.isSuperUserSet()) {
            // Not a super user → show warning
            AlertDialog(
                onDismissRequest = {
                    showDeleteDialog = false
                    deleteTargetSet = null
                    deletePassword = ""
                    deleteError = null
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Lock, null, tint = amoledText(Color(0xFFDC2626)), modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(12.dp))
                        Text("মুছে ফেলা অসম্ভব", fontWeight = FontWeight.Bold)
                    }
                },
                text = {
                    Column {
                        Text(
                            "আপনি সুপার ইউজার নন। শুধুমাত্র সুপার ইউজাররা প্রশ্ন সেট মুছে ফেলতে পারেন।",
                            fontSize = 15.sp,
                            color = Color(0xFF475569),
                            lineHeight = 22.sp
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(
                            "সুপার ইউজার হতে 'অ্যাডমিন' প্যানেল থেকে 'সুপার ইউজার হোন' অপশন ব্যবহার করুন।",
                            fontSize = 13.sp,
                            color = Color(0xFF64748B),
                            lineHeight = 20.sp
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { viewModel.navigateTo(MainScreen.ADMIN_PANEL); showDeleteDialog = false; deleteTargetSet = null }) {
                        Text("অ্যাডমিন প্যানেলে যান", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteDialog = false; deleteTargetSet = null; deletePassword = ""; deleteError = null }) {
                        Text("বাতিল")
                    }
                },
                shape = RoundedCornerShape(24.dp)
            )
        } else {
            // Is super user → verify password before delete
            AlertDialog(
                onDismissRequest = {
                    showDeleteDialog = false
                    deleteTargetSet = null
                    deletePassword = ""
                    deleteError = null
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.VerifiedUser, null, tint = amoledText(Color(0xFFF59E0B)), modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(12.dp))
                        Text("সুপার ইউজার ভেরিফিকেশন", fontWeight = FontWeight.Bold)
                    }
                },
                text = {
                    Column {
                        Text(
                            "'${deleteTargetSet}' সেটটি মুছে ফেলতে আপনার সুপার ইউজার পাসওয়ার্ড দিন।",
                            fontSize = 14.sp,
                            color = Color(0xFF475569),
                            lineHeight = 20.sp
                        )
                        Spacer(Modifier.height(16.dp))
                        OutlinedTextField(
                            value = deletePassword,
                            onValueChange = { deletePassword = it; deleteError = null },
                            label = { Text("সুপার ইউজার পাসওয়ার্ড") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                            singleLine = true,
                            isError = deleteError != null
                        )
                        val currentDeleteError = deleteError
                        if (currentDeleteError != null) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                currentDeleteError,
                                color = amoledAccent(Color(0xFFDC2626)),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val targetSet = deleteTargetSet ?: return@TextButton
                            if (superUserManager.verifyPassword(deletePassword)) {
                                superUserManager.addDeletedSet(targetSet)
                                viewModel.deleteJobExam(category, targetSet)
                                showDeleteDialog = false
                                deleteTargetSet = null
                                deletePassword = ""
                                deleteError = null
                            } else {
                                deleteError = "পাসওয়ার্ড ভুল। আবার চেষ্টা করুন।"
                            }
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = amoledAccent(Color(0xFFDC2626)))
                    ) {
                        Text("মুছে ফেলুন", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteDialog = false; deleteTargetSet = null; deletePassword = ""; deleteError = null }) {
                        Text("বাতিল")
                    }
                },
                shape = RoundedCornerShape(24.dp)
            )
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("$category বিগত বছরের প্রশ্ন") },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(MainScreen.QUESTION_BANK) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showUploadDialog = true }) {
                        Icon(Icons.Default.CloudUpload, "Upload CSV")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddChoiceDialog = true },
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(Icons.Default.Add, "Add Set")
            }
        }
    ) { paddingValues ->
        if (visibleJobSets.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("এই ক্যাটাগরিতে কোনো প্রশ্ন নেই", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    Text("মুছে ফেলা সেটগুলো ড্যাশবোর্ডে দেখুন", fontSize = 13.sp, color = Color.Gray)
                }
            }
        } else {
            val questionCountMap by produceState(
                initialValue = emptyMap<String, Int>(),
                key1 = visibleJobSets
            ) {
                value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    viewModel.getQuestionCountsForSets(visibleJobSets)
                }
            }
            LazyColumn(
                modifier = Modifier.padding(paddingValues).fillMaxSize().background(MaterialTheme.colorScheme.background),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(visibleJobSets, key = { it }) { setName ->
                    JobSetItem(
                        name = setName,
                        category = category,
                        questionCount = questionCountMap[setName] ?: 0,
                        onStartExam = { selectedSetForMode = setName },
                        onBrowseQuestions = { viewModel.loadJobQuestions(setName) },
                        onDelete = { deleteTargetSet = setName; showDeleteDialog = true }
                    )
                }
            }
        }
    }
}





