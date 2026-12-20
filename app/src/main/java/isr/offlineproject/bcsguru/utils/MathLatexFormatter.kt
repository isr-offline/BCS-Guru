package isr.offlineproject.bcsguru.utils

/**
 * Display-time LaTeX upgrade for plain-text math.
 *
 * Generated practice content (questions, formulas, step-by-step solutions) is stored as
 * ordinary text that mixes Bengali prose with arithmetic — e.g.
 * `"লাভ = ৫০ - ৪০ = ১০ টাকা"` or `"M₁ × D₁ = M₂ × D₂"`. Wrapping those arithmetic runs in
 * `$...$` lets the existing `MathTextRenderer` typeset them: real ×/÷ signs, stacked
 * fractions, proper superscripts and subscripts, sans-serif math spacing.
 *
 * Safety rules (why this never mangles Bengali prose):
 *  - Text already inside `$...$` / `$$...$$` and HTML tags (`<b>`, `</b>`, …) is copied
 *    verbatim — the formatter is idempotent and HTML-safe.
 *  - Bengali letters are not math characters, so any Bengali word always ends a run.
 *  - A run is only wrapped when it has both an operand and an operator, so a bare number
 *    ("২০ দিন") stays ordinary text.
 *  - Prose that happens to contain a hyphen/digit (`COVID-19`) is rejected: multi-letter
 *    Latin words only count as math when the run also has an `=` or a sub/superscript.
 *  - Bengali digits inside a math run become ASCII digits — the same convention the PDF
 *    pipeline uses, because TeX math fonts have no Bengali glyphs.
 *
 * Function notation is normalised too, because plain `log_(5)(15625)` is not valid TeX:
 * `log` becomes the upright operator `\log`, and `_` / `^` get proper braces
 * (`log_(5)(15625)` -> `\log_{5}(15625)`). A run that is *only* a function call (no
 * operator) still counts as math, so `log_(১৫৬২৫)(৫)` is typeset instead of leaking a
 * literal underscore as plain text.
 */
private const val BENGALI_DIGITS = "০১২৩৪৫৬৭৮৯"
private const val ASCII_DIGITS = "0123456789"
private const val SUPER_SUB = "⁰¹²³⁴⁵⁶⁷⁸⁹ⁿ₀₁₂₃₄₅₆₇₈₉"
private const val SUBSCRIPT_CHARS = "₀₁₂₃₄₅₆₇₈₉"
private const val SUPERSCRIPT_CHARS = "⁰¹²³⁴⁵⁶⁷⁸⁹ⁿ"
private const val SUBSCRIPT_ASCII = "0123456789"
private const val SUPERSCRIPT_ASCII = "0123456789n"
private const val OPERATOR_CHARS = "=+-×÷/*^√<>≤≥≈°"
private const val LATIN_UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
private const val LATIN_LOWER = "abcdefghijklmnopqrstuvwxyz"

/** Characters that may appear inside a math candidate run. */
private const val MATH_RUN_CHARS =
    LATIN_UPPER + LATIN_LOWER + ASCII_DIGITS + BENGALI_DIGITS + " \t" + OPERATOR_CHARS +
        SUPER_SUB + "±_()[]{}.,:!−∩∪∈πθαβγδΣ∞½¼¾⅓⅔"

private const val TRAILING_TRIM = ".,;:!?=+-*/^<>"
private const val LEADING_TRIM = ",;:!?"

/**
 * Function names the renderer typesets upright. Everything it knows as an operator
 * (`command`) gets its own macro; the rest fall back to `\mathrm{name}`, which is also
 * supported, so an unknown name never leaks a raw `\command` into the rendered output.
 */
private val MATH_FUNCTIONS: Map<String, String> = buildMap {
    listOf(
        "sin", "cos", "tan", "cot", "sec", "csc",
        "arcsin", "arccos", "arctan", "sinh", "cosh", "tanh", "coth",
        "log", "ln", "lg", "exp", "sgn", "lcm"
    ).forEach { put(it, "\\$it") }
    listOf("cosec", "sech", "cosech", "lim", "max", "min", "gcd", "det", "mod", "deg")
        .forEach { put(it, "\\mathrm{$it}") }
}

