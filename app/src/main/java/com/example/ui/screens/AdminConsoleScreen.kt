package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.example.data.decodeBase64Bitmap
import com.example.model.ConsultantApplication
import com.example.model.RequestStatus
import com.example.model.StudentSubscriptionRequest
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FundFlowCard
import com.example.ui.components.StatusPill

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminConsoleScreen(
    studentRequests: List<StudentSubscriptionRequest>,
    consultantApplications: List<ConsultantApplication>,
    onReviewStudentRequest: (StudentSubscriptionRequest, Boolean, String) -> Unit,
    onReviewConsultantApp: (ConsultantApplication, Boolean, String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Student Requests", "Consultants")
    var rejectStudentCandidate by remember { mutableStateOf<StudentSubscriptionRequest?>(null) }
    var rejectConsultantCandidate by remember { mutableStateOf<ConsultantApplication?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Operations Officer Console") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            }
        )
        PrimaryTabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(label) }
                )
            }
        }
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.widthIn(max = 680.dp).fillMaxSize(),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (selectedTab == 0) {
                    if (studentRequests.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.AdminPanelSettings,
                                title = "No student requests",
                                subtitle = "Student verification proofs submitted by account holders will appear here."
                            )
                        }
                    } else {
                        items(studentRequests, key = { it.requestId }) { req ->
                            FundFlowCard {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(req.applicantName.ifBlank { "Student Applicant" }, style = MaterialTheme.typography.titleMedium)
                                        StatusPill(label = req.status.name, tone = req.status.name)
                                    }
                                    Text(
                                        "${req.institutionName} • Matric ID: ${req.matricId.ifBlank { req.studentIdNumber }}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    if (req.studentEmail.isNotBlank()) {
                                        Text(
                                            "Student email: ${req.studentEmail}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    if (req.documentKey.isNotBlank()) {
                                        Text(
                                            "Enrolment proof: ${req.documentKey}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    val bitmap = remember(req.proofImageData) { decodeBase64Bitmap(req.proofImageData) }
                                    if (bitmap != null) {
                                        Image(
                                            bitmap = bitmap.asImageBitmap(),
                                            contentDescription = "Student enrolment proof",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(140.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                        )
                                    }
                                    if (req.status == RequestStatus.PENDING) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                            Button(
                                                onClick = { onReviewStudentRequest(req, true, "Enrolment verified") },
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.weight(1f)
                                            ) { Text("Approve") }
                                            OutlinedButton(
                                                onClick = { rejectStudentCandidate = req },
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.weight(1f)
                                            ) { Text("Reject") }
                                        }
                                    } else if (req.reviewReason.isNotBlank()) {
                                        Text("Note: ${req.reviewReason}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    if (consultantApplications.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.AdminPanelSettings,
                                title = "No consultant applications",
                                subtitle = "Consultant credential submissions will appear here for approval."
                            )
                        }
                    } else {
                        items(consultantApplications, key = { it.userId }) { app ->
                            FundFlowCard {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    val isLicenseActive = app.isLicenseActive()
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(app.fullName, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                        StatusPill(label = app.status.name, tone = app.status.name)
                                    }
                                    if (app.identityNo.isNotBlank() || app.email.isNotBlank() || app.phoneNumber.isNotBlank()) {
                                        Text(
                                            listOfNotNull(
                                                app.identityNo.takeIf { it.isNotBlank() }?.let { "ID: $it" },
                                                app.email.takeIf { it.isNotBlank() },
                                                app.phoneNumber.takeIf { it.isNotBlank() }
                                            ).joinToString(" • "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "${app.regulatoryCategory.displayName}: ${app.licenseNo}",
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (app.licenseExpiryMillis > 0L) {
                                            StatusPill(
                                                label = if (isLicenseActive) "LICENSE ACTIVE" else "EXPIRED",
                                                tone = if (isLicenseActive) "APPROVED" else "REJECTED"
                                            )
                                        }
                                    }
                                    Text(
                                        "${app.firmName.ifBlank { "Independent" }} • ${app.yearsExperience} yr(s) exp • ${app.specialization}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (app.qualifications.isNotEmpty()) {
                                        Text(
                                            "Qualifications: ${app.qualifications.joinToString(", ") { it.name }}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(app.bio, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        "Declarations: Fit & Proper ${if (app.isFitProperDeclared) "✓" else "✗"} • Terms ${if (app.isTermsAccepted) "✓" else "✗"} • Accuracy ${if (app.isAccuracyConfirmed) "✓" else "✗"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (app.allDeclarationsAccepted()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                    )
                                    val docPreviews = listOf(
                                        "Photo" to app.photoData,
                                        "ID Document" to app.idDocumentData,
                                        "License Certificate" to app.licenseCertData,
                                        "Qualification Certificate" to app.qualificationDocData
                                    ).filter { it.second.isNotBlank() }
                                    docPreviews.forEach { (label, data) ->
                                        val bmp = remember(data) { decodeBase64Bitmap(data) }
                                        if (bmp != null) {
                                            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = label,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(130.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                            )
                                        }
                                    }
                                    if (app.status == RequestStatus.PENDING) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                            Button(
                                                onClick = { onReviewConsultantApp(app, true, "Credentials verified") },
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.weight(1f)
                                            ) { Text("Approve") }
                                            OutlinedButton(
                                                onClick = { rejectConsultantCandidate = app },
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.weight(1f)
                                            ) { Text("Reject") }
                                        }
                                    } else if (app.reviewReason.isNotBlank()) {
                                        Text("Note: ${app.reviewReason}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    rejectStudentCandidate?.let { req ->
        RejectReasonDialog(
            title = "Reject Student Request",
            onDismiss = { rejectStudentCandidate = null },
            onConfirm = { reason ->
                onReviewStudentRequest(req, false, reason)
                rejectStudentCandidate = null
            }
        )
    }

    rejectConsultantCandidate?.let { app ->
        RejectReasonDialog(
            title = "Reject Consultant Application",
            onDismiss = { rejectConsultantCandidate = null },
            onConfirm = { reason ->
                onReviewConsultantApp(app, false, reason)
                rejectConsultantCandidate = null
            }
        )
    }
}

@Composable
private fun RejectReasonDialog(
    title: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var reason by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it.take(300) },
                label = { Text("Rejection reason") },
                placeholder = { Text("Document blurry or expired") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(onClick = { onConfirm(reason) }) { Text("Reject") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
