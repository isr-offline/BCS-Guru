package isr.offlineproject.bcsguru.model

import androidx.compose.ui.graphics.vector.ImageVector

data class Equipment(
    val id: String,
    val title: String, // e.g., "F-35 Lightning II", "MRI Machine"
    val subtitle: String, // e.g., "Stealth Multirole Fighter", "Magnetic Resonance Imaging"
    val origin: String, // e.g., "USA", "Germany"
    val developer: String, // e.g., "Lockheed Martin", "Siemens Healthineers"
    val category: String, // e.g., "Military", "Medical", "Science", "Politics"
    val description: String,
    val content: String,
    val icon: ImageVector,
    val color: Long,
    val specs: Map<String, String> = emptyMap(), // Key-Value pair for technical specs
    val keyFacts: List<String> = emptyList(),
    val usage: String = "" // How it's used or strategic importance
)
