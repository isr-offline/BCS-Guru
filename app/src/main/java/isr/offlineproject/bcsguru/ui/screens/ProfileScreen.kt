package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.net.Uri
import androidx.compose.ui.platform.LocalContext
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import isr.offlineproject.bcsguru.ui.theme.t
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(viewModel: QuestionViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val isEnglish = uiState.userSettings.language == "English"
    val totalExams = uiState.examHistory.size
    val totalScore = uiState.examHistory.sumOf { it.score }
    val totalPossible = uiState.examHistory.sumOf { it.total }
    val averageScore = if (totalPossible > 0) (totalScore * 100) / totalPossible else 0

    var isEditMode by remember { mutableStateOf(false) }
    var editedName by remember(uiState.userProfile.name) { mutableStateOf(uiState.userProfile.name) }
    var editedTitle by remember(uiState.userProfile.title) { mutableStateOf(uiState.userProfile.title) }
    var showAvatarPicker by remember { mutableStateOf(false) }
    var selectedAvatar by remember { mutableStateOf(uiState.userProfile.avatar ?: "🧑‍🎓") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("প্রোফাইল") },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(MainScreen.HOME) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(onClick = {
                        if (isEditMode) {
                            viewModel.updateProfile(editedName, editedTitle, selectedAvatar)
                        }
                        isEditMode = !isEditMode
                    }) {
                        Text(if (isEditMode) "Save" else "Edit", color = MaterialTheme.colorScheme.primary)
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
                .verticalScroll(rememberScrollState()),

            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(8.dp))
            
            // Avatar — shows emoji, actual gallery photo, or default student
            val currentAvatar = if (isEditMode) selectedAvatar else (uiState.userProfile.avatar ?: "🧑‍🎓")
            val isCurrentAvatarUri = currentAvatar.startsWith("content://") || currentAvatar.startsWith("file://")
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .background(
                        Brush.linearGradient(
                            listOf(amoledAccent(Color(0xFF6366F1)), amoledAccent(Color(0xFF8B5CF6)))
                        ),
                        CircleShape
                    )
                    .clickable(enabled = isEditMode) { showAvatarPicker = true },
                contentAlignment = Alignment.Center
            ) {
                if (isCurrentAvatarUri) {
                    // Render the actual gallery photo
                    OfflineImage(
                        imagePath = currentAvatar,
                        contentDescription = "Profile picture",
                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text(
                        currentAvatar,
                        fontSize = 40.sp
                    )
                }
                if (isEditMode) {
                    // Camera overlay badge
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = 4.dp, y = 4.dp)
                            .size(28.dp)
                            .background(amoledSurface(Color.White), CircleShape)
                            .border(2.dp, amoledAccent(Color(0xFF6366F1)), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Change avatar",
                            tint = amoledText(Color(0xFF6366F1)),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
            
            Spacer(Modifier.height(16.dp))
            
            if (isEditMode) {
                OutlinedTextField(
                    value = editedName,
                    onValueChange = { editedName = it },
                    label = { Text("আপনার নাম") },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = editedTitle,
                    onValueChange = { editedTitle = it },
                    label = { Text("লক্ষ্য/টাইটেল") },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)
                )
            } else {
                Text(uiState.userProfile.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(uiState.userProfile.title, color = Color.Gray)
            }

            
            Spacer(Modifier.height(8.dp))

            
            // Stats Row
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ProfileStatCard("মোট পরীক্ষা", "$totalExams", Modifier.weight(1f)) { viewModel.navigateTo(MainScreen.HISTORY) }
                ProfileStatCard("গড় স্কোর", "$averageScore%", Modifier.weight(1f)) { viewModel.navigateTo(MainScreen.PREPARATION_TRACKER) }
            }
            
            Spacer(Modifier.height(16.dp))
            
            // Personal Growth Tools
            Text(t("ক্যারিয়ার টুলস"), fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp))
            Spacer(Modifier.height(8.dp))
            
            ProfileToolItem(t("অ্যাডভান্সড স্টাডি প্ল্যান"), t("Daily Goal ও লক্ষ্য"), Icons.AutoMirrored.Filled.TrendingUp, amoledAccent(Color(0xFF6366F1))) {
                viewModel.navigateTo(MainScreen.ADVANCED_STUDY_PLAN)
            }
            ProfileToolItem(t("প্রিপারেশন ট্র্যাকার"), t("বিস্তারিত পরিসংখ্যান"), Icons.Default.BarChart, amoledAccent(Color(0xFF10B981))) {
                viewModel.navigateTo(MainScreen.PREPARATION_TRACKER)
            }

            Spacer(Modifier.height(16.dp))

            // Achievement Card (Dynamic Level Progress)
            val (levelName, xp, levelProgress) = viewModel.getStudentLevel()
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            modifier = Modifier.size(48.dp),
                            shape = CircleShape,
                            color = amoledAccent(Color(0xFF6366F1)).copy(0.1f)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.MilitaryTech, null, tint = amoledAccent(Color(0xFFFFD700)), modifier = Modifier.size(24.dp))
                            }
                        }
                        Spacer(Modifier.width(16.dp))
                        Column {
                            Text(levelName, fontWeight = FontWeight.Black, fontSize = 20.sp, color = amoledText(Color(0xFF1E293B)))
                            Text(if (isEnglish) "$xp XP earned" else "$xp XP অর্জিত হয়েছে", fontSize = 12.sp, color = Color.Gray)
                        }
                    }
                    
                    Spacer(Modifier.height(20.dp))
                    
                    LinearProgressIndicator(
                        progress = { levelProgress },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                        color = amoledAccent(Color(0xFF6366F1)),
                        trackColor = amoledSurface(Color(0xFFF1F5F9))
                    )
                    
                    Spacer(Modifier.height(8.dp))
                    
                    val thresholds = viewModel.getLevelThresholds()
                    val nextLevel = thresholds.find { it.minXp > xp }
                    if (nextLevel != null) {
                        Text(
                            if (isEnglish) "Next level: ${nextLevel.name} — need ${nextLevel.minXp - xp} more XP" else "পরবর্তী লেভেল: ${nextLevel.name} ইউনিটে পৌঁছাতে আরও ${nextLevel.minXp - xp} XP প্রয়োজন",
                            fontSize = 11.sp,
                            color = amoledText(Color(0xFF6366F1)), fontWeight =  FontWeight.Bold
                        )
                    } else {
                        Text(t("আপনি সর্বোচ্চ লেভেলে (Guru) আছেন!"), fontSize = 11.sp, color = amoledText(Color(0xFF10B981)), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
    
    // Avatar Picker Dialog
    if (showAvatarPicker) {
        AvatarPickerDialog(
            selectedAvatar = selectedAvatar,
            onSelect = { emoji ->
                selectedAvatar = emoji
                showAvatarPicker = false
            },
            onDismiss = { showAvatarPicker = false }
        )
    }
}

@Composable
fun ProfileStatCard(label: String, value: String, modifier: Modifier = Modifier, onClick: () -> Unit = {}) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White))
    ) {
        Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, fontSize = 12.sp, color = Color.Gray)
            Text(value, fontSize = 24.sp, fontWeight = FontWeight.Black, color = amoledText(Color(0xFF1E293B)))
        }
    }
}

