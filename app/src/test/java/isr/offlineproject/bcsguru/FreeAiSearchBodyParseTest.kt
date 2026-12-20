package isr.offlineproject.bcsguru

import isr.offlineproject.bcsguru.data.FreeAiSearch
import isr.offlineproject.bcsguru.data.WikiSeg
import isr.offlineproject.bcsguru.data.segsText
import isr.offlineproject.bcsguru.ui.screens.ReaderItem
import isr.offlineproject.bcsguru.ui.screens.groupCollapsibleSections
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests the rendered-HTML → body-block parsing that powers the reader's
 * headings, clickable links and list items. The fixture is a real, trimmed
 * sample of bn.wikipedia.org's ধ্বনিবিজ্ঞান article HTML.
 */
class FreeAiSearchBodyParseTest {

    private val fixture = """
        <h2 id="ইতিহাস"><span id=".E0.A6.87.E0.A6.A4.E0.A6.BF.E0.A6.B9.E0.A6.BE.E0.A6.B8"></span>ইতিহাস</h2>
        <p><b>ধ্বনিবিজ্ঞান</b> (<a href="/wiki/%E0%A6%87%E0%A6%82%E0%A6%B0%E0%A7%87%E0%A6%9C%E0%A6%BF_%E0%A6%AD%E0%A6%BE%E0%A6%B7%E0%A6%BE" title="ইংরেজি ভাষা">ইংরেজি</a>: <span lang="en">Phonetics</span>) মানুষের উচ্চারিত ধ্বনিসমূহের বিশ্লেষণ। <a href="/wiki/%E0%A6%A7%E0%A7%8D%E0%A6%AC%E0%A6%A8%E0%A6%BF%E0%A6%A4%E0%A6%A4%E0%A7%8D%E0%A6%A4%E0%A7%8D%E0%A6%AC" title="ধ্বনিতত্ত্ব">ধ্বনিতত্ত্বের</a> সাথে পার্থক্য।</p>
        <ul><li><a href="/wiki/%E0%A6%89%E0%A6%9A%E0%A7%8D%E0%A6%9A%E0%A6%BE%E0%A6%B0%E0%A6%A3%E0%A6%97%E0%A6%A4_%E0%A6%A7%E0%A7%8D%E0%A6%AC%E0%A6%A8%E0%A6%BF%E0%A6%AC%E0%A6%BF%E0%A6%9C%E0%A7%8D%E0%A6%9E%E0%A6%BE%E0%A6%A8" title="উচ্চারণগত ধ্বনিবিজ্ঞান">উচ্চারণগত ধ্বনিবিজ্ঞান</a> - এই শাখায় ঠোঁট আলোচনা।</li>
        <li><a href="/wiki/%E0%A6%A7%E0%A7%8D%E0%A6%AC%E0%A6%A8%E0%A6%BF%E0%A6%A4%E0%A6%B0%E0%A6%99%E0%A7%8D%E0%A6%97%E0%A6%97%E0%A6%A4_%E0%A6%A7%E0%A7%8D%E0%A6%AC%E0%A6%A8%E0%A6%BF%E0%A6%AC%E0%A6%BF%E0%A6%9C%E0%A7%8D%E0%A6%9E%E0%A6%BE%E0%A6%A8" title="ধ্বনিতরঙ্গগত ধ্বনিবিজ্ঞান">ধ্বনিতরঙ্গগত ধ্বনিবিজ্ঞান</a> - তরঙ্গগত বৈশিষ্ট্য।</li>
        <li><a href="/wiki/%E0%A6%B6%E0%A7%8D%E0%A6%B0%E0%A7%81%E0%A6%A4%E0%A6%BF%E0%A6%97%E0%A6%A4_%E0%A6%A7%E0%A7%8D%E0%A6%AC%E0%A6%A8%E0%A6%BF%E0%A6%AC%E0%A6%BF%E0%A6%9C%E0%A7%8D%E0%A6%9E%E0%A6%BE%E0%A6%A8" title="শ্রুতিগত ধ্বনিবিজ্ঞান">শ্রুতিগত ধ্বনিবিজ্ঞান</a> - শ্রবণ অনুধাবন।</li></ul>
        <h3><span id="x"></span>উপবিভাগ</h3>
        <ul><li class="nv-দেখুন"><a href="/wiki/%E0%A6%9F%E0%A7%87%E0%A6%AE%E0%A6%AA%E0%A7%8D%E0%A6%B2%E0%A7%87%E0%A6%9F:%E0%A6%AD%E0%A6%BE%E0%A6%B7%E0%A6%BE%E0%A6%AC%E0%A6%BF%E0%A6%9C%E0%A7%8D%E0%A6%9E%E0%A6%BE%E0%A6%A8" title="টেমপ্লেট:ভাষাবিজ্ঞান"><abbr title="এই টেমপ্লেটটি দেখুন">দে</abbr></a></li><li class="nv-সম্পাদনা"><a href="/wiki/%E0%A6%9F%E0%A7%87%E0%A6%AE%E0%A6%AA%E0%A6%B2%E0%A7%87%E0%A6%9F:%E0%A6%AD%E0%A6%BE%E0%A6%B7%E0%A6%BE%E0%A6%AC%E0%A6%BF%E0%A6%9C%E0%A7%8D%E0%A6%9E%E0%A6%BE%E0%A6%A8">স</a></li></ul>
        <p><b>ধ্বনিবিজ্ঞান</b> (<a href="/wiki/%E0%A6%87%E0%A6%82%E0%A6%B0%E0%A7%87%E0%A6%9C%E0%A6%BF_%E0%A6%AD%E0%A6%BE%E0%A6%B7%E0%A6%BE">ইংরেজি</a>: Phonetics) <a href="/wiki/%E0%A6%A7%E0%A7%8D%E0%A6%AC%E0%A6%A8%E0%A6%BF%E0%A6%A4%E0%A6%A4%E0%A7%8D%E0%A6%A4%E0%A7%8D%E0%A6%AC">ধ্বনিতত্ত্বের</a> সাথে পার্থক্য।</p>
    """.trimIndent()

