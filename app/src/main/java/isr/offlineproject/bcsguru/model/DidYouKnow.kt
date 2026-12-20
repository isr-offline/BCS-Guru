package isr.offlineproject.bcsguru.model

import androidx.compose.ui.graphics.vector.ImageVector

data class DidYouKnow(
    val id: String,
    val title: String,
    val content: String,
    val category: String,
    val icon: ImageVector,
    val color: Long
)
