package isr.offlineproject.bcsguru.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlin.random.Random

/**
 * Detects "catch-all" / meta options whose meaning depends on the other
 * options — e.g. "both a and b", "ক খ উভয়ই", "উপরের সবগুলো" (all of the
 * above), "উপরের কোনোটিই নয়" (none of the above), "a & b", "all of the
 * above", "none of the above". These MUST NOT be shuffled, otherwise they
 * would point at the wrong options or land in a nonsensical position.
 *
 * Matching is normalization-based: text is lower-cased, "&" is expanded to
 * "and", and all whitespace/punctuation is stripped, then the result is
 * checked against (1) distinctive Bangla/English catch-all substrings and
 * (2) exact single-letter combination patterns. Loose substrings like "aandb"
 * are deliberately avoided — they would wrongly pin legitimate answers such
 * as "India and Bangladesh" ("indiaandbangladesh").
 */
fun shouldPinOption(text: String): Boolean {
    val normalized = text.lowercase()
        .replace("&", "and")
        .replace(Regex("[\\s\\p{Punct}()\\[\\]{}\u0964,;:\u2026]+"), "")
    if (PIN_SUBSTRINGS.any { normalized.contains(it) }) return true
    return PIN_PATTERNS.any { it.matches(normalized) }
}

// Distinctive catch-all phrases — safe as substrings because they cannot
// appear inside ordinary content words.
private val PIN_SUBSTRINGS = listOf(
    // Bangla — all / none of the above
    "উপরেরসবগুলো", "সবগুলো", "উপরেরকোনোটিইনয়", "কোনোটিইনয়",
    // Bangla — both (উভয়ই) — standalone word, never embedded in content
    "উভয়ই",
    // English — all / none of the above
    "alloftheabove", "noneoftheabove"
)

// Exact single-letter combination patterns — require the WHOLE option to be
// a letter pair, so "India and Bangladesh" (-> "indiaandbangladesh") is not
// matched.
private val PIN_PATTERNS = listOf(
    // a and b / b and c / ... / both a and b
    Regex("^[a-d]and[a-d]$"),
    Regex("^both[a-d]and[a-d]$"),
    // ক ও খ / ক এবং খ / ক খ উভয়ই / ক ও খ উভয়ই
    Regex("^[\u0995-\u0998](ও|এবং)[\u0995-\u0998]$"),
    Regex("^[\u0995-\u0998][\u0995-\u0998]উভয়ই$"),
    Regex("^[\u0995-\u0998](ও|এবং)[\u0995-\u0998]উভয়ই$"),
    // mixed a এবং b / a ও b
    Regex("^[a-d](ও|এবং)[a-d]$")
)

/**
 * Returns a display order (list of original indices) for the given [options].
 *
 * When [shuffleEnabled] is true, every catch-all option (see [shouldPinOption])
 * stays pinned at its original position while the remaining options are
 * scrambled. When false, the identity order (0, 1, 2, ...) is returned — the
 * original exam order, with catch-alls trivially in place.
 *
 * Example: options [A, B, C, "উপরের সবগুলো"] with [random] yielding [2, 1, 0]
 * for the movable ones produces the order [2, 1, 0, 3] — the catch-all stays
 * last, the others are scrambled.
 */
fun shuffledOptionOrder(options: List<String>, random: Random, shuffleEnabled: Boolean = true): List<Int> {
    if (options.isEmpty()) return emptyList()
    if (!shuffleEnabled) return options.indices.toList()
    val pinned = options.indices.filter { shouldPinOption(options[it]) }.toSet()
    if (pinned.isEmpty()) {
        return options.indices.shuffled(random)
    }
    val movable = options.indices.filter { it !in pinned }
    val shuffledMovable = movable.shuffled(random)
    val result = IntArray(options.size)
    val movableIterator = shuffledMovable.iterator()
    for (index in options.indices) {
        result[index] = if (index in pinned) index else movableIterator.next()
    }
    return result.toList()
}

/**
 * Returns a stable order of original indices for a question's options.
 * The list is keyed by [questionId] so it won't re-shuffle on recomposition.
 *
 * Catch-all options ("both a and b", "ক খ উভয়ই", "উপরের সবগুলো", ...) are
 * never shuffled — they stay at their original display position, and only the
 * remaining options are scrambled. When [shuffleEnabled] is false the identity
 * order is returned (original exam order), keeping catch-alls in place.
 *
 * Example: If options are [A, B, C, D] and this returns [2, 0, 3, 1],
 * then the display order is [C, A, D, B]. If D were "উপরের সবগুলো" the
 * result would keep D last, e.g. [2, 0, 1, 3].
 *
 * When the user clicks display position 0 (which is original index 2),
 * pass originalIndex=2 to answerQuestion so correct-answer checking is preserved.
 */
@Composable
fun rememberShuffledIndices(questionId: String, options: List<String>, shuffleEnabled: Boolean = true): List<Int> {
    return remember(questionId, options, shuffleEnabled) {
        // Use question ID hash as seed for deterministic but varied shuffle
        shuffledOptionOrder(options, Random(questionId.hashCode().toLong()), shuffleEnabled)
    }
}
