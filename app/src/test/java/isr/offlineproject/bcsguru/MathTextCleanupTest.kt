package isr.offlineproject.bcsguru

import isr.offlineproject.bcsguru.ui.components.cleanupMathContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Regression tests for the in-app LaTeX cleanup (`MathTextRenderer.kt`), which
 * folds stored question-bank LaTeX onto the command set the bundled Compose
 * renderer (`io.github.huarangmeng`) understands.
 *
 * The real-world rows behind these cases live in `bcs_guru_seeded.db`:
 * `$30^\circ$` (ntrca_e096e97ac8f7) used to render as "30∘irc",
 * `\dots` (bcs_50_93) printed the literal word "dots", and `S_\infty` /
 * `m_\mathrm{max}` lost their scripts to the old one-character brace rule.
 */
class MathTextCleanupTest {

    @Test
    fun `command exponent is braced as a whole`() {
        // The old rule wrapped only the backslash of `^\circ`, producing
        // `30^{\}circ` — a broken exponent plus the letters "irc".
        assertEquals("30^{\\circ}", cleanupMathContent("30^\\circ"))
        assertEquals("60^{\\circ}", cleanupMathContent("60^\\circ"))
        assertEquals("x^{\\alpha}", cleanupMathContent("x^\\alpha"))
        assertFalse(cleanupMathContent("30^\\circ").contains("^{\\}"))
    }

    @Test
    fun `command subscript is braced as a whole`() {
        assertEquals("S_{\\infty}", cleanupMathContent("S_\\infty"))
        assertEquals("x_{\\theta}", cleanupMathContent("x_\\theta"))
    }

    @Test
    fun `command with brace argument keeps its argument inside the script`() {
        assertEquals("m_{\\mathrm{max}}", cleanupMathContent("m_\\mathrm{max}"))
        assertEquals("v^{\\frac{1}{2}}", cleanupMathContent("v^\\frac{1}{2}"))
    }

    @Test
    fun `bare characters are braced singly so exponents stay short`() {
        assertEquals("x^{2}+y^{2}", cleanupMathContent("x^2+y^2"))
        assertEquals("x_{1}", cleanupMathContent("x_1"))
        assertEquals("10^{9}", cleanupMathContent("10^9"))
    }

    @Test
    fun `already braced scripts are left alone`() {
        assertEquals("x^{2}", cleanupMathContent("x^{2}"))
        assertEquals("10^{-7}", cleanupMathContent("10^{-7}"))
        assertEquals("6^{2}", cleanupMathContent("6^{2}"))
    }

    @Test
    fun `dots between operators becomes cdots`() {
        val cleaned = cleanupMathContent("3 + \\frac{3}{2} + \\frac{3}{4} + \\dots \\frac{3}{64}")
        assertTrue(cleaned, cleaned.contains("\\cdots"))
        assertFalse(cleaned, cleaned.contains("\\dots"))
        // The bundled parser printed the bare command name; make sure no
        // standalone "dots" word survives (it is a substring of "cdots").
        assertFalse(cleaned, Regex("(?<![A-Za-z])dots(?![A-Za-z])").containsMatchIn(cleaned))
    }

    @Test
    fun `dots after a comma becomes ldots`() {
        assertEquals("(3,4,5,\\ldots)", cleanupMathContent("(3,4,5,\\dots)"))
    }

    @Test
    fun `longer commands starting with dots are untouched`() {
        // Negative lookahead must not swallow amsmath's \dotsc / \dotsi.
        assertEquals("\\dotsc", cleanupMathContent("\\dotsc"))
    }

    @Test
    fun `commands without an in-app rule are aliased`() {
        assertEquals("\u25B3 ABC", cleanupMathContent("\\triangle ABC"))
        assertEquals("\\phi^{\u2020}\\phi", cleanupMathContent("\\phi^\\dagger\\phi"))
        assertEquals("\\mathrm{cosec} \\theta", cleanupMathContent("\\cosec \\theta"))
    }

    @Test
    fun `aliased command in a script keeps its braces`() {
        assertEquals("x_{\\mathrm{cosec}}", cleanupMathContent("x_\\cosec"))
    }

    @Test
    fun `over-escaped content still collapses`() {
        assertEquals("\\frac{1}{2}", cleanupMathContent("\\\\frac{1}{2}"))
        assertEquals("\\times", cleanupMathContent("\\\\\\times"))
        assertEquals("x^{2}", cleanupMathContent("x\\\\^2"))
    }

    @Test
    fun `over-escaped db options collapse before bracing`() {
        // bcs_50_96 options are stored with depth-2 escapes: ["$\\frac{\\pi}{6}$", …]
        assertEquals("\\frac{\\pi}{6}", cleanupMathContent("\\\\frac{\\\\pi}{6}"))
    }

    @Test
    fun `literal curly second brackets and set braces render via left-right delimiters`() {
        assertEquals(
            "a - \\left\\{a^{-1} + (b^{-1} - a^{-1})\\right\\}^{-1}",
            cleanupMathContent("a - \\{a^{-1} + (b^{-1} - a^{-1})\\}^{-1}")
        )
        assertEquals(
            "U = \\left\\{1, 2, 3, 4, 5, 6\\right\\}",
            cleanupMathContent("U = \\{1, 2, 3, 4, 5, 6\\}")
        )
    }

    @Test
    fun `already sized curly braces remain untouched and unmatched braces use big`() {
        assertEquals(
            "\\left\\{\\frac{n(n+1)}{2}\\right\\}^{2}",
            cleanupMathContent("\\left\\{\\frac{n(n+1)}{2}\\right\\}^2")
        )
        assertEquals(
            "\\big\\{x : x > 0",
            cleanupMathContent("\\{x : x > 0")
        )
    }
}