/**
 * Function names followed by a script or an argument — `log_`, `sin(`, `ln^` and their
 * unicode forms (`log₂(৮)`, `log₁₀`). The renderer typesets the rest as italic letters,
 * so these are the runs that must reach it as real macros.
 */
private val FUNCTION_CALL = Regex(
    "(?<![A-Za-z])(" + MATH_FUNCTIONS.keys.sortedByDescending { it.length }.joinToString("|") +
        ")\\s*[_(^" + SUPER_SUB + "]"
)

/** A `_`/`^` that can actually be braced: followed by a group, an argument or a symbol. */
private val SCRIPT_START = Regex("[_^](?=[{(A-Za-z0-9\u09E6-\u09EF])")

/** Unicode characters that map 1:1 onto a LaTeX command. */
private val SINGLE_CHAR_LATEX: Map<Char, String> = mapOf(
    '×' to "\\times ", '÷' to "\\div ", '·' to "\\cdot ", '*' to "\\times ",
    '−' to "-",
    '≤' to "\\le ", '≥' to "\\ge ", '≈' to "\\approx ", '≠' to "\\ne ", '±' to "\\pm ",
    '∩' to "\\cap ", '∪' to "\\cup ", '∈' to "\\in ",
    'π' to "\\pi ", 'θ' to "\\theta ", 'α' to "\\alpha ", 'β' to "\\beta ",
    'γ' to "\\gamma ", 'δ' to "\\delta ", 'Σ' to "\\sum ", '∞' to "\\infty ",
    '°' to "^{\\circ}",
    '⁰' to "^{0}", '¹' to "^{1}", '²' to "^{2}", '³' to "^{3}", '⁴' to "^{4}",
    '⁵' to "^{5}", '⁶' to "^{6}", '⁷' to "^{7}", '⁸' to "^{8}", '⁹' to "^{9}",
    'ⁿ' to "^{n}",
    '₀' to "_{0}", '₁' to "_{1}", '₂' to "_{2}", '₃' to "_{3}", '₄' to "_{4}",
    '₅' to "_{5}", '₆' to "_{6}", '₇' to "_{7}", '₈' to "_{8}", '₉' to "_{9}",
    '½' to "\\frac{1}{2}", '¼' to "\\frac{1}{4}", '¾' to "\\frac{3}{4}",
    '⅓' to "\\frac{1}{3}", '⅔' to "\\frac{2}{3}",
    // Defensive: `%` would start a TeX comment and swallow the rest of the expression.
    '%' to "\\%"
)

/** `a / b` pairs worth turning into a stacked fraction (order matters). */
private val FRACTION_PATTERNS = listOf(
    Regex("""\(([^()]+)\)\s*/\s*\(([^()]+)\)"""),
    Regex("""\(([^()]+)\)\s*/\s*((?<![A-Za-z0-9.])[0-9]+(?:\.[0-9]+)?(?![0-9.])|(?<![A-Za-z])[A-Za-z](?![A-Za-z]))"""),
    Regex("""((?<![A-Za-z0-9.])[0-9]+(?:\.[0-9]+)?(?![0-9.])|(?<![A-Za-z])[A-Za-z](?![A-Za-z]))\s*/\s*\(([^()]+)\)"""),
    Regex("""((?<![A-Za-z0-9.])[0-9]+(?:\.[0-9]+)?(?![0-9.])|(?<![A-Za-z])[A-Za-z](?![A-Za-z]))\s*/\s*((?<![A-Za-z0-9.])[0-9]+(?:\.[0-9]+)?(?![0-9.])|(?<![A-Za-z])[A-Za-z](?![A-Za-z]))""")
)

/**
 * `log_c(b) ÷ log_c(a)` -> a stacked fraction. Only function operands are treated this
 * way: a plain `৭০ ÷ ২` stays an inline division, which reads better next to the working.
 */
