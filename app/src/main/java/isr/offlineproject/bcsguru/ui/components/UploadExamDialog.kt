package isr.offlineproject.bcsguru.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import isr.offlineproject.bcsguru.ui.theme.amoledAccent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UploadExamDialog(
    category: String,
    onDismiss: () -> Unit,
    onUpload: (name: String, date: String?, stream: java.io.InputStream) -> Unit
) {
    var examName by remember { mutableStateOf("") }
    var examDate by remember { mutableStateOf("") }
    var selectedUri by remember { mutableStateOf<android.net.Uri?>(null) }
    val context = androidx.compose.ui.platform.LocalContext.current

    val launcher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.GetContent()
    ) { uri: android.net.Uri? ->
        selectedUri = uri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(
                onClick = {
                    selectedUri?.let { uri ->
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            onUpload(examName, examDate.ifBlank { null }, stream)
                        }
                    }
                },
                enabled = examName.isNotBlank() && selectedUri != null
            ) {
                Text("আপলোড")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        },
        title = { Text("$category প্রশ্ন যোগ করুন") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(
                    value = examName,
                    onValueChange = { examName = it },
                    label = { Text("পরীক্ষার নাম (উদা: ৪৬তম বিসিএস)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = examDate,
                    onValueChange = { examDate = it },
                    label = { Text("পরীক্ষার তারিখ (ঐচ্ছিক)") },
                    modifier = Modifier.fillMaxWidth()
                )
                
                Button(
                    onClick = { launcher.launch("text/*") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selectedUri != null) amoledAccent(Color(0xFF10B981)) else MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(if (selectedUri != null) Icons.Default.CheckCircle else Icons.Default.FileUpload, null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (selectedUri != null) "ফাইল সিলেক্টেড" else "CSV ফাইল সিলেক্ট করুন")
                }
            }
        }
    )
}
