package isr.offlineproject.bcsguru.utils

/**
 * Makes mixed Bangla-English text readable by the BUNDLED Bengali TTS models
 * (the in-app Coqui voice and the external sherpa engine APK — both use the
 * same `vits-coqui-bn-custom_female` model whose tokenizer contains ONLY 86
 * Bengali tokens: no Latin letters, no ASCII digits).
 *
 * Every Latin-script run is replaced with its Bengali pronunciation:
 *   1. a curated map of common terms/acronyms (BCS → বিসিএস, Google → গুগল…),
 *   2. letter-by-letter spelling for unknown ALL-CAPS acronyms (GDP → জিডিপি),
 *   3. a rule-based English→Bengali phoneme fallback for ordinary words
 *      ("computer" → কোমপুটার).
 * ASCII digits become Bengali digits (1971 → ১৯৭১), "&" → "এবং", "%" → "শতাংশ",
 * and unknown ASCII punctuation is dropped. Everything Bengali is left untouched.
 * Most entries transliterate as-spoken; a handful of very well-known
 * organizations use their standard full Bangla names (UN → জাতিসংঘ, EU →
 * ইউরোপীয় ইউনিয়ন), which is how Bengali speakers say them aloud.
 *
 * The output is only ever fed to a TTS engine (never shown), so simple
 * transliterations are fine as long as they SOUND right.
 *
 * Engines that handle mixed script natively — the device's default voice —
 * must NOT use this preprocessing.
 */
object MixedTextTts {

    private const val APOSTROPHE = 0x27
    // Compiled once — preprocessing runs per TTS chunk, often on the main thread.
    private val whitespaceCollapse = Regex("\\s+")

    /** True when [text] needs scanning (Latin letters, ASCII digits, or ASCII punctuation). */
    fun needsPreparation(text: String): Boolean {
        for (c in text) {
            val code = c.code
            if ((code in 0x41..0x5A) || (code in 0x61..0x7A) || (code in 0x30..0x39) ||
                c == '&' || c == '%' || c == '(' || c == ')' || c == ':' || c == ';' ||
                c == '"' || code == APOSTROPHE || c == '#' || c == '@' || c == '[' || c == ']' ||
                c == '{' || c == '}' || c == '`' || c == '_'
            ) return true
        }
        return false
    }

    /**
     * Converts [text] so the Coqui Bengali engine can read it: Latin runs →
     * Bengali transliteration, ASCII digits → Bengali digits, "&"/"%" →
     * "এবং"/"শতাংশ", unknown ASCII punctuation dropped. Pure Bangla input
     * passes through unchanged (modulo the &/%/punctuation normalization).
     */
    fun prepareForCoquiBengali(text: String): String {
        if (!needsPreparation(text)) return text
        val sb = StringBuilder(text.length + 16)
        var i = 0
        val n = text.length
        while (i < n) {
            val c = text[i]
            val code = c.code
            when {
                // Latin word run (letters + internal apostrophes/hyphens). A
                // hyphen/apostrophe is only consumed when a Latin letter
                // FOLLOWS it, so "UNESCO-র" (Bengali genitive suffix) keeps
                // the hyphen as plain punctuation instead of swallowing it.
                (code in 0x41..0x5A) || (code in 0x61..0x7A) -> {
                    val start = i
                    while (i < n) {
                        val k = text[i].code
                        val isLatin = (k in 0x41..0x5A) || (k in 0x61..0x7A)
                        if (isLatin) { i++; continue }
                        if ((k == APOSTROPHE || text[i] == '-') && i + 1 < n) {
                            val nk = text[i + 1].code
                            if ((nk in 0x41..0x5A) || (nk in 0x61..0x7A)) { i++; continue }
                        }
                        break
                    }
                    sb.append(transliterateRun(text.substring(start, i)))
                }
                // ASCII digit run (keeps internal . and , so "3.5" / "1,000" survive).
                // Scoped to ASCII codes — Bengali digits stay untouched.
                code in 0x30..0x39 -> {
                    val start = i
                    while (i < n) {
                        val k = text[i].code
                        if ((k in 0x30..0x39) || text[i] == '.' || text[i] == ',') { i++; continue }
                        break
                    }
                    sb.append(toBengaliDigits(text.substring(start, i)))
                }
                c == '&' -> { sb.append(" এবং "); i++ }
                c == '%' -> { sb.append(" শতাংশ "); i++ }
                // Unknown ASCII punctuation → drop (the model would render it as
                // silence anyway; removing it keeps the audio clean).
                c == '(' || c == ')' || c == ':' || c == ';' || c == '"' || code == APOSTROPHE ||
                    c == '#' || c == '@' || c == '[' || c == ']' || c == '{' || c == '}' ||
                    c == '`' || c == '_' -> i++
                else -> { sb.append(c); i++ }
            }
        }
        return sb.toString()
            .replace(whitespaceCollapse, " ")
            .trim()
    }

