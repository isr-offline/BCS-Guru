package isr.offlineproject.bcsguru.ui.components

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.ui.unit.dp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.text.Spanned
import android.text.style.StyleSpan
import android.text.style.UnderlineSpan
import android.widget.Toast
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CopyAll
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.core.text.HtmlCompat
import isr.offlineproject.bcsguru.data.UserSettingsStore
import isr.offlineproject.bcsguru.service.TtsManager
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.utils.latexifyMath
import com.hrm.latex.renderer.Latex
import com.hrm.latex.renderer.model.LatexConfig

/**
 * MathTextRenderer - Renders text that may contain LaTeX math expressions.
 * 
 * Supports:
 * - Inline math: $...$
 * - Block math: $$...$$
 * - Mixed content: Regular text with embedded $math$ expressions
 * 
 * Examples:
 * - "$\frac{1}{2}$" renders as a fraction
 * - "$x^2 + y^2 = r^2$" renders as quadratic expression
 * - "এক-তৃতীয়াংশ হলো $\frac{1}{3}$" renders mixed Bangla/math
 */
@Composable
fun MathTextRenderer(
    text: String,
    modifier: Modifier = Modifier,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    color: Color = MaterialTheme.colorScheme.onSurface,
    fontWeight: FontWeight = FontWeight.Normal
) {
    val isDarkTheme = isSystemInDarkTheme()
    val darkColor = MaterialTheme.colorScheme.onSurface
    
    // Normalize legacy \(...\) / \[...\] delimiters (varying backslash-escape
    // depths from old data / user imports) to the supported $...$ / $$...$$ format.
    val normalizedText = remember(text) { normalizeMathDelimiters(text) }
    
    // Check if text contains LaTeX math delimiters
    // Optimization: Check for $ before detailed parsing
    val containsMath = remember(normalizedText) { normalizedText.contains("$") }
    
    if (containsMath) {
        // Parse and render mixed content with LaTeX
        MixedMathContent(
            text = normalizedText,
            modifier = modifier,
            fontSize = textStyle.fontSize,
            color = color,
            darkColor = darkColor,
            fontWeight = fontWeight
        )
    } else {
        // Regular text without math - Parse HTML and Direct Text composable for performance
        val parsedHtml = remember(normalizedText) { cleanupGeneralText(normalizedText).toHtmlAnnotatedString() }
        Text(
            text = parsedHtml,
            modifier = modifier,
            style = textStyle,
            color = color,
            fontWeight = fontWeight
        )
    }
}

/**
 * Math-aware text that first upgrades plain-text arithmetic to LaTeX.
 *
 * Generated practice content stores math as ordinary text (`"লাভ = ৫০ - ৪০ = ১০ টাকা"`).
 * This composable runs [latexifyMath] first — which wraps those expressions as `$...$`
 * and converts the unicode approximations (×, ², ₁, …) into real LaTeX — then renders
 * through [MathTextRenderer]. Explicit `$...$` LaTeX in the source is passed through
 * untouched, so this is a strict improvement over plain [MathTextRenderer] for content
 * that is not already marked up.
 *
 * Use it for math questions, formulas and solution steps; plain [MathTextRenderer]
 * remains the default elsewhere (exam questions, explanations).
 */
@Composable
fun AutoMathText(
    text: String,
    modifier: Modifier = Modifier,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    color: Color = MaterialTheme.colorScheme.onSurface,
    fontWeight: FontWeight = FontWeight.Normal
) {
    val upgraded = remember(text) { latexifyMath(text) }
    MathTextRenderer(
        text = upgraded,
        modifier = modifier,
        textStyle = textStyle,
        color = color,
        fontWeight = fontWeight
    )
}

/**
 * Renders content that mixes regular text and LaTeX math expressions.
 * Parses text for $...$ delimiters and renders each segment appropriately.
 */
