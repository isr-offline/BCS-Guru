package isr.offlineproject.bcsguru

import isr.offlineproject.bcsguru.utils.MathPracticeEngine
import isr.offlineproject.bcsguru.utils.isPureFormulaLine
import isr.offlineproject.bcsguru.utils.latexifyMath
import isr.offlineproject.bcsguru.utils.splitStepLabel
import isr.offlineproject.bcsguru.utils.unwrapSingleMathSegment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Covers the display-time LaTeX upgrade used by the math shortcuts / practice screens
 * (`latexifyMath`) and the solution-step helpers the UI builds on.
 *
 * Central invariants:
 *  1. Arithmetic runs become `$...$` LaTeX with proper commands (`\times`, `\frac`, `^{2}`,
 *     `_{1}`) and ASCII digits — TeX math fonts have no Bengali glyphs.
 *  2. Bengali prose, bare numbers, HTML tags and existing `$...$` math are never touched.
 *  3. The transform is idempotent.
 */
class MathLatexFormatterTest {

    // ------------------------------------------------------------------
    // the happy path — generated content actually gets typeset
    // ------------------------------------------------------------------

    @Test
    fun `bangla label plus arithmetic becomes math`() {
        assertEquals(
            "লাভ $= 50 - 40 = 10$ টাকা",
            latexifyMath("লাভ = ৫০ - ৪০ = ১০ টাকা")
        )
    }

    @Test
    fun `division becomes a stacked fraction`() {
        assertEquals(
            "সময় $= \\frac{250 \\times 4}{50}$ দিন",
            latexifyMath("সময় = (২৫০ × ৪) / ৫০ দিন")
        )
    }

    @Test
    fun `exponents and bengali digits become latex`() {
        assertEquals(
            "$(2x + 3y)^{2} = 4x^{2} + 12xy + 9y^{2}$",
            latexifyMath("(২x + ৩y)² = ৪x² + ১২xy + ৯y²")
        )
    }

    @Test
    fun `times sign becomes a latex command`() {
        assertEquals(
            "কাজ $= 12 \\times 5$",
            latexifyMath("কাজ = ১২ × ৫")
        )
    }

    @Test
    fun `unicode subscripts become latex subscripts`() {
        assertEquals(
            "সূত্র: \$M_{1} \\times D_{1} = M_{2} \\times D_{2}\$",
            latexifyMath("সূত্র: M₁ × D₁ = M₂ × D₂")
        )
    }

    @Test
    fun `root signs become sqrt`() {
        assertEquals("$\\sqrt{144}$", latexifyMath("√(১৪৪)"))
    }

    @Test
    fun `simple variable division becomes a fraction`() {
        assertEquals("$\\frac{a}{b}$", latexifyMath("a / b"))
    }

    // ------------------------------------------------------------------
    // function notation (log, ln, sin, …)
    // ------------------------------------------------------------------

    @Test
    fun `log questions render with an upright operator and a braced base`() {
        // The shape the practice engine generates: `log_(৫)(১৫৬২৫) = ৬ হলে, log_(১৫৬২৫)(৫) …`.
        assertEquals(
            "$\\log_{5}(15625) = 6$ হলে, $\\log_{15625}(5)$ এর মান কত?",
            latexifyMath("log_(৫)(১৫৬২৫) = ৬ হলে, log_(১৫৬২৫)(৫) এর মান কত?")
        )
    }

    @Test
    fun `a bare function call is typeset even without an operator`() {
        // No `=`, no arithmetic — but `log_(৩২)(২)` is unmistakably math.
        assertEquals("মান $\\log_{32}(2)$ কত?", latexifyMath("মান log_(৩২)(২) কত?"))
    }

    @Test
    fun `function subscripts and powers become real latex`() {
        assertEquals(
            "$\\log_{a}(m^{n}) = n \\times \\log_{a}(m)$",
            latexifyMath("log_a(m^n) = n × log_a(m)")
        )
    }

    @Test
    fun `trig functions are typeset upright`() {
        assertEquals(
            "$\\sin^{2}\\theta + \\cos^{2}\\theta = 1$",
            latexifyMath("sin²θ + cos²θ = ১")
        )
        assertEquals("$\\sin 30^{\\circ}$", latexifyMath("sin ৩০°"))
    }

