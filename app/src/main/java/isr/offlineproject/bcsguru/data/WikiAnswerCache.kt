package isr.offlineproject.bcsguru.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** A permanently saved Wikipedia answer: cache key, question text, and the answer. */
data class SavedWikiEntry(
    val key: String,
    val query: String,
    val answer: AiAnswer,
    val ts: Long = 0L
)

/**
 * Per-question cache for Wikipedia answers in the search sheet.
 *
 * Two tiers:
 *  - **Temp cache**: every fetched answer is written to memory and a disk
 *    prefs file, so re-opening the same question's sheet shows the answer
 *    instantly with no network call — even after an app restart.
 *  - **Permanent save**: the user can mark an answer as saved (bookmark).
 *    Saved entries are flagged and never evicted by the size cap.
 */
object WikiAnswerCache {

    private const val PREFS_NAME = "wiki_answer_cache_v1"
    private const val ENTRY_PREFIX = "entry_"
    private const val MAX_ENTRIES = 60
    private const val MAX_MEMORY_ENTRIES = 40

    @Volatile
    private var prefs: SharedPreferences? = null

    // Access-ordered LRU so frequently-viewed answers stay hot in memory.
    private val memory = object : LinkedHashMap<String, AiAnswer>(32, 0.75f, true) {
        override fun removeEldestEntry(
            eldest: MutableMap.MutableEntry<String, AiAnswer>?
        ): Boolean = size > MAX_MEMORY_ENTRIES
    }
    private val lock = Any()

    /** Must be called once with a Context before the cache is used. Idempotent. */
    fun init(context: Context) {
        if (prefs == null) {
            synchronized(lock) {
                if (prefs == null) {
                    prefs = context.applicationContext
                        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                }
            }
        }
    }

    /** Stable cache key per question (falls back to the query text). */
    fun cacheKey(questionId: String?, query: String): String =
        if (questionId.isNullOrBlank()) "query:${query.trim()}" else "question:$questionId"

    /** Returns the cached answer for a key, if any (memory first, then disk). */
    suspend fun get(key: String): AiAnswer? = withContext(Dispatchers.IO) {
        synchronized(lock) {
            memory[key]?.let { return@withContext it }
            val raw = prefs()?.getString(entryKey(key), null) ?: return@withContext null
            val json = runCatching { JSONObject(raw) }.getOrNull()
            if (json == null) {
                // Corrupted entry — drop it so it stops poisoning the cache.
                prefs()?.edit()?.remove(entryKey(key))?.apply()
                return@withContext null
            }
            if (!json.optBoolean("found", true)) return@withContext null // cached "no answer" marker
            val answer = parseAnswer(json) ?: return@withContext null
            memory[key] = answer
            answer
        }
    }

    /**
     * Stores (or refreshes) an answer and its saved flag. The original question
     * text is persisted too so the saved-wiki list can display it.
     */
    suspend fun put(key: String, answer: AiAnswer, saved: Boolean, query: String = "") {
        if (!answer.hasContent) return
        withContext(Dispatchers.IO) {
            synchronized(lock) {
                memory[key] = answer
                val p = prefs() ?: return@withContext
                p.edit()
                    .putString(entryKey(key), encodeEntry(answer, saved, query))
                    .apply()
                evictIfNeeded(p)
            }
        }
    }

    /** Whether the answer for a key has been permanently saved by the user. */
    suspend fun isSaved(key: String): Boolean = withContext(Dispatchers.IO) {
        synchronized(lock) {
            val raw = prefs()?.getString(entryKey(key), null) ?: return@withContext false
            runCatching { JSONObject(raw).optBoolean("saved") }.getOrDefault(false)
        }
    }

    /**
     * Marks a key as having no Wikipedia answer, so re-opening the question shows
     * the "not found" state instantly instead of re-hitting the network.
     */
    suspend fun markNotFound(key: String) = withContext(Dispatchers.IO) {
        synchronized(lock) {
            memory.remove(key)
            val p = prefs() ?: return@withContext
            p.edit()
                .putString(
                    entryKey(key),
                    JSONObject()
                        .put("found", false)
                        .put("saved", false)
                        .put("ts", System.currentTimeMillis())
                        .toString()
                )
                .apply()
            evictIfNeeded(p)
        }
    }

