package isr.offlineproject.bcsguru.data

import isr.offlineproject.bcsguru.utils.NetworkGate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Free, keyless AI answer engine for the web-search sheet.
 *
 * No API key, no sign-in, no captcha — backed by public Wikimedia / DuckDuckGo
 * endpoints. Search order:
 *  1. Direct title hit on the cleaned topic (Wikipedia REST `page/summary`,
 *     which also resolves redirects like "Red Planet" → Mars).
 *  2. Wikipedia full-text search (action=query&list=search) for natural-language
 *     question sentences that prefix search cannot resolve.
 *  3. Wikipedia `opensearch` prefix matching for short topic keywords.
 *  4. DuckDuckGo Instant Answer API as a final fallback.
 *
 * The REST summary's lead-section extract is a curated, cited answer.
 * Bangla queries automatically hit bn.wikipedia.org; everything else uses English.
 */
data class AiAnswer(
    val title: String = "",
    val summary: String = "",
    val sourceUrl: String = "",
    val sourceName: String = "",
    val sourceLanguage: String = "",
    val relatedLinks: List<Pair<String, String>> = emptyList(),
    /** Alternate articles from the same search, so the user can pick a different result. */
    val candidates: List<ArticleCandidate> = emptyList()
) {
    val hasContent: Boolean get() = summary.isNotBlank()
}

/** A single Wikipedia search result the user can open or swap in as the answer. */
data class ArticleCandidate(
    val title: String = "",
    val url: String = "",
    val snippet: String = ""
)

/** An article image (thumbnail URL + its caption, when available). */
data class WikiImage(
    val url: String = "",
    val caption: String = ""
)

/** A rendered data table extracted from the article's HTML. */
data class WikiTable(
    val header: List<String> = emptyList(),
    val rows: List<List<String>> = emptyList()
) {
    val hasContent: Boolean get() = header.isNotEmpty() || rows.isNotEmpty()
}

/** One piece of inline article text: either plain text or a tappable link. */
sealed interface WikiSeg {
    data class Plain(val text: String) : WikiSeg
    data class Link(val title: String, val text: String) : WikiSeg
}

/**
 * One block of the article body parsed from the rendered HTML: a heading
 * (level 2..4), a paragraph, or a list item (ordered/unordered).
 */
data class WikiBlock(
    val type: String,          // "h2" | "h3" | "h4" | "p" | "li"
    val level: Int = 0,        // heading depth for h2/h3/h4
    val ordered: Boolean = false,
    val number: Int = 0,       // 1-based number for ordered list items
    val segments: List<WikiSeg> = emptyList()
)

/** A full Wikipedia article (plain text) for reading-mode display. */
data class WikiArticle(
    val title: String = "",
    val content: String = "",
    val url: String = "",
    val sourceName: String = "",
    val language: String = "",
    /** Related articles (e.g. the "আরও দেখুন" section) the reader can jump to. */
    val related: List<ArticleCandidate> = emptyList(),
    /** Article images (lead first) with captions, for the reading view. */
    val images: List<WikiImage> = emptyList(),
    /** Data tables (infoboxes, lists, stats) extracted from the article HTML. */
    val tables: List<WikiTable> = emptyList(),
    /**
     * Structured body blocks (headings / paragraphs / list items) with inline
     * links preserved, parsed from the rendered HTML. Empty when unavailable
     * (e.g. older saved articles) — the reader falls back to [content].
     */
    val body: List<WikiBlock> = emptyList()
) {
    val hasContent: Boolean get() = content.isNotBlank()
}

object FreeAiSearch {

    private const val CONNECT_TIMEOUT_MS = 8_000
    private const val READ_TIMEOUT_MS = 15_000
    // The rendered-HTML parse response for big featured articles (সিন্ধু সভ্যতা
    // ~590KB, শেখ মুজিবুর রহমান ~1.2MB) needs longer than the default 15s on
    // slow connections — otherwise the whole media/body/images fetch aborts.
    private const val MEDIA_READ_TIMEOUT_MS = 30_000
    // Total wall-clock budget for ONE article's media fetch — BOTH attempts must
    // fit inside it. Without it, a slow connection lets the first 30s attempt
    // and a full second 30s retry run back-to-back: a minute of spinner before
    // degrading to the lead image. The budget makes the retry use only the time
    // actually left and fall back (leadOnlyMedia) quickly instead.
    private const val MEDIA_FETCH_BUDGET_MS = 35_000
    private const val MAX_SUMMARY_FETCHES = 6
    private const val MAX_ARTICLE_FETCHES = 8
    private const val MAX_MEDIA_CHARS = 1_500_000
    private const val MAX_INLINE_IMAGES = 6
    private const val MAX_GALLERY_IMAGES = 8
    private const val MAX_TABLES = 3
    private const val MAX_TABLE_ROWS = 25
    private const val MAX_TABLE_COLS = 9

    private const val USER_AGENT = "BCSGuru/1.0 (offline study app; education only)"

    /**
     * Strips `== Section ==` wikitext markers that explaintext keeps, and
     * guarantees each marker lands on its OWN paragraph (blank line after).
     * explaintext often joins a header to the following paragraph with a single
     * newline (`== কালনির্ণয় ==\nস্যার জন মার্শালের…`) — without the blank
     * line the plain-text fallback merges them and the heading stops being
     * detected, rendering as a plain non-bold line.
     */
    fun stripSectionMarkers(text: String): String =
        text.replace(Regex("(?m)^=+\\s*(.*?)\\s*=+\\s*$\\n?"), "$1\n\n")
            .replace(Regex("\\n{3,}"), "\n\n")

    /** Searches the web and returns a summarized AI-style answer. Never throws. */
    suspend fun search(query: String): AiAnswer = withContext(Dispatchers.IO) {
        val cleaned = query.trim().trimEnd('?', '।', '.', '!')
        if (cleaned.isEmpty()) return@withContext AiAnswer()

        val language = detectLanguage(cleaned)
        val wiki = wikipediaAnswer(cleaned, language)
        if (wiki.hasContent) return@withContext wiki

        // Wikipedia missed → try DuckDuckGo instant answers.
        duckDuckGoAnswer(cleaned, language)
    }

    /**
     * Fetches the summary for one specific article — used when the user picks an
     * alternate search result from the candidates list. Never throws.
     */
    suspend fun summaryFor(title: String, language: String): AiAnswer? =
        withContext(Dispatchers.IO) { summaryFromTitle(language, title) }

