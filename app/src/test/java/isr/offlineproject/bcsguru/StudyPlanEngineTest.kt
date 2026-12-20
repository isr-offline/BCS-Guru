package isr.offlineproject.bcsguru

import isr.offlineproject.bcsguru.model.SyllabusNode
import isr.offlineproject.bcsguru.service.StudyPlanEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Regression tests for the plan-day stability fix: once a day (today or past)
 * is completed, rebuilding the plan must NOT refill that day with fresh topics.
 * Before the fix, every rebuild re-assigned the first batch of remaining topics
 * to day 0, so the user could tap "mark day complete" repeatedly and progress
 * jumped 9 → 18 → 27 … for the same day.
 */
class StudyPlanEngineTest {

    private val today: String =
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

    private fun syllabus(topicCount: Int): List<SyllabusNode> = listOf(
        SyllabusNode(
            "Subject",
            children = (1..topicCount).map { SyllabusNode("Topic $it", isTopic = true) }
        )
    )

    @Test
    fun completedDay_isNeverRefilled_onRebuild() {
        // 90 topics over 30 days -> capacity 3, so today starts with 3 topics.
        val tree = syllabus(90)
        val first = StudyPlanEngine.buildPlan(
            syllabusTree = tree,
            completedPaths = emptySet(),
            readPaths = emptySet(),
            accuracyBySubject = emptyMap(),
            planDays = 30,
            startDate = today
        )
        val todayTopics = first.days[0].topicPaths
        assertTrue("today should have topics on the first build", todayTopics.isNotEmpty())
        val doneKeys = todayTopics.map { it.joinToString(" > ") }.toSet()

        // Rebuild exactly like completePlanDay() does: topics now in readTopicPaths.
        val second = StudyPlanEngine.buildPlan(
            syllabusTree = tree,
            completedPaths = emptySet(),
            readPaths = doneKeys,
            accuracyBySubject = emptyMap(),
            planDays = 30,
            startDate = today,
            previousPlan = first
        )
        assertTrue(
            "completed day must stay empty after rebuild (no refill)",
            second.days[0].topicPaths.isEmpty()
        )

        // And it stays empty on every further rebuild.
        val third = StudyPlanEngine.buildPlan(
            syllabusTree = tree,
            completedPaths = emptySet(),
            readPaths = doneKeys,
            accuracyBySubject = emptyMap(),
            planDays = 30,
            startDate = today,
            previousPlan = second
        )
        assertTrue("completed day must never get refilled", third.days[0].topicPaths.isEmpty())

        // Future days still get scheduled.
        assertTrue("future days must keep being scheduled", second.days[1].topicPaths.isNotEmpty())
    }

    @Test
    fun partiallyCompletedDay_keepsOnlyUnfinishedTopics() {
        val tree = syllabus(90)
        val first = StudyPlanEngine.buildPlan(
            syllabusTree = tree,
            completedPaths = emptySet(),
            readPaths = emptySet(),
            accuracyBySubject = emptyMap(),
            planDays = 30,
            startDate = today
        )
        val todayTopics = first.days[0].topicPaths
        val doneKeys = todayTopics.take(1).map { it.joinToString(" > ") }.toSet()
        val unfinished = todayTopics.drop(1).map { it.joinToString(" > ") }.toSet()

        val rebuilt = StudyPlanEngine.buildPlan(
            syllabusTree = tree,
            completedPaths = emptySet(),
            readPaths = doneKeys,
            accuracyBySubject = emptyMap(),
            planDays = 30,
            startDate = today,
            previousPlan = first
        )
        val remaining = rebuilt.days[0].topicPaths.map { it.joinToString(" > ") }.toSet()
        assertEquals("partial day keeps exactly the unfinished topics, no new ones", unfinished, remaining)
    }