@Composable
private fun MixedMathContent(
    text: String,
    modifier: Modifier = Modifier,
    fontSize: androidx.compose.ui.unit.TextUnit = 16.sp,
    color: Color,
    darkColor: Color,
    fontWeight: FontWeight
) {
    // Memoize parsing to avoid re-parsing on every recomposition
    val segments = remember(text) { parseMathSegments(text) }
    
    // If entire text is a single math expression
    if (segments.size == 1 && segments[0].isMath) {
        Latex(
            latex = cleanupMathContent(segments[0].content),
            config = LatexConfig(
                fontSize = fontSize,
                color = color,
                darkColor = darkColor
            ),
            modifier = modifier
        )
    } else {
    // Mixed content - use Custom FlowRow layout
    val flowItems = remember(segments) {
        segments.map { segment ->
            if (segment.isMath) {
                 TextSegment(cleanupMathContent(segment.content), true)
            } else {
                 TextSegment(cleanupGeneralText(segment.content), false)
            }
        }.filter { it.content.isNotEmpty() }
    }

        SimpleFlowRow(
            modifier = modifier.fillMaxWidth(),
            horizontalGap = 0.dp,
            verticalGap = 0.dp
        ) {
            flowItems.forEach { item ->
                if (item.isMath) {
                    Latex(
                        latex = item.content,
                        config = LatexConfig(
                            fontSize = fontSize,
                            color = color,
                            darkColor = darkColor
                        )
                    )
                } else {
                    Text(
                        text = item.content.toHtmlAnnotatedString(),
                        style = TextStyle(
                            fontSize = fontSize,
                            fontWeight = fontWeight
                        ),
                        color = color
                    )
                }
            }
        }
    }
}

/**
 * A simple FlowRow implementation that places items safely without crashing due to library version mismatches.
 */
@Composable
fun SimpleFlowRow(
    modifier: Modifier = Modifier,
    horizontalGap: androidx.compose.ui.unit.Dp = 0.dp,
    verticalGap: androidx.compose.ui.unit.Dp = 0.dp,
    content: @Composable () -> Unit
) {
    androidx.compose.ui.layout.Layout(
        content = content,
        modifier = modifier
    ) { measurables, constraints ->
        val horizontalGapPx = horizontalGap.roundToPx()
        val verticalGapPx = verticalGap.roundToPx()
        
        val rows = mutableListOf<List<androidx.compose.ui.layout.Placeable>>()
        val rowHeights = mutableListOf<Int>()
        
        var currentRow = mutableListOf<androidx.compose.ui.layout.Placeable>()
        var currentRowWidth = 0
        var currentRowHeight = 0
        
        val childConstraints = constraints.copy(minWidth = 0, minHeight = 0)
        
        for (measurable in measurables) {
            val placeable = measurable.measure(childConstraints)
            
            if (currentRowWidth + placeable.width > constraints.maxWidth && currentRow.isNotEmpty()) {
                // New row
                rows.add(currentRow)
                rowHeights.add(currentRowHeight)
                
                currentRow = mutableListOf()
                currentRowWidth = 0
                currentRowHeight = 0
            }
            
            currentRow.add(placeable)
            currentRowWidth += placeable.width + horizontalGapPx
            currentRowHeight = maxOf(currentRowHeight, placeable.height)
        }
        
        if (currentRow.isNotEmpty()) {
            rows.add(currentRow)
            rowHeights.add(currentRowHeight)
        }
        
        val height = rowHeights.sum() + (rowHeights.size - 1).coerceAtLeast(0) * verticalGapPx
        
        layout(width = constraints.maxWidth, height = height) {
            var y = 0
            
            rows.forEachIndexed { i, row ->
                var x = 0
                val rowHeight = rowHeights[i]
                
                row.forEach { placeable ->
                    // Center vertically in the row
                    val yOffset = (rowHeight - placeable.height) / 2
                    placeable.placeRelative(x, y + yOffset)
                    x += placeable.width + horizontalGapPx
                }
                
                y += rowHeight + verticalGapPx
            }
        }
    }
}

/**
 * Data class representing a text segment that may be math or regular text.
 */
private data class TextSegment(
    val content: String,
    val isMath: Boolean
)

