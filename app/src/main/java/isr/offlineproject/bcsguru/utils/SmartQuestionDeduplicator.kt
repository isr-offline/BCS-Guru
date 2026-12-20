package isr.offlineproject.bcsguru.utils

import isr.offlineproject.bcsguru.model.Question

/**
 * Groups near-duplicate / rephrased MCQs within a topic that test the exact same
 * fact and share the same canonical answer — e.g.:
 *   - "ভাষার মুল উপাআন হচ্ছে-"
 *   - "ভাষার মুল উপাদান কোনটি?"
 *   - "ভাষার মুল উপাদান কি?"
 *   - "ভাষার ক্ষুদ্রতম একক বা উপাদান কোণটি?"
 *
 * Safety guards prevent false merges on tricky exam pairs:
 *   1. Canonical correct-answer equivalence (so "উপাদান -> ধ্বনি" never merges
 *      with "উপকরণ -> বাক্য", and "স্বরধ্বনি -> ৭" never merges with "ব্যঞ্জনধ্বনি -> ৩০").
 *   2. Negation polarity match ("কোনটি উপাদান?" vs "কোনটি উপাদান নয়?").
 *   3. Exact numeric multiset match in the stem (protects Math & History years).
 *   4. Quoted-target overlap check (protects vocabulary/spelling target words).
 *   5. Subject-anchor check (keeps "ভাষার ক্ষুদ্রতম একক" separate from "শব্দের ক্ষুদ্রতম একক").
 */
object SmartQuestionDeduplicator {

    data class QuestionCluster(
        val representative: Question,
        val variants: List<Question>,
        val allIds: List<String>
    )

    private val NUM_WORDS = mapOf(
        "এক" to "1", "দুই" to "2", "তিন" to "3", "চার" to "4", "পাঁচ" to "5",
        "ছয়" to "6", "ছয়" to "6", "সাত" to "7", "আট" to "8", "নয়" to "9",
        "নয়" to "9", "দশ" to "10"
    )

    private val STOP_WORDS = setOf(
        "কোনটি", "কোণটি", "কী", "কি", "কাকে", "কত", "কতটি", "কয়টি", "কয়টি", "কোন",
        "কখন", "কোথায়", "কোথায়", "কেন", "কিসের", "কার", "কে", "হচ্ছে", "হলো", "হল",
        "হয়", "হয়", "বলে", "বলা", "থাকে", "নিচের", "নিম্নের", "কোনটির", "বলতে",
        "বোঝায়", "বুঝায়", "কতভাগে", "কয়ভাগে", "কয়ভাগে", "প্রধানত", "সাধারণত",
        "মূলত", "বা", "এবং", "ও", "এর", "থেকে", "হতে", "জন্য", "মধ্যে", "একটি",
        "which", "what", "who", "whom", "whose", "when", "where", "why", "how",
        "is", "are", "was", "were", "the", "a", "an", "of", "following", "correct",
        "choose", "select", "identify", "find", "out", "called", "known", "as",
        "means", "meant", "by", "word", "form", "into", "change"
    )

    private val NEG_WORDS = setOf(
        "নয়", "নয়", "না", "নেই", "ব্যতীত", "ছাড়া", "ছাড়া",
        "not", "never", "except", "incorrect", "false", "wrong"
    )

    private val OPTIONAL_INTENSIFIERS = setOf("মুল", "প্রধান")
    private val GENERIC_DESCRIPTOR_TOKENS = setOf(
        "মুল", "প্রধান", "ক্ষুদ্রতম", "বৃহত্তম", "একক", "অংস", "উপাদান", "প্রথম", "সর্বোচ্চ", "সর্বনিম্ন"
    )

    private val NUMBER_REGEX = Regex("\\d+(?:\\.\\d+)?")
    private val WORD_REGEX = Regex("[\\p{L}\\p{M}\\p{N}]+")
    private val QUOTE_REGEX = Regex("['\"‘’“”]([^'\"‘’“”]{2,40})['\"‘’“”]")
    private val PURE_COUNT_ANS_REGEX = Regex("^0*(\\d+)(?:\\s*(?:টি|টা|জন|ভাগে|প্রকার|অংশ))?$")
    private val NON_ALNUM_REGEX = Regex("[^\\p{L}\\p{M}\\p{N}\\s.]")
    private val MULTI_SPACE_REGEX = Regex("\\s+")

