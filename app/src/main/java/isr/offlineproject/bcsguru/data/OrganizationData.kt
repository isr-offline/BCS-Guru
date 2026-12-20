package isr.offlineproject.bcsguru.data

import android.content.Context
import isr.offlineproject.bcsguru.model.Organization
import org.json.JSONArray

object OrganizationStore {

    fun getData(context: Context): List<Organization> {

        val jsonString = try {
            readAssetJson(context, "organizations.json")
        } catch (e: Exception) {
            "[]"
        }
        
        val jsonArray = JSONArray(jsonString)
        val list = mutableListOf<Organization>()
        
        for (i in 0 until jsonArray.length()) {
            val obj = jsonArray.getJSONObject(i)
            list.add(
                Organization(
                    id = obj.getString("id"),
                    title = obj.getString("title"),
                    fullName = obj.getString("fullName"),
                    established = obj.getString("established"),
                    headquarters = obj.getString("headquarters"),
                    members = obj.getString("members"),
                    description = obj.getString("description"),
                    content = obj.getString("content"),
                    icon = iconFromName(obj.getString("icon")),
                    color = colorFromString(obj.getString("color")),
                    category = obj.getString("category"),
                    objectives = parseObjectives(obj.optJSONArray("objectives")),
                    keyFacts = parseObjectives(obj.optJSONArray("keyFacts"))
                )
            )
        }
        
        return list
    }

    private fun parseObjectives(jsonArray: JSONArray?): List<String> {
        if (jsonArray == null) return emptyList()
        val list = mutableListOf<String>()
        for (i in 0 until jsonArray.length()) {
            list.add(jsonArray.getString(i))
        }
        return list
    }
}
