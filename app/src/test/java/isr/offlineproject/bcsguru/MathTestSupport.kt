package isr.offlineproject.bcsguru

/**
 * Shared helpers for the math tests: they inspect the `$...$` segments that
 * `latexifyMath` produces, so both the formatter tests and the shortcut-data tests
 * can assert the same two invariants — no Bengali glyph inside math, and every math
 * segment group-balanced.
 */

/** Inner text of every `$...$` segment in a latexified string. */
fun mathSegmentsOf(latexified: String): List<String> {
    val segments = mutableListOf<String>()
    var i = 0
    while (i < latexified.length) {
        if (latexified[i] == '$') {
            val end = latexified.indexOf('$', i + 1)
            if (end < 0) break
            segments.add(latexified.substring(i + 1, end))
            i = end + 1
        } else {
            i++
        }
    }
    return segments
}

/** True for characters in the Bengali Unicode block (letters and digits). */
fun isBengaliChar(c: Char): Boolean = c.code in 0x0980..0x09FF

/** True when every bracket/brace in a math segment is balanced. */
fun isGroupBalanced(segment: String): Boolean {
    val open = ArrayDeque<Char>()
    for (c in segment) {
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
