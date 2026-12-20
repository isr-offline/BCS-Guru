package isr.offlineproject.bcsguru

import isr.offlineproject.bcsguru.utils.MixedTextTts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests the mixed Bangla-English preprocessing that feeds the bundled Coqui
 * Bengali TTS model (whose tokenizer has NO Latin letters or ASCII digits).
 * The outputs are audio-only, so assertions check that (a) curated terms /
 * acronyms / digits convert to Bengali, (b) the phonetic fallback is
 * recognizable, and (c) NO Latin letter or ASCII digit survives — the model
 * would otherwise render them as silence.
 */
class MixedTextTtsTest {

    private fun prep(text: String): String = MixedTextTts.prepareForCoquiBengali(text)

    private fun assertNoLatinOrAsciiDigits(out: String) {
        assertFalse("Latin letters leaked into: $out", out.any { (it.code in 0x41..0x5A) || (it.code in 0x61..0x7A) })
        assertFalse("ASCII digits leaked into: $out", out.any { it.code in 0x30..0x39 })
    }

    @Test
    fun `pure bangla passes through unchanged`() {
        val text = "বাংলাদেশের রাজধানী ঢাকা। সাধারণ জ্ঞান একটি গুরুত্বপূর্ণ বিষয়।"
        assertEquals(text, prep(text))
    }

    @Test
    fun `curated acronyms and terms transliterate`() {
        assertEquals("বিসিএস ও সাধারণ জ্ঞান", prep("BCS ও সাধারণ জ্ঞান"))
        assertEquals("বিশ্ব স্বাস্থ্য সংস্থা ডাব্লিউএইচও", prep("বিশ্ব স্বাস্থ্য সংস্থা (WHO)"))
        assertEquals("গুগল ও ফেসবুক ব্যবহার করুন", prep("Google ও Facebook ব্যবহার করুন"))
        assertEquals("বাংলাদেশের জাতীয় সংগীত ও বিসিএস প্রস্তুতি ২০২৫", prep("বাংলাদেশের জাতীয় সংগীত ও BCS প্রস্তুতি 2025"))
        // The genitive hyphen stays as punctuation (Bengali TTS knows '-').
        assertEquals("ইউনেস্কো-র সদর দপ্তর প্যারিসে", prep("UNESCO-র সদর দপ্তর প্যারিসে"))
    }

    @Test
    fun `unknown all-caps acronyms are spelled letter by letter`() {
        assertEquals("এক্সওয়াইজেড সংস্থা", prep("XYZ সংস্থা"))
        assertEquals("সাধারণ জ্ঞান জিকে ও এনবিসি", prep("সাধারণ জ্ঞান GK ও NBC"))
    }

    @Test
    fun `ascii digits become bengali digits`() {
        assertEquals("১৯৭১ সালের মহান মুক্তিযুদ্ধ", prep("1971 সালের মহান মুক্তিযুদ্ধ"))
        assertEquals("প্রশ্ন সংখ্যা ৩.৫ কোটি", prep("প্রশ্ন সংখ্যা 3.5 কোটি"))
    }

    @Test
    fun `percent and ampersand become spoken words`() {
        assertEquals("জিডিপি বৃদ্ধি ৫ শতাংশ", prep("GDP বৃদ্ধি 5%"))
        assertEquals("জনাব এবং জনাবা", prep("জনাব & জনাবা"))
    }

    @Test
    fun `phonetic fallback produces recognizable words`() {
        assertEquals("টিচার", prep("teacher"))
        assertEquals("ওয়াটার", prep("water"))
        assertEquals("নেশন", prep("nation"))
        // No conjunct (গ+র vs গ্র) — identical pronunciation, audio-only output.
        assertEquals("ফোটোগরাফি", prep("photography"))
        assertEquals("এডিটোর", prep("editor"))
    }

    @Test
    fun `mixed sentence leaks no latin and collapses whitespace`() {
        val out = prep("সাধারণ জ্ঞান (GK) ও English সাহিত্য ১৯৭১  ")
        assertNoLatinOrAsciiDigits(out)
        assertEquals("সাধারণ জ্ঞান জিকে ও ইংরেজি সাহিত্য ১৯৭১", out)
    }

    @Test
    fun `hyphenated and apostrophe words still transliterate`() {
        val out = prep("ই-মেইল ও state-of-the-art প্রযুক্তি")
        assertNoLatinOrAsciiDigits(out)
        assertTrue("out: $out", out.contains("ই") && out.contains("মেইল"))
        assertTrue("out: $out", out.contains("প্রযুক্তি"))
    }

    @Test
    fun `word-initial vowel digraphs get an independent base letter`() {
        // "east" must start with ই (independent), not a floating ে mark.
        // (ইসট vs ইস্ট — identical pronunciation; no conjunct needed for audio.)
        assertEquals("ইসট", prep("east"))
    }

    @Test
    fun `needsPreparation detects only mixed content`() {
        assertFalse(MixedTextTts.needsPreparation("বাংলা টেক্সট"))
        assertTrue(MixedTextTts.needsPreparation("বাংলা BCS"))
        assertTrue(MixedTextTts.needsPreparation("১৯৭১ ও 1971"))
        assertTrue(MixedTextTts.needsPreparation("প্যারেন্টেসিস ()"))
    }
}
