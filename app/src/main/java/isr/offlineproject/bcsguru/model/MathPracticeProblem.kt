package isr.offlineproject.bcsguru.model

import androidx.compose.runtime.Immutable

@Immutable
data class MathPracticeProblem(
    val question: String,
    val steps: List<String>,
    val answer: String,
    val numericAnswer: Double? = null,
    val tolerance: Double = 0.05,
    val answerHint: String? = null,
    /**
     * Which shortcut (MS001..MS128) produced this problem, so the practice UI can show
     * the formula behind it. Null when the problem came from the category fallback.
     */
    val shortcutId: String? = null
)