    private data class Features(
        val bucketKey: String,
        val quotes: Set<String>,
        val tokens: Set<String>,
        val anchors: Set<String>,
        val trigrams: Set<String>
    )

    fun clusterQuestions(questions: List<Question>): List<QuestionCluster> {
        if (questions.size <= 1) {
            return questions.map { QuestionCluster(it, emptyList(), listOf(it.id)) }
        }

        data class MutableGroup(
            val firstIndex: Int,
            val items: MutableList<Pair<Question, Features>>
        )

        val buckets = HashMap<String, MutableList<MutableGroup>>()
        val allGroups = ArrayList<MutableGroup>(questions.size)

        questions.forEachIndexed { idx, q ->
            val correctText = q.options.getOrNull(q.correctAnswer)?.trim().orEmpty()
            val feat = extractFeatures(q.question, correctText)
            if (feat == null) {
                val g = MutableGroup(idx, mutableListOf(q to Features("", emptySet(), emptySet(), emptySet(), emptySet())))
                allGroups.add(g)
                return@forEachIndexed
            }

            val candidates = buckets.getOrPut(feat.bucketKey) { mutableListOf() }
            var matchedGroup: MutableGroup? = null
            for (g in candidates) {
                val f0 = g.items[0].second
                val f1 = g.items.getOrNull(1)?.second
                if (isDuplicate(feat, f0) || (f1 != null && isDuplicate(feat, f1))) {
                    matchedGroup = g
                    break
                }
            }

            if (matchedGroup != null) {
                matchedGroup.items.add(q to feat)
            } else {
                val g = MutableGroup(idx, mutableListOf(q to feat))
                candidates.add(g)
                allGroups.add(g)
            }
        }

        return allGroups.map { g ->
            if (g.items.size == 1) {
                val q = g.items[0].first
                QuestionCluster(q, emptyList(), listOf(q.id))
            } else {
                val qs = g.items.map { it.first }
                val best = chooseBestRepresentative(qs)
                val allIds = qs.map { it.id }
                val seenTexts = HashSet<String>()
                seenTexts.add(best.question.trim())
                val distinctVariants = qs.filter { it.id != best.id && seenTexts.add(it.question.trim()) }
                QuestionCluster(best, distinctVariants, allIds)
            }
        }
    }

    private fun chooseBestRepresentative(qs: List<Question>): Question {
        return qs.maxWithOrNull(
            compareBy<Question>(
                { !it.questionImg.isNullOrBlank() || !it.opt1Img.isNullOrBlank() },
                { val t = it.question.trim(); t.endsWith("?") || t.endsWith("—") || t.endsWith("-") || t.endsWith("।") },
                { (it.explanation?.length ?: 0).coerceAtMost(400) / 40 },
                { it.question.trim().length in 18..140 }
            )
        ) ?: qs.first()
    }