    /**
     * Fetches the FULL plain-text Wikipedia article for a topic (reading view).
     * Handles syllabus-style topic names like "প্রথম বিশ্বযুদ্ধ (১৯১৪-১৯১৮)" by
     * stripping parenthetical suffixes, skips disambiguation pages, and retries
     * transient network failures. Never throws.
     */
    suspend fun fullArticle(query: String): WikiArticle? = withContext(Dispatchers.IO) {
        val trimmed = query.trim().trimEnd('?', '।', '.', '!')
        if (trimmed.isEmpty()) return@withContext null
        val language = detectLanguage(trimmed)

        // Syllabus topics often carry suffixes like "প্রথম বিশ্বযুদ্ধ (১৯১৪-১৯১৮)".
        val bare = trimmed.replace(Regex("\\([^)]*\\)"), "").trim()
        if (bare.isEmpty()) return@withContext null
        val clean = cleanQuery(bare)

        // Collect search results once — used for both resolution and alternates.
        val osResults =
            if (clean.isNotBlank()) opensearchCandidates(language, clean) else emptyList()
        val ftResults = mutableListOf<ArticleCandidate>()
        ftResults.addAll(fulltextCandidates(language, bare).take(3))
        if (bare != trimmed) ftResults.addAll(fulltextCandidates(language, trimmed).take(3))
        val alternates = (osResults + ftResults).distinctBy { it.title }

        // Ordered candidates: direct titles first, then prefix, then full-text.
        val candidates = mutableListOf<String>()
        if (bare.isNotBlank()) candidates.add(bare)
        if (clean.isNotBlank() && clean != bare) candidates.add(clean)
        candidates.addAll(osResults.map { it.title })
        candidates.addAll(ftResults.map { it.title })

        // Budget the extract fetches so a dead-slow network can't hang forever.
        var fetches = 0
        val seen = mutableSetOf<String>()
        for (title in candidates) {
            if (title.isBlank() || !seen.add(title)) continue
            if (fetches >= MAX_ARTICLE_FETCHES) break
            fetches++
            val extract = fetchFullExtract(language, title) ?: continue
            val media = fetchArticleMedia(language, extract.first)
            return@withContext buildArticle(
                language, extract.first, extract.second, alternates,
                media.images, media.tables, media.body
            )
        }
        null
    }

    /**
     * Fetches the full article for a KNOWN title (no topic resolution) — used
     * when the reader jumps to a related article, opens a pinned default, or
     * self-heals a saved article. Never throws.
     */
    suspend fun articleForTitle(title: String, language: String): WikiArticle? =
        withContext(Dispatchers.IO) {
            val extract = fetchFullExtract(language, title) ?: return@withContext null
            val media = fetchArticleMedia(language, extract.first)
            // Secondary wikis (related jumps, saved articles) need related
            // articles too: search alternates back up the "আরও দেখুন"/"See also"
            // section when the article has none — exactly like the primary topic
            // path, so a related jump never lands on a dead-end article.
            val alternates = (opensearchCandidates(language, title) +
                fulltextCandidates(language, title))
                .distinctBy { it.title }
            buildArticle(
                language, extract.first, extract.second, alternates,
                media.images, media.tables, media.body
            )
        }

    /**
     * Resolves the same article in the OTHER language (Bengali <-> English) via
     * the langlinks API, so the reader can offer a language switch. Returns the
     * counterpart title or null when no translation exists. Never throws.
     */
    suspend fun counterpartTitle(language: String, title: String): String? =
        withContext(Dispatchers.IO) {
            val target = if (language == "bn") "en" else "bn"
            val url = "https://$language.wikipedia.org/w/api.php" +
                "?action=query&prop=langlinks&lllimit=1" +
                "&lllang=$target&titles=${enc(title)}&format=json&redirects=1"
            val body = httpGet(url) ?: return@withContext null
            try {
                val pages = JSONObject(body)
                    .optJSONObject("query")
                    ?.optJSONObject("pages")
                    ?: return@withContext null
                val keys = pages.keys()
                while (keys.hasNext()) {
                    val page = pages.optJSONObject(keys.next()) ?: continue
                    val links = page.optJSONArray("langlinks") ?: continue
                    for (i in 0 until links.length()) {
                        val t = links.optJSONObject(i)?.optString("*")
                        if (!t.isNullOrBlank()) return@withContext t
                    }
                }
                null
            } catch (_: Exception) {
                null
            }
        }

    /** Bangla script detection → bn.wikipedia.org, otherwise en. */
    private fun detectLanguage(text: String): String {
        for (ch in text) {
            if (ch.code in 0x0980..0x09FF) return "bn"
        }
        return "en"
    }

    // ── Wikipedia ─────────────────────────────────────────────────────────────

    private fun wikipediaAnswer(query: String, language: String): AiAnswer {
        val cleaned = cleanQuery(query)
        val attempts = listOf(cleaned, query).filter { it.isNotBlank() }.distinct()
        var summaryFetches = 0

        // Alternate results gathered from every search tier (cheap search calls,
        // no summary fetches) so the list stays complete no matter which tier hits.
        val candidates = LinkedHashMap<String, ArticleCandidate>()
        fun collect(results: List<ArticleCandidate>) {
            for (c in results) {
                if (c.title.isNotBlank() && !candidates.containsKey(c.title)) {
                    candidates[c.title] = c
                }
            }
        }
        for (attempt in attempts) collect(fulltextCandidates(language, attempt))
        if (cleaned.isNotBlank()) collect(opensearchCandidates(language, cleaned))
        val allCandidates = candidates.values.toList()

        // Caps total summary API calls across all tiers so a slow network can
        // never leave the loading spinner hanging for minutes.
        fun fetch(title: String): AiAnswer? {
            if (summaryFetches >= MAX_SUMMARY_FETCHES) return null
            summaryFetches++
            return summaryFromTitle(language, title)
        }

        fun withAlternates(answer: AiAnswer): AiAnswer {
            // Exclude the primary article itself so the list only shows real alternates.
            // Compared by normalized URL slug (not title) so redirects resolve, e.g.
            // searching "Red Planet" returns the "Mars" article.
            val primary = normalizeWikiSlug(answer.sourceUrl)
            return answer.copy(
                candidates = allCandidates.filter { normalizeWikiSlug(it.url) != primary }
            )
        }

        // 1) Direct hit on the topic title — Wikipedia resolves redirects, e.g.
        //    "জাতিসংঘ" → its article, "National anthem of Bangladesh" →
        //    "Amar Sonar Bangla". Cheapest and most precise path.
        if (cleaned.isNotBlank()) {
            fetch(cleaned)?.let { return withAlternates(it) }
        }

        // 2) Full-text search — handles natural-language question sentences
        //    ("বাংলাদেশের জাতীয় সংসদে কতটি আসন রয়েছে?") that prefix search
        //    cannot resolve. Try the cleaned topic first, then the raw sentence.
        for (attempt in attempts) {
            for (title in fulltextTitles(language, attempt)) {
                fetch(title)?.let { return withAlternates(it) }
            }
        }

        // 3) Prefix search for short topic queries ("বাংলা ভাষা আন্দোলন").
        if (cleaned.isNotBlank()) {
            for (title in opensearchTitles(language, cleaned)) {
                fetch(title)?.let { return withAlternates(it) }
            }
        }
        return AiAnswer(candidates = allCandidates)
    }

