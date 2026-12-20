package isr.offlineproject.bcsguru.repository

import android.content.Context
import com.google.gson.Gson
import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class JobCircular(
    val id: Long = 0L,
    val company: String,
    val shortCode: String = "",
    val position: String,
    val positionEn: String = "",
    val vacancy: String = "",
    val publishedDate: String = "",
    val deadline: String,
    val deadlineIso: String = "",
    val applyUrl: String = "",
    val detailUrl: String = "",
    val isNew: Boolean = false
)

data class JobCircularCacheSnapshot(
    val circulars: List<JobCircular>,
    val lastSyncedAt: Long,
    val isFromCache: Boolean
)

class JobCircularsRepository(private val context: Context) {

    private val gson = Gson()
    private val cacheFile = File(context.applicationContext.filesDir, "job_circulars_cache.json")
    private val prefs = context.applicationContext.getSharedPreferences("job_circulars_prefs", Context.MODE_PRIVATE)

    private data class CachePayload(
        val syncedAt: Long = 0L,
        val circulars: List<JobCircular> = emptyList()
    )

    fun loadCached(): JobCircularCacheSnapshot {
        if (cacheFile.exists()) {
            try {
                val payload = gson.fromJson(cacheFile.readText(), CachePayload::class.java)
                if (payload != null && payload.circulars.isNotEmpty()) {
                    return JobCircularCacheSnapshot(
                        circulars = payload.circulars,
                        lastSyncedAt = payload.syncedAt,
                        isFromCache = true
                    )
                }
            } catch (_: Exception) {
            }
        }
        return JobCircularCacheSnapshot(
            circulars = defaultOfflineFallback(),
            lastSyncedAt = 0L,
            isFromCache = true
        )
    }

    fun isCacheStale(lastSyncedAt: Long): Boolean {
        if (lastSyncedAt <= 0L) return true
        val threeHoursMs = 3L * 60L * 60L * 1000L
        return System.currentTimeMillis() - lastSyncedAt > threeHoursMs
    }

    fun loadBookmarkedIds(): Set<Long> {
        val raw = prefs.getString("bookmarked_ids", null) ?: return emptySet()
        return try {
            val type = object : TypeToken<Set<Long>>() {}.type
            gson.fromJson<Set<Long>>(raw, type) ?: emptySet()
        } catch (_: Exception) {
            emptySet()
        }
    }

    fun toggleBookmark(id: Long): Set<Long> {
        val updated = loadBookmarkedIds().toMutableSet()
        if (!updated.add(id)) updated.remove(id)
        prefs.edit().putString("bookmarked_ids", gson.toJson(updated)).apply()
        return updated
    }

