package isr.offlineproject.bcsguru

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import isr.offlineproject.bcsguru.data.MathShortcutStore
import isr.offlineproject.bcsguru.data.colorFromString
import isr.offlineproject.bcsguru.data.iconFromName
import isr.offlineproject.bcsguru.model.MathShortcut
import isr.offlineproject.bcsguru.utils.latexifyMath
import isr.offlineproject.bcsguru.utils.splitStepLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Validates the bundled `math_shortcuts.json` — the content behind the math tricks
 * screen. Every shortcut must ship a usable formula, a question, separated worked
 * steps and a final answer, and all of it must typeset cleanly through
 * `latexifyMath` (no Bengali glyphs pushed into a math segment, no stray `$`).
 */
class MathShortcutDataTest {

    private val shortcuts: List<MathShortcut> by lazy {
        MathShortcutStore.parseShortcuts(assetText())
    }

    @Test
    fun `all 128 shortcuts parse in order with no gaps`() {
        assertEquals(128, shortcuts.size)
        val expected = (1..128).map { "MS" + it.toString().padStart(3, '0') }
        assertEquals(expected, shortcuts.map { it.id })
    }

    @Test
    fun `every shortcut has a formula question steps and answer`() {
        val problems = mutableListOf<String>()
        shortcuts.forEach { s ->
            fun check(name: String, value: String) {
                if (value.isBlank()) problems.add("${s.id}: blank $name")
            }
            check("title", s.title)
            check("category", s.category)
            check("formula", s.formula)
            check("exampleProblem", s.exampleProblem)
            check("exampleSolution", s.exampleSolution)
            check("answer", s.answer)

            val steps = s.exampleSolution.split("\n").map { it.trim() }
            if (steps.size < 2) problems.add("${s.id}: solution is not split into steps")
            if (steps.any { it.isEmpty() }) problems.add("${s.id}: blank step")
            if (steps.any { it != it.trim() }) problems.add("${s.id}: step has stray whitespace")
        }
        assertTrue(problems.joinToString("; "), problems.isEmpty())
    }

    @Test
    fun `worked examples open with a label the step UI can chip`() {
        // MathSolutionSteps promotes a leading "label:" / "label =" to a chip; most
        // solutions should use that shape (a few open with a plain reasoning line).
        val labelled = shortcuts.count { s ->
            val first = s.exampleSolution.split("\n").first().trim()
            splitStepLabel(first).first != null || first.contains("=")
        }
        assertTrue("only $labelled/128 solutions open with a label", labelled >= 110)

        val withComputation = shortcuts.count { s -> s.exampleSolution.lines().any { it.contains("=") } }
        assertTrue("only $withComputation/128 solutions show a computation", withComputation >= 120)
    }

    @Test
    fun `answer is a real answer and uses bengali digits when numeric`() {
        val problems = mutableListOf<String>()
        shortcuts.forEach { s ->
            val answer = s.answer.trim()
            if (answer.length > 40) problems.add("${s.id}: answer looks like a sentence")
            if (answer.endsWith("=")) problems.add("${s.id}: answer ends with '='")
            if (answer.any { it in '0'..'9' }) problems.add("${s.id}: answer uses ASCII digits ($answer)")
            if (answer == s.exampleSolution.split("\n").last().trim()) {
                problems.add("${s.id}: answer duplicated the last step verbatim")
            }
        }
        assertTrue(problems.joinToString("; "), problems.isEmpty())
    }

    @Test
    fun `content carries no raw latex delimiters`() {
        // The screens upgrade plain text to LaTeX at display time; hand-written
        // `$...$` in the data would leak as raw text in the compact list card too.
        val offenders = shortcuts.filter { s ->
            listOf(s.formula, s.exampleProblem, s.exampleSolution, s.answer).any { it.contains('$') }
        }
        assertTrue("raw \$ in data: ${offenders.map { it.id }}", offenders.isEmpty())
    }