    @Test
    fun `headings are parsed with their real text and level`() {
        val blocks = FreeAiSearch.parseBodyBlocks(fixture)
        val headings = blocks.filter { it.type == "h2" || it.type == "h3" }
        assertEquals(2, headings.size)
        assertEquals("h2", headings[0].type)
        assertEquals(2, headings[0].level)
        assertEquals("ইতিহাস", headings[0].segments.first().let { (it as WikiSeg.Plain).text })
        assertEquals("h3", headings[1].type)
        assertEquals(3, headings[1].level)
        assertEquals("উপবিভাগ", headings[1].segments.first().let { (it as WikiSeg.Plain).text })
    }

    @Test
    fun `paragraph links become tappable segments`() {
        val blocks = FreeAiSearch.parseBodyBlocks(fixture)
        val paragraph = blocks.first { it.type == "p" }
        val links = paragraph.segments.filterIsInstance<WikiSeg.Link>()
        assertTrue(links.size >= 2)
        assertEquals("ইংরেজি ভাষা", links[0].title)
        assertEquals("ধ্বনিতত্ত্ব", links[1].title)
        // Non-article links are excluded from tappability.
        val plain = paragraph.segments.filterIsInstance<WikiSeg.Plain>()
        assertTrue(plain.any { it.text.contains("Phonetics") })
    }

    @Test
    fun `list items are parsed and navbox markers dropped`() {
        val blocks = FreeAiSearch.parseBodyBlocks(fixture)
        val items = blocks.filter { it.type == "li" }
        // The three real list items survive; the "দে/স" navbox items are dropped.
        assertEquals(3, items.size)
        val first = items[0].segments.filterIsInstance<WikiSeg.Link>().first()
        assertEquals("উচ্চারণগত ধ্বনিবিজ্ঞান", first.title)
        assertTrue(items.none { segsContains(it, "দে") })
        assertTrue(items.none { segsContains(it, "স") })
    }

    @Test
    fun `document order is preserved across block types`() {
        val blocks = FreeAiSearch.parseBodyBlocks(fixture)
        val kinds = blocks.map { it.type }
        // h2 → p → li li li → h3 → p
        assertEquals("h2", kinds[0])
        assertEquals("p", kinds[1])
        assertTrue(kinds[2] == "li" && kinds[3] == "li" && kinds[4] == "li")
        assertEquals("h3", kinds[5])
        assertEquals("p", kinds[6])
    }

