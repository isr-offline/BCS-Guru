package isr.offlineproject.bcsguru.service

import isr.offlineproject.bcsguru.model.QuizResult
import java.text.SimpleDateFormat
import java.util.*

/**
 * CalendarInsightProvider — analyzes exam history to generate personalized,
 * context-aware notification messages based on the user's actual study patterns.
 *
 * Generates three types of insights:
 *  1. INACTIVITY: "আপনি ২ সপ্তাহ ধরে পড়তে বসেননি!"
 *  2. LAST_SESSION: "গত শুক্রবার আপনি ৪০০টি প্রশ্ন সমাধান করেছিলেন!"
 *  3. SUBJECT_SUGGESTION: "আজকে আপনার বাংলা পড়ার কথা ছিল। শুরু করুন!"
 *
 * All analysis is local — reads from results.json, no network calls.
 */
object CalendarInsightProvider {

    data class CalendarInsight(
        val title: String,
        val body: String,
        val insightType: InsightType
    )

    enum class InsightType { INACTIVITY, LAST_SESSION, SUBJECT_SUGGESTION }

    private val dayNames = listOf("রবিবার", "সোমবার", "মঙ্গলবার", "বুধবার", "বৃহস্পতিবার", "শুক্রবার", "শনিবার")
    private val shortDayNames = listOf("রবি", "সোম", "মঙ্গল", "বুধ", "বৃহঃ", "শুক্র", "শনি")
    private val bengaliMonths = listOf("জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন", "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর")
    private val subjectEmojis = mapOf(
        "বাংলা" to "📖",
        "ইংরেজি" to "📗",
        "English" to "📗",
        "বাংলাদেশ" to "🇧🇩",
        "আন্তর্জাতিক" to "🌍",
        "বিজ্ঞান" to "🔬",
        "গাণিতিক" to "🔢",
        "কম্পিউটার" to "💻",
        "ভূগোল" to "🌏",
        "মানসিক" to "🧠",
        "নৈতিকতা" to "⚖️"
    )

