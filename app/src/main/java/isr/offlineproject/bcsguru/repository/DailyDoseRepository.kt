package isr.offlineproject.bcsguru.repository

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import isr.offlineproject.bcsguru.model.DailyDose
import isr.offlineproject.bcsguru.model.DoseType
import java.io.IOException

class DailyDoseRepository(private val context: Context) {
    private var allDoses: List<DailyDose> = emptyList()
    private val gson = Gson()
    private val userDosesFile = java.io.File(context.filesDir, "user_daily_doses.json")

    @Volatile
    private var initialized = false

    suspend fun initialize() {
        if (initialized) return
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            // Double-checked locking: initialize() is called concurrently from
            // initializeRepositories and loadAllData's plan fast boot — both
            // may pass the first @Volatile check, so guard the body too.
            synchronized(this@DailyDoseRepository) {
                if (initialized) return@withContext
                loadDoses()
                initialized = true
            }
        }
    }

    private fun loadDoses() {
        val assetDoses: List<DailyDose> = try {
            val jsonString = context.assets.open("daily_doses.json").bufferedReader().use { it.readText() }
            val listType = object : TypeToken<List<DailyDose>>() {}.type
            gson.fromJson(jsonString, listType) ?: emptyList()
        } catch (e: Exception) { // Catch all parsing/IO exceptions
            createMockDoses()
        }

        val userDoses: List<DailyDose> = if (userDosesFile.exists()) {
            try {
                val listType = object : TypeToken<List<DailyDose>>() {}.type
                gson.fromJson(userDosesFile.readText(), listType) ?: emptyList()
            } catch (e: Exception) {
                emptyList()
            }
        } else emptyList()

        allDoses = (assetDoses + userDoses).distinctBy { it.id }
        if (allDoses.isEmpty()) allDoses = createMockDoses()
    }

    fun addDailyDoses(newDoses: List<DailyDose>) {
        val existingUser = if (userDosesFile.exists()) {
            try {
                val listType = object : TypeToken<List<DailyDose>>() {}.type
                gson.fromJson<List<DailyDose>>(userDosesFile.readText(), listType) ?: emptyList()
            } catch (e: Exception) {
                emptyList()
            }
        } else emptyList()

        val updatedUser = existingUser + newDoses
        userDosesFile.writeText(gson.toJson(updatedUser))
        loadDoses()
        // New doses should appear on the home-screen widgets right away.
        isr.offlineproject.bcsguru.service.BCSGuruWidget.requestUpdate(context)
        isr.offlineproject.bcsguru.service.BCSGuruInfoWidget.requestUpdate(context)
    }


    private fun createMockDoses(): List<DailyDose> {
        return listOf(
            DailyDose("1", DoseType.VOCABULARY, "Persistence", "অধ্যবসায়", "Firm or obstinate continuance in a course of action"),
            DailyDose("2", DoseType.TIP, "প্রস্তুতি টিপস", "প্রতিদিন ১টি বিগত বছরের প্রশ্ন সমাধান করুন।"),
            DailyDose("3", DoseType.SPELLING, "সঠিক বানান", "মুমূর্ষু", "সবগুলো 'উ' কার, মাঝখানেরটি 'ঊ' কার")
        )
    }

    fun getRandomDose(type: DoseType, excludeId: String? = null): DailyDose? {
        val typeDoses = allDoses.filter { it.type == type }
        if (typeDoses.isEmpty()) return null
        
        val candidates = typeDoses.filter { it.id != excludeId }
        
        return if (candidates.isNotEmpty()) {
            candidates.shuffled().first()
        } else {
            // If only one exists or all are excluded, return the original one
            typeDoses.first()
        }
    }

    fun getDosesByType(type: DoseType): List<DailyDose> {
        return allDoses.filter { it.type == type }
    }


    
    fun getDailyDoses(): List<DailyDose> {
        // Simple logic: Get one of each type for today
        return isr.offlineproject.bcsguru.model.DoseType.values().mapNotNull { type ->
            getRandomDose(type)
        }
    }

    fun getDailyDosesByCategory(category: String): List<DailyDose> {
        return isr.offlineproject.bcsguru.model.DoseType.values()
            .filter { it.getCategory() == category }
            .mapNotNull { type -> getRandomDose(type) }
    }

    fun getTotalDosesCount(): Int {
        return allDoses.size
    }

    fun getAllDailyDoses(): List<DailyDose> {
        return allDoses
    }
}
