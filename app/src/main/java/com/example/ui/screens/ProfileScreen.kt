package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.MemoryItemEntity
import com.example.data.local.SummaryEntity
import com.example.data.model.MemoryCategory
import com.example.data.preferences.TextScaleOption
import com.example.data.preferences.ThemeMode
import com.example.data.preferences.UserPreferences
import com.example.ui.theme.MaxLime
import com.example.ui.theme.MaxWarning
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    preferences: UserPreferences,
    memoryItems: List<MemoryItemEntity>,
    summaries: List<SummaryEntity>,
    onUpdateUserName: (String) -> Unit,
    onAddMemory: (MemoryCategory, String) -> Unit,
    onUpdateMemory: (MemoryItemEntity) -> Unit,
    onPromoteHypothesis: (MemoryItemEntity) -> Unit,
    onDeleteMemory: (Long) -> Unit,
    onDeleteSummary: (Long) -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onTextScaleChange: (TextScaleOption) -> Unit,
    onReduceAnimationsChange: (Boolean) -> Unit,
    onUpdateCheckInReminder: (Boolean, Int, Int) -> Unit,
    onUpdateSummaryReminder: (Boolean, Int, Int) -> Unit,
    onUpdateWeeklyReminder: (Boolean, Int, Int, Int) -> Unit,
    onExportJson: suspend () -> String,
    onImportJson: (String) -> Unit,
    onClearAllData: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var nameInput by remember(preferences.userName) { mutableStateOf(preferences.userName) }
    var openCategorySheet by remember { mutableStateOf<MemoryCategory?>(null) }
    var openSummariesSheet by remember { mutableStateOf(false) }
    var showAddMemoryDialogFor by remember { mutableStateOf<MemoryCategory?>(null) }
    var editingMemory by remember { mutableStateOf<MemoryItemEntity?>(null) }
    var showClearAllDialog by remember { mutableStateOf(false) }
    var pendingReminderAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) pendingReminderAction?.invoke()
        pendingReminderAction = null
    }

    fun runWithNotificationPermission(action: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) action() else {
                pendingReminderAction = action
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            action()
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = onExportJson()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            if (!text.isNullOrBlank()) onImportJson(text)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // 1. Header & Name
        item {
            Text("אני", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(10.dp))
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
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
            }
        }

        // 2. Clean Grouped Personal Memory Directory
        item {
            Text("הזיכרון האישי שלי", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    MemoryCategory.entries.forEachIndexed { idx, category ->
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
                                Text(
                                    category.descriptionHe,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "$count",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (category == MemoryCategory.COACH_HYPOTHESIS && count > 0) MaxWarning else MaxLime
                                )
                                Icon(
                                    Icons.Rounded.ChevronLeft,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                        )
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
                            Text("סיכומים שמורים", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "סיכומים יומיים ושבועיים שהפקת",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("${summaries.size}", style = MaterialTheme.typography.labelLarge, color = MaxLime)
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // 3. Gentle Reminders
        item {
            Text("תזכורות עדינות", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ReminderToggleRow(
                        title = "בדיקת מצב יומית",
                        timeLabel = formatTime(preferences.dailyCheckInHour, preferences.dailyCheckInMinute),
                        checked = preferences.dailyCheckInReminderEnabled,
                        onToggle = { enable ->
                            if (enable) runWithNotificationPermission {
                                onUpdateCheckInReminder(true, preferences.dailyCheckInHour, preferences.dailyCheckInMinute)
                            } else {
                                onUpdateCheckInReminder(false, preferences.dailyCheckInHour, preferences.dailyCheckInMinute)
                            }
                        },
                        onCycleHour = {
                            onUpdateCheckInReminder(
                                preferences.dailyCheckInReminderEnabled,
                                (preferences.dailyCheckInHour + 1) % 24,
                                preferences.dailyCheckInMinute
                            )
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                    ReminderToggleRow(
                        title = "סיכום יום בערב",
                        timeLabel = formatTime(preferences.dailySummaryHour, preferences.dailySummaryMinute),
                        checked = preferences.dailySummaryReminderEnabled,
                        onToggle = { enable ->
                            if (enable) runWithNotificationPermission {
                                onUpdateSummaryReminder(true, preferences.dailySummaryHour, preferences.dailySummaryMinute)
                            } else {
                                onUpdateSummaryReminder(false, preferences.dailySummaryHour, preferences.dailySummaryMinute)
                            }
                        },
                        onCycleHour = {
                            onUpdateSummaryReminder(
                                preferences.dailySummaryReminderEnabled,
                                (preferences.dailySummaryHour + 1) % 24,
                                preferences.dailySummaryMinute
                            )
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                    ReminderToggleRow(
                        title = "סיכום שבועי (יום ו׳)",
                        timeLabel = formatTime(preferences.weeklySummaryHour, preferences.weeklySummaryMinute),
                        checked = preferences.weeklySummaryReminderEnabled,
                        onToggle = { enable ->
                            if (enable) runWithNotificationPermission {
                                onUpdateWeeklyReminder(true, preferences.weeklySummaryDayOfWeek, preferences.weeklySummaryHour, preferences.weeklySummaryMinute)
                            } else {
                                onUpdateWeeklyReminder(false, preferences.weeklySummaryDayOfWeek, preferences.weeklySummaryHour, preferences.weeklySummaryMinute)
                            }
                        },
                        onCycleHour = {
                            onUpdateWeeklyReminder(
                                preferences.weeklySummaryReminderEnabled,
                                preferences.weeklySummaryDayOfWeek,
                                (preferences.weeklySummaryHour + 1) % 24,
                                preferences.weeklySummaryMinute
                            )
                        }
                    )
                }
            }
        }

        // 4. Display, Accessibility & Local Backup
        item {
            Text("תצוגה וגיבוי", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("ערכת נושא", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = preferences.themeMode == mode,
                                onClick = { onThemeChange(mode) },
                                label = { Text(mode.titleHe) }
                            )
                        }
                    }

                    Text("גודל טקסט", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextScaleOption.entries.forEach { opt ->
                            FilterChip(
                                selected = preferences.textScale == opt,
                                onClick = { onTextScaleChange(opt) },
                                label = { Text(opt.titleHe) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("הפחתת אנימציות", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = preferences.reduceAnimations, onCheckedChange = onReduceAnimationsChange)
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { exportLauncher.launch("maximum_backup.json") },
                            shape = CircleShape,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("export_backup_button")
                        ) {
                            Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("ייצוא גיבוי")
                        }
                        OutlinedButton(
                            onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                            shape = CircleShape,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("import_backup_button")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("שחזור")
                        }
                    }

                    TextButton(
                        onClick = { showClearAllDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("מחיקת כל הנתונים מהמכשיר", color = MaxWarning)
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
                    OutlinedButton(
                        onClick = { showAddMemoryDialogFor = category },
                        shape = CircleShape
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("הוסף")
                    }
                }
                Text(category.descriptionHe, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                if (itemsForCategory.isEmpty()) {
                    Text(
                        "אין עדיין פריטים בקטגוריה זו.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    itemsForCategory.forEach { item ->
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                        Text("אשר כתובנה")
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
                Text("סיכומים שמורים", style = MaterialTheme.typography.titleLarge)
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
                                        "${if (s.type == "WEEKLY") "סיכום שבועי" else "סיכום יום"} · ${s.periodKey}",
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

    if (showClearAllDialog) {
        AlertDialog(
            onDismissRequest = { showClearAllDialog = false },
            title = { Text("מחיקת כל הנתונים") },
            text = { Text("פעולה זו תמחק לצמיתות את כל המשימות, המטרות, ההרגלים, הזיכרון והשיחות מהמכשיר.") },
            confirmButton = {
                Button(onClick = {
                    onClearAllData()
                    showClearAllDialog = false
                }) { Text("מחק הכל") }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllDialog = false }) { Text("ביטול") }
            }
        )
    }
}

@Composable
private fun ReminderToggleRow(
    title: String,
    timeLabel: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit,
    onCycleHour: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceVariant,
                onClick = onCycleHour
            ) {
                Text(
                    text = "שעה: $timeLabel",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
        Switch(checked = checked, onCheckedChange = onToggle)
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
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("ביטול") }
        }
    )
}

private fun formatTime(hour: Int, minute: Int): String =
    String.format(Locale.US, "%02d:%02d", hour, minute)
