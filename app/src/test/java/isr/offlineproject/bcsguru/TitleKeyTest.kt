package isr.offlineproject.bcsguru

import isr.offlineproject.bcsguru.data.isSameAuthorName
import isr.offlineproject.bcsguru.data.looseTitleKey
import isr.offlineproject.bcsguru.data.titleKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * These keys decide whether a book listed on an author page links to its
 * সাহিত্যকর্ম detail page, so the spelling variants found in the real JSON
 * assets are covered here.
 */
class TitleKeyTest {

    // "শরৎচন্দ্র চট্টোপাধ্যায়" is stored two ways across the assets:
    // author.json uses the decomposed form (U+09AF + U+09BC nukta),
    // literary_works.json uses the precomposed form (U+09DF).
    private val decomposedSarat = "\u09b6\u09b0\u09ce\u099a\u09a8\u09cd\u09a6\u09cd\u09b0 " +
        "\u099a\u099f\u09cd\u099f\u09cb\u09aa\u09be\u09a7\u09cd\u09af\u09be\u09af\u09bc"
    private val precomposedSarat = "\u09b6\u09b0\u09ce\u099a\u09a8\u09cd\u09a6\u09cd\u09b0 " +
        "\u099a\u099f\u09cd\u099f\u09cb\u09aa\u09be\u09a7\u09cd\u09af\u09be\u09df"

    @Test
    fun bengaliUnicodeVariants_produceSameKey() {
        assertNotEquals("raw strings differ", decomposedSarat, precomposedSarat)
        assertEquals(titleKey(decomposedSarat), titleKey(precomposedSarat))
        assertEquals(looseTitleKey(decomposedSarat), looseTitleKey(precomposedSarat))
    }

    @Test
    fun englishTitleWithBanglaParenthetical_matchesPlainTitle() {
        assertEquals(titleKey("Hamlet"), titleKey("Hamlet (হ্যামলেট)"))
        assertEquals("hamlet", titleKey("Hamlet"))
        assertEquals(titleKey("The Merchant of Venice"), titleKey("The Merchant of Venice (মার্চেন্ট অব ভেনিস)"))
    }

    @Test
    fun punctuationAndSpacing_areNormalized() {
        assertEquals(titleKey("একে কি বলে সভ্যতা?"), titleKey("একে কি বলে সভ্যতা"))
        assertEquals(titleKey("দোলন-চাঁপা"), titleKey("দোলন চাঁপা"))
        assertEquals(titleKey("Ulysses"), titleKey("Ulysses (ইউলিসিস)"))
    }

    @Test
    fun editorParenthetical_isIgnored() {
        assertEquals(titleKey("একুশে ফেব্রুয়ারি"), titleKey("একুশে ফেব্রুয়ারি (সম্পাদিত)"))
    }

    @Test
    fun looseKey_absorbsBengaliVowelSignDifferences() {
        // Author pages spell it "পুতুল নাচের ইতিকথা", the literary work is "পুঁতুল নাচের ইতিকথা".
        assertEquals(looseTitleKey("পুতুল নাচের ইতিকথা"), looseTitleKey("পুঁতুল নাচের ইতিকথা"))
        // "নীল দর্পণ" (author work) vs "নীলদর্পণ" (literary work).
        assertEquals(looseTitleKey("নীল দর্পণ"), looseTitleKey("নীলদর্পণ"))
        // Strict keys keep the marks, so those pairs are intentionally not equal there.
        assertNotEquals(titleKey("পুতুল নাচের ইতিকথা"), titleKey("পুঁতুল নাচের ইতিকথা"))
    }

    @Test
    fun differentWorks_stayDistinct() {
        assertNotEquals(titleKey("Hamlet"), titleKey("Macbeth"))
        assertNotEquals(titleKey("গীতাঞ্জলি"), titleKey("গোরা"))
        assertNotEquals(looseTitleKey("Hamlet"), looseTitleKey("Othello"))
    }

    @Test
    fun blankInput_returnsEmptyKey() {
        assertEquals("", titleKey(""))
        assertEquals("", titleKey("   "))
        assertEquals("", looseTitleKey(""))
        assertEquals("", looseTitleKey("()"))
    }

    @Test
    fun sameAuthorName_acceptsSpellingVariants() {
        // Same author, different Bengali spellings / editor credit.
        assertTrue(isSameAuthorName("হাসান হাফিজুর রহমান (সম্পাদিত)", "হাসান হাফিজুর রহমান"))
        assertTrue(isSameAuthorName(decomposedSarat, precomposedSarat))
        assertTrue(isSameAuthorName("হুমায়ূন আহমেদ", "হুমায়ূন আহমেদ"))
    }

    @Test
    fun sameAuthorName_rejectsDifferentAuthorsSharingAWorkTitle() {
        // 'কবর' is both জসীমউদ্দীন's poem and মুনীর চৌধুরী's drama,
        // 'জননী' both শওকত ওসমান's and মানিক বন্দ্যোপাধ্যায়'s novel.
        assertFalse(isSameAuthorName("জসীমউদ্দীন", "মুনীর চৌধুরী"))
        assertFalse(isSameAuthorName("শওকত ওসমান", "মানিক বন্দ্যোপাধ্যায়"))
        assertFalse(isSameAuthorName("লর্ড আলফ্রেড টেনিসন", "জেমস জয়েস"))
        assertFalse(isSameAuthorName("", "রবীন্দ্রনাথ ঠাকুর"))
    }

    @Test
    fun precomposedAndDecomposedRa_variants_resolveToSameKey() {
        // ড় (U+09DC) vs ড + nukta (U+09A1 + U+09BC) — as in "চাঁদের পাহাড়".
        val precomposed = "\u099a\u09be\u0981\u09a6\u09c7\u09b0 \u09aa\u09be\u09b9\u09be\u09dc"
        val decomposed = "\u099a\u09be\u0981\u09a6\u09c7\u09b0 \u09aa\u09be\u09b9\u09be\u09a1\u09bc"
        assertEquals(titleKey(precomposed), titleKey(decomposed))
        assertEquals(looseTitleKey(precomposed), looseTitleKey(decomposed))
        assertTrue(titleKey(precomposed).isNotEmpty())
    }
}
