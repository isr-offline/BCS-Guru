package isr.offlineproject.bcsguru.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import isr.offlineproject.bcsguru.model.Acronym
import java.io.InputStreamReader

object AcronymStore {
    @Volatile
    private var cachedList: List<Acronym>? = null

    fun getData(context: Context): List<Acronym> {
        cachedList?.let { return it }
        return try {
            val inputStream = context.assets.open("acronyms.json")
            val reader = InputStreamReader(inputStream)
            val type = object : TypeToken<List<Acronym>>() {}.type
            val list: List<Acronym> = Gson().fromJson(reader, type) ?: emptyList()
            cachedList = list
            list
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }
}
