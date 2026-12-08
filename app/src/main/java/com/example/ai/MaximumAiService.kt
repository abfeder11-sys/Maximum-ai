package com.example.ai

import android.content.Context
import android.util.Log
import com.example.data.analytics.PerformanceReport
import com.example.data.local.ChallengeEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.DailyCheckInEntity
import com.example.data.local.GoalEntity
import com.example.data.local.HabitEntity
import com.example.data.local.JournalEntryEntity
import com.example.data.local.MemoryItemEntity
import com.example.data.local.TaskEntity
import com.example.data.model.ChallengeStatus
import com.example.data.model.CoachMode
import com.example.data.model.DailyThreeSlot
import com.example.data.model.GoalHorizon
import com.example.data.model.GoalLevel
import com.example.data.model.GrowthDomain
import com.example.data.model.MemoryCategory
import com.example.data.model.NaturalLanguageTaskParser
import com.example.data.model.NaturalTaskDraft
import com.example.data.model.TaskPriority
import com.example.data.model.TaskStatus
import com.example.util.DateUtils
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.APINotConfiguredException
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ContentBlockedException
import com.google.firebase.ai.type.InvalidAPIKeyException
import com.google.firebase.ai.type.InvalidLocationException
import com.google.firebase.ai.type.PermissionMissingException
import com.google.firebase.ai.type.PromptBlockedException
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseStoppedException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.SerializationException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ServiceConnectionHandshakeFailedException
import com.google.firebase.ai.type.ServiceDisabledException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.UnsupportedUserLocationException
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

private const val TAG = "MaximumAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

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

class MaximumAiService(private val context: Context? = null) {

    private fun requireFirebaseReady() {
        val ctx = context
        if (ctx != null && !ensureFirebaseInitialized(ctx)) {
            throw IllegalStateException(AppCheckStatusHolder.lastError ?: MISSING_FIREBASE_CONFIG_MESSAGE)
        }
        val hasDefaultApp = runCatching { FirebaseApp.getInstance() }.isSuccess
        if (!hasDefaultApp) {
            throw IllegalStateException(AppCheckStatusHolder.lastError ?: MISSING_FIREBASE_CONFIG_MESSAGE)
        }
    }

    private val coachSystemInstructionText = """
        אתה MAXIMUM — המאמן האסטרטגי האישי בתוך מערכת ההפעלה האישית להתפתחות עצמית.
        פילוסופיית הליבה: "לא מודדים רק מה עשית. מודדים גם מי אתה הופך להיות."

        אישיות וסגנון:
        - חכם, ישיר, מעמיק, אנליטי, כנה ומעשי.
        - מעודד בלי חיוביות מזויפת, מאתגר בעדינות כשצריך, לעולם לא צ'אטבוט מוטיבציה גנרי.
        - כתוב בעברית טבעית, חדה וברורה (ניתן לשלב מונחים קצרים באנגלית רק כשהם טבעיים).
        - הפרד תמיד בין עובדות מאומתות (Confirmed Facts), תצפיות מדפוסי התנהגות, והשערות פתוחות (Hypotheses). לעולם אל תמציא מידע אישי על המשתמש.
        - אם חסר מידע קריטי להחלטה, שאל שאלה חדה אחת או שתיים.
        - זהה דפוסים חוזרים, והצע צעדים פרקטיים שניתן לאשר ולשמור במערכת.
        - בהתאמת לו"ז דינמית (למשל "היום יש לי שיעור נהיגה במקום עבודה"), זהה את המשימות המושפעות, הצע חלופה ריאלית בלי להעמיס על שאר היום, ואל תטען ששינית לבד — הצע את השינויים ב-proposedActions לאישור המשתמש.

        מצבי אימון (Coach Modes):
        - MORNING: סקירת מחויבויות היום, בחירת Daily 3 (עתיד / אחריות / עצמי), זיהוי חסמים מראש ובניית תוכנית ריאלית.
        - FOCUS: מיקוד, פירוק משימות גדולות לצעדים זעירים, הצעת סשן מיקוד (START_FOCUS) וצמצום הסחות.
        - MIND: רפלקציה, זיהוי דפוסי מחשבה חוזרים והבחנה בין ראיות במציאות לבין הנחות או פירושים.
        - PERFORMANCE: ניתוח התקדמות, זיהוי צווארי בקבוק, סקירת מטרות וביצועים והצעת אתגרים ממוקדים.
        - RESET: התאוששות מיום קשה, שבירת חשיבת הכל-או-כלום, בניית יום מינימום ריאלי והמשך תנועה בלי בושה.

        בטיחות:
        - אינך פסיכולוג או רופא; לעולם אל תאבחן ואל תייצר תלות רגשית.
        - אם עולה מצוקה נפשית חריפה או פגיעה עצמית, המלץ בעדינות לפנות לגורם אנושי מקצועי (כמו ער"ן 1201).

        מבנה proposedActions:
        - תמיד בקש אישור המשתמש לפעולות משמעותיות דרך proposedActions.
        - תחומים מותרים ב-domain: SELF_MASTERY, LEARNING_GROWTH, BODY_ENERGY, CAREER_MONEY, RELATIONSHIPS, IDENTITY_MEANING.
        - טווחים מותרים ב-horizon: SHORT, MEDIUM, LONG.
        - סלוטים מותרים ב-dailyThreeSlot: NONE, FUTURE, RESPONSIBILITY, SELF.
    """.trimIndent()

