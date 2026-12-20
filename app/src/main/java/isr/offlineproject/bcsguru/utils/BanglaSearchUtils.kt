package isr.offlineproject.bcsguru.utils

object BanglaSearchUtils {

    /**
     * Normalizes Bangla text for smart searching.
     * This handles phonetic similarities (folding), similar characters, and removes diacritics/modifiers
     * that cause common search misses.
     */
    fun normalize(input: String): String {
        if (input.isBlank()) return ""
        
        val sb = StringBuilder(input.length)
        
        for (char in input) {
            when (char) {
                // Vowels: Map long to short
                'ঈ' -> sb.append('ই')
                'ঊ' -> sb.append('উ')
                'ঋ' -> sb.append('র') // Map to RO sound
                
                // Vowel Signs (Kars): Map long to short
                'ী' -> sb.append('ি')
                'ূ' -> sb.append('ু')
                'ৃ' -> sb.append("্র") // Map to RO-Phala sound or just R-kar
                
                // Consonants: Map phonetically similar ones to a canonical form
                'ণ' -> sb.append('ন')
                'শ', 'ষ' -> sb.append('স') // Map all S-sounds to 'স'
                'য' -> sb.append('জ')     // Map Antostho-Ja to Borgio-Ja
                'ড়', 'ঢ়' -> sb.append('র') // Map R-similars to 'র'
                'ৎ' -> sb.append('ত')
                'ং', 'ঙ' -> sb.append('ঙ') // Map Onushshor to Umo (or vice versa, picking Umo)
                
                // Modifiers
                'ঁ' -> {} // Chandrobindu: Ignore
                'ঃ' -> {} // Bisorgo: Ignore (common typo/omission)
                
                // Arabic/Native digits (optional, let's keep them as is or map if needed)
                // '০'..'৯' -> Map to 0-9? No, let's keep distinct unless user asks.
                
                else -> sb.append(char)
            }
        }
        
        // Remove ZWJ/ZWNJ if present (rare but possible in complex scripts)
        // \u200D (ZWJ), \u200C (ZWNJ)
        // For now simple char mapping is enough.
        
        return sb.toString().trim()
    }

    /**
     * Normalizes Bengali digits to English digits.
     */
    fun normalizeDigits(text: String): String {
        return text.replace('০', '0')
            .replace('১', '1')
            .replace('২', '2')
            .replace('৩', '3')
            .replace('৪', '4')
            .replace('৫', '5')
            .replace('৬', '6')
            .replace('৭', '7')
            .replace('৮', '8')
            .replace('৯', '9')
    }
}
