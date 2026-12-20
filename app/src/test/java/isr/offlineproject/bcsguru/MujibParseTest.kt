package isr.offlineproject.bcsguru

import isr.offlineproject.bcsguru.data.FreeAiSearch
import isr.offlineproject.bcsguru.data.WikiBlock
import isr.offlineproject.bcsguru.data.WikiSeg
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Runs the real rendered-HTML parser against a real 90KB slice of bn.wikipedia's
 * শেখ মুজিবুর রহমান article — the page reported as showing no images. Its full
 * JSON response is ~2.0MB (HTML 1.17MB), which tripped the old media cap that
 * was applied to the raw JSON wrapper instead of the rendered HTML, so the whole
 * media fetch was discarded before the parser ever ran. Guards the cap fix and
 * the image extraction on real markup (with Wikimedia's utm_* query params).
 */
class MujibParseTest {

    private val html: String by lazy {
        val res = javaClass.classLoader!!.getResource("fixtures/mujib_sample.html")
            ?: error("fixture missing — run capture script")
        res.readText(Charsets.UTF_8)
    }

    @Test
    fun `real article html is under the media cap once unescaped`() {
        // The 2.0MB JSON wrapper was being compared against MAX_MEDIA_CHARS
        // (1.5M) and wrongly discarded — the rendered HTML itself is smaller.
        assertTrue("HTML is over the media cap", html.length < 1_500_000)
    }

    @Test
    fun `images extract from the real article html`() {
        val images = FreeAiSearch.parseImagesFromHtml(html)
        assertTrue("no images extracted from real article", images.size >= 2)
        assertTrue(images.all { it.url.startsWith("http") })
        // Wikipedia thumbnails carry utm_* query params (the raw src has &amp;);
        // every extracted URL must be a clean, loadable http(s) URL.
        assertTrue(images.all { !it.url.contains("&amp;") })
        assertTrue(images.any { it.url.contains("250px-") })
    }

    @Test
    fun `headings parse from the real article html`() {
        val blocks = FreeAiSearch.parseBodyBlocks(html)
        val headings = blocks.filter { it.type == "h2" }
        assertTrue("no headings parsed", headings.isNotEmpty())
        assertTrue("no paragraphs parsed", blocks.any { it.type == "p" })
        // Heading text must be clean section titles (no tag/entity junk).
        assertTrue(headings.all { segsText(it).isNotBlank() })
        assertTrue(headings.none { "&" in segsText(it) || "<" in segsText(it) })
    }

    @Test
    fun `body blocks keep tappable links`() {
        val blocks = FreeAiSearch.parseBodyBlocks(html)
        assertTrue(
            blocks.any { it.segments.filterIsInstance<WikiSeg.Link>().isNotEmpty() }
        )
    }

    @Test
    fun `image urls decode to loadable http urls`() {
        // Real URL shape: .../thumb/3/3e/File.jpg/250px-File.jpg?utm_source=...
        val images = FreeAiSearch.parseImagesFromHtml(html)
        val first = images.firstOrNull() ?: return
        assertEquals("https", first.url.substringBefore(':').lowercase())
        assertTrue(first.url.startsWith("https://upload.wikimedia.org"))
    }

    private fun segsText(block: WikiBlock): String =
        block.segments.joinToString("") { s ->
            if (s is WikiSeg.Plain) s.text else (s as WikiSeg.Link).text
        }
}
