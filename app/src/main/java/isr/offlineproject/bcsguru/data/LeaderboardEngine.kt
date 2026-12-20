package isr.offlineproject.bcsguru.data

import isr.offlineproject.bcsguru.viewmodel.RankCandidate
import isr.offlineproject.bcsguru.viewmodel.LevelInfo
import kotlin.random.Random

/**
 * LeaderboardEngine — generates the simulated bot population
 * for the national leaderboard (500 entries).
 *
 * Design:
 *  - Bot population is generated once at startup with a deterministic seed (42)
 *    so ranks are stable across app restarts.
 *  - Rivals are selected dynamically: bots whose XP is within ±15% of the user
 *    get a chance to be flagged as "rivals" with unique personalities.
 *  - XP follows a power-law distribution so a few top scorers are far
 *    ahead while the tail creates realistic beginner ranks.
 */
object LeaderboardEngine {

    private const val BOT_COUNT = 500
    private const val SEED = 42L

    // ── Cadre / Title pool — includes real BCS 47th-51st batch cadres and current studying ──
    private val cadreTitles = listOf(
        "Admin Cadre (47th BCS)", "Economic Cadre (47th BCS)", "Police Cadre (47th BCS)",
        "Foreign Cadre (48th BCS)", "Audit Cadre (48th BCS)", "Customs Cadre (48th BCS)",
        "Railway Cadre (49th BCS)", "Education Cadre (49th BCS)", "Postal Cadre (49th BCS)",
        "Tax Cadre (51st BCS)", "Statistical Cadre (51st BCS)", "General Cadre (51st BCS)",
        "Technical Cadre (47th BCS)", "Agriculture Cadre (48th BCS)", "Public Health Cadre (49th BCS)"
    )

    private val aspirantTitles = listOf(
        "BCS Aspirant (47th)", "BCS Candidate (48th)", "Cadre Hopeful (49th)", "Govt. Job Aspirant (51st)",
        "Job Seeker", "বর্তমানে পড়ছেন (Advanced)", "বর্তমানে পড়ছেন (Intermediate)", "বর্তমানে পড়ছেন (Beginner)"
    )

    // ── Bangladeshi Muslim first/last names only — no Hindu surnames mixed in ──
    private val firstNames = listOf(
        "Mizanur", "Morsheda", "Farida", "Shirin", "Maksud", "Rahima", "Mizan", "Sadia",
        "Mahfuza", "Rafiq", "Sultana", "Shahriar", "Jahanara", "Momin", "Rokeya",
        "Shahnewaz", "Ayesha", "Mahbubur", "Runa", "Jahangir", "Nargis", "Imran",
        "Shamima", "Rashida", "Shahid", "Shafiqur", "Anwar", "Shahidul", "Saleha",
        "Jahid", "Kamal", "Tanvir", "Sharmin", "Tanzina", "Touhid", "Fatema",
        "Farzana", "Mehedi", "Kazi", "Taslima", "Nusrat", "Shahjahan",
        "Minhaz", "Shahidullah", "Shamim", "Shahnaj", "Shathi", "Kabir",
        "Khatun", "Begum", "Siddiqua", "Jannat", "Karim", "Hossain", "Haque", "Rahman",
        "Ali", "Hasan", "Chowdhury", "Mollah", "Sheikh", "Islam", "Shah", "Khan",
        "Yasmin", "Nasrin", "Shahnaz", "Tahmina", "Rokhsana", "Asma", "Hasina",
        "Sultana", "Shamoli", "Hasib", "Tariq", "Rashid", "Ismail", "Momena",
"Shafi", "Muzahid", "Kawsar", "Shahin", "Jinnat", "Shahadat",
"Manjur", "Musharraf", "Zahir", "Helal", "Shams",
"Nurul", "Zamil", "Sabbir", "Safi", "Toufiq", "Manik"
    )

    private val lastNames = listOf(
        "Hossain", "Rahman", "Akhter", "Ali", "Hasan", "Chowdhury",
        "Begum", "Ahmed", "Islam", "Siddiqua", "Khatun", "Haque", "Sultana",
        "Akter", "Jannat", "Karim", "Shabnam", "Parvin",
"Mollah", "Sheikh", "Khan",
"Shah", "Kabir", "Sharif", "Sarder", "Siddique",
"Gazi", "Howlader", "Talukder", "Sarker",
"Amin", "Kader"
    )

    // ── Level thresholds matching the app's actual level system ──
    private val levelThresholds = listOf(
        LevelInfo("Beginner", 0, 5000, "আপনার যাত্রা শুরু", "#94A3B8"),
        LevelInfo("Learner", 5000, 25000, "ভিত্তি তৈরি হচ্ছে", "#6366F1"),
        LevelInfo("Scholar", 25000, 75000, "সিরিয়াস পরীক্ষার্থী", "#10B981"),
        LevelInfo("Master", 75000, 150000, "টপ-লেভেল প্রতিযোগী", "#F59E0B"),
        LevelInfo("Guru", 150000, 1_000_000, "পূর্ণ নিয়ন্ত্রণ", "#E11D48")
    )

