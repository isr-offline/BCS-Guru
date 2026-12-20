package isr.offlineproject.bcsguru.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.utils.latexifyMath
import isr.offlineproject.bcsguru.utils.splitStepLabel
import isr.offlineproject.bcsguru.utils.unwrapSingleMathSegment

/**
 * Shared building blocks that keep math practice content visually structured:
 * the question lives in its own block, every solution step is its own numbered
 * card, and the final answer is its own callout. Both the shortcut detail screen
 * and the practice screen use these so problems read identically everywhere.
 *
 * All math text goes through [AutoMathText], which upgrades plain-text arithmetic
 * to LaTeX (`৫০ - ৪০ = ১০` -> typeset `50 - 40 = 10`) and renders any explicit
 * `$...$` LaTeX already present in the data.
 */

/** Small section heading with an icon (`প্রশ্ন`, `ধাপে ধাপে সমাধান`, …). */
@Composable
fun MathSectionLabel(
    title: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    titleColor: Color = Color(0xFF64748B),
    fontSize: TextUnit = 14.sp
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(title, fontWeight = FontWeight.Bold, fontSize = fontSize, color = titleColor)
    }
}

/**
 * The question block: a distinct card so the problem statement is never confused
 * with its solution. Long Bangla/LaTeX mixes wrap normally.
 */
@Composable
fun MathQuestionCard(
    question: String,
    modifier: Modifier = Modifier,
    label: String = "প্রশ্ন",
    accent: Color = Color(0xFF3B82F6),
    containerColor: Color = Color.White,
    textColor: Color = Color(0xFF1E293B),
    labelColor: Color = Color(0xFF64748B),
    fontSize: TextUnit = 16.sp,
    hint: String? = null
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            MathSectionLabel(label, Icons.Default.Functions, accent, titleColor = labelColor)
            Spacer(Modifier.height(10.dp))
            AutoMathText(
                text = question,
                textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = fontSize),
                color = textColor,
                fontWeight = FontWeight.SemiBold
            )
            if (!hint.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFFEF3C7), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        Icons.Default.Lightbulb,
                        contentDescription = null,
                        tint = Color(0xFFD97706),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    AutoMathText(
                        text = hint,
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = Color(0xFF92400E)
                    )
                }
            }
        }
    }
}

/**
 * Numbered, individually separated solution steps — one card per step with its own
 * step badge, optional label chip (`সূত্র`, `হিসাব`, `লাভ`, …) and, for lines that are
 * pure algebra, a centered formula panel.
 */
@Composable
fun MathSolutionSteps(
    steps: List<String>,
    modifier: Modifier = Modifier,
    title: String? = "ধাপে ধাপে সমাধান",
    accent: Color = Color(0xFF10B981),
    containerColor: Color = Color.White,
    bodyColor: Color = Color(0xFF334155),
    titleColor: Color = Color(0xFF64748B),
    startIndex: Int = 1,
    footer: (@Composable () -> Unit)? = null
) {
    if (steps.isEmpty()) return
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (title != null) {
            MathSectionLabel(title, Icons.Default.FormatListNumbered, accent, titleColor = titleColor)
            Spacer(Modifier.height(2.dp))
        }
        steps.forEachIndexed { index, step ->
            val (label, body) = remember(step) { splitStepLabel(step) }
            val isLast = index == steps.lastIndex
            SolutionStepCard(
                number = startIndex + index,
                label = label,
                body = body,
                accent = accent,
                containerColor = containerColor,
                bodyColor = bodyColor,
                highlight = isLast
            )
        }
        if (footer != null) {
            Spacer(Modifier.height(2.dp))
            footer()
        }
    }
}

@Composable
private fun SolutionStepCard(
    number: Int,
    label: String?,
    body: String,
    accent: Color,
    containerColor: Color,
    bodyColor: Color,
    highlight: Boolean
) {
    val border = if (highlight) accent.copy(alpha = 0.45f) else accent.copy(alpha = 0.18f)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = androidx.compose.foundation.BorderStroke(1.dp, border)
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .background(accent.copy(alpha = 0.15f), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    isr.offlineproject.bcsguru.data.toBengaliDigits(number),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                if (!label.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .background(accent.copy(alpha = 0.10f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            label,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accent
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                }
                FormulaOrText(body = body, color = bodyColor)
            }
        }
    }
}

/**
 * Renders a step body: a pure expression gets a centered monospace-ish formula
 * panel, everything else flows as normal mixed Bangla/LaTeX text.
 */
@Composable
private fun FormulaOrText(body: String, color: Color) {
    val latexified = remember(body) { latexifyMath(body) }
    val pureMath = remember(latexified) { unwrapSingleMathSegment(latexified) }
    if (pureMath != null) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFFF1F5F9), RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            LatexMathText(latex = pureMath, fontSize = 16.sp, color = color)
        }
    } else {
        AutoMathText(
            text = body,
            textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp),
            color = color
        )
    }
}

/** The final-answer callout, visually separate from the working. */
@Composable
fun MathAnswerBox(
    answer: String,
    modifier: Modifier = Modifier,
    label: String = "সঠিক উত্তর",
    containerColor: Color = Color(0xFFE0E7FF),
    contentColor: Color = Color(0xFF312E81),
    answerColor: Color = Color(0xFF312E81)
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.CheckCircle,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    label,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = contentColor.copy(alpha = 0.8f)
                )
                Spacer(Modifier.height(2.dp))
                AutoMathText(
                    text = answer,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                    color = answerColor,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}


