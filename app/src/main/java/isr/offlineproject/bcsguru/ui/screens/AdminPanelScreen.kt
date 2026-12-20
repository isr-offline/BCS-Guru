package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelScreen(viewModel: QuestionViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val isSuperUser = uiState.isSuperUser
    val context = androidx.compose.ui.platform.LocalContext.current
    val superUserManager = remember { isr.offlineproject.bcsguru.model.SuperUserManager(context) }

    // State for flow
    var currentPage by remember { mutableStateOf(if (superUserManager.isSuperUserSet()) "dashboard" else "welcome") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var oldPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    var accepted by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var resetCode by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("অ্যাডমিন প্যানেল", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = {
                        if (currentPage == "setup" || currentPage == "change_password" || currentPage == "restore_deleted") {
                            currentPage = if (isSuperUser) "dashboard" else "welcome"
                            errorMessage = null
                            successMessage = null
                        } else {
                            viewModel.navigateTo(MainScreen.HOME)
                        }
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF1E293B),
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        },
        containerColor = amoledSurface(Color(0xFFF8FAFC))
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
        ) {
            when (currentPage) {
                "welcome" -> WelcomeSuperUserPage(
                    onStartSetup = { currentPage = "acknowledge" }
                )
                "acknowledge" -> AcknowledgePage(
                    accepted = accepted,
                    onAcceptChange = { accepted = it },
                    onContinue = {
                        if (accepted) {
                            currentPage = "setup"
                            accepted = false
                        } else {
                            errorMessage = "দয়া করে দায়িত্ব ও ক্ষমতা সম্পর্কে স্বীকার করে নিন"
                        }
                    },
                    onBack = { currentPage = "welcome"; errorMessage = null }
                )
                "setup" -> PasswordSetupPage(
                    password = password,
                    confirmPassword = confirmPassword,
                    showPassword = showPassword,
                    errorMessage = errorMessage,
                    successMessage = successMessage,
                    onPasswordChange = { password = it; errorMessage = null },
                    onConfirmPasswordChange = { confirmPassword = it; errorMessage = null },
                    onToggleVisibility = { showPassword = !showPassword },
                    onSubmit = {
                        if (password.length < 4) {
                            errorMessage = "পাসওয়ার্ড কমপক্ষে ৪ অক্ষরের হতে হবে"
                        } else if (password != confirmPassword) {
                            errorMessage = "পাসওয়ার্ড দুটি একই নয়"
                        } else if (superUserManager.setPassword(password)) {
                            viewModel.updateSuperUserStatus(true)
                            successMessage = "সুপার ইউজার সেটআপ সম্পন্ন! এখন আপনি অ্যাডমিন প্যানেল ব্যবহার করতে পারেন।"
                            password = ""
                            confirmPassword = ""
                            currentPage = "dashboard"
                        } else {
                            errorMessage = "পাসওয়ার্ড সেট করতে ব্যর্থ হয়েছে"
                        }
                    },
                    onBack = { currentPage = "acknowledge"; errorMessage = null }
                )
                "dashboard" -> AdminDashboard(
                    superUserManager = superUserManager,
                    onChangePassword = {
                        currentPage = "change_password"
                        errorMessage = null
                        successMessage = null
                    },
                    onManageDatabase = { viewModel.navigateTo(MainScreen.DATABASE_MGMT) },
                    onManageQuestions = { viewModel.navigateTo(MainScreen.UPLOAD) },
                    onReset = { showResetDialog = true },
                    onRestoreDeleted = {
                        currentPage = "restore_deleted"
                        errorMessage = null
                        successMessage = null
                    },
                    onCopyPairingCode = { code ->
                        val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                        clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Pairing Code", code))
                        successMessage = "পেয়ারিং কোড কপি করা হয়েছে! ডেস্কটপ অ্যাপে পেস্ট করুন।"
                    }
                )
                "change_password" -> ChangePasswordPage(
                    oldPassword = oldPassword,
                    newPassword = password,
                    confirmPassword = confirmPassword,
                    errorMessage = errorMessage,
                    successMessage = successMessage,
                    onOldPasswordChange = { oldPassword = it; errorMessage = null },
                    onNewPasswordChange = { password = it; errorMessage = null },
                    onConfirmPasswordChange = { confirmPassword = it; errorMessage = null },
                    onSubmit = {
                        if (oldPassword.isEmpty() || password.isEmpty()) {
                            errorMessage = "সব ফিল্ড পূরণ করুন"
                        } else if (password.length < 4) {
                            errorMessage = "নতুন পাসওয়ার্ড কমপক্ষে ৪ অক্ষরের হতে হবে"
                        } else if (password != confirmPassword) {
                            errorMessage = "নতুন পাসওয়ার্ড দুটি একই নয়"
                        } else if (superUserManager.changePassword(oldPassword, password)) {
                            successMessage = "পাসওয়ার্ড সফলভাবে পরিবর্তন করা হয়েছে!"
                            oldPassword = ""
                            password = ""
                            confirmPassword = ""
                        } else {
                            errorMessage = "পুরনো পাসওয়ার্ড ভুল"
                        }
                    },
                    onBack = { currentPage = "dashboard"; errorMessage = null; successMessage = null }
                )
                "restore_deleted" -> RestoreDeletedSetsPage(
                    superUserManager = superUserManager,
                    onBack = { currentPage = "dashboard"; errorMessage = null; successMessage = null },
                    onClearedAll = {
                        successMessage = "সকল মুছে ফেলা সেট পুনরুদ্ধার করা হয়েছে!"
                        currentPage = "dashboard"
                    }
                )
            }

            // Error/Success Messages
            val currentError = errorMessage
            if (currentError != null && currentPage != "dashboard" && currentPage != "restore_deleted") {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = amoledSurface(Color(0xFFFEE2E2))),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        currentError,
                        modifier = Modifier.padding(16.dp),
                        color = amoledText(Color(0xFFDC2626)),
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp
                    )
                }
            }
            val currentSuccess = successMessage
            if (currentSuccess != null && currentPage == "dashboard") {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = amoledSurface(Color(0xFFDCFCE7))),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        currentSuccess,
                        modifier = Modifier.padding(16.dp),
                        color = amoledText(Color(0xFF16A34A)), fontWeight =  FontWeight.Medium,
                        fontSize = 14.sp
                    )
                }
            }

            Spacer(Modifier.height(32.dp))
        }
    }

    // Reset Dialog with time-based code
    if (showResetDialog) {
        var remainingSeconds by remember { mutableStateOf(superUserManager.getResetCodeRemainingSeconds()) }
        // Update remaining time every second
        LaunchedEffect(showResetDialog) {
            while (showResetDialog) {
                remainingSeconds = superUserManager.getResetCodeRemainingSeconds()
                kotlinx.coroutines.delay(1000)
            }
        }

        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("সুপার ইউজার রিসেট", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        "রিসেট করতে 'BCS Guru Reset Code Generator' ডেস্কটপ অ্যাপ থেকে প্রাপ্ত ৬ অক্ষরের কোড লিখুন।",
                        fontSize = 14.sp, color = Color(0xFF475569),
                        lineHeight = 20.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Timer, null, tint = amoledText(Color(0xFF6366F1)), modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "কোডটি আরও ${remainingSeconds / 60}:${String.format("%02d", remainingSeconds % 60)} মিনিটের জন্য বৈধ",
                            fontSize = 12.sp, color = Color(0xFF64748B)
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    OutlinedTextField(
                        value = resetCode,
                        onValueChange = { resetCode = it },
                        label = { Text("রিসেট কোড (৬ অক্ষর)") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (superUserManager.resetPassword(resetCode)) {
                            viewModel.updateSuperUserStatus(false)
                            showResetDialog = false
                            currentPage = "welcome"
                            successMessage = null
                        } else {
                            errorMessage = "ভুল রিসেট কোড। 'BCS Guru Reset Code Generator' অ্যাপ থেকে বর্তমান কোডটি ব্যবহার করুন।"
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.Red)
                ) {
                    Text("রিসেট করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false; resetCode = "" }) {
                    Text("বাতিল")
                }
            }
        )
    }
}

