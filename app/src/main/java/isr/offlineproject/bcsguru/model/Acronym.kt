package isr.offlineproject.bcsguru.model

data class Acronym(
    val id: String,
    val acronym: String,
    val fullForm: String,
    val description: String,
    val info: String,
    val category: String = "General",
    val icon: String = "Description",
    val color: String = "0xFF6366F1"
)
