package isr.offlineproject.bcsguru.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * File-based store for full Wikipedia articles the user saves from the wiki
 * reader. Files (not SharedPreferences) because full extracts are 12-200KB and
 * would blow the ~1MB prefs limit. Each article is one JSON file; the directory
 * itself is the index (a handful of files, scanned on demand).
 */
object SavedWikiArticleStore {

    /** A saved full article plus the topic it was read from. */
    data class SavedArticle(
        val key: String,
        val topic: String,
        val article: WikiArticle,
        val ts: Long = 0L
    )

    @Volatile
    private var dir: File? = null

    /** Must be called once with a Context before use. Idempotent. */
    fun init(context: Context) {
        if (dir == null) {
            dir = File(context.filesDir, "saved_wiki_articles").apply { mkdirs() }
        }
    }

    /** Stable key per article (the article title). */
    fun keyFor(title: String): String = title.trim()

    private fun fileFor(key: String): File {
        val safe = key.replace(Regex("[^\\p{L}\\p{N}]"), "_").take(60)
            .ifBlank { "article" }
        return File(dir!!, "$safe~${key.hashCode().toUInt()}.json")
    }

    suspend fun isSaved(key: String): Boolean = withContext(Dispatchers.IO) {
        fileFor(key).exists()
    }

    suspend fun save(key: String, topic: String, article: WikiArticle) {
        if (!article.hasContent) return
        withContext(Dispatchers.IO) {
            fileFor(key).writeText(
                JSONObject().apply {
                    put("key", key)
                    put("topic", topic)
                    // Schema 2: body segments preserve source whitespace around
                    // links. Older saves (schema < 2) have glued/phantom-spaced
                    // segments — parseArticle drops their body so the reader
                    // falls back to the correctly spaced plain text.
                    put("schema", 2)
                    put("ts", System.currentTimeMillis())
                    put("title", article.title)
                    put("content", article.content)
                    put("url", article.url)
                    put("sourceName", article.sourceName)
                    put("language", article.language)
                    put("related", JSONArray().apply {
                        article.related.forEach { r ->
                            put(
                                JSONObject()
                                    .put("title", r.title)
                                    .put("url", r.url)
                                    .put("snippet", r.snippet)
                            )
                        }
                    })
                    put("images", JSONArray().apply {
                        article.images.forEach { img ->
                            put(JSONObject().put("url", img.url).put("caption", img.caption))
                        }
                    })
                    put("tables", JSONArray().apply {
                        article.tables.forEach { table ->
                            put(
                                JSONObject().apply {
                                    put("header", JSONArray().apply { table.header.forEach { put(it) } })
                                    put("rows", JSONArray().apply {
                                        table.rows.forEach { row ->
                                            put(JSONArray().apply { row.forEach { put(it) } })
                                        }
                                    })
                                }
                            )
                        }
                    })
                    put("body", JSONArray().apply {
                        article.body.forEach { block ->
                            put(
                                JSONObject().apply {
                                    put("type", block.type)
                                    put("level", block.level)
                                    put("ordered", block.ordered)
                                    put("number", block.number)
                                    put("segments", JSONArray().apply {
                                        block.segments.forEach { seg ->
                                            when (seg) {
                                                is WikiSeg.Plain -> put(JSONObject().put("kind", "plain").put("text", seg.text))
                                                is WikiSeg.Link -> put(
                                                    JSONObject()
                                                        .put("kind", "link")
                                                        .put("title", seg.title)
                                                        .put("text", seg.text)
                                                )
                                            }
                                        }
                                    })
                                }
                            )
                        }
                    })
                }.toString()
            )
        }
    }

    suspend fun remove(key: String) = withContext(Dispatchers.IO) {
        fileFor(key).delete()
    }

