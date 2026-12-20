package isr.offlineproject.bcsguru.model

data class CurrentAffair(
    val id: String,
    val title: String,
    val date: String,
    val category: String,
    val summary: String,
    val details: String,
    val flowchart: List<FlowchartStep> = emptyList(),
    val timeline: List<TimelineEvent> = emptyList(),
    val color: Long = 0xFF6366F1
)

data class FlowchartStep(
    val step: String,
    val description: String
)

data class TimelineEvent(
    val title: String,
    val time: String,
    val detail: String
)