    private fun toAsciiDigits(s: String): String {
        val sb = StringBuilder(s.length)
        for (ch in s) {
            if (ch in '০'..'৯') {
                sb.append(('0'.code + (ch.code - '০'.code)).toChar())
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun phoneticNormalize(raw: String): String {
        var s = toAsciiDigits(raw).lowercase()
        s = s.replace("য়", "য়").replace("ড়", "ড়").replace("ঢ়", "ঢ়")
        s = s.replace("ী", "ি").replace("ূ", "ু")
        s = s.replace("ণ", "ন").replace("ষ", "স").replace("শ", "স")
        s = s.replace("মৌলিক", "মুল").replace("মূল", "মুল")
        return s
    }

    private fun canonicalAnswer(ans: String): String {
        var s = toAsciiDigits(ans).trim().lowercase()
        if (s.isEmpty()) return ""
        s = s.replace("য়", "য়").replace("ড়", "ড়").replace("ঢ়", "ঢ়")
        s = s.replace("$", "").replace("\\%", "%")
        s = NON_ALNUM_REGEX.replace(s, " ")
        s = MULTI_SPACE_REGEX.replace(s, " ").trim()
        for ((word, digit) in NUM_WORDS) {
            if (s == word || s == "${word}টি" || s == "$word টি") return digit
        }
        PURE_COUNT_ANS_REGEX.matchEntire(s)?.let { return it.groupValues[1] }
        return phoneticNormalize(s)
    }

    private fun extractFeatures(question: String, correctText: String): Features? {
        val trimmedQ = question.trim()
        if (trimmedQ.isEmpty() || trimmedQ.startsWith("[চিত্র")) return null
        val ansCanon = canonicalAnswer(correctText)
        if (ansCanon.isEmpty()) return null

        val asciiLower = toAsciiDigits(trimmedQ).lowercase()
        val nums = NUMBER_REGEX.findAll(asciiLower).map { it.value.trimStart('0').ifEmpty { "0" } }.sorted().joinToString(",")
        val rawWords = WORD_REGEX.findAll(asciiLower).map { it.value }.toList()
        val hasNeg = rawWords.any { it in NEG_WORDS }

        val quotes = QUOTE_REGEX.findAll(trimmedQ)
            .map { phoneticNormalize(it.groupValues[1].trim()) }
            .filter { it.length >= 2 }
            .toSet()

        val rawStem = rawWords
            .filter { it !in STOP_WORDS }
            .map { phoneticNormalize(it) }
            .filter { it.isNotEmpty() }
            .map { tok ->
                if (tok.length >= 4 && tok.endsWith("র") && tok[0].code >= 0x0980) {
                    tok.dropLast(1)
                } else {
                    tok
                }
            }
            .toSet()

        if (rawStem.isEmpty()) return null

        val withoutIntensifiers = rawStem - OPTIONAL_INTENSIFIERS
        val stemTokens = if (withoutIntensifiers.size >= 2) withoutIntensifiers else rawStem
        val anchors = stemTokens - GENERIC_DESCRIPTOR_TOKENS

        val coreStr = stemTokens.sorted().joinToString(" ")
        val trigrams = if (coreStr.length >= 3) {
            (0..coreStr.length - 3).mapTo(HashSet(coreStr.length)) { coreStr.substring(it, it + 3) }
        } else {
            setOf(coreStr)
        }

        val bucketKey = "$ansCanon|$hasNeg|$nums"
        return Features(
            bucketKey = bucketKey,
            quotes = quotes,
            tokens = stemTokens,
            anchors = anchors,
            trigrams = trigrams
        )
    }

    private fun isDuplicate(f1: Features, f2: Features): Boolean {
        if (f1.quotes.isNotEmpty() && f2.quotes.isNotEmpty() && (f1.quotes intersect f2.quotes).isEmpty()) {
            return false
        }

        val g1 = f1.trigrams
        val g2 = f2.trigrams
        val dice = if (g1.isNotEmpty() && g2.isNotEmpty()) {
            val shared = g1.count { it in g2 }
            (2.0 * shared) / (g1.size + g2.size)
        } else 0.0

        // Subject-anchor guard (e.g., "ভাষার ক্ষুদ্রতম একক" vs "শব্দের ক্ষুদ্রতম একক")
        if (f1.anchors.isNotEmpty() && f2.anchors.isNotEmpty() && (f1.anchors intersect f2.anchors).isEmpty()) {
            if (dice < 0.80) return false
        }

        val t1 = f1.tokens
        val t2 = f2.tokens
        if (t1 == t2) return true

        val inter = t1.count { it in t2 }
        val smaller = minOf(t1.size, t2.size)
        val larger = maxOf(t1.size, t2.size)

        if (smaller >= 2 && inter == smaller && larger <= smaller + 2) return true
        if (larger > 0 && inter.toDouble() / larger >= 0.72) return true
        if (dice >= 0.72) return true

        return false
    }
}
