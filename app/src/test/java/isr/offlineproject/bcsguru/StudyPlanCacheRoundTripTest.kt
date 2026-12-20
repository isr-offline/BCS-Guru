package isr.offlineproject.bcsguru

import com.google.gson.Gson
import isr.offlineproject.bcsguru.model.PreparationAnalysis
import isr.offlineproject.bcsguru.model.StudyPhase
import isr.offlineproject.bcsguru.model.StudyPlan
import isr.offlineproject.bcsguru.model.StudyPlanDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Proves the study-plan disk cache (question_repository's study_plan_cache.json)
 * round-trips through plain Gson — the riskiest part is Kotlin [Pair] fields in
 * [PreparationAnalysis] (Gson reconstructs them via Unsafe + field reflection).
 * If this ever fails, the cache must stop being trusted and fall back to a
 * rebuild (loadStudyPlanCache catches and returns null).
 */
class StudyPlanCacheRoundTripTest {

    private val gson = Gson()

    private fun samplePlan() = StudyPlan(
        planDays = 30,
        startDate = "2026-08-01",
        generatedAt = 12345L,
        totalTopics = 90,
        completedTopics = 12,
        totalQuestions = 2400,
        perDayQuestionTarget = 80,
        days = listOf(
            StudyPlanDay(
                dayNumber = 1,
                date = "2026-08-01",
                phase = StudyPhase.FOUNDATION,
                subjects = listOf("বাংলা সাহিত্য", "ইংরেজি"),
                topicPaths = listOf(
                    listOf("বাংলা সাহিত্য", "কবিতা", "কাজী নজরুল ইসলাম"),
                    listOf("ইংরেজি", "Grammar", "Tense")
                ),
                questionTarget = 80,
                readingMinutesTarget = 120,
                isToday = true
            ),
            StudyPlanDay(
                dayNumber = 2,
                date = "2026-08-02",
                phase = StudyPhase.CORE,
                questionTarget = 80
            ),
            StudyPlanDay(
                dayNumber = 3,
                date = "2026-08-03",
                phase = StudyPhase.REVISION,
                isRevisionDay = true
            )
        )
    )

    private fun sampleAnalysis() = PreparationAnalysis(
        readinessPercent = 40,
        planProgressPercent = 3,
        onTrack = true,
        dayNumber = 1,
        topicsLeft = 78,
        weakSubjects = listOf("ইংরেজি" to 35, "সাধারণ বিজ্ঞান" to 42),
        strongSubjects = listOf("বাংলা সাহিত্য" to 88),
        untouchedSubjects = listOf("ভূগোল"),
        advice = listOf("দুর্বল বিভাগে বেশি সময় দিন"),
        nextFocusTopics = listOf(listOf("ইংরেজি", "Grammar", "Tense")),
        planDayStreak = 2,
        bestPlanDayStreak = 5
    )

    @Test
    fun studyPlan_roundTrips_throughPlainGson() {
        val original = samplePlan()
        val restored = gson.fromJson(gson.toJson(original), StudyPlan::class.java)

        assertEquals(original.planDays, restored.planDays)
        assertEquals(original.startDate, restored.startDate)
        assertEquals(original.totalTopics, restored.totalTopics)
        assertEquals(original.perDayQuestionTarget, restored.perDayQuestionTarget)
        assertEquals(original.days.size, restored.days.size)

        val d0 = restored.days[0]
        assertEquals(1, d0.dayNumber)
        assertEquals("2026-08-01", d0.date)
        assertEquals(StudyPhase.FOUNDATION, d0.phase)
        assertEquals(80, d0.questionTarget)
        assertEquals(2, d0.topicPaths.size)
        assertEquals(listOf("বাংলা সাহিত্য", "কবিতা", "কাজী নজরুল ইসলাম"), d0.topicPaths[0])
        assertTrue("revision day flag must survive", restored.days[2].isRevisionDay)
    }

    @Test
    fun analysisPairs_roundTrip_asRealPairs() {
        val original = sampleAnalysis()
        val restored = gson.fromJson(gson.toJson(original), PreparationAnalysis::class.java)

        assertEquals(40, restored.readinessPercent)
        assertEquals(2, restored.planDayStreak)
        assertEquals(listOf("ভূগোল"), restored.untouchedSubjects)

        // The critical bit: Pair fields must come back as REAL Pairs, not
        // LinkedTreeMaps — otherwise the UI crashes with a ClassCastException
        // when it reads .first / .second.
        assertEquals(original.weakSubjects.size, restored.weakSubjects.size)
        assertTrue("weakSubjects must deserialize to Pair instances",
            restored.weakSubjects.all { it is Pair<*, *> })
        assertEquals(35, restored.weakSubjects[0].second)
        assertEquals("ইংরেজি", restored.weakSubjects[0].first)
        assertTrue("strongSubjects must deserialize to Pair instances",
            restored.strongSubjects.all { it is Pair<*, *> })
        assertEquals(88, restored.strongSubjects[0].second)
    }
}