private val FUNCTION_FRACTION = Regex(
    """(\\[A-Za-z]+(?:_\{[^{}]*\})?(?:\([^()]*\))?)\s*(?:/|\\div\s*)\s*(\\[A-Za-z]+(?:_\{[^{}]*\})?(?:\([^()]*\))?)"""
)

private val HTML_TAG = Regex("""</?[A-Za-z][A-Za-z0-9]*(?:\s[^<>]*)?/?>""")

/**
 * Rewrites plain-text arithmetic inside [text] as `$...$` LaTeX segments, leaving
 * Bengali prose, existing math and HTML markup untouched.
 *
 * ```
 * latexifyMath("লাভ = ৫০ - ৪০ = ১০ টাকা")
 *   -> "লাভ $= 50 - 40 = 10$ টাকা"
 * latexifyMath("সময় = (২৫০ × ৪) / ৫০ দিন")
 *   -> "সময় $= \frac{250 \times 4}{50}$ দিন"
 * ```
 */
fun latexifyMath(text: String): String {
    if (text.isEmpty()) return text
    if (text.none { it in MATH_RUN_CHARS }) return text

    val out = StringBuilder(text.length + 16)
    var i = 0
    while (i < text.length) {
        val c = text[i]
        when {
            c == '$' -> i = copyMathSpan(text, i, out)
            c == '<' -> {
                val tagEnd = htmlTagEnd(text, i)
                if (tagEnd != null) {
                    out.append(text, i, tagEnd)
                    i = tagEnd
                } else {
                    val end = mathRunEnd(text, i)
                    out.append(wrapRunIfMath(text.substring(i, end)))
                    i = end
                }
            }
            c in MATH_RUN_CHARS -> {
                val end = mathRunEnd(text, i)
                out.append(wrapRunIfMath(text.substring(i, end)))
                i = end
            }
            else -> {
                out.append(c)
                i++
            }
        }
    }
    return out.toString()
}

/**
 * Returns the inner LaTeX of [text] when it is exactly one inline math segment
 * (`"$x^2$"` -> `"x^2"`), otherwise null. Used to render formula lines as block math.
 */
fun unwrapSingleMathSegment(text: String): String? {
    val trimmed = text.trim()
    if (trimmed.length < 3 || !trimmed.startsWith("$") || !trimmed.endsWith("$")) return null
    val inner = trimmed.substring(1, trimmed.length - 1)
    if (inner.isEmpty() || inner.contains('$')) return null
    return inner
}

/** True when [text] is a single math expression once latexified (a "formula line"). */
fun isPureFormulaLine(text: String): Boolean = unwrapSingleMathSegment(latexifyMath(text)) != null

/**
 * Splits a solution step into an optional short label and its body, so the UI can show
 * a label chip (`সূত্র`, `হিসাব`, `লাভ`, …) above the working:
 *
 * ```
 * "সূত্র: M₁ × D₁ = M₂ × D₂"  ->  ("সূত্র", "M₁ × D₁ = M₂ × D₂")
 * "লাভ = ৫০ - ৪০ = ১০"        ->  ("লাভ", "= ৫০ - ৪০ = ১০")
 * "= ১৬.৬৬%"                  ->  (null, "= ১৬.৬৬%")
 * ```
 */
fun splitStepLabel(step: String): Pair<String?, String> {
    val colon = step.indexOf(':')
    if (colon in 1..24) {
        val label = step.substring(0, colon).trim()
        val body = step.substring(colon + 1).trim()
        if (label.isNotEmpty() && body.isNotEmpty() && label.length <= 20) {
            return label to body
        }
    }
    val eq = step.indexOf('=')
    if (eq in 1..30) {
        val label = step.substring(0, eq).trim()
        val body = step.substring(eq).trim()
        if (label.isNotEmpty() && label.length <= 24 && !label.contains(' ')) {
            return label to body
        }
    }
    return null to step
}

// ---------------------------------------------------------------------------
// internals
// ---------------------------------------------------------------------------

