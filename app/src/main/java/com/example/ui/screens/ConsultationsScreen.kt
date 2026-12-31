package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ChatMessage
import com.example.model.Consultation
import com.example.model.ConsultationStatus
import com.example.model.FinancialConsultant
import com.example.model.SharedDataType
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FundFlowCard
import com.example.ui.components.StatusPill

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConsultationsScreen(
    consultations: List<Consultation>,
    approvedConsultants: List<FinancialConsultant> = emptyList(),
    autoOpenRequestDialog: Boolean = false,
    onClearAutoOpenRequest: () -> Unit = {},
    sharedDataPreviewProvider: (Set<SharedDataType>) -> String = { "" },
    onCreateRequest: (String, String, Set<SharedDataType>, () -> Unit) -> Unit,
    onOpenChat: (Consultation) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showRequestDialog by remember { mutableStateOf(false) }

    LaunchedEffect(autoOpenRequestDialog) {
        if (autoOpenRequestDialog) {
            showRequestDialog = true
            onClearAutoOpenRequest()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                title = { Text("Financial Consultations") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                LazyColumn(
                    modifier = Modifier.widthIn(max = 680.dp).fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        FundFlowCard {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    "Request guidance from a verified Malaysian financial consultant in a private 1-on-1 chat.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (approvedConsultants.isNotEmpty()) {
                        item {
                            Text(
                                "Verified Consultants Directory (${approvedConsultants.size})",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        items(approvedConsultants, key = { "dir_${it.consultantId}" }) { fc ->
                            FundFlowCard {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(fc.fullName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                        StatusPill(
                                            label = if (fc.yearsExperience > 0) "${fc.yearsExperience} yr exp" else "Verified",
                                            tone = "APPROVED"
                                        )
                                    }
                                    if (fc.specialization.isNotBlank()) {
                                        Text(
                                            fc.specialization,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    if (fc.bio.isNotBlank()) {
                                        Text(
                                            fc.bio,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2
                                        )
                                    }
                                }
                            }
                        }
                        item {
                            Text("My Consultations", style = MaterialTheme.typography.titleMedium)
                        }
                    }

                    if (consultations.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.SupportAgent,
                                title = "No consultations yet",
                                subtitle = "Ask a question about your budget, expenses, or savings goals to start a private consultation.",
                                actionLabel = "New Request",
                                onAction = { showRequestDialog = true }
                            )
                        }
                    } else {
                        items(consultations, key = { it.consultationId }) { item ->
                            ConsultationSummaryCard(
                                consultation = item,
                                onClick = { onOpenChat(item) }
                            )
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showRequestDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("new_consultation_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Request consultation")
        }
    }

    if (showRequestDialog) {
        NewConsultationDialog(
            sharedDataPreviewProvider = sharedDataPreviewProvider,
            onDismiss = { showRequestDialog = false },
            onSubmit = { topic, question, sharedData ->
                onCreateRequest(topic, question, sharedData) {
                    showRequestDialog = false
                }
            }
        )
    }
}

@Composable
fun ConsultationSummaryCard(
    consultation: Consultation,
    onClick: () -> Unit,
    actions: (@Composable () -> Unit)? = null
) {
    FundFlowCard(modifier = Modifier.clickable(onClick = onClick)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(consultation.topic, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                StatusPill(
                    label = consultation.status.name,
                    tone = when (consultation.status) {
                        ConsultationStatus.ACTIVE -> "ACTIVE"
                        ConsultationStatus.OPEN -> "PENDING"
                        ConsultationStatus.DECLINED -> "REJECTED"
                        ConsultationStatus.CLOSED -> "INFO"
                    }
                )
            }
            Text(
                consultation.question,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3
            )
            if (consultation.sharedData.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Rounded.Share,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        "Shared (${consultation.sharedData.size}): ${consultation.sharedData.joinToString(", ") { it.label }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
            if (consultation.consultantName.isNotBlank()) {
                Text(
                    "Consultant: ${consultation.consultantName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            actions?.invoke()
        }
    }
}

@Composable
private fun NewConsultationDialog(
    sharedDataPreviewProvider: (Set<SharedDataType>) -> String,
    onDismiss: () -> Unit,
    onSubmit: (String, String, Set<SharedDataType>) -> Unit
) {
    var topic by remember { mutableStateOf("") }
    var question by remember { mutableStateOf("") }
    var selectedData by remember { mutableStateOf<Set<SharedDataType>>(emptySet()) }
    var consentChecked by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val previewText = remember(selectedData) {
        if (selectedData.isEmpty()) "" else sharedDataPreviewProvider(selectedData)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Request Consultation") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it.take(100); error = null },
                    label = { Text("Topic") },
                    placeholder = { Text("e.g., Balancing student budget") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("consultation_topic_input")
                )
                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it.take(800); error = null },
                    label = { Text("Your Question") },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("consultation_question_input")
                )
                Text(
                    "Optional: Share Financial Summary",
                    style = MaterialTheme.typography.labelLarge
                )
                Text(
                    "Select which data the assigned consultant may view during this session.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SharedDataType.entries.forEach { dataType ->
                        val isChecked = dataType in selectedData
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedData = if (isChecked) {
                                        selectedData - dataType
                                    } else {
                                        selectedData + dataType
                                    }
                                    if (selectedData.isEmpty()) consentChecked = false
                                    error = null
                                }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { checked ->
                                    selectedData = if (checked) {
                                        selectedData + dataType
                                    } else {
                                        selectedData - dataType
                                    }
                                    if (selectedData.isEmpty()) consentChecked = false
                                    error = null
                                }
                            )
                            Text(dataType.label, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                if (selectedData.isNotEmpty() && previewText.isNotBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "Shared Snapshot Preview",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                previewText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                if (selectedData.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { consentChecked = !consentChecked; error = null },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = consentChecked,
                            onCheckedChange = { consentChecked = it; error = null },
                            modifier = Modifier.testTag("consultation_consent_checkbox")
                        )
                        Text(
                            "I consent to sharing the selected summary above with the assigned consultant.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        topic.isBlank() -> error = "Please enter a topic."
                        question.isBlank() -> error = "Please enter your question."
                        selectedData.isNotEmpty() && !consentChecked ->
                            error = "Please confirm consent to share selected financial data."
                        else -> onSubmit(topic.trim(), question.trim(), selectedData)
                    }
                },
                modifier = Modifier.testTag("submit_consultation_button")
            ) { Text("Submit") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConsultationChatScreen(
    consultation: Consultation,
    currentUserUid: String,
    messages: List<ChatMessage>,
    onSendMessage: (String, () -> Unit) -> Unit,
    onCloseSession: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var draft by remember { mutableStateOf("") }
    var showCloseDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    Text(consultation.topic, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                    Text(
                        "Status: ${consultation.status.name}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            },
            actions = {
                if (consultation.status == ConsultationStatus.ACTIVE || consultation.status == ConsultationStatus.OPEN) {
                    OutlinedButton(
                        onClick = { showCloseDialog = true },
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("End")
                    }
                }
            }
        )

        var sharedExpanded by remember { mutableStateOf(false) }
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    "Question: ${consultation.question}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium
                )
                if (consultation.sharedDataSummary.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { sharedExpanded = !sharedExpanded },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Share,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                "Consented Financial Summary (${consultation.sharedData.size})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Icon(
                            imageVector = if (sharedExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (sharedExpanded) "Collapse summary" else "Expand summary",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (sharedExpanded) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                consultation.sharedDataSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = when (consultation.status) {
                                ConsultationStatus.OPEN -> "Waiting for a verified consultant to accept this request."
                                ConsultationStatus.ACTIVE -> "Chat session is live. Send a message below."
                                ConsultationStatus.DECLINED -> "This request was declined."
                                ConsultationStatus.CLOSED -> "This consultation session is closed."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(messages, key = { it.messageId }) { msg ->
                    val isMine = msg.senderId == currentUserUid
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            shape = RoundedCornerShape(
                                topStart = 16.dp,
                                topEnd = 16.dp,
                                bottomStart = if (isMine) 16.dp else 4.dp,
                                bottomEnd = if (isMine) 4.dp else 16.dp
                            ),
                            color = if (isMine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.widthIn(max = 290.dp)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                Text(
                                    msg.senderName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isMine) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                                    else MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    msg.content,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isMine) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        if (consultation.status == ConsultationStatus.ACTIVE) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { if (it.length <= 1000) draft = it },
                    placeholder = { Text("Type a message...") },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.weight(1f).testTag("chat_message_input")
                )
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        if (draft.isNotBlank()) {
                            onSendMessage(draft) { draft = "" }
                        }
                    },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .testTag("chat_send_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send",
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }

    if (showCloseDialog) {
        ConfirmActionDialog(
            title = "End Consultation Session",
            message = "Closing this session locks the chat history permanently.",
            confirmLabel = "End Session",
            onConfirm = {
                showCloseDialog = false
                onCloseSession()
            },
            onDismiss = { showCloseDialog = false }
        )
    }
}
