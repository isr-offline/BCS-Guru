package isr.offlineproject.bcsguru.data

import android.content.Context
import isr.offlineproject.bcsguru.model.LiteraryWork
import org.json.JSONArray

object LiteraryWorksStore {

    @Volatile
    private var cachedWorks: List<LiteraryWork>? = null

    @Volatile
    private var cachedIndex: TitleIndex? = null

    /** Index of works by normalized title, so titles can be looked up in O(1). */
    private class TitleIndex(
        val strict: Map<String, List<LiteraryWork>>,
        val loose: Map<String, List<LiteraryWork>>
    )

    fun getLiteraryWorks(context: Context): List<LiteraryWork> {
        cachedWorks?.let { return it }

        val worksJson = JSONArray(readAssetJson(context, "literary_works.json"))
        val works = mutableListOf<LiteraryWork>()

        for (i in 0 until worksJson.length()) {
            val obj = worksJson.getJSONObject(i)
            
            val charsArray = obj.optJSONArray("characters")
            val charsList = mutableListOf<String>()
            if (charsArray != null) {
                for (j in 0 until charsArray.length()) {
                    charsList.add(charsArray.getString(j))
                }
            }

            val quotesArray = obj.optJSONArray("quotations")
            val quotesList = mutableListOf<String>()
            if (quotesArray != null) {
                for (j in 0 until quotesArray.length()) {
                    quotesList.add(quotesArray.getString(j))
                }
            }

            works.add(
                LiteraryWork(
                    id = obj.getString("id"),
                    title = obj.getString("title"),
                    author = obj.getString("author"),
                    publicationYear = obj.getString("publicationYear"),
                    genre = obj.getString("genre"),
                    background = obj.getString("background"),
                    summary = obj.getString("summary"),
                    themeAndTone = obj.getString("themeAndTone"),
                    characters = charsList,
                    quotations = quotesList
                )
            )
        }
        
        cachedWorks = works
        return works
    }

    /**
     * Finds the detailed সাহিত্যকর্ম entry for a work.
     *
     * Author pages list works with their own spelling ("Hamlet", "পুতুল নাচের ইতিকথা"), while this
     * store uses the literary-work spelling ("Hamlet (হ্যামলেট)", "পুঁতুল নাচের ইতিকথা"), so matching
     * goes through [titleKey] first and falls back to the mark-insensitive [looseTitleKey].
     *
     * [authorName] is the name shown on the author page the lookup came from. It is required in
     * practice because the same title can belong to different authors — 'কবর' is both জসীমউদ্দীন's
     * poem and মুনীর চৌধুরী's drama, 'Ulysses' is both Tennyson's poem and Joyce's novel — and
     * linking those across authors would show the wrong summary. When it is supplied, only an entry
     * by the same author matches; pass null to look a title up on its own.
     */
    fun findByTitle(context: Context, title: String, authorName: String? = null): LiteraryWork? {
        if (title.isBlank()) return null
        val index = cachedIndex ?: buildIndex(getLiteraryWorks(context)).also { cachedIndex = it }
        val candidates = index.strict[titleKey(title)]
            ?: index.loose[looseTitleKey(title)]
            ?: return null
        if (authorName == null) return candidates.firstOrNull()
        return candidates.firstOrNull { isSameAuthorName(it.author, authorName) }
    }

    private fun buildIndex(works: List<LiteraryWork>): TitleIndex {
        val strict = HashMap<String, MutableList<LiteraryWork>>(works.size * 2)
        val loose = HashMap<String, MutableList<LiteraryWork>>(works.size * 2)
        for (work in works) {
            strict.getOrPut(titleKey(work.title)) { mutableListOf() }.add(work)
            loose.getOrPut(looseTitleKey(work.title)) { mutableListOf() }.add(work)
        }
        return TitleIndex(strict, loose)
    }
}
