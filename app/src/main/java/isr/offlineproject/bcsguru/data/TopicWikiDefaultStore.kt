package isr.offlineproject.bcsguru.data

import android.content.Context
import android.content.SharedPreferences

/**
 * Remembers a per-topic override for which Wikipedia article should open by
 * default. Topic resolution sometimes lands on the wrong article; when the user
 * finds the right one (often via the related-articles list) they can pin it so
 * the next open goes straight there. Small key→value data, so SharedPreferences
 * is the right home (full articles live in [SavedWikiArticleStore]'s files).
 */
object TopicWikiDefaultStore {

    private const val PREFS_NAME = "topic_wiki_defaults"
    private const val SEP = "\u0001"

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** Saves (or updates) the default article title + language for a topic. */
    fun save(context: Context, topic: String, title: String, language: String) {
        if (topic.isBlank() || title.isBlank()) return
        prefs(context).edit().putString(topic.trim(), "$title$SEP$language").apply()
    }

    /** Returns the pinned (title, language) for a topic, or null when unset. */
    fun get(context: Context, topic: String): Pair<String, String>? {
        if (topic.isBlank()) return null
        val raw = prefs(context).getString(topic.trim(), null) ?: return null
        val idx = raw.indexOf(SEP)
        if (idx <= 0) return null
        val title = raw.substring(0, idx)
        val language = raw.substring(idx + 1)
        return if (title.isBlank()) null else title to language
    }

    fun remove(context: Context, topic: String) {
        prefs(context).edit().remove(topic.trim()).apply()
    }
}
