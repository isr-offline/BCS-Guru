package isr.offlineproject.bcsguru.data

import android.content.Context
import isr.offlineproject.bcsguru.model.DidYouKnow
import org.json.JSONArray

object DidYouKnowStore {

    @Volatile
    private var cachedFacts: List<DidYouKnow>? = null

    /**
     * Load DYK facts from did_you_know.json in assets (cached in RAM).
     */
    fun getFacts(context: Context): List<DidYouKnow> {
        cachedFacts?.let { return it }

        val json = JSONArray(readAssetJson(context, "did_you_know.json"))
        val facts = mutableListOf<DidYouKnow>()

        for (i in 0 until json.length()) {
            val obj = json.getJSONObject(i)
            facts.add(
                DidYouKnow(
                    id = obj.getString("id"),
                    title = obj.getString("title"),
                    content = obj.getString("content"),
                    category = obj.getString("category"),
                    icon = iconFromName(obj.getString("icon")),
                    color = colorFromString(obj.getString("color"))
                )
            )
        }

        cachedFacts = facts
        return facts
    }

    /**
     * For backward compatibility — returns all facts.
     */
    fun getFullList(context: Context): List<DidYouKnow> = getFacts(context)
}