    @Test
    fun `spaces around links are preserved so words never glue`() {
        // Real lead paragraph of the English "Noun" article — the exact HTML
        // from the screenshot. Old parser trimmed every chunk so this rendered
        // "arecommon nouns or proper nounsthat can occur withdeterminers,...".
        val raw = "In English, prototypical nouns are " +
            "<a href=\"/wiki/Proper_noun\" title=\"Proper noun\">common nouns or proper nouns</a> " +
            "that can occur with <a href=\"/wiki/Determiners\" class=\"mw-redirect\" title=\"Determiners\">determiners</a>, " +
            "<a href=\"/wiki/Article_(grammar)\" title=\"Article (grammar)\">articles</a> and " +
            "<a href=\"/wiki/Adjective\" title=\"Adjective\">attributive adjectives</a>."
        val segs = FreeAiSearch.parseSegments(raw)
        val joined = segsText(segs)
        assertEquals(
            "In English, prototypical nouns are common nouns or proper nouns " +
                "that can occur with determiners, articles and attributive adjectives.",
            joined
        )
        // The links themselves stay tappable and the whitespace lives in the
        // plain segments around them.
        assertEquals(4, segs.filterIsInstance<WikiSeg.Link>().size)
        assertTrue(segs.filterIsInstance<WikiSeg.Plain>().any { it.text.endsWith(" ") })
        assertTrue(segs.filterIsInstance<WikiSeg.Plain>().any { it.text.startsWith(" ") })
    }

    @Test
    fun `inline tags do not inject phantom spaces into words`() {
        // Real paragraph from bn.wikipedia's ধ্বনিতত্ত্ব article: a span inside
        // the sentence plus a genuine double space in the source HTML. Old
        // parser turned every <span> into a space ("সকল  ধ্বনিকে দু ভাগে").
        val raw = "<p>ধ্বনিতত্ত্ব অনুসারে সকল  ধ্বনিকে <span lang=\"bn\">দু'ভাগে</span> ভাগ করা যেতে পারে। যথাক্রমে -</p>"
        val segs = FreeAiSearch.parseSegments(raw)
        assertEquals("ধ্বনিতত্ত্ব অনুসারে সকল ধ্বনিকে দু'ভাগে ভাগ করা যেতে পারে। যথাক্রমে -", segsText(segs))
    }

    @Test
    fun `reference superscripts render as inline plain n`() {
        val raw = "nouns.<sup id=\"cite_ref-3\" class=\"reference\">" +
            "<a href=\"#cite_note-3\"><span class=\"cite-bracket\">&#91;</span>2<span class=\"cite-bracket\">&#93;</span></a></sup>" +
            "  Every language has various distinctions."
        val segs = FreeAiSearch.parseSegments(raw)
        assertEquals("nouns.[2] Every language has various distinctions.", segsText(segs))
        // #cite links are not /wiki/ article links — nothing tappable here.
        assertEquals(0, segs.filterIsInstance<WikiSeg.Link>().size)
    }

    @Test
    fun `math blocks render as readable plain symbols not tex markup`() {
        // Real <math> markup from the "Intersective modifier" article — the
        // screenshot leaked both "&#x03B1;" and "{\displaystyle \alpha }".
        val math = """<math xmlns="http://www.w3.org/1998/Math/MathML"  alttext="{\displaystyle \alpha }">
  <semantics>
    <mrow class="MJX-TeXAtom-ORD">
      <mstyle displaystyle="true" scriptlevel="0">
        <mi>&#x03B1;<!-- α --></mi>
      </mstyle>
    </mrow>
    <annotation encoding="application/x-tex">{\displaystyle \alpha }</annotation>
  </semantics>
</math>"""
        val raw = "If <span class=\"mwe-math-element\"><span class=\"mwe-math-mathml-a11y\" style=\"display:none;\">$math</span>" +
            "<img src=\"https://wikimedia.org/api/rest_v1/media/math/render/svg/x\"></span> is a branching node"
        val segs = FreeAiSearch.parseSegments(raw)
        assertEquals("If α is a branching node", segsText(segs))
        // No TeX or entity junk survives.
        assertTrue(segsText(segs).let { "\\alpha" !in it && "&#x" !in it && "{\\displaystyle" !in it })
    }

