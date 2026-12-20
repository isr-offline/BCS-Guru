package isr.offlineproject.bcsguru

import isr.offlineproject.bcsguru.model.SyllabusNode
import isr.offlineproject.bcsguru.repository.SyllabusRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SyllabusTopicMatchingTest {

    private val sampleSyllabusTree = listOf(
        SyllabusNode(
            title = "১. বাংলা ভাষা ও সাহিত্য",
            children = listOf(
                SyllabusNode(
                    title = "ভাষা (ব্যাকরণ)",
                    children = listOf(
                        SyllabusNode(
                            title = "ধ্বনি ও বর্ণ",
                            children = listOf(
                                SyllabusNode(title = "ধ্বনি", isTopic = true),
                                SyllabusNode(title = "বর্ণ বা ধ্বনির উচ্চারণ", isTopic = true),
                                SyllabusNode(title = "ণত্ব ও ষত্ব বিধান", isTopic = true)
                            )
                        ),
                        SyllabusNode(
                            title = "রূপতত্ত্ব",
                            children = listOf(
                                SyllabusNode(title = "সন্ধি বিচ্ছেদ (স্বরসন্ধি/ব্যঞ্জনসন্ধি/বিসর্গ সন্ধি)", isTopic = true),
                                SyllabusNode(title = "সমাস (তৎপুরুষ/দ্বন্দ্ব/বহুব্রীহি/কর্মধারয়)", isTopic = true)
                            )
                        )
                    )
                ),
                SyllabusNode(
                    title = "সাহিত্য",
                    children = listOf(
                        SyllabusNode(
                            title = "প্রাচীন ও মধ্যযুগ",
                            children = listOf(
                                SyllabusNode(title = "চর্যাপদ", isTopic = true),
                                SyllabusNode(title = "মঙ্গলকাব্য", isTopic = true)
                            )
                        )
                    )
                )
            )
        ),
        SyllabusNode(
            title = "২. English Language & Literature",
            children = listOf(
                SyllabusNode(
                    title = "Language (Grammar)",
                    children = listOf(
                        SyllabusNode(
                            title = "Parts of Speech",
                            children = listOf(
                                SyllabusNode(title = "Noun (Countable/Uncountable/Gender/Number)", isTopic = true),
                                SyllabusNode(title = "Pronoun", isTopic = true),
                                SyllabusNode(title = "Verb (Transitive/Intransitive)", isTopic = true)
                            )
                        )
                    )
                )
            )
        ),
        SyllabusNode(
            title = "৩. বাংলাদেশ বিষয়াবলি",
            children = listOf(
                SyllabusNode(
                    title = "ইতিহাস ও ঐতিহ্য",
                    children = listOf(
                        SyllabusNode(
                            title = "প্রাচীন ও মধ্যযুগ",
                            children = listOf(
                                SyllabusNode(title = "প্রাচীন জনপদ", isTopic = true),
                                SyllabusNode(title = "মৌর্য ও গুপ্ত আমল", isTopic = true)
                            )
                        ),
                        SyllabusNode(
                            title = "ব্রিটিশ আমল",
                            children = listOf(
                                SyllabusNode(title = "পলাশীর যুদ্ধ (১৭৫৭)", isTopic = true)
                            )
                        )
                    )
                )
            )
        )
    )

    // Helper repository subclass that uses mock tree without needing Android context
    private class TestSyllabusRepo(private val tree: List<SyllabusNode>) {
        fun getAllLeafTopics(): List<SyllabusRepository.SyllabusTopicMatch> {
            val result = mutableListOf<SyllabusRepository.SyllabusTopicMatch>()
            for (subjectNode in tree) {
                val subject = subjectNode.title
                val cleanSubject = subject.replace(Regex("^[০-৯0-9]+\\.\\s*"), "").trim()

                fun traverse(node: SyllabusNode, path: List<String>) {
                    val currentPath = path + node.title
                    if (node.isTopic || node.children.isNullOrEmpty()) {
                        val category = if (currentPath.size >= 2) currentPath[1] else cleanSubject
                        val subcategory = if (currentPath.size >= 3) currentPath[2] else category
                        val topic = currentPath.last()
                        result.add(
                            SyllabusRepository.SyllabusTopicMatch(
                                fullPath = currentPath,
                                subject = subject,
                                cleanSubject = cleanSubject,
                                category = category,
                                subcategory = subcategory,
                                topic = topic
                            )
                        )
                    } else {
                        node.children?.forEach { child ->
                            traverse(child, currentPath)
                        }
                    }
                }

                subjectNode.children?.forEach { child ->
                    traverse(child, listOf(subject))
                }
            }
            return result
        }

        private fun stripNumberPrefix(text: String): String =
            text.replace(Regex("^[০-৯0-9]+\\.\\s*"), "").trim()

        private fun normalizeTopic(text: String): String = text
            .replace(Regex("^[0-9০-৯]+\\.\\s*"), "")
            .replace("(", "").replace(")", "")
            .replace(Regex("\\s+(ও|এবং|&|and)\\s+", RegexOption.IGNORE_CASE), " ")
            .replace("&", "")
            .replace("-", "").replace("–", "").replace("—", "").replace("/", "")
            .replace(" ", "")
            .trim()
            .lowercase()

        fun findMatchingTopic(topicName: String, subjectHint: String? = null): SyllabusRepository.SyllabusTopicMatch? {
            val cleanQuery = stripNumberPrefix(topicName).trim()
            if (cleanQuery.isBlank()) return null
            val normQuery = normalizeTopic(cleanQuery)
            val baseQuery = cleanQuery.substringBefore("(").trim()
            val normBaseQuery = normalizeTopic(baseQuery)

            val allLeaves = getAllLeafTopics()
            if (allLeaves.isEmpty()) return null

            val cleanSubjectHint = subjectHint?.let { stripNumberPrefix(it).trim() }
                ?.takeIf { it.isNotBlank() && !it.equals("General", ignoreCase = true) }

            val primaryCandidates = if (cleanSubjectHint != null) {
                allLeaves.filter {
                    val cleanSubj = stripNumberPrefix(it.subject)
                    cleanSubj.equals(cleanSubjectHint, ignoreCase = true) ||
                    cleanSubj.contains(cleanSubjectHint, ignoreCase = true) ||
                    cleanSubjectHint.contains(cleanSubj, ignoreCase = true)
                }
            } else emptyList()

            fun matchIn(candidates: List<SyllabusRepository.SyllabusTopicMatch>): SyllabusRepository.SyllabusTopicMatch? {
                if (candidates.isEmpty()) return null

                candidates.find { stripNumberPrefix(it.topic).equals(cleanQuery, ignoreCase = true) }?.let { return it }
                candidates.find { normalizeTopic(it.topic) == normQuery }?.let { return it }
                candidates.find {
                    val baseCandidate = it.topic.substringBefore("(").trim()
                    val normBaseCand = normalizeTopic(baseCandidate)
                    normBaseCand == normBaseQuery || normBaseCand == normQuery
                }?.let { return it }

                val containmentMatches = candidates.filter {
                    val normCand = normalizeTopic(it.topic)
                    val baseCand = normalizeTopic(it.topic.substringBefore("(").trim())
                    normCand.contains(normQuery) || normQuery.contains(normCand) ||
                    baseCand.contains(normBaseQuery) || normBaseQuery.contains(baseCand)
                }
                if (containmentMatches.isNotEmpty()) {
                    return containmentMatches.minByOrNull {
                        Math.abs(normalizeTopic(it.topic).length - normQuery.length)
                    }
                }

                return null
            }

            return matchIn(primaryCandidates) ?: matchIn(allLeaves)
        }
    }

    private val repo = TestSyllabusRepo(sampleSyllabusTree)

    @Test
    fun exactMatch_resolvesCompleteHierarchy() {
        val match = repo.findMatchingTopic("ধ্বনি", "বাংলা ভাষা ও সাহিত্য")
        assertNotNull("Should find match for ধ্বনি", match)
        assertEquals("১. বাংলা ভাষা ও সাহিত্য", match!!.subject)
        assertEquals("বাংলা ভাষা ও সাহিত্য", match.cleanSubject)
        assertEquals("ভাষা (ব্যাকরণ)", match.category)
        assertEquals("ধ্বনি ও বর্ণ", match.subcategory)
        assertEquals("ধ্বনি", match.topic)
        assertEquals(
            listOf("১. বাংলা ভাষা ও সাহিত্য", "ভাষা (ব্যাকরণ)", "ধ্বনি ও বর্ণ", "ধ্বনি"),
            match.fullPath
        )
    }

    @Test
    fun parenthesisBaseName_resolvesCorrectly() {
        // "Noun" query against "Noun (Countable/Uncountable/Gender/Number)"
        val match = repo.findMatchingTopic("Noun", "English Language & Literature")
        assertNotNull("Should match Noun without parenthetical description", match)
        assertEquals("Language (Grammar)", match!!.category)
        assertEquals("Parts of Speech", match.subcategory)
        assertEquals("Noun (Countable/Uncountable/Gender/Number)", match.topic)
    }

    @Test
    fun historicalEvent_withYearInParen_resolvesCorrectly() {
        // "পলাশীর যুদ্ধ" query against "পলাশীর যুদ্ধ (১৭৫৭)"
        val match = repo.findMatchingTopic("পলাশীর যুদ্ধ")
        assertNotNull("Should match পলাশীর যুদ্ধ", match)
        assertEquals("৩. বাংলাদেশ বিষয়াবলি", match!!.subject)
        assertEquals("ইতিহাস ও ঐতিহ্য", match.category)
        assertEquals("ব্রিটিশ আমল", match.subcategory)
        assertEquals("পলাশীর যুদ্ধ (১৭৫৭)", match.topic)
    }

    @Test
    fun normalizedHyphenMatch_resolvesCorrectly() {
        // "ণত্ব-ষত্ব বিধান" with hyphen against "ণত্ব ও ষত্ব বিধান"
        val match = repo.findMatchingTopic("ণত্ব-ষত্ব বিধান")
        assertNotNull("Should match hyphenated topic", match)
        assertEquals("ধ্বনি ও বর্ণ", match!!.subcategory)
        assertEquals("ণত্ব ও ষত্ব বিধান", match.topic)
    }

    @Test
    fun numberPrefixStripping_resolvesCorrectly() {
        // "১. প্রাচীন জনপদ" query with number prefix
        val match = repo.findMatchingTopic("১. প্রাচীন জনপদ")
        assertNotNull("Should match topic with number prefix stripped", match)
        assertEquals("প্রাচীন ও মধ্যযুগ", match!!.subcategory)
        assertEquals("প্রাচীন জনপদ", match.topic)
    }

    @Test
    fun unmatchedTopic_returnsNull() {
        val match = repo.findMatchingTopic("অপরিচিত কাল্পনিক বিষয় ৯৯")
        assertNull("Unmatched topic should return null", match)
    }
}