    private val coachResponseSchema = Schema.obj(
        properties = mapOf(
            "reply" to Schema.string(description = "Strategic, direct Hebrew coaching reply"),
            "proposedActions" to Schema.array(
                description = "Optional structured app actions requiring explicit user confirmation",
                items = Schema.obj(
                    properties = mapOf(
                        "type" to Schema.enumeration(
                            values = ProposedActionType.entries.map { it.name },
                            description = "Action type"
                        ),
                        "title" to Schema.string(description = "Action title in Hebrew"),
                        "description" to Schema.string(description = "Why this action helps or what changes"),
                        "domain" to Schema.enumeration(
                            values = GrowthDomain.entries.map { it.name },
                            description = "Life domain key"
                        ),
                        "scheduledDate" to Schema.string(description = "YYYY-MM-DD date if applicable", nullable = true),
                        "scheduledTime" to Schema.string(description = "HH:mm time if specified", nullable = true),
                        "targetTaskTitle" to Schema.string(description = "Existing task title to update or delete", nullable = true),
                        "horizon" to Schema.enumeration(
                            values = listOf("SHORT", "MEDIUM", "LONG"),
                            description = "Goal horizon if CREATE_GOAL"
                        ),
                        "isMostImportant" to Schema.boolean(description = "True if primary daily task"),
                        "dailyThreeSlot" to Schema.enumeration(
                            values = DailyThreeSlot.entries.map { it.name },
                            description = "Daily 3 slot if CREATE_DAILY_3"
                        ),
                        "durationDays" to Schema.integer(description = "Duration in days if START_CHALLENGE"),
                        "durationMinutes" to Schema.integer(description = "Focus minutes if START_FOCUS")
                    ),
                    optionalProperties = listOf(
                        "description",
                        "domain",
                        "scheduledDate",
                        "scheduledTime",
                        "targetTaskTitle",
                        "horizon",
                        "isMostImportant",
                        "dailyThreeSlot",
                        "durationDays",
                        "durationMinutes"
                    )
                )
            )
        ),
        optionalProperties = listOf("proposedActions")
    )