    // ── Curated term map ────────────────────────────────────────────────────
    // Common acronyms/words in BCS content with their standard Bangla forms.
    // Keys are lowercase. Words here are pronounced as they appear (no meaning
    // substitution) so the audio always matches the visible text.
    private val curatedTerms = mapOf(
        "bcs" to "বিসিএস", "gk" to "জিকে", "who" to "ডাব্লিউএইচও", "un" to "জাতিসংঘ",
        "unesco" to "ইউনেস্কো", "unicef" to "ইউনিসেফ", "nato" to "ন্যাটো",
        "asean" to "আসিয়ান", "saarc" to "সার্ক", "bimstec" to "বিমসটেক",
        "brics" to "ব্রিকস", "oic" to "ওআইসি", "eu" to "ইউরোপীয় ইউনিয়ন",
        "wto" to "ডাব্লিউটিও", "imf" to "আইএমএফ", "nasa" to "নাসা",
        "fifa" to "ফিফা", "uefa" to "উয়েফা", "icc" to "আইসিসি",
        "bbc" to "বিবিসি", "cnn" to "সিএনএন", "usa" to "ইউএসএ", "uk" to "ইউকে",
        "uae" to "ইউএই", "ngo" to "এনজিও", "gdp" to "জিডিপি", "fdi" to "এফডিআই",
        "atm" to "এটিএম", "sms" to "এসএমএস", "ai" to "এআই", "cpu" to "সিপিইউ",
        "ram" to "র্যাম", "rom" to "রম", "wifi" to "ওয়াইফাই", "wi fi" to "ওয়াইফাই",
        "internet" to "ইন্টারনেট", "google" to "গুগল", "facebook" to "ফেসবুক",
        "youtube" to "ইউটিউব", "whatsapp" to "হোয়াটসঅ্যাপ", "telegram" to "টেলিগ্রাম",
        "wikipedia" to "উইকিপিডিয়া", "android" to "অ্যান্ড্রয়েড", "iphone" to "আইফোন",
        "windows" to "উইন্ডোজ", "linux" to "লিনাক্স", "computer" to "কম্পিউটার",
        "laptop" to "ল্যাপটপ", "software" to "সফটওয়্যার", "hardware" to "হার্ডওয়্যার",
        "science" to "সায়েন্স", "biology" to "বায়োলজি", "physics" to "ফিজিক্স",
        "chemistry" to "কেমিস্ট্রি", "economics" to "ইকোনমিক্স", "geography" to "জিওগ্রাফি",
        "history" to "হিস্ট্রি", "democracy" to "ডেমোক্রেসি", "parliament" to "পার্লামেন্ট",
        "election" to "ইলেকশন", "government" to "গভর্নমেন্ট", "president" to "প্রেসিডেন্ট",
        "minister" to "মিনিস্টার", "university" to "ইউনিভার্সিটি", "college" to "কলেজ",
        "school" to "স্কুল", "police" to "পুলিশ", "army" to "আর্মি", "navy" to "নেভি",
        "air force" to "এয়ার ফোর্স", "bangladesh" to "বাংলাদেশ", "dhaka" to "ঢাকা",
        "bengal" to "বাংলা", "asia" to "এশিয়া", "europe" to "ইউরোপ", "america" to "আমেরিকা",
        "india" to "ভারত", "pakistan" to "পাকিস্তান", "china" to "চীন", "japan" to "জাপান",
        "russia" to "রাশিয়া", "london" to "লন্ডন", "washington" to "ওয়াশিংটন",
        "english" to "ইংরেজি", "sanskrit" to "সংস্কৃত", "arabic" to "আরবি",
        "bengali" to "বাংলা", "urdu" to "উর্দু", "islam" to "ইসলাম",
        "world" to "ওয়ার্ল্ড", "national" to "ন্যাশনাল", "international" to "ইন্টারন্যাশনাল",
        "united nations" to "জাতিসংঘ", "security council" to "সিকিউরিটি কাউন্সিল",
        "new delhi" to "নয়াদিল্লি", "kolkata" to "কলকাতা", "mumbai" to "মুম্বাই",
        "canada" to "কানাডা", "australia" to "অস্ট্রেলিয়া",
        "france" to "ফ্রান্স", "germany" to "জার্মানি", "italy" to "ইতালি",
        "spain" to "স্পেন", "portugal" to "পর্তুগাল", "greece" to "গ্রিস",
        "turkey" to "তুরস্ক", "iran" to "ইরান", "iraq" to "ইরাক",
        "egypt" to "মিশর", "south africa" to "দক্ষিণ আফ্রিকা", "nigeria" to "নাইজেরিয়া",
        "kenya" to "কেনিয়া", "brazil" to "ব্রাজিল", "mexico" to "মেক্সিকো",
        "argentina" to "আর্জেন্টিনা", "norway" to "নরওয়ে", "sweden" to "সুইডেন",
        "finland" to "ফিনল্যান্ড", "denmark" to "ডেনমার্ক", "netherlands" to "নেদারল্যান্ডস",
        "switzerland" to "সুইজারল্যান্ড", "austria" to "অস্ট্রিয়া", "poland" to "পোল্যান্ড",
        "ukraine" to "ইউক্রেন", "myanmar" to "মিয়ানমার", "thailand" to "থাইল্যান্ড",
        "vietnam" to "ভিয়েতনাম", "indonesia" to "ইন্দোনেশিয়া", "malaysia" to "মালয়েশিয়া",
        "singapore" to "সিঙ্গাপুর", "philippines" to "ফিলিপাইন", "nepal" to "নেপাল",
        "bhutan" to "ভুটান", "sri lanka" to "শ্রীলঙ্কা", "maldives" to "মালদ্বীপ",
        "afghanistan" to "আফগানিস্তান", "somalia" to "সোমালিয়া", "syria" to "সিরিয়া",
        "lebanon" to "লেবানন", "jordan" to "জর্ডান", "israel" to "ইসরায়েল",
        "palestine" to "ফিলিস্তিন", "saudi arabia" to "সৌদি আরব", "qatar" to "কাতার",
        "kuwait" to "কুয়েত", "oman" to "ওমান", "bahrain" to "বাহরাইন",
        "yemen" to "ইয়েমেন", "tunisia" to "তিউনিসিয়া", "morocco" to "মরক্কো",
        "algeria" to "আলজেরিয়া", "libya" to "লিবিয়া", "sudan" to "সুদান",
        "ethiopia" to "ইথিওপিয়া", "tanzania" to "তানজানিয়া", "ghana" to "ঘানা",
        "senegal" to "সেনেগাল", "congo" to "কঙ্গো", "angola" to "অ্যাঙ্গোলা",
        "mozambique" to "মোজাম্বিক", "zimbabwe" to "জিম্বাবুয়ে", "zambia" to "জাম্বিয়া",
        "uganda" to "উগান্ডা", "rwanda" to "রুয়ান্ডা", "cambodia" to "কম্বোডিয়া",
        "laos" to "লাওস", "mongolia" to "মঙ্গোলিয়া", "korea" to "কোরিয়া",
        "taiwan" to "তাইওয়ান", "hong kong" to "হংকং", "cuba" to "কিউবা",
        "chile" to "চিলি", "peru" to "পেরু", "colombia" to "কলম্বিয়া",
        "venezuela" to "ভেনেজুয়েলা", "bolivia" to "বলিভিয়া", "ecuador" to "ইকুয়েডর",
        "panama" to "পানামা", "jamaica" to "জ্যামাইকা", "new zealand" to "নিউজিল্যান্ড",
        "iceland" to "আইসল্যান্ড", "ireland" to "আয়ারল্যান্ড", "scotland" to "স্কটল্যান্ড",
        "england" to "ইংল্যান্ড", "britain" to "ব্রিটেন", "victoria" to "ভিক্টোরিয়া",
        "queen" to "কুইন", "king" to "কিং", "emperor" to "সম্রাট", "sultan" to "সুলতান",
        "caliph" to "খলিফা", "mahmud" to "মাহমুদ", "babur" to "বাবর", "akbar" to "আকবর",
        "jahangir" to "জাহাঙ্গীর", "shah jahan" to "শাহজাহান", "aurangzeb" to "আওরঙ্গজেব",
        "taj mahal" to "তাজমহল", "buddha" to "বুদ্ধ", "muhammad" to "মুহাম্মদ",
        "allah" to "আল্লাহ", "quran" to "কুরআন", "hadith" to "হাদিস", "ramadan" to "রমজান",
        "hajj" to "হজ", "umrah" to "উমরা", "zakah" to "জাকাত", "salah" to "সালাত",
        "protein" to "প্রোটিন", "vitamin" to "ভিটামিন", "carbohydrate" to "কার্বোহাইড্রেট",
        "oxygen" to "অক্সিজেন", "hydrogen" to "হাইড্রোজেন", "nitrogen" to "নাইট্রোজেন",
        "carbon" to "কার্বন", "dioxide" to "ডাই অক্সাইড", "ozone" to "ওজোন",
        "chlorophyll" to "ক্লোরোফিল", "chromosome" to "ক্রোমোজোম", "dna" to "ডিএনএ",
        "rna" to "আরএনএ", "virus" to "ভাইরাস", "bacteria" to "ব্যাকটেরিয়া",
        "cell" to "সেল", "gene" to "জিন", "planet" to "প্ল্যানেট", "satellite" to "স্যাটেলাইট",
        "comet" to "কমেট", "asteroid" to "অ্যাস্টেরয়েড", "galaxy" to "গ্যালাক্সি",
        "solar" to "সোলার", "climate" to "ক্লাইমেট", "tsunami" to "সুনামি",
        "cyclone" to "সাইক্লোন", "hurricane" to "হারিকেন", "tornado" to "টর্নেডো",
        "volcano" to "ভলকানো", "earthquake" to "আর্থকোয়েক", "flood" to "ফ্লাড",
        "drought" to "ড্রাউট", "website" to "ওয়েবসাইট",
        "email" to "ইমেইল", "password" to "পাসওয়ার্ড", "username" to "ইউজারনেম",
        "database" to "ডেটাবেজ", "server" to "সার্ভার", "browser" to "ব্রাউজার",
        "twitter" to "টুইটার",
        "instagram" to "ইনস্টাগ্রাম", "linkedin" to "লিংকডইন",
        "viber" to "ভাইবার", "imo" to "আইএমও", "skype" to "স্কাইপ", "zoom" to "জুম",
        "meeting" to "মিটিং", "office" to "অফিস", "excel" to "এক্সেল", "powerpoint" to "পাওয়ারপয়েন্ট",
        "word" to "ওয়ার্ড", "pdf" to "পিডিএফ", "ios" to "আইওএস",
        "microsoft" to "মাইক্রোসফট", "apple" to "অ্যাপল",
        "samsung" to "স্যামসাং", "xiaomi" to "জিয়াওমি", "huawei" to "হুয়াওয়ে",
        "sony" to "সনি", "nokia" to "নোকিয়া", "tesla" to "টেসলা", "spacex" to "স্পেসএক্স",
        // Math / set-theory terms common in BCS explanations.
        "roster" to "রোস্টার", "builder" to "বিল্ডার", "venn" to "ভেন", "diagram" to "ডায়াগ্রাম",
        "set" to "সেট", "sets" to "সেট", "subset" to "সাবসেট", "superset" to "সুপারসেট",
        "natural" to "ন্যাচারাল", "real" to "রিয়েল", "numbers" to "নাম্বারস",
        "number" to "নাম্বার", "method" to "মেথড", "theory" to "থিওরি", "common" to "কমন",
        "difference" to "ডিফারেন্স", "universal" to "ইউনিভার্সাল", "interval" to "ইন্টারভাল",
        "power" to "পাওয়ার", "law" to "লাও", "open" to "ওপেন", "closed" to "ক্লোজড",
        "delta" to "ডেল্টা", "empty" to "এম্পটি", "george" to "জর্জ", "cantor" to "ক্যান্টর",
        "math" to "ম্যাথ", "mark" to "মার্ক", "marks" to "মার্কস", "exam" to "এক্সাম",
        "question" to "কোয়েশ্চেন", "answer" to "আনসার", "year" to "ইয়ার",
        "cm" to "সেন্টিমিটার", "km" to "কিলোমিটার", "kg" to "কিলোগ্রাম", "gm" to "গ্রাম",
        "ml" to "মিলিলিটার", "sq" to "বর্গ", "etc" to "ইত্যাদি", "ie" to "অর্থাৎ", "eg" to "যেমন",
        "vs" to "বনাম", "no" to "নম্বর", "nr" to "নম্বর", "jan" to "জানুয়ারি",
        "feb" to "ফেব্রুয়ারি", "mar" to "মার্চ", "apr" to "এপ্রিল", "jun" to "জুন",
        "jul" to "জুলাই", "aug" to "আগস্ট", "sep" to "সেপ্টেম্বর", "oct" to "অক্টোবর",
        "nov" to "নভেম্বর", "dec" to "ডিসেম্বর"
    )