    @Test
    fun `complex math formula collapses to readable text`() {
        val math = """<math xmlns="http://www.w3.org/1998/Math/MathML"><semantics><mrow class="MJX-TeXAtom-ORD">
  <mstyle displaystyle="true" scriptlevel="0"><mo stretchy="false">[</mo><mspace width="negativethinmathspace"/><mo stretchy="false">[</mo>
  <mrow class="MJX-TeXAtom-ORD"><mtext>blue</mtext></mrow><mo stretchy="false">]</mo><mspace width="negativethinmathspace"/>
  <mo stretchy="false">]</mo><mo>=</mo><mo fence="false" stretchy="false">{</mo><mi>x</mi><mspace width="thinmathspace"/>
  <mrow class="MJX-TeXAtom-ORD"><mo stretchy="false">|</mo></mrow><mspace width="thinmathspace"/><mi>x</mi>
  <mrow class="MJX-TeXAtom-ORD"><mtext>&#xA0;is blue&#xA0;</mtext></mrow><mo fence="false" stretchy="false">}</mo></mstyle></mrow>
  <annotation encoding="application/x-tex">{\displaystyle [\![{\text{blue}}]\!]=\{x\,|\,x{\text{ is blue }}\}}</annotation>
</semantics></math>"""
        val segs = FreeAiSearch.parseSegments(math)
        // The source mtext ends with a real NBSP ("is blue&#xA0;}") — kept as a
        // genuine formula space. The TeX annotation and entity markup are gone.
        assertEquals("[[blue]]={x|x is blue }", segsText(segs))
    }

    @Test
    fun `single spaces inside mtext survive math compaction`() {
        // Compaction only removes LAYOUT whitespace (newlines / 2+ spaces); a
        // real single space inside <mtext> is formula content and must stay.
        val math = """<math xmlns="http://www.w3.org/1998/Math/MathML"><semantics>
  <mrow><mtext>for all x</mtext><mo>,</mo></mrow>
</semantics></math>"""
        val segs = FreeAiSearch.parseSegments(math)
        assertEquals("for all x,", segsText(segs))
    }

    @Test
    fun `section markers joined to a paragraph by a single newline still split`() {
        // Real explaintext format from the সিন্ধু সভ্যতা article: a header and
        // its paragraph are joined by ONE newline. After stripping, the header
        // must stand alone so the plain-text fallback bolds it instead of
        // rendering "কালনির্ণয়" as the start of a merged plain paragraph.
        val content = "অগ্রিম টেক্সট।\n\n== কালনির্ণয় ==\nস্যার জন মার্শালের সময় থেকেই চেষ্টা চলছে।\n\n== বিস্তার ==\nসিন্ধু সভ্যতা মোটামুটিভাবে প্রাচীন।"
        val stripped = FreeAiSearch.stripSectionMarkers(content)
        val paras = stripped.split(Regex("\\n{2,}")).map { it.trim() }.filter { it.isNotBlank() }
        assertEquals(
            listOf(
                "অগ্রিম টেক্সট।",
                "কালনির্ণয়",
                "স্যার জন মার্শালের সময় থেকেই চেষ্টা চলছে।",
                "বিস্তার",
                "সিন্ধু সভ্যতা মোটামুটিভাবে প্রাচীন।"
            ),
            paras
        )
    }

    @Test
    fun `hex numeric entities decode to unicode`() {
        val segs = FreeAiSearch.parseSegments("where &#x03B1;, &#x03B2; &#x2208; D&#x27E8;e, t&#x27E9; and &#91;2&#93;")
        assertEquals("where α, β ∈ D⟨e, t⟩ and [2]", segsText(segs))
    }

