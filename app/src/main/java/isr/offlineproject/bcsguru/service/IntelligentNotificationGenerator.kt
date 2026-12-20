package isr.offlineproject.bcsguru.service

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import isr.offlineproject.bcsguru.model.QuizResult
import isr.offlineproject.bcsguru.model.StudyPhase
import isr.offlineproject.bcsguru.model.SyllabusNode
import isr.offlineproject.bcsguru.repository.QuestionRepository
import java.text.SimpleDateFormat
import java.util.*

/**
 * IntelligentNotificationGenerator — replaces hard-coded, category-matched
 * notification text with a data-driven engine that analyzes the user's real
 * exam history (fully offline, from results.json) and produces personalized,
 * context-aware messages.
 *
 * It powers:
 *  - Smart routine slots (StudyReminderReceiver): decides WHETHER to notify
 *    (suppression — no nagging right after studying, or when today's goal is
 *    already smashed) and WHAT to say (real streak, today's count, weakest
 *    subject, best study hour).
 *  - Calendar insight scheduling: finds the user's most active hour so the
 *    daily calendar insight lands when they actually study.
 *
 * All analysis is local — no network calls, no server.
 */
object IntelligentNotificationGenerator {

    /** Snapshot of everything the message engine needs, computed offline. */
    data class StudyProfile(
        val hasHistory: Boolean = false,
        val streak: Int = 0,
        val todayQuestions: Int = 0,
        val todayAccuracy: Int = 0,
        val overallAccuracy: Int = 0,
        val totalQuestions: Int = 0,
        val lastStudyDayName: String? = null,
        val lastStudyQuestions: Int = 0,
        val daysSinceLastStudy: Int = Int.MAX_VALUE,
        val weakestSubject: Pair<String, Int>? = null, // subject -> accuracy %
        val bestActiveHour: Int? = null,
        val studiedToday: Boolean = false,
        val hoursSinceLastStudy: Int = Int.MAX_VALUE
    )

    /** Snapshot of today's smart study plan (null when no plan is active for today). */
    data class PlanSummary(
        val dayNumber: Int = 0,
        val planDays: Int = 0,
        val phaseLabel: String = "",
        val phaseEmoji: String = "📘",
        val topics: List<String> = emptyList(),
        val questionTarget: Int = 0,
        val isRevisionDay: Boolean = false
    )

    private val dayNames = listOf("রবিবার", "সোমবার", "মঙ্গলবার", "বুধবার", "বৃহস্পতিবার", "শুক্রবার", "শনিবার")

    // SimpleDateFormat is NOT thread-safe, so always create fresh instances.
    // (analysis can run from the receiver thread and the worker simultaneously)

    private val subjectEmojis = mapOf(
        "বাংলা" to "📖", "English" to "📗", "ইংরেজি" to "📗", "বাংলাদেশ" to "🇧🇩",
        "আন্তর্জাতিক" to "🌍", "বিজ্ঞান" to "🔬", "গাণিতিক" to "🔢", "কম্পিউটার" to "💻",
        "ভূগোল" to "🌏", "মানসিক" to "🧠", "নৈতিকতা" to "⚖️"
    )

