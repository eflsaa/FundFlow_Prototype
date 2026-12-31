package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.encodePngDocument
import com.example.model.Payment
import com.example.model.RequestStatus
import com.example.model.StudentSubscriptionRequest
import com.example.model.Subscription
import com.example.model.SubscriptionTier
import com.example.service.FundFlowFormatters
import com.example.service.FundFlowFormatters.formatMoney
import com.example.service.FundFlowFormatters.formatShortDate
import com.example.ui.components.FundFlowCard
import com.example.ui.components.StatusPill
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionScreen(
    subscription: Subscription,
    payments: List<Payment>,
    requests: List<StudentSubscriptionRequest>,
    currency: String,
    onActivateSubscription: (SubscriptionTier, Double) -> Unit,
    onSubmitStudentRequest: (String, String, String, String?, String?, () -> Unit) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentTier = subscription.planType
    val latestStudentReq = requests.firstOrNull()
    val studentApproved = latestStudentReq?.status == RequestStatus.APPROVED
    val studentPending = latestStudentReq?.status == RequestStatus.PENDING
    val studentRejected = latestStudentReq?.status == RequestStatus.REJECTED

    val otherOption = "Other Malaysian University / College"
    var showStudentForm by remember { mutableStateOf(false) }
    var selectedInstitution by remember(latestStudentReq) {
        val existing = latestStudentReq?.institutionName.orEmpty()
        mutableStateOf(
            when {
                existing in FundFlowFormatters.MALAYSIAN_INSTITUTIONS -> existing
                existing.isNotBlank() -> otherOption
                else -> FundFlowFormatters.MALAYSIAN_INSTITUTIONS.first()
            }
        )
    }
    var customInstitution by remember(latestStudentReq) {
        val existing = latestStudentReq?.institutionName.orEmpty()
        mutableStateOf(if (existing.isNotBlank() && existing !in FundFlowFormatters.MALAYSIAN_INSTITUTIONS) existing else "")
    }
    var institutionExpanded by remember { mutableStateOf(false) }
    var matricId by remember(latestStudentReq) { mutableStateOf(latestStudentReq?.matricId ?: "") }
    var studentEmail by remember(latestStudentReq) { mutableStateOf(latestStudentReq?.studentEmail ?: "") }
    var attachedFileName by remember { mutableStateOf<String?>(null) }
    var attachedBase64 by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    val pngPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val result = encodePngDocument(context, uri)
                if (result.document != null) {
                    attachedFileName = result.document.fileName
                    attachedBase64 = result.document.base64Jpeg
                    error = null
                } else {
                    attachedFileName = null
                    attachedBase64 = null
                    error = result.error ?: "Please upload a valid PNG (.png) file."
                }
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Subscription Plans") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            }
        )
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.widthIn(max = 680.dp).fillMaxSize(),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    FundFlowCard {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                "Demo Billing: Paid plan activations record a simulated payment entry in Firestore without charging a real card.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                item {
                    PlanOptionCard(
                        title = "Free Plan",
                        price = "RM 0.00 / mo",
                        features = listOf(
                            "Savings balance & manual expense tracking",
                            "Monthly budgets & savings goals",
                            "Expense overview & spending breakdown"
                        ),
                        isCurrent = currentTier == SubscriptionTier.FREE,
                        ctaLabel = "Switch to Free Plan",
                        onSelect = { onActivateSubscription(SubscriptionTier.FREE, 0.0) }
                    )
                }

                item {
                    val studentCta = when {
                        studentApproved && currentTier != SubscriptionTier.STUDENT -> "Activate Student Plan (Demo Billing)"
                        studentPending -> "Verification Pending Officer Review"
                        studentRejected -> if (showStudentForm) "Hide Form" else "Resubmit Student Proof"
                        else -> if (showStudentForm) "Hide Verification Form" else "Verify Student Status"
                    }
                    PlanOptionCard(
                        title = "Student Plan",
                        price = "RM 9.90 / mo",
                        features = listOf(
                            "All Free features + AI forecast guidance",
                            "Priority student savings plan insights",
                            "Requires Operations Officer proof approval"
                        ),
                        isCurrent = currentTier == SubscriptionTier.STUDENT,
                        ctaLabel = studentCta,
                        ctaEnabled = !studentPending,
                        onSelect = {
                            if (studentApproved) {
                                onActivateSubscription(SubscriptionTier.STUDENT, 9.90)
                            } else if (!studentPending) {
                                showStudentForm = !showStudentForm
                            }
                        }
                    )
                }

                if (showStudentForm && !studentApproved && !studentPending) {
                    item {
                        FundFlowCard {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    if (studentRejected) "Resubmit Student Enrolment Proof" else "Student Enrolment Verification",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                ExposedDropdownMenuBox(
                                    expanded = institutionExpanded,
                                    onExpandedChange = { institutionExpanded = it }
                                ) {
                                    OutlinedTextField(
                                        value = selectedInstitution,
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("University / College in Malaysia") },
                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = institutionExpanded) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                            .testTag("student_institution_dropdown")
                                    )
                                    ExposedDropdownMenu(
                                        expanded = institutionExpanded,
                                        onDismissRequest = { institutionExpanded = false }
                                    ) {
                                        FundFlowFormatters.MALAYSIAN_INSTITUTIONS.forEach { inst ->
                                            DropdownMenuItem(
                                                text = { Text(inst) },
                                                onClick = {
                                                    selectedInstitution = inst
                                                    institutionExpanded = false
                                                    error = null
                                                }
                                            )
                                        }
                                    }
                                }
                                if (selectedInstitution == otherOption) {
                                    OutlinedTextField(
                                        value = customInstitution,
                                        onValueChange = { customInstitution = it.take(120); error = null },
                                        label = { Text("Enter University / College Name") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("student_institution_custom_input")
                                    )
                                }
                                OutlinedTextField(
                                    value = matricId,
                                    onValueChange = { matricId = it.take(40); error = null },
                                    label = { Text("Matric ID") },
                                    placeholder = { Text("e.g., S75412") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("student_id_input")
                                )
                                OutlinedTextField(
                                    value = studentEmail,
                                    onValueChange = { studentEmail = it.trim().take(160); error = null },
                                    label = { Text("Student Email Address") },
                                    placeholder = { Text("e.g., s75412@ocean.umt.edu.my") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                    modifier = Modifier.fillMaxWidth().testTag("student_email_input")
                                )
                                OutlinedButton(
                                    onClick = { pngPicker.launch(arrayOf("image/png")) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("upload_student_png_button")
                                ) {
                                    Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(attachedFileName ?: "Upload Enrolment Proof (PNG only)")
                                }
                                Text(
                                    text = "Only PNG (.png) files are accepted for enrolment proof.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                error?.let {
                                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                                }
                                Button(
                                    onClick = {
                                        val finalInstitution = if (selectedInstitution == otherOption) customInstitution.trim() else selectedInstitution
                                        val emailValid = studentEmail.contains("@") && studentEmail.contains(".")
                                        when {
                                            finalInstitution.isBlank() -> error = "Please choose your Malaysian university or college."
                                            matricId.isBlank() -> error = "Matric ID is required."
                                            !emailValid -> error = "Please enter a valid student email address."
                                            attachedBase64.isNullOrBlank() -> error = "Please upload your enrolment proof as a PNG file."
                                            else -> onSubmitStudentRequest(
                                                finalInstitution,
                                                matricId.trim(),
                                                studentEmail.trim(),
                                                attachedFileName,
                                                attachedBase64
                                            ) {
                                                showStudentForm = false
                                                attachedFileName = null
                                                attachedBase64 = null
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("submit_student_verification_button")
                                ) {
                                    Text(if (studentRejected) "Resubmit for Review" else "Submit for Officer Review")
                                }
                            }
                        }
                    }
                }

                item {
                    PlanOptionCard(
                        title = "Pro Plan",
                        price = "RM 19.90 / mo",
                        features = listOf(
                            "Full AI expense forecast & scenario planning",
                            "Unlimited financial goals & consultant requests",
                            "Priority Malaysian financial consultant access"
                        ),
                        isCurrent = currentTier == SubscriptionTier.PRO,
                        ctaLabel = "Activate Pro (Demo Billing)",
                        onSelect = { onActivateSubscription(SubscriptionTier.PRO, 19.90) }
                    )
                }

                if (requests.isNotEmpty()) {
                    item {
                        Text("Student Verification Status", style = MaterialTheme.typography.titleMedium)
                    }
                    items(requests, key = { it.requestId }) { req ->
                        FundFlowCard {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Student Plan Request", style = MaterialTheme.typography.titleSmall)
                                    StatusPill(label = req.status.name, tone = req.status.name)
                                }
                                if (req.institutionName.isNotBlank()) {
                                    Text(
                                        "${req.institutionName} • Matric ID: ${req.matricId}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (req.studentEmail.isNotBlank()) {
                                    Text(
                                        "Email: ${req.studentEmail}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (req.documentKey.isNotBlank()) {
                                    Text(
                                        "Proof file: ${req.documentKey}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (req.reviewReason.isNotBlank()) {
                                    Text(
                                        "Officer note: ${req.reviewReason}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                if (payments.isNotEmpty()) {
                    item {
                        Text("Demo Payment History", style = MaterialTheme.typography.titleMedium)
                    }
                    items(payments, key = { it.paymentId }) { pay ->
                        FundFlowCard {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        formatMoney(pay.amount.toDouble(), currency),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        "${pay.paymentReference} • ${formatShortDate(pay.paymentDate)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(label = pay.status.name, tone = if (pay.isSuccessful) "SUCCESS" else "WARNING")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanOptionCard(
    title: String,
    price: String,
    features: List<String>,
    isCurrent: Boolean,
    ctaLabel: String,
    ctaEnabled: Boolean = true,
    onSelect: () -> Unit
) {
    FundFlowCard {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                if (isCurrent) StatusPill(label = "ACTIVE", tone = "ACTIVE")
            }
            Text(price, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            features.forEach { feat ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(feat, style = MaterialTheme.typography.bodySmall)
                }
            }
            Spacer(Modifier.height(6.dp))
            if (!isCurrent) {
                Button(
                    onClick = onSelect,
                    enabled = ctaEnabled,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(ctaLabel)
                }
            }
        }
    }
}
