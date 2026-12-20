package isr.offlineproject.bcsguru

import isr.offlineproject.bcsguru.data.convertBengaliToEnglishDigits
import isr.offlineproject.bcsguru.data.toBengaliDigits
import isr.offlineproject.bcsguru.utils.MathPracticeEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The consecutive-number shortcuts (MS126 sum, MS127 product, MS128 find the numbers)
 * are the only generators whose answer depends on the *shape* of the run (2, 3 or 4
 * terms) rather than a single formula. These tests recover the parameters back out of
 * the question text and recompute the answer independently, so a wrong formula would
 * fail here instead of just being "self-consistent" with its own steps.
 */
class ConsecutiveNumbersTest {

    private fun bengaliNumbers(text: String): List<Int> =
        Regex("[০-৯]+").findAll(text).map { convertBengaliToEnglishDigits(it.value).toInt() }.toList()

    private fun run(start: Int, count: Int) = (start until start + count).toList()

    @Test
    fun `sum of consecutive numbers is the run total`() {
        for (seed in 0 until 80) {
            val problem = MathPracticeEngine.generateById("MS126", seed = seed)
            assertNotNull(problem)
            problem!!
            // Question shape: "পরপর <count>টি ক্রমিক সংখ্যার প্রথমটি <start> হলে ..."
            val (count, start) = bengaliNumbers(problem.question).let { it[0] to it[1] }
            assertTrue("count $count out of range", count in 2..4)
            assertEquals(
                "seed $seed: ${run(start, count)}",
                run(start, count).sum().toDouble(),
                problem.numericAnswer!!,
                1e-6
            )
            assertEquals(toBengaliDigits(run(start, count).sum()), problem.answer)
            // The steps must name the middle term (odd run) or both ends (even run).
            val steps = problem.steps.joinToString(" ")
            if (count % 2 == 1) {
                assertTrue("seed $seed: middle term missing", steps.contains(toBengaliDigits(run(start, count)[count / 2])))
            } else {
                assertTrue("seed $seed: last term missing", steps.contains(toBengaliDigits(start + count - 1)))
            }
        }
    }

    @Test
    fun `product of consecutive numbers matches the direct product`() {
        for (seed in 0 until 80) {
            val problem = MathPracticeEngine.generateById("MS127", seed = seed)
            assertNotNull(problem)
            problem!!
            val numbers = bengaliNumbers(problem.question)
            val count = numbers[0]
            val anchor = numbers[1]
            // 3-term questions give the middle term; 2- and 4-term ones give the first.
            val terms = if (count == 3) run(anchor - 1, 3) else run(anchor, count)
            assertEquals("seed $seed: count $count anchor $anchor", count in 2..4, true)
            assertEquals(
                "seed $seed: $terms",
                terms.fold(1) { acc, n -> acc * n }.toDouble(),
                problem.numericAnswer!!,
                1e-6
            )
            // 3 consecutive numbers multiply to middle³ − middle, the whole point of the trick.
            if (count == 3) {
                assertEquals(
                    anchor * anchor * anchor - anchor,
                    problem.numericAnswer!!.toInt()
                )
                assertTrue(problem.steps.any { it.contains("মধ্যপদ³") })
            }
        }
    }

    @Test
    fun `consecutive numbers recovered from their sum really add up`() {
        for (seed in 0 until 80) {
            val problem = MathPracticeEngine.generateById("MS128", seed = seed)
            assertNotNull(problem)
            problem!!
            val (count, sum) = bengaliNumbers(problem.question).let { it[0] to it[1] }
            // Sum of n consecutive terms is `count * first + count(count-1)/2`.
            val offset = count * (count - 1) / 2
            val first = (sum - offset) / count
            assertEquals("seed $seed: sum is not exact for count $count", 0, (sum - offset) % count)
            val expected = run(first, count)
            assertEquals(expected.sum(), sum)
            assertEquals(expected.joinToString(", ") { toBengaliDigits(it) }, problem.answer)
            assertEquals(first.toDouble(), problem.numericAnswer!!, 1e-6)
            // Whatever the user types, the run must stay correctable from the answer text.
            assertTrue(MathPracticeEngine.checkAnswer(problem, problem.answer))
            assertTrue(MathPracticeEngine.checkAnswer(problem, toBengaliDigits(first)))
        }
    }

    @Test
    fun `the new shortcuts are wired to their own generators and ids`() {
        listOf("MS126", "MS127", "MS128").forEach { id ->
            val problem = MathPracticeEngine.generateById(id, seed = 3)
            assertNotNull(problem)
            assertEquals(id, problem!!.shortcutId)
            assertTrue("$id: no numeric answer", problem.numericAnswer != null)
            assertTrue("$id: no steps", problem.steps.size >= 2)
            assertTrue("$id: no hint", !problem.answerHint.isNullOrBlank())
        }
    }
}