    /** All bot profiles — generated once and cached. */
    private var _allBots: MutableList<BotProfile>? = null
    private var _generationTimestamp: Long = 0L

    private fun requireBots(): List<BotProfile> = requireNotNull(_allBots) {
        "LeaderboardEngine._allBots was accessed before initialization"
    }

    /** A single bot's complete profile. */
    data class BotProfile(
        val id: Int,
        val name: String,
        val title: String,
        val xp: Int,
        val level: String,
        val isRival: Boolean = false,
        val rivalryMessage: String? = null
    )

    // ═══════════════════════════════════════════════════
    //  PUBLIC API
    // ═══════════════════════════════════════════════════

    /**
     * Returns the national leaderboard — only bots, no user entry.
     * The user's rank is shown separately via getSimulatedNationalRank().
     * All top 500 bots have high XP representing real BCS achievers.
     */
    fun getNationalLeaderboard(
        forceRefresh: Boolean = false
    ): List<RankCandidate> {
        ensureBotsGenerated(forceRefresh)
        val bots = requireBots()

        return bots.mapIndexed { index, bot ->
            RankCandidate(
                rank = index + 1,
                name = bot.name,
                title = bot.title,
                xp = bot.xp,
                level = bot.level
            )
        }
    }

    /**
     * Returns only bots at the same level as the user, plus the user,
     * sorted by XP descending.
     */
    fun getLevelLeaderboard(
        userXp: Int,
        userName: String,
        userLevel: String,
        maxEntries: Int = 200
    ): List<RankCandidate> {
        ensureBotsGenerated()
        val bots = requireBots()

        val sameLevel = bots
            .filter { it.level == userLevel }
            .sortedByDescending { it.xp }
            .take(maxEntries - 1)

        val candidateList = sameLevel.map { bot ->
            RankCandidate(rank = 0, name = bot.name, title = bot.title, xp = bot.xp, level = bot.level)
        }.toMutableList()

        // Insert user
        candidateList.add(RankCandidate(rank = 0, name = userName, title = "আপনি", xp = userXp.coerceAtLeast(0), level = userLevel))

        val sorted = candidateList.sortedByDescending { it.xp }
        return sorted.mapIndexed { i, c -> c.copy(rank = i + 1) }
    }

    /**
     * Calculates the user's simulated national rank using a non-linear
     * square-root curve so early XP gains feel more impactful (big rank
     * jumps) while higher XP requires more effort for smaller improvements.
     *
     * The user is NOT inserted into the national leaderboard — this is
     * an imaginary rank that develops from 500,000 downward.
     *
     * Formula: rank = max(1, 500_000 - 499_999 × sqrt(min(XP / 1_000_000, 1)))
     *
     * At 0 XP → 500,000
     * At 10K XP → 450,000 (dropped 50K spots — very impactful early)
     * At 50K XP → 388,000
     * At 100K XP → 342,000
     * At 200K XP → 276,000
     * At 500K XP → 146,000
     * At 1M+ XP → 1 (top of the board)
     */
    fun getSimulatedNationalRank(userXp: Int): Int {
        if (userXp <= 0) return 500_000
        val t = (userXp.toDouble() / 1_000_000.0).coerceAtMost(1.0)
        val rank = 500_000 - (499_999.0 * kotlin.math.sqrt(t)).toInt()
        return maxOf(1, rank)
    }

    /**
     * Actual rank among bots (used for rivals/level context).
     */
    fun getNationalRank(userXp: Int): Int {
        if (userXp <= 0) return BOT_COUNT + 1
        ensureBotsGenerated()
        val bots = requireBots()
        val idx = bots.indexOfFirst { it.xp < userXp }
        return if (idx == -1) bots.size + 1 else idx + 1
    }

    /**
     * Calculates the user's rank within their own level.
     * Returns (levelName, rankInLevel).
     */
    fun getLevelRank(userXp: Int, userLevel: String): Pair<String, Int> {
        if (userXp <= 0) return Pair(userLevel, 1)
        ensureBotsGenerated()
        val bots = requireBots()
        val sameLevelAhead = bots.count { it.level == userLevel && it.xp > userXp }
        return Pair(userLevel, sameLevelAhead + 1)
    }