    @Test
    fun completedTopics_neverReappearInAnyDay() {
        val tree = syllabus(90)
        val first = StudyPlanEngine.buildPlan(
            syllabusTree = tree,
            completedPaths = emptySet(),
            readPaths = emptySet(),
            accuracyBySubject = emptyMap(),
            planDays = 30,
            startDate = today
        )
        val doneKeys = first.days[0].topicPaths.map { it.joinToString(" > ") }.toSet()

        val rebuilt = StudyPlanEngine.buildPlan(
            syllabusTree = tree,
            completedPaths = emptySet(),
            readPaths = doneKeys,
            accuracyBySubject = emptyMap(),
            planDays = 30,
            startDate = today,
            previousPlan = first
        )
        val allScheduled = rebuilt.days.flatMap { it.topicPaths.map { p -> p.joinToString(" > ") } }.toSet()
        assertTrue("completed topics must never be scheduled again", allScheduled.intersect(doneKeys).isEmpty())
    }

    @Test
    fun questionTargetProgress_creditsExtraQuestions() {
        // No plan day -> no target, no extra.
        assertEquals(0, StudyPlanEngine.questionTargetProgress(null, 42).target)
        assertEquals(0, StudyPlanEngine.questionTargetProgress(null, 42).extra)

        // Solved less than target -> extra 0, solved reported honestly.
        val under = StudyPlanEngine.questionTargetProgress(planDay(target = 50), 30)
        assertEquals(50, under.target)
        assertEquals(30, under.solved)
        assertEquals(0, under.extra)

        // Solved exactly the target -> no extra.
        assertEquals(0, StudyPlanEngine.questionTargetProgress(planDay(target = 50), 50).extra)

        // Solved BEYOND the target -> extra credited (the "🚀 +N" badge).
        val over = StudyPlanEngine.questionTargetProgress(planDay(target = 50), 77)
        assertEquals(50, over.target)
        assertEquals(77, over.solved)
        assertEquals(27, over.extra)
    }

    @Test
    fun planDayMilestone_tiers() {
        assertEquals(50, StudyPlanEngine.planDayMilestone(7).milestoneXp)
        assertEquals(150, StudyPlanEngine.planDayMilestone(30).milestoneXp)
        // 60 must get its own tier (300), not the 30-day tier (60 % 30 == 0).
        assertEquals(300, StudyPlanEngine.planDayMilestone(60).milestoneXp)
        assertEquals(500, StudyPlanEngine.planDayMilestone(100).milestoneXp)
        assertEquals(0, StudyPlanEngine.planDayMilestone(0).milestoneXp)
        assertEquals(0, StudyPlanEngine.planDayMilestone(1).milestoneXp)
        assertEquals(100, StudyPlanEngine.planDayMilestone(100).milestoneDay)
    }

    @Test
    fun questionTargetMilestone_tiers() {
        // Same tier structure as the plan-day streak, but no base XP.
        assertEquals(0, StudyPlanEngine.questionTargetMilestone(0).baseXp)
        assertEquals(0, StudyPlanEngine.questionTargetMilestone(0).milestoneXp)
        assertEquals(50, StudyPlanEngine.questionTargetMilestone(7).milestoneXp)
        assertEquals(150, StudyPlanEngine.questionTargetMilestone(30).milestoneXp)
        // 60 must get its own tier (300), not the 30-day one.
        assertEquals(300, StudyPlanEngine.questionTargetMilestone(60).milestoneXp)
        assertEquals(500, StudyPlanEngine.questionTargetMilestone(100).milestoneXp)
        assertEquals(7, StudyPlanEngine.questionTargetMilestone(7).milestoneDay)
        assertEquals(100, StudyPlanEngine.questionTargetMilestone(100).milestoneDay)
        // Never fires for a non-positive streak.
        assertEquals(0, StudyPlanEngine.questionTargetMilestone(-3).milestoneXp)
        assertEquals(0, StudyPlanEngine.questionTargetMilestone(1).milestoneXp)
    }

    private fun planDay(target: Int) = isr.offlineproject.bcsguru.model.StudyPlanDay(
        dayNumber = 1,
        date = today,
        phase = isr.offlineproject.bcsguru.model.StudyPhase.CORE,
        questionTarget = target
    )

