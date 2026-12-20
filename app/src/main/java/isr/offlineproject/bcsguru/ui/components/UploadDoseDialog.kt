package isr.offlineproject.bcsguru.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import isr.offlineproject.bcsguru.model.DoseType
import isr.offlineproject.bcsguru.ui.theme.amoledAccent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UploadDoseDialog(
    onDismiss: () -> Unit,
    onUpload: (type: DoseType, uri: android.net.Uri) -> Unit
) {
    var selectedType by remember { mutableStateOf(DoseType.SPELLING) }
    var selectedUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var expanded by remember { mutableStateOf(false) }

    val launcher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.GetContent()
    ) { uri: android.net.Uri? ->
        selectedUri = uri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(
                onClick = { selectedUri?.let { onUpload(selectedType, it) } },
                enabled = selectedUri != null
            ) {
                Text("আপলোড")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        },
        title = { Text("Daily Dose আপডেট করুন") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("বিষয় সিলেক্ট করুন:", style = MaterialTheme.typography.labelLarge)
                
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = selectedType.getDisplayName(),
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = {
                            IconButton(onClick = { expanded = !expanded }) {
                                Icon(if (expanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown, contentDescription = null)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        DoseType.values().forEach { type ->
                            DropdownMenuItem(
                                text = { Text(type.getDisplayName()) },
                                onClick = {
                                    selectedType = type
                                    expanded = false
                                }
                            )
                        }
                    }
                }

                Text("CSV ফরম্যাট: Title, Content, SubContent, Explanation", style = MaterialTheme.typography.bodySmall, color = Color.Gray)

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
