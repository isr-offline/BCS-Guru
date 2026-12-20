package isr.offlineproject.bcsguru.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.FilePresent
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
fun QuestionUploadScreen(viewModel: QuestionViewModel) {
    val context = LocalContext.current
    var selectedFileUri by remember { mutableStateOf<Uri?>(null) }
    var uploadStatus by remember { mutableStateOf<String?>(null) }
    
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        selectedFileUri = uri
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("প্রশ্ন আপলোড করুন") },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(MainScreen.HOME) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .background(amoledSurface(Color(0xFFF8FAFC)))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                Icons.Default.CloudUpload,
                null,
                modifier = Modifier.size(80.dp),
                tint = amoledText(Color(0xFF6366F1)).copy(alpha = 0.6f)
            )
            
            Spacer(Modifier.height(24.dp))
            
            Text(
                "CSV ফাইল থেকে প্রশ্ন যোগ করুন",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = amoledText(Color(0xFF1E293B))
            )
            
            Spacer(Modifier.height(8.dp))
            
            Text(
                "আপনার নিজের তৈরি করা প্রশ্নগুলো অ্যাপে যুক্ত করতে পারবেন।",
                fontSize = 14.sp,
                color = Color(0xFF64748B),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            
            Spacer(Modifier.height(40.dp))
            
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .background(amoledSurface(Color.White), RoundedCornerShape(16.dp))
                    .border(2.dp, amoledSurface(Color(0xFFE2E8F0)), RoundedCornerShape(16.dp))
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                if (selectedFileUri == null) {
                    Text("কোনো ফাইল সিলেক্ট করা নেই", color = Color.Gray)
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.FilePresent, null, tint = amoledText(Color(0xFF10B981)))
Spacer(Modifier.width(8.dp))
                        Text(
                            selectedFileUri?.path?.substringAfterLast("/") ?: "selected_file.csv",
                            fontWeight = FontWeight.Medium,
                            color = amoledText(Color(0xFF334155))
                        )
                    }
                }
            }
            
            Spacer(Modifier.height(24.dp))
            
            Button(
                onClick = { launcher.launch("text/*") },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = amoledAccent(Color(0xFF6366F1)))
            ) {
                Text("ফাইল সিলেক্ট করুন", fontWeight = FontWeight.Bold)
            }
            
            Spacer(Modifier.height(12.dp))
            
            Button(
                onClick = {
                    selectedFileUri?.let { uri ->
                        context.contentResolver.openInputStream(uri)?.let { stream ->
                            viewModel.uploadQuestionsFromCsv(stream)
                            uploadStatus = "সফলভাবে আপলোড হয়েছে!"
                        }
                    }
                },
                enabled = selectedFileUri != null,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = amoledAccent(Color(0xFF10B981)))
            ) {
                Text("আপলোড শুরু করুন", fontWeight = FontWeight.Bold)
            }
            
            if (uploadStatus != null) {
                Spacer(Modifier.height(24.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = amoledSurface(Color(0xFFECFDF5))),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Info, null, tint = amoledText(Color(0xFF059669)))
Spacer(Modifier.width(8.dp))
                        Text(uploadStatus ?: "", color = amoledAccent(Color(0xFF065F46)), fontSize = 14.sp)
                    }
                }
            }
        }
    }
}