    private fun transliterateRun(run: String): String {
        if (run.isBlank()) return run
        val clean = run.replace("'", "")
        val original = clean.trim()
        if (original.isEmpty()) return ""
        val word = original.lowercase()
        // Hyphenated words ("state-of-the-art", "e-mail"): handle each part.
        if (original.contains('-')) {
            return original.split('-').joinToString(" ") { transliterateRun(it) }
        }
        curatedTerms[word]?.let { return it }
        // Unknown ALL-CAPS acronym (e.g. "GDP", "WTO") → spell the letters.
        // The check MUST use the original casing (word is already lowercased)
        // and a locale-independent uppercase (Turkish 'i' → 'İ' would break it).
        if (original == original.uppercase(java.util.Locale.ROOT) &&
            original.length in 2..6 && original.all { it.isLetter() }
        ) {
            return spellAcronym(original)
        }
        // Ordinary word (Google-like names fall through here too).
        return transliteratePhonetic(word)
    }

    /** Bengali letter names for each English letter — how Bangladeshis spell acronyms. */
    private val letterNames = mapOf(
        'a' to "এ", 'b' to "বি", 'c' to "সি", 'd' to "ডি", 'e' to "ই",
        'f' to "এফ", 'g' to "জি", 'h' to "এইচ", 'i' to "আই", 'j' to "জে",
        'k' to "কে", 'l' to "এল", 'm' to "এম", 'n' to "এন", 'o' to "ও",
        'p' to "পি", 'q' to "কিউ", 'r' to "আর", 's' to "এস", 't' to "টি",
        'u' to "ইউ", 'v' to "ভি", 'w' to "ডাব্লিউ", 'x' to "এক্স", 'y' to "ওয়াই",
        'z' to "জেড"
    )