    /** All permanently saved answers, most recently saved first. */
    suspend fun savedEntries(): List<SavedWikiEntry> = withContext(Dispatchers.IO) {
        synchronized(lock) {
            val p = prefs() ?: return@withContext emptyList()
            p.all.mapNotNull { (k, v) ->
                if (!k.startsWith(ENTRY_PREFIX)) return@mapNotNull null
                val raw = v as? String ?: return@mapNotNull null
                val json = runCatching { JSONObject(raw) }.getOrNull() ?: return@mapNotNull null
                if (!json.optBoolean("saved")) return@mapNotNull null
                val answer = parseAnswer(json) ?: return@mapNotNull null
                val key = k.removePrefix(ENTRY_PREFIX)
                SavedWikiEntry(
                    key = key,
                    // Old `query:` entries have no stored query field — the key
                    // itself IS the question text. Old `question:` entries have
                    // no readable text at all (the id is not user-meaningful).
                    query = json.optString("query").ifBlank {
                        if (key.startsWith("query:")) key.removePrefix("query:") else ""
                    },
                    answer = answer,
                    ts = json.optLong("ts")
                )
            }.sortedWith(compareByDescending<SavedWikiEntry> { it.ts }.thenBy { it.key })
        }
    }

    /** Deletes a cached entry entirely (used when un-saving from the list). */
    suspend fun remove(key: String) = withContext(Dispatchers.IO) {
        synchronized(lock) {
            memory.remove(key)
            prefs()?.edit()?.remove(entryKey(key))?.apply()
        }
    }

    /** Whether this question was previously found to have no Wikipedia answer. */
    suspend fun isNotFound(key: String): Boolean = withContext(Dispatchers.IO) {
        synchronized(lock) {
            val raw = prefs()?.getString(entryKey(key), null) ?: return@withContext false
            runCatching {
                val json = JSONObject(raw)
                json.optBoolean("found", true).not() && json.optString("summary").isEmpty()
            }.getOrDefault(false)
        }
    }

    // ── serialization ─────────────────────────────────────────────────────────

    private fun prefs(): SharedPreferences? = prefs

    private fun entryKey(key: String): String = ENTRY_PREFIX + key

    private fun encodeEntry(answer: AiAnswer, saved: Boolean, query: String = ""): String =
        JSONObject().apply {
            put("found", true)
            put("saved", saved)
            put("ts", System.currentTimeMillis())
            put("query", query)
            put("title", answer.title)
            put("summary", answer.summary)
            put("sourceUrl", answer.sourceUrl)
            put("sourceName", answer.sourceName)
            put("sourceLanguage", answer.sourceLanguage)
            put("relatedLinks", JSONArray().apply {
                answer.relatedLinks.forEach { (name, url) ->
                    put(JSONArray().put(name).put(url))
                }
            })
            put("candidates", JSONArray().apply {
                answer.candidates.forEach { c ->
                    put(
                        JSONObject()
                            .put("title", c.title)
                            .put("url", c.url)
                            .put("snippet", c.snippet)
                    )
                }
            })
        }.toString()

    private fun parseAnswer(json: JSONObject): AiAnswer? {
        val summary = json.optString("summary")
        if (summary.isEmpty()) return null

        val related = mutableListOf<Pair<String, String>>()
        json.optJSONArray("relatedLinks")?.let { arr ->
            for (i in 0 until arr.length()) {
                val pair = arr.optJSONArray(i) ?: continue
                if (pair.length() >= 2) related.add(pair.getString(0) to pair.getString(1))
            }
        }

        val candidates = mutableListOf<ArticleCandidate>()
        json.optJSONArray("candidates")?.let { arr ->
            for (i in 0 until arr.length()) {
                val c = arr.optJSONObject(i) ?: continue
                candidates.add(
                    ArticleCandidate(
                        title = c.optString("title"),
                        url = c.optString("url"),
                        snippet = c.optString("snippet")
                    )
                )
            }
        }

        return AiAnswer(
            title = json.optString("title"),
            summary = summary,
            sourceUrl = json.optString("sourceUrl"),
            sourceName = json.optString("sourceName"),
            sourceLanguage = json.optString("sourceLanguage"),
            relatedLinks = related,
            candidates = candidates
        )
    }

    /** Drops the oldest non-saved entries when the disk cache exceeds its cap. */
    private fun evictIfNeeded(p: SharedPreferences) {
        val entries = p.all.filterKeys { it.startsWith(ENTRY_PREFIX) }
        if (entries.size <= MAX_ENTRIES) return

        data class Meta(val key: String, val saved: Boolean, val ts: Long)

        val metas = entries.mapNotNull { (k, v) ->
            val raw = v as? String ?: return@mapNotNull null
            val json = runCatching { JSONObject(raw) }.getOrNull() ?: return@mapNotNull null
            Meta(k, json.optBoolean("saved"), json.optLong("ts"))
        }
        val removable = metas
            .filter { !it.saved }
            .sortedBy { it.ts }
            .take(entries.size - MAX_ENTRIES)
        if (removable.isEmpty()) return
        p.edit().apply {
            removable.forEach { remove(it.key) }
        }.apply()
    }
}
