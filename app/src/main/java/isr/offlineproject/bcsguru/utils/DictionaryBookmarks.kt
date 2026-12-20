package isr.offlineproject.bcsguru.utils

import android.content.Context
import android.content.SharedPreferences
import java.util.TreeSet

/**
 * Stores bookmarked dictionary words (English→Bengali pairs) in SharedPreferences
 * as a simple SET of strings in the format "english\tmeaning".
 *
 * Fully offline, no extra dependencies, instant read/write.
 */
object DictionaryBookmarks {

    private const val PREFS_NAME = "dictionary_bookmarks"
    private const val KEY_BOOKMARKS = "bookmarked_words"
    private const val MAX_BOOKMARKS = 200

    private var prefs: SharedPreferences? = null
    private var cached: MutableSet<String>? = null

    private fun getPrefs(context: Context): SharedPreferences {
        if (prefs == null) {
            prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }
        return requireNotNull(prefs)
    }

    private fun getSet(context: Context): MutableSet<String> {
        if (cached == null) {
            val rawSet = getPrefs(context).getStringSet(KEY_BOOKMARKS, emptySet()) ?: emptySet()
            cached = TreeSet(rawSet)
        }
        return requireNotNull(cached)
    }

    /** Get all bookmarked word→meaning pairs, sorted alphabetically. */
    fun getAll(context: Context): List<Pair<String, String>> {
        return getSet(context).mapNotNull { line ->
            val tab = line.indexOf('\t')
            if (tab > 0) line.substring(0, tab) to line.substring(tab + 1)
            else null
        }.sortedBy { it.first }
    }

    /** Check if a word is bookmarked. */
    fun isBookmarked(context: Context, word: String): Boolean {
        val key = "$word\t"
        return getSet(context).any { it.startsWith(key) }
    }

    /** Toggle bookmark for a word. Returns true if now bookmarked, false if removed. */
    fun toggle(context: Context, word: String, meaning: String): Boolean {
        val set = getSet(context)
        val key = "$word\t$meaning"
        return if (set.contains(key)) {
            set.remove(key)
            save(context, set)
            false
        } else {
            if (set.size >= MAX_BOOKMARKS) {
                // Remove oldest entry
                val first = set.first()
                set.remove(first)
            }
            set.add(key)
            save(context, set)
            true
        }
    }

    /** Remove a specific bookmark. */
    fun remove(context: Context, word: String) {
        val set = getSet(context)
        val toRemove = set.firstOrNull { it.startsWith("$word\t") }
        if (toRemove != null) {
            set.remove(toRemove)
            save(context, set)
        }
    }

    /** Get total count of bookmarked words. */
    fun count(context: Context): Int = getSet(context).size

    /** Clear all bookmarks. */
    fun clearAll(context: Context) {
        cached = TreeSet()
        save(context, requireNotNull(cached))
    }

    private fun save(context: Context, set: Set<String>) {
        getPrefs(context).edit().putStringSet(KEY_BOOKMARKS, set).apply()
    }
}