    /**
     * Fetches the summary for a title and builds an [AiAnswer] if it has a real
     * extract. Returns null for disambiguation pages and missing articles.
     */
    private fun summaryFromTitle(language: String, title: String): AiAnswer? {
        val summary = wikiSummary(language, title) ?: return null
        if (summary.optString("type") == "disambiguation") return null
        val extract = summary.optString("extract").trim()
        if (extract.isEmpty()) return null
        val desktop = summary.optJSONObject("content_urls")
            ?.optJSONObject("desktop")
        val pageUrl = desktop?.optString("page").orEmpty()
        val prettyTitle = summary.optString("title")
            .ifEmpty { title }
            .replace(Regex("<[^>]+>"), "") // strip any HTML in display titles
        return AiAnswer(
            title = prettyTitle,
            summary = extract,
            sourceUrl = pageUrl,
            sourceName = "উইকিপিডিয়া",
            sourceLanguage = language,
            relatedLinks = listOf(prettyTitle to pageUrl)
        )
    }

    /**
     * Strips Bangla/English question particles so Wikipedia search matches the
     * topic itself. E.g. "বাংলাদেশের জাতীয় সংসদে কতটি আসন রয়েছে?" →
     * "বাংলাদেশের জাতীয় সংসদে আসন রয়েছে", "Who wrote X?" → "wrote X".
     */
    private fun cleanQuery(query: String): String {
        val banglaQuestionWords = listOf(
            "কোনটি", "কোনটা", "কোন্", "কোন", "কতজন", "কতটি", "কতটা", "কত",
            "কীভাবে", "কী", "কি", "কবে", "কেন", "কোথায়", "কোথা", "কাকে", "কাদের",
            "কারা", "কিসের", "কীসের", "হয়", "হল", "হবে", "নয়", "সালে", "সাল",
            "রয়েছে", "আছে", "করা", "করে", "উল্লেখ", "বলে"
        )
        val englishQuestionWords = listOf(
            "which", "what", "when", "where", "who", "whom", "whose", "why",
            "how", "is", "are", "was", "were", "do", "does", "did", "the", "of", "in", "on"
        )
        var out = query.trim().trimEnd('?', '।', '.', '!', ':')
        for (w in banglaQuestionWords) {
            out = out.replace(Regex("(?<=^|\\s)$w(?=\\s|$)"), " ")
        }
        for (w in englishQuestionWords) {
            out = Regex("(?<=^|\\s)${Regex.escape(w)}(?=\\s|$)", RegexOption.IGNORE_CASE)
                .replace(out, " ")
        }
        return out.trim().replace(Regex("\\s{2,}"), " ")
    }

    /** Returns up to 4 candidate article titles via prefix search. */
    private fun opensearchTitles(language: String, query: String): List<String> =
        opensearchCandidates(language, query).map { it.title }

    /**
     * Wikipedia full-text search (action=query&list=search) returning titles.
     * Handles full question sentences like "বাংলাদেশের জাতীয় সংসদে কতটি আসন রয়েছে?"
     * which prefix-based opensearch cannot resolve.
     */
    private fun fulltextTitles(language: String, query: String): List<String> =
        fulltextCandidates(language, query).map { it.title }

    /**
     * Full-text search results as [ArticleCandidate]s — title, article URL and an
     * HTML-stripped snippet, so the UI can list alternates next to the answer.
     */
    private fun fulltextCandidates(language: String, query: String): List<ArticleCandidate> {
        val url = "https://$language.wikipedia.org/w/api.php" +
            "?action=query&list=search" +
            "&srsearch=${enc(query)}" +
            "&srlimit=5&srnamespace=0&format=json"
        val body = httpGet(url) ?: return emptyList()
        return try {
            val search = JSONObject(body)
                .optJSONObject("query")
                ?.optJSONArray("search")
                ?: return emptyList()
            val out = mutableListOf<ArticleCandidate>()
            for (i in 0 until search.length()) {
                val obj = search.optJSONObject(i) ?: continue
                val title = obj.optString("title")
                if (title.isEmpty()) continue
                out.add(
                    ArticleCandidate(
                        title = title,
                        url = articleUrl(language, title),
                        snippet = stripHtml(obj.optString("snippet"))
                    )
                )
            }
            out
        } catch (_: Exception) {
            emptyList()
        }
    }

