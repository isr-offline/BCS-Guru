package isr.offlineproject.bcsguru.data

import android.content.Context
import android.content.SharedPreferences

/**
 * Per-question user notes — text the user saves from the web-search browser
 * ("ব্যাখ্যায় যোগ করুন") to use as their own explanation for a specific
 * question. Keyed by question ID and stored entirely in the user's own
 * SharedPreferences, so the main question database is never modified. The note
 * loads automatically the next time the question is opened.
 */
object UserQuestionNoteStore {

    private const val PREFS_NAME = "user_question_notes_v1"

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** Returns the saved note for a question, or null when the user has none. */
    fun get(context: Context, questionId: String): String? {
        if (questionId.isBlank()) return null
        return prefs(context).getString(questionId.trim(), null)?.takeIf { it.isNotBlank() }
    }

    /** Saves (or replaces) the note for a question. Blank input is ignored. */
    fun save(context: Context, questionId: String, text: String) {
        if (questionId.isBlank() || text.isBlank()) return
        prefs(context).edit().putString(questionId.trim(), text.trim()).apply()
    }

    /** Removes the note for a question, if any. */
    fun remove(context: Context, questionId: String) {
        if (questionId.isBlank()) return
        prefs(context).edit().remove(questionId.trim()).apply()
    }
}
