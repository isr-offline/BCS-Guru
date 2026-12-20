package isr.offlineproject.bcsguru.data

import android.content.Context
import isr.offlineproject.bcsguru.model.Author
import isr.offlineproject.bcsguru.model.AuthorWork
import org.json.JSONArray

object AuthorStore {

    @Volatile
    private var cachedAuthors: List<Author>? = null

    @Volatile
    private var cachedNameIndex: NameIndex? = null

    /** Index of authors by normalized name, so a literary work can link back to its author. */
    private class NameIndex(
        val strict: Map<String, Author>,
        val loose: Map<String, Author>
    )

    /**
     * Load authors from author.json + author_works.json in assets.
     */
    fun getAuthors(context: Context): List<Author> {
        cachedAuthors?.let { return it }

        val authorsJson = JSONArray(readAssetJson(context, "author.json"))
        val worksJson = JSONArray(readAssetJson(context, "author_works.json"))

        // Group works by authorId
        val worksMap = mutableMapOf<String, MutableList<AuthorWork>>()
        for (i in 0 until worksJson.length()) {
            val obj = worksJson.getJSONObject(i)
            val authorId = obj.getString("authorId")
            val work = AuthorWork(
                authorId = authorId,
                name = obj.getString("name"),
                type = obj.getString("type"),
                detail = obj.getString("detail"),
                literaryInfo = obj.optString("literary_info", "")
            )
            worksMap.getOrPut(authorId) { mutableListOf() }.add(work)
        }

        // Parse authors
        val authors = mutableListOf<Author>()
        for (i in 0 until authorsJson.length()) {
            val obj = authorsJson.getJSONObject(i)
            val id = obj.getString("id")

            authors.add(
                Author(
                    id = id,
                    name = obj.getString("name"),
                    period = obj.getString("period"),
                    profession = obj.optString("profession", ""),
                    description = obj.getString("description"),
                    achievement = obj.optString("achievement", ""),
                    icon = iconFromName(obj.getString("icon")),
                    color = colorFromString(obj.getString("color")),
                    works = worksMap[id] ?: emptyList()
                )
            )
        }

        // Sort authors chronologically by parsing the birth year from the period string
        val sortedAuthors = authors.sortedBy { parseYearFromPeriod(it.period) }
        cachedAuthors = sortedAuthors
        return sortedAuthors
    }

    /**
     * Finds the author profile matching a name written in another dataset
     * (e.g. a literary work's `author` field). Tolerates Bengali Unicode spelling
     * variance — see [titleKey] / [looseTitleKey].
     */
    fun findAuthorByName(context: Context, name: String): Author? {
        if (name.isBlank()) return null
        val index = cachedNameIndex ?: buildNameIndex(getAuthors(context)).also { cachedNameIndex = it }
        return index.strict[titleKey(name)] ?: index.loose[looseTitleKey(name)]
    }

    private fun buildNameIndex(authors: List<Author>): NameIndex {
        val strict = HashMap<String, Author>(authors.size * 2)
        val loose = HashMap<String, Author>(authors.size * 2)
        for (author in authors) {
            strict.putIfAbsent(titleKey(author.name), author)
            loose.putIfAbsent(looseTitleKey(author.name), author)
        }
        return NameIndex(strict, loose)
    }
}