    suspend fun fetchFromTeletalk(
        orgId: Int = 1,
        keyword: String = "",
        onProgress: ((fetched: Int, total: Int) -> Unit)? = null
    ): Result<JobCircularCacheSnapshot> = withContext(Dispatchers.IO) {
        try {
            val (firstTotal, firstList) = fetchTeletalkPage(orgId = orgId, keyword = keyword, page = 1)
                ?: return@withContext Result.failure(IllegalStateException("Failed to fetch page 1"))
            if (firstList.isEmpty()) {
                return@withContext Result.failure(IllegalStateException("Empty response"))
            }

            val allMap = LinkedHashMap<Long, JobCircular>(firstTotal.coerceAtLeast(firstList.size))
            firstList.forEach { allMap[it.id] = it }
            withContext(Dispatchers.Main) { onProgress?.invoke(allMap.size, firstTotal.coerceAtLeast(allMap.size)) }

            val pageSize = firstList.size.coerceAtLeast(1)
            val totalPages = if (firstTotal > firstList.size) {
                ((firstTotal + pageSize - 1) / pageSize).coerceAtMost(40)
            } else 1

            if (totalPages > 1) {
                val remainingPages = (2..totalPages).toList()
                for (chunk in remainingPages.chunked(5)) {
                    val results = coroutineScope {
                        chunk.map { pg ->
                            async(Dispatchers.IO) {
                                fetchTeletalkPage(orgId = orgId, keyword = keyword, page = pg)?.second.orEmpty()
                            }
                        }.awaitAll()
                    }
                    var addedAny = false
                    for (list in results) {
                        for (item in list) {
                            if (allMap.putIfAbsent(item.id, item) == null) addedAny = true
                        }
                    }
                    withContext(Dispatchers.Main) { onProgress?.invoke(allMap.size, firstTotal.coerceAtLeast(allMap.size)) }
                    if (!addedAny) break
                }
            }

            val parsed = allMap.values.toList()
            val now = System.currentTimeMillis()
            // Only overwrite the main offline cache when fetching the unfiltered feed.
            if (keyword.isBlank()) {
                try {
                    cacheFile.writeText(gson.toJson(CachePayload(syncedAt = now, circulars = parsed)))
                } catch (_: Exception) {
                }
            }
            Result.success(
                JobCircularCacheSnapshot(
                    circulars = parsed,
                    lastSyncedAt = now,
                    isFromCache = false
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun fetchTeletalkPage(
        orgId: Int,
        keyword: String,
        page: Int
    ): Pair<Int, List<JobCircular>>? {
        var connection: HttpURLConnection? = null
        return try {
            val encodedKeyword = URLEncoder.encode(keyword.trim(), "UTF-8")
            val urlStr = buildString {
                append("https://alljobs.teletalk.com.bd/api/v1/published-jobs/search")
                append("?page=").append(page).append("&limit=20")
                if (orgId > 0) append("&org=").append(orgId)
                if (encodedKeyword.isNotEmpty()) append("&searchKeyword=").append(encodedKeyword)
            }
            connection = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 15_000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "BCSGuru-Android/1.0")
            }
            val code = connection.responseCode
            if (code != HttpURLConnection.HTTP_OK) return null
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val root = JsonParser.parseString(body).asJsonObject
            val totalCount = root.get("count")?.takeIf { !it.isJsonNull }?.asInt ?: 0
            val list = parseTeletalkResponse(body)
            totalCount to list
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun parseTeletalkResponse(jsonBody: String): List<JobCircular> {
        val root = JsonParser.parseString(jsonBody).asJsonObject
        val arr = root.getAsJsonArray("govtJobs") ?: return emptyList()
        val nowMs = System.currentTimeMillis()
        val sevenDaysMs = 7L * 24L * 60L * 60L * 1000L

        return arr.mapNotNull { el ->
            if (!el.isJsonObject) return@mapNotNull null
            val obj = el.asJsonObject
            val primaryId = obj.get("job_primary_id")?.takeIf { !it.isJsonNull }?.asLong ?: 0L
            val orgId = obj.get("organization_id")?.takeIf { !it.isJsonNull }?.asLong ?: 0L
            val titleEn = obj.get("job_title")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty()
            val titleBn = obj.get("job_title_bn")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty()
            val orgEn = obj.get("org_name")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty()
            val orgBn = obj.get("org_name_bn")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty()
            val shortCode = obj.get("short_name")?.takeIf { !it.isJsonNull }?.asString?.trim()
                ?: obj.get("short_code")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty()
            val vacancyNotSpecific = obj.get("vacancy_not_specific")?.takeIf { !it.isJsonNull }?.asBoolean ?: false
            val vacancyRaw = obj.get("vacancy")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty()
            val vacancy = if (vacancyNotSpecific || vacancyRaw.isBlank()) "নির্দিষ্ট নয়" else vacancyRaw
            val publishedIso = obj.get("published_date")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
            val deadlineIso = obj.get("deadline_date")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
            val createdIso = obj.get("created_at")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
            val applyUrl = obj.get("application_site_url")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty()
            val detailUrl = if (orgId > 0L && primaryId > 0L) {
                "https://alljobs.teletalk.com.bd/jobs/government/$orgId?jobId=$primaryId"
            } else {
                "https://alljobs.teletalk.com.bd/jobs?orgid=1&keyword="
            }

            val createdMs = parseIsoMillis(createdIso.ifBlank { publishedIso })
            val isNew = createdMs > 0L && (nowMs - createdMs) in 0L..sevenDaysMs

            JobCircular(
                id = primaryId,
                company = orgBn.ifBlank { orgEn.ifBlank { "সরকারি প্রতিষ্ঠান" } },
                shortCode = shortCode,
                position = titleBn.ifBlank { titleEn.ifBlank { "নিয়োগ বিজ্ঞপ্তি" } },
                positionEn = if (titleBn.isNotBlank() && titleEn != titleBn) titleEn else "",
                vacancy = vacancy,
                publishedDate = formatIsoDate(publishedIso),
                deadline = formatIsoDate(deadlineIso).ifBlank { "চলমান" },
                deadlineIso = deadlineIso,
                applyUrl = applyUrl,
                detailUrl = detailUrl,
                isNew = isNew
            )
        }
    }

    private fun parseIsoMillis(iso: String): Long {
        if (iso.isBlank()) return 0L
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd"
        )
        for (p in patterns) {
            try {
                val fmt = SimpleDateFormat(p, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                val d = fmt.parse(iso)
                if (d != null) return d.time
            } catch (_: Exception) {
            }
        }
        return 0L
    }

    private fun formatIsoDate(iso: String): String {
        val ms = parseIsoMillis(iso)
        if (ms <= 0L) return ""
        val out = SimpleDateFormat("dd MMM yyyy", Locale("bn", "BD"))
        return out.format(Date(ms))
    }

    private fun defaultOfflineFallback(): List<JobCircular> = listOf(
        JobCircular(
            id = 1L,
            company = "বাংলাদেশ সরকারি কর্ম কমিশন (BPSC)",
            shortCode = "BPSC",
            position = "বিসিএস (প্রিলিমিনারি) ও নন-ক্যাডার নিয়োগ",
            vacancy = "চলমান",
            deadline = "চলমান",
            applyUrl = "http://bpsc.teletalk.com.bd/",
            detailUrl = "https://alljobs.teletalk.com.bd/jobs?orgid=1&keyword=",
            isNew = true
        ),
        JobCircular(
            id = 2L,
            company = "টেলিটক অলজবস সরকারি পোর্টাল",
            shortCode = "ALLJOBS",
            position = "সকল চলমান সরকারি চাকরির বিজ্ঞপ্তি",
            vacancy = "একাধিক",
            deadline = "রিফ্রেশ করুন",
            applyUrl = "https://alljobs.teletalk.com.bd/jobs?orgid=1&keyword=",
            detailUrl = "https://alljobs.teletalk.com.bd/jobs?orgid=1&keyword=",
            isNew = false
        )
    )
}

/**
 * Bilingual (Bangla & English) smart search matcher for job circulars:
 * - Maps plain-language terms (e.g. "petrobangla", "nsi", "bank", "স্বাস্থ্য")
 *   to cryptic organization codes (BOGMC, BAPEX, TGTDCL, NSI, BB, BKB, DGHS, HED...)
 * - Normalizes common Bangla spelling variants (ী/ি, ূ/ু, য়/য, ড়/র, ৎ/ত, ং/ঙ)
 * - Tolerates typos via bounded Damerau-Levenshtein fuzzy distance.
 */
object SmartJobSearchMatcher {

    private val SYNONYM_GROUPS: List<List<String>> = listOf(
        listOf("petrobangla", "পেট্রোবাংলা", "bogmc", "bapex", "rpgcl", "tgtdcl", "titas", "তিতাস", "bakhrabad", "bgdcl", "jalalabad", "jgtdsl", "pashchimanchal", "pgcl", "sundarban", "sgcl", "bgfcl", "sylhet gas", "gas", "গ্যাস", "oil", "তেল", "mineral", "খনিজ"),
        listOf("nsi", "এনএসআই", "ndr", "national security", "intelligence", "গোয়েন্দা", "prime minister", "chief adviser", "প্রধান উপদেষ্টা"),
        listOf("bank", "ব্যাংক", "ব্যাঙ্ক", "banking", "ব্যাংকিং", "bb", "bangladesh bank", "বাংলাদেশ ব্যাংক", "bsc", "bankers selection", "sonali", "সোনালী", "janata", "জনতা", "agrani", "অগ্রণী", "rupali", "রূপালী", "krishi", "কৃষি ব্যাংক", "bkb", "rakub", "pkb", "probashi", "প্রবাসী", "karmasangsthan", "কর্মসংস্থান", "palli sanchay", "পল্লী সঞ্চয়", "ansar vdp", "icb", "basic", "bdbl", "grameen"),
        listOf("bbim", "bibm", "bim", "institute of management", "ব্যাংক ম্যানেজমেন্ট", "ব্যবস্থাপনা"),
        listOf("bcs", "বিসিএস", "bpsc", "পিএসসি", "psc", "public service commission", "কর্ম কমিশন"),
        listOf("rail", "রেল", "railway", "রেলওয়ে", "br", "station master", "স্টেশন মাস্টার", "ট্রেন"),
        listOf("power", "বিদ্যুৎ", "electricity", "bpdb", "pdb", "breb", "reb", "desco", "dpdc", "pgcb", "nesco", "wzpdcl", "egcb", "apscl", "nwpgcl", "bcpcl", "rpcl", "পল্লী বিদ্যুৎ"),
        listOf("health", "স্বাস্থ্য", "medical", "মেডিকেল", "hospital", "হাসপাতাল", "dghs", "hed", "health engineering", "স্বাস্থ্য প্রকৌশল", "dgfp", "পরিবার পরিকল্পনা", "dgda", "dgnm", "nurse", "নার্স", "doctor", "চিকিৎসক", "বিসিএস স্বাস্থ্য", "bsmmu"),
        listOf("food", "খাদ্য", "dgfood", "খাদ্য অধিদপ্তর", "উপ-খাদ্য"),
        listOf("education", "শিক্ষা", "school", "স্কুল", "বিদ্যালয়", "college", "কলেজ", "teacher", "শিক্ষক", "dpe", "প্রাথমিক শিক্ষা", "dshe", "মাধ্যমিক", "ntrca", "এনটিআরসিএ", "nctb", "bnfe", "dte", "কারিগরি", "madrasah", "মাদ্রাসা"),
        listOf("police", "পুলিশ", "dmp", "ডিএমপি", "rab", "র‍্যাব", "cid", "সিআইডি", "ansar", "আনসার", "bgb", "বিজিবি", "border guard", "coast guard", "কোস্ট গার্ড", "fire service", "ফায়ার সার্ভিস", "fscd", "prison", "কারা"),
        listOf("tax", "কর", "vat", "ভ্যাট", "customs", "কাস্টমস", "শুল্ক", "nbr", "এনবিআর", "revenue", "রাজস্ব"),
        listOf("agriculture", "কৃষি", "dae", "কৃষি সম্প্রসারণ", "badc", "বিএডিসি", "bari", "brri", "bina", "bjri", "srdi", "dam", "মৎস্য", "fisheries", "livestock", "প্রাণিসম্পদ"),
        listOf("water", "পানি", "wasa", "ওয়াসা", "dwasa", "cwasa", "kwasa", "bwdb", "পাউবো", "পানি উন্নয়ন", "dphe", "জনস্বাস্থ্য প্রকৌশল"),
        listOf("lged", "এলজিইডি", "local government", "স্থানীয় সরকার", "city corporation", "সিটি কর্পোরেশন", "municipality", "পৌরসভা"),
        listOf("dc", "dc office", "জেলা প্রশাসক", "dckc", "deputy commissioner", "উপজেলা", "ভূমি", "land", "ac land"),
        listOf("post", "ডাক", "postal", "bpo", "ডাক বিভাগ"),
        listOf("telecom", "টেলিকম", "teletalk", "টেলিটক", "tbl", "btcl", "বিটিসিএল", "btrc", "বিটিআরসি", "ict", "আইসিটি", "doict", "bcc", "কম্পিউটার", "computer", "programmer", "প্রোগ্রামার"),
        listOf("audit", "নিরীক্ষা", "অডিট", "cga", "সিএজি", "cag", "account", "হিসাব", "হিসাবরক্ষক", "accountant"),
        listOf("port", "বন্দর", "cpa", "চট্টগ্রাম বন্দর", "mpa", "মোংলা", "payra", "পায়রা", "biwta", "বিআইডব্লিউটিএ", "biwtc", "নৌ"),
        listOf("civil aviation", "বিমান", "caab", "biman", "বেসামরিক বিমান"),
        listOf("office", "অফিস", "office sahayok", "অফিস সহায়ক", "office assistant", "সহকারী", "assistant", "mlss", "এমএলএসএস"),
        listOf("driver", "গাড়িচালক", "ড্রাইভার", "চালক"),
        listOf("engineer", "প্রকৌশলী", "ইঞ্জিনিয়ার", "sub assistant", "উপ-সহকারী", "diploma", "ডিপ্লোমা"),
        listOf("defense", "প্রতিরক্ষা", "army", "সেনাবাহিনী", "navy", "নৌবাহিনী", "air force", "বিমান বাহিনী", "mod", "ispr", "sparrso", "bmet"),
        listOf("statistics", "পরিসংখ্যান", "bbs", "বিবিএস"),
        listOf("social", "সমাজসেবা", "dss", "women", "মহিলা", "youth", "যুব", "sports", "ক্রীড়া"),
        listOf("environment", "পরিবেশ", "forest", "বন", "doe", "bfd"),
        listOf("brta", "বিআরটিএ", "road", "সড়ক", "rhd", "সওজ", "bridges", "সেতু", "bba"),
        listOf("railway", "রেলওয়ে"),
        listOf("bscic", "বিসিক", "bcic", "বিসিআইসি", "bsec", "bjmc", "bsfic", "bfidc", "btmc"),
        // 50+ additional job types, ministries, directorates, forces, corporations & posts
        listOf("shipping", "নৌ পরিবহন", "marine", "মেরিন", "biwtc", "bsc", "bangladesh shipping", "ship", "জাহাজ"),
        listOf("land", "ভূমি", "survey", "জরিপ", "dlrs", "ভূমি রেকর্ড", "surveyor", "সার্ভেয়ার", "kanungo", "কানুনগো", "তহশিলদার"),
        listOf("election", "নির্বাচন", "bec", "নির্বাচন কমিশন", "nid", "ভোটার", "election officer"),
        listOf("acc", "দুদক", "anti corruption", "দুর্নীতি দমন", "dudok"),
        listOf("court", "আদালত", "judiciary", "বিচার", "bjs", "judge", "জজ", "peshkar", "পেশকার", "nazir", "নাজির", "jarikarok", "জারিকারক"),
        listOf("passport", "পাসপোর্ট", "immigration", "বহির্গমন", "dip", "ভিসা", "visa"),
        listOf("union", "ইউনিয়ন", "upazila", "উপজেলা পরিষদ", "sachib", "সচিব", "dafadar", "দফাদার", "mahalladar", "মহল্লাদার", "গ্রাম পুলিশ"),
        listOf("nuclear", "পরমাণু", "baec", "পরমাণু শক্তি", "rooppur", "রূপপুর", "bcsir", "বিসিএসআইআর", "science", "বিজ্ঞান"),
        listOf("weather", "আবহাওয়া", "bmd", "sparrso", "স্পারসো", "space", "মহাকাশ"),
        listOf("youth", "যুব", "dyd", "যুব উন্নয়ন", "sports", "ক্রীড়া", "nsc", "bksp", "বিকেএসপি"),
        listOf("social welfare", "সমাজসেবা", "সমাজকল্যাণ", "dss", "dwa", "মহিলা", "women", "shishu", "শিশু", "জাতীয় মহিলা সংস্থা"),
        listOf("labour", "শ্রম", "manpower", "জনশক্তি", "bmet", "dife", "কলকারখানা", "boesl", "বোয়েসেল", "বিদেশ"),
        listOf("cooperative", "সমবায়", "brdb", "বিআরডিবি", "পল্লী উন্নয়ন", "bard", "বার্ড", "rda", "rural"),
        listOf("textile", "বস্ত্র", "jute", "পাট", "dot", "bjmc", "handloom", "তাঁত", "btmc"),
        listOf("tea", "চা", "btb", "চা বোর্ড", "sugar", "চিনি", "bsfic"),
        listOf("fisheries", "মৎস্য", "dof", "bfri", "bfdc", "ফিশারিজ", "মাছ"),
        listOf("livestock", "প্রাণিসম্পদ", "dls", "blri", "veterinary", "ভ্যাটেনারি", "পশু", "dairy", "দুগ্ধ"),
        listOf("forest", "বন", "forestry", "বন বিভাগ", "bfd", "ফরেস্ট", "ফরেস্ট গার্ড", "forest guard", "wildlife", "বন্যপ্রাণী"),
        listOf("environment", "পরিবেশ", "doe", "পরিবেশ অধিদপ্তর", "climate", "জলবায়ু"),
        listOf("disaster", "দুর্যোগ", "relief", "ত্রাণ", "ddm", "দুর্যোগ ব্যবস্থাপনা", "cpp", "ঘূর্ণিঝড়"),
        listOf("fire", "ফায়ার", "fire service", "ফায়ার সার্ভিস", "fscd", "অগ্নিনির্বাপক", "firefighter", "ফায়ার ফাইটার"),
        listOf("narcotics", "মাদক", "মাদকদ্রব্য", "dnc", "excise", "আবগারি", "sepoy", "সিপাহী"),
        listOf("ansar", "আনসার", "vdp", "ভিডিপি", "battalion ansar", "ব্যাটালিয়ন আনসার"),
        listOf("jail", "জেল", "prison", "কারা", "কারা অধিদপ্তর", "কারারক্ষী", "jailer", "জেলার"),
        listOf("bgb", "বিজিবি", "border guard", "বর্ডার গার্ড"),
        listOf("coast guard", "কোস্ট গার্ড", "bcg", "নাবিক", "sailor"),
        listOf("constable", "কনস্টেবল", "si", "সাব ইন্সপেক্টর", "sergeant", "সার্জেন্ট", "traffic", "ট্রাফিক"),
        listOf("mes", "এমইএস", "dgdp", "bof", "সমরাস্ত্র", "cantonment", "সেনানিবাস", "army", "navy", "air force"),
        listOf("pwd", "গণপূর্ত", "housing", "গৃহায়ন", "nha", "rajuk", "রাজউক", "cda", "kda", "উন্নয়ন কর্তৃপক্ষ"),
        listOf("architecture", "স্থাপত্য", "doa", "architect", "স্থপতি", "urban", "নগর", "uddd", "planner"),
        listOf("metro", "মেট্রোরেল", "dmtcl", "dtca", "brtc", "বিআরটিসি", "transport", "পরিবহন"),
        listOf("information", "তথ্য", "pid", "তথ্য অধিদপ্তর", "btv", "বিটিভি", "betar", "বেতার", "press", "সাংবাদিক", "film", "ফিল্ম"),
        listOf("culture", "সংস্কৃতি", "bangla academy", "বাংলা একাডেমি", "shilpakala", "শিল্পকলা", "museum", "জাদুঘর", "library", "গ্রন্থাগার", "librarian", "প্রত্নতত্ত্ব"),
        listOf("islamic", "ইসলামিক ফাউন্ডেশন", "mosque", "মসজিদ", "hajj", "হজ", "waqf", "ওয়াকফ", "religion", "ধর্ম"),
        listOf("tourism", "পর্যটন", "bpc", "parjatan", "hotel", "হোটেল", "hospitality"),
        listOf("commerce", "বাণিজ্য", "epb", "রপ্তানি", "tcb", "টিসিবি", "consumer", "ভোক্তা অধিকার", "dncrp", "rjsc"),
        listOf("bsti", "বিএসটিআই", "standards", "মান নিয়ন্ত্রণ", "bab", "lab", "ল্যাব", "chemist", "রসায়নবিদ"),
        listOf("investment", "বিনিয়োগ", "bida", "বিডা", "beza", "বেজা", "bepza", "বেপজা", "hitech", "হাই-টেক"),
        listOf("sme", "এসএমই", "smef", "cottage", "ক্ষুদ্র ও কুটির"),
        listOf("insurance", "বীমা", "idra", "sbc", "সাধারণ বীমা", "jbc", "জীবন বীমা", "bsec", "পুঁজিবাজার"),
        listOf("planning", "পরিকল্পনা", "imed", "আইএমইডি", "bids", "বিআইডিএস"),
        listOf("foreign", "পররাষ্ট্র", "mofa", "embassy", "দূতাবাস", "diplomat"),
        listOf("parliament", "সংসদ", "law", "আইন", "sub registrar", "সাব-রেজিস্ট্রার", "নিবন্ধন", "registration"),
        listOf("university", "বিশ্ববিদ্যালয়", "du", "buet", "ru", "cu", "ju", "ku", "sust", "bau", "bup", "ugc", "ইউজিসি", "lecturer", "প্রভাষক"),
        listOf("nursing", "নার্সিং", "midwife", "মিডওয়াইফ", "pharmacist", "ফার্মাসিস্ট", "technologist", "টেকনোলজিস্ট", "pathology", "প্যাথলজি", "radiology"),
        listOf("family planning", "পরিবার পরিকল্পনা", "fwv", "fwa", "পরিবার কল্যাণ"),
        listOf("data entry", "ডাটা এন্ট্রি", "computer operator", "কম্পিউটার অপারেটর", "it", "আইটি", "network", "নেটওয়ার্ক", "cyber", "সাইবার"),
        listOf("steno", "সাঁট-মুদ্রাক্ষরিক", "udc", "উচ্চমান সহকারী", "ldc", "নিম্নমান সহকারী", "cashier", "ক্যাশিয়ার", "storekeeper", "স্টোরকিপার"),
        listOf("electrician", "ইলেকট্রিশিয়ান", "mechanic", "মেকানিক", "welder", "ওয়েল্ডার", "plumber", "প্লাম্বার", "lineman", "লাইনম্যান", "fitter", "ফিটার", "technician", "টেকনিশিয়ান"),
        listOf("guard", "গার্ড", "security", "নিরাপত্তা প্রহরী", "watchman", "নৈশপ্রহরী", "cleaner", "পরিচ্ছন্নতাকর্মী", "mali", "মালী", "peon", "পিয়ন"),
        listOf("ngo", "এনজিও", "brac", "ব্র্যাক", "asa", "আশা", "buro", "ব্যুরো", "tmss", "টিএমএসএস", "pksf", "পিকেএসএফ"),
        listOf("private", "বেসরকারি", "corporate", "কর্পোরেট", "telecom", "grameenphone", "banglalink", "robi", "bkash", "nagad", "walton", "square")
    )

    private val WORD_SPLIT_REGEX = Regex("[\\s,.;:()\\[\\]{}/\\\\|_\\-+]+")

    private val NORMALIZED_SYNONYM_GROUPS: List<List<Pair<String, String>>> by lazy {
        SYNONYM_GROUPS.map { group ->
            group.map { term ->
                val lower = term.lowercase(Locale.ROOT)
                lower to normalizeText(lower)
            }
        }
    }

    data class IndexedCircular(
        val circular: JobCircular,
        val rawLower: String,
        val normBlob: String,
        val words: List<String>
    )

    data class PreparedToken(
        val token: String,
        val normToken: String,
        val aliases: List<Pair<String, String>>
    )

    data class PreparedQuery(
        val rawLower: String,
        val normQuery: String,
        val tokens: List<PreparedToken>
    )

    fun index(circulars: List<JobCircular>): List<IndexedCircular> = circulars.map { circular ->
        val rawBlob = buildString {
            append(circular.company).append(' ')
            append(circular.shortCode).append(' ')
            append(circular.position).append(' ')
            append(circular.positionEn)
        }
        val rawLower = rawBlob.lowercase(Locale.ROOT)
        val normBlob = normalizeText(rawLower)
        val words = (rawLower.split(WORD_SPLIT_REGEX) + normBlob.split(WORD_SPLIT_REGEX))
            .filter { it.length >= 2 }
            .distinct()
        IndexedCircular(circular, rawLower, normBlob, words)
    }

    fun prepareQuery(rawQuery: String): PreparedQuery {
        val trimmed = rawQuery.trim()
        val rawLower = trimmed.lowercase(Locale.ROOT)
        val normQuery = normalizeText(rawLower)
        val tokens = rawLower.split(WORD_SPLIT_REGEX)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { tok ->
                val normTok = normalizeText(tok)
                PreparedToken(tok, normTok, expandSynonyms(tok, normTok))
            }
        return PreparedQuery(rawLower, normQuery, tokens)
    }

    fun scoreIndexed(item: IndexedCircular, prepared: PreparedQuery): Int {
        if (prepared.rawLower.isEmpty()) return 100
        if (item.rawLower.contains(prepared.rawLower)) return 120
        if (prepared.normQuery.isNotEmpty() && item.normBlob.contains(prepared.normQuery)) return 105
        if (prepared.tokens.isEmpty()) return 100

        var totalScore = 0
        for (tok in prepared.tokens) {
            val tokenScore = scorePreparedToken(tok, item)
            if (tokenScore <= 0) return 0
            totalScore += tokenScore
        }
        return totalScore / prepared.tokens.size
    }

    fun score(circular: JobCircular, rawQuery: String): Int {
        val query = rawQuery.trim()
        if (query.isEmpty()) return 100
        val indexed = index(listOf(circular)).first()
        return scoreIndexed(indexed, prepareQuery(query))
    }

    private fun scorePreparedToken(
        tok: PreparedToken,
        item: IndexedCircular
    ): Int {
        if (item.rawLower.contains(tok.token)) return 100
        if (tok.normToken.isNotEmpty() && item.normBlob.contains(tok.normToken)) return 90

        // 1. Pre-expanded plain-language synonyms
        for ((aliasLower, normAlias) in tok.aliases) {
            if (item.rawLower.contains(aliasLower) || (normAlias.isNotEmpty() && item.normBlob.contains(normAlias))) {
                return 80
            }
        }

        // 2. Fuzzy typo match against pre-split words in the circular
        val maxDist = when {
            tok.normToken.length <= 2 -> 0
            tok.normToken.length <= 5 -> 1
            else -> 2
        }
        if (maxDist > 0) {
            var bestDist = Int.MAX_VALUE
            for (word in item.words) {
                if (kotlin.math.abs(word.length - tok.normToken.length) > maxDist) continue
                val d = damerauLevenshtein(tok.normToken, word, maxDist)
                if (d < bestDist) bestDist = d
                if (bestDist == 1) break
            }
            if (bestDist <= maxDist) {
                return 65 - bestDist * 15
            }
        }

        return 0
    }

    private fun expandSynonyms(token: String, normToken: String): List<Pair<String, String>> {
        val out = LinkedHashSet<Pair<String, String>>()
        val maxDist = if (normToken.length >= 5) 1 else 0
        for (group in NORMALIZED_SYNONYM_GROUPS) {
            val matchesGroup = group.any { (term, normTerm) ->
                term == token ||
                    normTerm == normToken ||
                    (normToken.length >= 3 && (term.contains(token) || normTerm.contains(normToken))) ||
                    (maxDist > 0 && kotlin.math.abs(normTerm.length - normToken.length) <= maxDist &&
                        damerauLevenshtein(normToken, normTerm, maxDist) <= maxDist)
            }
            if (matchesGroup) {
                out.addAll(group)
            }
        }
        return out.toList()
    }

    fun normalizeText(input: String): String {
        if (input.isEmpty()) return ""
        val sb = StringBuilder(input.length)
        for (ch in input.lowercase(Locale.ROOT)) {
            when (ch) {
                'ী' -> sb.append('ি')
                'ূ' -> sb.append('ু')
                'য়' -> sb.append('য')
                'ড়', 'ঢ়' -> sb.append('র')
                'ৎ' -> sb.append('ত')
                'ং' -> sb.append('ঙ')
                'ণ' -> sb.append('ন')
                'শ', 'ষ' -> sb.append('স')
                'ঃ', 'ঁ', '্' -> Unit // strip diacritics/hasant for tolerant Bangla matching
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun damerauLevenshtein(a: String, b: String, maxDist: Int): Int {
        val n = a.length
        val m = b.length
        if (kotlin.math.abs(n - m) > maxDist) return maxDist + 1
        if (n == 0) return m
        if (m == 0) return n

        var prevPrev = IntArray(m + 1)
        var prev = IntArray(m + 1) { it }
        var curr = IntArray(m + 1)

        for (i in 1..n) {
            curr[0] = i
            var rowMin = i
            val ai = a[i - 1]
            for (j in 1..m) {
                val bj = b[j - 1]
                val cost = if (ai == bj) 0 else 1
                var v = minOf(
                    prev[j] + 1,
                    curr[j - 1] + 1,
                    prev[j - 1] + cost
                )
                if (i > 1 && j > 1 && ai == b[j - 2] && a[i - 2] == bj) {
                    val trans = prevPrev[j - 2] + cost
                    if (trans < v) v = trans
                }
                curr[j] = v
                if (v < rowMin) rowMin = v
            }
            if (rowMin > maxDist) return maxDist + 1
            val tmp = prevPrev
            prevPrev = prev
            prev = curr
            curr = tmp
        }
        return prev[m]
    }
}
