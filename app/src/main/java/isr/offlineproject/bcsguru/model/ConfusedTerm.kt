package isr.offlineproject.bcsguru.model

data class ConfusedTerm(
    val id: String,
    val title: String, // e.g., "Embassy vs Consulate"
    val term1: String, // e.g., "Embassy"
    val term2: String, // e.g., "Consulate"
    val description: String, // Short intro
    val info: String, // Detailed introductory info
    val comparisons: List<ComparisonRow>,
    val category: String = "General",
    val icon: String = "CompareArrows",
    val color: String = "0xFF6366F1"
)

data class ComparisonRow(
    val property: String, // e.g., "Purpose"
    val val1: String, // e.g., "Handles political relations"
    val val2: String // e.g., "Handles individual services"
)
