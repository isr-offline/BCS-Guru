package isr.offlineproject.bcsguru.model

data class SyllabusNode(
    val title: String,
    val isTopic: Boolean = false,
    val children: List<SyllabusNode>? = null
)

data class RecommendedTopic(
    val subject: String,
    val topicPath: List<String>,
    val completionPercentage: Int = 0,
    val priority: TopicPriority = TopicPriority.MEDIUM,
    val reason: RecommendationReason = RecommendationReason.DAILY_PLAN,
    val questionCount: Int = 0,
    val estimatedMinutes: Int = 0,
    val isCompleted: Boolean = false,
    // How this topic relates to today's plan (see TopicAdaptState). The adapter
    // sets this when it folds the user's actual reading into the daily list.
    val adaptState: TopicAdaptState = TopicAdaptState.PLANNED,
    // Carryover attribution: the plan day (yyyy-MM-dd) this topic was originally
    // scheduled on and how many calendar days overdue it is. 0 = owed since today.
    val owedFromDate: String? = null,
    val daysOverdue: Int = 0
)

/**
 * Result of the unread analyzer: a snapshot of everything still left to read
 * plus a concrete completion process (tips + ordered steps). The planner shows
 * it so "পড়া বাকি" is never a vague number — the user always sees the backlog
 * size, how far behind it is, and exactly what to do next.
 */
data class UnreadAnalysis(
    val totalUnreadTopics: Int = 0,        // unread leaf topics across the whole syllabus
    val todayUnreadTopics: Int = 0,        // today's plan topics still unread
    val carryoverTopics: Int = 0,          // owed from past plan days, still unread
    val carryoverDaysBehind: Int = 0,      // distinct past days with unread topics
    val backlogQuestions: Int = 0,         // questions inside the carryover topics
    val estimatedMinutes: Int = 0,         // estimated reading time for the backlog
    val weakUnreadSubjects: List<String> = emptyList(),  // low-accuracy subjects with unread topics
    val canCompleteToday: Boolean = false, // the whole backlog fits today's reading capacity
    val completionTips: List<String> = emptyList(),
    val processSteps: List<String> = emptyList()
)

/**
 * Advanced topics-adapter state — how a topic relates to today's plan given
 * how much the user actually read:
 *  - PLANNED:   today's scheduled topic (pending or just completed).
 *  - CARRYOVER: leftover from earlier days the user hasn't finished yet (less
 *               reading than planned) — rolled into today so it's never lost.
 *  - EXTRA:     read ahead of the plan (more reading than planned) — credited
 *               and shown so going the extra mile is visible.
 */
enum class TopicAdaptState(val label: String, val emoji: String) {
    PLANNED("পরিকল্পিত", "📋"),
    CARRYOVER("পড়া বাকি", "↩️"),
    EXTRA("আগে পড়া হয়েছে", "🚀")
}

enum class TopicPriority(val label: String, val emoji: String) {
    HIGH("উচ্চ", "🔴"),
    MEDIUM("মাঝারি", "🟡"),
    LOW("নিম্ন", "🟢")
}

enum class RecommendationReason(val label: String) {
    WEAK_AREA("দুর্বল এলাকা"),
    DAILY_PLAN("আজকের প্ল্যান"),
    REVISION("রিভিশন"),
    NEW_TOPIC("নতুন বিষয়"),
    SPACED_REPETITION("পুনরাবৃত্তি")
}

data class LearningContent(
    val topicPath: String,
    val theory: String,
    val examples: String? = null,
    val shortcuts: String? = null,
    val previousQuestions: String? = null
)

enum class Subject(val displayName: String) {
    BANGLA("বাংলা ভাষা ও সাহিত্য"),
    ENGLISH("English Language & Literature"),
    BANGLADESH("বাংলাদেশ বিষয়াবলী"),
    INTERNATIONAL("আন্তর্জাতিক বিষয়াবলী"),
    GEOGRAPHY("ভূগোল (বাংলাদেশ ও বিশ্ব), পরিবেশ ও দুর্যোগ ব্যবস্থাপনা"),
    GENERAL_SCIENCE("সাধারণ বিজ্ঞান"),
    ICT("কম্পিউটার ও তথ্যপ্রযুক্তি"),
    MATH("গাণিতিক যুক্তি"),
    MENTAL_ABILITY("মানসিক দক্ষতা"),
    ETHICS("নৈতিকতা, মূল্যবোধ ও সুশাসন");

    companion object {
        fun fromDisplayName(name: String): Subject? {
            return values().find { it.displayName == name }
        }
    }
}
