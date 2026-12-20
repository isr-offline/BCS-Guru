package isr.offlineproject.bcsguru.ui.screens

import android.net.nsd.NsdServiceInfo
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import com.google.zxing.BinaryBitmap
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import androidx.core.content.ContextCompat
import android.Manifest
import android.content.pm.PackageManager
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import isr.offlineproject.bcsguru.viewmodel.MultiplayerState
import isr.offlineproject.bcsguru.viewmodel.MultiplayerViewModel
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import kotlinx.coroutines.launch
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MultiplayerSetupScreen(
    multiplayerViewModel: MultiplayerViewModel,
    questionViewModel: QuestionViewModel,
    onBack: () -> Unit,
    onStartBattle: () -> Unit
) {
    val uiState by multiplayerViewModel.uiState.collectAsState()
    val qUiState by questionViewModel.uiState.collectAsState()

    // Navigate to BattleScreen when game starts
    LaunchedEffect(uiState.state) {
        if (uiState.state == MultiplayerState.IN_BATTLE) {
            onStartBattle()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("১ vs ১ ব্যাটেল সেটআপ") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "পেছনে")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when (uiState.state) {
                MultiplayerState.IDLE -> {
                    var competitionName by remember { mutableStateOf("বিসিএস মাস্টার ব্যাটেল") }
                    var password by remember { mutableStateOf("") }
                    
                    BattleModeSelector(
                        competitionName = competitionName,
                        onNameChange = { competitionName = it },
                        password = password,
                        onPasswordChange = { password = it },
                        onHost = { multiplayerViewModel.startHosting(competitionName, password.ifBlank { null }) },
                        onJoin = { multiplayerViewModel.startDiscovery() }
                    )
                }
                MultiplayerState.HOSTING -> {
                    HostingView(
                        hostQrCode = uiState.hostQrCode,
                        discoveredServices = uiState.discoveredServices,
                        onCancel = { multiplayerViewModel.resetToIdle() }
                    )
                }
                MultiplayerState.DISCOVERING -> {
                    if (uiState.isScanning) {
                        QrScannerOverlay(
                            onQrScanned = { data ->
                                val parts = data.split(":")
                                if (parts.size == 2) {
                                    multiplayerViewModel.connectToDirectAddress(parts[0], parts[1].toInt())
                                    multiplayerViewModel.stopScanning()
                                }
                            },
                            onClose = { multiplayerViewModel.stopScanning() }
                        )
                    } else {
                        DiscoveryView(
                            services = uiState.discoveredServices,
                            onSelect = { multiplayerViewModel.connectToService(it) },
                            onScanQr = { multiplayerViewModel.startScanning() },
                            onCancel = { multiplayerViewModel.resetToIdle() }
                        )
                    }
                }
                MultiplayerState.CONNECTING -> {
                    var showConfirm by remember { mutableStateOf(false) }
                    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        CircularProgressIndicator()
                        Spacer(Modifier.height(16.dp))
                        Text("হোস্টের সাথে সংযোগ করা হচ্ছে...", style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(32.dp))
                        TextButton(onClick = { showConfirm = true }) {
                            Text("সংযোগ বাতিল করুন")
                        }
                    }
                    if (showConfirm) {
                        MultiplayerConfirmationDialog(
                            title = "সংযোগ বাতিল করবেন?",
                            text = "আপনি কি নিশ্চিত সংযোগ বন্ধ করতে চান?",
                            onConfirm = { 
                                showConfirm = false
                                multiplayerViewModel.resetToIdle() 
                            },
                            onDismiss = { showConfirm = false }
                        )
                    }
                }
                MultiplayerState.CONNECTED -> {
                    if (uiState.requiresPassword) {
                        PasswordDialog(
                            error = uiState.authError,
                            onSubmit = { multiplayerViewModel.submitPassword(it) },
                            onCancel = { multiplayerViewModel.resetToIdle() }
                        )
                    } else if (uiState.handshakeComplete || uiState.isHost) {
                        if (uiState.isHost) {
                            HostGameConfigView(
                                onStartWithQuestions = { topic, questions, timeLimit, negMarking ->
                                    multiplayerViewModel.initAndStartGame(topic, questions, timeLimit, negMarking)
                                },
                                questionViewModel = questionViewModel
                            )
                        } else {
                            WaitingForHostView(uiState.competitionName, onCancel = { multiplayerViewModel.resetToIdle() })
                        }
                    } else {
                        // Handshake in progress
                        var showConfirm by remember { mutableStateOf(false) }
                        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            CircularProgressIndicator()
                            Spacer(Modifier.height(16.dp))
                            Text("সংযোগ স্থাপন করা হচ্ছে...", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(32.dp))
                            TextButton(onClick = { showConfirm = true }) {
                                Text("বাতিল")
                            }
                        }
                        if (showConfirm) {
                            MultiplayerConfirmationDialog(
                                title = "বাতিল করবেন?",
                                text = "আপনি কি সংযোগ বিচ্ছিন্ন করতে চান?",
                                onConfirm = { 
                                    showConfirm = false
                                    multiplayerViewModel.resetToIdle() 
                                },
                                onDismiss = { showConfirm = false }
                            )
                        }
                    }
                }
                MultiplayerState.ERROR -> {
                    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Text("⚠️", fontSize = 48.sp)
                        Spacer(Modifier.height(16.dp))
                        Text(uiState.errorMessage ?: "অজানা ত্রুটি", style = MaterialTheme.typography.bodyLarge)
                        Spacer(Modifier.height(24.dp))
                        Button(onClick = { multiplayerViewModel.resetToIdle() }) {
                            Text("পুনরায় চেষ্টা করুন")
                        }
                    }
                }
                else -> {
                    // IN_BATTLE and FINISHED are handled by the BattleScreen
                }
            }
        }
    }
}

