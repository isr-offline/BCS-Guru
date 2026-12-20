package isr.offlineproject.bcsguru.model

data class DailyDose(
    val id: String,
    val type: DoseType,
    val title: String,
    val content: String,
    val subContent: String? = null,
    val explanation: String? = null,
    val category: String? = null
)


enum class DoseType {
    VOCABULARY,
    SPELLING,
    QUOTATION,
    GROUP_VERB,
    GRAMMAR_RULE,
    FACT_BANGLA,
    FACT_ENGLISH,
    FACT_GK,
    MATH_TIP,
    FACT_SCIENCE,
    FACT_COMPUTER,
    FACT_GEOGRAPHY,
    FACT_ETHICS,
    FACT_MENTAL_ABILITY,
    CORRECT_SENTENCE_EN,
    CORRECT_SENTENCE_BN,
    TRANSLATION,
    TIP;

    fun getDisplayName(): String {
        return when (this) {
            SPELLING -> "সঠিক বানান"
            VOCABULARY -> "Daily Vocabulary"
            TIP -> "প্রস্তুতি টিপস"
            QUOTATION -> "আজকের উক্তি"
            GROUP_VERB -> "Group Verb"
            GRAMMAR_RULE -> "Grammar Rule"
            FACT_BANGLA -> "বাংলা সাহিত্য তথ্য"
            FACT_ENGLISH -> "English Lit. Fact"
            FACT_GK -> "সাধারণ জ্ঞান তথ্য"
            MATH_TIP -> "গণিত শর্টকাট"
            FACT_SCIENCE -> "বিজ্ঞান তথ্য"
            FACT_COMPUTER -> "কম্পিউটার ও আইটি"
            FACT_GEOGRAPHY -> "ভূগোল ও পরিবেশ"
            FACT_ETHICS -> "নৈতিকতা ও সুশাসন"
            FACT_MENTAL_ABILITY -> "মানসিক দক্ষতা"
            CORRECT_SENTENCE_EN -> "Correct Sentence (EN)"
            CORRECT_SENTENCE_BN -> "সঠিক বাক্য (BN)"
            TRANSLATION -> "অনুবাদ (BN to EN)"
        }
    }

    fun getCategory(): String {
        return when (this) {
            VOCABULARY, SPELLING, QUOTATION, GROUP_VERB, GRAMMAR_RULE, CORRECT_SENTENCE_EN -> "English Language & Literature"
            FACT_BANGLA, CORRECT_SENTENCE_BN -> "বাংলা ভাষা ও সাহিত্য"
            FACT_ENGLISH -> "English Language & Literature" 
            FACT_GK -> "আন্তর্জাতিক বিষয়াবলী"
            MATH_TIP -> "গাণিতিক যুক্তি"
            FACT_SCIENCE -> "সাধারণ বিজ্ঞান"
            FACT_COMPUTER -> "কম্পিউটার ও তথ্যপ্রযুক্তি"
            FACT_GEOGRAPHY -> "ভূগোল (বাংলাদেশ ও বিশ্ব), পরিবেশ ও দুর্যোগ ব্যবস্থাপনা"
            FACT_ETHICS -> "নৈতিকতা, মূল্যবোধ ও সুশাসন"
            FACT_MENTAL_ABILITY -> "মানসিক দক্ষতা"
            TRANSLATION -> "English Language & Literature"
            TIP -> "Others"
        }
    }
}