@Composable
fun ProfileToolItem(title: String, subtitle: String, icon: ImageVector, color: Color, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 4.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White))
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).background(color.copy(0.1f), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = color)
            }
            Spacer(Modifier.width(16.dp))
            Column {
                Text(title, fontWeight = FontWeight.Bold)
                Text(subtitle, fontSize = 12.sp, color = Color.Gray)
            }
            Spacer(Modifier.weight(1f))
            Icon(Icons.Default.ChevronRight, null, tint = Color.LightGray)
        }
    }
}

// ── Avatar Picker Dialog ──
private val avatarOptions = listOf(
    "🧑‍🎓", "👨‍🏫", "👩‍💻", "🎓", "📚", "⭐",
    "🏆", "💡", "🎯", "🔥", "💪", "🧠",
    "🌟", "📖", "✏️", "🎨", "🔬", "🌍",
    "💻", "📝", "🗣️", "🤝", "🚀", "🎉",
    "🌿", "🧣", "👤"
)

@Composable
fun AvatarPickerDialog(
    selectedAvatar: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Face, null, tint = amoledAccent(Color(0xFF6366F1)), modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(10.dp))
                Text("প্রোফাইল ছবি", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column {
                Text("আপনার অবতার নির্বাচন করুন", fontSize = 13.sp, color = Color.Gray)
                Spacer(Modifier.height(16.dp))
                // Gallery picker button — copies image to internal storage for permanent access
                val context = LocalContext.current
                val galleryLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.GetContent()
                ) { uri: Uri? ->
                    if (uri != null) {
                        // Copy content:// URI to internal storage so it survives app restarts
                        val savedPath = try {
                            val inputStream = context.contentResolver.openInputStream(uri)
                            if (inputStream != null) {
                                val avatarFile = java.io.File(context.filesDir, "profile_avatar_${System.currentTimeMillis()}.jpg")
                                inputStream.use { input ->
                                    avatarFile.outputStream().use { output ->
                                        input.copyTo(output)
                                    }
                                }
                                "file://${avatarFile.absolutePath}"
                            } else null
                        } catch (e: Exception) {
                            e.printStackTrace()
                            null
                        }
                        if (savedPath != null) {
                            onSelect(savedPath)
                        }
                    }
                }
                Surface(
                    onClick = { galleryLauncher.launch("image/*") },
                    shape = RoundedCornerShape(12.dp),
                    color = amoledSurface(Color(0xFFF1F5F9)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Default.PhotoLibrary, null, tint = amoledAccent(Color(0xFF6366F1)), modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("গ্যালারি থেকে ছবি নির্বাচন করুন", color = amoledAccent(Color(0xFF6366F1)), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Spacer(Modifier.weight(1f))
                        Icon(Icons.Default.ChevronRight, null, tint = amoledAccent(Color(0xFF6366F1)))
                    }
                }
                Spacer(Modifier.height(16.dp))
                // Avatar grid
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    avatarOptions.chunked(6).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            row.forEach { emoji ->
                                val isSelected = emoji == selectedAvatar
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isSelected) amoledAccent(Color(0xFF6366F1)).copy(alpha = 0.15f)
                                            else amoledSurface(Color(0xFFF1F5F9))
                                        )
                                        .then(
                                            if (isSelected) Modifier.border(2.dp, amoledAccent(Color(0xFF6366F1)), CircleShape)
                                            else Modifier.border(1.dp, amoledSurface(Color(0xFFE2E8F0)), CircleShape)
                                        )
                                        .clickable { onSelect(emoji) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(emoji, fontSize = 22.sp)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = amoledAccent(Color(0xFF6366F1)), fontWeight = FontWeight.Bold)
            }
        }
    )
}
