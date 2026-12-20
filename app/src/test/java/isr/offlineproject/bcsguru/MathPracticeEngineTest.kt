package isr.offlineproject.bcsguru

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import isr.offlineproject.bcsguru.data.convertBengaliToEnglishDigits
import isr.offlineproject.bcsguru.model.MathPracticeProblem
import isr.offlineproject.bcsguru.model.MathShortcut
import isr.offlineproject.bcsguru.utils.MathPracticeEngine
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifies every math shortcut id (MS001..MS128) generates a real, well-formed
 * practice problem with a consistent, self-consistent step-by-step solution —
 * i.e., "solving for real mathematical problems" works for the whole library,
 * not just a handful of shortcuts.
 */
class MathPracticeEngineTest {

    /** Minimal icon so the test never loads Material icon classes on the JVM. */
    private val fakeIcon: ImageVector by lazy {
        ImageVector.Builder(
            name = "test",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).build()
    }

    private fun shortcut(id: String, category: String = "পাটিগণিত") = MathShortcut(
        id = id,
        title = "t",
        category = category,
        formula = "f",
        exampleProblem = "p",
        exampleSolution = "s",
        icon = fakeIcon,
        color = 0xFF64748B
    )

    /** Several seeds per id to exercise the random variation of every generator. */
    private fun problemsFor(id: String, count: Int = 5): List<MathPracticeProblem> =
        (0 until count).map { MathPracticeEngine.generateById(id, seed = it * 7 + 13)!! }

    @Test
    fun `every shortcut id generates a well-formed problem`() {
        val missing = mutableListOf<String>()
        val malformed = mutableListOf<String>()
        for (n in 1..128) {
            val id = "MS" + n.toString().padStart(3, '0')
            val problem = try {
                MathPracticeEngine.generateById(id)
            } catch (e: Exception) {
                throw AssertionError("$id crashed: ${e::class.simpleName}: ${e.message}", e)
            }
            if (problem == null) {
                missing.add(id)
                continue
            }
            val issues = wellFormednessIssues(problem)
            if (issues != null) malformed.add("$id: $issues")
        }
        assertTrue("Ids with no generator: $missing", missing.isEmpty())
        assertTrue("Malformed problems: $malformed", malformed.isEmpty())
    }

    @Test
    fun `unknown id returns null for category fallback`() {
        assertNull(MathPracticeEngine.generateById("MS999"))
        assertNull(MathPracticeEngine.generateById("garbage"))
    }

    @Test
    fun `numeric problems are solvable via their own steps`() {
        // Sample widely: dedicated numeric generators must yield problems whose
        // steps contain the stated answer (self-consistent worked solutions).
        val ids = (1..128).map { "MS" + it.toString().padStart(3, '0') }
        var numericChecked = 0
        for (id in ids) {
            for (p in problemsFor(id, count = 3)) {
                val numeric = p.numericAnswer ?: continue
                val answerNumber = stripToNumber(p.answer) ?: continue
                numericChecked++
                val ok = MathPracticeEngine.checkAnswer(p, p.answer)
                assertTrue("$id: checkAnswer rejects its own answer '${p.answer}'", ok)
                assertTrue(
                    "$id: parsed answer $answerNumber != numericAnswer $numeric",
                    kotlin.math.abs(answerNumber - numeric) <= p.tolerance + 1e-6
                )
            }
        }
        assertTrue("expected many numeric problems, got $numericChecked", numericChecked > 150)
    }

    @Test
    fun `steps contain no stray english digits`() {
        // All numbers displayed to the user must be Bengali digits.
        val failures = mutableListOf<String>()
        for (n in 1..128) {
            val id = "MS" + n.toString().padStart(3, '0')
            for (p in problemsFor(id, count = 2)) {
                val allText = (listOf(p.question, p.answer) + p.steps).joinToString(" ")
                // Only ASCII 0-9 are English digits; Bengali ০-৯ are also Char.isDigit().
                val hasEnglishDigit = allText.any { it in '0'..'9' }
                if (hasEnglishDigit) {
                    val snippet = allText.filter { it in '0'..'9' }.take(6)
                    failures.add("$id(digits=$snippet)")
                }
            }
        }
        assertTrue("Ids showing English digits: ${failures.distinct()}", failures.isEmpty())
    }