/**
 * Parses text into segments of regular text and LaTeX math expressions.
 * Recognizes $...$ as inline math delimiters.
 * Handles escaped \$ as literal characters.
 */
private fun parseMathSegments(text: String): List<TextSegment> {
    val segments = mutableListOf<TextSegment>()
    var currentIndex = 0
    var inMath = false
    var mathStart = 0
    
    var i = 0
    while (i < text.length) {
        // Look for $ but ignore escaped \$
        if (text[i] == '$' && (i == 0 || text[i-1] != '\\')) {
            // Check for $$
            val isDoubleDollar = i + 1 < text.length && text[i + 1] == '$'
            
            if (!inMath) {
                // Start of math expression
                if (currentIndex < i) {
                    // Add preceding text
                    segments.add(TextSegment(text.substring(currentIndex, i), false))
                }
                inMath = true
                mathStart = if (isDoubleDollar) i + 2 else i + 1
                i = if (isDoubleDollar) i + 2 else i + 1
            } else {
                // End of math expression
                val mathContent = text.substring(mathStart, i)
                if (mathContent.isNotEmpty()) {
                    segments.add(TextSegment(mathContent, true))
                }
                inMath = false
                currentIndex = if (isDoubleDollar) i + 2 else i + 1
                i = currentIndex
            }
        } else {
            i++
        }
    }
    
    // Add remaining text
    if (!inMath && currentIndex < text.length) {
        segments.add(TextSegment(text.substring(currentIndex), false))
    } else if (inMath) {
        // Unclosed math expression - try to see if it was an accidental $
        // Case: "The h_{FE}$ is..." -> we should treat h_{FE} as math if possible
        val remaining = text.substring(mathStart - 1)
        if (remaining.contains("_") || remaining.contains("{") || remaining.contains("^") || remaining.contains("\\")) {
             // Likely math that just missed the opening $ or uses single $ poorly
             val contentWithoutDelim = remaining.replace("$", "")
             if (contentWithoutDelim.isNotBlank()) {
                 segments.add(TextSegment(contentWithoutDelim, true))
             }
        } else {
             segments.add(TextSegment(remaining, false))
        }
    }
    
    // Final pass: clean up escaped \$ in non-math segments
    return segments.map { 
        if (it.isMath) it else it.copy(content = it.content.replace("\\$", "$"))
    }.ifEmpty { listOf(TextSegment(text, false)) }
}



private val MATH_BLOCK_OPEN  = Regex("\\\\{1,4}\\[")
private val MATH_BLOCK_CLOSE = Regex("\\\\{1,4}\\]")
private val MATH_INLINE_OPEN  = Regex("\\\\{1,4}\\(")
private val MATH_INLINE_CLOSE = Regex("\\\\{1,4}\\)")

/** Legacy \"$$citation:N$$\" source-markers appended to old English explanations. */
private val CITATION_MARKER = Regex("\\\$\\\$citation:\\d+\\\$\\\$")

/**
 * Normalizes legacy LaTeX math delimiters to the format this renderer supports.
 *
 * Historical data used \( ... \) (inline) and \[ ... \] (block) delimiters at
 * varying backslash-escape depths (1, 2, or 4 leading backslashes, depending on
 * how the row was generated). Existing installs and user-imported questions may
 * still contain them, so we rewrite them to $ ... $ / $$ ... $$ at display time.
 * Also strips legacy \"$$citation:N$$\" source markers (data fixed at source
 * for new installs; this covers old devices and imports).
 */

private fun normalizeMathDelimiters(text: String): String {
    var out = text
    // Legacy citation markers carry no display value -> remove
    out = out.replace(CITATION_MARKER, "")
    // Block math: \[ ... \]  ->  $$ ... $$   (1-4 leading backslashes)
    out = out.replace(MATH_BLOCK_OPEN, "\\$\\$")
    out = out.replace(MATH_BLOCK_CLOSE, "\\$\\$")
    // Inline math: \( ... \)  ->  $ ... $
    out = out.replace(MATH_INLINE_OPEN, "\\$")
    out = out.replace(MATH_INLINE_CLOSE, "\\$")
    return out
}
/**
 * `^`/`_` followed by a whole `\command` (plus any brace-group arguments):
 * the script must be braced around the ENTIRE command. The old one-character
 * rule turned `30^\circ` into `30^{\}circ`, which the parser read as a broken
 * exponent plus the literal letters "irc" — the `30∘irc` seen on screen. The
 * optional `{...}` groups keep `_\mathrm{max}` (`_{\mathrm{max}}`) intact too.
 */