    @Test
    fun `standard end-matter sections group and collapse`() {
        val flat = listOf(
            ReaderItem.Heading(2, "Definition"),
            ReaderItem.Paragraph(listOf(WikiSeg.Plain("text"))),
            ReaderItem.Heading(2, "See also"),
            ReaderItem.Paragraph(listOf(WikiSeg.Plain("a"))),
            ReaderItem.Paragraph(listOf(WikiSeg.Plain("b"))),
            ReaderItem.Heading(2, "References"),
            ReaderItem.Paragraph(listOf(WikiSeg.Plain("ref"))),
            ReaderItem.Heading(2, "External links"),
            ReaderItem.Heading(2, "Notes")
        )
        val out = groupCollapsibleSections(flat)
        // Definition + its paragraph stay open; the four end-matter headings
        // become collapsible sections.
        assertEquals(6, out.size)
        assertTrue(out[0] is ReaderItem.Heading)
        assertTrue(out[1] is ReaderItem.Paragraph)
        val seeAlso = out[2] as ReaderItem.Section
        assertEquals("See also", seeAlso.heading.text)
        assertEquals(2, seeAlso.items.size)
        val references = out[3] as ReaderItem.Section
        assertEquals("References", references.heading.text)
        assertEquals(1, references.items.size)
        // Empty sections (no content before the next heading) are still collapsible.
        assertEquals("External links", (out[4] as ReaderItem.Section).heading.text)
        assertEquals(0, (out[4] as ReaderItem.Section).items.size)
        assertEquals("Notes", (out[5] as ReaderItem.Section).heading.text)
    }

    @Test
    fun `normalizeSegments is idempotent and trims paragraph edges`() {
        val segs = listOf(
            WikiSeg.Plain("  In English, prototypical nouns are "),
            WikiSeg.Link(title = "Noun", text = "nouns"),
            WikiSeg.Plain("  that occur  everywhere.  ")
        )
        val once = FreeAiSearch.normalizeSegments(segs)
        assertEquals("In English, prototypical nouns are nouns that occur everywhere.", segsText(once))
        // Running it again changes nothing (saved bodies get re-normalized).
        assertEquals(once, FreeAiSearch.normalizeSegments(once))
    }

    @Test
    fun `topic keys normalize for offline matching`() {
        // Parenthetical suffixes, case and whitespace all normalize away so a
        // syllabus topic matches its saved article title.
        assertEquals(
            "প্রথম বিশ্বযুদ্ধ",
            isr.offlineproject.bcsguru.ui.screens.normalizeTopicKey("প্রথম বিশ্বযুদ্ধ (১৯১৪-১৯১৮)")
        )
        assertEquals(
            "সিন্ধু সভ্যতা",
            isr.offlineproject.bcsguru.ui.screens.normalizeTopicKey("  সিন্ধু   সভ্যতা  ")
        )
        assertEquals(
            "indus valley",
            isr.offlineproject.bcsguru.ui.screens.normalizeTopicKey("Indus Valley (Bronze Age)")
        )
        // A topic with only a parenthetical still yields a usable key.
        assertEquals("", isr.offlineproject.bcsguru.ui.screens.normalizeTopicKey("(১৯১৪)"))
    }

    @Test
    fun `saved pick prefers the pinned default over the last saved`() {
        // The offline bug: several articles saved for one topic, the PINNED one
        // saved first, others bookmarked later. The pinned default must win —
        // not the most recently saved article.
        val candidates = listOf(
            "হরপ্পা" to "সিন্ধু সভ্যতা",       // saved last (most recent)
            "কালনির্ণয়" to "সিন্ধু সভ্যতা",    // saved second
            "সিন্ধু সভ্যতা" to "সিন্ধু সভ্যতা"  // pinned default, saved first
        )
        assertEquals(
            2,
            isr.offlineproject.bcsguru.ui.screens.pickBestSavedMatch(
                candidates, "সিন্ধু সভ্যতা", "সিন্ধু সভ্যতা"
            )
        )
    }

    @Test
    fun `saved pick prefers the topic's own article over related ones`() {
        val candidates = listOf(
            "হরপ্পা" to "সিন্ধু সভ্যতা",
            "সিন্ধু সভ্যতা" to "সিন্ধু সভ্যতা"
        )
        assertEquals(
            1,
            isr.offlineproject.bcsguru.ui.screens.pickBestSavedMatch(candidates, "সিন্ধু সভ্যতা")
        )
    }

    @Test
    fun `saved pick falls back to the last saved when the pin is not saved`() {
        val candidates = listOf(
            "হরপ্পা" to "সিন্ধু সভ্যতা",
            "কালনির্ণয়" to "সিন্ধু সভ্যতা"
        )
        // Pin points at an article that isn't saved → most recent topic match.
        assertEquals(
            0,
            isr.offlineproject.bcsguru.ui.screens.pickBestSavedMatch(candidates, "সিন্ধু সভ্যতা", "সভ্যতা")
        )
    }

