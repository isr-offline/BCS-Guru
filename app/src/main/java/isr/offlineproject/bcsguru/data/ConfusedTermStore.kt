package isr.offlineproject.bcsguru.data

import android.content.Context
import isr.offlineproject.bcsguru.model.ConfusedTerm
import isr.offlineproject.bcsguru.model.ComparisonRow
import org.json.JSONArray

object ConfusedTermStore {

    fun getData(context: Context): List<ConfusedTerm> {

        val jsonString = try {
            readAssetJson(context, "confused_terms.json")
        } catch (e: Exception) {
            "[]"
        }
        
        val jsonArray = JSONArray(jsonString)
        val list = mutableListOf<ConfusedTerm>()
        
        for (i in 0 until jsonArray.length()) {
            val obj = jsonArray.getJSONObject(i)
            list.add(
                ConfusedTerm(
                    id = obj.getString("id"),
                    title = obj.getString("title"),
                    term1 = obj.getString("term1"),
                    term2 = obj.getString("term2"),
                    description = obj.getString("description"),
                    info = obj.getString("info"),
                    comparisons = parseComparisons(obj.getJSONArray("comparisons")),
                    category = obj.optString("category", "General"),
                    icon = obj.optString("icon", "CompareArrows"),
                    color = obj.optString("color", "0xFF6366F1")
                )
            )
        }
        
        return list
    }

    private fun parseComparisons(jsonArray: JSONArray): List<ComparisonRow> {
        val list = mutableListOf<ComparisonRow>()
        for (i in 0 until jsonArray.length()) {
            val obj = jsonArray.getJSONObject(i)
            list.add(
                ComparisonRow(
                    property = obj.getString("property"),
                    val1 = obj.getString("val1"),
                    val2 = obj.getString("val2")
                )
            )
        }
        return list
    }


}