    /** Tolerant date parser — results are saved as "yyyy-MM-dd HH:mm". */
    private fun parseDate(raw: String): Date? {
        return try {
            SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).parse(raw)
        } catch (_: Exception) {
            try {
                SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).parse(raw)
            } catch (_: Exception) {
                null
            }
        }
    }

    /**
     * Analyze the user's full exam history into a [StudyProfile].
     * Never throws — returns an empty profile on any failure.
     */
    fun analyze(context: Context): StudyProfile {
        return try {
            val results = QuestionRepository(context).getResults()
            analyzeResults(results)
        } catch (e: Exception) {
            StudyProfile()
        }
    }

    /** Pure analysis over a result list — unit-test friendly. */
    fun analyzeResults(results: List<QuizResult>): StudyProfile {
        if (results.isEmpty()) return StudyProfile()

        val sdfDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val now = Date()
        val todayStr = sdfDate.format(now)

        // Parse everything once, keeping only the most recent results so the
        // analysis stays cheap even with years of history (offline, no server).
        val parsed = results.mapNotNull { r ->
            parseDate(r.date)?.let { it to r }
        }
            .sortedByDescending { it.first.time }
            .take(500) // bounded — keeps receiver/worker runs fast
        if (parsed.isEmpty()) return StudyProfile()

        // ── Daily aggregation (mirrors the smart calendar heatmap) ──
        val byDay = parsed.groupBy { (date, _) -> SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(date) }

        // ── Streak: consecutive days ending today (or yesterday, still alive) ──
        val daySet = byDay.keys
        var streak = 0
        val cal = Calendar.getInstance()
        val dayFmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        if (dayFmt.format(cal.time) !in daySet) cal.add(Calendar.DAY_OF_YEAR, -1)
        while (dayFmt.format(cal.time) in daySet) {
            streak++
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }

        // ── Today's stats ──
        val todayEntries = byDay[todayStr].orEmpty()
        val todayQuestions = todayEntries.sumOf { it.second.total }
        val todayCorrect = todayEntries.sumOf { it.second.score.toInt() }
        val todayAccuracy = if (todayQuestions > 0) (todayCorrect * 100 / todayQuestions).toInt() else 0

        // ── Overall accuracy ──
        val totalCorrect = parsed.sumOf { it.second.score }
        val totalQuestions = parsed.sumOf { it.second.total }
        val overallAccuracy = if (totalQuestions > 0) (totalCorrect * 100 / totalQuestions).toInt() else 0

        // ── Last study session ──
        val newest = parsed.maxByOrNull { it.first.time }
        val lastDate = newest?.first ?: now
        val daysSinceLastStudy = ((now.time - lastDate.time) / (24 * 60 * 60 * 1000)).toInt().coerceAtLeast(0)
        val hoursSinceLastStudy = ((now.time - lastDate.time) / (60 * 60 * 1000)).toInt().coerceAtLeast(0)
        val lastStudyDayName = try {
            val dc = Calendar.getInstance().apply { time = lastDate }
            dayNames.getOrElse(dc.get(Calendar.DAY_OF_WEEK) - 1) { null }
        } catch (_: Exception) { null }
        val lastStudyQuestions = newest?.second?.total ?: 0

        // ── Weakest subject (enough practice to be meaningful) ──
        val bySubject = parsed.groupBy { it.second.subject }
        val weakest = bySubject
            .mapNotNull { (subject, entries) ->
                val t = entries.sumOf { it.second.total }
                if (t >= 10) {
                    val c = entries.sumOf { it.second.score }
                    subject to ((c * 100 / t).toInt())
                } else null
            }
            .filter { it.second < 70 } // only genuinely weak subjects
            .minByOrNull { it.second }

        // ── Most active study hour ──
        val hourCounts = mutableMapOf<Int, Int>()
        parsed.forEach { (date, _) ->
            val hc = Calendar.getInstance().apply { time = date }
            val h = hc.get(Calendar.HOUR_OF_DAY)
            hourCounts[h] = (hourCounts[h] ?: 0) + 1
        }
        val bestActiveHour = hourCounts.maxByOrNull { it.value }?.key

        return StudyProfile(
            hasHistory = true,
            streak = streak,
            todayQuestions = todayQuestions,
            todayAccuracy = todayAccuracy,
            overallAccuracy = overallAccuracy,
            totalQuestions = totalQuestions,
            lastStudyDayName = lastStudyDayName,
            lastStudyQuestions = lastStudyQuestions,
            daysSinceLastStudy = daysSinceLastStudy,
            weakestSubject = weakest,
            bestActiveHour = bestActiveHour,
            studiedToday = todayQuestions > 0,
            hoursSinceLastStudy = hoursSinceLastStudy
        )
    }

    /**
     * Decide whether a smart slot should fire at all.
     * Suppresses nagging when the user already studied recently or crushed today's goal.
     */
    fun shouldShowSlot(profile: StudyProfile, slotId: Int, hour: Int): Boolean {
        if (!profile.hasHistory) return true // no data yet — generic welcome is fine
        // Already actively studying: skip (studied within the last hour)
        if (profile.hoursSinceLastStudy <= 1) return false
        // Already did a heavy session today: skip low-value motivational slots
        if (profile.studiedToday && profile.todayQuestions >= 100) return false
        // QUIET slot (night revision, id 4) should never nag after a big day
        if (slotId == 4 && profile.studiedToday) return false
        return true
    }

    /**
     * Generate a personalized message for a smart slot, or null to let the
     * caller fall back to the generic category content provider.
     */
    fun generateSlotMessage(
        profile: StudyProfile,
        slotId: Int,
        category: String,
        label: String,
        hour: Int
    ): NotificationContentProvider.NotificationMessage? {
        if (!profile.hasHistory) return null

        // ── 1. Studied today → reinforce with real numbers ──
        if (profile.studiedToday) {
            val acc = if (profile.todayAccuracy >= 60) " সঠিকতা ${profile.todayAccuracy}%! দারুণ!" else ""
            return NotificationContentProvider.NotificationMessage(
                title = "আজ ${profile.todayQuestions}টি প্রশ্ন ✅",
                content = if (profile.todayQuestions >= 50)
                    "আজ ইতিমধ্যে ${profile.todayQuestions}টি প্রশ্ন সমাধান করেছেন$acc এভাবে চলতে থাকলে ক্যালেন্ডারটা সবুজ হয়ে যাবে! 🌿 আর ১০টি চেষ্টা করুন।"
                else
                    "আজ ${profile.todayQuestions}টি প্রশ্ন করেছেন$acc স্ট্রিক ${profile.streak} দিন। একটু আরেকটু — রেকর্ড ভাঙুন! 🚀",
                type = NotificationContentProvider.MessageType.PROGRESS
            )
        }

        // ── 2. Evening/night slots + alive streak + nothing today → streak saver ──
        if (profile.streak > 0 && slotId >= 3) {
            return NotificationContentProvider.NotificationMessage(
                title = "🔥 ${profile.streak} দিনের স্ট্রিক বাঁচান!",
                content = "আজ এখনো পড়েননি — স্ট্রিক ভাঙতে দেবেন না! মাত্র ৫টি প্রশ্নই যথেষ্ট, তারপর ক্যালেন্ডারে চিহ্নিত হয়ে যাবে।",
                type = NotificationContentProvider.MessageType.URGENT
            )
        }

        // ── 3. Weak subject suggestion (with real accuracy) ──
        if (profile.weakestSubject != null && profile.daysSinceLastStudy <= 3) {
            val (subject, acc) = profile.weakestSubject
            val emoji = subjectEmojis.entries.firstOrNull { (k, _) -> subject.contains(k, ignoreCase = true) }?.value ?: "🎯"
            return NotificationContentProvider.NotificationMessage(
                title = "$emoji $subject — পড়ার সময়!",
                content = "এই বিষয়ে আপনার সঠিকতা $acc%। ১০টি প্রশ্ন দিয়ে শক্তিশালী করুন — দুর্বলতা কাটিয়ে উঠুন!",
                type = NotificationContentProvider.MessageType.PROGRESS
            )
        }

        // ── 4. Re-engagement after a gap ──
        if (profile.daysSinceLastStudy >= 3) {
            return NotificationContentProvider.NotificationMessage(
                title = "মনে পড়ল? 📖",
                content = "${profile.daysSinceLastStudy} দিন ধরে পড়েননি। ${profile.lastStudyDayName ?: "শেষবার"} ${profile.lastStudyQuestions}টি প্রশ্ন করেছিলেন — আজ আবার শুরু করুন!",
                type = NotificationContentProvider.MessageType.MOTIVATIONAL
            )
        }

        // ── 5. Peak-hour boost: user's most active study hour ──
        if (profile.bestActiveHour != null && hour == profile.bestActiveHour) {
            return NotificationContentProvider.NotificationMessage(
                title = "এটাই আপনার সেরা সময় ⏰",
                content = "আপনি সাধারণত ${formatBanglaHour(hour)}-এর কাছাকাছি সবচেয়ে বেশি পড়েন — এই মুহূর্তে কাজে লাগান! ${label}-এ ৫টি প্রশ্ন।",
                type = NotificationContentProvider.MessageType.MOTIVATIONAL
            )
        }

        return null // fall back to generic category content
    }

    /** Most active study hour (0-23) or null when there's no history. */
    fun getBestActiveHour(context: Context): Int? {
        return analyze(context).bestActiveHour
    }

    /**
     * Format an hour (0-23) as a Bengali time-of-day label, e.g. 8 -> "সকাল ৮টা".
     */
    private fun formatBanglaHour(hour: Int): String {
        val h = ((hour % 24) + 24) % 24
        val period = when (h) {
            in 5..11 -> "সকাল"
            in 12..16 -> "দুপুর"
            in 17..19 -> "সন্ধ্যা"
            else -> "রাত"
        }
        val display = if (h == 0) 12 else if (h > 12) h - 12 else h
        return "$period ${display}টা"
    }

    /**
     * Build a compact summary of TODAY's smart study plan, entirely offline:
     * reads the persisted settings (plan length/start/distribution) and the
     * read/completed syllabus path sets, regenerates the plan with the pure
     * StudyPlanEngine, and picks the current day's schedule.
     *
     * Returns null when the user has no active plan or today isn't in it
     * (plan not started yet / already finished) so callers can fall back.
     */
    fun getTodayPlanSummary(context: Context): PlanSummary? {
        return try {
            val repo = QuestionRepository(context)
            val settings = repo.getSettings()
            val planDays = settings.selectedPlanDays ?: return null
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val startDate = settings.studyPlanStartDate ?: sdf.format(Date())
            // Match the plan screen: practiced = questions present in any exam history,
            // so the notification's question target equals what the app shows.
            val practiced = try {
                repo.getResults().flatMap { it.correctIds + it.wrongIds }.toSet().size
            } catch (e: Exception) {
                0
            }
            // Hybrid like the app: the plan always targets a question bank
            // (বিসিএস / প্রাইমারি / এনটিআরসিএ — default BCS) AND the real
            // syllabus topics, so the summary reflects both streams. When the
            // syllabus tree hasn't been loaded this process (cold start) it
            // falls back to bank sets only — the summary still works.
            val bank = repo.normalizeBankKey(settings.studyPlanBank)
            val planTree = repo.getBankSyllabusTree(bank)
            if (planTree.isEmpty()) return null
            val bankSets = planTree.flatMap { root ->
                (root.children ?: emptyList()).map { listOf(root.title, it.title) }
            }
            val plan = StudyPlanEngine.buildPlan(
                syllabusTree = repo.getStoredSyllabusTree(),
                completedPaths = repo.getCompletedSyllabusPaths(),
                readPaths = repo.getReadTopicPaths(),
                accuracyBySubject = emptyMap(),
                planDays = planDays,
                startDate = startDate,
                totalQuestions = repo.getCategoryQuestionCount(bank),
                practicedCount = practiced,
                questionsByPath = { 0 },
                distribution = settings.questionDistribution,
                bankSets = bankSets,
                // All root subjects — one per bank, or all three for "সব".
                bankRoots = planTree.map { it.title }
            )
            val today = sdf.format(Date())
            val day = plan.days.firstOrNull { it.date == today } ?: return null
            PlanSummary(
                dayNumber = day.dayNumber,
                planDays = plan.planDays,
                phaseLabel = day.phase.label,
                phaseEmoji = when (day.phase) {
                    StudyPhase.FOUNDATION -> "📘"
                    StudyPhase.CORE -> "📗"
                    StudyPhase.REVISION -> "🔁"
                    StudyPhase.MOCK -> "📝"
                },
                topics = day.allPaths.mapNotNull { it.lastOrNull() }.distinct().take(3),
                questionTarget = day.questionTarget,
                isRevisionDay = day.isRevisionDay
            )
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Predict today's best study window and suggest the weakest subject.
     *
     * Used by the morning "today's plan" notification (slot 5 / MORNING_PLAN):
     *  - When the user has an active smart study plan, the notification leads
     *    with today's planned topics, question target and phase, then adds the
     *    best study window (centered on the user's most active hour) and the
     *    weakest-subject suggestion.
     *  - Best window: a 2-hour band centered on the user's most active hour,
     *    falling back to 8:00-9:59 AM for new users with no history.
     *
     * Returns null when there's neither history nor an active plan so the
     * caller can fall back to the generic morning-plan content.
     */
    fun generateMorningPlan(context: Context, profile: StudyProfile): NotificationContentProvider.NotificationMessage? {
        // Today's plan from the smart study plan (offline rebuild)
        val summary = getTodayPlanSummary(context)
        if (!profile.hasHistory && summary == null) return null

        // Predict the best study window: a 2-hour band centered on the user's
        // most active hour (falling back to 8 AM when history is too thin).
        val anchorHour = profile.bestActiveHour ?: 8
        val windowStart = ((anchorHour - 1) % 24 + 24) % 24
        val windowEnd = anchorHour % 24
        val windowText = "${formatBanglaHour(windowStart)} – ${formatBanglaHour(windowEnd)}"

        // Lead with the real plan when one exists — topics, target, phase.
        val planLine = if (summary != null) {
            if (summary.isRevisionDay) {
                "🔁 আজ রিভিশন দিন — নতুন টপিক নেই, আগের পড়া ঝালিয়ে নিন।"
            } else {
                val topicText = summary.topics.joinToString(" • ")
                val extra = if (summary.topics.size >= 3) " …" else ""
                "📚 আজকের টপিক: $topicText$extra"
            }
        } else {
            when {
                profile.studiedToday -> "আজ ইতিমধ্যে ${profile.todayQuestions}টি প্রশ্ন করেছেন! 🎉"
                profile.daysSinceLastStudy >= 3 -> "${profile.daysSinceLastStudy} দিন পর আজ ফিরে আসুন — ছোট করে শুরু করুন।"
                else -> "স্ট্রিক ${profile.streak} দিন! আজও চালিয়ে যান।"
            }
        }

        val targetLine = if (summary != null) {
            buildString {
                append("🎯 প্রশ্ন টার্গেট: ${StudyPlanEngine.bn(summary.questionTarget)}টি")
                if (!summary.isRevisionDay) {
                    append(" · ${summary.phaseEmoji} ${summary.phaseLabel}")
                }
                append(" · দিন ${StudyPlanEngine.bn(summary.dayNumber)}/${StudyPlanEngine.bn(summary.planDays)}")
            }
        } else {
            // Recommend the weakest subject for today (when one exists)
            profile.weakestSubject?.let { (subject, acc) ->
                val emoji = subjectEmojis.entries.firstOrNull { (k, _) -> subject.contains(k, ignoreCase = true) }?.value ?: "🎯"
                "$emoji $subject — সঠিকতা $acc%। আজ ১০টি প্রশ্ন করে এটা শক্তিশালী করুন!"
            } ?: "আজকের লক্ষ্য: ১০টি প্রশ্ন সমাধান করুন।"
        }

        val subjectLine = if (summary != null) {
            profile.weakestSubject?.let { (subject, acc) ->
                val emoji = subjectEmojis.entries.firstOrNull { (k, _) -> subject.contains(k, ignoreCase = true) }?.value ?: "🎯"
                "$emoji দুর্বল: $subject (সঠিকতা $acc%)"
            }
        } else null

        val content = buildString {
            appendLine(planLine)
            appendLine(targetLine)
            if (subjectLine != null) appendLine(subjectLine)
            append("⏰ সেরা সময়: $windowText")
        }

        return NotificationContentProvider.NotificationMessage(
            title = "🌅 আজকের প্ল্যান",
            content = content,
            type = NotificationContentProvider.MessageType.PROGRESS
        )
    }
}