@Composable
fun BattleModeSelector(
    competitionName: String,
    onNameChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    onHost: () -> Unit,
    onJoin: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "যুদ্ধের জন্য প্রস্তুত?",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            "বেছে নিন আপনি কীভাবে খেলতে চান",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("হোস্ট সেটিংস (ঐচ্ছিক)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = competitionName,
                    onValueChange = onNameChange,
                    label = { Text("প্রতিযোগিতার নাম") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = onPasswordChange,
                    label = { Text("পাসওয়ার্ড (ফাঁকা রাখুন)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        
        Surface(
            onClick = onHost,
            modifier = Modifier.fillMaxWidth().height(140.dp),
            shape = RoundedCornerShape(24.dp),
            tonalElevation = 8.dp,
            shadowElevation = 4.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        androidx.compose.ui.graphics.Brush.linearGradient(
                            colors = listOf(amoledAccent(Color(0xFF6366F1)), amoledAccent(Color(0xFF4F46E5)))
                        )
                    )
                    .padding(24.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(amoledSurface(Color.White).copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Cast, null, Modifier.size(32.dp), Color.White)
                    }
                    Spacer(Modifier.width(20.dp))
                    Column {
                        Text("ব্যাটেল হোস্ট করুন", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                        Text("অন্যদের জন্য রুম তৈরি করুন", color = Color.White.copy(alpha = 0.8f))
                    }
                }
            }
        }

        Surface(
            onClick = onJoin,
            modifier = Modifier.fillMaxWidth().height(140.dp),
            shape = RoundedCornerShape(24.dp),
            tonalElevation = 8.dp,
            shadowElevation = 4.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        androidx.compose.ui.graphics.Brush.linearGradient(
                            colors = listOf(amoledAccent(Color(0xFF10B981)), amoledAccent(Color(0xFF059669)))
                        )
                    )
                    .padding(24.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(amoledSurface(Color.White).copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Search, null, Modifier.size(32.dp), Color.White)
                    }
                    Spacer(Modifier.width(20.dp))
                    Column {
                        Text("ব্যাটেলে যোগ দিন", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                        Text("নিকটস্থ হোস্ট খুঁজুন", color = Color.White.copy(alpha = 0.8f))
                    }
                }
            }
        }
    }
}