@Composable
private fun WelcomeSuperUserPage(onStartSetup: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(40.dp))

        // Shield Icon
        Surface(
            modifier = Modifier.size(100.dp),
            shape = CircleShape,
            color = amoledText(Color(0xFF1E293B))
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Default.Security,
                    null,
                    tint = amoledAccent(Color(0xFFFBBF24)),
                    modifier = Modifier.size(56.dp)
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        Text(
            "অ্যাডমিন প্যানেল",
            fontSize = 28.sp,
            fontWeight = FontWeight.Black,
            color = amoledText(Color(0xFF1E293B))
        )

        Spacer(Modifier.height(8.dp))

        Text(
            "সুপার ইউজার হতে নিচের বাটনে ক্লিক করুন। সুপার ইউজাররা অ্যাডমিন প্যানেল অ্যাক্সেস করতে পারেন।",
            fontSize = 14.sp,
            color = Color(0xFF64748B),
            modifier = Modifier.padding(horizontal = 16.dp),
            lineHeight = 22.sp
        )

        Spacer(Modifier.height(32.dp))

        Button(
            onClick = onStartSetup,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B))
        ) {
            Icon(Icons.Default.Security, null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Text("সুপার ইউজার হোন", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }

        Spacer(Modifier.height(16.dp))

        // Info card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = amoledSurface(Color(0xFFF1F5F9))),
            shape = RoundedCornerShape(16.dp)
        ) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
                Icon(Icons.Default.Info, null, tint = amoledAccent(Color(0xFF6366F1)), modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(12.dp))
                Text(
                    "এই ফিচারটি অফলাইনে কাজ করে। আপনার পাসওয়ার্ড শুধুমাত্র আপনার ডিভাইসে সংরক্ষিত থাকে।",
                    fontSize = 13.sp,
                    color = Color(0xFF475569),
                    lineHeight = 20.sp
                )
            }
        }
    }
}