    @Test
    fun adaptTopicList_planDerivedCarryover_attributesOverdueDays() {
        val today = "2026-08-06"
        val plan = isr.offlineproject.bcsguru.model.StudyPlan(
            planDays = 30,
            startDate = "2026-08-01",
            days = listOf(
                planDay(1).copy(date = "2026-08-04", topicPaths = listOf(listOf("S", "Old A"))),
                planDay(2).copy(date = "2026-08-05", topicPaths = listOf(listOf("S", "Old B"), listOf("S", "Done B"))),
                planDay(3).copy(date = "2026-08-06", topicPaths = listOf(listOf("S", "Today")))
            )
        )
        val base = listOf(
            isr.offlineproject.bcsguru.model.RecommendedTopic(
                subject = "S", topicPath = listOf("S", "Today")
            )
        )

        val adapted = StudyPlanEngine.adaptTopicList(
            base = base,
            previous = emptyList(),
            readTopicPaths = setOf("S > Done B"),
            completedSyllabusPaths = emptySet(),
            todayCompletedKeys = emptySet(),
            today = today,
            plan = plan
        )

        val carry = adapted.filter {
            it.adaptState == isr.offlineproject.bcsguru.model.TopicAdaptState.CARRYOVER
        }
        assertEquals("both unfinished past-day topics must roll over", 2, carry.size)

        val oldA = carry.first { it.topicPath == listOf("S", "Old A") }
        assertEquals("2026-08-04", oldA.owedFromDate)
        assertEquals("Old A is 2 days overdue", 2, oldA.daysOverdue)
        assertEquals("read topics must never roll over", 0, carry.count { it.topicPath == listOf("S", "Done B") })
        // Most overdue first: Old A (2 days) before Old B (1 day).
        assertEquals(listOf("S", "Old A"), carry[0].topicPath)
        assertEquals(listOf("S", "Old B"), carry[1].topicPath)
    }

    @Test
    fun adaptTopicList_withoutPlan_fallsBackToPreviousList() {
        val today = "2026-08-06"
        val prev = listOf(
            isr.offlineproject.bcsguru.model.RecommendedTopic(
                subject = "S", topicPath = listOf("S", "Old")
            )
        )
        val adapted = StudyPlanEngine.adaptTopicList(
            base = emptyList(),
            previous = prev,
            readTopicPaths = emptySet(),
            completedSyllabusPaths = emptySet(),
            todayCompletedKeys = emptySet(),
            today = today
        )
        assertTrue(
            "without a plan, previously shown unfinished topics still carry over",
            adapted.any {
                it.topicPath == listOf("S", "Old") &&
                    it.adaptState == isr.offlineproject.bcsguru.model.TopicAdaptState.CARRYOVER
            }
        )
    }

    @Test
    fun analyzeUnread_countsBacklog_andBuildsProcess() {
        val today = "2026-08-06"
        val tree = listOf(
            SyllabusNode(
                "S1",
                children = listOf(
                    SyllabusNode("T1", isTopic = true),
                    SyllabusNode("T2", isTopic = true),
                    SyllabusNode("T3", isTopic = true)
                )
            ),
            SyllabusNode("S2", children = listOf(SyllabusNode("T4", isTopic = true)))
        )
        val plan = isr.offlineproject.bcsguru.model.StudyPlan(
            planDays = 30,
            startDate = "2026-08-01",
            days = listOf(
                planDay(1).copy(date = "2026-08-04", topicPaths = listOf(listOf("S1", "T1"))),
                planDay(2).copy(date = "2026-08-05", topicPaths = listOf(listOf("S1", "T2"))),
                planDay(3).copy(date = today, topicPaths = listOf(listOf("S1", "T3")))
            )
        )

        val analysis = StudyPlanEngine.analyzeUnread(
            syllabusTree = tree,
            plan = plan,
            today = today,
            readTopicPaths = setOf("S1 > T2"),
            completedSyllabusPaths = emptySet(),
            accuracyBySubject = mapOf("S1" to 35),
            questionsByPath = { it.last().length }
        )

        assertEquals(3, analysis.totalUnreadTopics)   // T1, T3, T4
        assertEquals(1, analysis.todayUnreadTopics)   // T3
        assertEquals(1, analysis.carryoverTopics)     // T1 (T2 already read)
        assertEquals(1, analysis.carryoverDaysBehind) // only Aug 4 is behind
        assertTrue("S1 is weak and still has unread topics", analysis.weakUnreadSubjects.contains("S1"))
        assertTrue("tips must be suggested", analysis.completionTips.isNotEmpty())
        assertTrue("a process must be suggested", analysis.processSteps.isNotEmpty())
        assertTrue("backlog fits today's capacity", analysis.canCompleteToday)
    }

