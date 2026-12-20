package isr.offlineproject.bcsguru

import isr.offlineproject.bcsguru.model.Question
import isr.offlineproject.bcsguru.utils.SmartQuestionDeduplicator
import org.junit.Assert.assertEquals
import org.junit.Test

class SmartQuestionDeduplicatorTest {

    private fun mcq(id: String, q: String, ans: String, distractors: List<String> = listOf("বর্ণ", "শব্দ", "বাক্য")): Question {
        val opts = listOf(ans) + distractors.take(3)
        return Question(
            id = id,
            question = q,
            options = opts,
            correctAnswer = 0,
            explanation = "ব্যাখ্যা",
            subject = "১. বাংলা ভাষা ও সাহিত্য",
            difficulty = "Easy",
            category = "ভাষা (ব্যাকরণ)",
            subcategory = "ধ্বনি ও বর্ণ",
            topic = "ধ্বনি",
            importance = "High"
        )
    }

    @Test
    fun `collapses user example dhwani variations including typos into one cluster`() {
        val items = listOf(
            mcq("1", "ভাষার মুল উপাআন হচ্ছে", "ধ্বনি"),
            mcq("2", "ভাষার মুল উপাদান কোনটি", "ধ্বনি"),
            mcq("3", "ভাষার মুল উপাদান কি", "ধ্বনি"),
            mcq("4", "ভাষার ক্ষুদ্রতম একক বা উপাদান কোণটি", "ধ্বনি")
        )
        val clusters = SmartQuestionDeduplicator.clusterQuestions(items)
        assertEquals(1, clusters.size)
        assertEquals(4, clusters.first().allIds.size)
        assertEquals(3, clusters.first().variants.size)
    }

    @Test
    fun `never merges tricky distinct pairs with different answers or negation`() {
        val items = listOf(
            mcq("1", "ভাষার মূল উপাদান কোনটি?", "ধ্বনি"),
            mcq("2", "ভাষার মূল উপকরণ কোনটি?", "বাক্য", listOf("ধ্বনি", "শব্দ", "বর্ণ")),
            mcq("3", "কোনটি ভাষার মৌলিক উপাদান নয়?", "বর্ণ", listOf("ধ্বনি", "শব্দ", "বাক্য")),
            mcq("4", "শব্দের ক্ষুদ্রতম একক কোনটি?", "ধ্বনি")
        )
        val clusters = SmartQuestionDeduplicator.clusterQuestions(items)
        assertEquals(4, clusters.size)
    }
}
