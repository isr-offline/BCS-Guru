package isr.offlineproject.bcsguru.model

data class PdfResource(
    val id: String,
    val title: String,
    val uri: String, // File path or URL
    val type: PdfType,
    val startPage: Int = 0 // 0 = first page; opens at this page when tapped
)

enum class PdfType {
    ASSET,
    LOCAL_STORAGE,
    WEB_LINK
}
