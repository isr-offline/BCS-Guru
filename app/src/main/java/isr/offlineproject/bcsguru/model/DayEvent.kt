package isr.offlineproject.bcsguru.model

/**
 * One dated entry in the "আজকের ইতিহাস / আজ বিশ্ব ___ দিবস" database
 * (asset: `day_events.json`, keyed by [monthDay] in "MM-dd" form).
 *
 * [history] is the "ইতিহাসের এই দিনে" list — each item is a (Bengali) year
 * plus a short factual description. [dibosh] is the "আজ বিশ্ব ___ দিবস" list
 * (may be empty when the day has no notable observance).
 */
data class DayEvent(
    val monthDay: String,
    val banglaDate: String,
    val history: List<DayEventHistoryItem> = emptyList(),
    val dibosh: List<String> = emptyList()
)

data class DayEventHistoryItem(
    val year: String = "",
    val text: String = ""
)
