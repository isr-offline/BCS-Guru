package isr.offlineproject.bcsguru.service

import isr.offlineproject.bcsguru.model.PreparationAnalysis
import isr.offlineproject.bcsguru.model.StudyPhase
import isr.offlineproject.bcsguru.model.StudyPlan
import isr.offlineproject.bcsguru.model.StudyPlanDay
import isr.offlineproject.bcsguru.model.SyllabusNode
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * StudyPlanEngine — pure, offline planner that turns the real syllabus tree and
 * the user's actual progress into a concrete day-by-day study plan.
 *
 * Everything is recomputed from current state every time, so the plan is
 * ALWAYS in sync with reality (completed topics vanish from future days, weak
 * subjects get heavier weight, daily targets re-derive from what's left).
 *
 * Design:
 *  - Collects every leaf topic in the syllabus (subject → … → leaf).
 *  - A topic counts as done if its path (joined " > ") is in the completed or
 *    read path sets — same convention as the syllabus screen.
 *  - Days are split into phases (foundation → core → revision → mocks) with
 *    phase-appropriate subject weights.
 *  - Weak/untouched subjects (low exam accuracy) get boosted weight so the
 *    plan actively steers the user toward what needs work.
 *  - Daily question target = remaining questions / remaining days (same
 *    formula as refreshSyllabusProgress), so it tightens as the deadline nears.
 *
 * Pure functions only — no Android imports, trivially unit-testable.
 */
object StudyPlanEngine {

    private val SUPPORTED_PLAN_DAYS = listOf(30, 60, 90, 120, 180, 240, 365)

    /**
     * Upper bound for a single topic's question weight in the plan allocation.
     * Keeps a giant generic topic (e.g. NTRCA "সাধারণ জ্ঞান" with hundreds of
     * rows) from eating an entire plan, while still letting a 100-question
     * chapter weigh ~10x a 10-question one.
     */
    private const val MAX_TOPIC_QUESTIONS = 100

    private val BN_DIGITS = mapOf('0' to '০', '1' to '১', '2' to '২', '3' to '৩', '4' to '৪',
        '5' to '৫', '6' to '৬', '7' to '৭', '8' to '৮', '9' to '৯')

    /** Bengali-digit string for a number (used for day labels). */
    fun bn(number: Int): String = number.toString().map { BN_DIGITS[it] ?: it }.joinToString("")

    fun supportedPlanDays(): List<Int> = SUPPORTED_PLAN_DAYS

    private fun stripPrefix(title: String): String = title.replace(Regex("^[০-৯0-9]+\\.\\s*"), "")

    /**
     * True when [path] is a question-bank exam-set path ([bankRootSubject,
     * examSetName]) under one of [bankRoots] — used to route anchored paths
     * into the right stream when a previous plan (e.g. an old bank-only one)
     * stored them in topicPaths. A multi-root list covers "সব" (all banks).
     */
    private fun isBankPath(path: List<String>, bankRoots: List<String>): Boolean =
        path.size == 2 && bankRoots.any { stripPrefix(path[0]) == stripPrefix(it) }

    /**
     * Normalize a subject title so lookups survive spelling variants:
     * strip the leading number prefix ("১. ") and fold য+নুক্তা (য়) into য়.
     */
    private fun normalizeKey(title: String): String {
        return stripPrefix(title)
            .replace("\u09af\u09bc", "\u09df") // য + dot -> য়
            .replace("ী", "ি")
            .replace("ূ", "ু")
            .trim()
    }

    private fun distributionFor(subject: String, distribution: Map<String, Int>): Int {
        val direct = distribution[subject]
        if (direct != null) return direct
        val key = normalizeKey(subject)
        return distribution.entries.firstOrNull { normalizeKey(it.key) == key }?.value ?: 20
    }

    private fun accuracyFor(subject: String, accuracyBySubject: Map<String, Int>): Int? {
        val direct = accuracyBySubject[subject]
        if (direct != null) return direct
        val key = normalizeKey(subject)
        return accuracyBySubject.entries.firstOrNull { normalizeKey(it.key) == key }?.value
    }

    /** Walk the tree and collect every leaf topic with its full path. */
    fun collectLeafTopics(nodes: List<SyllabusNode>, prefix: List<String> = emptyList()): List<List<String>> {
        val out = mutableListOf<List<String>>()
        for (node in nodes) {
            val path = prefix + node.title
            if (node.isTopic || node.children.isNullOrEmpty()) {
                out.add(path)
            } else {
                out.addAll(collectLeafTopics(node.children ?: emptyList(), path))
            }
        }
        return out
    }

    /**
     * Count done topics. A topic counts as done when its joined path is in
     * completedPaths or readPaths.
     */
    fun completedCount(allTopics: List<List<String>>, completedPaths: Set<String>, readPaths: Set<String>): Int {
        return allTopics.count { t ->
            val key = t.joinToString(" > ")
            completedPaths.contains(key) || readPaths.contains(key)
        }
    }

    /**
     * Build a plan.
     *
     * The plan is HYBRID: the real syllabus topics (reading stream) and the
     * selected question bank's exam sets (practice stream) are both scheduled
     * day-by-day. The split is derived from the remaining pools vs the study
     * days: e.g. a 120-day BCS plan with ~875 topics + 41 exam sets lands ~8-9
     * topics per study day and one exam set every ~3 days, so the whole bank is
     * spread across the whole window instead of being burned early.
     *
     * @param syllabusTree the syllabus tree (subject → … → leaf topics)
     * @param completedPaths syllabus paths the user marked completed
     * @param readPaths topic paths the user marked read
     * @param accuracyBySubject subject display name -> exam accuracy % (empty map if no history)
     * @param planDays desired plan length (30/60/90/120/180/240/365)
     * @param startDate plan start yyyy-MM-dd
     * @param totalQuestions total questions in DB for the question pool
     * @param practicedCount questions already practiced (from exam history ids)
     * @param questionsByPath path -> question count (for per-day question targets)
     * @param distribution subject -> marks weight (defaultQuestionDistribution)
     * @param previousPlan the plan from the previous build — days up to and
     *        including today keep their topic assignment so completing a day can
     *        never refill it with fresh topics on rebuild
     * @param bankSets the question bank's exam-set paths ([bankRootSubject,
     *        examSetName]) scheduled as the practice stream; empty for a pure
     *        syllabus plan
     * @param bankRoots the bank root subject titles (e.g. "বিসিএস প্রিলিমিনারি";
     *        all of them for an all-banks "সব" plan) used to classify anchored
     *        paths into the exam-set stream
     */
    fun buildPlan(
        syllabusTree: List<SyllabusNode>,
        completedPaths: Set<String>,
        readPaths: Set<String>,
        accuracyBySubject: Map<String, Int>,
        planDays: Int,
        startDate: String,
        totalQuestions: Int = 0,
        practicedCount: Int = 0,
        questionsByPath: (List<String>) -> Int = { 0 },
        distribution: Map<String, Int> = emptyMap(),
        previousPlan: StudyPlan? = null,
        bankSets: List<List<String>> = emptyList(),
        bankRoots: List<String> = emptyList()
    ): StudyPlan {
        val days = planDays.coerceIn(1, 365)
        val allTopics = collectLeafTopics(syllabusTree)
        val doneKeys = completedPaths + readPaths
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val todayIndex = daysFromStart(startDate, todayStr, days)

        // ── Stability anchor ──
        // Days up to and including today keep the topic list they had in the
        // previous plan: unfinished topics stay put, completed ones drop out.
        // Without this, every rebuild re-assigns the FIRST batch of remaining
        // topics to today, so after "mark day complete" the day instantly refills
        // with fresh topics and the button never goes away (progress keeps
        // jumping 9→18→27… on every tap).
        val dayTopics = Array(days) { mutableListOf<List<String>>() }
        val dayBankSets = Array(days) { mutableListOf<List<String>>() }
        val anchoredKeys = mutableSetOf<String>()
        if (previousPlan != null) {
            val anchorSdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val anchorCal = Calendar.getInstance().apply {
                time = anchorSdf.parse(startDate) ?: Date()
            }
            for (i in 0..todayIndex.coerceAtMost(days - 1)) {
                val date = anchorSdf.format(anchorCal.time)
                previousPlan.days.firstOrNull { it.date == date }?.let { pd ->
                    // allPaths is null-safe (Gson-deserialized old plans can
                    // carry null list fields).
                    pd.allPaths.forEach { path ->
                        val key = path.joinToString(" > ")
                        if (key !in doneKeys) {
                            // Old bank-only plans stored exam sets inside
                            // topicPaths — route every anchored path to the
                            // stream it belongs to so nothing doubles up.
                            if (isBankPath(path, bankRoots)) dayBankSets[i].add(path)
                            else dayTopics[i].add(path)
                            anchoredKeys.add(key)
                        }
                    }
                }
                anchorCal.add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        val remaining = allTopics.filter {
            val key = it.joinToString(" > ")
            key !in doneKeys && key !in anchoredKeys
        }

        // Bank exam sets still left to practice (not read/completed, not pinned
        // into a past/today day by the anchor).
        val remainingSets = bankSets.filter {
            val key = it.joinToString(" > ")
            key !in doneKeys && key !in anchoredKeys
        }

        // Group remaining topics by subject (top-level node)
        val bySubject = linkedMapOf<String, MutableList<List<String>>>()
        for (topic in remaining) {
            val subject = topic.firstOrNull() ?: continue
            bySubject.getOrPut(subject) { mutableListOf() }.add(topic)
        }

        // Subject weights: distribution marks (normalized) boosted by weakness.
        // distribution keys are like "১. বাংলা ভাষা ও সাহিত্য"; subject titles may
        // differ only in য/য় spelling, so lookups are normalization-aware.
        val totalWeight = distribution.values.sum().coerceAtLeast(1)
        val subjectWeight = bySubject.keys.associateWith { subject ->
            val dist = distributionFor(subject, distribution)
            val norm = dist.toFloat() / totalWeight
            val acc = accuracyFor(subject, accuracyBySubject)
            val boost = when {
                acc == null -> 1.3f                       // never practiced -> learn it
                acc < 40 -> 1.6f                          // very weak
                acc < 60 -> 1.35f                         // weak
                acc < 75 -> 1.1f                          // average
                else -> 0.8f                              // strong -> less time
            }
            norm * boost
        }.toList().sortedByDescending { it.second }        // highest weight first

        // Day scheduling: distribute the remaining topics over the study days.
        // Revision days (every 7th) carry no new topics — pure review.
        //
        // QUESTION-WEIGHTED: each study day gets a question budget =
        // (remaining topic questions / study days). A day keeps receiving topics
        // (one per subject in weight order, so days stay subject-mixed) until
        // its budget is reached, so HEAVY chapters occupy more days — a
        // 100-question chapter fills its own day while ten 10-question topics
        // pack into one — and the per-day question load stays even. When the
        // question pool is unknown (all counts zero) it falls back to count
        // capacity (remaining topics / study days), keeping the plan COMPLETE —
        // every remaining topic lands somewhere in the window.
        //
        // When a previous plan exists (anchoring active), ONLY future days may
        // receive new topics — days up to and including today keep exactly what
        // the anchor gave them, so a completed day can never be refilled and the
        // "mark day complete" button disappears for good after the first tap.
        fun isRevisionDay(i: Int) = (i + 1) % 7 == 0 && i > 0
        val studyDays = (0 until days).count { !isRevisionDay(it) }
        fun topicQ(path: List<String>): Int = questionsByPath(path).coerceAtMost(MAX_TOPIC_QUESTIONS)
        val remainingTopicQuestions = remaining.sumOf { topicQ(it) }
        val questionBudget = if (studyDays > 0 && remainingTopicQuestions > 0)
            (remainingTopicQuestions + studyDays - 1) / studyDays
        else 0
        val countCapacity = if (studyDays > 0 && questionBudget == 0)
            (remaining.size + studyDays - 1) / studyDays
        else Int.MAX_VALUE
        val dayQuestions = IntArray(days)
        // A day is "full" when it holds at least one topic AND has reached its
        // question quota (or its count capacity when the pool is unknown).
        fun isDayFull(i: Int): Boolean {
            if (dayTopics[i].isEmpty()) return false
            return if (questionBudget > 0) dayQuestions[i] >= questionBudget
                   else dayTopics[i].size >= countCapacity
        }
        val subjectQueues = bySubject.mapValues { (_, v) -> v.toMutableList() }
        val scheduleFrom = if (previousPlan != null) todayIndex + 1 else 0
        var dayIdx = scheduleFrom
        var guard = 0
        while (subjectQueues.values.any { it.isNotEmpty() } &&
            guard < remaining.size * 3 + days && scheduleFrom < days
        ) {
            guard++
            if (isDayFull(dayIdx)) {
                // Advance to the next study day with budget left (skip anchored
                // past/today days and revision days).
                var k = 0
                do {
                    dayIdx = (dayIdx + 1) % days
                    k++
                } while (k <= days && (dayIdx < scheduleFrom || isRevisionDay(dayIdx) || isDayFull(dayIdx)))
                if (k > days) break   // every study day is full — placement done
                continue
            }
            var added = false
            for ((subject, _) in subjectWeight) {
                val queue = subjectQueues[subject] ?: continue
                if (queue.isEmpty()) continue
                if (isDayFull(dayIdx)) break
                val topic = queue.removeAt(0)
                dayTopics[dayIdx].add(topic)
                dayQuestions[dayIdx] += topicQ(topic)
                added = true
                if (queue.isEmpty() && subjectQueues.values.all { it.isEmpty() }) break
            }
            if (!added) break
        }
        // NOTE: on an anchored plan where the user is severely behind (every
        // future study day already at its budget with topics left over) the
        // "k > days" break above drops the impossible tail — same outcome as
        // the old count scheduler, since budget and countCapacity carry the
        // same aggregate question throughput; the plan physically can't fit.

        // ── Bank stream ──
        // The question bank's exam sets are SPREAD evenly over the future study
        // days instead of being packed one-per-day: a 120-day BCS plan gets one
        // set roughly every 3 days across the whole window (41 sets ≈ 0.4/day)
        // rather than burning the bank in the first month. When more sets remain
        // than future study days, some days carry 2 — the "1-2 question-bank
        // sets per day" shape. Revision days stay pure review (no new sets).
        if (remainingSets.isNotEmpty()) {
            val futureStudyDays = (0 until days).filter { i ->
                !isRevisionDay(i) && i >= scheduleFrom
            }
            if (futureStudyDays.isNotEmpty()) {
                val slots = futureStudyDays.size
                remainingSets.forEachIndexed { j, set ->
                    val pos = (j.toLong() * slots / remainingSets.size).toInt().coerceAtMost(slots - 1)
                    dayBankSets[futureStudyDays[pos]].add(set)
                }
            }
        }

        // Per-day question target: remaining questions / REMAINING days (adaptive
        // — the denominator shrinks as the deadline approaches, so the target
        // rises automatically when the user falls behind).
        val remainingQuestions = (totalQuestions - practicedCount).coerceAtLeast(0)
        val remainingDays = (days - todayIndex).coerceAtLeast(1)
        val avgPerDay = if (remainingDays > 0) remainingQuestions / remainingDays else 0

        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val cal = Calendar.getInstance().apply {
            time = sdf.parse(startDate) ?: Date()
        }

        val planDaysList = (0 until days).map { i ->
            val date = sdf.format(cal.time)
            val phase = phaseFor(i, days)
            val isRevision = isRevisionDay(i)
            val topics = if (isRevision) emptyList() else dayTopics[i]
            val subjects = topics.mapNotNull { it.firstOrNull() }.distinct()
            val qTarget = if (isRevision) {
                (avgPerDay * 0.7).toInt().coerceAtLeast(5)
            } else if (i >= days * 0.8) {
                (avgPerDay * 1.4).toInt().coerceAtLeast(5)
            } else {
                avgPerDay.coerceAtLeast(5)
            }
            val topicQuestions = topics.sumOf { questionsByPath(it) }
            val questionTarget = if (!isRevision && topicQuestions > 0) topicQuestions else qTarget

            StudyPlanDay(
                dayNumber = i + 1,
                date = date,
                phase = phase,
                isRevisionDay = isRevision,
                subjects = subjects,
                topicPaths = topics,
                examSetPaths = if (isRevision) emptyList() else dayBankSets[i],
                questionTarget = questionTarget,
                readingMinutesTarget = topics.size * 20, // ~20 min per topic
                isToday = date == todayStr
            ).also { cal.add(Calendar.DAY_OF_YEAR, 1) }
        }

        return StudyPlan(
            planDays = days,
            startDate = startDate,
            totalTopics = allTopics.size,
            completedTopics = completedCount(allTopics, completedPaths, readPaths),
            totalQuestions = totalQuestions,
            perDayQuestionTarget = avgPerDay.coerceAtLeast(5),
            days = planDaysList
        )
    }

    /** Index of [today] within a plan starting at [startDate]; 0 when outside the window. */
    private fun daysFromStart(startDate: String, today: String, planDays: Int): Int {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val cal = Calendar.getInstance().apply { time = sdf.parse(startDate) ?: Date() }
        repeat(planDays) { i ->
            if (sdf.format(cal.time) == today) return i
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return 0
    }

    /**
     * Plan-day streak from completed dates: consecutive days ending today
     * (or yesterday when today isn't done yet), plus the longest ever run.
     */
    fun planDayStreak(completedDates: Set<String>): Pair<Int, Int> {
        if (completedDates.isEmpty()) return 0 to 0
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val cal = Calendar.getInstance()
        var streak = 0
        var probe = (cal.clone() as Calendar)
        if (sdf.format(probe.time) !in completedDates) {
            probe.add(Calendar.DAY_OF_YEAR, -1)
        }
        while (sdf.format(probe.time) in completedDates) {
            streak++
            probe.add(Calendar.DAY_OF_YEAR, -1)
        }
        var best = 0
        var run = 0
        var prev: Calendar? = null
        completedDates.sorted().forEach { d ->
            val date = sdf.parse(d) ?: return@forEach
            val c = Calendar.getInstance().apply { time = date }
            val isNext = prev != null &&
                ((c.timeInMillis - prev!!.timeInMillis) == 86400000L)
            run = if (isNext) run + 1 else 1
            best = maxOf(best, run)
            prev = c
        }
        return streak to best
    }

    private fun phaseFor(dayIndex: Int, totalDays: Int): StudyPhase {
        val f = dayIndex.toFloat() / totalDays
        return when {
            f < 0.3f -> StudyPhase.FOUNDATION
            f < 0.7f -> StudyPhase.CORE
            f < 0.9f -> StudyPhase.REVISION
            else -> StudyPhase.MOCK
        }
    }

    /**
     * Analyze preparation vs the plan and produce advice.
     */
    fun analyze(
        plan: StudyPlan,
        today: String,
        completedPaths: Set<String>,
        readPaths: Set<String>,
        accuracyBySubject: Map<String, Int>,
        allSubjects: List<String> = emptyList(),
        planDayStreak: Int = 0,
        bestPlanDayStreak: Int = 0
    ): PreparationAnalysis {
        val dayNumber = plan.currentDayNumber(today)
        val readiness = if (plan.totalTopics > 0)
            (plan.completedTopics * 100 / plan.totalTopics) else 0
        val planProgress = if (plan.planDays > 0) (dayNumber * 100 / plan.planDays).coerceAtMost(100) else 0
        val onTrack = plan.isOnTrack(today)

        // ── Adaptive pacing: current vs required rate ──
        val daysElapsed = dayNumber.coerceAtLeast(1)
        val daysLeft = (plan.planDays - dayNumber + 1).coerceAtLeast(1)
        val topicsLeft = plan.topicsLeft()
        val currentRate = if (daysElapsed > 0) plan.completedTopics.toFloat() / daysElapsed else 0f
        val requiredRate = if (daysLeft > 0) topicsLeft.toFloat() / daysLeft else 0f
        // Past non-revision days with topics that were never touched = missed.
        val missedDays = plan.days.count { d ->
            d.date < today && !d.isRevisionDay && d.topicCount > 0 &&
                d.completedTopicCount(completedPaths, readPaths) == 0
        }
        val isIrregular = missedDays > 0 ||
            (daysElapsed >= 3 && currentRate < requiredRate * 0.8f)
        val catchUp = if (daysLeft > 0) {
            val base = (topicsLeft + daysLeft - 1) / daysLeft
            if (isIrregular) (base * 1.25f).toInt().coerceAtLeast(base + 1) else base
        } else 0

        // Weak / strong / untouched subjects
        val weak = accuracyBySubject.filter { it.value < 60 }
            .map { it.key to it.value }
            .sortedBy { it.second }
        val strong = accuracyBySubject.filter { it.value >= 75 }
            .map { it.key to it.value }
            .sortedByDescending { it.second }
        val practiced = accuracyBySubject.keys.map { normalizeKey(it) }.toSet()
        val untouched = allSubjects.filter { normalizeKey(it) !in practiced }

        // Next focus topics: today's unfinished + the next few upcoming days
        val nextFocus = mutableListOf<List<String>>()
        val todayDay = plan.days.firstOrNull { it.date == today }
        todayDay?.topicPaths?.forEach { if (it.joinToString(" > ") !in completedPaths && it.joinToString(" > ") !in readPaths) nextFocus.add(it) }
        for (d in plan.days) {
            if (nextFocus.size >= 5) break
            if (d.date <= today) continue
            for (t in d.topicPaths) {
                if (nextFocus.size >= 5) break
                nextFocus.add(t)
            }
        }

        val advice = mutableListOf<String>()
        val topicsPerDay = requiredRate.let { if (it > 0) (it + 0.999f).toInt() else 0 }
        if (topicsPerDay > 8) {
            advice.add("প্ল্যানটি বেশ ঘন (প্রতিদিন ~${bn(topicsPerDay)} টপিক) — দীর্ঘতর প্ল্যান (৬০/৯০ দিন) বেছে নিলে দৈনিক চাপ কমবে।")
        }
        if (missedDays > 0) {
            advice.add("${bn(missedDays)} দিন মিস করেছেন — প্ল্যান অ্যাডাপ্টিভ হয়েছে। আজ ${bn(catchUp)} টপিক লক্ষ্য রাখুন (দরকার ~${bn(topicsPerDay)}/দিন)।")
        } else if (isIrregular) {
            advice.add("গতি কমে গেছে — সময়মতো শেষ করতে আজ ${bn(catchUp)} টপিক দরকার (আগের ${bn(topicsPerDay)}/দিন)।")
        }
        if (dayNumber <= 1) {
            advice.add("আজই শুরু করুন — প্রথম ধাপে ভিত্তি তৈরি করুন, বেশি চাপ নেবেন না।")
        }
        if (!onTrack && dayNumber > 3 && missedDays == 0) {
            advice.add("পরিকল্পনার চেয়ে পিছিয়ে আছেন — আজকের টার্গেট একটু বাড়িয়ে দিন।")
        }
        if (onTrack) {
            advice.add("চমৎকার! আপনি সময়মতো এগোচ্ছেন — এভাবে চালিয়ে যান।")
        }
        if (planDayStreak >= 3) {
            advice.add("টানা ${bn(planDayStreak)} দিন প্ল্যান সম্পন্ন করেছেন — দুর্দান্ত ধারাবাহিকতা! 🎉")
        }
        weak.take(1).forEach { (s, acc) ->
            advice.add("$s বিভাগে মনোযোগ দিন (বর্তমান সঠিকতা $acc%) — আগামী দিনগুলোতে বেশি ওজন দেওয়া হয়েছে।")
        }
        if (untouched.isNotEmpty()) {
            advice.add("${untouched.first()} বিভাগে এখনো অনুশীলন শুরু হয়নি — শুরু করুন।")
        }
        if (plan.topicsLeft() == 0) {
            advice.add("সিলেবাস সম্পন্ন! এখন শুধু মডেল টেস্ট আর রিভিশন।")
        }

        return PreparationAnalysis(
            readinessPercent = readiness,
            planProgressPercent = planProgress,
            onTrack = onTrack,
            dayNumber = dayNumber,
            topicsLeft = topicsLeft,
            weakSubjects = weak,
            strongSubjects = strong,
            untouchedSubjects = untouched,
            advice = advice,
            nextFocusTopics = nextFocus,
            currentProgressRate = currentRate,
            requiredProgressRate = requiredRate,
            missedDays = missedDays,
            isIrregular = isIrregular,
            catchUpDailyTopics = catchUp,
            planDayStreak = planDayStreak,
            bestPlanDayStreak = bestPlanDayStreak
        )
    }

    /**
     * XP for completing a plan day: base per day + streak-milestone bonus.
     * Tiers are checked largest-first so 60 lands on its own bonus (300) instead
     * of the 30-day one (60 % 30 == 0). Milestones recur every N days — the
     * returned [isr.offlineproject.bcsguru.model.PlanDayReward.milestoneDay] is
     * the tier itself (7/30/60/100), so the celebration headline always matches
     * the label. A non-positive streak can never trigger a milestone.
     */
    fun planDayMilestone(streak: Int): isr.offlineproject.bcsguru.model.PlanDayReward {
        if (streak <= 0) return isr.offlineproject.bcsguru.model.PlanDayReward(20, 0, null, 0)
        return when {
            streak % 100 == 0 -> isr.offlineproject.bcsguru.model.PlanDayReward(20, 500, "১০০ দিনের স্ট্রিক!", 100)
            streak % 60 == 0 -> isr.offlineproject.bcsguru.model.PlanDayReward(20, 300, "৬০ দিনের স্ট্রিক!", 60)
            streak % 30 == 0 -> isr.offlineproject.bcsguru.model.PlanDayReward(20, 150, "৩০ দিনের স্ট্রিক!", 30)
            streak % 7 == 0 -> isr.offlineproject.bcsguru.model.PlanDayReward(20, 50, "৭ দিনের স্ট্রিক!", 7)
            else -> isr.offlineproject.bcsguru.model.PlanDayReward(20, 0, null, 0)
        }
    }

    /** How many extra (read-ahead) topics the adapter shows at most. */
    const val MAX_EXTRA_TOPICS = 3

    /** How many unfinished carryover topics the adapter shows at most. */
    const val MAX_CARRYOVER_TOPICS = 5

    /**
     * Milestone reward for the separate "questions solved" streak — consecutive
     * days the user met the plan's daily question target. Same tiers as the
     * plan-day streak (7/30/60/100, recurring), but no base day XP (that belongs
     * to plan-day completion).
     */
    fun questionTargetMilestone(streak: Int): isr.offlineproject.bcsguru.model.PlanDayReward {
        if (streak <= 0) return isr.offlineproject.bcsguru.model.PlanDayReward(0, 0, null, 0)
        return when {
            streak % 100 == 0 -> isr.offlineproject.bcsguru.model.PlanDayReward(0, 500, "১০০ দিনের প্রশ্ন-সমাধান স্ট্রিক!", 100)
            streak % 60 == 0 -> isr.offlineproject.bcsguru.model.PlanDayReward(0, 300, "৬০ দিনের প্রশ্ন-সমাধান স্ট্রিক!", 60)
            streak % 30 == 0 -> isr.offlineproject.bcsguru.model.PlanDayReward(0, 150, "৩০ দিনের প্রশ্ন-সমাধান স্ট্রিক!", 30)
            streak % 7 == 0 -> isr.offlineproject.bcsguru.model.PlanDayReward(0, 50, "৭ দিনের প্রশ্ন-সমাধান স্ট্রিক!", 7)
            else -> isr.offlineproject.bcsguru.model.PlanDayReward(0, 0, null, 0)
        }
    }

    /**
     * Question-target adapter: compares how many questions the user solved today
     * against today's plan-day question target. [extra] credits questions solved
     * beyond the target (surfaced as a "🚀 +N" badge, mirroring extra reading).
     */
    fun questionTargetProgress(
        todayDay: isr.offlineproject.bcsguru.model.StudyPlanDay?,
        todaySolved: Int
    ): isr.offlineproject.bcsguru.model.QuestionTargetProgress {
        val target = todayDay?.questionTarget ?: 0
        val solved = todaySolved.coerceAtLeast(0)
        // Extra credit only makes sense against a real target — without a plan
        // day (no target), nothing counts as "extra".
        return isr.offlineproject.bcsguru.model.QuestionTargetProgress(
            target = target,
            solved = solved,
            extra = if (target > 0) (solved - target).coerceAtLeast(0) else 0
        )
    }

    /**
     * Advanced "topics adapter": folds the user's ACTUAL reading into the base
     * list (today's plan topics freshly rebuilt by the planner) so the daily
     * topic list honestly reflects how the user is doing:
     *
     *  - LESS reading than planned: topics that were already shown (previous
     *    list) but are still unfinished roll over into today's list flagged
     *    [isr.offlineproject.bcsguru.model.TopicAdaptState.CARRYOVER], so
     *    nothing the user owes is silently rescheduled away.
     *  - EXTRA reading than planned: topics the user completed ahead of the
     *    plan (not part of today's base list) are credited and shown flagged
     *    [isr.offlineproject.bcsguru.model.TopicAdaptState.EXTRA] (capped), so
     *    going the extra mile is visible and counts toward progress.
     *
     * Pure function — trivial to unit-test.
     */
    fun adaptTopicList(
        base: List<isr.offlineproject.bcsguru.model.RecommendedTopic>,
        previous: List<isr.offlineproject.bcsguru.model.RecommendedTopic>,
        readTopicPaths: Set<String>,
        completedSyllabusPaths: Set<String>,
        todayCompletedKeys: Set<String>,
        today: String,
        plan: isr.offlineproject.bcsguru.model.StudyPlan? = null
    ): List<isr.offlineproject.bcsguru.model.RecommendedTopic> {
        val inBase = base.map { it.topicPath.joinToString(">") }.toSet()

        fun isDone(t: isr.offlineproject.bcsguru.model.RecommendedTopic): Boolean {
            val key = t.topicPath.joinToString(" > ")
            return readTopicPaths.contains(key) ||
                completedSyllabusPaths.contains(key) ||
                todayCompletedKeys.contains("$today|${t.topicPath.joinToString(">")}")
        }

        // 1. Carryover — unfinished topics the user owes. Robust across restarts:
        //    with a plan, every topic from PAST plan days that is still unread is
        //    rolled into today (attributed to the day it was scheduled on + how
        //    many days overdue), because the plan itself is rebuilt from persisted
        //    read/completed sets every refresh. Without a plan, fall back to the
        //    previously shown list. Either way it is capped so a long backlog
        //    can't flood the daily list.
        val carryover: List<isr.offlineproject.bcsguru.model.RecommendedTopic>
        if (plan != null) {
            val owed = pastDayUnreadTopics(plan, today, readTopicPaths, completedSyllabusPaths)
                .mapNotNull { (date, path) ->
                    val key = path.joinToString(" > ")
                    if (key in inBase) return@mapNotNull null
                    val overdue = daysBetween(date, today)
                    isr.offlineproject.bcsguru.model.RecommendedTopic(
                        subject = path.firstOrNull() ?: "",
                        topicPath = path,
                        priority = if (overdue >= 2)
                            isr.offlineproject.bcsguru.model.TopicPriority.HIGH
                        else
                            isr.offlineproject.bcsguru.model.TopicPriority.MEDIUM,
                        reason = isr.offlineproject.bcsguru.model.RecommendationReason.DAILY_PLAN,
                        adaptState = isr.offlineproject.bcsguru.model.TopicAdaptState.CARRYOVER,
                        owedFromDate = date,
                        daysOverdue = overdue
                    )
                }
            // Most overdue first; a topic can only be owed once.
            carryover = owed
                .distinctBy { it.topicPath.joinToString(">") }
                .sortedByDescending { it.daysOverdue }
                .take(MAX_CARRYOVER_TOPICS)
        } else {
            carryover = previous
                .filter { t -> t.topicPath.joinToString(">") !in inBase && !isDone(t) }
                .map { it.copy(adaptState = isr.offlineproject.bcsguru.model.TopicAdaptState.CARRYOVER) }
                .take(MAX_CARRYOVER_TOPICS)
        }

        // 2. Extra — ONLY topics completed today that aren't part of today's base
        //    (read ahead of the plan). Restricting to today keeps the credit
        //    fresh: past days can't keep occupying the EXTRA slot forever.
        val extras = todayCompletedKeys.mapNotNull { key ->
            val path = key.removePrefix("$today|").split(">").filter { it.isNotBlank() }
            if (path.isEmpty()) return@mapNotNull null
            isr.offlineproject.bcsguru.model.RecommendedTopic(
                subject = path.firstOrNull() ?: "",
                topicPath = path,
                completionPercentage = 100,
                isCompleted = true,
                adaptState = isr.offlineproject.bcsguru.model.TopicAdaptState.EXTRA
            )
        }
            .filter { it.topicPath.joinToString(">") !in inBase }
            .distinctBy { it.topicPath.joinToString(">") }
            .take(MAX_EXTRA_TOPICS)

        return base + carryover + extras
    }

    /**
     * Unread topics owed from PAST plan days (date < today), as (owedDate, path)
     * pairs ordered oldest-first. Single source of truth for BOTH the topics
     * adapter's carryover and the unread analyzer, so the two can never drift.
     */
    private fun pastDayUnreadTopics(
        plan: isr.offlineproject.bcsguru.model.StudyPlan?,
        today: String,
        readTopicPaths: Set<String>,
        completedSyllabusPaths: Set<String>
    ): List<Pair<String, List<String>>> {
        val out = mutableListOf<Pair<String, List<String>>>()
        plan?.days
            ?.filter { it.date < today && it.topicPaths.isNotEmpty() }
            ?.forEach { day ->
                day.topicPaths.forEach { path ->
                    val key = path.joinToString(" > ")
                    if (!readTopicPaths.contains(key) && !completedSyllabusPaths.contains(key)) {
                        out.add(day.date to path)
                    }
                }
            }
        return out.sortedBy { it.first }   // oldest owed first → most overdue
    }

    /** Calendar days between two yyyy-MM-dd dates (b - a), floored at 0. */
    private fun daysBetween(a: String, b: String): Int {
        return try {
            val fmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
            val from = fmt.parse(a) ?: return 0
            val to = fmt.parse(b) ?: return 0
            ((to.time - from.time) / (1000L * 60 * 60 * 24)).toInt().coerceAtLeast(0)
        } catch (e: Exception) {
            0
        }
    }

    /**
     * Unread analyzer: snapshots everything still left to read and turns it into
     * a concrete completion process. The planner shows the result so "পড়া বাকি"
     * is never a vague number — the user always sees the backlog size, how far
     * behind it is, and exactly what to do next.
     *
     * Pure function over persisted state — trivial to unit-test.
     */
    fun analyzeUnread(
        syllabusTree: List<SyllabusNode>,
        plan: isr.offlineproject.bcsguru.model.StudyPlan?,
        today: String,
        readTopicPaths: Set<String>,
        completedSyllabusPaths: Set<String>,
        accuracyBySubject: Map<String, Int>,
        questionsByPath: (List<String>) -> Int
    ): isr.offlineproject.bcsguru.model.UnreadAnalysis {
        fun isDone(path: List<String>): Boolean {
            val key = path.joinToString(" > ")
            return readTopicPaths.contains(key) || completedSyllabusPaths.contains(key)
        }

        // 1. Syllabus-wide unread leaf topics.
        val allLeaves = collectLeafTopics(syllabusTree)
        val unreadLeaves = allLeaves.filter { !isDone(it) }
        val totalUnread = unreadLeaves.size

        // 2. Today's plan topics still unread.
        val todayDay = plan?.days?.firstOrNull { it.date == today }
        val todayTopics = todayDay?.topicPaths.orEmpty()
        val todayUnread = todayTopics.count { !isDone(it) }

        // 3. Carryover: unread topics from PAST plan days, with day attribution.
        val carryover = pastDayUnreadTopics(plan, today, readTopicPaths, completedSyllabusPaths)
        val carryoverTopics = carryover.size
        val carryoverDaysBehind = carryover.map { it.first }.distinct().size

        // 4. Backlog size: questions + estimated reading time (~1.2 min/question,
        //    same heuristic the topics adapter uses).
        val backlogQuestions = carryover.sumOf { questionsByPath(it.second).coerceAtMost(200) }
        val estimatedMinutes = carryover.sumOf {
            (questionsByPath(it.second).coerceAtMost(200) * 1.2).toInt().coerceAtLeast(5)
        }

        // 5. Weak subjects (exam accuracy < 60%) that still have unread topics.
        val weakUnreadSubjects = unreadLeaves
            .mapNotNull { it.firstOrNull() }
            .distinct()
            .filter { subject -> accuracyFor(subject, accuracyBySubject)?.let { it < 60 } ?: false }
            .take(3)

        // 6. Capacity heuristic: can today absorb everything due (today's own
        //    unread + the backlog)? On-track days just need today's load to fit;
        //    catch-up days get 2x headroom since reading double is a stretch goal.
        val todayCapacity = if (todayDay != null && !todayDay.isRevisionDay && todayDay.topicCount > 0)
            todayDay.topicCount else 2
        val canCompleteToday = totalUnread == 0 ||
            (carryoverTopics == 0 && todayUnread <= todayCapacity) ||
            (carryoverTopics > 0 && (todayUnread + carryoverTopics) <= todayCapacity * 2)

        // 7. Completion tips + ordered process (Bangla, rendered like advice).
        val tips = mutableListOf<String>()
        if (totalUnread == 0) {
            tips.add("সব টপিক পড়া শেষ — এখন শুধু রিভিশন ও পরীক্ষা বাকি")
        } else {
            if (carryoverTopics > 0) {
                tips.add("${bn(carryoverTopics)}টি পেছনের টপিক ব্যাকলগে — প্রথমে সেগুলো ধরুন")
            }
            if (weakUnreadSubjects.isNotEmpty()) {
                tips.add("দুর্বল বিভাগে অগ্রাধিকার দিন: ${weakUnreadSubjects.joinToString(", ")}")
            }
            if (backlogQuestions > 0) {
                val extraDays = (backlogQuestions / 100.0).toInt().coerceAtLeast(1)
                tips.add("ব্যাকলগে আনুমানিক ${bn(backlogQuestions)}টি প্রশ্ন — প্রতিদিন ২৫ মিনিট বাড়তি দিলে ${bn(extraDays)} দিনে শেষ হবে")
            }
            tips.add("প্রতি ২৫ মিনিট পড়ার পর ৫ মিনিট বিরতি নিন — মনোযোগ ধরে রাখতে")
        }

        val steps = mutableListOf<String>()
        if (totalUnread > 0) {
            steps.add("আজকের প্ল্যানের ${bn(todayUnread)}টি টপিক দিয়ে শুরু করুন")
            if (carryoverTopics > 0) {
                steps.add("পেছনের দিনের ${bn(carryoverTopics)}টি ব্যাকলগ টপিক ঝালিয়ে নিন")
            }
            if (weakUnreadSubjects.isNotEmpty()) {
                steps.add("দুর্বল বিভাগের একটি অতিরিক্ত টপিক পড়ুন")
            }
            steps.add("বাকি প্রশ্ন পড়ুন অথবা ৯৫%+ লাইভ পরীক্ষা দিয়ে দিন সম্পন্ন করুন")
        }

        return isr.offlineproject.bcsguru.model.UnreadAnalysis(
            totalUnreadTopics = totalUnread,
            todayUnreadTopics = todayUnread,
            carryoverTopics = carryoverTopics,
            carryoverDaysBehind = carryoverDaysBehind,
            backlogQuestions = backlogQuestions,
            estimatedMinutes = estimatedMinutes,
            weakUnreadSubjects = weakUnreadSubjects,
            canCompleteToday = canCompleteToday,
            completionTips = tips,
            processSteps = steps
        )
    }
}