    @Test
    fun analyzeUnread_allRead_isCelebratory() {
        val today = "2026-08-06"
        val tree = listOf(
            SyllabusNode("S1", children = listOf(SyllabusNode("T1", isTopic = true)))
        )
        val analysis = StudyPlanEngine.analyzeUnread(
            syllabusTree = tree,
            plan = null,
            today = today,
            readTopicPaths = setOf("S1 > T1"),
            completedSyllabusPaths = emptySet(),
            accuracyBySubject = emptyMap(),
            questionsByPath = { 10 }
        )
        assertEquals(0, analysis.totalUnreadTopics)
        assertEquals(0, analysis.carryoverTopics)
        assertTrue(analysis.canCompleteToday)
        assertTrue(analysis.completionTips.any { it.contains("সব টপিক পড়া শেষ") })
        assertTrue(analysis.processSteps.isEmpty())
    }

    // ── HYBRID plan: syllabus topics + question-bank exam sets ──

    private fun bankSets(count: Int): List<List<String>> =
        (1..count).map { listOf("বিসিএস প্রিলিমিনারি", "Set $it") }

    @Test
    fun hybridPlan_schedulesAllTopicsAndAllBankSets() {
        val tree = syllabus(90)
        val sets = bankSets(15)
        val plan = StudyPlanEngine.buildPlan(
            syllabusTree = tree,
            completedPaths = emptySet(),
            readPaths = emptySet(),
            accuracyBySubject = emptyMap(),
            planDays = 30,
            startDate = today,
            bankSets = sets,
            bankRoots = listOf("বিসিএস প্রিলিমিনারি")
        )
        // Every syllabus topic lands somewhere in the reading stream.
        val scheduledTopics = plan.days.flatMap { it.topicPaths.map { p -> p.joinToString(" > ") } }.toSet()
        assertEquals("all 90 topics must be scheduled", 90, scheduledTopics.size)
        // Every bank set lands somewhere — only in the exam-set stream.
        val scheduledSets = plan.days.flatMap { it.examSetPaths.map { p -> p.joinToString(" > ") } }.toSet()
        assertEquals("all 15 sets must be scheduled", 15, scheduledSets.size)
        assertTrue(
            "bank sets must never leak into the topic stream",
            plan.days.all { d -> d.topicPaths.none { it.size == 2 && it[0] == "বিসিএস প্রিলিমিনারি" } }
        )
        // Revision days stay pure review — no new topics, no new sets.
        plan.days.filter { it.isRevisionDay }.forEach { d ->
            assertTrue("revision days carry no exam sets", d.examSetPaths.isEmpty())
        }
        // Sets are SPREAD over the window (one every ~2 days), not burned early.
        val setDays = plan.days.filter { it.examSetPaths.isNotEmpty() }.map { it.dayNumber }
        assertTrue("sets must spread across the plan", setDays.last() - setDays.first() >= 20)
        // A study day mixes both streams: topics present, and a set roughly
        // every other day.
        val daysWithBoth = plan.days.count { it.topicPaths.isNotEmpty() && it.examSetPaths.isNotEmpty() }
        assertTrue("several days should mix topics + a set", daysWithBoth >= 10)
    }

    @Test
    fun hybridPlan_anchoredDay_neverRefillsTopicsOrSets() {
        val tree = syllabus(90)
        val sets = bankSets(15)
        val first = StudyPlanEngine.buildPlan(
            syllabusTree = tree,
            completedPaths = emptySet(),
            readPaths = emptySet(),
            accuracyBySubject = emptyMap(),
            planDays = 30,
            startDate = today,
            bankSets = sets,
            bankRoots = listOf("বিসিএস প্রিলিমিনারি")
        )
        assertTrue("day 1 should carry topics", first.days[0].topicPaths.isNotEmpty())
        assertTrue("day 1 should carry a set", first.days[0].examSetPaths.isNotEmpty())
        val doneKeys = (first.days[0].topicPaths + first.days[0].examSetPaths)
            .map { it.joinToString(" > ") }.toSet()

        val rebuilt = StudyPlanEngine.buildPlan(
            syllabusTree = tree,
            completedPaths = emptySet(),
            readPaths = doneKeys,
            accuracyBySubject = emptyMap(),
            planDays = 30,
            startDate = today,
            previousPlan = first,
            bankSets = sets,
            bankRoots = listOf("বিসিএস প্রিলিমিনারি")
        )
        assertTrue("completed day must not refill topics", rebuilt.days[0].topicPaths.isEmpty())
        assertTrue("completed day must not refill sets", rebuilt.days[0].examSetPaths.isEmpty())
        assertTrue("future days keep scheduling topics", rebuilt.days[1].topicPaths.isNotEmpty())
        assertTrue("future days keep scheduling sets", rebuilt.days[1].examSetPaths.isNotEmpty())
    }

