package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.analytics.PerformanceReport
import com.example.data.local.ChallengeEntity
import com.example.data.local.GoalEntity
import com.example.data.local.MemoryItemEntity
import com.example.data.local.PersonalReminderEntity
import com.example.data.local.SummaryEntity
import com.example.data.model.ChallengeStatus
import com.example.data.model.DayOfWeekHe
import com.example.data.model.MemoryCategory
import com.example.data.model.MemorySource
import com.example.data.preferences.UserPreferences
import com.example.ui.theme.MaxLime
import com.example.ui.theme.MaxOnLime
import com.example.ui.theme.MaxSkyBlue
import com.example.ui.theme.MaxSuccess
import com.example.ui.theme.MaxWarning
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    preferences: UserPreferences,
    memoryItems: List<MemoryItemEntity>,
    summaries: List<SummaryEntity>,
    goals: List<GoalEntity>,
    challenges: List<ChallengeEntity>,
    personalReminders: List<PersonalReminderEntity>,
    performanceReport: PerformanceReport,
    onSaveProfilePhotoUri: (Uri) -> Unit,
    onClearProfilePhoto: () -> Unit,
    onUpdateUserName: (String) -> Unit,
    onUpdateProfileBio: (String) -> Unit,
    onUpdateCompactSummary: (String) -> Unit,
    onUpdateAiMemoryAllowedCategories: (Set<MemoryCategory>) -> Unit,
    onAddPersonalReminder: (String, String, Int, Int, String) -> Unit,
    onTogglePersonalReminder: (PersonalReminderEntity) -> Unit,
    onDeletePersonalReminder: (Long) -> Unit,
    onAddMemory: (MemoryCategory, String) -> Unit,
    onUpdateMemory: (MemoryItemEntity) -> Unit,
    onPromoteHypothesis: (MemoryItemEntity) -> Unit,
    onDeleteMemory: (Long) -> Unit,
    onDeleteSummary: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenFocus: () -> Unit,
    onOpenPlanner: () -> Unit,
    onOpenDayReview: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var nameInput by remember(preferences.userName) { mutableStateOf(preferences.userName) }
    var bioInput by remember(preferences.profileBio) { mutableStateOf(preferences.profileBio) }
    var contextSummaryInput by remember(preferences.compactContextSummary) { mutableStateOf(preferences.compactContextSummary) }
    var openCategorySheet by remember { mutableStateOf<MemoryCategory?>(null) }
    var openSummariesSheet by remember { mutableStateOf(false) }
    var showAddMemoryDialogFor by remember { mutableStateOf<MemoryCategory?>(null) }
    var editingMemory by remember { mutableStateOf<MemoryItemEntity?>(null) }
    var showAddReminderDialog by remember { mutableStateOf(false) }

    var avatarBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(preferences.profilePhotoPath) {
        avatarBitmap = if (preferences.profilePhotoPath.isNotBlank()) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val f = File(preferences.profilePhotoPath)
                    if (f.exists()) BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap() else null
                }.getOrNull()
            }
        } else null
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onSaveProfilePhotoUri(uri)
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) showAddReminderDialog = true
    }

    fun openReminderCreator() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) showAddReminderDialog = true
            else notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            showAddReminderDialog = true
        }
    }

    val allowedCategories = remember(preferences.aiMemoryAllowedCategoriesCsv) {
        MemoryCategory.parseAllowedCsv(preferences.aiMemoryAllowedCategoriesCsv)
    }

    val activeGoalsCount = goals.count { !it.isCompleted }
    val unlockedAchievements = performanceReport.gamification.achievements.count { it.unlocked }
    val completedChallenges = challenges.count { it.status == ChallengeStatus.COMPLETED.name }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. Header + Avatar Photo Picker + Settings button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .testTag("profile_avatar_picker"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (avatarBitmap != null) {
                            Image(
                                bitmap = avatarBitmap!!,
                                contentDescription = "תמונת פרופיל",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(Icons.Rounded.Person, contentDescription = "בחר תמונת פרופיל", tint = MaxLime, modifier = Modifier.size(30.dp))
                        }
                    }

                    Column {
                        Text("אני · ${preferences.userName.ifBlank { "MAXIMUM" }}", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "דרגה ${performanceReport.gamification.level} · ${performanceReport.gamification.levelTitleHe}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaxLime
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (avatarBitmap == null) "בחר תמונה" else "החלף תמונה",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaxSkyBlue,
                                modifier = Modifier.clickable {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            )
                            if (avatarBitmap != null) {
                                Text(
                                    text = "הסר",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaxWarning,
                                    modifier = Modifier.clickable(onClick = onClearProfilePhoto)
                                )
                            }
                        }
                    }
                }
                OutlinedButton(
                    onClick = onOpenSettings,
                    shape = CircleShape,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("open_settings_button")
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = "הגדרות", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("הגדרות")
                }
            }
        }

        // 2. Personal Summary Stats Grid
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    ProfileStat("מטרות פעילות", "$activeGoalsCount", MaxSkyBlue)
                    ProfileStat("רצף נוכחי", "${performanceReport.gamification.currentStreak}", MaxLime)
                    ProfileStat("שיא רצף", "${performanceReport.gamification.bestStreak}", MaxSuccess)
                    ProfileStat("הישגים", "$unlockedAchievements/${performanceReport.gamification.achievements.size}", MaxLime)
                    ProfileStat("אתגרים", "$completedChallenges", MaxSuccess)
                }
            }
        }

        // 3. Quick Workspace Links (Journal, Focus, Planner, Day Review)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ProfileShortcutCard(Icons.Rounded.Book, "יומן אישי", Modifier.weight(1f), "profile_open_journal_button", onOpenJournal)
                    ProfileShortcutCard(Icons.Rounded.CenterFocusStrong, "טיימר מיקוד", Modifier.weight(1f), "profile_open_focus_button", onOpenFocus)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ProfileShortcutCard(Icons.Rounded.EventNote, "מתכנן יומי", Modifier.weight(1f), "profile_open_planner_button", onOpenPlanner)
                    ProfileShortcutCard(Icons.Rounded.NightlightRound, "סקירת סוף יום", Modifier.weight(1f), "profile_open_day_review_button", onOpenDayReview)
                }
            }
        }

        // 4. Identity, Bio & Compact Coach Context Summary
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it },
                            label = { Text("השם שלי") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        Button(
                            onClick = { onUpdateUserName(nameInput) },
                            shape = CircleShape,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) { Text("שמור") }
                    }

                    OutlinedTextField(
                        value = bioInput,
                        onValueChange = { bioInput = it },
                        label = { Text("ביוגרפיה / כיוון אישי") },
                        placeholder = { Text("משפט שמזכיר לך מי אתה בוחר להיות...") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 2
                    )
                    if (bioInput != preferences.profileBio) {
                        OutlinedButton(
                            onClick = { onUpdateProfileBio(bioInput) },
                            shape = CircleShape
                        ) { Text("שמור תיאור אישי") }
                    }

                    OutlinedTextField(
                        value = contextSummaryInput,
                        onValueChange = { contextSummaryInput = it },
                        label = { Text("תקציר הקשר אישי למאמן (נשלח במקום היסטוריה ארוכה)") },
                        placeholder = { Text("למשל: סטודנט להנדסה, עובד בבקרים, מתאמן 3 פעמים בשבוע...") },
                        modifier = Modifier.fillMaxWidth().testTag("compact_context_input"),
                        maxLines = 3
                    )
                    if (contextSummaryInput != preferences.compactContextSummary) {
                        OutlinedButton(
                            onClick = { onUpdateCompactSummary(contextSummaryInput) },
                            shape = CircleShape
                        ) { Text("עדכן תקציר הקשר") }
                    }
                }
            }
        }

        // 5. Personal Custom Reminders
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaxLime, modifier = Modifier.size(18.dp))
                            Text("תזכורות אישיות (${personalReminders.size})", style = MaterialTheme.typography.titleMedium)
                        }
                        OutlinedButton(
                            onClick = { openReminderCreator() },
                            shape = CircleShape,
                            modifier = Modifier.testTag("add_personal_reminder_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("תזכורת")
                        }
                    }

                    if (personalReminders.isEmpty()) {
                        Text(
                            "צור תזכורות יומיות מותאמות אישית (למשל: שתייה, קריאה, הכנה לשינה).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        personalReminders.forEach { rem ->
                            val timeStr = String.format(Locale.US, "%02d:%02d", rem.hour, rem.minute)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rem.title, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        "$timeStr${if (rem.note.isNotBlank()) " · ${rem.note}" else ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = rem.isEnabled,
                                    onCheckedChange = { onTogglePersonalReminder(rem) }
                                )
                                IconButton(onClick = { onDeletePersonalReminder(rem.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "מחק תזכורת", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. AI Memory Privacy Controls
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = MaxSkyBlue, modifier = Modifier.size(18.dp))
                        Text("בקרת פרטיות לזיכרון AI", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        "בחר אילו קטגוריות זיכרון מותר לשתף עם המאמן האישי בעת שיחה:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MemoryCategory.entries.forEach { cat ->
                            val enabled = cat in allowedCategories
                            FilterChip(
                                selected = enabled,
                                onClick = {
                                    val next = if (enabled) allowedCategories - cat else allowedCategories + cat
                                    onUpdateAiMemoryAllowedCategories(next)
                                },
                                label = { Text(cat.titleHe) }
                            )
                        }
                    }
                }
            }
        }

        // 7. Personal Memory Directory
        item {
            Text("הבנה אישית וזיכרון מובנה", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    MemoryCategory.entries.forEach { category ->
                        val count = memoryItems.count { MemoryCategory.fromKey(it.category) == category }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { openCategorySheet = category }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(category.titleHe, style = MaterialTheme.typography.bodyLarge)
                                Text(category.descriptionHe, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "$count",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (category == MemoryCategory.COACH_HYPOTHESIS && count > 0) MaxWarning else MaxLime
                                )
                                Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { openSummariesSheet = true }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("סקירות וסיכומים שמורים", style = MaterialTheme.typography.bodyLarge)
                            Text("סקירות יומיות ושבועיות מהיסטוריית ההתפתחות שלך", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${summaries.size}", style = MaterialTheme.typography.labelLarge, color = MaxLime)
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    // Memory Category Sheet
    openCategorySheet?.let { category ->
        val itemsForCategory = memoryItems.filter { MemoryCategory.fromKey(it.category) == category }
        ModalBottomSheet(
            onDismissRequest = { openCategorySheet = null },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(category.titleHe, style = MaterialTheme.typography.titleLarge)
                    OutlinedButton(onClick = { showAddMemoryDialogFor = category }, shape = CircleShape) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("הוסף")
                    }
                }
                Text(category.descriptionHe, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                if (itemsForCategory.isEmpty()) {
                    Text("אין עדיין פריטים בקטגוריה זו.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    itemsForCategory.forEach { item ->
                        val source = MemorySource.fromKey(item.sourceType)
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = source.titleHe,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when (source) {
                                        MemorySource.USER_CONFIRMED -> MaxSuccess
                                        MemorySource.BEHAVIOR_OBSERVATION -> MaxSkyBlue
                                        MemorySource.AI_HYPOTHESIS -> MaxWarning
                                    }
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(item.content, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                    IconButton(onClick = { editingMemory = item }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "עריכה")
                                    }
                                    IconButton(onClick = { onDeleteMemory(item.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "מחיקה")
                                    }
                                }
                                if (category == MemoryCategory.COACH_HYPOTHESIS) {
                                    TextButton(onClick = { onPromoteHypothesis(item) }) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("אשר כעובדה / תובנה מאומתת")
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }

    // Saved Summaries Sheet
    if (openSummariesSheet) {
        ModalBottomSheet(
            onDismissRequest = { openSummariesSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("סקירות וסיכומים שמורים", style = MaterialTheme.typography.titleLarge)
                if (summaries.isEmpty()) {
                    Text("עדיין לא נשמרו סיכומים.", style = MaterialTheme.typography.bodyMedium)
                } else {
                    summaries.forEach { s ->
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "${if (s.type == "WEEKLY") "סקירה שבועית" else "סיכום יום"} · ${s.periodKey}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaxLime
                                    )
                                    IconButton(onClick = { onDeleteSummary(s.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "מחיקת סיכום")
                                    }
                                }
                                Text("תובנה: ${s.learnedInsight}", style = MaterialTheme.typography.bodySmall)
                                Text("שינוי קדימה: ${s.tomorrowChange}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }

    if (showAddReminderDialog) {
        var rTitle by remember { mutableStateOf("") }
        var rNote by remember { mutableStateOf("") }
        var rHour by remember { mutableIntStateOf(20) }
        var rMinute by remember { mutableIntStateOf(0) }
        var rDays by remember { mutableStateOf(DayOfWeekHe.entries.map { it.calendarDay }.toSet()) }

        AlertDialog(
            onDismissRequest = { showAddReminderDialog = false },
            title = { Text("תזכורת אישית חדשה") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = rTitle, onValueChange = { rTitle = it }, label = { Text("כותרת התזכורת") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = rNote, onValueChange = { rNote = it }, label = { Text("הודעה (אופציונלי)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Text("שעה: ${String.format(Locale.US, "%02d:%02d", rHour, rMinute)}", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { rHour = (rHour + 1) % 24 }) { Text("+ שעה") }
                        OutlinedButton(onClick = { rMinute = (rMinute + 15) % 60 }) { Text("+ 15 דק׳") }
                    }
                    Text("ימים", style = MaterialTheme.typography.titleSmall)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DayOfWeekHe.entries.forEach { d ->
                            val sel = d.calendarDay in rDays
                            FilterChip(
                                selected = sel,
                                onClick = {
                                    rDays = if (sel && rDays.size > 1) rDays - d.calendarDay else rDays + d.calendarDay
                                },
                                label = { Text(d.shortLabel) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (rTitle.isNotBlank()) {
                            onAddPersonalReminder(rTitle.trim(), rNote.trim(), rHour, rMinute, rDays.sorted().joinToString(","))
                            showAddReminderDialog = false
                        }
                    },
                    enabled = rTitle.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaxLime, contentColor = MaxOnLime)
                ) { Text("שמור תזכורת") }
            },
            dismissButton = { TextButton(onClick = { showAddReminderDialog = false }) { Text("ביטול") } }
        )
    }

    showAddMemoryDialogFor?.let { cat ->
        MemoryEditDialog(
            title = "הוספת ${cat.titleHe}",
            initialText = "",
            onDismiss = { showAddMemoryDialogFor = null },
            onSave = { content ->
                onAddMemory(cat, content)
                showAddMemoryDialogFor = null
            }
        )
    }

    editingMemory?.let { item ->
        MemoryEditDialog(
            title = "עריכת פריט",
            initialText = item.content,
            onDismiss = { editingMemory = null },
            onSave = { newText ->
                onUpdateMemory(item.copy(content = newText))
                editingMemory = null
            }
        )
    }
}

@Composable
private fun ProfileStat(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ProfileShortcutCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    modifier: Modifier,
    tag: String,
    onClick: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier.clickable(onClick = onClick).testTag(tag)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = label, tint = MaxLime, modifier = Modifier.size(22.dp))
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun MemoryEditDialog(
    title: String,
    initialText: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var text by remember { mutableStateOf(initialText) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("תוכן") },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 4
            )
        },
        confirmButton = {
            Button(onClick = { if (text.isNotBlank()) onSave(text.trim()) }, enabled = text.isNotBlank()) {
                Text("שמור")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("ביטול") } }
    )
}