    private fun spellAcronym(word: String): String = buildString {
        for (c in word) letterNames[c.lowercaseChar()]?.let { append(it) }
    }

    // ── Rule-based English→Bengali phonemes ─────────────────────────────────
    // Longest matches first. Vowel digraphs map to Bengali VOWEL MARKS (ি ু ে ো)
    // so they attach to the previous consonant exactly like spoken Bengali.

    private val digraphRules = listOf(
        "ation" to "েশন", "ition" to "িশন",
        "tion" to "শন", "ssion" to "শন", "sion" to "শন",
        "ture" to "চার", "cious" to "শাস", "tious" to "শাস",
        "cial" to "শিয়াল", "tial" to "শিয়াল",
        "ious" to "ইয়াস", "eous" to "ইয়াস",
        "ough" to "আফ", "augh" to "অফ", "eigh" to "েই",
        "ch" to "চ", "sh" to "শ", "th" to "থ", "ph" to "ফ",
        "gh" to "ঘ", "kh" to "খ", "bh" to "ভ", "dh" to "ধ", "jh" to "ঝ",
        "ck" to "ক", "qu" to "কু", "ng" to "ঙ", "wr" to "র", "kn" to "ন",
        "oo" to "ু", "ee" to "ি", "ea" to "ি", "ai" to "ে", "ay" to "ে",
        "oi" to "োই", "oy" to "োই", "ou" to "াউ", "ow" to "ো", "au" to "অ",
        "ie" to "ি", "igh" to "াই", "ei" to "ে", "eu" to "ইউ", "ui" to "ুই",
        "oa" to "ো", "ue" to "ু", "ey" to "ে", "ia" to "িয়া", "io" to "িও",
        "ua" to "ুয়া", "ar" to "ার", "er" to "ের", "ir" to "ির", "or" to "োর", "ur" to "ুর"
    )