    @Test
    fun `formulas and solutions typeset without bengali inside math`() {
        val problems = mutableListOf<String>()
        shortcuts.forEach { s ->
            val texts = buildList {
                add("formula" to s.formula)
                add("exampleProblem" to s.exampleProblem)
                add("answer" to s.answer)
                s.exampleSolution.split("\n").forEachIndexed { i, step -> add("step $i" to step) }
            }
            texts.forEach { (field, text) ->
                mathSegmentsOf(latexifyMath(text)).forEach { segment ->
                    if (segment.any(::isBengaliChar)) {
                        problems.add("${s.id} $field: Bengali in math '$segment'")
                    }
                    if (!isGroupBalanced(segment)) {
                        problems.add("${s.id} $field: unbalanced math '$segment'")
                    }
                }
            }
        }
        assertTrue(problems.joinToString("; "), problems.isEmpty())
    }

    @Test
    fun `symbolic formulas reach the latex renderer`() {
        // Word formulas ("ক্ষেত্রফল = ½ × ভূমি × উচ্চতা") stay plain text on purpose —
        // Bangla words cannot be typeset by a TeX engine. Symbolic ones must not:
        // at least this many formulas have to produce real math segments.
        val typeset = shortcuts.count { mathSegmentsOf(latexifyMath(it.formula)).isNotEmpty() }
        assertTrue("only $typeset/128 formulas produce math", typeset >= 60)
    }

    @Test
    fun `every shortcut icon resolves to its own topic icon`() {
        val rawIcons = jsonEntries().map { it.getString("icon") }
        val unmapped = rawIcons.mapIndexedNotNull { i, name ->
            if (iconFromName(name) === Icons.Default.Info) shortcuts[i].id to name else null
        }
        assertTrue("icons falling back to Info: $unmapped", unmapped.isEmpty())
    }

    @Test
    fun `every shortcut colour is a valid hex colour`() {
        val bad = jsonEntries().mapIndexedNotNull { i, obj ->
            val raw = obj.getString("color")
            val parsed = colorFromString(raw)
            if (!raw.startsWith("0xFF") || parsed == 0xFFAAAAAA) shortcuts[i].id to raw else null
        }
        assertTrue("invalid colours: $bad", bad.isEmpty())
    }

    @Test
    fun `answer fallback derives the last worked value`() {
        assertEquals("১৬.৬৬%", MathShortcutStore.deriveAnswerFromSolution("সূত্র: x\n= (২০ ÷ ১২০) × ১০০\n= ১৬.৬৬%"))
        assertEquals("", MathShortcutStore.deriveAnswerFromSolution(""))
        assertEquals("", MathShortcutStore.deriveAnswerFromSolution("রান্না"))
    }

    @Test
    fun `categories are the expected set with content in each`() {
        val counts = shortcuts.groupingBy { it.category }.eachCount()
        assertEquals(
            setOf("পাটিগণিত", "বীজগণিত", "জ্যামিতি", "সংখ্যা তত্ত্ব", "পরিমিতি", "ত্রিকোণমিতি", "পরিসংখ্যান", "বিজ্ঞান"),
            counts.keys
        )
        assertTrue("too few shortcuts in a category: $counts", counts.values.all { it >= 1 })
    }

    // ------------------------------------------------------------------
    // helpers
    // ------------------------------------------------------------------

    private fun assetText(): String {
        val candidates = listOf(
            File("src/main/assets/math_shortcuts.json"),
            File("app/src/main/assets/math_shortcuts.json")
        )
        val file = candidates.firstOrNull { it.exists() }
            ?: error("math_shortcuts.json not found from ${File(".").absolutePath}")
        return file.readText(Charsets.UTF_8)
    }

    private fun jsonEntries(): List<org.json.JSONObject> {
        val array = org.json.JSONArray(assetText())
        return (0 until array.length()).map { array.getJSONObject(it) }
    }
}
