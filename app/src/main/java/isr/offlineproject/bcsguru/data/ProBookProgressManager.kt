package isr.offlineproject.bcsguru.data

import android.content.Context

/**
 * Manages persistent reading progress for ProBook content.
 * Saves/restores scroll position per book ID using SharedPreferences.
 */
class ProBookProgressManager(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** Save scroll position for a book. Call this on scroll events and on back navigation. */
    fun saveScrollPosition(bookId: String, scrollY: Int, maxScroll: Int) {
        val percentage = if (maxScroll > 0) {
            ((scrollY.toFloat() / maxScroll) * 100).toInt().coerceIn(0, 100)
        } else 0
        prefs.edit()
            .putInt(keyScroll(bookId), scrollY)
            .putInt(keyMax(bookId), maxScroll)
            .putInt(keyPct(bookId), percentage)
            .apply()
    }

    /** Get the saved scrollY position for a book (default 0). */
    fun getScrollPosition(bookId: String): Int {
        return prefs.getInt(keyScroll(bookId), 0)
    }

    /** Get the saved scroll percentage for a book (default 0). */
    fun getScrollPercentage(bookId: String): Int {
        return prefs.getInt(keyPct(bookId), 0)
    }

    /** Get the saved max scroll extent (for reference). */
    fun getMaxScroll(bookId: String): Int {
        return prefs.getInt(keyMax(bookId), 0)
    }

    /** Clear saved progress for a book (e.g., when user marks as done). */
    fun clearProgress(bookId: String) {
        prefs.edit()
            .remove(keyScroll(bookId))
            .remove(keyMax(bookId))
            .remove(keyPct(bookId))
            .apply()
    }

    /** Get progress summary string for display, e.g. "45%". */
    fun getProgressLabel(bookId: String): String? {
        val pct = getScrollPercentage(bookId)
        return if (pct > 0) "${pct}%" else null
    }

    /** Whether the book has any saved progress. */
    fun hasProgress(bookId: String): Boolean {
        return prefs.getInt(keyPct(bookId), 0) > 0
    }

    private fun keyScroll(id: String) = "scroll_${id}"
    private fun keyMax(id: String) = "max_${id}"
    private fun keyPct(id: String) = "pct_${id}"

    companion object {
        private const val PREFS_NAME = "probook_progress"
    }
}