private val COMMAND_SCRIPT = Regex("""([_^])(\\[A-Za-z]+(?:\{[^{}]*\})*)""")

/**
 * `^`/`_` followed by a bare single character. Braced so the parser's greedy
 * reader stops there: `x^2+y^2` must not become one long exponent.
 */
private val SINGLE_SCRIPT = Regex("""([_^])([^{\\])""")

/**
 * LaTeX commands the bundled Compose renderer (io.github.huarangmeng) has no
 * rule/glyph for. MathJax — the PDF pipeline — understands all of these
 * natively, so the aliases exist only so the in-app renderer never falls back
 * to printing a command's bare letters.
 */
private val IN_APP_COMMAND_ALIASES: List<Pair<Regex, String>> = listOf(
    // △ — the parser's symbol table has no \triangle
    Regex("""\\triangle(?![A-Za-z])""") to "\u25B3",
    // † — no \dagger either
    Regex("""\\dagger(?![A-Za-z])""") to "\u2020",
    // the parser knows \csc, not the Bengali-textbook spelling \cosec
    Regex("""\\cosec(?![A-Za-z])""") to "\\mathrm{cosec}",
)

/** `\dots` is a MathJax-only macro; the bundled parser knows `\cdots` / `\ldots`. */
private val DOTS_COMMAND = Regex("""\\dots(?![A-Za-z])""")

/** Commands that already size an immediately following `\{` / `\}` delimiter. */
private val DELIMITER_SIZE_COMMANDS = setOf(
    "left", "right", "middle",
    "big", "Big", "bigg", "Bigg",
    "bigl", "bigr", "bigm",
    "Bigl", "Bigr", "Bigm",
    "biggl", "biggr", "biggm",
    "Biggl", "Biggr", "Biggm"
)

/**
 * Cleans up common data issues in LaTeX strings before rendering, and folds the
 * stored LaTeX onto the command set the bundled Compose renderer understands:
 *
 *  - collapses over-escaped backslashes (depth 1/2/4 rows),
 *  - un-escapes `\_` and `\^` while keeping literal `\{` `\}` escaped so they
 *    render as visible second brackets / set braces instead of invisible TeX groups,
 *  - braces `^`/`_` scripts (whole commands, bare characters singly),
 *  - aliases commands without an in-app rule (`\dots`, `\triangle`, `\dagger`,
 *    `\cosec`, standalone `\{` / `\}`).
 *
 * The PDF pipeline renders through MathJax, which already knows the un-aliased
 * commands; only the aliasing step is in-app specific.
 */
internal fun cleanupMathContent(latex: String): String {
    // Collapse over-escaped backslashes to a fixed point first (stored content
    // has depths 1/2/4), so depth-4 rows render like depth-1 rows. Matches the
    // PDF generator's unescapeOverEscapes.
    var collapsed = latex
    var prev: String
    do {
        prev = collapsed
        collapsed = collapsed.replace("\\\\", "\\")
    } while (collapsed != prev)
    val basicClean = collapsed
        .replace("\\_", "_")
        .replace("\\^", "^")
        .trim()
        
    // Brace every script so the parser's greedy reader cannot swallow the rest
    // of the expression. Commands are wrapped whole (including brace arguments),
    // then bare characters singly.
    var braced = COMMAND_SCRIPT.replace(basicClean) { match ->
        "${match.groupValues[1]}{${match.groupValues[2]}}"
    }
    braced = SINGLE_SCRIPT.replace(braced) { match ->
        "${match.groupValues[1]}{${match.groupValues[2]}}"
    }
    return normalizeInAppCommands(braced)
}