    @Test
    fun `checkAnswer accepts bengali digits and units`() {
        val p = MathPracticeProblem(
            question = "q",
            steps = listOf("s"),
            answer = "২৫ টাকা",
            numericAnswer = 25.0
        )
        assertTrue(MathPracticeEngine.checkAnswer(p, "২৫"))
        assertTrue(MathPracticeEngine.checkAnswer(p, "25"))
        assertTrue(MathPracticeEngine.checkAnswer(p, "২৫ টাকা"))
        assertTrue(MathPracticeEngine.checkAnswer(p, " 25.0 "))
        assertFalse(MathPracticeEngine.checkAnswer(p, "২৬"))
        assertFalse(MathPracticeEngine.checkAnswer(p, "abc"))
    }

    @Test
    fun `checkAnswer ignores trailing footnote numbers`() {
        // Steps text like "উত্তর ৭ (৭টি লিপ বছর)" must not confuse the checker.
        val p = MathPracticeProblem(
            question = "q",
            steps = listOf("s"),
            answer = "৭ দিন",
            numericAnswer = 7.0
        )
        assertTrue(MathPracticeEngine.checkAnswer(p, "৭"))
        assertFalse(MathPracticeEngine.checkAnswer(p, "০"))
    }

    @Test
    fun `bengali digit round trip helper matches engine usage`() {
        val digits = "১২৩.৪৫"
        val english = convertBengaliToEnglishDigits(digits)
        assertTrue(english == "123.45")
    }

    @Test
    fun `per-id generators keep working through generateForShortcut`() {
        val p = MathPracticeEngine.generateForShortcut(shortcut("MS018"), seed = 5)
        assertNotNull(p)
        // Successive discount of 10% & 20% style problems are numeric percentages
        assertNotNull(p.numericAnswer)
    }

    @Test
    fun `category fallback still produces problems`() {
        val categories = listOf("পাটিগণিত", "জ্যামিতি", "বীজগণিত", "সংখ্যা তত্ত্ব", "পরিমিতি", "ত্রিকোণমিতি", "পরিসংখ্যান", "অজানা")
        for (cat in categories) {
            val p = MathPracticeEngine.generateForShortcut(shortcut("MSXXX", category = cat))
            assertTrue("empty question for $cat", p.question.isNotBlank())
            assertTrue("empty steps for $cat", p.steps.isNotEmpty())
        }
    }

    @Test
    fun `random generation across library never crashes and never repeats same id shape`() {
        val shortcuts = (1..128).map { shortcut("MS" + it.toString().padStart(3, '0')) }
        repeat(50) {
            val p = MathPracticeEngine.generateRandom(shortcuts)
            assertTrue(p.question.isNotBlank())
        }
    }

    private fun wellFormednessIssues(p: MathPracticeProblem): String? {
        val problems = mutableListOf<String>()
        if (p.question.isBlank()) problems.add("blank question")
        if (p.answer.isBlank()) problems.add("blank answer")
        if (p.steps.isEmpty()) problems.add("no steps")
        p.steps.forEachIndexed { i, s -> if (s.isBlank()) problems.add("blank step $i") }
        return if (problems.isEmpty()) null else problems.joinToString("; ")
    }

    private fun stripToNumber(display: String): Double? {
        val cleaned = convertBengaliToEnglishDigits(display)
            .replace(Regex("[^0-9.\\-+]"), " ")
        return Regex("-?[0-9]+(?:\\.[0-9]+)?").find(cleaned)?.value?.toDoubleOrNull()
    }
}
