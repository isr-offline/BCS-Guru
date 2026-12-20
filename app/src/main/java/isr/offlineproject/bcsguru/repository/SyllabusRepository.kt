package isr.offlineproject.bcsguru.repository

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import isr.offlineproject.bcsguru.model.SyllabusNode
import isr.offlineproject.bcsguru.model.LearningContent
import java.io.IOException

class SyllabusRepository(private val context: Context) {
    private var syllabusTree: List<SyllabusNode> = emptyList()
    private val userSyllabusFile = java.io.File(context.filesDir, "user_syllabus.json")
    // Disk cache of the parsed asset syllabus — cold starts skip the asset
    // stream + Gson parse of syllabus.json when nothing changed. Stamped by
    // (app versionCode + asset byte length), so any app update or asset change
    // invalidates it automatically. User-custom topics live in a separate file
    // and are merged in after the cache load, so the cache stays valid.
    private val syllabusCacheFile = java.io.File(context.filesDir, "syllabus_cache.json")
    private val pdfLibraryFile = java.io.File(context.filesDir, "pdf_library.json")
    private var pdfLibrary: MutableMap<String, MutableList<isr.offlineproject.bcsguru.model.PdfResource>> = mutableMapOf()
    private var globalPdfLibrary: List<isr.offlineproject.bcsguru.model.PdfLibrarySubject> = emptyList()
    private var questionBankLibrary: List<isr.offlineproject.bcsguru.model.PdfLibrarySubject> = emptyList()
    private var proBookLibrary: List<isr.offlineproject.bcsguru.model.PdfLibrarySubject> = emptyList()

    @Volatile
    private var initialized = false