@Composable
private fun AcknowledgePage(
    accepted: Boolean,
    onAcceptChange: (Boolean) -> Unit,
    onContinue: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(24.dp)
    ) {
        Spacer(Modifier.height(16.dp))

        Text(
            "সুপার ইউজারের দায়িত্ব ও ক্ষমতা",
            fontSize = 22.sp,
            fontWeight = FontWeight.Black,
            color = amoledText(Color(0xFF1E293B))
        )

        Spacer(Modifier.height(20.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
            elevation = CardDefaults.cardElevation(2.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                ResponsibilityItem(
                    icon = Icons.Default.Visibility,
                    title = "সম্পূর্ণ ডাটা দেখা",
                    desc = "আপনি সব প্রশ্ন, উত্তর, এবং ব্যবহারকারীর তথ্য দেখতে পারবেন।"
                )
                ResponsibilityItem(
                    icon = Icons.Default.CloudUpload,
                    title = "প্রশ্ন আপলোড ও ম্যানেজ",
                    desc = "নতুন প্রশ্ন ব্যাংক আপলোড এবং বিদ্যমান প্রশ্ন সম্পাদনা করতে পারবেন।"
                )
                ResponsibilityItem(
                    icon = Icons.Default.Storage,
                    title = "ডেটাবেজ ম্যানেজমেন্ট",
                    desc = "ডেটাবেজ রিসেট, ব্যাকআপ এবং রিস্টোর করতে পারবেন।"
                )
                ResponsibilityItem(
                    icon = Icons.Default.DeleteForever,
                    title = "ডেটা মুছে ফেলা",
                    desc = "সম্পূর্ণ ডেটা মুছে ফেলার ক্ষমতা থাকবে। সতর্কতার সাথে ব্যবহার করুন।"
                )
                ResponsibilityItem(
                    icon = Icons.Default.Security,
                    title = "গোপনীয়তা রক্ষা",
                    desc = "সুপার ইউজার হিসেবে আপনি অ্যাপের গোপনীয়তা এবং ডেটা সুরক্ষার জন্য দায়ী।"
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = accepted,
                onCheckedChange = onAcceptChange,
                colors = CheckboxDefaults.colors(checkedColor = amoledAccent(Color(0xFF059669)))
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "আমি উপরোক্ত দায়িত্ব ও ক্ষমতা সম্পর্কে বুঝতে পেরেছি এবং সুপার ইউজার হওয়ার জন্য সম্মত আছি।",
                fontSize = 14.sp,
                color = Color(0xFF475569),
                lineHeight = 20.sp,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(24.dp))

        Button(
            onClick = onContinue,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            enabled = accepted,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = amoledAccent(Color(0xFF059669)))
        ) {
            Text("এগিয়ে যান", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }

        Spacer(Modifier.height(8.dp))

        OutlinedButton(
            onClick = onBack,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("পেছনে যান")
        }
    }
}

@Composable
private fun ResponsibilityItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    desc: String
) {
    Row(
        modifier = Modifier.padding(vertical = 8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Surface(
            modifier = Modifier.size(36.dp),
            shape = RoundedCornerShape(10.dp),
            color = amoledSurface(Color(0xFFF1F5F9))
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = amoledAccent(Color(0xFF6366F1)), modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = amoledText(Color(0xFF1E293B)))
            Text(desc, fontSize = 12.sp, color = Color(0xFF64748B), lineHeight = 18.sp)
        }
    }
}

@Composable
private fun PasswordSetupPage(
    password: String,
    confirmPassword: String,
    showPassword: Boolean,
    errorMessage: String?,
    successMessage: String?,
    onPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    onToggleVisibility: () -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(24.dp)
    ) {
        Spacer(Modifier.height(16.dp))

        Text(
            "পাসওয়ার্ড তৈরি করুন",
            fontSize = 22.sp,
            fontWeight = FontWeight.Black,
            color = amoledText(Color(0xFF1E293B))
        )

        Spacer(Modifier.height(8.dp))

        Text(
            "সুপার ইউজার অ্যাক্সেসের জন্য একটি পাসওয়ার্ড তৈরি করুন। এই পাসওয়ার্ড আপনার ডিভাইসে সংরক্ষিত থাকবে।",
            fontSize = 14.sp,
            color = Color(0xFF64748B),
            lineHeight = 20.sp
        )

        Spacer(Modifier.height(32.dp))

        OutlinedTextField(
            value = password,
            onValueChange = onPasswordChange,
            label = { Text("পাসওয়ার্ড") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = onToggleVisibility) {
                    Icon(
                        if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        null
                    )
                }
            },
            singleLine = true
        )

        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
            value = confirmPassword,
            onValueChange = onConfirmPasswordChange,
            label = { Text("পাসওয়ার্ড নিশ্চিত করুন") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            singleLine = true
        )

        Spacer(Modifier.height(24.dp))

        Button(
            onClick = onSubmit,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = amoledAccent(Color(0xFF059669)))
        ) {
            Icon(Icons.Default.Lock, null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Text("সুপার ইউজার তৈরি করুন", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }

        Spacer(Modifier.height(8.dp))

        OutlinedButton(
            onClick = onBack,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("পেছনে যান")
        }
    }
}