/**
 * Rewrites commands the bundled Compose renderer cannot draw onto equivalents it
 * knows. Applied after script bracing so `x_\cosec` already reads
 * `x_{\cosec}` and becomes `x_{\mathrm{cosec}}` instead of losing its braces.
 */
private fun normalizeInAppCommands(latex: String): String {
    var out = latex
    for ((pattern, replacement) in IN_APP_COMMAND_ALIASES) {
        // Lambda replacement: a plain replacement string treats `\` as an
        // escape (Java regex semantics) and silently drops it.
        out = pattern.replace(out) { replacement }
    }
    // `\dots` has no parser rule and used to print its own name ("dots").
    // After a comma the low `\ldots` reads as a list; elsewhere the centered
    // `\cdots` matches what amsmath's `\dots` would have rendered as.
    out = DOTS_COMMAND.replace(out) { match ->
        val before = out.substring(0, match.range.first).trimEnd()
        if (before.endsWith(",")) "\\ldots" else "\\cdots"
    }
    // The bundled parser (`io.github.huarangmeng`) has no SymbolMap entry for
    // standalone `\{` / `\}`, but natively draws them via DelimiterMeasurer when
    // paired as `\left\{ … \right\}` (or `\big\{` / `\big\}` when unmatched).
    return normalizeLiteralCurlyBraces(out)
}

private fun normalizeLiteralCurlyBraces(latex: String): String {
    if (!latex.contains("\\{") && !latex.contains("\\}")) return latex

    data class EscBrace(val index: Int, val isOpen: Boolean, val depth: Int)

    val standalone = ArrayList<EscBrace>()
    var depth = 0
    var lastCommand: String? = null
    var i = 0
    while (i < latex.length) {
        val c = latex[i]
        if (c == '\\' && i + 1 < latex.length) {
            val next = latex[i + 1]
            if (next == '{' || next == '}') {
                if (lastCommand !in DELIMITER_SIZE_COMMANDS) {
                    standalone.add(EscBrace(i, next == '{', depth))
                }
                lastCommand = null
                i += 2
                continue
            } else if (next.isLetter()) {
                val start = i + 1
                var end = start
                while (end < latex.length && latex[end].isLetter()) end++
                lastCommand = latex.substring(start, end)
                i = end
                continue
            } else {
                lastCommand = null
                i += 2
                continue
            }
        }
        if (!c.isWhitespace()) {
            if (c == '{') depth++
            else if (c == '}') depth = (depth - 1).coerceAtLeast(0)
            lastCommand = null
        }
        i++
    }

    if (standalone.isEmpty()) return latex

    val replacements = HashMap<Int, String>(standalone.size)
    val openStack = ArrayDeque<EscBrace>()
    for (eb in standalone) {
        if (eb.isOpen) {
            openStack.addLast(eb)
        } else {
            while (openStack.isNotEmpty() && openStack.last().depth > eb.depth) {
                val orphan = openStack.removeLast()
                replacements[orphan.index] = "\\big\\{"
            }
            if (openStack.isNotEmpty() && openStack.last().depth == eb.depth) {
                val matchedOpen = openStack.removeLast()
                replacements[matchedOpen.index] = "\\left\\{"
                replacements[eb.index] = "\\right\\}"
            } else {
                replacements[eb.index] = "\\big\\}"
            }
        }
    }
    while (openStack.isNotEmpty()) {
        val orphan = openStack.removeLast()
        replacements[orphan.index] = "\\big\\{"
    }

    val sb = StringBuilder(latex.length + standalone.size * 6)
    var cursor = 0
    for (eb in standalone) {
        sb.append(latex, cursor, eb.index)
        sb.append(replacements[eb.index] ?: if (eb.isOpen) "\\big\\{" else "\\big\\}")
        cursor = eb.index + 2
    }
    sb.append(latex, cursor, latex.length)
    return sb.toString()
}

/**
 * Cleans up common escapes in general text that shouldn't be there.
 * For example: \_\_\_ used for blanks should be ___
 */