    @Test
    fun `base ten logs keep their digits`() {
        assertEquals(
            "$\\log_{15625}(5) = \\frac{1}{6}$",
            latexifyMath("log_(১৫৬২৫)(৫) = ১ / ৬")
        )
    }

    @Test
    fun `unicode logarithms from the shortcut data are typeset`() {
        // These are the shapes shipped in `math_shortcuts.json` (MS037 / MS108).
        assertEquals("$\\log_{2}(8)$ এর মান কত?", latexifyMath("log₂(৮) এর মান কত?"))
        assertEquals("$\\log_{10}(2) \\approx 0.3010$", latexifyMath("log₁₀(২) ≈ ০.৩০১০"))
        assertEquals("$\\log_{a}(m^{n}) = n \\times \\log_{a}(m)$", latexifyMath("log_a(m^n) = n × log_a(m)"))
    }

    @Test
    fun `logarithm division becomes a stacked fraction`() {
        // The base-change rule: `log_c(b) ÷ log_c(a)` is a fraction, not an inline ÷.
        assertEquals(
            "$\\log_{2}(8) = \\frac{\\log_{10}(8)}{\\log_{10}(2)}$",
            latexifyMath("log₂(৮) = log₁₀(৮) ÷ log₁₀(২)")
        )
    }

    @Test
    fun `multi digit scripts merge into a single group`() {
        // `log₁₀` must not become `\log_{1}_{0}` — TeX rejects a double subscript.
        assertEquals("$\\log_{10}(2)$", latexifyMath("log₁₀(২)"))
        assertEquals("\$M_{10} \\times D_{2}\$", latexifyMath("M₁₀ × D₂"))
        assertEquals("\$x^{23}\$", latexifyMath("x²³"))
    }

    @Test
    fun `blank fills keep their underscores`() {
        assertEquals("উত্তর: ___", latexifyMath("উত্তর: ___"))
        assertEquals("ফাঁকা ___ পূরণ করুন", latexifyMath("ফাঁকা ___ পূরণ করুন"))
    }

    // ------------------------------------------------------------------
    // things that must stay untouched
    // ------------------------------------------------------------------

    @Test
    fun `bare numbers stay ordinary text`() {
        val text = "একটি কাজ ২০ দিনে শেষ হয়"
        assertEquals(text, latexifyMath(text))
    }

    @Test
    fun `percentages stay bangla text`() {
        val text = "হার ১৬.৬৬%"
        assertEquals(text, latexifyMath(text))
    }

    @Test
    fun `plain bangla prose is untouched`() {
        val text = "চিনির মূল্য ২০% বৃদ্ধি পেল। বাজেট ঠিক রাখতে ব্যবহার কত কমাতে হবে?"
        assertEquals(text, latexifyMath(text))
    }

    @Test
    fun `existing latex is preserved verbatim`() {
        val text = "মান \$x^2 + y^2 = r^2\$ নির্ণয় করুন"
        assertEquals(text, latexifyMath(text))
    }

    @Test
    fun `html tags survive and inner text is upgraded`() {
        assertEquals(
            "<b>লাভ</b> $= 50 - 40 = 10$",
            latexifyMath("<b>লাভ</b> = ৫০ - ৪০ = ১০")
        )
    }

    @Test
    fun `hyphenated prose is not treated as math`() {
        assertEquals("COVID-19 সম্পর্কে", latexifyMath("COVID-19 সম্পর্কে"))
    }

    @Test
    fun `unbalanced groups are left as text`() {
        val text = "যোগফল = ৫ + (মোট"
        assertEquals(text, latexifyMath(text))
    }

    @Test
    fun `blank fills are left as text`() {
        val text = "উত্তর: ___"
        assertEquals(text, latexifyMath(text))
    }

    @Test
    fun `transform is idempotent`() {
        val once = latexifyMath("লাভ = ৫০ - ৪০ = ১০ টাকা")
        assertEquals(once, latexifyMath(once))
    }

    // ------------------------------------------------------------------
    // helpers used by the solution-step UI
    // ------------------------------------------------------------------

