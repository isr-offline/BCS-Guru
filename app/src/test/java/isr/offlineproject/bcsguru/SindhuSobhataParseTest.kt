package isr.offlineproject.bcsguru

import isr.offlineproject.bcsguru.data.FreeAiSearch
import isr.offlineproject.bcsguru.data.WikiBlock
import isr.offlineproject.bcsguru.data.WikiSeg
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Runs the real rendered-HTML parser against a real 80KB slice of
 * bn.wikipedia's সিন্ধু সভ্যতা article — the page reported as showing no bold
 * headings and no images. Guards against parser regressions on real markup.
 */
class SindhuSobhataParseTest {

    private val html: String by lazy {
        val res = javaClass.classLoader!!.getResource("fixtures/sindhu_sample.html")
            ?: error("fixture missing — run capture script")
        res.readText(Charsets.UTF_8)
    }

    @Test
    fun `কালনির্ণয় heading is parsed as a real h2 block`() {
        val blocks = FreeAiSearch.parseBodyBlocks(html)
        val heading = blocks.firstOrNull {
            it.type == "h2" && segsText(it).contains("কালনির্ণয়")
        }
        assertTrue(
            "কালনির্ণয় h2 block not found; first blocks = ${blocks.take(10).map { it.type }}",
            heading != null
        )
        assertEquals(2, heading!!.level)
        assertTrue(segsText(heading).trim() == "কালনির্ণয়")
    }

    @Test
    fun `images extract from the real article html`() {
        val images = FreeAiSearch.parseImagesFromHtml(html)
        assertTrue("no images extracted from real article", images.isNotEmpty())
        assertTrue(images.all { it.url.startsWith("http") })
    }

    @Test
    fun `paragraphs with inline links survive`() {
        val blocks = FreeAiSearch.parseBodyBlocks(html)
        val paragraphs = blocks.filter { it.type == "p" }
        assertTrue(paragraphs.isNotEmpty())
        assertTrue(
            paragraphs.any { it.segments.filterIsInstance<WikiSeg.Link>().isNotEmpty() }
        )
    }

    private fun segsText(block: WikiBlock): String =
        block.segments.joinToString("") { s ->
            if (s is WikiSeg.Plain) s.text else (s as WikiSeg.Link).text
        }
}
