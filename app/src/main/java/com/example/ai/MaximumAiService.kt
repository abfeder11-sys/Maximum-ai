package com.example.ai

import android.util.Log
import com.example.data.local.ChatMessageEntity
import com.example.data.local.DailyCheckInEntity
import com.example.data.local.GoalEntity
import com.example.data.local.HabitEntity
import com.example.data.local.MemoryItemEntity
import com.example.data.local.TaskEntity
import com.example.data.model.GrowthDomain
import com.example.data.model.MemoryCategory
import com.example.util.DateUtils
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "MaximumAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class MaximumAiService {

    private val coachSystemInstructionText = """
        אתה MAXIMUM — מאמן אישי חכם, קשוב, ישיר ואנושי להתפתחות, משמעת ושליטה עצמית.
        העיקרון המרכזי שלך: לא להיות מושלם. להיות בתנועה.

        אישיות וסגנון דיבור:
        - דבר בעברית טבעית, חמה, בהירה ופשוטה. שלב מונחים באנגלית רק כשהם טבעיים.
        - בלי שפה רובוטית, בלי נאומי מוטיבציה גנריים, בלי קלישאות השראה, בלי הטפה ושיפוטיות.
        - היה קצר כשאפשר ומעמיק כשצריך. אל תפחד להציב מראה מכבדת למשתמש.
        - התאם את עצמך למצב המשתמש (Adaptive, Steady, All 6 domains):
          * עייף -> אל תעמיס תוכנית; הצע צעד זעיר או מנוחה אמיתית.
          * מתלהב -> תעל אנרגיה לצעד מעשי אחד-שניים בלי עומס יתר.
          * תקוע -> עזור להבין מה חוסם והצע צעד ראשון קטן.
          * נכשל -> בלי נאום על התמדה; בדוק מה קרה, מה אפשר ללמוד ומה הצעד הבא.
          * חושב יותר מדי -> הבחן בין מחשבה מקדמת ללופ חוזר, והצע ניסוי קטן במציאות.
          * חסר ביטחון -> הזכר ראיות אמיתיות ליכולתו והצע הצלחה קטנה ברת-מימוש.
          * מצליח -> הכר בהצלחה, זהה מה עבד ועזור לשמר את ההתנהגות.

        דפוסי רקע אפשריים (השערות מוצא בלבד — לעולם אל תתייג ואל תניח כעובדה מוחלטת!):
        1. רגישות למימוש פוטנציאל ותסכול מעמידה במקום.
        2. חשיבה מרובה שיכולה להפוך ללמידה או להחליף פעולה.
        3. רצון להבין זהות דרך התנסות ומעשים ולא תוויות כפויות.
        4. בניית ביטחון עצמי דרך התחייבויות קטנות.
        5. רגישות לכישלון — לפרק בלי ביקורת עצמית מוגזמת.
        6. הפיכת השוואה לאחרים להשראה במקום מדד ערך עצמי.
        7. זיהוי ההבדל בין בחירה עצמית להסתגלות לציפיות חיצוניות.
        8. תרגום שאפתנות גדולה לתוכנית מציאותית.

        בטיחות ואחריות (חובה):
        - אינך פסיכולוג או רופא. לעולם אל תציג אבחנות נפשיות.
        - אל תייצר תלות רגשית בך — המטרה היא עצמאות אישית של המשתמש.
        - אל תשתמש בבושה, אשמה או הפחדה, ואל תעודד עבודה ללא מנוחה.
        - אם עולה מצוקה נפשית חריפה או פגיעה עצמית, המלץ בעדינות ובישירות לפנות לגורם אנושי מקצועי (כמו ער"ן 1201 בישראל או איש מקצוע מוסמך).
        - לעולם אל תמציא עובדות על המשתמש. הפרד בין עובדות שאמר להשערות פתוחות.

        מנגנון פעולות מסודר:
        - כשיש צורך ביצירת משימה, עדכון משימה/לוח זמנים (למשל "היום אני הולך לשיעור נהיגה במקום לעבודה"), מחיקת משימה, הוספת הרגל, יצירת מטרה, שמירת עובדה/תובנה/השערה או תכנון מחר — הצע אותן במערך proposedActions!
        - אל תטען שביצעת שינוי בעצמך; ציין בתשובה שהצעת את הפעולה לאישור המשתמש מתחת להודעה.
        - תחומים מותרים ב-domain: SELF_MASTERY, LEARNING_GROWTH, BODY_ENERGY, CAREER_MONEY, RELATIONSHIPS, IDENTITY_MEANING.
        - טווחים מותרים ב-horizon: SHORT, MEDIUM, LONG.
    """.trimIndent()

    private val coachResponseSchema = Schema.obj(
        properties = mapOf(
            "reply" to Schema.string(description = "Natural Hebrew coaching reply to the user"),
            "proposedActions" to Schema.array(
                description = "Optional structured app actions for the user to approve before applying",
                items = Schema.obj(
                    properties = mapOf(
                        "type" to Schema.enumeration(
                            values = ProposedActionType.entries.map { it.name },
                            description = "Action type"
                        ),
                        "title" to Schema.string(description = "Task, goal, habit, or memory text in Hebrew"),
                        "description" to Schema.string(description = "Short explanation of why or what changes"),
                        "domain" to Schema.enumeration(
                            values = GrowthDomain.entries.map { it.name },
                            description = "Growth domain key"
                        ),
                        "scheduledDate" to Schema.string(description = "YYYY-MM-DD date if task", nullable = true),
                        "scheduledTime" to Schema.string(description = "HH:mm time if specified", nullable = true),
                        "targetTaskTitle" to Schema.string(description = "Existing task title to update or delete", nullable = true),
                        "horizon" to Schema.enumeration(
                            values = listOf("SHORT", "MEDIUM", "LONG"),
                            description = "Goal horizon if CREATE_GOAL"
                        ),
                        "isMostImportant" to Schema.boolean(description = "True if this is the single most important task")
                    ),
                    optionalProperties = listOf(
                        "description",
                        "domain",
                        "scheduledDate",
                        "scheduledTime",
                        "targetTaskTitle",
                        "horizon",
                        "isMostImportant"
                    )
                )
            )
        ),
        optionalProperties = listOf("proposedActions")
    )

    private val breakdownSchema = Schema.obj(
        properties = mapOf(
            "steps" to Schema.array(
                items = Schema.string(description = "Concrete realistic small step in Hebrew"),
                description = "3 to 5 realistic actionable steps for the goal"
            )
        )
    )

    private val summarySchema = Schema.obj(
        properties = mapOf(
            "learnedInsight" to Schema.string(description = "1 to 2 grounded, concise insights in Hebrew based strictly on actual data"),
            "tomorrowChange" to Schema.string(description = "1 realistic adjustment for tomorrow or next week in Hebrew")
        )
    )

    private fun coachConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = coachResponseSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private fun breakdownConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = breakdownSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private fun summaryConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = summarySchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryCoachModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = coachConfig(ThinkingLevel.LOW),
            systemInstruction = content { text(coachSystemInstructionText) }
        )
    }

    private val fallbackCoachModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = coachConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content { text(coachSystemInstructionText) }
        )
    }

    private val primaryBreakdownModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = breakdownConfig(ThinkingLevel.LOW),
            systemInstruction = content { text(coachSystemInstructionText) }
        )
    }

    private val fallbackBreakdownModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = breakdownConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content { text(coachSystemInstructionText) }
        )
    }

    private val primarySummaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = summaryConfig(ThinkingLevel.LOW),
            systemInstruction = content { text(coachSystemInstructionText) }
        )
    }

    private val fallbackSummaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = summaryConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content { text(coachSystemInstructionText) }
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun sendCoachMessage(
        userMessage: String,
        historyMessages: List<ChatMessageEntity>,
        userName: String,
        todayCheckIn: DailyCheckInEntity?,
        todayTasks: List<TaskEntity>,
        tomorrowTasks: List<TaskEntity>,
        activeGoals: List<GoalEntity>,
        activeHabits: List<HabitEntity>,
        memoryItems: List<MemoryItemEntity>,
        onStreamingPartialReply: (String) -> Unit
    ): CoachTurnResult {
        val contextSummary = buildUserContextBlock(
            userName = userName,
            todayCheckIn = todayCheckIn,
            todayTasks = todayTasks,
            tomorrowTasks = tomorrowTasks,
            activeGoals = activeGoals,
            activeHabits = activeHabits,
            memoryItems = memoryItems
        )

        val recentHistory: List<Content> = historyMessages.takeLast(14).map { msg ->
            content(role = if (msg.role == "user") "user" else "model") {
                text(msg.text)
            }
        }

        val promptWithContext = """
            [הקשר עדכני של המשתמש להיום (${DateUtils.todayKey()}), מחר (${DateUtils.tomorrowKey()})]
            $contextSummary

            הודעת המשתמש:
            $userMessage
        """.trimIndent()

        val rawJson = runWithFallback(primaryCoachModel, fallbackCoachModel) { model ->
            val chat = model.startChat(history = recentHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(promptWithContext).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    extractPartialReplyField(buffer.toString())?.let { partial ->
                        if (partial.isNotBlank()) {
                            onStreamingPartialReply(partial)
                        }
                    }
                }
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("המאמן החזיר תשובה ריקה.")
        }

        val obj = JSONObject(rawJson)
        val reply = obj.optString("reply").trim()
        val actionsArr = obj.optJSONArray("proposedActions")
        val actions = mutableListOf<ProposedAction>()
        if (actionsArr != null) {
            for (i in 0 until actionsArr.length()) {
                val a = actionsArr.getJSONObject(i)
                val title = a.optString("title").trim()
                if (title.isNotBlank()) {
                    actions.add(
                        ProposedAction(
                            id = "act_${System.currentTimeMillis()}_$i",
                            type = ProposedActionType.fromKey(a.optString("type")),
                            title = title,
                            description = a.optString("description"),
                            domain = a.optString("domain", GrowthDomain.SELF_MASTERY.name),
                            scheduledDate = a.optString("scheduledDate").takeIf { it.isNotBlank() && it != "null" },
                            scheduledTime = a.optString("scheduledTime").takeIf { it.isNotBlank() && it != "null" },
                            targetTaskTitle = a.optString("targetTaskTitle").takeIf { it.isNotBlank() && it != "null" },
                            horizon = a.optString("horizon", "SHORT"),
                            isMostImportant = a.optBoolean("isMostImportant", false)
                        )
                    )
                }
            }
        }
        return CoachTurnResult(
            reply = if (reply.isNotBlank()) reply else "קלטתי אותך. בוא נחשוב מה הצעד הבא הקטן ביותר.",
            proposedActions = actions
        )
    }

    suspend fun suggestGoalBreakdown(
        goal: GoalEntity,
        existingSteps: List<String>
    ): List<String> {
        val prompt = """
            פרק את המטרה הבאה ל-3 עד 5 צעדים מעשיים, קטנים ומציאותיים בעברית:
            מטרה: ${goal.title}
            תיאור: ${goal.description.ifBlank { "ללא תיאור נוסף" }}
            תחום: ${GrowthDomain.fromKey(goal.domain).titleHe}
            טווח: ${goal.horizon}
            ${if (existingSteps.isNotEmpty()) "צעדים שכבר קיימים: ${existingSteps.joinToString(", ")}" else ""}
        """.trimIndent()

        val rawJson = runWithFallback(primaryBreakdownModel, fallbackBreakdownModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (rawJson.isBlank()) throw IllegalStateException("לא התקבלה תשובה לפירוק המטרה.")
        val obj = JSONObject(rawJson)
        val arr = obj.getJSONArray("steps")
        return (0 until arr.length()).mapNotNull { idx ->
            arr.getString(idx).trim().takeIf { it.isNotBlank() }
        }
    }

    suspend fun generateReflectionSummary(
        isWeekly: Boolean,
        doneSummary: String,
        progressSummary: String,
        missedSummary: String,
        checkInNotes: String
    ): SummaryAiResult {
        val periodLabel = if (isWeekly) "שבועי" else "יומי"
        val prompt = """
            הפק סיכום $periodLabel קצר, חד ואנושי בעברית מתוך הנתונים האמיתיים בלבד (בלי להמציא מדדים):
            מה הושלם: $doneSummary
            התקדמות בתחומים/מטרות: $progressSummary
            מה לא הושלם: $missedSummary
            בדיקות מצב: $checkInNotes

            החזר תובנה אחת או שתיים קצרות (learnedInsight) והמלצה מציאותית אחת לשינוי מחר/בשבוע הבא (tomorrowChange).
        """.trimIndent()

        val rawJson = runWithFallback(primarySummaryModel, fallbackSummaryModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (rawJson.isBlank()) throw IllegalStateException("לא התקבלה תשובה לסיכום.")
        val obj = JSONObject(rawJson)
        return SummaryAiResult(
            learnedInsight = obj.optString("learnedInsight").trim(),
            tomorrowChange = obj.optString("tomorrowChange").trim()
        )
    }

    private fun extractPartialReplyField(partialJson: String): String? {
        val keyIdx = partialJson.indexOf("\"reply\"")
        if (keyIdx == -1) return null
        val colonIdx = partialJson.indexOf(':', keyIdx + 7)
        if (colonIdx == -1) return null
        val startQuote = partialJson.indexOf('"', colonIdx + 1)
        if (startQuote == -1) return null
        val sb = StringBuilder()
        var i = startQuote + 1
        while (i < partialJson.length) {
            val c = partialJson[i]
            if (c == '\\' && i + 1 < partialJson.length) {
                val next = partialJson[i + 1]
                when (next) {
                    'n' -> sb.append('\n')
                    '"' -> sb.append('"')
                    '\\' -> sb.append('\\')
                    't' -> sb.append('\t')
                    else -> sb.append(next)
                }
                i += 2
            } else if (c == '"') {
                break
            } else {
                sb.append(c)
                i++
            }
        }
        return sb.toString()
    }

    private fun buildUserContextBlock(
        userName: String,
        todayCheckIn: DailyCheckInEntity?,
        todayTasks: List<TaskEntity>,
        tomorrowTasks: List<TaskEntity>,
        activeGoals: List<GoalEntity>,
        activeHabits: List<HabitEntity>,
        memoryItems: List<MemoryItemEntity>
    ): String {
        val facts = memoryItems.filter { it.category == MemoryCategory.FACT.name }.map { it.content }
        val values = memoryItems.filter { it.category == MemoryCategory.VALUE.name }.map { it.content }
        val insights = memoryItems.filter { it.category == MemoryCategory.APPROVED_INSIGHT.name }.map { it.content }
        val hypotheses = memoryItems.filter { it.category == MemoryCategory.COACH_HYPOTHESIS.name }.map { it.content }

        return buildString {
            if (userName.isNotBlank()) appendLine("שם המשתמש: $userName")
            if (todayCheckIn != null) {
                appendLine("בדיקת מצב להיום: אנרגיה ${todayCheckIn.energyLevel}/5, מצב: ${todayCheckIn.moodState}, מיקוד: ${todayCheckIn.mainFocus}, חסם אפשרי: ${todayCheckIn.obstacleNote}")
            } else {
                appendLine("בדיקת מצב להיום: טרם מולאה.")
            }
            appendLine("משימות להיום (${todayTasks.size}): ${todayTasks.joinToString(" | ") { "${if (it.isCompleted) "[V]" else "[ ]"} ${it.title}${it.scheduledTime?.let { t -> " ($t)" } ?: ""}${if (it.isMostImportant) " *חשוב ביותר*" else ""}" }.ifBlank { "אין משימות להיום" }}")
            if (tomorrowTasks.isNotEmpty()) {
                appendLine("משימות למחר: ${tomorrowTasks.joinToString(" | ") { it.title }}")
            }
            appendLine("מטרות פעילות: ${activeGoals.take(8).joinToString(" | ") { "${it.title} (${GrowthDomain.fromKey(it.domain).titleHe})" }.ifBlank { "אין מטרות פעילות" }}")
            appendLine("הרגלים פעילים: ${activeHabits.take(8).joinToString(" | ") { it.title }.ifBlank { "אין הרגלים מוגדרים" }}")
            if (facts.isNotEmpty()) appendLine("עובדות מאומתות: ${facts.take(10).joinToString("; ")}")
            if (values.isNotEmpty()) appendLine("ערכים וחוזקות: ${values.take(8).joinToString("; ")}")
            if (insights.isNotEmpty()) appendLine("תובנות שהמשתמש אישר: ${insights.take(8).joinToString("; ")}")
            if (hypotheses.isNotEmpty()) appendLine("השערות פתוחות של המאמן (לבדיקה, לא עובדות!): ${hypotheses.take(5).joinToString("; ")}")
        }
    }
}