    @Test
    fun `single math segment detection`() {
        assertEquals("x^{2}", unwrapSingleMathSegment("\$x^{2}\$"))
        assertNull(unwrapSingleMathSegment("লাভ $= 10$"))
        assertNull(unwrapSingleMathSegment("plain"))
        assertTrue(isPureFormulaLine("= ২৫০ / ৫০"))
        assertFalse(isPureFormulaLine("সময় = ২৫০ / ৫০ দিন"))
    }

    @Test
    fun `step labels are split off when they read as labels`() {
        assertEquals("সূত্র" to "M₁ × D₁ = M₂ × D₂", splitStepLabel("সূত্র: M₁ × D₁ = M₂ × D₂"))
        assertEquals("লাভ" to "= ৫০ - ৪০ = ১০", splitStepLabel("লাভ = ৫০ - ৪০ = ১০"))
        assertEquals(null to "= ১৬.৬৬%", splitStepLabel("= ১৬.৬৬%"))
        assertEquals(
            null to "একটি কাজ ২০ দিনে শেষ হয়",
            splitStepLabel("একটি কাজ ২০ দিনে শেষ হয়")
        )
    }

    // ------------------------------------------------------------------
    // invariants against real generated content
    // ------------------------------------------------------------------

    /** TeX fonts have no Bengali glyphs: no Bengali character may reach a math segment. */
    @Test
    fun `no generated problem leaks bengali into a math segment`() {
        var problems = 0
        for (id in 1..128) {
            val shortcutId = "MS" + id.toString().padStart(3, '0')
            for (seed in 0..2) {
                val problem = MathPracticeEngine.generateById(shortcutId, seed = seed) ?: continue
                problems++
                val texts = buildList {
                    add(problem.question)
                    addAll(problem.steps)
                    add(problem.answer)
                    problem.answerHint?.let { add(it) }
                }
                texts.forEach { text ->
                    val leaked = mathSegmentsOf(latexifyMath(text)).filter { it.any(::isBengaliChar) }
                    assertTrue(
                        "$shortcutId (seed $seed) leaked Bengali into math: $leaked",
                        leaked.isEmpty()
                    )
                }
            }
        }
        assertTrue("expected generated problems", problems > 300)
    }

    /**
     * Function notation must never leak into a math segment half-converted: a bare `log`
     * renders as three italic letters, and a bare `_`/`^` breaks TeX parsing.
     */
    @Test
    fun `generated math never leaves a function or a script marker bare`() {
        // A known function name that is not preceded by a backslash (its macro) or an
        // opening brace (inside `\mathrm{...}`) is being rendered as italic letters.
        val bareFunction = Regex("(?<![\\\\A-Za-z{])(log|ln|sin|cos|tan|cot|sec|csc|lcm|exp|gcd|det)\\b")
        val bareScript = Regex("[_^](?!\\{)")
        val failures = mutableListOf<String>()
        for (id in 1..128) {
            val shortcutId = "MS" + id.toString().padStart(3, '0')
            for (seed in 0..2) {
                val problem = MathPracticeEngine.generateById(shortcutId, seed = seed) ?: continue
                val texts = listOf(problem.question) + problem.steps + problem.answer
                texts.forEach { text ->
                    mathSegmentsOf(latexifyMath(text)).forEach { segment ->
                        bareFunction.find(segment)?.let { failures.add("$shortcutId '$segment' -> ${it.value}") }
                        bareScript.find(segment)?.let { failures.add("$shortcutId script '$segment'") }
                    }
                }
            }
        }
        assertTrue("bare function/script in math: ${failures.distinct().take(8)}", failures.isEmpty())
    }

    /** Every `$...$` segment produced from generated content must be group-balanced. */
    @Test
    fun `generated math segments are group balanced`() {
        for (id in 1..128) {
            val shortcutId = "MS" + id.toString().padStart(3, '0')
            val problem = MathPracticeEngine.generateById(shortcutId, seed = 1) ?: continue
            (listOf(problem.question, problem.answer) + problem.steps).forEach { text ->
                mathSegmentsOf(latexifyMath(text)).forEach { segment ->
                    assertTrue("$shortcutId unbalanced: $segment", isGroupBalanced(segment))
                }
            }
        }
    }

}
