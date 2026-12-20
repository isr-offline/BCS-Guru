package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatabaseMgmtScreen(viewModel: QuestionViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val stats = uiState.dbStats
    
    var showDeleteQuestionsDialog by remember { mutableStateOf(false) }
    var showDeleteUserDbDialog by remember { mutableStateOf(false) }
    var showResetUserDialog by remember { mutableStateOf(false) }
    var showResetStatsDialog by remember { mutableStateOf(false) }
    var showFullResetDialog by remember { mutableStateOf(false) }
    var showResetSyllabusDialog by remember { mutableStateOf(false) }
    var showUploadDoseDialog by remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("ডেটাবেজ ম্যানেজমেন্ট", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(MainScreen.HOME) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.refreshDbStats() }) {
                        Icon(Icons.Default.Refresh, "Refresh")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .background(amoledSurface(Color(0xFFF8FAFC))),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Database Stats
            item {
                Text("বর্তমান স্ট্যাটাস", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.Gray)
            }
            
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
                    elevation = CardDefaults.cardElevation(2.dp)
                ) {
                    Column(Modifier.padding(20.dp)) {
                        StatInfoRow("মোট প্রশ্ন", "${stats.totalQuestions}টি", Icons.Default.QuestionAnswer, amoledAccent(Color(0xFF6366F1)))
                        HorizontalDivider(Modifier.padding(vertical = 12.dp))
                        StatInfoRow("মোট টপিক", "${stats.totalTopics}টি", Icons.Default.Storage, amoledAccent(Color(0xFF10B981)))
                        HorizontalDivider(Modifier.padding(vertical = 12.dp))
                        StatInfoRow("মোট ডেইলি ডোজ", "${stats.totalDoses}টি", Icons.Default.Refresh, amoledAccent(Color(0xFFF59E0B)))
                    }
                }
            }

            // 2. Data Management
            item {
                Spacer(Modifier.height(16.dp))
                Text("ডেটা আপলোড", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.Gray)
            }


            item {
                ManagementActionCard(
                    title = "Daily Dose আপলোড",
                    description = "CSV ফাইল থেকে নতুন ডেইলি ডোজ আপলোড করুন। (ফরম্যাট: Title, Content...)",
                    icon = Icons.Default.CloudUpload,
                    buttonText = "আপলোড মেনু",
                    color = amoledAccent(Color(0xFF10B981))
                ) {
                    showUploadDoseDialog = true
                }
            }

            item {
                ManagementActionCard(
                    title = "কাস্টম টপিক রিসেট",
                    description = "আপনার যোগ করা সব কাস্টম টপিক মুছে ফেলুন এবং ডিফল্ট সিলেবাসে ফিরে যান।",
                    icon = Icons.Default.Storage,
                    buttonText = "সিলেবাস রিসেট",
                    color = amoledAccent(Color(0xFF6366F1))
                ) {
                    showResetSyllabusDialog = true
                }
            }

            // 3. Dangerous Actions
            item {
                Spacer(Modifier.height(16.dp))
                Text("রিসেট অপশন (সাবধান হোন)", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.Gray)
            }

            item {
                ManagementActionCard(
                    title = "ইউজার ইনফো রিসেট",
                    description = "আপনার প্রোফাইল এবং সেটিংস মুছে ফেলুন। প্রশ্নব্যাংক বা ইতিহাস মুছে যাবে না।",
                    icon = Icons.Default.Person,
                    buttonText = "রিসেট করুন",
                    color = amoledAccent(Color(0xFF3B82F6))
                ) {
                    showResetUserDialog = true
                }
            }

            item {
                ManagementActionCard(
                    title = "পরিসংখ্যান ও পরীক্ষার ইতিহাস রিসেট",
                    description = "আপনার সব পরীক্ষার ফলাফল এবং সিলেবাস প্রগ্রেস মুছে ফেলুন। প্রোফাইল বা প্রশ্নব্যাংক মুছবে না।",
                    icon = Icons.Default.Refresh,
                    buttonText = "ইতিহাস মুছুন",
                    color = amoledAccent(Color(0xFF8B5CF6))
                ) {
                    showResetStatsDialog = true
                }
            }

            item {
                ManagementActionCard(
                    title = "ইউজার ইম্পোর্টকৃত ডাটাবেজ মুছে ফেলুন",
                    description = "শেয়ার করা CSV বা কাস্টম ফাইল থেকে ডাটাবেজে যুক্ত করা প্রশ্নগুলি (user_questions) মুছে ফেলুন। মূল অ্যাপের প্রশ্ন অক্ষত থাকবে।",
                    icon = Icons.Default.DeleteForever,
                    buttonText = "ইম্পোর্টকৃত ডাটা মুছুন",
                    color = amoledAccent(Color(0xFFE11D48))
                ) {
                    showDeleteUserDbDialog = true
                }
            }

            item {
                ManagementActionCard(
                    title = "সব প্রশ্ন মুছে ফেলুন",
                    description = "আপনার আপলোড করা বা সেভ করা সব প্রশ্ন মুছে ফেলুন। অ্যাপের ডিফল্ট প্রশ্ন থাকবে।",
                    icon = Icons.Default.QuestionAnswer,
                    buttonText = "সব মুছুন",
                    color = amoledAccent(Color(0xFFF97316))
                ) {
                    showDeleteQuestionsDialog = true
                }
            }

            item {
                ManagementActionCard(
                    title = "সম্পূর্ণ রিসেট",
                    description = "অ্যাপের সব ডেটা, ইতিহাস, এবং প্রশ্ন মুছে ফেলে নতুন করে শুরু করুন।",
                    icon = Icons.Default.DeleteForever,
                    buttonText = "সম্পূর্ণ রিসেট",
                    color = amoledAccent(Color(0xFFEF4444))
                ) {
                    showFullResetDialog = true
                }
            }
        }
    }


    // Dialogs
    if (showUploadDoseDialog) {
        isr.offlineproject.bcsguru.ui.components.UploadDoseDialog(
            onDismiss = { showUploadDoseDialog = false },
            onUpload = { type, uri ->
                try {
                    val contentResolver = context.contentResolver
                    contentResolver.openInputStream(uri)?.use { stream ->
                        viewModel.uploadDailyDoses(stream, type)
                        android.widget.Toast.makeText(context, "Daily Doses uploaded successfully", android.widget.Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    android.widget.Toast.makeText(context, "Failed to upload", android.widget.Toast.LENGTH_SHORT).show()
                }
                showUploadDoseDialog = false
            }
        )
    }

    if (showResetSyllabusDialog) {
        ConfirmMgmtDialog(
            title = "সিলেবাস রিসেট?",
            text = "আপনি কি নিশ্চিত যে আপনার যোগ করা সব কাস্টম টপিক মুছে ফেলতে চান?",
            onConfirm = {
                viewModel.clearCustomTopics()
                showResetSyllabusDialog = false
            },
            onDismiss = { showResetSyllabusDialog = false }
        )
    }

    if (showResetUserDialog) {
        ConfirmMgmtDialog(
            title = "ইউজার রিসেট?",
            text = "আপনি কি নিশ্চিত যে আপনার প্রোফাইল এবং সেটিংস রিসেট করতে চান?",
            onConfirm = {
                viewModel.resetUser()
                showResetUserDialog = false
            },
            onDismiss = { showResetUserDialog = false }
        )
    }

    if (showResetStatsDialog) {
        ConfirmMgmtDialog(
            title = "ইতিহাস রিসেট?",
            text = "আপনি কি নিশ্চিত যে আপনার সব পরীক্ষার ইতিহাস এবং প্রগ্রেস রিসেট করতে চান? এটি আর ফিরে পাওয়া যাবে না।",
            onConfirm = {
                viewModel.resetStatsAndHistory()
                showResetStatsDialog = false
            },
            onDismiss = { showResetStatsDialog = false }
        )
    }

    if (showDeleteUserDbDialog) {
        ConfirmMgmtDialog(
            title = "ইম্পোর্টকৃত ডাটা মুছবেন?",
            text = "আপনি কি নিশ্চিত যে শেয়ার করা CSV বা কাস্টম ফাইল থেকে ইম্পোর্ট করা সব প্রশ্ন মুছে ফেলতে চান? মূল অ্যাপের প্রশ্ন অপরিবর্তিত থাকবে।",
            onConfirm = {
                viewModel.deleteUserSharedDatabase()
                showDeleteUserDbDialog = false
            },
            onDismiss = { showDeleteUserDbDialog = false }
        )
    }

    if (showDeleteQuestionsDialog) {
        ConfirmMgmtDialog(
            title = "প্রশ্ন মুছবেন?",
            text = "আপনি কি নিশ্চিত যে আপনার সংরক্ষিত সব প্রশ্ন মুছে ফেলতে চান? এটি আর ফিরে পাওয়া যাবে না।",
            onConfirm = {
                viewModel.deleteAllQuestions()
                showDeleteQuestionsDialog = false
            },
            onDismiss = { showDeleteQuestionsDialog = false }
        )
    }

    if (showFullResetDialog) {
        ConfirmMgmtDialog(
            title = "সম্পূর্ণ রিসেট?",
            text = "আপনি কি নিশ্চিত যে পুরো অ্যাপের ডেটা রিসেট করতে চান? সব ইতিহাস এবং প্রগ্রেস মুছে যাবে!",
            onConfirm = {
                viewModel.totalReset()
                showFullResetDialog = false
            },
            onDismiss = { showFullResetDialog = false }
        )
    }
}

@Composable
fun StatInfoRow(label: String, value: String, icon: ImageVector, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
            modifier = Modifier.size(40.dp),
            shape = RoundedCornerShape(10.dp),
            color = color.copy(alpha = 0.1f)
        ) {
            Icon(icon, null, modifier = Modifier.padding(10.dp), tint = color)
        }
        Spacer(Modifier.width(16.dp))
        Text(label, modifier = Modifier.weight(1f), color = Color.DarkGray)
        Text(value, fontWeight = FontWeight.Bold, color = amoledText(Color(0xFF1E293B)))
    }
}

@Composable
fun ManagementActionCard(
    title: String,
    description: String,
    icon: ImageVector,
    buttonText: String,
    color: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = color, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(16.dp))
                Text(title, fontWeight = FontWeight.Black, fontSize = 18.sp, color = color)
            }
            Spacer(Modifier.height(8.dp))
            Text(description, fontSize = 13.sp, color = Color.Gray)
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onClick,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = color),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(buttonText, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun ConfirmMgmtDialog(title: String, text: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("হ্যাঁ নিশ্চিত", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("না, ফিরে যান")
            }
        }
    )
}