    // NOTE: result.date is stored as "yyyy-MM-dd HH:mm" (see QuestionViewModel.kt ~line 2094)
    private val sdfDateTime = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
    private val sdfDateOnly = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    /**
     * Generate a calendar insight based on the user's exam history.
     * Returns null if there's not enough data to generate a meaningful insight.
     *
     * @param results All quiz results sorted by date (newest first)
     * @return A CalendarInsight with title and body, or null
     */
    fun generateInsight(results: List<QuizResult>): CalendarInsight? {
        if (results.isEmpty()) return null

        val today = Calendar.getInstance()
        val todayStr = sdfDateOnly.format(today.time)

        // ── Parse all results into dateKey -> summary ──
        data class DaySummary(
            val dateKey: String,
            val totalQuestions: Int,
            val subjects: Map<String, Int>,
            val results: List<QuizResult>
        )

        val daySummaries = mutableMapOf<String, MutableList<QuizResult>>()
        for (result in results) {
            try {
                val parsed = sdfDateTime.parse(result.date) ?: continue
                val key = sdfDateOnly.format(parsed)
                daySummaries.getOrPut(key) { mutableListOf() }.add(result)
            } catch (_: Exception) { }
        }

        val sortedDays = daySummaries.entries
            .map { (key, entries) ->
                DaySummary(
                    dateKey = key,
                    totalQuestions = entries.sumOf { it.total },
                    subjects = entries.groupBy { it.subject }
                        .mapValues { (_, e) -> e.sumOf { it.total } },
                    results = entries
                )
            }
            .sortedByDescending { it.dateKey }

        if (sortedDays.isEmpty()) return null

        // ── 1. Check inactivity (2+ weeks) ──
        val mostRecentDay = sortedDays.first()
        val daysSinceLastStudy = try {
            val lastDate = sdfDateOnly.parse(mostRecentDay.dateKey) ?: today.time
            ((today.timeInMillis - lastDate.time) / (24 * 60 * 60 * 1000)).toInt()
        } catch (_: Exception) { 0 }

        if (daysSinceLastStudy >= 14) {
            val weeks = daysSinceLastStudy / 7
            val emoji = if (weeks >= 4) "😱" else if (weeks >= 3) "😰" else "😟"
            val title = "আপনি পড়তে বসেননি $emoji"
            val body = "গত ${weeks} সপ্তাহ ধরে আপনি পড়াশোনা করেননি! " +
                    "শেষবার পড়েছিলেন ${formatDate(mostRecentDay.dateKey)} তারিখে, " +
                    "${mostRecentDay.totalQuestions}টি প্রশ্ন সমাধান করেছিলেন। " +
                    "আজ থেকে শুরু করুন, এখনই সময়!"
            return CalendarInsight(title, body, InsightType.INACTIVITY)
        }

        // ── 2. Last session details (for recent study: within 1-7 days) ──
        if (daysSinceLastStudy in 1..7) {
            val dayOfWeek = try {
                val cal = Calendar.getInstance().apply {
                    time = sdfDateOnly.parse(mostRecentDay.dateKey) ?: return@apply
                }
                cal.get(Calendar.DAY_OF_WEEK) - 1
            } catch (_: Exception) { -1 }

            val dayName = if (dayOfWeek in dayNames.indices) dayNames[dayOfWeek] else "ওই দিন"
            val emoji = when {
                mostRecentDay.totalQuestions >= 100 -> "🔥"
                mostRecentDay.totalQuestions >= 50 -> "💪"
                else -> "📚"
            }

            // Find the most practiced subject
            val topSubject = mostRecentDay.subjects.maxByOrNull { it.value }
            val subjectInfo = if (topSubject != null) {
                val subjEmoji = subjectEmojis.entries.firstOrNull { (key, _) ->
                    topSubject.key.contains(key, ignoreCase = true)
                }?.value ?: "📖"
                "\nবেশি করেছেন $subjEmoji ${topSubject.key} — ${topSubject.value}টি প্রশ্ন"
            } else ""

            val title = "$dayName-এর পড়ার রেকর্ড $emoji"
            val body = "গত $dayName আপনি মোট ${mostRecentDay.totalQuestions}টি প্রশ্ন সমাধান করেছিলেন!$subjectInfo\n\n" +
                    "আজকে কী পড়বেন? শুরু করে দিন!"
            return CalendarInsight(title, body, InsightType.LAST_SESSION)
        }

        // ── 3. Suggest a subject based on history patterns ──
        // Find subjects that were studied least recently or least frequently
        val subjectLastStudied = mutableMapOf<String, Pair<String, Int>>() // subject -> (dateKey, count)
        for (day in sortedDays) {
            for ((subject, count) in day.subjects) {
                if (subject !in subjectLastStudied) {
                    subjectLastStudied[subject] = day.dateKey to count
                }
            }
        }

        // Find the subject not studied for the longest time
        val weakestEntry = subjectLastStudied.minByOrNull { (_, pair) ->
            try {
                val date = sdfDateOnly.parse(pair.first) ?: Date(0)
                date.time
            } catch (_: Exception) { 0L }
        }

        if (weakestEntry != null) {
            val subject = weakestEntry.key
            val lastDate = weakestEntry.value.first
            val lastCount = weakestEntry.value.second
            val subjEmoji = subjectEmojis.entries.firstOrNull { (key, _) ->
                subject.contains(key, ignoreCase = true)
            }?.value ?: "📖"

            val daysSince = try {
                val parsed = sdfDateOnly.parse(lastDate) ?: today.time
                ((today.timeInMillis - parsed.time) / (24 * 60 * 60 * 1000)).toInt()
            } catch (_: Exception) { 0 }

            val timeContext = when {
                daysSince >= 7 -> "আপনি ${daysSince / 7} সপ্তাহ ধরে"
                daysSince >= 2 -> "আপনি $daysSince দিন ধরে"
                else -> "আজকের আগের দিন"
            }

            val title = "$subjEmoji ${subject} পড়ার সময়!"
            val body = "$timeContext ${subject} পড়েননি। শেষবার ${lastCount}টি প্রশ্ন করেছিলেন — এবার আরও বেশি করুন!\n\n" +
                    "সিলেবাসে ক্লিক করে ${subject} থেকে ১০টি প্রশ্নের উত্তর দিন 🎯"
            return CalendarInsight(title, body, InsightType.SUBJECT_SUGGESTION)
        }

        // ── 4. Default: user studied today — give encouragement ──
        if (mostRecentDay.dateKey == todayStr) {
            val total = mostRecentDay.totalQuestions
            val title = "আজকের অগ্রগতি 🎯"
            val body =            "আজ আপনি ${total}টি প্রশ্ন সমাধান করেছেন! দারুণ গতি।\n\n" +
                    "আরও ১০টি করে নিন, রেকর্ড ভাঙুন! 🚀"
            return CalendarInsight(title, body, InsightType.LAST_SESSION)
        }

        return null
    }

    /**
     * Format a date string (yyyy-MM-dd) to a readable Bengali format.
     */
    private fun formatDate(dateKey: String): String {
        return try {
            val parsed = sdfDateOnly.parse(dateKey) ?: return dateKey
            val cal = Calendar.getInstance().apply { time = parsed }
            val day = cal.get(Calendar.DAY_OF_MONTH)
            val month = bengaliMonths.getOrElse(cal.get(Calendar.MONTH)) { "" }
            "$day $month"
        } catch (_: Exception) { dateKey }
    }

    /**
     * Get the Bengali day name from today's date.
     */
    fun getTodayDayName(): String {
        val cal = Calendar.getInstance()
        return dayNames.getOrElse(cal.get(Calendar.DAY_OF_WEEK) - 1) { "" }
    }
}
