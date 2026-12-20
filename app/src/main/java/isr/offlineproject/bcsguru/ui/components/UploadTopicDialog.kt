package isr.offlineproject.bcsguru.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.ui.theme.amoledAccent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UploadTopicDialog(
    path: List<String>,
    onDismiss: () -> Unit,
    onUpload: (subject: String, subcategory: String, topic: String, stream: java.io.InputStream) -> Unit
) {
    var selSubject by remember { mutableStateOf(if (path.isNotEmpty()) path[0] else "") }
    var selSubcategory by remember { mutableStateOf(if (path.size > 2) path[path.size - 2] else "") }
    var selTopic by remember { mutableStateOf(if (path.isNotEmpty()) path.last() else "") }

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
                            onUpload(selSubject, selSubcategory, selTopic, stream)
                        }
                    }
                },
                enabled = selSubject.isNotBlank() && selSubcategory.isNotBlank() && selTopic.isNotBlank() && selectedUri != null
            ) {
                Text("আপলোড")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        },
        title = { Text("বিষয় ভিত্তিক প্রশ্ন যোগ করুন") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(
                    value = selSubject,
                    onValueChange = { selSubject = it },
                    label = { Text("বিষয় (উদা: বাংলা ভাষা ও সাহিত্য)") },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = path.isEmpty()
                )
                OutlinedTextField(
                    value = selSubcategory,
                    onValueChange = { selSubcategory = it },
                    label = { Text("সাব-ক্যাটাগরি") },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = path.size < 2
                )
                OutlinedTextField(
                    value = selTopic,
                    onValueChange = { selTopic = it },
                    label = { Text("টপিক") },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = path.size < 3
                )

                // Help text for CSV format
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "CSV ফরম্যাট:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Question,Option1,Option2,Option3,Option4,CorrectAnswer,Explanation,Difficulty,Importance",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            fontSize = 10.sp
                        )
                        Text(
                            "• CorrectAnswer: 1-4\n• Difficulty: Easy/Medium/Hard\n• Importance: n/i/vi/vvi",
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 11.sp
                        )
                        
                        // Math format section
                        Text(
                            "গণিত ফরম্যাট (LaTeX):",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                        Text(
                            "• ভগ্নাংশ: \$\\frac{a}{b}\$\n• বর্গমূল: \$\\sqrt{x}\$\n• পাওয়ার: \$x^{2}\$\n• গ্রীক: \$\\alpha\$, \$\\pi\$",
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 10.sp
                        )
                    }
                }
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
