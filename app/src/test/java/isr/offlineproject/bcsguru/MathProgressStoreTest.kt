package isr.offlineproject.bcsguru

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import isr.offlineproject.bcsguru.data.MathProgressStore
import isr.offlineproject.bcsguru.data.MathShortcutProgress
import isr.offlineproject.bcsguru.model.MathShortcut
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Covers the practice-progress bookkeeping that powers the "your accuracy" badges and
 * the weak-topic recommendations. All helpers take the progress map as a parameter, so
 * they run on the JVM without an Android Context.
 */
class MathProgressStoreTest {

    private val fakeIcon: ImageVector by lazy {
        ImageVector.Builder(
            name = "test",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).build()
    }

    private fun shortcut(id: String, category: String) = MathShortcut(
        id = id,
        title = id,
        category = category,
        formula = "f",
        exampleProblem = "p",
        exampleSolution = "s",
        icon = fakeIcon,
        color = 0xFF64748B
    )

    private val geometry = listOf("MS006", "MS009", "MS024").map { shortcut(it, "জ্যামিতি") }
    private val arithmetic = listOf("MS001", "MS002", "MS004").map { shortcut(it, "পাটিগণিত") }
    private val all = geometry + arithmetic

    @Test
    fun `recording counts attempts and correct answers`() {
        var progress = MathProgressStore.record(emptyMap(), "MS006", solved = true)
        progress = MathProgressStore.record(progress, "MS006", solved = false)
        progress = MathProgressStore.record(progress, "MS006", solved = true)

        val entry = progress.getValue("MS006")
        assertEquals(3, entry.attempted)
        assertEquals(2, entry.correct)
        assertEquals(66, entry.accuracy)
        assertTrue(entry.hasAttempts)
    }

    @Test
    fun `accuracy is zero until something is attempted`() {
        val fresh = MathShortcutProgress()
        assertEquals(0, fresh.accuracy)
        assertEquals(false, fresh.hasAttempts)
        assertNull(MathProgressStore.overallAccuracy(mapOf("MS006" to fresh)))
        assertEquals(100, MathShortcutProgress(attempted = 4, correct = 4).accuracy)
    }

    @Test
    fun `progress survives a save and load round trip`() {
        val progress = mapOf(
            "MS006" to MathShortcutProgress(attempted = 5, correct = 4),
            "MS001" to MathShortcutProgress(attempted = 2, correct = 0)
        )
        val restored = MathProgressStore.decode(MathProgressStore.encode(progress))
        assertEquals(progress, restored)
        assertEquals(MathProgressStore.totals(progress), MathProgressStore.totals(restored))
    }

    @Test
    fun `broken or empty json decodes to an empty map`() {
        assertEquals(emptyMap<String, MathShortcutProgress>(), MathProgressStore.decode(""))
        assertEquals(emptyMap<String, MathShortcutProgress>(), MathProgressStore.decode("{not json"))
    }

    @Test
    fun `totals and overall accuracy aggregate every shortcut`() {
        val progress = mapOf(
            "MS006" to MathShortcutProgress(attempted = 4, correct = 3),
            "MS001" to MathShortcutProgress(attempted = 6, correct = 1)
        )
        val totals = MathProgressStore.totals(progress)
        assertEquals(10, totals.attempted)
        assertEquals(4, totals.correct)
        assertEquals(40, MathProgressStore.overallAccuracy(progress))
        assertNull(MathProgressStore.overallAccuracy(emptyMap()))
    }

    @Test
    fun `category totals only count known shortcuts of that category`() {
        val progress = mapOf(
            "MS006" to MathShortcutProgress(attempted = 4, correct = 2),
            "MS009" to MathShortcutProgress(attempted = 2, correct = 2),
            "MS001" to MathShortcutProgress(attempted = 8, correct = 8),
            "MS999" to MathShortcutProgress(attempted = 9, correct = 9)
        )
        val byCategory = MathProgressStore.byCategory(progress, all)
        assertEquals(2, byCategory.size)
        assertEquals(6, byCategory.getValue("জ্যামিতি").attempted)
        assertEquals(4, byCategory.getValue("জ্যামিতি").correct)
        assertEquals(8, byCategory.getValue("পাটিগণিত").attempted)
        // Unknown / removed shortcuts never leak into a category total.
        assertEquals(14, byCategory.values.fold(0) { acc, p -> acc + p.attempted })
    }

    @Test
    fun `weakest category needs enough attempts before it is suggested`() {
        val thin = mapOf("MS006" to MathShortcutProgress(attempted = 2, correct = 0))
        assertNull(MathProgressStore.weakestCategory(thin, all, minAttempts = 4))

        val enough = mapOf(
            "MS006" to MathShortcutProgress(attempted = 5, correct = 1),
            "MS001" to MathShortcutProgress(attempted = 5, correct = 4)
        )
        assertEquals("জ্যামিতি", MathProgressStore.weakestCategory(enough, all, minAttempts = 4))
    }

    @Test
    fun `a perfect category is never flagged as weak`() {
        val progress = mapOf(
            "MS006" to MathShortcutProgress(attempted = 6, correct = 6),
            "MS001" to MathShortcutProgress(attempted = 6, correct = 5)
        )
        assertEquals("পাটিগণিত", MathProgressStore.weakestCategory(progress, all, minAttempts = 4))
        val allPerfect = mapOf(
            "MS006" to MathShortcutProgress(attempted = 6, correct = 6),
            "MS001" to MathShortcutProgress(attempted = 6, correct = 6)
        )
        assertNull(MathProgressStore.weakestCategory(allPerfect, all, minAttempts = 4))
    }

    @Test
    fun `struggling shortcuts list only never-solved ones, busiest first`() {
        val progress = mapOf(
            "MS006" to MathShortcutProgress(attempted = 4, correct = 0),
            "MS009" to MathShortcutProgress(attempted = 1, correct = 0),
            "MS024" to MathShortcutProgress(attempted = 7, correct = 2),
            "MS001" to MathShortcutProgress(attempted = 9, correct = 0)
        )
        // MS024 has been solved at least once, so it never appears; the rest are ordered
        // by how many attempts were needed and then cut to the requested limit.
        val struggling = MathProgressStore.strugglingShortcutIds(progress, limit = 2)
        assertEquals(listOf("MS001", "MS006"), struggling)
        assertEquals(listOf("MS001", "MS006", "MS009"), MathProgressStore.strugglingShortcutIds(progress, limit = 5))
    }
}