    /**
     * Loads one saved article by its key (exact article title). Null when not
     * saved — the cheap, targeted read used for offline-first wiki navigation
     * (related jumps and topic opens) without scanning the whole directory.
     */
    suspend fun load(key: String): WikiArticle? = withContext(Dispatchers.IO) {
        val f = fileFor(key)
        if (!f.exists()) return@withContext null
        val raw = runCatching { f.readText() }.getOrNull() ?: return@withContext null
        val json = runCatching { JSONObject(raw) }.getOrNull() ?: return@withContext null
        parseArticle(json)
    }

    /** All saved articles, most recently saved first. */
    suspend fun all(): List<SavedArticle> = withContext(Dispatchers.IO) {
        val d = dir ?: return@withContext emptyList()
        d.listFiles()
            ?.mapNotNull { f ->
                val raw = runCatching { f.readText() }.getOrNull() ?: return@mapNotNull null
                val json = runCatching { JSONObject(raw) }.getOrNull() ?: return@mapNotNull null
                val article = parseArticle(json) ?: return@mapNotNull null
                SavedArticle(
                    key = json.optString("key").ifBlank { json.optString("topic") },
                    topic = json.optString("topic"),
                    article = article,
                    ts = json.optLong("ts")
                )
            }
            ?.sortedWith(compareByDescending<SavedArticle> { it.ts }.thenBy { it.key })
            ?: emptyList()
    }

    private fun parseArticle(json: JSONObject): WikiArticle? {
        val content = json.optString("content")
        if (content.isEmpty()) return null
        val related = mutableListOf<ArticleCandidate>()
        json.optJSONArray("related")?.let { arr ->
            for (i in 0 until arr.length()) {
                val r = arr.optJSONObject(i) ?: continue
                related.add(
                    ArticleCandidate(
                        title = r.optString("title"),
                        url = r.optString("url"),
                        snippet = r.optString("snippet")
                    )
                )
            }
        }
        val images = mutableListOf<WikiImage>()
        json.optJSONArray("images")?.let { arr ->
            for (i in 0 until arr.length()) {
                val img = arr.optJSONObject(i) ?: continue
                images.add(WikiImage(url = img.optString("url"), caption = img.optString("caption")))
            }
        }
        val tables = mutableListOf<WikiTable>()
        json.optJSONArray("tables")?.let { arr ->
            for (i in 0 until arr.length()) {
                val t = arr.optJSONObject(i) ?: continue
                val header = mutableListOf<String>()
                t.optJSONArray("header")?.let { h ->
                    for (j in 0 until h.length()) header.add(h.optString(j))
                }
                val rows = mutableListOf<List<String>>()
                t.optJSONArray("rows")?.let { r ->
                    for (j in 0 until r.length()) {
                        val row = r.optJSONArray(j) ?: continue
                        rows.add((0 until row.length()).map { row.optString(it) })
                    }
                }
                tables.add(WikiTable(header = header, rows = rows))
            }
        }
        val body = mutableListOf<WikiBlock>()
        // Segments written before schema 2 destroyed link spacing; ignore them
        // so saved articles render with correct spacing until re-saved.
        if (json.optInt("schema") >= 2) json.optJSONArray("body")?.let { arr ->
            for (i in 0 until arr.length()) {
                val b = arr.optJSONObject(i) ?: continue
                val segs = mutableListOf<WikiSeg>()
                b.optJSONArray("segments")?.let { s ->
                    for (j in 0 until s.length()) {
                        val seg = s.optJSONObject(j) ?: continue
                        when (seg.optString("kind")) {
                            "link" -> segs.add(
                                WikiSeg.Link(title = seg.optString("title"), text = seg.optString("text"))
                            )
                            else -> segs.add(WikiSeg.Plain(seg.optString("text")))
                        }
                    }
                }
                body.add(
                    WikiBlock(
                        type = b.optString("type"),
                        level = b.optInt("level"),
                        ordered = b.optBoolean("ordered"),
                        number = b.optInt("number"),
                        segments = segs
                    )
                )
            }
        }
        return WikiArticle(
            title = json.optString("title"),
            content = content,
            url = json.optString("url"),
            sourceName = json.optString("sourceName"),
            language = json.optString("language"),
            related = related,
            images = images,
            tables = tables,
            body = body
        )
    }
}
