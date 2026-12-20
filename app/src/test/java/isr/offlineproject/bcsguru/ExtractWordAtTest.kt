package isr.offlineproject.bcsguru

import isr.offlineproject.bcsguru.ui.screens.extractWordAt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Tests for the long-press word extraction used by the wiki reader dictionary. */
class ExtractWordAtTest {

    @Test
    fun `extracts the full word around an offset`() {
        assertEquals("linguistics", extractWordAt("Applied linguistics studies", 10))
        assertEquals("linguistics", extractWordAt("Applied linguistics studies", 18))
    }

    @Test
    fun `handles hyphens and apostrophes inside words`() {
        assertEquals("e-mail", extractWordAt("please e-mail me", 9))
        assertEquals("Bengal's", extractWordAt("Bengal's history", 4))
    }

    @Test
    fun `returns null on whitespace or punctuation offsets`() {
        assertNull(extractWordAt("hello world", 5))     // the space
        assertNull(extractWordAt("hello, world", 5))    // the comma
    }

    @Test
    fun `clamps offsets at both ends`() {
        assertEquals("hello", extractWordAt("hello world", 0))
        assertEquals("world", extractWordAt("hello world", "hello world".length - 1))
        // Offset beyond bounds is coerced to the last char.
        assertEquals("world", extractWordAt("hello world", 999))
    }

    @Test
    fun `extracts Bangla words too`() {
        assertEquals("ধ্বনিবিজ্ঞান", extractWordAt("ধ্বনিবিজ্ঞান একটি শাখা", 2))
    }

    @Test
    fun `empty text returns null`() {
        assertNull(extractWordAt("", 0))
    }
}
