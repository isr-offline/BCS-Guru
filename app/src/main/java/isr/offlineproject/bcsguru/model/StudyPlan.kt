package isr.offlineproject.bcsguru.model

/**
 * A day-by-day study plan generated from the real syllabus tree and the user's
 * current progress. Pure data — built by StudyPlanEngine and consumed by the
 * StudyPlanScreen UI.
 *
 * The plan is REGENERATED on every visit (and whenever syllabus progress
 * changes), so it always reflects reality: completed topics are dropped from
 * future days, weak subjects get more weight, and daily question targets are
 * recomputed from remaining questions / remaining days.
 */
data class StudyPlan(
    val planDays: Int,                 // 30, 60, 90, 120, 180, 240, 365
    val startDate: String,             // yyyy-MM-dd of plan start
    val generatedAt: Long = System.currentTimeMillis(),
    val totalTopics: Int = 0,          // leaf topics in the full syllabus
    val completedTopics: Int = 0,      // completed + read today
    val totalQuestions: Int = 0,       // questions in DB for remaining topics
    val perDayQuestionTarget: Int = 0, // remainingQuestions / remainingDays
    val days: List<StudyPlanDay> = emptyList(),
    // Question bank this plan was built over ("BCS" / "প্রাইমারি" / "এনটিআরসিএ").
    // Null on old cached plans — rebuilds must NOT anchor their topics into a
    // new bank's schedule, or the old bank's exam sets would stick around.
    val bank: String? = null
) {
    /** 1-based current day number. Before the plan starts -> 1; past the end -> plan length. */
    fun currentDayNumber(today: String): Int {
        val first = days.firstOrNull()?.date
        if (first != null && today < first) return 1   // plan hasn't begun yet
        val idx = days.indexOfFirst { it.date == today }
        return if (idx >= 0) idx + 1 else days.size
    }

    fun isOnTrack(today: String): Boolean {
        val now = currentDayNumber(today)
        if (now <= 0) return false
        val expectedProgress = now.toFloat() / planDays
        val actualProgress = if (totalTopics > 0) completedTopics.toFloat() / totalTopics else 0f
        return actualProgress >= expectedProgress * 0.75f
    }

    fun topicsLeft(): Int = (totalTopics - completedTopics).coerceAtLeast(0)
}

/** One day of the plan. */
data class StudyPlanDay(
    val dayNumber: Int,                // 1-based
    val date: String,                  // yyyy-MM-dd
    val phase: StudyPhase,
    val isRevisionDay: Boolean = false,
    val subjects: List<String> = emptyList(),       // subject display names for this day
    // Real syllabus leaf topic paths to READ/study (subject → … → leaf).
    val topicPaths: List<List<String>> = emptyList(),
    // Question-bank exam-set paths to SOLVE (bankRootSubject → examSet), e.g.
    // ["বিসিএস প্রিলিমিনারি", "10th-BCS"]. The hybrid plan interleaves a
    // topic-reading stream with this bank-practice stream day by day, with the
    // ratio derived from the remaining topics vs remaining exam sets.
    val examSetPaths: List<List<String>> = emptyList(),
    val questionTarget: Int = 0,       // questions to solve this day
    val readingMinutesTarget: Int = 0, // estimated minutes (topics * ~per-item)
    val isToday: Boolean = false
) {
    val topicCount: Int get() = topicPaths.orEmpty().size

    /** True when this day carries at least one bank exam set. */
    fun hasExamSets(): Boolean = examSetPaths.orEmpty().isNotEmpty()

    /**
     * All scheduled items (topics + exam sets) — drives day-completion checks.
     * Null-safe: Gson-deserialized old cache files lack examSetPaths, so the
     * field can hold null at runtime despite the non-null declaration.
     */
    val allPaths: List<List<String>>
        get() = topicPaths.orEmpty() + examSetPaths.orEmpty()

    /** Topics of this day that are already completed (read or syllabus-done). */
    fun completedTopicCount(completedPaths: Set<String>, readPaths: Set<String>): Int {
        return topicPaths.orEmpty().count { path ->
            val key = path.joinToString(" > ")
            completedPaths.contains(key) || readPaths.contains(key)
        }
    }

    /** Topics AND exam sets of this day that are already completed. */
    fun completedItemCount(completedPaths: Set<String>, readPaths: Set<String>): Int {
        return allPaths.count { path ->
            val key = path.joinToString(" > ")
            completedPaths.contains(key) || readPaths.contains(key)
        }
    }
}

/**
 * Defensive normalization for Gson-deserialized plan snapshots: Gson bypasses
 * Kotlin default values (UnsafeAllocator), so cache files written before
 * [StudyPlanDay.examSetPaths] existed deserialize with null lists. Maps every
 * day's streams to empty lists before the plan reaches the UI.
 */