private fun cleanupGeneralText(text: String): String {
    return text
        .replace("\\_", "_")
        .replace("\\$", "$")
        .replace("\\{", "{")
        .replace("\\}", "}")
}

/**
 * Simplified LaTeX-only renderer for pure math content.
 * Use when the entire content is known to be LaTeX.
 */
@Composable
fun LatexMathText(
    latex: String,
    modifier: Modifier = Modifier,
    fontSize: androidx.compose.ui.unit.TextUnit = 18.sp,
    color: Color = MaterialTheme.colorScheme.onSurface
) {
    val darkColor = MaterialTheme.colorScheme.onSurface
    
    Latex(
        latex = cleanupMathContent(normalizeMathDelimiters(latex)),
        config = LatexConfig(
            fontSize = fontSize,
            color = color,
            darkColor = darkColor
        ),
        modifier = modifier
    )
}

/**
 * Builds a formatted copy payload for an explanation (or any rich text):
 *  - **plain** — HTML tags stripped and entities decoded exactly as the
 *    renderer displays them (via the same `HtmlCompat` pass), with LaTeX math
 *    kept as `$...$` so pasting into plain-text apps still shows the math.
 *  - **html** — the normalized source (legacy `\(…\)` → `$…$`, plus the
 *    original `<b>/<i>/<u>` tags intact) so rich-text apps (Gmail, Word,
 *    Google Docs, WhatsApp…) preserve bold/italic formatting exactly as shown.
 * Both flavors share the same delimiter normalization AND escape cleanup
 * (`\_`→`_`, `\$`→`$`, …) the renderer applies, so the copy matches what the
 * user sees on screen.
 */
fun explanationCopyPayload(text: String): Pair<String, String> {
    // Match the display pipeline: normalize legacy delimiters, then clean the
    // common over-escapes the renderer's cleanupGeneralText handles.
    val cleaned = cleanupGeneralText(normalizeMathDelimiters(text))
    // Plain flavor goes through the same HtmlCompat pass the renderer uses, so
    // tags are stripped AND entities (incl. &nbsp; / &#39; / numeric) decode
    // exactly as displayed, while $…$ math delimiters survive untouched.
    val plain = HtmlCompat.fromHtml(cleaned, HtmlCompat.FROM_HTML_MODE_COMPACT).toString().trim()
    return plain to cleaned
}

/**
 * Copies an explanation to the clipboard preserving its formatting: the
 * clipboard holds BOTH a rich-HTML flavor and a plain-text fallback (via
 * [ClipData.newHtmlText]), so rich-text apps keep bold/italic/math while plain
 * apps get readable text with `$…$` delimiters intact.
 */
fun copyExplanationFormatted(context: Context, label: String, text: String) {
    if (text.isBlank()) return
    val (plain, html) = explanationCopyPayload(text)
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newHtmlText(label, plain, html))
    Toast.makeText(context, "$label কপি হয়েছে (ফরম্যাটসহ)", Toast.LENGTH_SHORT).show()
}

/**
 * Small icon button that copies [text] preserving its formatting.
 *
 * Gated behind the "Copy explanation button" developer option (Settings →
 * Developer Options, default OFF): when disabled the button renders nothing,
 * so the copy affordance is hidden from explanations everywhere until a
 * developer explicitly turns it on.
 */