/** Copies a `$...$` / `$$...$$` span verbatim; returns the index after it. */
private fun copyMathSpan(text: String, start: Int, out: StringBuilder): Int {
    val doubleDelim = start + 1 < text.length && text[start + 1] == '$'
    val delim = if (doubleDelim) "$$" else "$"
    val contentStart = start + delim.length
    val close = text.indexOf(delim, contentStart)
    val end = if (close < 0) text.length else close + delim.length
    out.append(text, start, end)
    return end
}

/** End index of the HTML tag starting at [start], or null when it isn't a tag. */
private fun htmlTagEnd(text: String, start: Int): Int? {
    val match = HTML_TAG.find(text, start) ?: return null
    return if (match.range.first == start) match.range.last + 1 else null
}

/** End index of the maximal math-character run starting at [start] (stops at HTML tags). */
private fun mathRunEnd(text: String, start: Int): Int {
    var j = start
    while (j < text.length && text[j] in MATH_RUN_CHARS) {
        if (text[j] == '<' && htmlTagEnd(text, j) != null) break
        j++
    }
    return j
}

/**
 * Wraps a raw run in `$...$` when it looks like an expression; returns it unchanged
 * otherwise. Surrounding whitespace/punctuation stays outside the math.
 */
private fun wrapRunIfMath(raw: String): String {
    var start = 0
    var end = raw.length
    while (start < end && raw[start].isWhitespace()) start++
    while (end > start && raw[end - 1].isWhitespace()) end--
    if (start >= end) return raw

    val prefix = raw.substring(0, start)
    val suffix = raw.substring(end)
    var core = raw.substring(start, end)

    var tail = ""
    while (core.isNotEmpty() && core.last() in TRAILING_TRIM) {
        tail = core.last() + tail
        core = core.dropLast(1)
    }
    var head = ""
    while (core.isNotEmpty() && (core.first().isWhitespace() || core.first() in LEADING_TRIM)) {
        head += core.first()
        core = core.drop(1)
    }

    if (!looksLikeMath(core)) return raw
    return prefix + head + "$" + toLatexBody(core) + "$" + tail + suffix
}

/** Decides whether a trimmed run is worth typesetting. */
private fun looksLikeMath(core: String): Boolean {
    if (core.length < 2) return false
    val hasDigit = core.any { it in '0'..'9' || it in BENGALI_DIGITS }
    val hasSuperSub = core.any { it in SUPER_SUB }
    val hasOperator = core.any { it in OPERATOR_CHARS }
    // `log_(x)(y)` has no operator at all, yet it is unambiguously math.
    val hasFunctionCall = FUNCTION_CALL.containsMatchIn(core)
    val hasScript = SCRIPT_START.containsMatchIn(core)
    if (!hasOperator && !hasFunctionCall && !hasScript && !hasSuperSub) return false
    if (!hasDigit && !hasSuperSub && !hasScript && !hasSingleLetterToken(core) && !hasFunctionCall) {
        return false
    }

    // Unbalanced groups ("= ৫ + (" because a Bengali word follows) would break TeX parsing.
    if (!isBalanced(core)) return false

    val hasEquation = core.contains('=')
    // Word-shaped runs ("COVID-19", "well-known") are prose, not math — unless an
    // equation sign, a script or a function call make the intent unambiguous. Function
    // names do not count as prose words: "sin ৩০°" is math, "sin values" is not.
    val clearlyMath = hasEquation || hasSuperSub || hasScript || hasFunctionCall
    val hasProseWord = hasLongNonFunctionWord(core)
    if (!clearlyMath && hasProseWord) return false
    if (hasDigit && !clearlyMath && hasProseWord) return false
    return true
}

/** True when every bracket/brace in [core] is balanced (needed for valid TeX). */
private fun isBalanced(core: String): Boolean {
    val open = ArrayDeque<Char>()
    for (c in core) {
        when (c) {
            '(', '[', '{' -> open.addLast(c)
            ')', ']', '}' -> {
                val expected = when (c) {
                    ')' -> '('
                    ']' -> '['
                    else -> '{'
                }
                if (open.isEmpty() || open.removeLast() != expected) return false
            }
        }
    }
    return open.isEmpty()
}