@Composable
fun DiscoveryView(
    services: List<NsdServiceInfo>, 
    onSelect: (NsdServiceInfo) -> Unit, 
    onScanQr: () -> Unit,
    onCancel: () -> Unit
) {
    var showConfirm by remember { mutableStateOf(false) }
    
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("হোস্ট খোঁজা হচ্ছে...", style = MaterialTheme.typography.titleMedium)
            IconButton(onClick = onScanQr) {
                Icon(Icons.Default.QrCodeScanner, contentDescription = "কিউআর স্ক্যান")
            }
        }
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(Modifier.fillMaxWidth())
        Spacer(Modifier.height(16.dp))
        
        Box(Modifier.weight(1f)) {
            if (services.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("কোনো হোস্ট পাওয়া যায়নি! নিশ্চিত করুন দুই ডিভাইস একই নেটওয়ার্কে আছে।", textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(services) { service ->
                        Card(
                            onClick = { onSelect(service) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        ) {
                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                headlineContent = { Text(service.serviceName, fontWeight = FontWeight.Bold) },
                                supportingContent = { Text("উপলব্ধ ব্যাটেল", color = MaterialTheme.colorScheme.primary) },
                                leadingContent = { 
                                    Box(Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)).background(amoledAccent(Color(0xFF6366F1)).copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.Cast, null, tint = amoledText(Color(0xFF6366F1)))
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
        
        Spacer(Modifier.height(16.dp))
        OutlinedButton(
            onClick = { showConfirm = true },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text("খোঁজা বন্ধ করুন")
        }
    }
    
    if (showConfirm) {
        MultiplayerConfirmationDialog(
            title = "খোঁজা বন্ধ করবেন?",
            text = "আপনি কি নিশ্চিত ব্যাটেল খোঁজা বন্ধ করতে চান?",
            onConfirm = { 
                showConfirm = false
                onCancel() 
            },
            onDismiss = { showConfirm = false }
        )
    }
}

@Composable
fun HostingView(hostQrCode: android.graphics.Bitmap?, discoveredServices: List<NsdServiceInfo>, onCancel: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            CircularProgressIndicator(modifier = Modifier.size(80.dp), strokeWidth = 8.dp, color = amoledAccent(Color(0xFF6366F1)))
            Icon(Icons.Default.Cast, contentDescription = null, modifier = Modifier.size(32.dp), tint = amoledText(Color(0xFF6366F1)))}
        
        Text("ব্যাটেল হোস্ট করা হচ্ছে...", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("একজন খেলোয়াড়ের জন্য অপেক্ষা করা হচ্ছে...", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        
        if (hostQrCode != null) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("তাৎক্ষণিক যোগ দিতে কিউআর স্ক্যান করুন", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Black, color = amoledText(Color(0xFF6366F1)))
Card(
                    shape = RoundedCornerShape(24.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White))
                ) {
                    androidx.compose.foundation.Image(
                        bitmap = hostQrCode.asImageBitmap(),
                        contentDescription = "হোস্ট কিউআর কোড",
                        modifier = Modifier.size(200.dp).padding(16.dp)
                    )
                }
                Text("Both devices must be on the same local network.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        
        var showConfirm by remember { mutableStateOf(false) }
        
        OutlinedButton(
            onClick = { showConfirm = true },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text("হোস্টিং বাতিল করুন", fontWeight = FontWeight.Bold)
        }
        
        if (showConfirm) {
            MultiplayerConfirmationDialog(
                title = "হোস্টিং বাতিল করবেন?",
                text = "এটি রুম বন্ধ করবে এবং সংযোগকারীদের সংযোগ বিচ্ছিন্ন করবে। এগিয়ে যান?",
                onConfirm = { 
                    showConfirm = false
                    onCancel() 
                },
                onDismiss = { showConfirm = false }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HostGameConfigView(
    onStartWithQuestions: (String?, List<isr.offlineproject.bcsguru.model.Question>, Int, Boolean) -> Unit,
    questionViewModel: QuestionViewModel
) {
    val qUiState by questionViewModel.uiState.collectAsState()
    val subjects = listOf("All", "বাংলা ভাষা ও সাহিত্য", "English Language & Literature", "বাংলাদেশ বিষয়াবলী", "আন্তর্জাতিক বিষয়াবলী", "সাধারণ বিজ্ঞান", "কম্পিউটার ও তথ্যপ্রযুক্তি", "গাণিতিক যুক্তি", "মানসিক দক্ষতা", "ভূগোল (বাংলাদেশ ও বিশ্ব), পরিবেশ ও দুর্যোগ ব্যবস্থাপনা", "নৈতিকতা, মূল্যবোধ ও সুশাসন")

    var selectedSubject by remember { mutableStateOf("All") }
    var subjectExpanded by remember { mutableStateOf(false) }
    var selectedTopic by remember(selectedSubject) { mutableStateOf("All Topics") }
    var topicExpanded by remember { mutableStateOf(false) }
    var questionCount by remember { mutableStateOf(20f) }
    var timeLimitMinutes by remember { mutableStateOf(2f) }
    var negativeMarking by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()

    Column(
        Modifier
            .fillMaxSize()
            .padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("প্রতিপক্ষ সংযুক্ত!", color = amoledAccent(Color(0xFF10B981)), fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Spacer(Modifier.height(24.dp))
        Text("ব্যাটেল কনফিগার করুন", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(24.dp))

        // Subject Selection
        Column(Modifier.fillMaxWidth()) {
            Text("বিষয় নির্বাচন করুন", fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = selectedSubject,
                    onValueChange = {},
                    readOnly = true,
                    trailingIcon = {
                        IconButton(onClick = { subjectExpanded = !subjectExpanded }) {
                            Icon(if (subjectExpanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown, contentDescription = null)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                DropdownMenu(
                    expanded = subjectExpanded,
                    onDismissRequest = { subjectExpanded = false }
                ) {
                    subjects.forEach { subject ->
                        DropdownMenuItem(
                            text = { Text(subject) },
                            onClick = {
                                selectedSubject = subject
                                subjectExpanded = false
                            }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // Topic Selection (Conditional)
        val selectedSubjectNode = qUiState.syllabusTree.find { it.title == selectedSubject }
        val subjectChildren = selectedSubjectNode?.children
        if (selectedSubjectNode != null && subjectChildren != null) {
            val topics = listOf("All Topics") + subjectChildren.flatMap { subNode ->
                if (subNode.isTopic) listOf(subNode.title)
                else subNode.children?.map { it.title } ?: emptyList()
            }

            Column(Modifier.fillMaxWidth()) {
                Text("টপিক নির্বাচন করুন", fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Box(Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = selectedTopic,
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = {
                            IconButton(onClick = { topicExpanded = !topicExpanded }) {
                                Icon(if (topicExpanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown, contentDescription = null)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    DropdownMenu(
                        expanded = topicExpanded,
                        onDismissRequest = { topicExpanded = false }
                    ) {
                        topics.forEach { topic ->
                            DropdownMenuItem(
                                text = { Text(topic) },
                                onClick = {
                                    selectedTopic = topic
                                    topicExpanded = false
                                }
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }

        // Question Count Slider
        SliderWithLabel(
            label = "প্রশ্নের সংখ্যা",
            value = questionCount,
            onValueChange = { questionCount = it },
            valueRange = 10f..50f,
            steps = 3,
            suffix = "টি"
        )

        Spacer(Modifier.height(16.dp))

        // Timer Slider
        SliderWithLabel(
            label = "সময়সীমা (মিনিট)",
            value = timeLimitMinutes,
            onValueChange = { timeLimitMinutes = it },
            valueRange = 1f..10f,
            steps = 8,
            suffix = "মিনিট"
        )

        Spacer(Modifier.height(16.dp))

        // Negative Marking Toggle
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("নেগেটিভ মার্কিং", fontWeight = FontWeight.Bold)
                    Text("ভুল উত্তরের জন্য ০.২৫ কাটা হবে", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = negativeMarking,
                    onCheckedChange = { negativeMarking = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = amoledAccent(Color(0xFF10B981)))
                )
            }
        }

        Spacer(Modifier.weight(1f))

        Button(
            onClick = {
                isLoading = true
                val finalSubject = if (selectedSubject == "All") null else selectedSubject
                val finalTopic = if (selectedTopic == "All Topics") null else selectedTopic
                scope.launch {
                    val questions = questionViewModel.loadQuestionsForMultiplayer(
                        subject = finalSubject,
                        topic = finalTopic,
                        count = questionCount.toInt()
                    )
                    onStartWithQuestions(
                        finalSubject ?: "Mixed", 
                        questions, 
                        (timeLimitMinutes * 60).toInt(),
                        negativeMarking
                    )
                    isLoading = false
                }
            },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = amoledAccent(Color(0xFF10B981))),
            enabled = !isLoading
        ) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White, strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
            }
            Text("ব্যাটেল শুরু করুন 🚀", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun WaitingForHostView(competitionName: String, onCancel: () -> Unit) {
    var showConfirm by remember { mutableStateOf(false) }
    
    Column(
        Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                modifier = Modifier.size(100.dp),
                strokeWidth = 10.dp,
                color = amoledAccent(Color(0xFF10B981))
            )
            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(40.dp), tint = amoledAccent(Color(0xFF10B981)))
        }
        Spacer(Modifier.height(40.dp))
        Text(competitionName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
        Text("হোস্টের সাথে সংযুক্ত", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(
            "হোস্ট ব্যাটেল সেটিংস কনফিগার করছে।\nঅনুগ্রহ করে অপেক্ষা করুন...",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        
        Spacer(Modifier.height(48.dp))
        LinearProgressIndicator(
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
            color = amoledAccent(Color(0xFF10B981))
        )
        
        Spacer(Modifier.height(48.dp))
        TextButton(onClick = { showConfirm = true }) {
            Text("রুম ছেড়ে দিন", color = MaterialTheme.colorScheme.error)
        }
    }
    
    if (showConfirm) {
        MultiplayerConfirmationDialog(
            title = "রুম ছেড়ে যাবেন?",
            text = "আপনি কি নিশ্চিত এই ব্যাটেল রুম ছেড়ে যেতে চান?",
            onConfirm = { 
                showConfirm = false
                onCancel() 
            },
            onDismiss = { showConfirm = false }
        )
    }
}

@Composable
fun SliderWithLabel(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    suffix: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(label, fontWeight = FontWeight.Bold)
                Text("${value.toInt()} $suffix", fontWeight = FontWeight.ExtraBold, color = amoledAccent(Color(0xFF6366F1)))
            }
            Slider(
                value = value,
                onValueChange = onValueChange,
                valueRange = valueRange,
                steps = steps,
                colors = SliderDefaults.colors(
                    thumbColor = amoledAccent(Color(0xFF6366F1)),
                    activeTrackColor = amoledAccent(Color(0xFF6366F1)),
                    inactiveTrackColor = amoledAccent(Color(0xFF6366F1)).copy(alpha = 0.2f)
                )
            )
        }
    }
}

@Composable
fun PasswordDialog(
    error: String?,
    onSubmit: (String) -> Unit,
    onCancel: () -> Unit
) {
    var password by remember { mutableStateOf("") }
    
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text("পাসওয়ার্ড প্রয়োজন", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text("এই রুমটি সুরক্ষিত। যোগ দিতে পাসওয়ার্ড দিন।")
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("পাসওয়ার্ড") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
                if (error != null) {
                    Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(password) },
                enabled = password.isNotBlank()
            ) {
                Text("যোগ দিন")
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel) {
                Text("বাতিল")
            }
        }
    )
}

@Composable
fun MultiplayerConfirmationDialog(
    title: String,
    text: String,
    confirmText: String = "হ্যাঁ, বাতিল",
    dismissText: String = "ফিরে যান",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { Text(text) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text(confirmText)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(dismissText)
            }
        },
        shape = RoundedCornerShape(16.dp)
    )
}

@Composable
fun QrScannerOverlay(onQrScanned: (String) -> Unit, onClose: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    @Suppress("DEPRECATION")
    val lifecycleOwner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    val hasCameraPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        if (!isGranted) onClose()
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            launcher.launch(Manifest.permission.CAMERA)
        }
    }

    if (hasCameraPermission) {
        Box(Modifier.fillMaxSize()) {
            AndroidView(
                factory = { ctx ->
                    val previewView = PreviewView(ctx)
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                    
                    cameraProviderFuture.addListener({
                        val cameraProvider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build()
                        val selector = CameraSelector.DEFAULT_BACK_CAMERA
                        
                        val imageAnalysis = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()
                        
                        val qrReader = QRCodeReader()
                        var scannedOnce = false
                        val analysisExecutor = java.util.concurrent.Executors.newSingleThreadExecutor()
                        val mainExecutor = ContextCompat.getMainExecutor(ctx)

                        imageAnalysis.setAnalyzer(analysisExecutor) { imageProxy ->
                            try {
                                if (!scannedOnce && imageProxy.planes.isNotEmpty()) {
                                    val yPlane = imageProxy.planes[0]
                                    val buffer = yPlane.buffer
                                    val yBytes = ByteArray(buffer.remaining())
                                    buffer.get(yBytes)
                                    val source = PlanarYUVLuminanceSource(
                                        yBytes,
                                        yPlane.rowStride,
                                        imageProxy.height,
                                        0,
                                        0,
                                        imageProxy.width,
                                        imageProxy.height,
                                        false
                                    )
                                    val bitmap = BinaryBitmap(HybridBinarizer(source))
                                    val result = qrReader.decode(bitmap)
                                    val text = result?.text
                                    if (!text.isNullOrBlank()) {
                                        scannedOnce = true
                                        mainExecutor.execute { onQrScanned(text) }
                                    }
                                }
                            } catch (_: Exception) {
                                // NotFoundException / ChecksumException / FormatException on frames without a readable QR
                            } finally {
                                qrReader.reset()
                                imageProxy.close()
                            }
                        }
                        
                        try {
                            cameraProvider.unbindAll()
                            cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, imageAnalysis)
                            preview.setSurfaceProvider(previewView.surfaceProvider)
                        } catch (e: Exception) {
                            Log.e("QrScanner", "Use case binding failed", e)
                        }
                    }, ContextCompat.getMainExecutor(ctx))
                    previewView
                },
                modifier = Modifier.fillMaxSize()
            )
            
            // Scanner Overlay UI
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Box(
                    Modifier.size(250.dp)
                        .border(4.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
                )
            }
            
            IconButton(
                onClick = onClose,
                modifier = Modifier.padding(24.dp).align(Alignment.TopEnd)
            ) {
                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(32.dp))
            }
        }
    }
}
