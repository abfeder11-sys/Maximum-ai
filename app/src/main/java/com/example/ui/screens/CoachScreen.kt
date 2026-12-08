package com.example.ui.screens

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.CoachPlanDraft
import com.example.ai.ProposedAction
import com.example.ai.ProposedActionJson
import com.example.data.local.ChatMessageEntity
import com.example.data.local.JournalEntryEntity
import com.example.data.model.CoachMode
import com.example.ui.CoachPlanUiState
import com.example.ui.CoachUiState
import com.example.ui.components.CoachPlanBuilderDialog
import com.example.ui.theme.MaxEmerald
import com.example.ui.theme.MaxLime
import com.example.ui.theme.MaxOnLime
import com.example.ui.theme.MaxSkyBlue
import com.example.ui.theme.MaxWarning

@Composable
fun CoachScreen(
    messages: List<ChatMessageEntity>,
    activeMode: CoachMode,
    aiEnabled: Boolean,
    firebaseInitialized: Boolean,
    coachUiState: CoachUiState,
    coachPlanState: CoachPlanUiState,
    isOnline: Boolean,
    prefillPrompt: String?,
    attachedJournalEntry: JournalEntryEntity?,
    onClearPrefill: () -> Unit,
    onClearAttachedJournal: () -> Unit,
    onSelectMode: (CoachMode) -> Unit,
    onSendMessage: (String, JournalEntryEntity?, Boolean) -> Unit,
    onRequestLocalFallback: () -> Unit,
    onApproveActions: (ChatMessageEntity, List<ProposedAction>) -> Unit,
    onRejectActions: (ChatMessageEntity) -> Unit,
    onDismissError: () -> Unit,
    onClearChat: () -> Unit,
    onRequestCoachPlan: (String, String) -> Unit,
    onUpdateCoachPlanDraft: (CoachPlanDraft) -> Unit,
    onConfirmCoachPlan: (CoachPlanDraft) -> Unit,
    onDismissCoachPlan: () -> Unit,
    modifier: Modifier = Modifier
) {
    var inputText by remember { mutableStateOf("") }
    var showClearDialog by remember { mutableStateOf(false) }
    var showPlanBuilderDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(prefillPrompt) {
        if (!prefillPrompt.isNullOrBlank()) {
            inputText = prefillPrompt
            onClearPrefill()
        }
    }

    LaunchedEffect(messages.size, coachUiState) {
        val total = listState.layoutInfo.totalItemsCount
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        } else if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
    ) {
        // Header
        Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.size(40.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_coach_avatar),
                        contentDescription = "סמל המאמן MAXIMUM",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = "MAXIMUM AI · ${activeMode.titleHe}", style = MaterialTheme.typography.titleMedium)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        val activeAi = isOnline && aiEnabled && firebaseInitialized
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (activeAi) MaxEmerald else MaxWarning)
                        )
                        Text(
                            text = when {
                                !aiEnabled -> "AI כבוי (מצב מקומי)"
                                !firebaseInitialized -> "Firebase לא מוגדר (חסר google-services.json)"
                                !isOnline -> "ללא אינטרנט (מצב מקומי)"
                                else -> "מחובר · הקשר מלא פעיל"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (activeAi) MaxEmerald else MaxWarning
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = MaxLime.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, MaxLime.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .clickable { showPlanBuilderDialog = true }
                            .testTag("open_plan_builder_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = "בניית תוכנית", tint = MaxLime, modifier = Modifier.size(15.dp))
                            Text("בנה תוכנית", style = MaterialTheme.typography.labelMedium, color = MaxLime)
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .size(38.dp)
                            .clickable(enabled = messages.isNotEmpty()) { showClearDialog = true }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = "ניקוי היסטוריית שיחה",
                                tint = if (messages.isNotEmpty()) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // 5 Coach Modes Selector Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CoachMode.entries.forEach { mode ->
                FilterChip(
                    selected = activeMode == mode,
                    onClick = { onSelectMode(mode) },
                    leadingIcon = {
                        Icon(mode.icon, contentDescription = null, modifier = Modifier.size(15.dp))
                    },
                    label = { Text(mode.shortTitleHe) },
                    modifier = Modifier.testTag("coach_mode_${mode.name.lowercase()}")
                )
            }
        }

        if (!isOnline || !aiEnabled || !firebaseInitialized) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.WifiOff, contentDescription = null, modifier = Modifier.size(17.dp))
                        Text(
                            text = when {
                                !aiEnabled -> "AI כבוי בהגדרות — ניתן להפעיל הכוונה מקומית."
                                !firebaseInitialized -> "Firebase לא מוגדר ב-APK זה (google-services.json חסר) — ניתן להשתמש בהכוונה מקומית."
                                else -> "אין רשת — ניתן לקבל הכוונה מקומית מהירה."
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    TextButton(
                        onClick = onRequestLocalFallback,
                        modifier = Modifier.testTag("coach_local_fallback_button")
                    ) {
                        Text("הכוונה מקומית")
                    }
                }
            }
        }

        // Messages List
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier.size(30.dp).clip(CircleShape).background(MaxLime),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Bolt, contentDescription = null, tint = MaxOnLime, modifier = Modifier.size(18.dp))
                                }
                                Text(activeMode.titleHe, style = MaterialTheme.typography.titleLarge)
                            }
                            Text(activeMode.descriptionHe, style = MaterialTheme.typography.bodyMedium, color = MaxLime)
                            Text(
                                "כתוב בטבעיות מה קורה עכשיו, או השתמש ב׳בנה תוכנית׳ כדי להפוך מטרה גדולה לאבני דרך ומשימות הניתנות לעריכה לפני השמירה.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = { showPlanBuilderDialog = true },
                                shape = CircleShape
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaxLime, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("פתח בונה תוכניות עבודה (AI)")
                            }
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                val isUser = msg.role == "user"
                val proposed = remember(msg.pendingActionsJson) { ProposedActionJson.decode(msg.pendingActionsJson) }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (isUser) Alignment.Start else Alignment.End
                ) {
                    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (isUser) {
                            Box(
                                modifier = Modifier.size(28.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Person, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(
                                topStart = 18.dp,
                                topEnd = 18.dp,
                                bottomStart = if (isUser) 6.dp else 18.dp,
                                bottomEnd = if (isUser) 18.dp else 6.dp
                            ),
                            color = if (isUser) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.widthIn(max = 295.dp)
                        ) {
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
                            )
                        }

                        if (!isUser) {
                            Box(
                                modifier = Modifier.size(28.dp).clip(CircleShape).background(MaxLime.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = MaxLime, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    if (!isUser && proposed.isNotEmpty() && !msg.actionsResolved) {
                        Spacer(Modifier.height(8.dp))
                        ProposedActionsCard(
                            actions = proposed,
                            onApprove = { selected -> onApproveActions(msg, selected) },
                            onReject = { onRejectActions(msg) }
                        )
                    }
                }
            }

            if (coachUiState is CoachUiState.Loading) {
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaxLime)
                                Text("MAXIMUM מנתח...", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            if (coachUiState is CoachUiState.Streaming) {
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaxLime.copy(alpha = 0.45f)),
                            modifier = Modifier.widthIn(max = 300.dp)
                        ) {
                            Text(
                                text = coachUiState.partialText,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
                            )
                        }
                    }
                }
            }
        }

        if (coachUiState is CoachUiState.Error) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .testTag("coach_error_banner")
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = coachUiState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = onRequestLocalFallback) { Text("קבל הכוונה מקומית") }
                        TextButton(onClick = onDismissError) { Text("סגור") }
                    }
                }
            }
        }

        attachedJournalEntry?.let { entry ->
            Surface(
                color = MaxSkyBlue.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, MaxSkyBlue.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Book, contentDescription = null, tint = MaxSkyBlue, modifier = Modifier.size(16.dp))
                        Text("מצורף לבקשה זו בלבד: ${entry.title}", style = MaterialTheme.typography.labelMedium, color = MaxSkyBlue)
                    }
                    IconButton(onClick = onClearAttachedJournal, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "הסר צירוף", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            activeMode.starterPrompts.forEach { prompt ->
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.clickable { inputText = prompt }
                ) {
                    Text(
                        text = prompt,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text("כתוב למאמן (${activeMode.shortTitleHe})...") },
                modifier = Modifier.weight(1f).testTag("coach_message_input"),
                maxLines = 4,
                shape = RoundedCornerShape(26.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = MaxLime.copy(alpha = 0.7f),
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                )
            )
            IconButton(
                onClick = {
                    val toSend = inputText.trim()
                    if (toSend.isNotBlank()) {
                        inputText = ""
                        onSendMessage(toSend, attachedJournalEntry, false)
                        onClearAttachedJournal()
                    }
                },
                enabled = inputText.isNotBlank() &&
                    coachUiState !is CoachUiState.Loading &&
                    coachUiState !is CoachUiState.Streaming,
                modifier = Modifier
                    .size(50.dp)
                    .background(
                        color = if (inputText.isNotBlank()) MaxLime else MaterialTheme.colorScheme.surface,
                        shape = CircleShape
                    )
                    .testTag("coach_send_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = "שלח למאמן",
                    tint = if (inputText.isNotBlank()) MaxOnLime else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("ניקוי היסטוריית שיחה") },
            text = { Text("האם למחוק את הודעות הצ'אט מהמכשיר? עובדות ותובנות שנשמרו בפרופיל יישארו שמורות.") },
            confirmButton = {
                Button(onClick = {
                    onClearChat()
                    showClearDialog = false
                }) { Text("נקה שיחה") }
            },
            dismissButton = { TextButton(onClick = { showClearDialog = false }) { Text("ביטול") } }
        )
    }

    if (showPlanBuilderDialog || coachPlanState !is CoachPlanUiState.Idle) {
        CoachPlanBuilderDialog(
            planState = coachPlanState,
            onRequestPlan = onRequestCoachPlan,
            onUpdateDraft = onUpdateCoachPlanDraft,
            onConfirmSavePlan = { draft ->
                onConfirmCoachPlan(draft)
                showPlanBuilderDialog = false
            },
            onDismiss = {
                onDismissCoachPlan()
                showPlanBuilderDialog = false
            }
        )
    }
}

@Composable
private fun ProposedActionsCard(
    actions: List<ProposedAction>,
    onApprove: (List<ProposedAction>) -> Unit,
    onReject: () -> Unit
) {
    val selectedMap = remember(actions) {
        mutableStateMapOf<String, Boolean>().apply { actions.forEach { put(it.id, true) } }
    }

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaxLime.copy(alpha = 0.55f)),
        modifier = Modifier.widthIn(max = 320.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("הצעה לעדכון המערכת (מחכה לאישורך):", style = MaterialTheme.typography.labelLarge, color = MaxLime)
            actions.forEach { action ->
                val checked = selectedMap[action.id] ?: true
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedMap[action.id] = !checked }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = checked, onCheckedChange = { selectedMap[action.id] = it })
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${action.type.labelHe}: ${action.title}", style = MaterialTheme.typography.bodySmall)
                        if (action.description.isNotBlank()) {
                            Text(action.description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onApprove(actions.filter { selectedMap[it.id] == true }) },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = MaxLime, contentColor = MaxOnLime),
                    modifier = Modifier.weight(1f).testTag("approve_coach_actions_button")
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("אשר והחל")
                }
                OutlinedButton(onClick = onReject, shape = CircleShape, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("דחה")
                }
            }
        }
    }
}
