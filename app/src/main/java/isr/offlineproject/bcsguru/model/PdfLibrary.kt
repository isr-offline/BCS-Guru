package isr.offlineproject.bcsguru.model

data class PdfLibrarySubject(
    val subject: String,
    val books: List<PdfBook>
)

data class PdfBook(
    val id: String,
    val title: String,
    val uri: String,
    val startPage: Int = 0
)
