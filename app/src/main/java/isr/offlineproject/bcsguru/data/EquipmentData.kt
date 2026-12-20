package isr.offlineproject.bcsguru.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import isr.offlineproject.bcsguru.model.Equipment
import org.json.JSONArray
import org.json.JSONObject

object EquipmentStore {

    fun loadEquipment(context: Context): List<Equipment> {

        return try {
            val jsonString = readAssetJson(context, "equipment.json")
            val jsonArray = JSONArray(jsonString)
            val list = mutableListOf<Equipment>()

            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                list.add(
                    Equipment(
                        id = obj.getString("id"),
                        title = obj.getString("title"),
                        subtitle = obj.getString("subtitle"),
                        origin = obj.getString("origin"),
                        developer = obj.getString("developer"),
                        category = obj.getString("category"),
                        description = obj.getString("description"),
                        content = obj.getString("content"),
                        icon = iconFromName(obj.getString("icon")),
                        color = colorFromString(obj.getString("color")),
                        specs = parseSpecs(obj.optJSONObject("specs")),
                        keyFacts = parseList(obj.optJSONArray("keyFacts")),
                        usage = obj.optString("usage", "")
                    )
                )
            }
            list
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    private fun parseSpecs(obj: JSONObject?): Map<String, String> {
        if (obj == null) return emptyMap()
        val map = mutableMapOf<String, String>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            map[key] = obj.getString(key)
        }
        return map
    }

    private fun parseList(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        val list = mutableListOf<String>()
        for (i in 0 until array.length()) {
            list.add(array.getString(i))
        }
        return list
    }
}
