package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.analytics.PerformanceReport
import com.example.data.local.MemoryItemEntity
import com.example.data.local.SummaryEntity
import com.example.data.model.MemoryCategory
import com.example.data.model.MemorySource
import com.example.data.preferences.UserPreferences
import com.example.ui.theme.MaxLime
import com.example.ui.theme.MaxSkyBlue
import com.example.ui.theme.MaxSuccess
import com.example.ui.theme.MaxWarning

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    preferences: UserPreferences,
    memoryItems: List<MemoryItemEntity>,
    summaries: List<SummaryEntity>,
    performanceReport: PerformanceReport,
    onUpdateUserName: (String) -> Unit,
    onUpdateCompactSummary: (String) -> Unit,
    onAddMemory: (MemoryCategory, String) -> Unit,
    onUpdateMemory: (MemoryItemEntity) -> Unit,
    onPromoteHypothesis: (MemoryItemEntity) -> Unit,
    onDeleteMemory: (Long) -> Unit,
    onDeleteSummary: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenFocus: () -> Unit,
    onOpenPlanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    var nameInput by remember(preferences.userName) { mutableStateOf(preferences.userName) }
    var contextSummaryInput by remember(preferences.compactContextSummary) { mutableStateOf(preferences.compactContextSummary) }
    var openCategorySheet by remember { mutableStateOf<MemoryCategory?>(null) }
    var openSummariesSheet by remember { mutableStateOf(false) }
    var showAddMemoryDialogFor by remember { mutableStateOf<MemoryCategory?>(null) }
    var editingMemory by remember { mutableStateOf<MemoryItemEntity?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Header + Settings button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("הפרופיל שלי", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "דרגה ${performanceReport.gamification.level} · ${performanceReport.gamification.levelTitleHe}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaxLime
                    )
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

        // Quick Workspace Links (Journal, Focus, Planner)
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ProfileShortcutCard(Icons.Rounded.Book, "יומן אישי", Modifier.weight(1f), "profile_open_journal_button", onOpenJournal)
                ProfileShortcutCard(Icons.Rounded.CenterFocusStrong, "טיימר מיקוד", Modifier.weight(1f), "profile_open_focus_button", onOpenFocus)
                ProfileShortcutCard(Icons.Rounded.EventNote, "מתכנן יומי", Modifier.weight(1f), "profile_open_planner_button", onOpenPlanner)
            }
        }

        // Identity + Compact Coach Context Summary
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

        // Personal Memory Directory with Confirmed / Observed / Hypothesis Provenance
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