    private val consonantMap = mapOf(
        'b' to "ব", 'c' to "ক", 'd' to "ড", 'f' to "ফ", 'g' to "গ",
        'h' to "হ", 'j' to "জ", 'k' to "ক", 'l' to "ল", 'm' to "ম",
        'n' to "ন", 'p' to "প", 'q' to "ক", 'r' to "র", 's' to "স",
        't' to "ট", 'v' to "ভ", 'w' to "ওয়", 'x' to "ক্স", 'y' to "য়",
        'z' to "জ"
    )

    /** Emits a vowel as a dependent mark after a consonant, independent otherwise. */
    private fun vowelFor(c: Char, afterConsonant: Boolean): String = when (c) {
        'a' -> if (afterConsonant) "া" else "আ"
        'e' -> if (afterConsonant) "ে" else "এ"
        'i' -> if (afterConsonant) "ি" else "ই"
        'o' -> if (afterConsonant) "ো" else "ও"
        'u' -> if (afterConsonant) "ু" else "উ"
        else -> ""
    }

    private fun endsConsonantish(s: String): Boolean {
        if (s.isEmpty()) return false
        val last = s.last()
        return last !in "া ি ী ু ূ ে ৈ ো ৌ"
    }

    private fun transliteratePhonetic(word: String): String {
        val sb = StringBuilder()
        var i = 0
        val n = word.length
        var afterConsonant = false
        while (i < n) {
            val c = word[i]
            // Word-final vowel overrides (English schwa endings: teacher,
            // computer). A dependent mark reads more naturally after a
            // consonant (টিচার, not টিচআর) — identical pronunciation.
            if (i == n - 2 && word[i + 1] == 'r') {
                when (c) {
                    'e', 'a', 'u' -> { sb.append(if (afterConsonant) "ার" else "আর"); afterConsonant = true; i += 2; continue }
                    'o' -> { sb.append(if (afterConsonant) "োর" else "অর"); afterConsonant = true; i += 2; continue }
                }
            }
            if (i == n - 1 && c == 'e' && n > 2) { i++; continue } // silent final e
            if (i == n - 1 && c == 'y') { sb.append("ি"); afterConsonant = false; i++; continue }

            // Longest digraph match first.
            var matched = false
            for ((pat, repl) in digraphRules) {
                if (word.startsWith(pat, i)) {
                    // A vowel mark (ি ু ে ো…) has no base letter at the very start
                    // of the word — promote it to its independent vowel ("east"
                    // → ইস্ট, not a floating mark + স্ট).
                    var out = repl
                    if (sb.isEmpty() && out.isNotEmpty() && out[0] in "া ি ী ু ূ ে ৈ ো ৌ") {
                        val base = when (out[0]) {
                            'া' -> "আ"; 'ি' -> "ই"; 'ী' -> "ঈ"; 'ু' -> "উ"; 'ূ' -> "ঊ"
                            'ে' -> "এ"; 'ৈ' -> "ঐ"; 'ো' -> "ও"; 'ৌ' -> "ঔ"
                            else -> ""
                        }
                        out = base + out.drop(1)
                    }
                    sb.append(out)
                    afterConsonant = endsConsonantish(out)
                    i += pat.length
                    matched = true
                    break
                }
            }
            if (matched) continue

            when {
                c in "aeiou" -> {
                    sb.append(vowelFor(c, afterConsonant))
                    afterConsonant = false
                    i++
                }
                c.isLetter() -> {
                    val repl = consonantMap[c] ?: ""
                    if (repl.isNotEmpty()) {
                        sb.append(repl)
                        afterConsonant = endsConsonantish(repl)
                    }
                    // Double consonants collapse to one ("battery" → ব্যাটারি).
                    if (i + 1 < n && word[i + 1] == c) i++
                    i++
                }
                else -> i++ // stray punctuation inside a run
            }
        }
        return sb.toString()
    }

    private fun toBengaliDigits(input: String): String = buildString {
        for (c in input) {
            when (c) {
                '0' -> append('০'); '1' -> append('১'); '2' -> append('২'); '3' -> append('৩')
                '4' -> append('৪'); '5' -> append('৫'); '6' -> append('৬'); '7' -> append('৭')
                '8' -> append('৮'); '9' -> append('৯')
                else -> append(c)
            }
        }
    }
}