    @Test
    fun hybridPlan_legacyBankOnlyPlan_anchorsSetsIntoExamStream() {
        // A plan built before the hybrid change stored its exam sets in
        // topicPaths (no examSetPaths). Rebuilding must route those anchored
        // sets into the exam stream — not duplicate them into the topics.
        val tree = syllabus(90)
        val sets = bankSets(15)
        val legacyDay0 = isr.offlineproject.bcsguru.model.StudyPlanDay(
            dayNumber = 1,
            date = today,
            phase = isr.offlineproject.bcsguru.model.StudyPhase.FOUNDATION,
            topicPaths = listOf(listOf("বিসিএস প্রিলিমিনারি", "Set 1")),
            examSetPaths = emptyList()
        )
        val legacyPlan = isr.offlineproject.bcsguru.model.StudyPlan(
            planDays = 30, startDate = today, days = listOf(legacyDay0)
        )
        val rebuilt = StudyPlanEngine.buildPlan(
            syllabusTree = tree,
            completedPaths = emptySet(),
            readPaths = emptySet(),
            accuracyBySubject = emptyMap(),
            planDays = 30,
            startDate = today,
            previousPlan = legacyPlan,
            bankSets = sets,
            bankRoots = listOf("বিসিএস প্রিলিমিনারি")
        )
        assertEquals(
            "legacy set must stay put in the exam stream",
            listOf(listOf("বিসিএস প্রিলিমিনারি", "Set 1")),
            rebuilt.days[0].examSetPaths
        )
        assertTrue(
            "legacy set must not leak into the topic stream",
            rebuilt.days[0].topicPaths.none { it.joinToString(">") == "বিসিএস প্রিলিমিনারি>Set 1" }
        )
    }

    @Test
    fun hybridPlan_allBanks_multiRootSetsAllLandInExamStream() {
        // A "সব" (all banks) plan: exam sets under EVERY bank root subject are
        // scheduled into the exam stream, never the topic stream, and legacy
        // anchored sets under any root route to the exam stream too.
        val tree = syllabus(90)
        val sets = listOf(
            listOf("বিসিএস প্রিলিমিনারি", "10th-BCS"),
            listOf("প্রাইমারি", "প্রাইমারি 2018"),
            listOf("এনটিআরসিএ", "NTRCA-2023")
        )
        val roots = listOf("বিসিএস প্রিলিমিনারি", "প্রাইমারি", "এনটিআরসিএ")
        val plan = StudyPlanEngine.buildPlan(
            syllabusTree = tree,
            completedPaths = emptySet(),
            readPaths = emptySet(),
            accuracyBySubject = emptyMap(),
            planDays = 30,
            startDate = today,
            bankSets = sets,
            bankRoots = roots
        )
        // Every bank set — under every root — lands in the exam stream.
        val scheduledSets = plan.days.flatMap { it.examSetPaths }.map { it.joinToString(">") }.toSet()
        assertEquals("all banks' sets must be scheduled", 3, scheduledSets.size)
        assertTrue(
            "no bank set may leak into the topic stream",
            plan.days.all { d -> d.topicPaths.none { p -> p.size == 2 && p[0] in roots } }
        )

        // Legacy anchored set under a NON-first root routes to the exam stream.
        val legacyDay0 = isr.offlineproject.bcsguru.model.StudyPlanDay(
            dayNumber = 1,
            date = today,
            phase = isr.offlineproject.bcsguru.model.StudyPhase.FOUNDATION,
            topicPaths = listOf(listOf("প্রাইমারি", "প্রাইমারি 2018")),
            examSetPaths = emptyList()
        )
        val legacyPlan = isr.offlineproject.bcsguru.model.StudyPlan(
            planDays = 30, startDate = today, days = listOf(legacyDay0)
        )
        val rebuilt = StudyPlanEngine.buildPlan(
            syllabusTree = tree,
            completedPaths = emptySet(),
            readPaths = emptySet(),
            accuracyBySubject = emptyMap(),
            planDays = 30,
            startDate = today,
            previousPlan = legacyPlan,
            bankSets = sets,
            bankRoots = roots
        )
        assertEquals(
            "legacy set under any bank root must anchor into the exam stream",
            listOf(listOf("প্রাইমারি", "প্রাইমারি 2018")),
            rebuilt.days[0].examSetPaths
        )
        assertTrue(
            "legacy set must not leak into the topic stream",
            rebuilt.days[0].topicPaths.none { it.joinToString(">") == "প্রাইমারি>প্রাইমারি 2018" }
        )
    }