    suspend fun initialize() {
        if (initialized) return
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            // Double-checked locking: initialize() is called concurrently from
            // initializeRepositories and loadAllData's plan fast boot — both
            // may pass the first @Volatile check, so guard the body too.
            synchronized(this@SyllabusRepository) {
                if (initialized) return@withContext
                loadSyllabus()
                loadPdfLibrary()
                loadGlobalPdfLibrary()
                loadQuestionBankLibrary()
                loadProBookLibrary()
                initialized = true
            }
        }
    }

    fun reload() {
        loadSyllabus()
        loadPdfLibrary()
    }

    /**
     * Stamp identifying the current asset syllabus: app version + asset size.
     * Cheap to compute (no content read), invalidates the cache on any app
     * update and on most asset changes.
     */
    private fun syllabusCacheStamp(): String = try {
        val len = context.assets.openFd("syllabus.json").length
        val versionCode = context.packageManager
            .getPackageInfo(context.packageName, 0).versionCode
        "${versionCode}_$len"
    } catch (e: Exception) {
        "invalid"
    }

    /**
     * Load the asset syllabus, preferring the disk cache. The cache holds the
     * raw asset JSON under a one-line stamp; when the stamp matches we skip the
     * asset stream + parse entirely and only run one fast filesDir read.
     */
    private fun assetSyllabus(): List<SyllabusNode> {
        val listType = object : TypeToken<List<SyllabusNode>>() {}.type
        val stamp = syllabusCacheStamp()
        if (syllabusCacheFile.exists()) {
            try {
                val text = syllabusCacheFile.readText()
                val nl = text.indexOf('\n')
                if (nl > 0 && text.substring(0, nl) == stamp) {
                    return Gson().fromJson(text.substring(nl + 1), listType) ?: emptyList()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        return try {
            val jsonString = context.assets.open("syllabus.json").bufferedReader().use { it.readText() }
            val parsed = Gson().fromJson<List<SyllabusNode>>(jsonString, listType) ?: emptyList()
            try {
                syllabusCacheFile.writeText("$stamp\n$jsonString")
            } catch (e: Exception) {
                e.printStackTrace()
            }
            parsed
        } catch (ioException: IOException) {
            ioException.printStackTrace()
            emptyList()
        }
    }

    data class SyllabusTopicMatch(
        val fullPath: List<String>,
        val subject: String,
        val cleanSubject: String,
        val category: String,
        val subcategory: String,
        val topic: String
    )

    private fun loadSyllabus() {
        val assetSyllabus = assetSyllabus()

        val userSyllabus: List<SyllabusNode> = if (userSyllabusFile.exists()) {
            try {
                val jsonString = userSyllabusFile.readText()
                val listType = object : TypeToken<List<SyllabusNode>>() {}.type
                val rawUser: List<SyllabusNode> = Gson().fromJson(jsonString, listType) ?: emptyList()
                cleanCorruptedUserSyllabus(rawUser, assetSyllabus)
            } catch (e: Exception) {
                e.printStackTrace()
                emptyList()
            }
        } else emptyList()

        syllabusTree = mergeSyllabi(assetSyllabus, userSyllabus)
    }

    private fun stripNumberPrefix(text: String): String {
        return text.replace(Regex("^[০-৯0-9]+\\.\\s*"), "").trim()
    }

    private fun normalizeTopic(text: String): String {
        return text
            .replace(Regex("^[0-9০-৯]+\\.\\s*"), "")
            .replace("(", "").replace(")", "")
            .replace(Regex("\\s+(ও|এবং|&|and)\\s+", RegexOption.IGNORE_CASE), " ")
            .replace("&", "")
            .replace("-", "").replace("–", "").replace("—", "").replace("/", "")
            .replace(" ", "")
            .trim()
            .lowercase()
    }

    /**
     * Flattens the syllabus tree to collect all leaf topics with their 4-level hierarchy:
     * Subject > Category > Subcategory > Topic.
     */
    fun getAllLeafTopics(nodes: List<SyllabusNode>? = null): List<SyllabusTopicMatch> {
        val rootNodes = nodes ?: getSyllabusTree()
        val result = mutableListOf<SyllabusTopicMatch>()
        for (subjectNode in rootNodes) {
            val subject = subjectNode.title
            val cleanSubject = stripNumberPrefix(subject)

            fun traverse(node: SyllabusNode, path: List<String>) {
                val currentPath = path + node.title
                if (node.isTopic || node.children.isNullOrEmpty()) {
                    val category = if (currentPath.size >= 2) currentPath[1] else cleanSubject
                    val subcategory = if (currentPath.size >= 3) currentPath[2] else category
                    val topic = currentPath.last()
                    result.add(
                        SyllabusTopicMatch(
                            fullPath = currentPath,
                            subject = subject,
                            cleanSubject = cleanSubject,
                            category = category,
                            subcategory = subcategory,
                            topic = topic
                        )
                    )
                } else {
                    node.children?.forEach { child ->
                        traverse(child, currentPath)
                    }
                }
            }

            subjectNode.children?.forEach { child ->
                traverse(child, listOf(subject))
            }
        }
        return result
    }

    /**
     * Matches an incoming topic name against the existing syllabus hierarchy.
     * Searches within [subjectHint] first if provided, then searches across all subjects.
     */
    fun findMatchingTopic(topicName: String, subjectHint: String? = null): SyllabusTopicMatch? {
        val cleanQuery = stripNumberPrefix(topicName).trim()
        if (cleanQuery.isBlank()) return null
        val normQuery = normalizeTopic(cleanQuery)
        val baseQuery = cleanQuery.substringBefore("(").trim()
        val normBaseQuery = normalizeTopic(baseQuery)

        val allLeaves = getAllLeafTopics()
        if (allLeaves.isEmpty()) return null

        val cleanSubjectHint = subjectHint?.let { stripNumberPrefix(it).trim() }
            ?.takeIf { it.isNotBlank() && !it.equals("General", ignoreCase = true) }

        val primaryCandidates = if (cleanSubjectHint != null) {
            allLeaves.filter {
                val cleanSubj = stripNumberPrefix(it.subject)
                cleanSubj.equals(cleanSubjectHint, ignoreCase = true) ||
                cleanSubj.contains(cleanSubjectHint, ignoreCase = true) ||
                cleanSubjectHint.contains(cleanSubj, ignoreCase = true)
            }
        } else emptyList()

        fun matchIn(candidates: List<SyllabusTopicMatch>): SyllabusTopicMatch? {
            if (candidates.isEmpty()) return null

            // Tier 1: Exact match (case-insensitive)
            candidates.find { stripNumberPrefix(it.topic).equals(cleanQuery, ignoreCase = true) }?.let { return it }

            // Tier 2: Normalized exact match
            candidates.find { normalizeTopic(it.topic) == normQuery }?.let { return it }

            // Tier 3: Base name match (stripping parentheses)
            candidates.find {
                val baseCandidate = it.topic.substringBefore("(").trim()
                val normBaseCand = normalizeTopic(baseCandidate)
                normBaseCand == normBaseQuery || normBaseCand == normQuery
            }?.let { return it }

            // Tier 4: Query contains candidate base or candidate base contains query
            val containmentMatches = candidates.filter {
                val normCand = normalizeTopic(it.topic)
                val baseCand = normalizeTopic(it.topic.substringBefore("(").trim())
                normCand.contains(normQuery) || normQuery.contains(normCand) ||
                baseCand.contains(normBaseQuery) || normBaseQuery.contains(baseCand)
            }
            if (containmentMatches.isNotEmpty()) {
                return containmentMatches.minByOrNull {
                    Math.abs(normalizeTopic(it.topic).length - normQuery.length)
                }
            }

            return null
        }

        return matchIn(primaryCandidates) ?: matchIn(allLeaves)
    }

    /**
     * Cleans up corrupted entries in user_syllabus.json where direct child topics were
     * erroneously added under subjects by previous faulty imports.
     */
    private fun cleanCorruptedUserSyllabus(
        userNodes: List<SyllabusNode>,
        assetNodes: List<SyllabusNode>
    ): List<SyllabusNode> {
        if (userNodes.isEmpty()) return userNodes
        var modified = false
        val assetLeafTopics = getAllLeafTopics(assetNodes)

        val cleaned = userNodes.mapNotNull { userSubject ->
            val cleanSubject = stripNumberPrefix(userSubject.title)
            val validChildren = userSubject.children?.filter { child ->
                if (child.isTopic || child.children.isNullOrEmpty()) {
                    // Check if this direct child topic matches an existing topic in assetSyllabus
                    val matchesAsset = assetLeafTopics.any { leaf ->
                        stripNumberPrefix(leaf.subject).equals(cleanSubject, ignoreCase = true) &&
                        (stripNumberPrefix(leaf.topic).equals(stripNumberPrefix(child.title), ignoreCase = true) ||
                         normalizeTopic(leaf.topic) == normalizeTopic(child.title))
                    }
                    if (matchesAsset) {
                        modified = true
                        false // Drop this bogus direct child topic!
                    } else {
                        true
                    }
                } else {
                    true
                }
            }

            if (validChildren.isNullOrEmpty() && !userSubject.children.isNullOrEmpty()) {
                modified = true
                null
            } else {
                userSubject.copy(children = validChildren)
            }
        }

        if (modified) {
            try {
                userSyllabusFile.writeText(Gson().toJson(cleaned))
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        return cleaned
    }

    private fun mergeSyllabi(base: List<SyllabusNode>, custom: List<SyllabusNode>): List<SyllabusNode> {
        val merged = base.toMutableList()
        custom.forEach { customNode ->
            val cleanCustomTitle = stripNumberPrefix(customNode.title)
            val index = merged.indexOfFirst { stripNumberPrefix(it.title) == cleanCustomTitle }
            if (index != -1) {
                // Merge children if overlapping subject/category
                val baseNode = merged[index]
                merged[index] = baseNode.copy(
                    children = mergeSyllabi(baseNode.children ?: emptyList(), customNode.children ?: emptyList())
                )
            } else {
                merged.add(customNode)
            }
        }
        return merged
    }

    fun getSyllabusTree(): List<SyllabusNode> {
        if (syllabusTree.isEmpty()) {
            loadSyllabus()
        }
        return syllabusTree
    }

    fun addCustomTopic(path: List<String>) {
        if (path.isEmpty()) return
        
        val userSyllabus = if (userSyllabusFile.exists()) {
            try {
                val jsonString = userSyllabusFile.readText()
                val listType = object : TypeToken<List<SyllabusNode>>() {}.type
                Gson().fromJson(jsonString, listType) ?: emptyList<SyllabusNode>()
            } catch (e: Exception) {
                emptyList<SyllabusNode>()
            }
        } else emptyList<SyllabusNode>()

        val updatedUserSyllabus = addToNodeList(userSyllabus, path)
        userSyllabusFile.writeText(Gson().toJson(updatedUserSyllabus))
        loadSyllabus() // Reload the merged tree
    }

    private fun addToNodeList(nodes: List<SyllabusNode>, path: List<String>): List<SyllabusNode> {
        if (path.isEmpty()) return nodes
        val head = path[0]
        val cleanHead = stripNumberPrefix(head)
        
        val mutableNodes = nodes.toMutableList()
        val index = mutableNodes.indexOfFirst { stripNumberPrefix(it.title) == cleanHead }
        
        if (index != -1) {
            val existing = mutableNodes[index]
            if (path.size == 1) return nodes // Already exists
            mutableNodes[index] = existing.copy(
                children = addToNodeList(existing.children ?: emptyList(), path.drop(1))
            )
        } else {
            if (path.size == 1) {
                mutableNodes.add(SyllabusNode(title = head, isTopic = true))
            } else {
                mutableNodes.add(SyllabusNode(
                    title = head,
                    isTopic = false,
                    children = addToNodeList(emptyList(), path.drop(1))
                ))
            }
        }
        return mutableNodes
    }


    private fun loadGlobalPdfLibrary() {
        try {
            val jsonString = context.assets.open("pdf_library.json").bufferedReader().use { it.readText() }
            val listType = object : TypeToken<List<isr.offlineproject.bcsguru.model.PdfLibrarySubject>>() {}.type
            globalPdfLibrary = Gson().fromJson(jsonString, listType) ?: emptyList()
        } catch (e: Exception) {
            e.printStackTrace()
            globalPdfLibrary = emptyList()
        }
    }

    fun getGlobalPdfLibrary(): List<isr.offlineproject.bcsguru.model.PdfLibrarySubject> {
        if (globalPdfLibrary.isEmpty()) {
            loadGlobalPdfLibrary()
        }
        return globalPdfLibrary
    }

    private fun loadQuestionBankLibrary() {
        try {
            val jsonString = context.assets.open("question_bank_library.json").bufferedReader().use { it.readText() }
            val listType = object : TypeToken<List<isr.offlineproject.bcsguru.model.PdfLibrarySubject>>() {}.type
            questionBankLibrary = Gson().fromJson(jsonString, listType) ?: emptyList()
        } catch (e: Exception) {
            e.printStackTrace()
            questionBankLibrary = emptyList()
        }
    }

    fun getQuestionBankLibrary(): List<isr.offlineproject.bcsguru.model.PdfLibrarySubject> {
        if (questionBankLibrary.isEmpty()) {
            loadQuestionBankLibrary()
        }
        return questionBankLibrary
    }

    private fun loadProBookLibrary() {
        try {
            val jsonString = context.assets.open("pro_book_library.json").bufferedReader().use { it.readText() }
            val listType = object : TypeToken<List<isr.offlineproject.bcsguru.model.PdfLibrarySubject>>() {}.type
            proBookLibrary = Gson().fromJson(jsonString, listType) ?: emptyList()
        } catch (e: Exception) {
            e.printStackTrace()
            proBookLibrary = emptyList()
        }
    }

    fun getProBookLibrary(): List<isr.offlineproject.bcsguru.model.PdfLibrarySubject> {
        if (proBookLibrary.isEmpty()) {
            loadProBookLibrary()
        }
        return proBookLibrary
    }

    private fun loadPdfLibrary() {
        if (pdfLibraryFile.exists()) {
            try {
                val jsonString = pdfLibraryFile.readText()
                val type = object : TypeToken<MutableMap<String, MutableList<isr.offlineproject.bcsguru.model.PdfResource>>>() {}.type
                pdfLibrary = Gson().fromJson(jsonString, type) ?: mutableMapOf()
            } catch (e: Exception) {
                e.printStackTrace()
                pdfLibrary = mutableMapOf()
            }
        }
    }

    fun getPdfsForTopic(topic: String): List<isr.offlineproject.bcsguru.model.PdfResource> {
        return pdfLibrary[topic] ?: emptyList()
    }

    fun addPdf(topic: String, pdf: isr.offlineproject.bcsguru.model.PdfResource) {
        val list = pdfLibrary.getOrPut(topic) { mutableListOf() }
        list.add(pdf)
        savePdfLibrary()
    }

    fun renamePdf(topic: String, pdfId: String, newName: String) {
        val list = pdfLibrary[topic] ?: return
        val index = list.indexOfFirst { it.id == pdfId }
        if (index != -1) {
            val old = list[index]
            list[index] = old.copy(title = newName)
            savePdfLibrary()
        }
    }

    fun removePdf(topic: String, pdfId: String) {
        val list = pdfLibrary[topic] ?: return
        if (list.removeAll { it.id == pdfId }) {
            savePdfLibrary()
        }
    }

    private fun savePdfLibrary() {
        try {
            pdfLibraryFile.writeText(Gson().toJson(pdfLibrary))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Collects ALL user-added PDFs across every topic and returns them
     * grouped into a single "My PDFs" subject for the home-screen library.
     */
    fun getAllUserPdfs(): List<isr.offlineproject.bcsguru.model.PdfLibrarySubject> {
        val allPdfs = mutableListOf<isr.offlineproject.bcsguru.model.PdfBook>()
        for ((topic, pdfs) in pdfLibrary) {
            for (pdf in pdfs) {
                // Show topic as subtitle in the title so the user knows where it lives
                val displayTitle = if (pdf.title.length > 40) pdf.title.take(40) + "…" else pdf.title
                allPdfs.add(
                    isr.offlineproject.bcsguru.model.PdfBook(
                        id = pdf.id,
                        title = "$displayTitle\n($topic)",
                        uri = pdf.uri,
                        startPage = pdf.startPage
                    )
                )
            }
        }
        if (allPdfs.isEmpty()) return emptyList()
        return listOf(
            isr.offlineproject.bcsguru.model.PdfLibrarySubject(
                subject = "My PDFs",
                books = allPdfs
            )
        )
    }

    // Removed getLearningContent as it is replaced by PDF library
    fun getLearningContent(topicPath: String): LearningContent? {
        return null 
    }

    fun clearUserSyllabus() {
        if (userSyllabusFile.exists()) {
            userSyllabusFile.delete()
        }
        loadSyllabus()
    }
}