private fun hasSingleLetterToken(core: String): Boolean =
    letterTokens(core).any { it.length == 1 }

private fun hasLongWordToken(core: String): Boolean =
    letterTokens(core).any { it.length >= 3 }

/** A word-shaped token that is not a known function name (i.e. likely Bengali-side prose). */
private fun hasLongNonFunctionWord(core: String): Boolean =
    letterTokens(core).any { it.length >= 3 && it.lowercase() !in MATH_FUNCTIONS }

/** Maximal runs of Latin letters inside [core]. */
private fun letterTokens(core: String): List<String> {
    val tokens = mutableListOf<String>()
    val current = StringBuilder()
    for (c in core) {
        if (c in LATIN_UPPER || c in LATIN_LOWER) {
            current.append(c)
        } else if (current.isNotEmpty()) {
            tokens.add(current.toString())
            current.clear()
        }
    }
    if (current.isNotEmpty()) tokens.add(current.toString())
    return tokens
}

/** Converts a math run body to LaTeX (Bengali digits -> ASCII, symbols -> commands). */
private fun toLatexBody(core: String): String {
    val out = StringBuilder(core.length + 8)
    var i = 0
    while (i < core.length) {
        val c = core[i]
        when {
            c in BENGALI_DIGITS -> {
                out.append(ASCII_DIGITS[BENGALI_DIGITS.indexOf(c)])
                i++
            }
            c in LATIN_UPPER || c in LATIN_LOWER -> {
                var k = i
                while (k < core.length && (core[k] in LATIN_UPPER || core[k] in LATIN_LOWER)) k++
                val word = core.substring(i, k)
                val command = MATH_FUNCTIONS[word.lowercase()]
                if (command == null) {
                    out.append(word)
                } else {
                    out.append(command)
                    // "\logx" would read as one unknown macro, so keep the letters apart.
                    if (k < core.length && (core[k] in LATIN_UPPER || core[k] in LATIN_LOWER)) {
                        out.append(' ')
                    }
                }
                i = k
            }
            c == '_' || c == '^' -> i = appendScript(core, i, out)
            // `log₁₀` must become `\log_{10}`, not `\log_{1}_{0}` (a TeX double subscript).
            c in SUBSCRIPT_CHARS -> {
                var k = i
                val digits = StringBuilder()
                while (k < core.length && core[k] in SUBSCRIPT_CHARS) {
                    digits.append(SUBSCRIPT_ASCII[SUBSCRIPT_CHARS.indexOf(core[k])])
                    k++
                }
                out.append("_{").append(digits).append('}')
                i = k
            }
            c in SUPERSCRIPT_CHARS -> {
                var k = i
                val digits = StringBuilder()
                while (k < core.length && core[k] in SUPERSCRIPT_CHARS) {
                    digits.append(SUPERSCRIPT_ASCII[SUPERSCRIPT_CHARS.indexOf(core[k])])
                    k++
                }
                out.append("^{").append(digits).append('}')
                i = k
            }
            c == '√' -> {
                val argStart = i + 1
                var j = argStart
                while (j < core.length && core[j] == ' ') j++
                if (j >= core.length) {
                    out.append("\\surd ")
                    i = j
                } else if (core[j] == '(') {
                    var depth = 0
                    var k = j
                    while (k < core.length) {
                        if (core[k] == '(') depth++
                        if (core[k] == ')') {
                            depth--
                            if (depth == 0) break
                        }
                        k++
                    }
                    val inner = core.substring(j + 1, k.coerceAtMost(core.length))
                    out.append("\\sqrt{").append(toLatexBody(inner)).append('}')
                    i = (k + 1).coerceAtMost(core.length)
                } else {
                    var k = j
                    while (k < core.length && (core[k].isLetterOrDigit() || core[k] == '.')) k++
                    out.append("\\sqrt{").append(toLatexBody(core.substring(j, k))).append('}')
                    i = k
                }
            }
            else -> {
                out.append(SINGLE_CHAR_LATEX[c] ?: c.toString())
                i++
            }
        }
    }
    // Unicode operators carry their own spacing ("২৫০ × ৪" -> "250 \times  4"), and the
    // source text already has spaces around them — collapse the duplicates.
    val body = out.toString().replace(Regex(" {2,}"), " ")
    return convertSimpleFractions(mergeAdjacentScripts(body))
}