@Composable
private fun AdminDashboard(
    superUserManager: isr.offlineproject.bcsguru.model.SuperUserManager,
    onChangePassword: () -> Unit,
    onManageDatabase: () -> Unit,
    onManageQuestions: () -> Unit,
    onReset: () -> Unit,
    onRestoreDeleted: () -> Unit,
    onCopyPairingCode: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(24.dp)
    ) {
        // Super User Status Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            elevation = CardDefaults.cardElevation(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(listOf(Color(0xFF1E293B), Color(0xFF334155)))
                    )
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            modifier = Modifier.size(48.dp),
                            shape = CircleShape,
                            color = amoledAccent(Color(0xFFFBBF24)).copy(alpha = 0.2f)
                        ) {
                            Box(contentAlignment = Alignment.Center) {                Icon(
                    Icons.Default.VerifiedUser,
                    null,
                    tint = amoledAccent(Color(0xFFFBBF24)),
                    modifier = Modifier.size(28.dp)
                )
                            }
                        }
                        Spacer(Modifier.width(16.dp))
                        Column {
                            Text(
                                "সুপার ইউজার",
                                fontWeight = FontWeight.Black,
                                fontSize = 20.sp,
                                color = Color.White
                            )
                            Text(
                                "অ্যাডমিন প্যানেল সক্রিয়",
                                fontSize = 13.sp,
                                color = Color(0xFF94A3B8)
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "সেটআপ: ${java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault()).format(java.util.Date(superUserManager.getSetupTimestamp()))}",
                        fontSize = 12.sp,
                        color = Color(0xFF64748B)
                    )
                }
            }
        }

        // Device Pairing Code Card
        Spacer(Modifier.height(24.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = amoledSurface(Color(0xFFF0FDF4))),
            border = androidx.compose.foundation.BorderStroke(1.dp, amoledSurface(Color(0xFFBBF7D0)))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.NetworkCheck, null, tint = amoledAccent(Color(0xFF059669)), modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "ডিভাইস পেয়ারিং",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = amoledAccent(Color(0xFF065F46))
                    )
                }
                Spacer(Modifier.height(8.dp))

                var pairingCode by remember { mutableStateOf<String?>(null) }
                var pairingGenerated by remember { mutableStateOf(false) }

                if (!pairingGenerated) {
                    Text(
                        "পেয়ারিং কোড জেনারেট করে ডেস্কটপ অ্যাপে দিন। পেয়ার করলে রিসেট কোড শুধুমাত্র এই ডিভাইসের জন্য বৈধ হবে।",
                        fontSize = 12.sp,
                        color = amoledAccent(Color(0xFF047857)),
                        lineHeight = 18.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            pairingCode = superUserManager.getDevicePairingCode()
                            pairingGenerated = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = amoledAccent(Color(0xFF059669))),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.VpnKey, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("পেয়ারিং কোড জেনারেট করুন")
                    }
                } else {
                    Text(
                        "কোডটি কপি করে ডেস্কটপ রিসেট কোড জেনারেটর অ্যাপে পেস্ট করুন।",
                        fontSize = 12.sp,
                        color = amoledAccent(Color(0xFF047857)),
                        lineHeight = 18.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            pairingCode ?: "",
                            modifier = Modifier.weight(1f).background(amoledSurface(Color.White), RoundedCornerShape(8.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            fontSize = 14.sp,
                            color = amoledText(Color(0xFF1E293B))
                        )
                        Spacer(Modifier.width(8.dp))
                        IconButton(
                            onClick = { onCopyPairingCode(pairingCode ?: "") }
                        ) {
                            Icon(Icons.Default.ContentCopy, "কপি", tint = amoledAccent(Color(0xFF059669)))
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    var isDiscovering by remember { mutableStateOf(false) }
                    var discoveryStatus by remember { mutableStateOf<String?>(null) }

                    if (!isDiscovering) {
                        val appCtx = androidx.compose.ui.platform.LocalContext.current
                        OutlinedButton(
                            onClick = {
                                isDiscovering = true
                                discoveryStatus = "পেয়ারিং কোড ব্রডকাস্ট হচ্ছে..."
                                val code = pairingCode ?: ""
                                kotlin.concurrent.thread {
                                    try {
                                        val broadcaster = isr.offlineproject.bcsguru.model.DeviceBroadcaster(appCtx)
                                        broadcaster.broadcastPairingCode(code)
                                        android.os.Handler(android.os.Looper.getMainLooper()).post {
                                            discoveryStatus = "✓ পেয়ারিং কোড পাঠানো হয়েছে! ডেস্কটপ অ্যাপ চেক করুন।"
                                            isDiscovering = false
                                        }
                                    } catch (e: Exception) {
                                        android.os.Handler(android.os.Looper.getMainLooper()).post {
                                            discoveryStatus = "✗ ত্রুটি: ${e.localizedMessage ?: "অজানা ত্রুটি"}"
                                            isDiscovering = false
                                        }
                                    }
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = amoledAccent(Color(0xFF059669))),
                            border = androidx.compose.foundation.BorderStroke(1.dp, amoledAccent(Color(0xFF059669)))
                        ) {
                            Icon(Icons.Default.NetworkCheck, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("অটো ডিটেক্ট (একই Wi-Fi)")
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = amoledAccent(Color(0xFF059669))
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                discoveryStatus ?: "অপেক্ষা করুন...",
                                fontSize = 13.sp,
                                color = amoledAccent(Color(0xFF047857))
                            )
                        }
                    }

                    val currentStatus = discoveryStatus
                    if (currentStatus != null && !isDiscovering) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            currentStatus,
                            fontSize = 12.sp,
                            color = if (currentStatus.startsWith("✓")) amoledAccent(Color(0xFF059669)) else amoledAccent(Color(0xFFDC2626))
                        )
                        if (currentStatus.startsWith("✗")) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "নিশ্চিত করুন ডেস্কটপ অ্যাপ চালু আছে এবং একই Wi-Fi নেটওয়ার্কে সংযুক্ত।",
                                fontSize = 11.sp,
                                color = Color(0xFF64748B)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        Text(
            "অ্যাডমিন কন্ট্রোল",
            fontSize = 18.sp,
            fontWeight = FontWeight.Black,
            color = amoledText(Color(0xFF1E293B))
        )

        Spacer(Modifier.height(16.dp))

        // Admin Controls
        AdminControlCard(
            icon = Icons.Default.Storage,
            title = "ডেটাবেজ ম্যানেজমেন্ট",
            desc = "ডেটাবেজ রিসেট, ব্যাকআপ এবং ম্যানেজ করুন",
            color = amoledAccent(Color(0xFF6366F1)),
            onClick = onManageDatabase
        )

        Spacer(Modifier.height(12.dp))

        AdminControlCard(
            icon = Icons.Default.CloudUpload,
            title = "প্রশ্ন আপলোড",
            desc = "CSV ফাইল থেকে প্রশ্ন ব্যাংক আপলোড করুন",
            color = amoledAccent(Color(0xFF10B981)),
            onClick = onManageQuestions
        )

        Spacer(Modifier.height(12.dp))

        AdminControlCard(
            icon = Icons.Default.VpnKey,
            title = "পাসওয়ার্ড পরিবর্তন",
            desc = "সুপার ইউজারের পাসওয়ার্ড পরিবর্তন করুন",
            color = amoledAccent(Color(0xFFF59E0B)),
            onClick = onChangePassword
        )

        Spacer(Modifier.height(12.dp))

        AdminControlCard(
            icon = Icons.Default.Restore,
            title = "মুছে ফেলা সেট পুনরুদ্ধার",
            desc = "পূর্বে মুছে ফেলা প্রশ্ন সেট পুনরায় চালু করুন",
            color = amoledAccent(Color(0xFF8B5CF6)),
            onClick = onRestoreDeleted
        )

        Spacer(Modifier.height(32.dp))

        Text(
            "বিপদের সতর্কতা",
            fontSize = 18.sp,
            fontWeight = FontWeight.Black,
            color = amoledAccent(Color(0xFFDC2626))
        )

        Spacer(Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = amoledSurface(Color(0xFFFEF2F2))),
            shape = RoundedCornerShape(16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, amoledSurface(Color(0xFFFECACA)))
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Warning, null, tint = amoledAccent(Color(0xFFDC2626)), modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(12.dp))
                    Text(
                        "সুপার ইউজার রিসেট",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = amoledAccent(Color(0xFFDC2626))
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "সব সুপার ইউজার সেটিংস রিসেট করতে নিচের বাটন ব্যবহার করুন। এটি আপনার পাসওয়ার্ড মুছে ফেলবে এবং আপনাকে আবার সুপার ইউজার সেটআপ করতে হবে।",
                    fontSize = 13.sp,
                    color = amoledAccent(Color(0xFF7F1D1D)),
                    lineHeight = 20.sp
                )
                Spacer(Modifier.height(16.dp))
                OutlinedButton(
                    onClick = onReset,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = amoledAccent(Color(0xFFDC2626))),
                    border = androidx.compose.foundation.BorderStroke(1.dp, amoledAccent(Color(0xFFDC2626))),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.DeleteForever, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("সুপার ইউজার রিসেট করুন")
                }
            }
        }
    }
}

