package isr.offlineproject.bcsguru.model

import androidx.compose.ui.graphics.vector.ImageVector

data class Author(
    val id: String,
    val name: String,
    val period: String,
    val profession: String,
    val description: String,
    val achievement: String,
    val icon: ImageVector,
    val color: Long,
    val works: List<AuthorWork> = emptyList()
)

data class AuthorWork(
    val authorId: String,
    val name: String,
    val type: String,
    val detail: String,
    /** Extra exam-oriented paragraph shown below [detail] when present. */
    val literaryInfo: String = ""
)
