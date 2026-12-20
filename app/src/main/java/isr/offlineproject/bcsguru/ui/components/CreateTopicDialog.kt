package isr.offlineproject.bcsguru.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateTopicDialog(
    path: List<String>,
    onDismiss: () -> Unit,
    onCreate: (fullPath: List<String>) -> Unit
) {
    var newName by remember { mutableStateOf("") }
    
    val level = when(path.size) {
        0 -> "বিষয় (Subject)"
        1 -> "ক্যাটাগরি (Category)"
        2 -> "টপিক (Topic)"
        else -> "টপিক"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(
                onClick = {
                    if (newName.isNotBlank()) {
                        onCreate(path + newName.trim())
                    }
                },
                enabled = newName.isNotBlank()
            ) {
                Text("তৈরি করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        },
        title = { Text("নতুন $level যোগ করুন") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                if (path.isNotEmpty()) {
                    Text(
                        "অবস্থান: ${path.joinToString(" > ")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("$level এর নাম লিখুন") },
                    placeholder = { Text("উদা: প্রাচীন যুগ") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        }
    )
}
