package isr.offlineproject.bcsguru

import isr.offlineproject.bcsguru.utils.PdfHtmlGenerator
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifies the PDF generator's math-safe pipeline: Bengali text must never be
 * handed to MathJax (its TeX fonts have no Bengali glyphs — Bengali inside
 * $...$ renders blank/broken). Covers the real question-bank patterns found in
 * bcs_guru_seeded.db.
 */
class PdfHtmlGeneratorMathTest {

    private fun mathChunks(html: String): List<String> {
        val chunks = mutableListOf<String>()
        var i = 0
        while (i < html.length) {
            if (html[i] == '$') {
                val j = html.indexOf('$', i + 1)
                if (j > i) {
                    chunks.add(html.substring(i + 1, j))
                    i = j + 1
                    continue
                }
            }
            i++
        }
        return chunks
    }

    private fun hasBengali(s: String): Boolean = s.any { it in '\u0980'..'\u09FF' }

    private fun assertNoBengaliInMath(html: String) {
        val bad = mathChunks(html).filter { hasBengali(it) }
        assertTrue(
            "MathJax would receive Bengali in: $html (chunks: $bad)",
            bad.isEmpty()
        )
    }

    @Test
    fun `bengali text inside text group is pulled out of math`() {
        // Defensive variant: content that genuinely uses bare { } set-builder
        // braces (no \\{ escapes). The leftover math pieces are unbalanced, so
        // the segment falls back to textify — which must keep the top-level
        // braces AND the Bengali.
        val input = "\$A={x: x \\text{ হল 6 এর গুণনীয়ক}}$, \$B={x: x \\text{ হল 9 এর গুণনীয়ক}}$ হলে, \$A \\cap B$ কী?"
        val html = PdfHtmlGenerator.mathSafeHtml(input)
        assertNoBengaliInMath(html)
        assertTrue(html.contains("A={x: x"))
        assertTrue(html.contains("হল 6 এর গুণনীয়ক}"))
        assertTrue(html.contains("হল 9 এর গুণনীয়ক}"))
        assertTrue(html.contains("\$A \\cap B$"))
    }

    @Test
    fun `bengali digits inside math become ascii`() {
        assertTrue(
            PdfHtmlGenerator.mathSafeHtml("\$n = ১.৫\$") == "\$n = 1.5\$"
        )
        assertTrue(
            PdfHtmlGenerator.mathSafeHtml("\$\\frac{১}{f} = \\frac{১}{v} + \\frac{১}{u}\$") ==
                "\$\\frac{1}{f} = \\frac{1}{v} + \\frac{1}{u}\$"
        )
        assertNoBengaliInMath(PdfHtmlGenerator.mathSafeHtml("\$P = \\frac{১০০}{f}\$"))
    }

    @Test
    fun `bare bengali in frac falls back to css fraction`() {
        val html = PdfHtmlGenerator.mathSafeHtml("\$\\eta = \\frac{পাওয়ার আউটপুট}{পাওয়ার ইনপুট}\$")
        assertNoBengaliInMath(html)
        assertTrue(html.contains("class=\"pdf-frac\""))
        assertTrue(html.contains("পাওয়ার আউটপুট"))
        assertTrue(html.contains("পাওয়ার ইনপুট"))
        assertTrue(html.contains("η"))
    }

    @Test
    fun `bengali inside sqrt falls back to overlined root`() {
        val html = PdfHtmlGenerator.mathSafeHtml("\$\\sqrt{মুচ্} + ক্তি\$")
        assertNoBengaliInMath(html)
        assertTrue(html.contains("√<span class=\"pdf-sqrt\">মুচ্</span>"))
        assertTrue(html.contains("ক্তি"))
    }

    @Test
    fun `text group without bengali stays in math`() {
        val html = PdfHtmlGenerator.mathSafeHtml("\$\\sin i / \\sin r = \\text{ধ্রুবক}\$")
        assertNoBengaliInMath(html)
        assertTrue(html.contains("\$\\sin i / \\sin r = \$"))
        assertTrue(html.contains("<span>ধ্রুবক</span>"))
    }

    @Test
    fun `nested text groups inside frac fall back whole segment`() {
        val html = PdfHtmlGenerator.mathSafeHtml(
            "\$\\eta = \\frac{\\text{আউটপুট ক্ষমতা}}{\\text{ইনপুট ক্ষমতা}} \\times 100\\%\$"
        )
        assertNoBengaliInMath(html)
        assertTrue(html.contains("class=\"pdf-frac\""))
        assertTrue(html.contains("×"))
        assertTrue(html.contains("100%"))
        assertTrue(html.contains("আউটপুট ক্ষমতা"))
    }

    @Test
    fun `chemical equation with bengali label becomes subscripts`() {
        val html = PdfHtmlGenerator.mathSafeHtml("\${সূর্যালোক} C_6H_{12}O_6 + 6O_2 + 6H_2O\$")
        assertNoBengaliInMath(html)
        assertTrue(html.contains("সূর্যালোক"))
        assertTrue(html.contains("C<sub>6</sub>H<sub>12</sub>O<sub>6</sub>"))
        assertTrue(html.contains("6O<sub>2</sub>"))
    }

    @Test
    fun `pure math without bengali is unchanged`() {
        val input = "\$x^2 + y^2 = r^2\$"
        assertTrue(PdfHtmlGenerator.mathSafeHtml(input) == input)
    }

