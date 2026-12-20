package isr.offlineproject.bcsguru.model

import androidx.compose.runtime.Stable

enum class TopicGroup(val labelBangla: String) {
    ALL("সব"),
    LANGUAGE_LITERATURE("ভাষা ও সাহিত্য"),
    GENERAL_KNOWLEDGE("সাধারণ জ্ঞান ও বিশ্ব"),
    MATH_SCIENCE("বিজ্ঞান ও গণিত")
}

enum class DopaminItemType(val displayName: String, val defaultEmoji: String) {
    BANGLA_GRAMMAR("বাংলা ব্যাকরণ", "📝"),
    ENGLISH_GRAMMAR("English Grammar", "📖"),
    AUTHOR("সাহিত্যিক পরিক্রমা", "✒️"),
    LITERARY_WORK("কাহিনি ও সাহিত্যকর্ম", "📚"),
    VOCABULARY("শব্দভাণ্ডার ও শব্দার্থ", "🔤"),
    HISTORY("ইতিহাস টাইমলাইন", "🏛️"),
    WAR_TREATY("যুদ্ধ, সংকট ও চুক্তি", "⚔️"),
    ORGANIZATION("আন্তর্জাতিক সংস্থা", "🌐"),
    EQUIPMENT("কৌশলগত সরঞ্জাম", "🛡️"),
    CONFUSED_TERM("বিভ্রান্তিমূলক তথ্য", "⚖️"),
    ACRONYM("পূর্ণরূপ (Acronyms)", "🏷️"),
    MATH_SHORTCUT("গণিত শর্টকাট", "🔢"),
    DID_YOU_KNOW("আপনি কি জানেন?", "💡")
}

/**
 * [Stable] is declared explicitly: the inferred stability analysis can't see
 * through [rawObject] (Any?), which would otherwise make every feed card
 * "unstable" and re-compose it on any recomposition of the feed list.
 * rawObject is only read in click handlers, never in composition, so the
 * annotation is safe.
 */
@Stable
data class DopaminPost(
    val id: String,
    val itemType: DopaminItemType,
    val group: TopicGroup,
    val sourceName: String,
    val sourceAvatarText: String,
    val themeColor: Long,
    val timeOrBadge: String,
    val categoryBadge: String,
    val title: String,
    val content: String,
    val highlightBoxTitle: String? = null,
    val highlightBoxContent: String? = null,
    val initialLikes: Int = 85,
    val rawObject: Any? = null
)
