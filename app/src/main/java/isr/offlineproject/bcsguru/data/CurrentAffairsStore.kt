package isr.offlineproject.bcsguru.data

import android.content.Context
import isr.offlineproject.bcsguru.model.CurrentAffair
import isr.offlineproject.bcsguru.model.FlowchartStep
import isr.offlineproject.bcsguru.model.TimelineEvent
import org.json.JSONArray
import org.json.JSONObject

object CurrentAffairsStore {

    fun getAffairs(context: Context): List<CurrentAffair> {
        return try {
            val jsonString = readAssetJson(context, "current_affairs.json")
            if (jsonString.isEmpty()) return emptyList()

            val jsonArray = JSONArray(jsonString)
            val affairs = mutableListOf<CurrentAffair>()

            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                
                val flowchart = parseFlowchart(obj.optString("flowchart", ""))
                val timeline = parseTimeline(obj.optString("timeline", ""))

                affairs.add(
                    CurrentAffair(
                        id = obj.getString("id"),
                        title = obj.getString("title"),
                        date = obj.getString("date"),
                        category = obj.getString("category"),
                        summary = obj.getString("summary"),
                        details = obj.getString("details"),
                        flowchart = flowchart,
                        timeline = timeline,
                        color = colorFromString(obj.optString("color", "0xFF6366F1"))
                    )
                )
            }
            affairs
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    private fun parseFlowchart(input: String): List<FlowchartStep> {
        if (input.isEmpty()) return emptyList()
        return input.split("|").mapNotNull { part ->
            val colonIndex = part.indexOf(":")
            if (colonIndex != -1) {
                FlowchartStep(
                    step = part.substring(0, colonIndex).trim(),
                    description = part.substring(colonIndex + 1).trim()
                )
            } else null
        }
    }

    private fun parseTimeline(input: String): List<TimelineEvent> {
        if (input.isEmpty()) return emptyList()
        return input.split("|").mapNotNull { part ->
            val firstColon = part.indexOf(":")
            val secondColon = part.indexOf(":", firstColon + 1)
            if (firstColon != -1 && secondColon != -1) {
                TimelineEvent(
                    time = part.substring(0, firstColon).trim(),
                    title = part.substring(firstColon + 1, secondColon).trim(),
                    detail = part.substring(secondColon + 1).trim()
                )
            } else if (firstColon != -1) {
                // Fallback for time: title format
                TimelineEvent(
                    time = part.substring(0, firstColon).trim(),
                    title = part.substring(firstColon + 1).trim(),
                    detail = ""
                )
            } else null
        }
    }


}