    @Test
    fun `saved pick honors a pin on a different article than the topic title`() {
        // User explicitly pinned "হরপ্পা" as the default for this topic — it
        // beats the topic's own article even though that one was saved later.
        val candidates = listOf(
            "সিন্ধু সভ্যতা" to "সিন্ধু সভ্যতা",  // topic's own article, saved most recently
            "হরপ্পা" to "সিন্ধু সভ্যতা"           // pinned default, saved earlier
        )
        assertEquals(
            1,
            isr.offlineproject.bcsguru.ui.screens.pickBestSavedMatch(candidates, "সিন্ধু সভ্যতা", "হরপ্পা")
        )
    }

    @Test
    fun `saved pick rejects a blank topic`() {
        assertEquals(
            null,
            isr.offlineproject.bcsguru.ui.screens.pickBestSavedMatch(
                listOf("হরপ্পা" to "সিন্ধু সভ্যতা"), "  "
            )
        )
    }

    @Test
    fun `gallery thumbnails filter out svgs logos icons and duplicates`() {
        val urls = listOf(
            "https://upload.wikimedia.org/wikipedia/commons/thumb/3/3e/Bangabandhu.jpg/400px-Bangabandhu.jpg",
            "https://upload.wikimedia.org/wikipedia/commons/thumb/a/a1/Flag_of_Bangladesh.svg/400px-Flag_of_Bangladesh.svg.png",
            "https://upload.wikimedia.org/wikipedia/commons/thumb/x/x1/Company_logo.png/400px-Company_logo.png",
            "https://upload.wikimedia.org/wikipedia/commons/thumb/3/3e/Bangabandhu.jpg/400px-Bangabandhu.jpg",
            "https://upload.wikimedia.org/wikipedia/commons/thumb/9/99/Meeting_1950.jpg/400px-Meeting_1950.jpg"
        )
        val out = FreeAiSearch.pickGalleryThumbs(urls, 8)
        // SVG flag + logo dropped, duplicate deduped → the two real photos remain.
        assertEquals(2, out.size)
        assertEquals(urls[0], out[0].url)
        assertEquals(urls[4], out[1].url)
        assertTrue(out.all { it.url.startsWith("https://upload.wikimedia.org") })
        // The max cap is respected.
        assertEquals(1, FreeAiSearch.pickGalleryThumbs(urls, 1).size)
        // Blank URLs are skipped without consuming the cap.
        assertEquals(2, FreeAiSearch.pickGalleryThumbs(listOf("", urls[0], urls[4]), 8).size)
    }

    @Test
    fun `media budget clamps timeouts to the time left`() {
        // Values are System.nanoTime-based (monotonic).
        val deadline = 100_000_000_000L
        // Full budget left → base connect/read timeouts unchanged.
        assertEquals(
            30_000 to 8_000,
            FreeAiSearch.budgetedTimeouts(deadline, 60_000_000_000L, 30_000, 8_000)
        )
        // 5s left → both clamped down to 5s so the retry can't overrun the budget.
        assertEquals(
            5_000 to 5_000,
            FreeAiSearch.budgetedTimeouts(deadline, 95_000_000_000L, 30_000, 8_000)
        )
        // Budget exhausted → never below 1ms: fail fast, never hang.
        assertEquals(
            1 to 1,
            FreeAiSearch.budgetedTimeouts(deadline, 100_500_000_000L, 30_000, 8_000)
        )
        // Sub-millisecond left → floored to a REAL 1ms timeout (0ms would mean
        // "infinite" to HttpURLConnection and hang forever).
        assertEquals(
            1 to 1,
            FreeAiSearch.budgetedTimeouts(deadline, 99_999_999_500L, 30_000, 8_000)
        )
        // Budget long past → still clamped to the 1ms floor.
        assertEquals(
            1 to 1,
            FreeAiSearch.budgetedTimeouts(deadline, 200_000_000_000L, 30_000, 8_000)
        )
    }

    private fun segsContains(block: isr.offlineproject.bcsguru.data.WikiBlock, s: String): Boolean =
        block.segments.any { seg -> (seg as? WikiSeg.Plain)?.text?.contains(s) == true }
}
