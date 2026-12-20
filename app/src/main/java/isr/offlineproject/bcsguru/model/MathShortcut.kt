package isr.offlineproject.bcsguru.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector

@Immutable
data class MathShortcut(
    val id: String,
    val title: String,
    val category: String,
    val formula: String,
    val exampleProblem: String,
    val exampleSolution: String,
    /** Final answer of [exampleProblem], shown in its own callout. Empty when unknown. */
    val answer: String = "",
    val icon: ImageVector,
    val color: Long
)
