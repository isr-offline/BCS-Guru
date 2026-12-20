package isr.offlineproject.bcsguru.data

import android.content.Context
import isr.offlineproject.bcsguru.model.GrammarRule
import org.json.JSONArray

object BanglaGrammarStore {
    fun getRules(context: Context): List<GrammarRule> {
        return try {
            val jsonString = readAssetJson(context, "bangla_grammar.json")
            if (jsonString.isEmpty()) return emptyList()

            val jsonArray = JSONArray(jsonString)
            val rules = mutableListOf<GrammarRule>()

            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val examples = parseExamples(obj)
                
                rules.add(
                    GrammarRule(
                        id = obj.getString("id"),
                        topic = obj.getString("topic"),
                        rule = obj.getString("rule"),
                        explanation = obj.getString("explanation"),
                        technique = obj.getString("technique"),
                        examples = examples,
                        icon = iconFromName(obj.optString("icon", "MenuBook")),
                        color = colorFromString(obj.optString("color", "0xFF059669")),
                        category = obj.getString("category")
                    )
                )
            }
            rules
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }
}
