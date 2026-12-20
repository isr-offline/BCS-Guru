package isr.offlineproject.bcsguru.data

import android.content.Context
import isr.offlineproject.bcsguru.model.WarCrisisTreaty
import isr.offlineproject.bcsguru.model.TimelineIncident
import org.json.JSONArray

object WarCrisisTreatyStore {

    @Volatile
    private var cachedList: List<WarCrisisTreaty>? = null

    fun getData(context: Context): List<WarCrisisTreaty> {
        cachedList?.let { return it }

        val jsonString = try {
            readAssetJson(context, "war_crisis_treaty.json")
        } catch (e: Exception) {
            "[]"
        }
        
        val jsonArray = JSONArray(jsonString)
        val list = mutableListOf<WarCrisisTreaty>()
        
        for (i in 0 until jsonArray.length()) {
            val obj = jsonArray.getJSONObject(i)
            list.add(
                WarCrisisTreaty(
                    id = obj.getString("id"),
                    title = obj.getString("title"),
                    period = obj.getString("period"),
                    description = obj.getString("description"),
                    content = obj.getString("content"),
                    icon = iconFromName(obj.getString("icon")),
                    color = colorFromString(obj.getString("color")),
                    category = obj.getString("category"),
                    incidents = parseIncidents(obj.optJSONArray("incidents"))
                )
            )
        }
        cachedList = list
        return list
    }

    private fun parseIncidents(jsonArray: JSONArray?): List<TimelineIncident> {
        if (jsonArray == null) return emptyList()
        val list = mutableListOf<TimelineIncident>()
        for (i in 0 until jsonArray.length()) {
            val obj = jsonArray.getJSONObject(i)
            list.add(
                TimelineIncident(
                    time = obj.getString("time"),
                    title = obj.getString("title"),
                    detail = obj.getString("detail")
                )
            )
        }
        return list
    }
}
