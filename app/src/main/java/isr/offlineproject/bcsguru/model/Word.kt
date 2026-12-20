package isr.offlineproject.bcsguru.model

data class Word(
    val id: String,
    val word: String,
    val meaning: String,
    val synonyms: String,
    val antonyms: String,
    val story: String,
    val category: String,
    val icon: String,
    val color: Long
)
