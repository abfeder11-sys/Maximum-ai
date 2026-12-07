package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.example.data.local.JournalEntryEntity
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.MaxLime
import com.example.ui.theme.MaxOnLime
import com.example.ui.theme.MaxSkyBlue
import com.example.ui.theme.MaxWarning
import com.example.util.DateUtils

@Composable
fun JournalScreen(
    entries: List<JournalEntryEntity>,
    onAddEntry: (title: String, content: String, mood: String, tags: String, promptUsed: String) -> Unit,
    onUpdateEntry: (JournalEntryEntity) -> Unit,
    onDeleteEntry: (Long) -> Unit,
    onShareEntryWithCoach: (JournalEntryEntity) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var searchQuery by remember { mutableStateOf("") }
    var showEditorDialog by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<JournalEntryEntity?>(null) }
    var preselectedPrompt by remember { mutableStateOf("") }

    val prompts = listOf(
        "מה הלך טוב היום?",
        "מה אתגר אותי?",
        "מה למדתי?",
        "ממה אני נמנע?",
        "מה הכי חשוב כרגע?"
    )

    val filteredEntries = remember(entries, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isBlank()) entries
        else entries.filter {
            it.title.lowercase().contains(q) ||
                it.content.lowercase().contains(q) ||
                it.tags.lowercase().contains(q) ||
                it.mood.lowercase().contains(q)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "חזרה")
                    }
                    Column {
                        Text("יומן אישי", style = MaterialTheme.typography.headlineMedium)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaxLime, modifier = Modifier.size(13.dp))
                            Text(
                                "שמור מקומית ופרטי — משותף עם AI רק בבחירה מפורשת",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Button(
                    onClick = {
                        preselectedPrompt = ""
                        editingEntry = null
                        showEditorDialog = true
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = MaxLime, contentColor = MaxOnLime),
                    modifier = Modifier.testTag("journal_add_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("כתוב")
                }
            }
        }

        // Reflection Prompts Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("שאלות לרפלקציה מהירה:", style = MaterialTheme.typography.labelLarge, color = MaxLime)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    prompts.forEach { prompt ->
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.clickable {
                                preselectedPrompt = prompt
                                editingEntry = null
                                showEditorDialog = true
                            }
                        ) {
                            Text(
                                text = prompt,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        // Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("חפש לפי כותרת, תוכן, מצב רוח או תגיות...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "חיפוש") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("journal_search_input"),
                singleLine = true,
                shape = RoundedCornerShape(24.dp)
            )
        }

        if (filteredEntries.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Book,
                    title = if (entries.isEmpty()) "היומן האישי ריק" else "לא נמצאו תוצאות",
                    subtitle = if (entries.isEmpty()) {
                        "כתוב מחשבות, תובנות או רפלקציה יומית. הכל נשאר פרטי במכשיר."
                    } else {
                        "נסה מילת חיפוש אחרת."
                    },
                    actionLabel = if (entries.isEmpty()) "רשומה ראשונה" else null,
                    onAction = if (entries.isEmpty()) {
                        {
                            preselectedPrompt = prompts.first()
                            showEditorDialog = true
                        }
                    } else null
                )
            }
        } else {
            items(filteredEntries, key = { it.id }) { entry ->
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.title.ifBlank { "רשומה ללא כותרת" }, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${DateUtils.formatDateTimeHe(entry.createdAt)} · ${entry.mood}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaxSkyBlue
                                )
                            }
                            Row {
                                IconButton(onClick = {
                                    editingEntry = entry
                                    preselectedPrompt = entry.promptUsed
                                    showEditorDialog = true
                                }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "עריכה", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDeleteEntry(entry.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "מחיקה", tint = MaxWarning, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        if (entry.promptUsed.isNotBlank()) {
                            Text(
                                text = "שאלה: ${entry.promptUsed}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaxLime
                            )
                        }

                        Text(
                            text = entry.content,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        if (entry.tags.isNotBlank()) {
                            Text(
                                text = "תגיות: ${entry.tags}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        OutlinedButton(
                            onClick = { onShareEntryWithCoach(entry) },
                            shape = CircleShape,
                            modifier = Modifier.testTag("journal_share_coach_${entry.id}")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("שתף רשומה זו עם המאמן")
                        }
                    }
                }
            }
        }
    }

    if (showEditorDialog) {
        JournalEditorDialog(
            initialEntry = editingEntry,
            initialPrompt = preselectedPrompt,
            onDismiss = { showEditorDialog = false },
            onSave = { title, content, mood, tags, prompt ->
                val current = editingEntry
                if (current == null) {
                    onAddEntry(title, content, mood, tags, prompt)
                } else {
                    onUpdateEntry(
                        current.copy(
                            title = title,
                            content = content,
                            mood = mood,
                            tags = tags,
                            promptUsed = prompt,
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                }
                showEditorDialog = false
            }
        )
    }
}

@Composable
private fun JournalEditorDialog(
    initialEntry: JournalEntryEntity?,
    initialPrompt: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String) -> Unit
) {
    val moods = listOf("בהיר", "רגוע", "ממוקד", "מהורהר", "עייף", "מאתגר")
    var title by remember(initialEntry) { mutableStateOf(initialEntry?.title ?: initialPrompt) }
    var content by remember(initialEntry) { mutableStateOf(initialEntry?.content.orEmpty()) }
    var mood by remember(initialEntry) { mutableStateOf(initialEntry?.mood ?: "בהיר") }
    var tags by remember(initialEntry) { mutableStateOf(initialEntry?.tags.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialEntry == null) "רשומת יומן חדשה" else "עריכת רשומה") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (initialPrompt.isNotBlank()) {
                    Text(initialPrompt, style = MaterialTheme.typography.labelMedium, color = MaxLime)
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("כותרת") },
                    modifier = Modifier.fillMaxWidth().testTag("journal_title_input"),
                    singleLine = true
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("מה על הלב ובמחשבה?") },
                    modifier = Modifier.fillMaxWidth().testTag("journal_content_input"),
                    minLines = 4,
                    maxLines = 8
                )
                Text("מצב רוח", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    moods.forEach { m ->
                        FilterChip(
                            selected = mood == m,
                            onClick = { mood = m },
                            label = { Text(m) }
                        )
                    }
                }
                OutlinedTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    label = { Text("תגיות מופרדות בפסיק (אופציונלי)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (content.isNotBlank()) {
                        onSave(title.ifBlank { "רשומה יומית" }, content, mood, tags, initialPrompt)
                    }
                },
                enabled = content.isNotBlank(),
                modifier = Modifier.testTag("journal_save_button")
            ) { Text("שמור") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("ביטול") }
        }
    )
}