/**
 * Collapses two neighbouring script groups of the same kind into one: `_{1}_{0}` ->
 * `_{10}`, `x^{2}^{3}` -> `x^{23}`. Backstop for any input shape that would otherwise
 * produce a double subscript (which TeX refuses to parse).
 */
private val ADJACENT_SCRIPTS = Regex("""([_^])\{([^{}]*)\}\1\{([^{}]*)\}""")

private fun mergeAdjacentScripts(body: String): String {
    var out = body
    repeat(3) {
        val merged = ADJACENT_SCRIPTS.replace(out) { match ->
            match.groupValues[1] + "{" + match.groupValues[2] + match.groupValues[3] + "}"
        }
        if (merged == out) return out
        out = merged
    }
    return out
}

/**
 * Emits a properly braced script: `_5` -> `_{5}`, `_(১৫৬২৫)` -> `_{15625}`, a `^{2}` that
 * is already braced is copied as it is, and a marker that cannot be braced (`___` in a
 * fill-in-the-blank) is passed through untouched.
 *
 * Returns the index to continue from.
 */
private fun appendScript(core: String, markerIndex: Int, out: StringBuilder): Int {
    val marker = core[markerIndex]
    var j = markerIndex + 1
    if (j >= core.length) {
        out.append(marker)
        return j
    }
    when (val next = core[j]) {
        '{' -> {
            // Already braced: copy the balanced group verbatim.
            var depth = 0
            var k = j
            while (k < core.length) {
                if (core[k] == '{') depth++
                if (core[k] == '}') {
                    depth--
                    if (depth == 0) {
                        k++
                        break
                    }
                }
                k++
            }
            out.append(marker).append(core, j, k)
            j = k
        }
        '(' -> {
            var depth = 0
            var k = j
            while (k < core.length) {
                if (core[k] == '(') depth++
                if (core[k] == ')') {
                    depth--
                    if (depth == 0) break
                }
                k++
            }
            val inner = core.substring(j + 1, k.coerceAtMost(core.length))
            out.append(marker).append('{').append(toLatexBody(inner)).append('}')
            j = (k + 1).coerceAtMost(core.length)
        }
        else -> {
            val isSymbol = next in ASCII_DIGITS || next in BENGALI_DIGITS ||
                next in LATIN_UPPER || next in LATIN_LOWER
            if (isSymbol) {
                var k = j
                while (k < core.length && (core[k] in ASCII_DIGITS || core[k] in BENGALI_DIGITS ||
                            core[k] in LATIN_UPPER || core[k] in LATIN_LOWER)
                ) k++
                out.append(marker).append('{').append(toLatexBody(core.substring(j, k))).append('}')
                j = k
            } else {
                out.append(marker)
            }
        }
    }
    return j
}

/** Rewrites simple `a / b` pairs as stacked `\frac{a}{b}` (bounded passes). */
private fun convertSimpleFractions(body: String): String {
    // `÷` has already become `\div` by this point, so look for both spellings.
    if ('/' !in body && '÷' !in body && !body.contains("\\div")) return body
    var out = FUNCTION_FRACTION.replace(body) { match ->
        "\\frac{${match.groupValues[1]}}{${match.groupValues[2]}}"
    }
    repeat(3) {
        for (pattern in FRACTION_PATTERNS) {
            out = pattern.replace(out) { match ->
                "\\frac{${match.groupValues[1]}}{${match.groupValues[2]}}"
            }
        }
    }
    return out
}
