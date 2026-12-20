package isr.offlineproject.bcsguru.model

import androidx.compose.ui.graphics.vector.ImageVector

data class WarCrisisTreaty(
    val id: String,
    val title: String,
    val period: String,
    val description: String,
    val content: String,
    val icon: ImageVector,
    val color: Long,
    val category: String, // e.g., "War", "Crisis", "Treaty", "Conference"
    val incidents: List<TimelineIncident> = emptyList()
)
