package isr.offlineproject.bcsguru.model

import androidx.compose.ui.graphics.vector.ImageVector

data class GrammarRule(
    val id: String,
    val topic: String,
    val rule: String,
    val explanation: String,
    val technique: String,
    val examples: List<String>,
    val icon: ImageVector,
    val color: Long,
    val category: String
)
