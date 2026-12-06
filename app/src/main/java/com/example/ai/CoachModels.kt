package com.example.ai

import org.json.JSONArray
import org.json.JSONObject

enum class ProposedActionType(val labelHe: String) {
    CREATE_TASK("יצירת משימה"),
    UPDATE_TASK("עדכון משימה"),
    DELETE_TASK("מחיקת משימה"),
    ADD_HABIT("הוספת הרגל"),
    CREATE_GOAL("יצירת מטרה"),
    SAVE_FACT("שמירת עובדה אישית"),
    SAVE_INSIGHT("שמירת תובנה מאושרת"),
    SAVE_HYPOTHESIS("שמירת השערה לבדיקה"),
    PLAN_TOMORROW("הוספה לתוכנית מחר");

    companion object {
        fun fromKey(key: String?): ProposedActionType {
            return entries.firstOrNull { it.name == key } ?: CREATE_TASK
        }
    }
}

data class ProposedAction(
    val id: String,
    val type: ProposedActionType,
    val title: String,
    val description: String = "",
    val domain: String = "SELF_MASTERY",
    val scheduledDate: String? = null,
    val scheduledTime: String? = null,
    val targetTaskTitle: String? = null,
    val horizon: String = "SHORT",
    val isMostImportant: Boolean = false
)

data class CoachTurnResult(
    val reply: String,
    val proposedActions: List<ProposedAction>
)

data class SummaryAiResult(
    val learnedInsight: String,
    val tomorrowChange: String
)

object ProposedActionJson {
    fun encode(actions: List<ProposedAction>): String? {
        if (actions.isEmpty()) return null
        val arr = JSONArray()
        actions.forEach { a ->
            arr.put(JSONObject().apply {
                put("id", a.id)
                put("type", a.type.name)
                put("title", a.title)
                put("description", a.description)
                put("domain", a.domain)
                put("scheduledDate", a.scheduledDate)
                put("scheduledTime", a.scheduledTime)
                put("targetTaskTitle", a.targetTaskTitle)
                put("horizon", a.horizon)
                put("isMostImportant", a.isMostImportant)
            })
        }
        return arr.toString()
    }

    fun decode(json: String?): List<ProposedAction> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                ProposedAction(
                    id = o.optString("id", "act_$i"),
                    type = ProposedActionType.fromKey(o.optString("type")),
                    title = o.optString("title"),
                    description = o.optString("description"),
                    domain = o.optString("domain", "SELF_MASTERY"),
                    scheduledDate = o.optString("scheduledDate").takeIf { it.isNotBlank() && it != "null" },
                    scheduledTime = o.optString("scheduledTime").takeIf { it.isNotBlank() && it != "null" },
                    targetTaskTitle = o.optString("targetTaskTitle").takeIf { it.isNotBlank() && it != "null" },
                    horizon = o.optString("horizon", "SHORT"),
                    isMostImportant = o.optBoolean("isMostImportant", false)
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