    @Test
    fun `plain text passes through untouched`() {
        val input = "মাইক্রো (µ) উপসর্গের গুণনীয়ক কত?"
        assertTrue(PdfHtmlGenerator.mathSafeHtml(input) == input)
    }

    @Test
    fun `square root of bengali dimensions`() {
        val html = PdfHtmlGenerator.mathSafeHtml("\$\\sqrt{দৈর্ঘ্য^2+প্রস্থ^2} = \\sqrt{8^2+6^2}=\\sqrt{100}=10\$")
        assertNoBengaliInMath(html)
        assertTrue(html.contains("দৈর্ঘ্য<sup>2</sup>"))
        assertTrue(html.contains("√<span class=\"pdf-sqrt\">100</span>"))
        assertTrue(html.contains("=10"))
    }

    @Test
    fun `html tags in plain text are preserved`() {
        val input = "সঠিক উত্তরটি <u>নির্বাচন</u> করুন"
        assertTrue(PdfHtmlGenerator.mathSafeHtml(input) == input)
    }
    @Test
    fun `escaped set-builder braces survive text-group extraction`() {
        // Production input: unescapeOverEscapes now keeps \{ \} escaped, so
        // mathSafeHtml sees them verbatim. The \text group would otherwise
        // swallow the set-builder's closing \} (it is the only "}" left) — the
        // extractor must detach it and re-emit it as its own math piece, letting
        // MathJax render "A={x: x ... }" with both braces intact.
        val input = "\$A=\\{x: x \\text{ হল 6 এর গুণনীয়ক\\}$, \$B=\\{x: x \\text{ হল 9 এর গুণনীয়ক\\}$ হলে, \$A \\cap B$ কী?"
        val html = PdfHtmlGenerator.mathSafeHtml(input)
        assertNoBengaliInMath(html)
        // Math chunks keep the escaped braces for MathJax to print literally…
        assertTrue(html.contains("A=\\{x: x $"))
        assertTrue(html.contains("$\\}$"))
        // …and the Bengali sits between them as plain HTML.
        assertTrue(html.contains("<span> হল 6 এর গুণনীয়ক</span>"))
        assertTrue(html.contains("<span> হল 9 এর গুণনীয়ক</span>"))
        assertTrue(html.contains("\$A \\cap B$"))
    }

    // ── Macros MathJax's tex-svg.js has no definition for ─────────────────────

    @Test
    fun `undefined cosec macro is rewritten before mathjax sees it`() {
        // Real bank rows: "$\cosec^2\theta - \cot^2\theta$ = ?" and
        // "$\sin\theta \times \cosec\theta$ = ?". The loaded bundle defines \csc
        // but not \cosec, so MathJax's noundefined package printed the macro name
        // in red placeholder text on the exported paper.
        val html = PdfHtmlGenerator.mathSafeHtml("\$\\cosec^2\\theta - \\cot^2\\theta\$")
        assertNoBengaliInMath(html)
        assertTrue(html, html.contains("\$\\operatorname{cosec}^2\\theta - \\cot^2\\theta\$"))
        assertFalse(html, html.contains("\\cosec"))

        // Same row's explanation: the span is ASCII, the trailing “।” is plain text.
        val explanation = PdfHtmlGenerator.mathSafeHtml(
            "\$\\sin\\theta \\times \\cosec\\theta = \\sin\\theta \\times \\frac{1}{\\sin\\theta} = 1\$।"
        )
        assertFalse(explanation, explanation.contains("\\cosec"))
        assertTrue(explanation, explanation.contains("\\operatorname{cosec}\\theta"))
        assertTrue(explanation, explanation.endsWith("= 1\$।"))
    }

    @Test
    fun `cosec is rewritten in math pieces split around a bengali text group`() {
        val html = PdfHtmlGenerator.mathSafeHtml("\$\\cosec \\theta = 2, \\text{যেখানে } \\theta \\neq 0\$")
        assertNoBengaliInMath(html)
        assertTrue(html, html.contains("\\operatorname{cosec}"))
        assertFalse(html, html.contains("\\cosec"))
        assertTrue(html, html.contains("<span>যেখানে </span>"))
    }

    @Test
    fun `already safe spellings and longer commands are left alone`() {
        // Rows that already spell it \text{cosec} render fine — don't double-rewrite…
        val textCosec = "\$\\text{cosec}\\theta = 1\$"
        assertTrue(PdfHtmlGenerator.mathSafeHtml(textCosec) == textCosec)
        // …and a longer command that merely starts with the same letters is not the macro.
        assertTrue(PdfHtmlGenerator.mathSafeHtml("\$\\cosecx\$") == "\$\\cosecx\$")
        // Outside math delimiters nothing is rewritten at all.
        val prose = "\\cosec শব্দটি লেখা আছে"
        assertTrue(PdfHtmlGenerator.mathSafeHtml(prose) == prose)
    }

    @Test
    fun `css fallback for bengali math keeps cosec readable`() {
        // Spans that fall back to textifyLatex never reach MathJax, so the macro
        // must keep its original spelling there and print as the word "cosec".
        val html = PdfHtmlGenerator.mathSafeHtml("\$\\cosec \\frac{কাজ}{তাপ}\$")
        assertNoBengaliInMath(html)
        assertTrue(html, html.contains("cosec"))
        assertFalse(html, html.contains("operatorname"))
        assertTrue(html, html.contains("class=\"pdf-frac\""))
        assertTrue(html, html.contains("কাজ"))
    }

}
