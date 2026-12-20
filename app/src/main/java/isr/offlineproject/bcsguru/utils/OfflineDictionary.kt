package isr.offlineproject.bcsguru.utils

import android.content.Context

/**
 * Fully offline English-to-Bengali dictionary for BCS Guru.
 *
 * Loads **106,100+ word pairs** from `assets/dictionary.tsv` on first access.
 * The data file is generated from the BengaliDictionary dataset by Minhas Kamal
 * (github.com/MinhasKamal/BengaliDictionary) via `scripts/generate_dictionary.py`.
 *
 * Once loaded, the entire dictionary lives in RAM (~10MB) for instant lookups.
 * Supports fuzzy matching with suffix stripping for plurals and verb forms.
 *
 * 100% offline — no internet connection ever needed.
 */
object OfflineDictionary {

    private var wordMap: Map<String, String>? = null
    private val prefixCache = mutableMapOf<String, List<Pair<String, String>>>()
    private var loadAttempted = false

    /** Ensure the dictionary is loaded. Call once during app startup, or on first lookup. */
    fun ensureLoaded(context: Context) {
        if (wordMap == null && !loadAttempted) {
            loadAttempted = true
            try {
                val lines = context.assets.open("dictionary.tsv")
                    .bufferedReader(Charsets.UTF_8)
                    .readLines()
                val map = HashMap<String, String>(lines.size)
                for (line in lines) {
                    if (line.isBlank() || line.startsWith("#")) continue
                    val tab = line.indexOf('\t')
                    if (tab > 0) {
                        val word = line.substring(0, tab).trim().lowercase()
                        val meaning = line.substring(tab + 1).trim()
                        if (word.isNotEmpty() && meaning.isNotEmpty()) {
                            map[word] = meaning
                        }
                    }
                }
                wordMap = map
            } catch (_: Exception) {
                wordMap = emptyMap()
            }
        }
    }

    /** Look up a single English word, returning its Bengali meaning or null. */
    fun lookup(word: String): String? {
        val map = wordMap ?: return null
        val cleaned = word.trim().lowercase()

        // Direct lookup
        map[cleaned]?.let { return it }

        // Try common suffix variations
        val variations = mutableListOf<String>().apply {
            add(cleaned.removeSuffix("s"))
            add(cleaned.removeSuffix("es"))
            add(cleaned.removeSuffix("ed"))
            add(cleaned.removeSuffix("ing"))
            add(cleaned.removeSuffix("ly"))
            add(cleaned.removeSuffix("er"))
            add(cleaned.removeSuffix("est"))
            add(cleaned.removeSuffix("tion"))
            add(cleaned.removeSuffix("ment"))
            add(cleaned.removeSuffix("ness"))
            add(cleaned.removeSuffix("able"))
            add(cleaned.removeSuffix("ible"))
            add(cleaned.removeSuffix("al"))
            add(cleaned.removeSuffix("ive"))
            add(cleaned.removeSuffix("ous"))
            add(cleaned.removeSuffix("ful"))
            add(cleaned.removeSuffix("less"))
            add(cleaned.removeSuffix("ize"))
            add(cleaned.removeSuffix("ise"))
            // y → ied (e.g., carried → carry)
            if (cleaned.endsWith("ied")) add(cleaned.dropLast(3) + "y")
            add(cleaned.removeSuffix("d"))
            add(cleaned.removeSuffix("n"))
            add(cleaned.removeSuffix("en"))
        }.filter { it.length > 2 && it != cleaned }

        for (variant in variations) {
            map[variant]?.let { return it }
        }

        return null
    }

    /** Find all English words in mixed text and return (word, meaning) pairs. */
    fun findAllMeanings(text: String): List<Pair<String, String>> {
        if (text.isBlank() || wordMap == null) return emptyList()
        val words = text
            .replace(Regex("[^a-zA-Z0-9\\s'-]"), " ")
            .split(Regex("\\s+"))
            .map { it.trim().lowercase().removeSuffix("'s").removeSuffix("s'") }
            .filter { it.length > 1 && it.all { c -> c.isLetter() || c == '-' || c == '\'' } }
            .distinct()

        return words.mapNotNull { word ->
            lookup(word)?.let { meaning -> word to meaning }
        }.sortedBy { it.first }
    }

    /** Search words by prefix (for autocomplete-style lookup). */
    fun searchByPrefix(prefix: String, maxResults: Int = 10): List<Pair<String, String>> {
        val map = wordMap ?: return emptyList()
        val key = "$prefix|$maxResults"
        prefixCache[key]?.let { return it }

        val cleaned = prefix.trim().lowercase()
        if (cleaned.length < 1) return emptyList()

        val results = map.entries
            .filter { it.key.startsWith(cleaned) }
            .take(maxResults)
            .map { it.key to it.value }
        prefixCache[key] = results
        return results
    }

    /** Search both English words (prefix first, then substring) and Bangla meanings. */
    fun searchContains(query: String, maxResults: Int = 30): List<Pair<String, String>> {
        val map = wordMap ?: return emptyList()
        val cleaned = query.trim().lowercase()
        if (cleaned.isEmpty()) return emptyList()

        val prefixMatches = ArrayList<Pair<String, String>>(maxResults)
        val otherMatches = ArrayList<Pair<String, String>>(maxResults)
        for ((word, meaning) in map) {
            if (word.startsWith(cleaned)) {
                prefixMatches.add(word to meaning)
                if (prefixMatches.size >= maxResults) break
            } else if (otherMatches.size < maxResults &&
                (word.contains(cleaned) || meaning.lowercase().contains(cleaned))
            ) {
                otherMatches.add(word to meaning)
            }
        }
        return (prefixMatches + otherMatches).take(maxResults)
    }

    private var cachedDailyWord: Pair<String, String>? = null
    private var cachedDailySeed: Long = -1L

    /** Get the word entry at a specific index (for daily-word rotation). */
    fun getWordByIndex(index: Int): Pair<String, String>? {
        val map = wordMap ?: return null
        if (map.isEmpty()) return null
        val size = map.size
        val targetIdx = (index % size).let { if (it < 0) it + size else it }
        val iter = map.entries.iterator()
        var current = 0
        while (iter.hasNext()) {
            val entry = iter.next()
            if (current == targetIdx) {
                return entry.key to entry.value
            }
            current++
        }
        return null
    }

    /** Get a daily word seeded by the date — same word all day, changes daily. */
    fun getDailyWord(year: Int, dayOfYear: Int): Pair<String, String>? {
        val seed = year.toLong() * 1000 + dayOfYear
        if (seed == cachedDailySeed && cachedDailyWord != null) {
            return cachedDailyWord
        }
        val word = getWordByIndex(seed.toInt())
        if (word != null) {
            cachedDailySeed = seed
            cachedDailyWord = word
        }
        return word
    }

    /** Total number of words in the dictionary. */
    fun wordCount(): Int = wordMap?.size ?: 106100
}

/**
 * Extract all English words from mixed Bangla/English text.
 * Works by removing non-ASCII characters, then splitting on whitespace.
 */
fun extractEnglishWords(text: String): List<String> {
    if (text.isBlank()) return emptyList()
    return text
        .replace(Regex("[^a-zA-Z0-9\\s'-]"), " ")
        .split(Regex("\\s+"))
        .map { it.trim().lowercase().removeSuffix("'s") }
        .filter { it.length > 1 }
        .filter { it.all { c -> c.isLetter() || c == '-' } }
        .distinct()
}