    /** Opensearch results — Wikipedia returns real article URLs and descriptions. */
    private fun opensearchCandidates(language: String, query: String): List<ArticleCandidate> {
        val url = "https://$language.wikipedia.org/w/api.php" +
            "?action=opensearch" +
            "&search=${enc(query)}" +
            "&limit=4&namespace=0&format=json"
        val body = httpGet(url) ?: return emptyList()
        return try {
            val arr = JSONArray(body)
            if (arr.length() < 4) return emptyList()
            val titles = arr.getJSONArray(1)
            val descriptions = arr.getJSONArray(2)
            val urls = arr.getJSONArray(3)
            val out = mutableListOf<ArticleCandidate>()
            for (i in 0 until titles.length()) {
                val title = titles.getString(i)
                if (title.isEmpty()) continue
                out.add(
                    ArticleCandidate(
                        title = title,
                        url = urls.optString(i),
                        snippet = stripHtml(descriptions.optString(i))
                    )
                )
            }
            out
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun articleUrl(language: String, title: String): String =
        "https://$language.wikipedia.org/wiki/${enc(title.replace(' ', '_'))}"

    private fun stripHtml(text: String): String =
        text.replace(Regex("<[^>]+>"), "")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .trim()

    /**
     * Fetches the full plain-text extract (prop=extracts|pageprops&explaintext)
     * for a title, following redirects. Returns (resolved title, content) or
     * null for missing / disambiguation pages. Retries once on transient
     * failures so a flaky network doesn't abort the whole lookup.
     */
    private fun fetchFullExtract(language: String, title: String): Pair<String, String>? {
        val url = "https://$language.wikipedia.org/w/api.php" +
            "?action=query&prop=extracts|pageprops&explaintext=1" +
            "&titles=${enc(title)}&format=json&redirects=1&exlimit=1"
        var body = httpGet(url)
        if (body == null) {
            // One retry with a short backoff so transient rate-limit (429) hiccups
            // and flaky-network blips don't abort the whole lookup.
            try { Thread.sleep(400) } catch (_: InterruptedException) {}
            body = httpGet(url)
        }
        body ?: return null
        return try {
            val pages = JSONObject(body)
                .optJSONObject("query")
                ?.optJSONObject("pages")
                ?: return null
            val keys = pages.keys()
            while (keys.hasNext()) {
                val page = pages.optJSONObject(keys.next()) ?: continue
                if (page.has("missing")) continue
                // Disambiguation pages list unrelated topics — skip them.
                if (page.optJSONObject("pageprops")?.has("disambiguation") == true) return null
                val extract = page.optString("extract").trim()
                if (extract.isEmpty()) continue
                return page.optString("title").ifEmpty { title } to extract
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Builds the reading-model [WikiArticle]: strips the `== section ==` markers
     * that `explaintext` keeps, gathers related articles from the
     * "আরও দেখুন"/"See also" section (falling back to search alternates), and
     * attaches the article images + data tables for the reading view.
     */
    private fun buildArticle(
        language: String,
        resolvedTitle: String,
        content: String,
        alternates: List<ArticleCandidate>,
        images: List<WikiImage> = emptyList(),
        tables: List<WikiTable> = emptyList(),
        body: List<WikiBlock> = emptyList()
    ): WikiArticle {
        val cleanContent = stripSectionMarkers(content)
        val related = parseRelated(content, language, resolvedTitle)
            .ifEmpty { alternates.filter { it.title != resolvedTitle } }
        return WikiArticle(
            title = resolvedTitle,
            content = cleanContent,
            url = articleUrl(language, resolvedTitle),
            sourceName = "উইকিপিডিয়া",
            language = language,
            related = related.take(10),
            images = images,
            tables = tables,
            body = body
        )
    }

    /** Images, tables and body blocks parsed from one article HTML fetch. */
    private data class ArticleMedia(
        val images: List<WikiImage> = emptyList(),
        val tables: List<WikiTable> = emptyList(),
        val body: List<WikiBlock> = emptyList()
    )

    private fun emptyMedia(): ArticleMedia = ArticleMedia()

    /**
     * Fetches the RENDERED article HTML (action=parse&prop=text) — the one call
     * that resolves templates, so tables, images and body links are final.
     * Extracts up to [MAX_INLINE_IMAGES] images (200-1200px, non-SVG, junk-name
     * filtered), up to [MAX_TABLES] real data tables, and the structured body
     * blocks with inline links. Best-effort: any failure returns empty media
     * and the reader simply shows the plain-text article.
     */
    private fun fetchArticleMedia(
        language: String,
        title: String
    ): ArticleMedia {
        val url = "https://$language.wikipedia.org/w/api.php" +
            "?action=parse&page=${enc(title)}&prop=text&format=json" +
            "&redirects=1&disableeditsection=1&disabletoc=1"
        // Big articles need the longer timeout; retry once on a transient blip
        // so a flaky network doesn't drop the body, images AND tables together.
        // BOTH attempts AND the lead-image fallback share one monotonic budget:
        // every step is clamped to the time still left (budgetedTimeouts), so a
        // slow connection degrades to the hero image in ~35s instead of spinning
        // for up to a minute.
        val deadline = System.nanoTime() + MEDIA_FETCH_BUDGET_MS * 1_000_000L
        val (read1, connect1) = budgetedTimeouts(
            deadline, System.nanoTime(), MEDIA_READ_TIMEOUT_MS, CONNECT_TIMEOUT_MS
        )
        var body = httpGet(url, read1, connect1)
        if (body == null) {
            try { Thread.sleep(400) } catch (_: InterruptedException) {}
            val (read2, connect2) = budgetedTimeouts(
                deadline, System.nanoTime(), MEDIA_READ_TIMEOUT_MS, CONNECT_TIMEOUT_MS
            )
            body = httpGet(url, read2, connect2)
        }
        // Whatever goes wrong (fetch timeout, oversized response, parse failure),
        // never return completely empty: fall back to the cheap REST lead image
        // so the reader always shows at least the hero picture.
        if (body == null) return leadOnlyMedia(language, title, deadline)
        val media = try {
            val html = JSONObject(body)
                .optJSONObject("parse")
                ?.optJSONObject("text")
                ?.optString("*")
            if (html.isNullOrBlank()) return leadOnlyMedia(language, title, deadline)
            // The cap applies to the RENDERED HTML, not the JSON wrapper — the
            // raw response for a big featured article is ~1.7x the HTML size due
            // to JSON escaping (শেখ মুজিবুর রহমান: 2.0MB JSON vs 1.17MB HTML), so
            // checking the raw body wrongly discarded articles that were fine.
            if (html.length > MAX_MEDIA_CHARS) {
                // Genuinely oversized page: skip the heavy parse and pull a small
                // photo gallery from the cheap images API instead of a lone lead.
                val gallery = galleryFromImagesApi(language, title, deadline)
                if (gallery.isNotEmpty()) return ArticleMedia(images = gallery)
                return leadOnlyMedia(language, title, deadline)
            }
            ArticleMedia(
                images = parseImagesFromHtml(html),
                tables = parseTablesFromHtml(html, title),
                body = parseBodyBlocks(html)
            )
        } catch (_: Exception) {
            emptyMedia()
        }
        // Degraded path: if the heavy parse yielded nothing, still show the lead
        // picture from the cheap REST summary so the reader isn't a wall of text.
        if (media.images.isEmpty() && media.body.isEmpty() && media.tables.isEmpty()) {
            return leadOnlyMedia(language, title, deadline)
        }
        return media
    }

    /**
     * Lead picture only — the fallback when the heavy media parse can't run.
     * Shares the same [deadline] as the heavy fetch, so this extra REST call is
     * clamped to the time still left and can't push the total past the budget.
     */
    private fun leadOnlyMedia(language: String, title: String, deadline: Long): ArticleMedia {
        val lead = leadImageFromSummary(language, title, deadline) ?: return emptyMedia()
        return ArticleMedia(images = listOf(lead))
    }

    /** Lead image from the lightweight REST summary — budget-clamped like the rest. */
    private fun leadImageFromSummary(
        language: String,
        title: String,
        deadline: Long
    ): WikiImage? {
        val (read, connect) = budgetedTimeouts(
            deadline, System.nanoTime(), READ_TIMEOUT_MS, CONNECT_TIMEOUT_MS
        )
        val summary = wikiSummary(language, title, read, connect) ?: return null
        val thumb = summary.optJSONObject("thumbnail") ?: return null
        val url = thumb.optString("source")
        if (url.isBlank()) return null
        return WikiImage(url = url, caption = "")
    }

    /**
     * Fetches up to [MAX_GALLERY_IMAGES] real photo thumbnails for a page via
     * generator=images + imageinfo (iiurlwidth=400) — one cheap API call that
     * yields direct upload.wikimedia.org thumb URLs. Used when the rendered
     * HTML exceeds the parse cap so huge articles still get a picture strip.
     * Budget-clamped like every other fetch here; empty on any failure.
     */
    private fun galleryFromImagesApi(
        language: String,
        title: String,
        deadline: Long
    ): List<WikiImage> {
        val (read, connect) = budgetedTimeouts(
            deadline, System.nanoTime(), READ_TIMEOUT_MS, CONNECT_TIMEOUT_MS
        )
        val url = "https://$language.wikipedia.org/w/api.php" +
            "?action=query&generator=images&gimlimit=16" +
            "&prop=imageinfo&iiprop=url&iiurlwidth=400" +
            "&titles=${enc(title)}&format=json&redirects=1"
        val body = httpGet(url, read, connect) ?: return emptyList()
        return try {
            val pages = JSONObject(body)
                .optJSONObject("query")
                ?.optJSONObject("pages")
                ?: return emptyList()
            val thumbs = mutableListOf<String>()
            // generator=images returns pages in arbitrary order — sort by numeric
            // page id for a stable strip.
            val keys = pages.keys().asSequence().toList()
                .sortedBy { it.toIntOrNull() ?: Int.MAX_VALUE }
            for (key in keys) {
                val t = pages.optJSONObject(key)
                    ?.optJSONArray("imageinfo")
                    ?.optJSONObject(0)
                    ?.optString("thumburl")
                if (!t.isNullOrBlank()) thumbs.add(t)
            }
            pickGalleryThumbs(thumbs, MAX_GALLERY_IMAGES)
        } catch (_: Exception) {
            emptyList()
        }
    }

    /**
     * Picks up to [max] real photo thumbnails from candidate URLs: drops SVGs,
     * logo/icon/UI files, and duplicates, keeping first-seen order. Pure and
     * internal so the filtering is unit-testable offline.
     */
    internal fun pickGalleryThumbs(thumbs: List<String>, max: Int): List<WikiImage> {
        val out = mutableListOf<WikiImage>()
        val seen = mutableSetOf<String>()
        for (thumb in thumbs) {
            if (out.size >= max) break
            if (thumb.isBlank()) continue
            if (".svg" in thumb.substringBefore('?')) continue
            if (IMAGE_JUNK_RE.containsMatchIn(thumb)) continue
            if (!seen.add(thumb)) continue
            out.add(WikiImage(url = thumb, caption = ""))
        }
        return out
    }

    /**
     * Clamps connect/read timeouts to the time left before [deadlineNanos]
     * (never below 1ms — an exhausted budget fails fast instead of hanging, and
     * a 0ms timeout would mean "infinite" to HttpURLConnection). Monotonic
     * [System.nanoTime] values; kept pure and internal so the budget math is
     * unit-testable offline.
     */
    internal fun budgetedTimeouts(
        deadlineNanos: Long,
        nowNanos: Long,
        baseReadMs: Int,
        baseConnectMs: Int
    ): Pair<Int, Int> {
        val leftMs = ((deadlineNanos - nowNanos) / 1_000_000).coerceAtLeast(1)
        return minOf(baseReadMs.toLong(), leftMs).toInt() to
            minOf(baseConnectMs.toLong(), leftMs).toInt()
    }

    /**
     * Parses the article body from rendered HTML into ordered blocks: headings
     * (h2-h4), paragraphs (p) and list items (ul/ol > li), with inline links
     * kept as [WikiSeg.Link]. Navbox bodies ("v t e" / "দে স") and CSS blobs
     * are skipped; the infobox title row is dropped. Best-effort and bounded.
     */
    internal fun parseBodyBlocks(html: String): List<WikiBlock> {
        // Drop style/script and tables (handled separately) so their text can't
        // leak into body paragraphs.
        val clean = html
            .replace(Regex("<style[^>]*>.*?</style>", RegexOption.DOT_MATCHES_ALL), " ")
            .replace(Regex("<script[^>]*>.*?</script>", RegexOption.DOT_MATCHES_ALL), " ")
            .replace(Regex("<table[^>]*>.*?</table>", RegexOption.DOT_MATCHES_ALL), " ")
            .replace(Regex("<figure[^>]*>.*?</figure>", RegexOption.DOT_MATCHES_ALL), " ")
        val navbox = Regex("(v\\s*t\\s*e|দে\\s*স|\\.mw-parser-output)", RegexOption.IGNORE_CASE)

        val blocks = mutableListOf<WikiBlock>()
        val headingRe = Regex("<h([234])[^>]*>(.*?)</h[234]>", RegexOption.DOT_MATCHES_ALL)
        val paraRe = Regex("<p[^>]*>(.*?)</p>", RegexOption.DOT_MATCHES_ALL)
        val listRe = Regex("<(ul|ol)[^>]*>(.*?)</\\1>", RegexOption.DOT_MATCHES_ALL)
        val itemRe = Regex("<li[^>]*>(.*?)</li>", RegexOption.DOT_MATCHES_ALL)
        // Definition lists and block quotes also carry real prose that the
        // explaintext content used to include.
        val dlRe = Regex("<dl[^>]*>(.*?)</dl>", RegexOption.DOT_MATCHES_ALL)
        val ddRe = Regex("<dd[^>]*>(.*?)</dd>", RegexOption.DOT_MATCHES_ALL)
        val quoteRe = Regex("<blockquote[^>]*>(.*?)</blockquote>", RegexOption.DOT_MATCHES_ALL)

        // Walk the HTML in document order so headings, paragraphs and lists
        // keep their relative positions (a single combined regex alternation
        // would collapse order across types).
        var pos = 0
        var orderedCounter = 0
        val matchers = listOf(
            headingRe to 0,
            paraRe to 1,
            listRe to 2,
            dlRe to 3,
            quoteRe to 4
        )
        while (true) {
            val found = matchers.mapNotNull { (re, kind) ->
                val m = re.find(clean, pos) ?: return@mapNotNull null
                Pair(m, kind)
            }.minByOrNull { it.first.range.first } ?: break

            val (m, kind) = found
            val nextPos = m.range.last + 1
            // Capture the content group per kind: heading content is group 2
            // (group 1 is the <h[234]> level digit!), paragraph content is
            // group 1, list content is group 2.
            val raw = when (kind) {
                0, 2, 3, 4 -> m.groupValues[2]
                else -> m.groupValues[1]
            }

            when (kind) {
                0 -> {
                    val text = cleanCell(raw)
                    if (text.isNotBlank() && !navbox.containsMatchIn(text)) {
                        blocks.add(WikiBlock(type = "h${m.groupValues[1]}", level = m.groupValues[1].toInt(), segments = listOf(WikiSeg.Plain(text))))
                    }
                }
                1 -> {
                    val segs = parseSegments(raw)
                    val joined = segsText(segs)
                    if (joined.isNotBlank() && !navbox.containsMatchIn(joined)) {
                        blocks.add(WikiBlock(type = "p", segments = segs))
                    }
                }
                2 -> {
                    // ul/ol — parse each <li> as its own block item.
                    val ordered = m.groupValues[1] == "ol"
                    if (ordered) orderedCounter = 0
                    itemRe.findAll(raw).forEach { im ->
                        val segs = parseSegments(im.groupValues[1])
                        val joined = segsText(segs).trim()
                        // Skip navbox markers — including their split Bengali form
                        // ("দে" / "স" as separate <li> items).
                        val isNavboxItem = joined.isEmpty() ||
                            navbox.containsMatchIn(joined) ||
                            joined in setOf("দে", "স", "v", "t", "e", "দেখুন", "সম্পাদনা")
                        if (!isNavboxItem) {
                            orderedCounter++
                            blocks.add(
                                WikiBlock(
                                    type = "li",
                                    ordered = ordered,
                                    number = if (ordered) orderedCounter else 0,
                                    segments = segs
                                )
                            )
                        }
                    }
                }
                3 -> {
                    // dl — each <dd> term/definition becomes a list item.
                    ddRe.findAll(raw).forEach { dm ->
                        val segs = parseSegments(dm.groupValues[1])
                        if (segsText(segs).isNotBlank()) {
                            blocks.add(WikiBlock(type = "li", ordered = false, segments = segs))
                        }
                    }
                }
                4 -> {
                    val segs = parseSegments(raw)
                    if (segsText(segs).isNotBlank()) {
                        blocks.add(WikiBlock(type = "p", segments = segs))
                    }
                }
            }
            if (nextPos <= pos) break
            pos = nextPos
            if (blocks.size >= 120) break
        }
        return blocks
    }

    /** Non-article namespaces whose links render as plain text, not taps. */
    private val NON_ARTICLE_NAMESPACES = listOf(
        "Template:", "Template talk:", "Special:", "Category:", "Category talk:",
        "File:", "File talk:", "Wikipedia:", "Help:", "Portal:", "Talk:",
        "User:", "Module:", "Draft:", "Book:", "TimedText:"
    )

    /**
     * Splits inline HTML into plain/link segments, stripping tags + entities.
     * Source whitespace around links is PRESERVED (each segment keeps its own
     * spaces) so the reader renders "are <link>nouns</link> here" with natural
     * spacing instead of gluing words together; [normalizeSegments] then trims
     * the paragraph edges and collapses runs of spaces.
     */
    internal fun parseSegments(raw: String): List<WikiSeg> {
        val out = mutableListOf<WikiSeg>()
        val linkRe = Regex("<a[^>]+href=\"(/wiki/[^\"]+)\"[^>]*>(.*?)</a>", RegexOption.DOT_MATCHES_ALL)
        var last = 0
        for (m in linkRe.findAll(raw)) {
            val before = raw.substring(last, m.range.first)
            out.add(WikiSeg.Plain(cleanInline(before)))
            val title = decodeWikiTitle(m.groupValues[1])
            val text = cleanInline(m.groupValues[2]).trim()
            if (text.isNotBlank()) {
                // Non-article links (templates, special pages) stay readable but
                // are NOT tappable.
                if (title.isNotBlank() &&
                    NON_ARTICLE_NAMESPACES.none { title.startsWith(it, ignoreCase = true) }
                ) {
                    out.add(WikiSeg.Link(title = title, text = text))
                } else {
                    out.add(WikiSeg.Plain(text))
                }
            }
            last = m.range.last + 1
        }
        out.add(WikiSeg.Plain(cleanInline(raw.substring(last))))
        return normalizeSegments(out)
    }

    /**
     * Normalizes a parsed segment list for rendering: drops empty pieces, merges
     * adjacent plain text so space-collapsing can cross tag boundaries, collapses
     * runs of spaces to a single space, and trims the paragraph's leading and
     * trailing whitespace. Idempotent — safe to re-run on saved segments.
     */
    internal fun normalizeSegments(segs: List<WikiSeg>): List<WikiSeg> {
        if (segs.isEmpty()) return segs
        val merged = mutableListOf<WikiSeg>()
        for (s in segs) {
            val prev = merged.lastOrNull()
            if (s is WikiSeg.Plain && prev is WikiSeg.Plain) {
                merged[merged.lastIndex] = WikiSeg.Plain(prev.text + s.text)
            } else {
                merged.add(s)
            }
        }
        val cleaned = mutableListOf<WikiSeg>()
        val spaceRun = Regex(" {2,}")
        for (s in merged) {
            if (s is WikiSeg.Plain) {
                val t = spaceRun.replace(s.text, " ")
                if (t.isNotEmpty()) cleaned.add(WikiSeg.Plain(t))
            } else {
                cleaned.add(s)
            }
        }
        if (cleaned.isEmpty()) return cleaned
        val first = cleaned.first()
        if (first is WikiSeg.Plain) {
            val t = first.text.trimStart()
            if (t.isEmpty()) cleaned.removeAt(0) else cleaned[0] = WikiSeg.Plain(t)
        }
        if (cleaned.isNotEmpty()) {
            val last = cleaned.last()
            if (last is WikiSeg.Plain) {
                val t = last.text.trimEnd()
                if (t.isEmpty()) cleaned.removeAt(cleaned.lastIndex) else cleaned[cleaned.lastIndex] = WikiSeg.Plain(t)
            }
        }
        return cleaned
    }

    /** /wiki/Title → "Title" (percent-decoded as UTF-8, underscores → spaces). */
    private fun decodeWikiTitle(href: String): String {
        val slug = href.removePrefix("/wiki/").substringBefore('#')
        // Collect the percent-escaped bytes, then decode the whole sequence as
        // UTF-8 — %E0%A6%87 is the 3-byte encoding of ই, not three single chars.
        val bytes = java.io.ByteArrayOutputStream()
        var i = 0
        while (i < slug.length) {
            val c = slug[i]
            if (c == '%' && i + 2 < slug.length) {
                val hi = slug[i + 1].digitToIntOrNull(16)
                val lo = slug[i + 2].digitToIntOrNull(16)
                if (hi != null && lo != null) {
                    bytes.write((hi shl 4) or lo)
                    i += 3
                    continue
                }
            }
            // Keep literal (non-escaped) characters as their UTF-8 bytes,
            // handling surrogate pairs so astral chars aren't mangled.
            val charCount = if (Character.isHighSurrogate(c) && i + 1 < slug.length &&
                Character.isLowSurrogate(slug[i + 1])
            ) 2 else 1
            val literal = slug.substring(i, i + charCount)
            for (b in literal.toByteArray(Charsets.UTF_8)) bytes.write(b.toInt())
            i += charCount
        }
        return String(bytes.toByteArray(), Charsets.UTF_8).replace('_', ' ').trim()
    }

    /** File names that are UI chrome rather than article photos — filtered out. */
    private val IMAGE_JUNK_RE = Regex(
        "(logo|flag|emblem|seal|crest|ambox|wikidata|wikiquote|commons[_-]?logo|" +
            "portal|symbol|crystal|nuvola|tango|edit[_-]|star[_-]?|map[_-]?marker|" +
            "location[_-]?dot|blank[_-]?|checkbox|checkmark|red[_-]?x|question[_-]?book|" +
            "button|sprite|pixel|bullseye|wikimedia[_-]?button|social[_-]?|globe[_-]?icon)",
        RegexOption.IGNORE_CASE
    )

    internal fun parseImagesFromHtml(html: String): List<WikiImage> {
        val widthRe = Regex("/thumb/[^/]+/[^/]+/[^/]+/(\\d+)px-")
        val imgRe = Regex("<img[^>]+src=\"([^\"]+)\"")
        // Caption lookup: map each img src to the nearest <figcaption>/thumbcaption text.
        val captions = mutableMapOf<String, String>()
        Regex("<figure[^>]*>.*?</figure>", RegexOption.DOT_MATCHES_ALL)
            .findAll(html)
            .forEach { fig ->
                val src = imgRe.find(fig.value)?.groupValues?.get(1) ?: return@forEach
                val cap = Regex("<figcaption[^>]*>(.*?)</figcaption>", RegexOption.DOT_MATCHES_ALL)
                    .find(fig.value)
                    ?.groupValues
                    ?.get(1)
                if (!cap.isNullOrBlank()) captions[src] = cleanCell(cap)
            }

        val out = mutableListOf<WikiImage>()
        val seen = mutableSetOf<String>()
        for (m in imgRe.findAll(html)) {
            if (out.size >= MAX_INLINE_IMAGES) break
            val src = m.groupValues[1]
            val width = widthRe.find(src)?.groupValues?.get(1)?.toIntOrNull() ?: 0
            if (width !in 200..1200) continue
            if (IMAGE_JUNK_RE.containsMatchIn(src)) continue
            if (".svg" in src.substringBefore('?')) continue
            // Wikimedia srcs are protocol-relative AND carry HTML-escaped utm_*
            // query params (…?utm_source=bn.wikipedia.org&amp;utm_campaign=…), so
            // the &amp;→& decode must run on BOTH branches — never leave entity
            // junk in a URL the reader will load/cache.
            val raw = if (src.startsWith("//")) "https:$src" else src
            val url = raw.replace("&amp;", "&")
            if (!seen.add(url)) continue
            out.add(WikiImage(url = url, caption = captions[src] ?: ""))
        }
        return out
    }

    /**
     * Extracts real data tables from rendered HTML: parses `<table>` → `<tr>` →
     * `<td>/<th>` cells, strips markup, and filters out navboxes ("v t e" /
     * "দে স"), CSS blobs, infobox title rows, and single-cell dump rows.
     */
    private fun parseTablesFromHtml(html: String, title: String): List<WikiTable> {
        // Drop <style>/<script> blocks — their CSS would otherwise leak into cells.
        val cleanHtml = html
            .replace(Regex("<style[^>]*>.*?</style>", RegexOption.DOT_MATCHES_ALL), " ")
            .replace(Regex("<script[^>]*>.*?</script>", RegexOption.DOT_MATCHES_ALL), " ")
        val navbox = Regex("(v\\s*t\\s*e|দে\\s*স|\\.mw-parser-output)", RegexOption.IGNORE_CASE)
        val tableRe = Regex("<table[^>]*>.*?</table>", RegexOption.DOT_MATCHES_ALL)
        val rowRe = Regex("<tr[^>]*>(.*?)</tr>", RegexOption.DOT_MATCHES_ALL)
        val cellRe = Regex("<t[dh][^>]*>(.*?)</t[dh]>", RegexOption.DOT_MATCHES_ALL)

        val out = mutableListOf<WikiTable>()
        for (tm in tableRe.findAll(cleanHtml)) {
            if (out.size >= MAX_TABLES) break
            val rawTable = tm.value
            if (navbox.containsMatchIn(rawTable)) continue

            val rows = mutableListOf<List<String>>()
            for (rm in rowRe.findAll(rawTable)) {
                val cells = cellRe.findAll(rm.groupValues[1])
                    .map { cleanCell(it.groupValues[1]) }
                    .toList()
                if (cells.isEmpty()) continue
                // Skip navbox marker rows and CSS blobs that survived the style strip.
                if (navbox.containsMatchIn(cells.joinToString(" "))) continue
                rows.add(cells)
            }
            if (rows.size < 2) continue
            // Skip infoboxes whose first row is a single cell equal to the title.
            val first = rows.first()
            if (first.size == 1 && first[0].lowercase().trim() == title.lowercase().trim()) continue
            // Skip single-column dump tables (navbox bodies) and oversized ones.
            val maxCols = rows.maxOf { it.size }
            if (maxCols !in 2..MAX_TABLE_COLS) continue
            if (rows.count { it.size == 1 } > rows.size / 2 && maxCols < 3) continue

            val header = rows.first().take(MAX_TABLE_COLS)
            val body = rows.drop(1).take(MAX_TABLE_ROWS)
            if (body.isEmpty()) continue
            out.add(WikiTable(header = header, rows = body))
        }
        return out
    }

    /** Block-level tags that must leave a space behind when stripped. */
    private val BLOCK_TAGS = setOf(
        "br", "p", "div", "li", "ul", "ol", "table", "tr", "td", "th",
        "h1", "h2", "h3", "h4", "h5", "h6", "hr", "blockquote", "dl", "dd", "dt", "center"
    )

    /**
     * Strips HTML tags/entities and collapses whitespace to single spaces while
     * PRESERVING the source spaces around inline elements — so a link renders
     * as "are <link>nouns</link> here" with natural spacing, never glued to its
     * neighbors. Inline tags (span/b/sup/abbr...) vanish WITHOUT leaving a
     * space; only block tags (br/p/li/...) leave one. Unlike [cleanCell] this
     * does NOT trim the ends, so boundary whitespace survives for segment
     * concatenation.
     */
    private fun cleanInline(raw: String): String {
        var text = replaceMathBlocks(raw)
        text = text.replace(Regex("<[^>]+>")) { m ->
            val name = m.value.substring(1).substringBefore('>').substringBefore(' ').trim()
                .trimStart('/').removeSuffix("/").lowercase()
            if (name in BLOCK_TAGS) " " else ""
        }
        text = decodeEntities(text)
        // Safety net for malformed math that slipped through: drop TeX scaffolding.
        text = text.replace("{\\displaystyle", " ").replace("\\displaystyle", " ")
        return text.replace("\u00A0", " ").replace(Regex("\\s+"), " ")
    }

    /** Wikipedia <math>…</math> → the readable MathML text (symbols only). */
    private val MATH_RE = Regex("<math[^>]*>.*?</math>", RegexOption.DOT_MATCHES_ALL)
    private val TEX_ANNOTATION_RE = Regex("<annotation[^>]*>.*?</annotation>", RegexOption.DOT_MATCHES_ALL)

    private fun replaceMathBlocks(raw: String): String = MATH_RE.replace(raw) { mathToText(it.value) }

    /**
     * Reduces one <math> block to its MathML text content: drops the TeX
     * <annotation> ({\displaystyle …}) and a11y HTML comments, strips tags, and
     * decodes the remaining symbols (&#x03B1; → α). The fallback <img> alt is an
     * attribute, not text content, so TeX never leaks. Formulas therefore read
     * as plain text — e.g. "[[blue]]={x|x is blue}" — instead of raw markup.
     */
    private fun mathToText(block: String): String {
        val inner = TEX_ANNOTATION_RE.replace(block, " ")
        // The MathML source pretty-prints with newlines/indentation BETWEEN
        // elements — that is layout noise, not meaning. Drop whitespace that
        // sits between a closing and an opening tag, but keep spaces inside
        // text elements (<mtext>for all x</mtext> must stay "for all x").
        // Compaction only for LAYOUT whitespace: pretty-print newlines + indent,
        // or runs of 2+ spaces. A single ASCII space between inline elements
        // inside <mtext> is real spacing and must survive.
        val compact = Regex(">(?:\\s*\\n\\s*|\\s{2,})<").replace(inner, "><")
            .replace(Regex(">\\s+$"), ">")
            .replace(Regex("^\\s+<"), "<")
        val text = compact.replace(Regex("<[^>]+>"), "")
        return decodeEntities(text)
            .replace("\u00A0", " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    /** Decodes named + numeric (decimal AND hex) HTML entities; bidi/join marks drop. */
    private fun decodeEntities(text: String): String {
        var out = text
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&nbsp;", " ")
        // Numeric entities: &#NNN; (decimal) and &#xHH; (hex) — e.g. &#x03B1; → α.
        out = Regex("&#(x?)([0-9a-fA-F]+);").replace(out) { m ->
            val radix = if (m.groupValues[1].isEmpty()) 10 else 16
            val code = m.groupValues[2].toIntOrNull(radix) ?: return@replace ""
            when {
                // Invisible controls (ZWSP, ZWNJ, ZWJ, LRM, RLM) — drop.
                code in 8203..8207 -> ""
                code in 32..0x10FFFF && code !in 0xD800..0xDFFF ->
                    String(Character.toChars(code))
                else -> ""
            }
        }
        return out
    }

    /** Strips tags/entities and collapses space, trimmed at both ends. */
    private fun cleanCell(raw: String): String = cleanInline(raw).trim()

    /** Extracts article titles from the "আরও দেখুন"/"See also" section. */
    private fun parseRelated(
        content: String,
        language: String,
        currentTitle: String
    ): List<ArticleCandidate> {
        val seeAlsoNames = setOf(
            "আরও দেখুন", "আরো দেখুন", "এছাড়াও দেখুন", "এছাড়া দেখুন",
            "See also", "Related pages", "সম্পর্কিত নিবন্ধ"
        )
        val sectionRegex = Regex("^=+\\s*(.*?)\\s*=+\\s*$")
        val out = mutableListOf<ArticleCandidate>()
        var inSeeAlso = false
        for (line in content.lines()) {
            val trimmed = line.trim()
            val match = sectionRegex.find(trimmed)
            if (match != null) {
                inSeeAlso = match.groupValues[1].trim() in seeAlsoNames
                continue
            }
            if (!inSeeAlso || trimmed.isEmpty()) continue
            // Entries may carry a short description after a dash or colon.
            val title = trimmed
                .split(" — ", " – ", ":")
                .first()
                .trim()
            if (title.isNotEmpty() && title != currentTitle) {
                out.add(ArticleCandidate(title = title, url = articleUrl(language, title)))
            }
        }
        return out
    }

    private fun wikiSummary(
        language: String,
        title: String,
        readTimeoutMs: Int = READ_TIMEOUT_MS,
        connectTimeoutMs: Int = CONNECT_TIMEOUT_MS
    ): JSONObject? {
        val url = "https://$language.wikipedia.org/api/rest_v1/page/summary/${enc(title)}"
        val body = httpGet(url, readTimeoutMs, connectTimeoutMs) ?: return null
        return try {
            JSONObject(body)
        } catch (_: Exception) {
            null
        }
    }

    // ── DuckDuckGo ────────────────────────────────────────────────────────────

    private fun duckDuckGoAnswer(query: String, language: String): AiAnswer {
        val url = "https://api.duckduckgo.com/" +
            "?q=${enc(query)}" +
            "&format=json&no_html=1&skip_disambig=1"
        val body = httpGet(url) ?: return AiAnswer()
        return try {
            val json = JSONObject(body)
            val extract = json.optString("AbstractText").trim()
            if (extract.isEmpty()) return AiAnswer()
            val pageUrl = json.optString("AbstractURL")
            val related = mutableListOf<Pair<String, String>>()
            val topics = json.optJSONArray("RelatedTopics")
            if (topics != null) {
                var count = 0
                for (i in 0 until topics.length()) {
                    if (count >= 4) break
                    val t = topics.optJSONObject(i) ?: continue
                    val name = t.optString("Text")
                    val link = t.optString("FirstURL")
                    if (name.isNotEmpty() && link.isNotEmpty()) {
                        related.add(name to link)
                        count++
                    }
                }
            }
            AiAnswer(
                title = json.optString("Heading").ifEmpty { query },
                summary = extract,
                sourceUrl = pageUrl,
                sourceName = "DuckDuckGo",
                sourceLanguage = language,
                relatedLinks = related
            )
        } catch (_: Exception) {
            AiAnswer()
        }
    }

    // ── HTTP helper ───────────────────────────────────────────────────────────

    private fun httpGet(
        urlString: String,
        readTimeoutMs: Int = READ_TIMEOUT_MS,
        connectTimeoutMs: Int = CONNECT_TIMEOUT_MS
    ): String? {
        // Developer network kill switch: no requests leave the app.
        if (NetworkGate.isBlocked()) return null
        var connection: HttpURLConnection? = null
        return try {
            connection = URL(urlString).openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = connectTimeoutMs
            connection.readTimeout = readTimeoutMs
            connection.setRequestProperty("User-Agent", USER_AGENT)
            connection.setRequestProperty("Accept", "application/json")
            val code = connection.responseCode
            if (code != HttpURLConnection.HTTP_OK) return null
            val stream = connection.inputStream
            stream.bufferedReader().use { it.readText() }
        } catch (_: Exception) {
            null
        } finally {
            try { connection?.disconnect() } catch (_: Exception) {}
        }
    }

    private fun enc(value: String): String =
        URLEncoder.encode(value, "UTF-8").replace("+", "%20")}

/** Joins inline segments back to a single plain string. */
fun segsText(segments: List<WikiSeg>): String = buildString {
    for (s in segments) {
        append(if (s is WikiSeg.Plain) s.text else (s as WikiSeg.Link).text)
    }
}

/**
 * Normalizes a Wikipedia article URL to its bare title slug (percent-decoded,
 * underscores → spaces, lowercased). REST `page` URLs keep raw Unicode while
 * search-built URLs are percent-encoded, so this makes them comparable.
 */
fun normalizeWikiSlug(url: String): String {
    val slug = url.substringAfterLast('/')
    val decoded = Regex("%[0-9A-Fa-f]{2}").replace(slug) { m ->
        m.value.substring(1).toInt(16).toChar().toString()
    }
    return decoded.replace('_', ' ').trim().lowercase()
}