fun StudyPlan.defensive(): StudyPlan = copy(
    days = days.map { d ->
        d.copy(
            topicPaths = d.topicPaths.orEmpty(),
            examSetPaths = d.examSetPaths.orEmpty()
        )
    }
)

/** Plan phase — determines the study style and weighting for a stretch of days. */
enum class StudyPhase(val label: String, val emoji: String) {
    FOUNDATION("ভিত্তি পর্যায়", "📘"),
    CORE("মূল পর্যায়", "📗"),
    REVISION("রিভিশন পর্যায়", "🔁"),
    MOCK("মডেল টেস্ট", "📝")
}

/** Result of analyzing the user's preparation against the plan. */
data class PreparationAnalysis(
    val readinessPercent: Int = 0,          // syllabus completion %
    val planProgressPercent: Int = 0,       // days elapsed / plan length
    val onTrack: Boolean = false,
    val dayNumber: Int = 0,
    val topicsLeft: Int = 0,
    val weakSubjects: List<Pair<String, Int>> = emptyList(),  // subject -> accuracy
    val strongSubjects: List<Pair<String, Int>> = emptyList(),
    val untouchedSubjects: List<String> = emptyList(),
    val advice: List<String> = emptyList(),
    val nextFocusTopics: List<List<String>> = emptyList(),      // next unfinished topics
    // ── Adaptive pacing / irregularity ──
    val currentProgressRate: Float = 0f,    // topics/day achieved so far
    val requiredProgressRate: Float = 0f,   // topics/day needed to finish on time
    val missedDays: Int = 0,                // past plan days left completely undone
    val isIrregular: Boolean = false,       // behind enough that the plan adapts
    val catchUpDailyTopics: Int = 0,        // adaptive per-day topic target
    // ── Plan-day streak ──
    val planDayStreak: Int = 0,             // consecutive completed plan days
    val bestPlanDayStreak: Int = 0
)

/**
 * Result of a one-tap "mark day complete": the topic keys that were newly
 * marked (for undo) plus structured reward info when the day was fully
 * completed (streak XP + milestone). The UI composes the translated message.
 */
data class PlanDayCompleteResult(
    val addedKeys: Set<String> = emptySet(),
    val completedDate: String? = null,      // yyyy-MM-dd when the day is now fully done
    val rewardXp: Int = 0,                  // XP earned for completing the day
    val rewardStreak: Int = 0,              // current plan-day streak
    val rewardMilestone: Boolean = false    // a streak milestone was hit
)

/** Structured XP for completing one plan day: base + optional streak-milestone bonus. */
data class PlanDayReward(
    val baseXp: Int = 20,
    val milestoneXp: Int = 0,
    val milestoneLabel: String? = null,     // Bengali label, shown only when a milestone is hit
    val milestoneDay: Int = 0               // the milestone tier hit: 7 / 30 / 60 / 100
)

/** Which streak hit the milestone — drives the celebration headline/labels. */
enum class MilestoneType {
    PLAN_DAY,          // consecutive completed plan days
    QUESTION_TARGET,   // consecutive days the daily question target was met
    XP_TASK            // an XP challenge milestone task was completed
}

/**
 * Shown as a full-screen celebration when a streak milestone (7/30/60/100 days)
 * is reached — drives the confetti overlay + XP breakdown. [milestoneDay] is the
 * tier itself (7/30/60/100), so the dialog headline always matches the label
 * even though milestones recur every N days.
 */
data class MilestoneCelebration(
    val type: MilestoneType = MilestoneType.PLAN_DAY,
    val milestoneDay: Int = 0,              // milestone tier: 7 / 30 / 60 / 100
    val baseXp: Int = 0,                    // base day XP
    val milestoneXp: Int = 0,               // milestone bonus XP
    val milestoneLabel: String = "",        // e.g. "৭ দিনের স্ট্রিক!"
    val bestStreak: Int = 0                 // longest streak ever reached
)

/**
 * Today's question-target progress — how many questions the user solved today
 * versus the plan's daily question target. [extra] is the extra-credit count
 * (questions solved beyond the target), surfaced as a "🚀 +N" badge next to the
 * plan's daily question counter, mirroring the topics adapter's extra reading.
 */
data class QuestionTargetProgress(
    val target: Int = 0,                    // today's plan-day question target
    val solved: Int = 0,                    // questions solved today (practiced + read)
    val practiced: Int = 0,                 // from finished exams today
    val read: Int = 0,                      // from Learning-mode question reading today
    val extra: Int = 0                      // max(0, solved - target)
)
