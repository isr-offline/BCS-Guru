package isr.offlineproject.bcsguru.model

import androidx.compose.ui.graphics.vector.ImageVector

data class Organization(
    val id: String,
    val title: String, // e.g., "জাতিসংঘ", "সার্ক"
    val fullName: String, // e.g., "United Nations", "South Asian Association for Regional Cooperation"
    val established: String, // e.g., "২৪ অক্টোবর ১৯৪৫"
    val headquarters: String, // e.g., "নিউইয়র্ক, যুক্তরাষ্ট্র"
    val members: String, // e.g., "১৯৩টি দেশ"
    val description: String,
    val content: String,
    val icon: ImageVector,
    val color: Long,
    val category: String, // e.g., "International", "Regional", "National"
    val objectives: List<String> = emptyList(),
    val keyFacts: List<String> = emptyList()
)