@Composable
private fun AdminControlCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    desc: String,
    color: Color,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(48.dp),
                shape = RoundedCornerShape(14.dp),
                color = color.copy(alpha = 0.1f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, null, tint = color, modifier = Modifier.size(24.dp))
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = amoledText(Color(0xFF1E293B)))
                Text(desc, fontSize = 12.sp, color = Color(0xFF64748B))
            }
            Icon(Icons.Default.ChevronRight, null, tint = amoledText(Color(0xFFCBD5E1)))
        }
    }
}

@Composable
private fun RestoreDeletedSetsPage(
    superUserManager: isr.offlineproject.bcsguru.model.SuperUserManager,
    onBack: () -> Unit,
    onClearedAll: () -> Unit
) {
    val deletedSets = remember { mutableStateListOf<String>().apply { addAll(superUserManager.getDeletedSets()) } }

    Column(
        modifier = Modifier.fillMaxWidth().padding(24.dp)
    ) {
        Spacer(Modifier.height(16.dp))

        Text(
            "মুছে ফেলা সেট পুনরুদ্ধার",
            fontSize = 22.sp,
            fontWeight = FontWeight.Black,
            color = amoledText(Color(0xFF1E293B))
        )

        Spacer(Modifier.height(8.dp))

        Text(
            if (deletedSets.isEmpty()) "কোনো সেট মুছে ফেলা হয়নি।"
            else "নিচের তালিকা থেকে পুনরুদ্ধার করতে 'পুনরুদ্ধার' বাটনে ক্লিক করুন।",
            fontSize = 14.sp,
            color = Color(0xFF64748B)
        )

        Spacer(Modifier.height(24.dp))

        if (deletedSets.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = amoledSurface(Color(0xFFF1F5F9))),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(modifier = Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CheckCircle, null, tint = amoledAccent(Color(0xFF10B981)), modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(12.dp))
                    Text("সব সেট সক্রিয় রয়েছে", fontWeight = FontWeight.Medium, color = Color(0xFF475569))
                }
            }
        } else {
            deletedSets.forEach { setName ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
                    elevation = CardDefaults.cardElevation(1.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.DeleteSweep,
                            null,
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            setName,
                            modifier = Modifier.weight(1f),
                            fontWeight = FontWeight.Medium,
                            fontSize = 15.sp,
                            color = amoledText(Color(0xFF334155))
                        )
                        TextButton(
                            onClick = {
                                superUserManager.removeDeletedSet(setName)
                                deletedSets.remove(setName)
                            }
                        ) {
                            Text("পুনরুদ্ধার", color = amoledAccent(Color(0xFF059669)), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            OutlinedButton(
                onClick = {
                    superUserManager.clearDeletedSets()
                    deletedSets.clear()
                    onClearedAll()
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = amoledAccent(Color(0xFF059669))),
                border = androidx.compose.foundation.BorderStroke(1.dp, amoledAccent(Color(0xFF059669)))
            ) {
                Icon(Icons.Default.Restore, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("সকল পুনরুদ্ধার করুন")
            }
        }

        Spacer(Modifier.height(16.dp))

        OutlinedButton(
            onClick = onBack,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("পেছনে যান")
        }
    }
}

@Composable
private fun ChangePasswordPage(
    oldPassword: String,
    newPassword: String,
    confirmPassword: String,
    errorMessage: String?,
    successMessage: String?,
    onOldPasswordChange: (String) -> Unit,
    onNewPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(24.dp)
    ) {
        Spacer(Modifier.height(16.dp))

        Text(
            "পাসওয়ার্ড পরিবর্তন",
            fontSize = 22.sp,
            fontWeight = FontWeight.Black,
            color = amoledText(Color(0xFF1E293B))
        )

        Spacer(Modifier.height(32.dp))

        OutlinedTextField(
            value = oldPassword,
            onValueChange = onOldPasswordChange,
            label = { Text("বর্তমান পাসওয়ার্ড") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true
        )

        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
            value = newPassword,
            onValueChange = onNewPasswordChange,
            label = { Text("নতুন পাসওয়ার্ড") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true
        )

        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
            value = confirmPassword,
            onValueChange = onConfirmPasswordChange,
            label = { Text("নতুন পাসওয়ার্ড নিশ্চিত করুন") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true
        )

        Spacer(Modifier.height(24.dp))

        Button(
            onClick = onSubmit,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = amoledAccent(Color(0xFF059669)))
        ) {
            Text("পাসওয়ার্ড পরিবর্তন করুন", fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(8.dp))

        OutlinedButton(
            onClick = onBack,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("পেছনে যান")
        }
    }
}
