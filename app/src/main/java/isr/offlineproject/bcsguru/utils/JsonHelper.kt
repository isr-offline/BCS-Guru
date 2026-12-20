package isr.offlineproject.bcsguru.utils

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import isr.offlineproject.bcsguru.model.Question
import java.io.IOException

object JsonHelper {
    fun loadQuestions(context: Context): List<Question> {
        val jsonString: String
        try {
            jsonString = context.assets.open("questions.json").bufferedReader().use { it.readText() }
        } catch (ioException: IOException) {
            ioException.printStackTrace()
            return emptyList()
        }

        val listType = object : TypeToken<List<Question>>() {}.type
        return Gson().fromJson(jsonString, listType)
    }
}