    // ── Question-weighted topic allocation ──

    @Test
    fun questionWeightedPlan_heavyChaptersGetTheirOwnDays() {
        // 10 heavy chapters (100q each) + 100 light topics (1q each) over 30
        // days. Budget ≈ (1000 + 100) / 26 ≈ 43, so each heavy chapter fills
        // its own day while ~43 light topics pack into a single day.
        val tree = listOf(
            SyllabusNode("Heavy", children = (1..10).map { SyllabusNode("H$it", isTopic = true) }),
            SyllabusNode("Light", children = (1..100).map { SyllabusNode("L$it", isTopic = true) })
        )
        val qByPath: (List<String>) -> Int = { path ->
            if (path.firstOrNull() == "Heavy") 100 else 1
        }
        val plan = StudyPlanEngine.buildPlan(
            syllabusTree = tree,
            completedPaths = emptySet(),
            readPaths = emptySet(),
            accuracyBySubject = emptyMap(),
            planDays = 30,
            startDate = today,
            questionsByPath = qByPath
        )
        // Every topic still lands somewhere — the plan stays COMPLETE.
        val scheduled = plan.days.flatMap { it.topicPaths }.map { it.joinToString(">") }.toSet()
        assertEquals("all 110 topics must be scheduled", 110, scheduled.size)
        // No single day crams more than one heavy chapter.
        val maxHeavyPerDay = plan.days.maxOf { d ->
            d.topicPaths.count { it.firstOrNull() == "Heavy" }
        }
        assertTrue("heavy chapters must get their own days", maxHeavyPerDay <= 1)
        // The DISTINGUISHING assertion: light 1q topics pack densely (~43/day
        // at budget 43) — the old count-based scheduler capped every day at 5
        // topics, so this fails under count capacity and passes only with the
        // question-weighted budget.
        assertTrue(
            "light topics must pack densely under the question budget",
            plan.days.maxOf { it.topicPaths.size } >= 20
        )
        // Question load per study day stays bounded — not clumped.
        val loads = plan.days
            .filter { !it.isRevisionDay && it.topicPaths.isNotEmpty() }
            .map { d -> d.topicPaths.sumOf { qByPath(it) } }
        assertTrue("daily question load must stay bounded", loads.max() - loads.min() <= 120)
    }

    @Test
    fun questionWeightedPlan_evenDailyLoad_neverClumps() {
        // 90 topics × 10q over 30 days → budget ≈ 35 → ~3-4 topics/day, and
        // the daily question load never exceeds budget + one topic.
        val plan = StudyPlanEngine.buildPlan(
            syllabusTree = syllabus(90),
            completedPaths = emptySet(),
            readPaths = emptySet(),
            accuracyBySubject = emptyMap(),
            planDays = 30,
            startDate = today,
            questionsByPath = { 10 }
        )
        assertEquals("all 90 topics must be scheduled", 90,
            plan.days.flatMap { it.topicPaths }.size)
        val budget = (90 * 10 + 26 - 1) / 26   // ≈ 35
        val maxLoad = plan.days
            .filter { !it.isRevisionDay }
            .maxOf { it.topicPaths.size * 10 }
        assertTrue("daily load must track the question budget", maxLoad <= budget + 10)
    }
}
