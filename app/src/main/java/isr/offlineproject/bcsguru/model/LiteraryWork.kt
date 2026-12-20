package isr.offlineproject.bcsguru.model

data class LiteraryWork(
    val id: String,
    val title: String,
    val author: String,
    val publicationYear: String,
    val genre: String,
    val background: String,
    val summary: String,
    val themeAndTone: String,
    val characters: List<String>,
    val quotations: List<String>
)
