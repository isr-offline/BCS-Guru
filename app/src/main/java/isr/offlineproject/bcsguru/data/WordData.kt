package isr.offlineproject.bcsguru.data

import android.content.Context
import isr.offlineproject.bcsguru.model.Word
import org.json.JSONArray
import java.io.IOException

object WordStore {

    @Volatile
    private var cachedWords: List<Word>? = null

    /**
     * Load words from learn_words.json in assets.
     * Parsed once, then cached — this is called on the main thread (feed build,
     * word list screens), so repeated asset reads would stall scrolling/refresh.
     */
    fun getWords(context: Context): List<Word> {
        cachedWords?.let { return it }

        val words = mutableListOf<Word>()
        try {
            val jsonString = context.assets.open("learn_words.json").bufferedReader().use { it.readText() }
            val jsonArray = JSONArray(jsonString)

            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                words.add(
                    Word(
                        id = obj.getString("id"),
                        word = obj.getString("word"),
                        meaning = obj.getString("meaning"),
                        synonyms = obj.getString("synonyms"),
                        antonyms = obj.getString("antonyms"),
                        story = obj.getString("story"),
                        category = obj.getString("category"),
                        icon = obj.getString("icon"),
                        color = obj.getString("color").replace("0x", "").replace("0X", "").toLong(16)
                    )
                )
            }
        } catch (e: IOException) {
            e.printStackTrace()
        }

        if (words.isNotEmpty()) cachedWords = words
        return words
    }
}