@Composable
fun CopyExplanationButton(
    text: String,
    modifier: Modifier = Modifier,
    label: String = "ব্যাখ্যা",
    iconSize: Dp = 16.dp,
    tint: Color = Color(0xFF9CA3AF)
) {
    val context = LocalContext.current
    val showCopy = remember { UserSettingsStore.showCopyExplanationEnabled(context) }
    if (!showCopy) return
    IconButton(
        onClick = { copyExplanationFormatted(context, label, text) },
        modifier = modifier.size(28.dp)
    ) {
        Icon(
            Icons.Default.CopyAll,
            contentDescription = "$label কপি করুন",
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Small icon button that reads [text] aloud via the installed TTS engine.
 *
 * Prefers the sherpa-onnx Bengali engine (offline, Bengali female voice). When
 * that engine APK isn't installed yet, a dialog offers the download link or a
 * fallback to the device's default voice. Tapping while speaking stops it.
 */
@Composable
fun SpeakButton(
    text: String,
    modifier: Modifier = Modifier,
    label: String = "ব্যাখ্যা",
    iconSize: Dp = 16.dp,
    tint: Color = Color(0xFF9CA3AF),
    activeTint: Color = amoledAccent(Color(0xFF6366F1))
) {
    val context = LocalContext.current
    var speaking by remember { mutableStateOf(false) }
    var showEngineDialog by remember { mutableStateOf(false) }

    fun speakWithDefault() {
        // Treat INITIALIZING as speaking so the button shows the Stop state
        // while the async engine bind is in flight; the guaranteed onDone
        // (even on failure) resets it.
        when (TtsManager.speak(context, text) { speaking = false }) {
            TtsManager.SpeakResult.SPEAKING,
            TtsManager.SpeakResult.INITIALIZING -> speaking = true
            else -> Unit
        }
    }

    if (showEngineDialog) {
        AlertDialog(
            onDismissRequest = { showEngineDialog = false },
            title = { Text("বাংলা ভয়েস ইঞ্জিন লাগবে") },
            text = {
                Text(
                    "বাংলা নারী কণ্ঠ (sherpa-onnx VITS) ইঞ্জিন ইনস্টল নেই। " +
                        "ডাউনলোড করে ইনস্টল করলে অ্যাপ অফলাইনে বাংলা পড়ে শোনাতে পারবে।"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showEngineDialog = false
                    openBrowser(context, TtsManager.MODEL_APK_URL)
                }) { Text("ডাউনলোড") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showEngineDialog = false
                    speakWithDefault()
                }) { Text("ডিফল্ট ভয়েস") }
            }
        )
    }

    IconButton(
        onClick = {
            if (speaking) {
                TtsManager.stop()
                speaking = false
            } else if (TtsManager.voice == "bn" && !TtsManager.isBengaliEngineAvailable(context)) {
                // Only the Bengali voice needs the offline engine (bundled or
                // APK) — for English the device's default engine is always used,
                // so speak directly. When neither is available, offer the
                // download (fall back to the device voice if declined).
                showEngineDialog = true
            } else {
                speakWithDefault()
            }
        },
        modifier = modifier.size(28.dp)
    ) {
        Icon(
            if (speaking) Icons.Default.Stop else Icons.Default.VolumeUp,
            contentDescription = "$label শুনুন",
            tint = if (speaking) activeTint else tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

/** Opens [url] in the default browser (used for the engine APK download link). */
private fun openBrowser(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: Exception) {
        Toast.makeText(context, "ব্রাউজার খোলা যায়নি", Toast.LENGTH_SHORT).show()
    }
}

fun String.toHtmlAnnotatedString(): androidx.compose.ui.text.AnnotatedString {
    val spanned = HtmlCompat.fromHtml(this, HtmlCompat.FROM_HTML_MODE_COMPACT)
    return buildAnnotatedString {
        append(spanned.toString())
        
        // Iterate over spans to apply Compose styling
        val spans = spanned.getSpans(0, spanned.length, Any::class.java)
        for (span in spans) {
            val start = spanned.getSpanStart(span)
            val end = spanned.getSpanEnd(span)
            
            when (span) {
                is StyleSpan -> {
                    when (span.style) {
                        android.graphics.Typeface.BOLD -> {
                            addStyle(SpanStyle(fontWeight = FontWeight.Bold), start, end)
                        }
                        android.graphics.Typeface.ITALIC -> {
                            addStyle(SpanStyle(fontStyle = FontStyle.Italic), start, end)
                        }
                        android.graphics.Typeface.BOLD_ITALIC -> {
                            addStyle(SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic), start, end)
                        }
                    }
                }
                is UnderlineSpan -> {
                    addStyle(SpanStyle(textDecoration = TextDecoration.Underline), start, end)
                }
            }
        }
    }
}