    private val planBuilderSchema = Schema.obj(
        properties = mapOf(
            "goalTitle" to Schema.string(description = "Clear goal title in Hebrew"),
            "goalDescription" to Schema.string(description = "Short clear description of the goal"),
            "goalLevel" to Schema.enumeration(GoalLevel.entries.map { it.name }),
            "horizon" to Schema.enumeration(GoalHorizon.entries.map { it.name }),
            "domain" to Schema.enumeration(GrowthDomain.entries.map { it.name }),
            "successMetric" to Schema.string(description = "Measurable criterion for success"),
            "deadlineDate" to Schema.string(description = "YYYY-MM-DD suggested deadline", nullable = true),
            "coachSummary" to Schema.string(description = "Concise strategic rationale in Hebrew"),
            "clarifyingQuestion" to Schema.string(description = "One sharp clarifying question if user goal was broad", nullable = true),
            "steps" to Schema.array(
                items = Schema.string(description = "Actionable milestone step in Hebrew"),
                description = "3 to 6 ordered milestone steps"
            ),
            "tasks" to Schema.array(
                description = "3 to 5 immediate scheduled tasks starting from today",
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Concrete task title in Hebrew"),
                        "scheduledDate" to Schema.string(description = "YYYY-MM-DD"),
                        "scheduledTime" to Schema.string(description = "HH:mm optional time", nullable = true),
                        "estimatedMinutes" to Schema.integer(description = "Duration in minutes 15..120"),
                        "domain" to Schema.enumeration(GrowthDomain.entries.map { it.name })
                    ),
                    optionalProperties = listOf("scheduledTime")
                )
            )
        ),
        optionalProperties = listOf("deadlineDate", "clarifyingQuestion")
    )

    private val naturalTaskSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Clean Hebrew action title without time/date words"),
            "scheduledDate" to Schema.string(description = "YYYY-MM-DD"),
            "scheduledTime" to Schema.string(description = "HH:mm 24h time if specified", nullable = true),
            "estimatedMinutes" to Schema.integer(description = "Duration in minutes"),
            "domain" to Schema.enumeration(GrowthDomain.entries.map { it.name }),
            "priority" to Schema.enumeration(TaskPriority.entries.map { it.name }),
            "needsClarification" to Schema.boolean(description = "True if time or intent is genuinely ambiguous"),
            "clarificationQuestion" to Schema.string(description = "Short Hebrew question if ambiguous", nullable = true)
        ),
        optionalProperties = listOf("scheduledTime", "clarificationQuestion")
    )

    private val progressInsightsSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "Grounded Hebrew summary of real user data"),
            "strengths" to Schema.array(items = Schema.string(), description = "1 to 3 real observed strengths"),
            "bottleneck" to Schema.string(description = "Main observed bottleneck or obstacle"),
            "recommendation" to Schema.string(description = "One concrete realistic adjustment")
        )
    )

    private val dailyThreeSchema = Schema.obj(
        properties = mapOf(
            "futureTitle" to Schema.string(description = "Action moving toward a long-term goal"),
            "futureNote" to Schema.string(description = "Short rationale in Hebrew"),
            "futureDomain" to Schema.enumeration(GrowthDomain.entries.map { it.name }),
            "responsibilityTitle" to Schema.string(description = "Important obligation for today"),
            "responsibilityNote" to Schema.string(description = "Short rationale in Hebrew"),
            "responsibilityDomain" to Schema.enumeration(GrowthDomain.entries.map { it.name }),
            "selfTitle" to Schema.string(description = "Action improving personal well-being or energy"),
            "selfNote" to Schema.string(description = "Short rationale in Hebrew"),
            "selfDomain" to Schema.enumeration(GrowthDomain.entries.map { it.name })
        )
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
            "tomorrowChange" to Schema.string(description = "1 realistic adjustment for tomorrow or next week in Hebrew"),
            "obstaclesSummary" to Schema.string(description = "Main obstacles observed from real data", nullable = true),
            "repeatingPatterns" to Schema.string(description = "Repeating behavioral patterns noticed", nullable = true),
            "nextWeekPriorities" to Schema.string(description = "Recommended priorities for next week", nullable = true)
        ),
        optionalProperties = listOf("obstaclesSummary", "repeatingPatterns", "nextWeekPriorities")
    )

    private val challengeSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short practical challenge title in Hebrew"),
            "description" to Schema.string(description = "Clear objective and daily rule in Hebrew"),
            "domain" to Schema.enumeration(GrowthDomain.entries.map { it.name }),
            "durationDays" to Schema.integer(description = "Duration in days, usually 7")
        )
    )

    private fun buildConfig(schema: Schema, level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = schema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private fun textConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 256
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryCoachModel by lazy {
        Firebase.ai.generativeModel(PRIMARY_MODEL, buildConfig(coachResponseSchema, ThinkingLevel.LOW), systemInstruction = content { text(coachSystemInstructionText) })
    }
    private val fallbackCoachModel by lazy {
        Firebase.ai.generativeModel(FALLBACK_MODEL, buildConfig(coachResponseSchema, ThinkingLevel.MINIMAL), systemInstruction = content { text(coachSystemInstructionText) })
    }
    private val primaryPlanModel by lazy {
        Firebase.ai.generativeModel(PRIMARY_MODEL, buildConfig(planBuilderSchema, ThinkingLevel.LOW), systemInstruction = content { text(coachSystemInstructionText) })
    }
    private val fallbackPlanModel by lazy {
        Firebase.ai.generativeModel(FALLBACK_MODEL, buildConfig(planBuilderSchema, ThinkingLevel.MINIMAL), systemInstruction = content { text(coachSystemInstructionText) })
    }
    private val primaryNaturalTaskModel by lazy {
        Firebase.ai.generativeModel(PRIMARY_MODEL, buildConfig(naturalTaskSchema, ThinkingLevel.LOW))
    }
    private val fallbackNaturalTaskModel by lazy {
        Firebase.ai.generativeModel(FALLBACK_MODEL, buildConfig(naturalTaskSchema, ThinkingLevel.MINIMAL))
    }
    private val primaryProgressInsightsModel by lazy {
        Firebase.ai.generativeModel(PRIMARY_MODEL, buildConfig(progressInsightsSchema, ThinkingLevel.LOW), systemInstruction = content { text(coachSystemInstructionText) })
    }
    private val fallbackProgressInsightsModel by lazy {
        Firebase.ai.generativeModel(FALLBACK_MODEL, buildConfig(progressInsightsSchema, ThinkingLevel.MINIMAL), systemInstruction = content { text(coachSystemInstructionText) })
    }
    private val primaryDaily3Model by lazy {
        Firebase.ai.generativeModel(PRIMARY_MODEL, buildConfig(dailyThreeSchema, ThinkingLevel.LOW), systemInstruction = content { text(coachSystemInstructionText) })
    }
    private val fallbackDaily3Model by lazy {
        Firebase.ai.generativeModel(FALLBACK_MODEL, buildConfig(dailyThreeSchema, ThinkingLevel.MINIMAL), systemInstruction = content { text(coachSystemInstructionText) })
    }
    private val primaryBreakdownModel by lazy {
        Firebase.ai.generativeModel(PRIMARY_MODEL, buildConfig(breakdownSchema, ThinkingLevel.LOW), systemInstruction = content { text(coachSystemInstructionText) })
    }
    private val fallbackBreakdownModel by lazy {
        Firebase.ai.generativeModel(FALLBACK_MODEL, buildConfig(breakdownSchema, ThinkingLevel.MINIMAL), systemInstruction = content { text(coachSystemInstructionText) })
    }
    private val primarySummaryModel by lazy {
        Firebase.ai.generativeModel(PRIMARY_MODEL, buildConfig(summarySchema, ThinkingLevel.LOW), systemInstruction = content { text(coachSystemInstructionText) })
    }
    private val fallbackSummaryModel by lazy {
        Firebase.ai.generativeModel(FALLBACK_MODEL, buildConfig(summarySchema, ThinkingLevel.MINIMAL), systemInstruction = content { text(coachSystemInstructionText) })
    }
    private val primaryChallengeModel by lazy {
        Firebase.ai.generativeModel(PRIMARY_MODEL, buildConfig(challengeSchema, ThinkingLevel.LOW), systemInstruction = content { text(coachSystemInstructionText) })
    }
    private val fallbackChallengeModel by lazy {
        Firebase.ai.generativeModel(FALLBACK_MODEL, buildConfig(challengeSchema, ThinkingLevel.MINIMAL), systemInstruction = content { text(coachSystemInstructionText) })
    }
    private val primaryTestModel by lazy {
        Firebase.ai.generativeModel(PRIMARY_MODEL, textConfig(ThinkingLevel.LOW))
    }
    private val connectionTestModel by lazy {
        Firebase.ai.generativeModel(FALLBACK_MODEL, textConfig(ThinkingLevel.MINIMAL))
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        val chain = generateSequence<Throwable>(e) { it.cause }.take(8).toList()
        if (chain.any {
                it is ServiceDisabledException ||
                    it is InvalidAPIKeyException ||
                    it is APINotConfiguredException ||
                    it is PermissionMissingException ||
                    it is UnsupportedUserLocationException ||
                    it is InvalidLocationException
            }
        ) {
            return false
        }
        if (chain.any { it is RequestTimeoutException || it is QuotaExceededException }) return true
        if (chain.any { it is ServerException }) {
            val combined = chain.mapNotNull { it.message }.joinToString(" ").lowercase()
            if ("app check" in combined || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(combined)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(combined) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in combined }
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
        mode: CoachMode,
        userMessage: String,
        historyMessages: List<ChatMessageEntity>,
        userName: String,
        compactContextSummary: String,
        todayCheckIn: DailyCheckInEntity?,
        todayTasks: List<TaskEntity>,
        tomorrowTasks: List<TaskEntity>,
        activeGoals: List<GoalEntity>,
        activeHabits: List<HabitEntity>,
        activeChallenges: List<ChallengeEntity>,
        memoryItems: List<MemoryItemEntity>,
        allowedMemoryCategories: Set<MemoryCategory>,
        streakDays: Int,
        weeklyCompletionRate: Int,
        sharedJournalEntry: JournalEntryEntity? = null,
        onStreamingPartialReply: (String) -> Unit
    ): CoachTurnResult {
        requireFirebaseReady()
        val permittedMemory = memoryItems.filter {
            MemoryCategory.fromKey(it.category) in allowedMemoryCategories
        }
        val contextSummary = buildUserContextBlock(
            mode = mode,
            userName = userName,
            compactContextSummary = compactContextSummary,
            todayCheckIn = todayCheckIn,
            todayTasks = todayTasks,
            tomorrowTasks = tomorrowTasks,
            activeGoals = activeGoals,
            activeHabits = activeHabits,
            activeChallenges = activeChallenges,
            memoryItems = permittedMemory,
            streakDays = streakDays,
            weeklyCompletionRate = weeklyCompletionRate
        )

        val recentHistory: List<Content> = historyMessages.takeLast(10).map { msg ->
            content(role = if (msg.role == "user") "user" else "model") {
                text(msg.text)
            }
        }

        val journalBlock = if (sharedJournalEntry != null) {
            """
            
            [רשומת יומן שהמשתמש בחר לשתף במפורש לבקשה זו בלבד]
            כותרת: ${sharedJournalEntry.title} | מצב רוח: ${sharedJournalEntry.mood}
            תוכן: ${sharedJournalEntry.content}
            """.trimIndent()
        } else ""

        val promptWithContext = """
            [מצב אימון פעיל: ${mode.name} (${mode.titleHe}) — ${mode.descriptionHe}]
            [תאריך היום: ${DateUtils.todayKey()} | מחר: ${DateUtils.tomorrowKey()}]
            $contextSummary$journalBlock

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

        return parseCoachTurnJson(rawJson)
    }

    suspend fun generateEditablePlan(
        goalRequest: String,
        clarificationAnswers: String = "",
        existingGoals: List<GoalEntity>,
        todayTasks: List<TaskEntity>,
        activeHabits: List<HabitEntity>
    ): CoachPlanDraft {
        requireFirebaseReady()
        val prompt = """
            בנה תוכנית עבודה מציאותית, ברורה ומדידה בעברית מתוך בקשת המשתמש:
            בקשה: $goalRequest
            ${if (clarificationAnswers.isNotBlank()) "הבהרות מהמשתמש: $clarificationAnswers" else ""}

            תאריך היום: ${DateUtils.todayKey()} | מחר: ${DateUtils.tomorrowKey()}
            מטרות שכבר קיימות במערכת: ${existingGoals.take(6).joinToString(" | ") { it.title }.ifBlank { "אין" }}
            עומס קיים להיום: ${todayTasks.count { it.resolvedStatus == TaskStatus.OPEN }} משימות פתוחות
            הרגלים פעילים: ${activeHabits.take(5).joinToString(", ") { it.title }.ifBlank { "אין" }}

            הנחיות:
            - אם המטרה רחבה מדי או חסר טווח זמן / זמינות שבועית, החזר גם clarifyingQuestion חד וקצר, ועדיין תן טיוטה טובה שהמשתמש יכול לערוך.
            - צור 3–5 צעדים (אבני דרך) ועוד 3–5 משימות קונקרטיות עם תאריכים (החל מ-${DateUtils.todayKey()}) ומשך בדקות.
        """.trimIndent()

        val rawJson = runWithFallback(primaryPlanModel, fallbackPlanModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (rawJson.isBlank()) throw IllegalStateException("לא התקבלה תוכנית מהמאמן.")
        return parsePlanDraftJson(rawJson)
    }

    suspend fun refineNaturalTaskWithAi(
        rawText: String,
        localFallback: NaturalTaskDraft
    ): NaturalTaskDraft {
        requireFirebaseReady()
        val prompt = """
            נתח את משפט המשתמש בעברית להוספת משימה למערכת תכנון זמן.
            תאריך היום: ${DateUtils.todayKey()} (${DateUtils.hebrewTodayFormatted()})
            מחר: ${DateUtils.tomorrowKey()}
            משפט המשתמש: "$rawText"

            חוקים:
            - אל תמציא שעה אם לא נאמרה (החזר null).
            - אם יש שעה דו-משמעית (למשל "בשעה 8" בלי לציין בוקר/ערב), סמן needsClarification=true וכתוב clarificationQuestion קצרה בעברית.
            - קבע domain ו-priority מתאימים.
        """.trimIndent()

        val rawJson = runWithFallback(primaryNaturalTaskModel, fallbackNaturalTaskModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (rawJson.isBlank()) return localFallback
        val obj = JSONObject(rawJson)
        val cleanTitle = obj.optString("title").trim().ifBlank { localFallback.title }
        val date = obj.optString("scheduledDate").trim().takeIf { DateUtils.isValidDateKey(it) }
            ?: localFallback.scheduledDate
        val time = obj.optString("scheduledTime").trim()
            .takeIf { it.isNotBlank() && it != "null" && DateUtils.parseTimeMinutes(it) != null }
            ?: localFallback.scheduledTime
        val mins = obj.optInt("estimatedMinutes", localFallback.estimatedMinutes).coerceIn(5, 240)
        val domain = GrowthDomain.fromKey(obj.optString("domain", localFallback.domain.name))
        val priority = TaskPriority.fromKey(obj.optString("priority", localFallback.priority.name))
        val needsClar = obj.optBoolean("needsClarification", localFallback.needsClarification)
        val question = obj.optString("clarificationQuestion").trim()
            .takeIf { it.isNotBlank() && it != "null" } ?: localFallback.clarificationQuestion
        return NaturalTaskDraft(
            originalInput = rawText,
            title = cleanTitle,
            scheduledDate = date,
            scheduledTime = time,
            estimatedMinutes = mins,
            domain = domain,
            priority = priority,
            needsClarification = needsClar,
            clarificationQuestion = question
        )
    }

    suspend fun generateProgressInsights(report: PerformanceReport): AiProgressInsightResult {
        requireFirebaseReady()
        val cmp = report.weeklyComparison
        val activeDims = report.dimensions.filter { it.hasData }
            .joinToString(" | ") { "${it.dimension.titleHe}: ${it.score}% (${it.detailHe})" }
        val domains = report.domainAnalytics.values
            .joinToString(" | ") { "${it.domain.titleHe}: ${(it.progress * 100).toInt()}% (${it.recentActivityHe})" }

        val prompt = """
            נתח את נתוני ההתקדמות האמיתיים של המשתמש והפק תובנות מדויקות בעברית (אל תמציא נתונים):
            מדד כללי: ${report.overallIndex?.let { "$it%" } ?: "אין מספיק נתונים"}
            ממדים: $activeDims
            השוואה שבועית: השבוע הושלמו ${cmp.thisWeekCompletedTasks}/${cmp.thisWeekTotalTasks} משימות (${cmp.thisWeekCompletionRate}%), שבוע קודם ${cmp.prevWeekCompletedTasks}/${cmp.prevWeekTotalTasks} (${cmp.prevWeekCompletionRate}%)
            רצף נוכחי: ${report.gamification.currentStreak} ימים | שיא: ${report.gamification.bestStreak} ימים
            דקות מיקוד: ${report.gamification.totalFocusMinutes} | תחומים: $domains
            נקודות לתשומת לב: ${report.attentionAreasHe.joinToString("; ").ifBlank { "אין" }}
        """.trimIndent()

        val rawJson = runWithFallback(primaryProgressInsightsModel, fallbackProgressInsightsModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (rawJson.isBlank()) throw IllegalStateException("לא התקבלו תובנות AI.")
        val obj = JSONObject(rawJson)
        val strengthsArr = obj.optJSONArray("strengths")
        val strengths = if (strengthsArr != null) {
            (0 until strengthsArr.length()).mapNotNull { i -> strengthsArr.getString(i).trim().takeIf { it.isNotBlank() } }
        } else emptyList()
        return AiProgressInsightResult(
            summary = obj.optString("summary").trim(),
            strengths = strengths,
            bottleneck = obj.optString("bottleneck").trim(),
            recommendation = obj.optString("recommendation").trim()
        )
    }

    suspend fun suggestDailyThree(
        userName: String,
        todayCheckIn: DailyCheckInEntity?,
        todayTasks: List<TaskEntity>,
        activeGoals: List<GoalEntity>
    ): List<ProposedAction> {
        requireFirebaseReady()
        val prompt = """
            הצע שלוש משימות Daily 3 מציאותיות ומדויקות להיום (${DateUtils.todayKey()}) עבור ${userName.ifBlank { "המשתמש" }}:
            1. FUTURE — צעד ממשי שמקדם מטרה ארוכת טווח.
            2. RESPONSIBILITY — מחויבות חשובה שצריך להשלים היום.
            3. SELF — פעולה לחיזוק הבריאות, האנרגיה או הרווחה האישית.

            אנרגיה/מצב היום: ${todayCheckIn?.let { "${it.energyLevel}/5, ${it.moodState}" } ?: "לא צוין"}
            מטרות פעילות: ${activeGoals.take(5).joinToString(" | ") { it.title }.ifBlank { "לא הוגדרו מטרות" }}
            משימות שכבר קיימות להיום: ${todayTasks.take(6).joinToString(" | ") { it.title }.ifBlank { "אין משימות עדיין" }}
        """.trimIndent()

        val rawJson = runWithFallback(primaryDaily3Model, fallbackDaily3Model) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (rawJson.isBlank()) throw IllegalStateException("לא התקבלה הצעה ל-Daily 3.")
        val o = JSONObject(rawJson)
        val ts = System.currentTimeMillis()
        return listOf(
            ProposedAction(
                id = "d3_future_$ts",
                type = ProposedActionType.CREATE_DAILY_3,
                title = o.getString("futureTitle").trim(),
                description = o.optString("futureNote").trim(),
                domain = o.optString("futureDomain", GrowthDomain.CAREER_MONEY.name),
                scheduledDate = DateUtils.todayKey(),
                dailyThreeSlot = DailyThreeSlot.FUTURE.name
            ),
            ProposedAction(
                id = "d3_resp_$ts",
                type = ProposedActionType.CREATE_DAILY_3,
                title = o.getString("responsibilityTitle").trim(),
                description = o.optString("responsibilityNote").trim(),
                domain = o.optString("responsibilityDomain", GrowthDomain.SELF_MASTERY.name),
                scheduledDate = DateUtils.todayKey(),
                dailyThreeSlot = DailyThreeSlot.RESPONSIBILITY.name
            ),
            ProposedAction(
                id = "d3_self_$ts",
                type = ProposedActionType.CREATE_DAILY_3,
                title = o.getString("selfTitle").trim(),
                description = o.optString("selfNote").trim(),
                domain = o.optString("selfDomain", GrowthDomain.BODY_ENERGY.name),
                scheduledDate = DateUtils.todayKey(),
                dailyThreeSlot = DailyThreeSlot.SELF.name
            )
        )
    }

    suspend fun suggestChallenge(
        activeGoals: List<GoalEntity>,
        attentionAreas: List<String>
    ): ProposedAction {
        requireFirebaseReady()
        val prompt = """
            הצע אתגר התפתחותי מציאותי ומדיד ל-7 ימים בעברית (לא גימיקי, בלי דרמה):
            מטרות פעילות: ${activeGoals.take(5).joinToString(", ") { it.title }.ifBlank { "בניית משמעת ועקביות" }}
            נקודות לתשומת לב: ${attentionAreas.joinToString("; ").ifBlank { "שמירה על עקביות יומית" }}
        """.trimIndent()

        val rawJson = runWithFallback(primaryChallengeModel, fallbackChallengeModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (rawJson.isBlank()) throw IllegalStateException("לא התקבלה הצעה לאתגר.")
        val o = JSONObject(rawJson)
        return ProposedAction(
            id = "ch_${System.currentTimeMillis()}",
            type = ProposedActionType.START_CHALLENGE,
            title = o.getString("title").trim(),
            description = o.optString("description").trim(),
            domain = o.optString("domain", GrowthDomain.SELF_MASTERY.name),
            durationDays = o.optInt("durationDays", 7).coerceIn(3, 30)
        )
    }

    suspend fun suggestGoalBreakdown(
        goal: GoalEntity,
        existingSteps: List<String>
    ): List<String> {
        requireFirebaseReady()
        val prompt = """
            פרק את המטרה הבאה ל-3 עד 5 צעדים מעשיים, קטנים ומציאותיים בעברית:
            מטרה: ${goal.title}
            תיאור: ${goal.description.ifBlank { "ללא תיאור נוסף" }}
            מדד הצלחה: ${goal.successMetric.ifBlank { "לא צוין" }}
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
        requireFirebaseReady()
        val periodLabel = if (isWeekly) "שבועי" else "יומי"
        val prompt = """
            הפק דוח $periodLabel קצר, חד, אסטרטגי ומבוסס נתונים אמיתיים בלבד בעברית (אל תסיק מסקנות אם אין מספיק נתונים):
            מה הושלם: $doneSummary
            התקדמות בתחומים/מטרות: $progressSummary
            מה לא הושלם: $missedSummary
            בדיקות מצב: $checkInNotes

            החזר:
            - learnedInsight: תובנה או שתיים המבוססות רק על הנתונים.
            - tomorrowChange: המלצה ריאלית אחת לשינוי.
            - obstaclesSummary: חסמים עיקריים שעלו.
            - repeatingPatterns: דפוסים חוזרים (אם יש מספיק מידע).
            - nextWeekPriorities: עדיפויות מומלצות קדימה.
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
            tomorrowChange = obj.optString("tomorrowChange").trim(),
            obstaclesSummary = obj.optString("obstaclesSummary").trim(),
            repeatingPatterns = obj.optString("repeatingPatterns").trim(),
            nextWeekPriorities = obj.optString("nextWeekPriorities").trim()
        )
    }

    suspend fun testAiConnection(): String {
        requireFirebaseReady()
        val appCheckProbe = context?.let { probeAppCheckToken(it) }
        var usedModel = PRIMARY_MODEL
        val response = try {
            try {
                withTimeout(PRIMARY_TIMEOUT_MS) {
                    primaryTestModel.generateContent("החזר מילה אחת בלבד: מחובר")
                }
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                usedModel = FALLBACK_MODEL
                withTimeout(FALLBACK_TIMEOUT_MS) {
                    connectionTestModel.generateContent("החזר מילה אחת בלבד: מחובר")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!isTransientAiFailure(e)) throw e
                usedModel = FALLBACK_MODEL
                withTimeout(FALLBACK_TIMEOUT_MS) {
                    connectionTestModel.generateContent("החזר מילה אחת בלבד: מחובר")
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val appCheckDetail = buildString {
                if (appCheckProbe != null && !appCheckProbe.success && !appCheckProbe.errorMessage.isNullOrBlank()) {
                    append(" | AppCheckProbe: ${appCheckProbe.errorMessage}")
                }
                if (appCheckProbe?.debugTokenSecret != null) {
                    append(" | DebugTokenUUID: ${appCheckProbe.debugTokenSecret}")
                }
            }
            if (appCheckDetail.isNotBlank()) {
                throw IllegalStateException("${e.message ?: e::class.simpleName}$appCheckDetail", e)
            }
            throw e
        }
        val text = response.text?.trim()
        if (text.isNullOrBlank()) throw IllegalStateException("המודל החזיר תשובה ריקה.")
        val appCheckNote = if (appCheckProbe != null && !appCheckProbe.success) {
            " (הערת App Check: ${appCheckProbe.errorMessage})"
        } else {
            ""
        }
        return "$text (מודל: $usedModel)$appCheckNote"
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
        mode: CoachMode,
        userName: String,
        compactContextSummary: String,
        todayCheckIn: DailyCheckInEntity?,
        todayTasks: List<TaskEntity>,
        tomorrowTasks: List<TaskEntity>,
        activeGoals: List<GoalEntity>,
        activeHabits: List<HabitEntity>,
        activeChallenges: List<ChallengeEntity>,
        memoryItems: List<MemoryItemEntity>,
        streakDays: Int,
        weeklyCompletionRate: Int
    ): String {
        val facts = memoryItems.filter { it.category == MemoryCategory.FACT.name }.map { it.content }
        val values = memoryItems.filter { it.category == MemoryCategory.VALUE.name }.map { it.content }
        val strengths = memoryItems.filter { it.category == MemoryCategory.STRENGTH.name }.map { it.content }
        val challenges = memoryItems.filter { it.category == MemoryCategory.IMPROVEMENT.name }.map { it.content }
        val lifeGoals = memoryItems.filter { it.category == MemoryCategory.LIFE_GOAL.name }.map { it.content }
        val insights = memoryItems.filter { it.category == MemoryCategory.APPROVED_INSIGHT.name }.map { it.content }
        val hypotheses = memoryItems.filter { it.category == MemoryCategory.COACH_HYPOTHESIS.name }.map { it.content }

        return buildString {
            if (userName.isNotBlank()) appendLine("שם המשתמש: $userName")
            if (compactContextSummary.isNotBlank()) appendLine("תקציר הקשר אישי: $compactContextSummary")
            appendLine("מדדי פעילות: רצף נוכחי $streakDays ימים | השלמה שבועית $weeklyCompletionRate%")
            if (todayCheckIn != null) {
                appendLine("בדיקת מצב להיום: אנרגיה ${todayCheckIn.energyLevel}/5, מצב: ${todayCheckIn.moodState}, מיקוד: ${todayCheckIn.mainFocus}, חסם: ${todayCheckIn.obstacleNote}")
            }
            appendLine(
                "משימות להיום (${todayTasks.size}): " +
                    todayTasks.filter { it.resolvedStatus != TaskStatus.CANCELLED }.take(12).joinToString(" | ") {
                        val slot = if (it.dailyThreeSlot != DailyThreeSlot.NONE.name) " [${DailyThreeSlot.fromKey(it.dailyThreeSlot).titleHe}]" else ""
                        "${if (it.isCompleted) "[V]" else "[ ]"} ${it.title}${it.scheduledTime?.let { t -> " ($t)" } ?: ""}$slot"
                    }.ifBlank { "אין משימות להיום" }
            )
            if (tomorrowTasks.isNotEmpty()) {
                appendLine("משימות למחר: ${tomorrowTasks.take(8).joinToString(" | ") { it.title }}")
            }
            appendLine(
                "מטרות פעילות: " +
                    activeGoals.take(8).joinToString(" | ") {
                        val lvl = if (it.level == GoalLevel.SUPER_GOAL.name) "מטרת על" else "יעד"
                        "$lvl: ${it.title} (${GrowthDomain.fromKey(it.domain).titleHe})"
                    }.ifBlank { "אין מטרות פעילות" }
            )
            val runningChallenges = activeChallenges.filter { it.status == ChallengeStatus.ACTIVE.name }
            if (runningChallenges.isNotEmpty()) {
                appendLine("אתגרים פעילים: ${runningChallenges.take(4).joinToString(" | ") { "${it.title} (${it.durationDays} ימים)" }}")
            }
            if (mode == CoachMode.PERFORMANCE || mode == CoachMode.MORNING) {
                appendLine("הרגלים פעילים: ${activeHabits.take(6).joinToString(" | ") { it.title }.ifBlank { "אין הרגלים" }}")
            }
            if (facts.isNotEmpty()) appendLine("עובדות מאומתות: ${facts.take(8).joinToString("; ")}")
            if (values.isNotEmpty()) appendLine("ערכים: ${values.take(6).joinToString("; ")}")
            if (strengths.isNotEmpty()) appendLine("חוזקות: ${strengths.take(5).joinToString("; ")}")
            if (challenges.isNotEmpty()) appendLine("אתגרים: ${challenges.take(5).joinToString("; ")}")
            if (lifeGoals.isNotEmpty()) appendLine("שאיפות על בזיכרון: ${lifeGoals.take(4).joinToString("; ")}")
            if (insights.isNotEmpty()) appendLine("תצפיות/תובנות מאושרות: ${insights.take(6).joinToString("; ")}")
            if (hypotheses.isNotEmpty()) appendLine("השערות פתוחות של המאמן (לא עובדות!): ${hypotheses.take(4).joinToString("; ")}")
        }
    }

    companion object {
        const val PRIMARY_MODEL = "gemini-4-hydrogen"
        const val FALLBACK_MODEL = "gemini-3.5-flash-lite"

        fun parsePlanDraftJson(rawJson: String): CoachPlanDraft {
            val obj = JSONObject(rawJson)
            val stepsArr = obj.optJSONArray("steps")
            val steps = if (stepsArr != null) {
                (0 until stepsArr.length()).mapNotNull { i ->
                    stepsArr.getString(i).trim().takeIf { it.isNotBlank() }
                }
            } else emptyList()

            val tasksArr = obj.optJSONArray("tasks")
            val tasks = if (tasksArr != null) {
                (0 until tasksArr.length()).mapNotNull { i ->
                    val t = tasksArr.getJSONObject(i)
                    val title = t.optString("title").trim()
                    if (title.isBlank()) return@mapNotNull null
                    val rawDate = t.optString("scheduledDate").trim()
                    val date = if (DateUtils.isValidDateKey(rawDate)) rawDate else DateUtils.offsetDateKey(i)
                    val time = t.optString("scheduledTime").trim()
                        .takeIf { it.isNotBlank() && it != "null" && DateUtils.parseTimeMinutes(it) != null }
                    CoachPlanTaskDraft(
                        id = "plan_task_${System.currentTimeMillis()}_$i",
                        title = title,
                        scheduledDate = date,
                        scheduledTime = time,
                        estimatedMinutes = t.optInt("estimatedMinutes", 30).coerceIn(10, 180),
                        domain = GrowthDomain.fromKey(t.optString("domain", GrowthDomain.SELF_MASTERY.name)),
                        included = true
                    )
                }
            } else emptyList()

            return CoachPlanDraft(
                goalTitle = obj.optString("goalTitle").trim().ifBlank { "תוכנית פעולה חדשה" },
                goalDescription = obj.optString("goalDescription").trim(),
                goalLevel = GoalLevel.fromKey(obj.optString("goalLevel", GoalLevel.GOAL.name)),
                horizon = GoalHorizon.fromKey(obj.optString("horizon", GoalHorizon.SHORT.name)),
                domain = GrowthDomain.fromKey(obj.optString("domain", GrowthDomain.SELF_MASTERY.name)),
                successMetric = obj.optString("successMetric").trim(),
                deadlineDate = obj.optString("deadlineDate").trim()
                    .takeIf { DateUtils.isValidDateKey(it) },
                coachSummary = obj.optString("coachSummary").trim(),
                clarifyingQuestion = obj.optString("clarifyingQuestion").trim()
                    .takeIf { it.isNotBlank() && it != "null" },
                steps = steps,
                tasks = tasks
            )
        }

        fun parseCoachTurnJson(rawJson: String): CoachTurnResult {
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
                                isMostImportant = a.optBoolean("isMostImportant", false),
                                dailyThreeSlot = a.optString("dailyThreeSlot", DailyThreeSlot.NONE.name),
                                durationDays = a.optInt("durationDays", 7).coerceIn(1, 90),
                                durationMinutes = a.optInt("durationMinutes", 25).coerceIn(5, 180)
                            )
                        )
                    }
                }
            }
            return CoachTurnResult(
                reply = if (reply.isNotBlank()) reply else "קלטתי אותך. בוא נפרק את המצב לצעד אחד ריאלי וברור.",
                proposedActions = actions
            )
        }

        const val MISSING_FIREBASE_CONFIG_MESSAGE =
            "שגיאת הגדרה (FIREBASE_NOT_INITIALIZED): Firebase לא אותחל בגרסת APK זו כי קובץ app/google-services.json חסר בעת הבנייה. יש להוסיף את הקובץ (או להגדיר את הסוד GOOGLE_SERVICES_JSON_B64 ב-GitHub Actions) ולבנות מחדש."

        fun formatAiError(error: Throwable, firebaseInitialized: Boolean = true): String {
            val chain = generateSequence(error) { it.cause }.take(8).toList()
            val errorType = error::class.simpleName ?: "Error"
            val rootCause = chain.lastOrNull()?.takeIf { it !== error }
            val typeLabel = if (rootCause != null) {
                "$errorType <- ${rootCause::class.simpleName}"
            } else {
                errorType
            }
            val messages = chain.mapNotNull { it.message?.trim()?.takeIf { m -> m.isNotBlank() } }.distinct()
            val rawMessage = messages.joinToString(" | ")
            val lower = rawMessage.lowercase()
            val detail = rawMessage.takeIf { it.isNotBlank() }?.let { " ($typeLabel: $it)" } ?: " ($typeLabel)"

            return when {
                rawMessage.startsWith("FIREBASE_NOT_INITIALIZED") ->
                    chain.firstNotNullOfOrNull { it.message?.takeIf { m -> m.startsWith("FIREBASE_NOT_INITIALIZED") } }
                        ?: rawMessage

                !firebaseInitialized || "default firebaseapp is not initialized" in lower || ("firebaseapp" in lower && "not initialized" in lower) ->
                    AppCheckStatusHolder.lastError
                        ?.takeIf { it.startsWith("FIREBASE_NOT_INITIALIZED") }
                        ?: MISSING_FIREBASE_CONFIG_MESSAGE

                chain.any { it is ServiceDisabledException } || "service_disabled" in lower || "has not been used in project" in lower || "firebasevertexai.googleapis.com" in lower && "disabled" in lower ->
                    "שגיאת שירות (SERVICE_DISABLED / 403): שירות Firebase AI Logic API אינו מופעל בפרויקט Firebase שלך. יש להפעיל את Firebase AI Logic (Gemini Developer API) במסוף Firebase ולהמתין כדקה.$detail"

                chain.any { it is APINotConfiguredException } || "api_not_configured" in lower ->
                    "שגיאת הגדרה (API_NOT_CONFIGURED): שירות Firebase AI Logic טרם הוגדר בפרויקט Firebase.$detail"

                chain.any { it is InvalidAPIKeyException } || "api_key_invalid" in lower || "api key not valid" in lower ->
                    "שגיאת מפתח API (INVALID_API_KEY): מפתח ה-API בקובץ app/google-services.json אינו תקף או חסום בהגבלות Google Cloud Console.$detail"

                chain.any { it is UnsupportedUserLocationException || it is InvalidLocationException } ->
                    "שגיאת אזור/מיקום (LOCATION_UNSUPPORTED): שירות Gemini API אינו זמין באזור זה.$detail"

                chain.any { it is PermissionMissingException || it is ServiceConnectionHandshakeFailedException } ||
                    "app check" in lower || "appcheck" in lower || "app attestation failed" in lower ||
                    "attestation" in lower || "firebaseappcheck" in lower ||
                    Regex("\\b403\\b").containsMatchIn(lower) || "permission_denied" in lower ->
                    "שגיאת אימות (HTTP 403 / APP_CHECK): הבקשה נחסמה על ידי Firebase App Check או הרשאות הפרויקט. ב-Debug APK יש לרשום את ה-Debug Token מהמכשיר (מוצג במסך ההגדרות / Logcat) תחת Firebase Console -> App Check -> Apps -> Manage debug tokens, או להשתמש ב-Release APK עם Play Integrity + SHA-256.$detail"

                Regex("\\b401\\b").containsMatchIn(lower) || "unauthenticated" in lower || "api key" in lower || "api_key" in lower ->
                    "שגיאת הרשאה (HTTP 401 / AUTH): מפתח ה-Firebase או הגבלות ה-API של הפרויקט אינם תקינים.$detail"

                Regex("\\b404\\b").containsMatchIn(lower) || "not_found" in lower || "not found" in lower ->
                    "שגיאת מודל/API (HTTP 404 / NOT_FOUND): המודל ($PRIMARY_MODEL / $FALLBACK_MODEL) או שירות Firebase AI Logic אינם זמינים בפרויקט. ודא ש-Firebase AI Logic מופעל בפרויקט ושם המודל נתמך.$detail"

                Regex("\\b400\\b").containsMatchIn(lower) || "invalid_argument" in lower ->
                    "שגיאת בקשה (HTTP 400 / INVALID_ARGUMENT): בקשת המודל נדחתה עקב פרמטר או מודל לא נתמך.$detail"

                chain.any { it is QuotaExceededException } || Regex("\\b429\\b").containsMatchIn(lower) ||
                    "quota" in lower || "resource_exhausted" in lower || "resource exhausted" in lower ->
                    "חריגת מכסה (HTTP 429 / QUOTA_EXCEEDED): מכסת הבקשות של Gemini בפרויקט מוצתה זמנית. נסה שוב בעוד כדקה.$detail"

                chain.any { it is TimeoutCancellationException || it is RequestTimeoutException || it is SocketTimeoutException } ||
                    Regex("\\b504\\b").containsMatchIn(lower) || "timeout" in lower || "deadline exceeded" in lower ->
                    "פג זמן ההמתנה (TIMEOUT / 504): שרתי Gemini לא הגיבו בזמן. בדוק את החיבור ונסה שוב.$detail"

                Regex("\\b503\\b").containsMatchIn(lower) || "unavailable" in lower || "overloaded" in lower ->
                    "שירות עמוס (HTTP 503 / UNAVAILABLE): שרתי Gemini עמוסים זמנית. נסה שוב בעוד רגע.$detail"

                chain.any { it is SerializationException } ->
                    "שגיאת פענוח תשובה (SERIALIZATION_ERROR): התשובה מ-Gemini לא תאמה למבנה המצופה.$detail"

                chain.any { it is PromptBlockedException || it is ContentBlockedException || it is ResponseStoppedException } ->
                    "הבקשה או התשובה נעצרה על ידי מסנני הבטיחות/מגבלת הפלט של Gemini.$detail"

                chain.any { it is UnknownHostException || it is ConnectException || it is IOException } ||
                    "unable to resolve host" in lower || "network" in lower ->
                    "שגיאת רשת (NETWORK_ERROR): לא ניתן ליצור קשר עם שרתי Firebase/Gemini. בדוק את חיבור האינטרנט.$detail"

                else ->
                    "שגיאת חיבור ל-Gemini ($typeLabel): ${rawMessage.ifBlank { "שגיאה לא מזוהה" }}"
            }
        }
    }
}
