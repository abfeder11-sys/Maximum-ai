package com.example.ai

import com.example.data.local.DailyCheckInEntity
import com.example.data.local.GoalEntity
import com.example.data.local.TaskEntity
import com.example.data.model.CoachMode
import com.example.data.model.DailyThreeSlot
import com.example.data.model.GoalHorizon
import com.example.data.model.GoalLevel
import com.example.data.model.GrowthDomain
import org.json.JSONArray
import org.json.JSONObject

enum class ProposedActionType(val labelHe: String) {
    CREATE_TASK("יצירת משימה"),
    UPDATE_TASK("עדכון משימה"),
    DELETE_TASK("מחיקת משימה"),
    CREATE_DAILY_3("הגדרת Daily 3"),
    ADD_HABIT("הוספת הרגל"),
    CREATE_GOAL("יצירת מטרה"),
    START_CHALLENGE("התחלת אתגר"),
    START_FOCUS("התחלת סשן פוקוס"),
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
    val isMostImportant: Boolean = false,
    val dailyThreeSlot: String = DailyThreeSlot.NONE.name,
    val durationDays: Int = 7,
    val durationMinutes: Int = 25
)

data class CoachTurnResult(
    val reply: String,
    val proposedActions: List<ProposedAction>
)

data class SummaryAiResult(
    val learnedInsight: String,
    val tomorrowChange: String,
    val obstaclesSummary: String = "",
    val repeatingPatterns: String = "",
    val nextWeekPriorities: String = ""
)

data class CoachPlanTaskDraft(
    val id: String,
    val title: String,
    val scheduledDate: String,
    val scheduledTime: String? = null,
    val estimatedMinutes: Int = 30,
    val domain: GrowthDomain = GrowthDomain.SELF_MASTERY,
    val included: Boolean = true
)

data class CoachPlanDraft(
    val goalTitle: String,
    val goalDescription: String,
    val goalLevel: GoalLevel = GoalLevel.GOAL,
    val horizon: GoalHorizon = GoalHorizon.SHORT,
    val domain: GrowthDomain = GrowthDomain.SELF_MASTERY,
    val successMetric: String = "",
    val deadlineDate: String? = null,
    val coachSummary: String = "",
    val clarifyingQuestion: String? = null,
    val steps: List<String> = emptyList(),
    val tasks: List<CoachPlanTaskDraft> = emptyList()
)

data class AiProgressInsightResult(
    val summary: String,
    val strengths: List<String>,
    val bottleneck: String,
    val recommendation: String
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
                put("dailyThreeSlot", a.dailyThreeSlot)
                put("durationDays", a.durationDays)
                put("durationMinutes", a.durationMinutes)
            })
        }
        return arr.toString()
    }

    fun decode(json: String?): List<ProposedAction> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.getJSONObject(i)
                val title = o.optString("title").trim()
                if (title.isBlank()) return@mapNotNull null
                ProposedAction(
                    id = o.optString("id", "act_$i"),
                    type = ProposedActionType.fromKey(o.optString("type")),
                    title = title,
                    description = o.optString("description"),
                    domain = o.optString("domain", "SELF_MASTERY"),
                    scheduledDate = o.optString("scheduledDate").takeIf { it.isNotBlank() && it != "null" },
                    scheduledTime = o.optString("scheduledTime").takeIf { it.isNotBlank() && it != "null" },
                    targetTaskTitle = o.optString("targetTaskTitle").takeIf { it.isNotBlank() && it != "null" },
                    horizon = o.optString("horizon", "SHORT"),
                    isMostImportant = o.optBoolean("isMostImportant", false),
                    dailyThreeSlot = o.optString("dailyThreeSlot", DailyThreeSlot.NONE.name),
                    durationDays = o.optInt("durationDays", 7),
                    durationMinutes = o.optInt("durationMinutes", 25)
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}

object OfflineCoachFallback {
    fun buildGuidance(
        mode: CoachMode,
        userMessage: String,
        todayTasks: List<TaskEntity>,
        todayCheckIn: DailyCheckInEntity?,
        activeGoals: List<GoalEntity>
    ): CoachTurnResult {
        val openTasks = todayTasks.filter { !it.isCompleted }
        val lower = userMessage.lowercase()
        val proposals = mutableListOf<ProposedAction>()

        val reply = when {
            "עייף" in lower || "קשה" in lower || "מוצף" in lower || mode == CoachMode.RESET -> {
                val firstOpen = openTasks.firstOrNull()
                if (firstOpen != null) {
                    proposals.add(
                        ProposedAction(
                            id = "offline_${System.currentTimeMillis()}_1",
                            type = ProposedActionType.START_FOCUS,
                            title = firstOpen.title,
                            description = "סשן קצר של 15 דקות לשמירה על מומנטום בלי להעמיס",
                            durationMinutes = 15
                        )
                    )
                }
                "במצב מקומי (ללא חיבור AI): כשעייפים או מוצפים, המטרה היא לא שלמות אלא צמצום. בחר פעולה אחת של 10–15 דקות או הפעל 'יום מינימום' ושחרר את השאר למחר."
            }
            "דוחה" in lower || "פוקוס" in lower || mode == CoachMode.FOCUS -> {
                val target = openTasks.firstOrNull()?.title ?: "הצעד הראשון במשימה שלך"
                proposals.add(
                    ProposedAction(
                        id = "offline_${System.currentTimeMillis()}_2",
                        type = ProposedActionType.START_FOCUS,
                        title = target,
                        description = "התחל ב-15 דקות נקיות מהסחות",
                        durationMinutes = 15
                    )
                )
                "במצב מקומי (ללא חיבור AI): דחיינות לרוב מצביעה על משימה גדולה מדי או לא מוגדרת. פרק אותה לצעד של 15 דקות והתחל טיימר מיקוד."
            }
            mode == CoachMode.MORNING || "daily 3" in lower || "תכנן" in lower -> {
                if (activeGoals.isNotEmpty()) {
                    val g = activeGoals.first()
                    proposals.add(
                        ProposedAction(
                            id = "offline_${System.currentTimeMillis()}_3",
                            type = ProposedActionType.CREATE_DAILY_3,
                            title = "צעד של 20 דקות למען: ${g.title}",
                            description = "מקדם מטרה ארוכת טווח",
                            domain = g.domain,
                            dailyThreeSlot = DailyThreeSlot.FUTURE.name
                        )
                    )
                }
                "במצב מקומי (ללא חיבור AI): בוקר חזק מתחיל בשלוש בחירות ברורות — אחת לעתיד, אחת לאחריות ואחת לעצמך. נותרו לך ${openTasks.size} משימות פתוחות להיום."
            }
            else -> {
                val energyNote = todayCheckIn?.let { "אנרגיה מדווחת: ${it.energyLevel}/5. " } ?: ""
                "מצב לא מקוון: שירות ה-AI כרגע לא זמין (${energyNote}משימות פתוחות להיום: ${openTasks.size}). תוכל לנהל משימות, Daily 3, מטרות, הרגלים, יומן וטיימר מיקוד באופן מלא במכשיר."
            }
        }
        return CoachTurnResult(reply = reply, proposedActions = proposals)
    }
}