    /**
     * Returns rival bots — bots whose XP is close to the user's and
     * who have "noticed" the user. Each rival has a personality-driven message.
     */
    fun getRivals(userXp: Int, count: Int = 5): List<BotProfile> {
        ensureBotsGenerated()
        val bots = requireBots()
        val userXpInt = userXp.coerceAtLeast(0)

        // Find bots within ±15% of user XP
        val rangeStart = (userXpInt * 0.85).toInt().coerceAtLeast(0)
        val rangeEnd = (userXpInt * 1.15).toInt().coerceAtLeast(100)
        val nearby = bots.filter { it.xp in rangeStart..rangeEnd && it.xp != userXpInt }

        // Pick random ones and mark as rivals with personality messages
        return nearby.shuffled().take(count).map { bot ->
            val msg = generateRivalryMessage(bot, userXpInt)
            bot.copy(isRival = true, rivalryMessage = msg)
        }
    }

    /**
     * Get total bot count.
     */
    fun getTotalCandidates(): Int = BOT_COUNT

    // ═══════════════════════════════════════════════════
    //  INTERNALS
    // ═══════════════════════════════════════════════════

    private fun ensureBotsGenerated(forceRefresh: Boolean = false) {
        if (_allBots == null || forceRefresh) {
            generateBots()
        }
    }

    @Synchronized
    private fun generateBots() {
        if (_allBots != null && System.currentTimeMillis() - _generationTimestamp < 3600_000) return

        val rng = Random(SEED)
        val bots = mutableListOf<BotProfile>()

        // Power-law exponent: ~0.6 creates a realistic distribution where:
        // - Top 1% have 150K+ XP (Guru level)
        // - Top 10% have 50K+ (Scholar/Master)
        // - Median ~8K XP (Learner)
        // - Bottom 50% have <5K XP (Beginner) → rank ~300K-600K
        val power = 0.6

        for (id in 1..BOT_COUNT) {
            // Normalized position in [0, 1] — inverse so id 1 = highest XP
            val t = 1.0 - (id.toDouble() / BOT_COUNT)
            // Power-law: XP ~ t^(1/power) * 200K
            val rawXp = Math.pow(t, 1.0 / power) * 200_000.0
            // Add ±5% noise for organic feel
            val noise = 0.95 + rng.nextDouble() * 0.10
            val xp = (rawXp * noise).toInt().coerceAtLeast(50)

            val name = generateBotName(rng)
            val level = classifyLevel(xp)
            val title = pickTitle(rng, level)

            bots.add(BotProfile(id, name, title, xp, level))
        }

        // Sort by XP descending (bot #1 = highest XP, bot #600000 = lowest)
        bots.sortByDescending { it.xp }

        _allBots = bots
        _generationTimestamp = System.currentTimeMillis()
    }

    private fun generateBotName(rng: Random): String {
        val first = firstNames[rng.nextInt(firstNames.size)]
        val last = lastNames[rng.nextInt(lastNames.size)]
        return "$first $last"
    }

    private fun classifyLevel(xp: Int): String {
        return when {
            xp >= 150_000 -> "Guru"
            xp >= 75_000 -> "Master"
            xp >= 25_000 -> "Scholar"
            xp >= 5_000 -> "Learner"
            else -> "Beginner"
        }
    }

    private fun pickTitle(rng: Random, level: String): String {
        return when (level) {
            "Guru" -> cadreTitles[rng.nextInt(cadreTitles.size)]
            "Master" -> {
                if (rng.nextFloat() < 0.3) cadreTitles[rng.nextInt(cadreTitles.size)]
                else aspirantTitles[rng.nextInt(aspirantTitles.size)]
            }
            else -> aspirantTitles[rng.nextInt(aspirantTitles.size)]
        }
    }

    private fun generateRivalryMessage(bot: BotProfile, userXp: Int): String {
        val diff = bot.xp - userXp
        return when {
            diff > 0 && diff < 1000 -> "আপনার খুব কাছে! আর একটু পড়লেই ধরতে পারবেন!"
            diff > 0 -> "আপনার থেকে ${diff} পয়েন্ট এগিয়ে। টপিক রিভিশন দিন!"
            diff < 0 && diff > -1000 -> "ও আপনার পিছু নিয়েছে! সাবধান!"
            diff < 0 -> "আপনি ${-diff} পয়েন্ট এগিয়ে। কিন্তু ও উঠে আসছে!"
            else -> "প্রতিদ্বন্দ্বিতা চলছে! নিয়মিত পড়ুন!"
        }
    }

    /**
     * Estimated bot count per level for UI display.
     */
    fun getLevelDistribution(): Map<String, Int> {
        ensureBotsGenerated()
        val bots = requireBots()
        val dist = mutableMapOf<String, Int>()
        levelThresholds.forEach { dist[it.name] = 0 }
        bots.forEach { bot -> dist[bot.level] = (dist[bot.level] ?: 0) + 1 }
        return dist
    }
}
