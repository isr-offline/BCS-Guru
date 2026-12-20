package isr.offlineproject.bcsguru.model

import androidx.compose.ui.graphics.vector.ImageVector

data class HistoryEvent(
    val id: String,
    val title: String,
    val period: String,
    val description: String,
    // Background / context passage shown above the timeline on the detail
    // screen — a 100+ word narrative of the setting that led to the event.
    val background: String = "",
    val icon: ImageVector,
    val color: Long,
    val category: HistoryCategory,
    val incidents: List<TimelineIncident> = emptyList()
)

enum class HistoryCategory {
    NATIONAL, INTERNATIONAL
}

data class TimelineIncident(
    val time: String,
    val title: String,
    val detail: String
)
