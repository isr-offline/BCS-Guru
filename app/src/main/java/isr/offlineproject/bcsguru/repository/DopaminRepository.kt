package isr.offlineproject.bcsguru.repository

import android.content.Context
import isr.offlineproject.bcsguru.data.*
import isr.offlineproject.bcsguru.model.*
import kotlin.random.Random

object DopaminRepository {

    @Volatile
    private var cachedFeed: List<DopaminPost>? = null

    // Session state preserved across screen transitions
    var activeGroup: TopicGroup = TopicGroup.ALL
    var activeDisplayedPosts: List<DopaminPost> = emptyList()
    var activeAllFilteredPosts: List<DopaminPost> = emptyList()
    val likedPosts = mutableMapOf<String, Boolean>()
    val likeCounts = mutableMapOf<String, Int>()
    val savedPosts = mutableMapOf<String, Boolean>()
    val expandedPosts = mutableMapOf<String, Boolean>()

    /**
     * Loads and builds the blended feed of all knowledge items.
     */
    fun getAllPosts(context: Context, forceRefresh: Boolean = false): List<DopaminPost> {
        if (!forceRefresh) {
            cachedFeed?.let { return it }
        }

        val list = mutableListOf<DopaminPost>()

        // ── Group A: Language & Literature ──
        try {
            AuthorStore.getAuthors(context).forEach { author ->
                val worksSnippet = author.works.take(3).joinToString(", ") { "${it.name} (${it.type})" }
                val extra = if (author.achievement.isNotBlank()) "\n★ ${author.achievement}" else ""
                list.add(
                    DopaminPost(
                        id = "dop_author_${author.id}",
                        itemType = DopaminItemType.AUTHOR,
                        group = TopicGroup.LANGUAGE_LITERATURE,
                        sourceName = "সাহিত্যিক পরিক্রমা",
                        sourceAvatarText = "✒️",
                        themeColor = author.color,
                        timeOrBadge = author.period.ifBlank { "বিসিএস সাহিত্য" },
                        categoryBadge = "সাহিত্যিক",
                        title = author.name,
                        content = author.description,
                        highlightBoxTitle = if (worksSnippet.isNotBlank()) "উল্লেখযোগ্য রচনাবলী ও অর্জন" else null,
                        highlightBoxContent = if (worksSnippet.isNotBlank()) "$worksSnippet$extra" else null,
                        initialLikes = 130 + Random.nextInt(180),
                        rawObject = author
                    )
                )
            }
        } catch (_: Exception) {}

        try {
            LiteraryWorksStore.getLiteraryWorks(context).forEach { work ->
                val chars = work.characters.take(3).joinToString(", ")
                val themes = if (work.themeAndTone.isNotBlank()) "\nমূল সুর ও ভাব: ${work.themeAndTone}" else ""
                val highlight = if (chars.isNotBlank()) "চরিত্র: $chars$themes" else if (themes.isNotBlank()) themes.trim() else null
                list.add(
                    DopaminPost(
                        id = "dop_work_${work.id}",
                        itemType = DopaminItemType.LITERARY_WORK,
                        group = TopicGroup.LANGUAGE_LITERATURE,
                        sourceName = "কাহিনি ও সাহিত্যকর্ম",
                        sourceAvatarText = "📚",
                        themeColor = 0xFF6366F1,
                        timeOrBadge = "${work.author} • ${work.genre}",
                        categoryBadge = "সাহিত্যকর্ম",
                        title = work.title,
                        content = work.summary,
                        highlightBoxTitle = if (highlight != null) "চরিত্র ও মূল ভাব" else null,
                        highlightBoxContent = highlight,
                        initialLikes = 95 + Random.nextInt(120),
                        rawObject = work
                    )
                )
            }
        } catch (_: Exception) {}

        try {
            BanglaGrammarStore.getRules(context).forEach { rule ->
                val ex = rule.examples.take(3).joinToString("\n") { "• $it" }
                val tech = if (rule.technique.isNotBlank()) "টেকনিক: ${rule.technique}\n\n" else ""
                val highlight = if (ex.isNotBlank() || tech.isNotBlank()) "$tech$ex".trim() else null
                list.add(
                    DopaminPost(
                        id = "dop_bgram_${rule.id}",
                        itemType = DopaminItemType.BANGLA_GRAMMAR,
                        group = TopicGroup.LANGUAGE_LITERATURE,
                        sourceName = "বাংলা ব্যাকরণ",
                        sourceAvatarText = "📝",
                        themeColor = rule.color,
                        timeOrBadge = "ব্যাকরণ শর্টকাট",
                        categoryBadge = rule.category,
                        title = rule.topic,
                        content = "${rule.rule}\n\n${rule.explanation}".trim(),
                        highlightBoxTitle = if (highlight != null) "মনে রাখার টেকনিক ও উদাহরণ" else null,
                        highlightBoxContent = highlight,
                        initialLikes = 160 + Random.nextInt(210),
                        rawObject = rule
                    )
                )
            }
        } catch (_: Exception) {}

        try {
            EnglishGrammarStore.getRules(context).forEach { rule ->
                val ex = rule.examples.take(3).joinToString("\n") { "• $it" }
                val tech = if (rule.technique.isNotBlank()) "Technique: ${rule.technique}\n\n" else ""
                val highlight = if (ex.isNotBlank() || tech.isNotBlank()) "$tech$ex".trim() else null
                list.add(
                    DopaminPost(
                        id = "dop_egram_${rule.id}",
                        itemType = DopaminItemType.ENGLISH_GRAMMAR,
                        group = TopicGroup.LANGUAGE_LITERATURE,
                        sourceName = "English Grammar",
                        sourceAvatarText = "📖",
                        themeColor = rule.color,
                        timeOrBadge = "Grammar Rule",
                        categoryBadge = rule.category,
                        title = rule.topic,
                        content = "${rule.rule}\n\n${rule.explanation}".trim(),
                        highlightBoxTitle = if (highlight != null) "Technique & Examples" else null,
                        highlightBoxContent = highlight,
                        initialLikes = 140 + Random.nextInt(190),
                        rawObject = rule
                    )
                )
            }
        } catch (_: Exception) {}

        try {
            WordStore.getWords(context).forEach { word ->
                val highlight = "সমার্থক (Synonyms): ${word.synonyms}\nবিপরীতার্থক (Antonyms): ${word.antonyms}".trim()
                list.add(
                    DopaminPost(
                        id = "dop_word_${word.id}",
                        itemType = DopaminItemType.VOCABULARY,
                        group = TopicGroup.LANGUAGE_LITERATURE,
                        sourceName = "শব্দভাণ্ডার (Vocabulary)",
                        sourceAvatarText = "🔤",
                        themeColor = word.color,
                        timeOrBadge = "শব্দজব্দ",
                        categoryBadge = word.category,
                        title = "${word.word} (${word.meaning})",
                        content = word.story.ifBlank { "শব্দ: ${word.word} | অর্থ: ${word.meaning}" },
                        highlightBoxTitle = "Synonyms & Antonyms",
                        highlightBoxContent = highlight,
                        initialLikes = 110 + Random.nextInt(150),
                        rawObject = word
                    )
                )
            }
        } catch (_: Exception) {}

        // ── Group B: General Knowledge & World Affairs ──
        try {
            HistoryStore.getEvents(context).forEach { ev ->
                list.add(
                    DopaminPost(
                        id = "dop_hist_${ev.id}",
                        itemType = DopaminItemType.HISTORY,
                        group = TopicGroup.GENERAL_KNOWLEDGE,
                        sourceName = "ইতিহাস টাইমলাইন",
                        sourceAvatarText = "🏛️",
                        themeColor = ev.color,
                        timeOrBadge = ev.period,
                        categoryBadge = if (ev.category.name == "NATIONAL") "বাংলাদেশ" else "আন্তর্জাতিক",
                        title = ev.title,
                        content = "${ev.description}\n\n${ev.background}".trim(),
                        highlightBoxTitle = "ঐতিহাসিক প্রেক্ষাপট",
                        highlightBoxContent = "সময়কাল: ${ev.period} | বিভাগ: ${if (ev.category.name == "NATIONAL") "বাংলাদেশ বিষয়াবলি" else "আন্তর্জাতিক বিষয়াবলি"}",
                        initialLikes = 175 + Random.nextInt(230),
                        rawObject = ev
                    )
                )
            }
        } catch (_: Exception) {}

        try {
            WarCrisisTreatyStore.getData(context).forEach { item ->
                val incidentsSnippet = item.incidents.take(3).joinToString("\n") { "• [${it.time}] ${it.title}: ${it.detail}" }
                list.add(
                    DopaminPost(
                        id = "dop_wct_${item.id}",
                        itemType = DopaminItemType.WAR_TREATY,
                        group = TopicGroup.GENERAL_KNOWLEDGE,
                        sourceName = "যুদ্ধ, সংকট ও চুক্তি",
                        sourceAvatarText = "⚔️",
                        themeColor = item.color,
                        timeOrBadge = item.period,
                        categoryBadge = item.category,
                        title = item.title,
                        content = "${item.description}\n\n${item.content}".trim(),
                        highlightBoxTitle = if (incidentsSnippet.isNotBlank()) "গুরুত্বপূর্ণ ঘটনাক্রম (Milestones)" else null,
                        highlightBoxContent = if (incidentsSnippet.isNotBlank()) incidentsSnippet else null,
                        initialLikes = 190 + Random.nextInt(250),
                        rawObject = item
                    )
                )
            }
        } catch (_: Exception) {}

        try {
            OrganizationStore.getData(context).forEach { org ->
                val highlight = "সদর দপ্তর: ${org.headquarters}\nপ্রতিষ্ঠা: ${org.established}\nসদস্য: ${org.members}".trim()
                list.add(
                    DopaminPost(
                        id = "dop_org_${org.id}",
                        itemType = DopaminItemType.ORGANIZATION,
                        group = TopicGroup.GENERAL_KNOWLEDGE,
                        sourceName = "আন্তর্জাতিক সংস্থা",
                        sourceAvatarText = "🌐",
                        themeColor = org.color,
                        timeOrBadge = org.established.ifBlank { "আন্তর্জাতিক" },
                        categoryBadge = org.category,
                        title = "${org.title} (${org.fullName})",
                        content = "${org.description}\n\n${org.content}".trim(),
                        highlightBoxTitle = "সদর দপ্তর ও তথ্য",
                        highlightBoxContent = highlight,
                        initialLikes = 150 + Random.nextInt(170),
                        rawObject = org
                    )
                )
            }
        } catch (_: Exception) {}

        try {
            EquipmentStore.loadEquipment(context).forEach { eq ->
                val specs = eq.specs.entries.take(3).joinToString("\n") { "• ${it.key}: ${it.value}" }
                val sig = if (eq.usage.isNotBlank()) "\nব্যবহার ও তাৎপর্য: ${eq.usage}" else ""
                val highlight = if (specs.isNotBlank() || sig.isNotBlank()) "$specs$sig".trim() else null
                list.add(
                    DopaminPost(
                        id = "dop_eq_${eq.id}",
                        itemType = DopaminItemType.EQUIPMENT,
                        group = TopicGroup.GENERAL_KNOWLEDGE,
                        sourceName = "কৌশলগত সরঞ্জাম",
                        sourceAvatarText = "🛡️",
                        themeColor = eq.color,
                        timeOrBadge = "${eq.origin} • ${eq.developer}",
                        categoryBadge = eq.category,
                        title = "${eq.title} (${eq.subtitle})",
                        content = "${eq.description}\n\n${eq.content}".trim(),
                        highlightBoxTitle = if (highlight != null) "কৌশলগত বৈশিষ্ট্য ও তাৎপর্য" else null,
                        highlightBoxContent = highlight,
                        initialLikes = 125 + Random.nextInt(160),
                        rawObject = eq
                    )
                )
            }
        } catch (_: Exception) {}

        try {
            ConfusedTermStore.getData(context).forEach { term ->
                val diffs = term.comparisons.take(3).joinToString("\n") { "• ${it.property}: ${it.val1} ⟷ ${it.val2}" }
                list.add(
                    DopaminPost(
                        id = "dop_ct_${term.id}",
                        itemType = DopaminItemType.CONFUSED_TERM,
                        group = TopicGroup.GENERAL_KNOWLEDGE,
                        sourceName = "বিভ্রান্তিমূলক তথ্য",
                        sourceAvatarText = "⚖️",
                        themeColor = colorFromString(term.color),
                        timeOrBadge = "কনফিউশন ক্লিয়ার",
                        categoryBadge = term.category,
                        title = term.title,
                        content = term.description,
                        highlightBoxTitle = if (diffs.isNotBlank()) "পার্থক্য ও তুলনামূলক বিশ্লেষণ" else null,
                        highlightBoxContent = if (diffs.isNotBlank()) diffs else null,
                        initialLikes = 220 + Random.nextInt(310),
                        rawObject = term
                    )
                )
            }
        } catch (_: Exception) {}

        try {
            AcronymStore.getData(context).forEach { acr ->
                list.add(
                    DopaminPost(
                        id = "dop_acr_${acr.id}",
                        itemType = DopaminItemType.ACRONYM,
                        group = TopicGroup.GENERAL_KNOWLEDGE,
                        sourceName = "পূর্ণরূপ বিশ্বকোষ",
                        sourceAvatarText = "🏷️",
                        themeColor = colorFromString(acr.color),
                        timeOrBadge = "পূর্ণরূপ (Acronym)",
                        categoryBadge = acr.category,
                        title = "${acr.acronym} — ${acr.fullForm}",
                        content = acr.description,
                        highlightBoxTitle = if (acr.info.isNotBlank()) "মূল তথ্য ও সদর দপ্তর" else null,
                        highlightBoxContent = acr.info.ifBlank { null },
                        initialLikes = 180 + Random.nextInt(240),
                        rawObject = acr
                    )
                )
            }
        } catch (_: Exception) {}

        // ── Group C: Math & Quick Learning ──
        try {
            MathShortcutStore.getShortcuts(context).forEach { ms ->
                val highlight = "উদাহরণ প্রশ্ন:\n${ms.exampleProblem}\n\nসমাধান:\n${ms.exampleSolution}".trim()
                list.add(
                    DopaminPost(
                        id = "dop_ms_${ms.id}",
                        itemType = DopaminItemType.MATH_SHORTCUT,
                        group = TopicGroup.MATH_SCIENCE,
                        sourceName = "গণিত শর্টকাট ও ট্রিকস",
                        sourceAvatarText = "🔢",
                        themeColor = ms.color,
                        timeOrBadge = ms.category,
                        categoryBadge = "গণিত",
                        title = ms.title,
                        content = "সূত্র / টেকনিক: ${ms.formula}",
                        highlightBoxTitle = "শর্টকাট ট্রিক ও বাস্তব সমাধান",
                        highlightBoxContent = highlight,
                        initialLikes = 250 + Random.nextInt(350),
                        rawObject = ms
                    )
                )
            }
        } catch (_: Exception) {}

        try {
            DidYouKnowStore.getFacts(context).forEach { dyk ->
                list.add(
                    DopaminPost(
                        id = "dop_dyk_${dyk.id}",
                        itemType = DopaminItemType.DID_YOU_KNOW,
                        group = TopicGroup.MATH_SCIENCE,
                        sourceName = "আপনি কি জানেন?",
                        sourceAvatarText = "💡",
                        themeColor = dyk.color,
                        timeOrBadge = "মজার তথ্য",
                        categoryBadge = dyk.category,
                        title = dyk.title,
                        content = dyk.content,
                        highlightBoxTitle = "জ্ঞান প্রসঙ্গ",
                        highlightBoxContent = "বিষয়: ${dyk.category} | বিসিএস ও প্রতিযোগিতামূলক পরীক্ষার জন্য গুরুত্বপূর্ণ তথ্য",
                        initialLikes = 210 + Random.nextInt(290),
                        rawObject = dyk
                    )
                )
            }
        } catch (_: Exception) {}

        // Shuffle with seed or pseudo-random to make the feed lively like social media
        val shuffled = list.shuffled()
        cachedFeed = shuffled
        return shuffled
    }

    /**
     * Filter posts by TopicGroup.
     */
    fun getFilteredPosts(context: Context, group: TopicGroup, forceRefresh: Boolean = false): List<DopaminPost> {
        val all = getAllPosts(context, forceRefresh)
        return when (group) {
            TopicGroup.ALL -> all
            TopicGroup.LANGUAGE_LITERATURE -> all.filter { it.group == TopicGroup.LANGUAGE_LITERATURE }
            TopicGroup.GENERAL_KNOWLEDGE -> all.filter { it.group == TopicGroup.GENERAL_KNOWLEDGE }
            TopicGroup.MATH_SCIENCE -> all.filter { it.group == TopicGroup.MATH_SCIENCE }
        }
    }
}
