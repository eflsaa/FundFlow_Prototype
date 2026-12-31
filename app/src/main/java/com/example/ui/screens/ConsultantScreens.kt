package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.encodeDocumentThumbnail
import com.example.model.ApplicationDocument
import com.example.model.ConsultantApplication
import com.example.model.Consultation
import com.example.model.Qualification
import com.example.model.RegulatoryCategory
import com.example.model.RequestStatus
import com.example.service.FundFlowFormatters.formatShortDate
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FundFlowCard
import com.example.ui.components.StatusPill
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConsultantPortalScreen(
    application: ConsultantApplication?,
    openQueue: List<Consultation>,
    assignedQueue: List<Consultation>,
    onSubmitApplication: (ConsultantApplication, List<ApplicationDocument>, Boolean, () -> Unit) -> Unit,
    onRespondToConsultation: (String, String, Boolean) -> Unit,
    onOpenChat: (Consultation) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val isApproved = application?.status == RequestStatus.APPROVED
    val isPending = application?.status == RequestStatus.PENDING
    val isRejected = application?.status == RequestStatus.REJECTED

    // Personal & Identity details
    var fullName by remember(application) { mutableStateOf(application?.fullName ?: "") }
    var identityNo by remember(application) { mutableStateOf(application?.identityNo ?: "") }
    var email by remember(application) { mutableStateOf(application?.email ?: "") }
    var phoneNumber by remember(application) { mutableStateOf(application?.phoneNumber ?: "") }

    // Regulatory license details
    var regulatoryCategory by remember(application) {
        mutableStateOf(application?.regulatoryCategory ?: RegulatoryCategory.SC_CMSRL)
    }
    var categoryExpanded by remember { mutableStateOf(false) }
    var licenseNo by remember(application) { mutableStateOf(application?.licenseNo ?: "") }
    var licenseExpiryMillis by remember(application) {
        mutableLongStateOf(application?.licenseExpiryMillis ?: 0L)
    }
    var showExpiryPicker by remember { mutableStateOf(false) }
    var firmName by remember(application) { mutableStateOf(application?.firmName ?: "") }

    // Qualifications & experience
    var selectedQualifications by remember(application) {
        mutableStateOf(application?.qualifications?.takeIf { it.isNotEmpty() }?.toSet() ?: setOf(Qualification.CFP))
    }
    var yearsExpText by remember(application) {
        mutableStateOf(application?.yearsExperience?.takeIf { it > 0 }?.toString().orEmpty())
    }
    var specialization by remember(application) {
        mutableStateOf(application?.specialization?.ifBlank { "Personal Budgeting" } ?: "Personal Budgeting")
    }
    var bio by remember(application) { mutableStateOf(application?.bio ?: "") }

    // Documents (4 distinct slots per latest ERD)
    var photoKey by remember(application) { mutableStateOf(application?.photoKey ?: "") }
    var photoData by remember(application) { mutableStateOf(application?.photoData ?: "") }
    var idDocKey by remember(application) { mutableStateOf(application?.idDocumentKey ?: "") }
    var idDocData by remember(application) { mutableStateOf(application?.idDocumentData ?: "") }
    var licenseCertKey by remember(application) { mutableStateOf(application?.licenseCertKey ?: "") }
    var licenseCertData by remember(application) { mutableStateOf(application?.licenseCertData ?: "") }
    var qualDocKey by remember(application) { mutableStateOf(application?.qualificationDocKey ?: "") }
    var qualDocData by remember(application) { mutableStateOf(application?.qualificationDocData ?: "") }

    var pendingDocType by remember { mutableStateOf("LICENSE_CERT") }
    val uploadedDocs = remember { mutableStateListOf<ApplicationDocument>() }

    // Declarations (3 required flags per latest ERD)
    var fitProperDeclared by remember(application) { mutableStateOf(application?.isFitProperDeclared ?: false) }
    var termsAccepted by remember(application) { mutableStateOf(application?.isTermsAccepted ?: false) }
    var accuracyConfirmed by remember(application) { mutableStateOf(application?.isAccuracyConfirmed ?: false) }

    var error by remember { mutableStateOf<String?>(null) }
    val skippedIds = remember { mutableStateListOf<String>() }
    val visibleOpenQueue = remember(openQueue, skippedIds.toList()) {
        openQueue.filter { it.consultationId !in skippedIds }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val encoded = encodeDocumentThumbnail(context, uri)
                if (encoded != null) {
                    when (pendingDocType) {
                        "PHOTO" -> {
                            photoKey = encoded.fileName
                            photoData = encoded.base64Jpeg
                        }
                        "ID_DOCUMENT" -> {
                            idDocKey = encoded.fileName
                            idDocData = encoded.base64Jpeg
                        }
                        "QUALIFICATION_CERT" -> {
                            qualDocKey = encoded.fileName
                            qualDocData = encoded.base64Jpeg
                        }
                        else -> {
                            licenseCertKey = encoded.fileName
                            licenseCertData = encoded.base64Jpeg
                        }
                    }
                    uploadedDocs.removeAll { it.docType == pendingDocType }
                    uploadedDocs.add(
                        ApplicationDocument("", "", pendingDocType, encoded.fileName, encoded.base64Jpeg)
                    )
                    error = null
                } else {
                    error = "Could not compress image. Choose a smaller photo."
                }
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(if (isApproved) "Consultant Dashboard" else "Consultant Application") },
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
                if (isApproved) {
                    item {
                        FundFlowCard {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(application.fullName, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${application.specialization} • ${application.regulatoryCategory.displayName} (${application.licenseNo})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(label = "VERIFIED", tone = "APPROVED")
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Open Consultation Queue (${visibleOpenQueue.size})",
                                style = MaterialTheme.typography.titleMedium
                            )
                            val skippedActiveCount = openQueue.count { it.consultationId in skippedIds }
                            if (skippedActiveCount > 0) {
                                TextButton(
                                    onClick = { skippedIds.clear() },
                                    modifier = Modifier.testTag("show_skipped_requests_button")
                                ) {
                                    Text("Show skipped ($skippedActiveCount)")
                                }
                            }
                        }
                    }
                    if (visibleOpenQueue.isEmpty()) {
                        item {
                            val skippedActiveCount = openQueue.count { it.consultationId in skippedIds }
                            EmptyStateCard(
                                icon = Icons.Rounded.SupportAgent,
                                title = if (skippedActiveCount > 0) "All requests skipped for now" else "No open requests",
                                subtitle = if (skippedActiveCount > 0) {
                                    "Skipped requests stay OPEN in the queue. Tap below to view them again."
                                } else {
                                    "New user consultation requests will appear here in real time."
                                },
                                actionLabel = if (skippedActiveCount > 0) "View Open Requests" else null,
                                onAction = if (skippedActiveCount > 0) ({ skippedIds.clear() }) else null
                            )
                        }
                    } else {
                        items(visibleOpenQueue, key = { it.consultationId }) { req ->
                            ConsultationSummaryCard(
                                consultation = req,
                                onClick = {},
                                actions = {
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                        Button(
                                            onClick = { onRespondToConsultation(req.consultationId, application.fullName, true) },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.weight(1f).testTag("accept_consultation_button")
                                        ) { Text("Accept & Open") }
                                        OutlinedButton(
                                            onClick = {
                                                if (req.consultationId !in skippedIds) {
                                                    skippedIds.add(req.consultationId)
                                                }
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.weight(1f).testTag("skip_consultation_button")
                                        ) { Text("Skip (Stay Open)") }
                                    }
                                }
                            )
                        }
                    }

                    item { Text("My Sessions (${assignedQueue.size})", style = MaterialTheme.typography.titleMedium) }
                    items(assignedQueue, key = { "assigned_${it.consultationId}" }) { session ->
                        ConsultationSummaryCard(
                            consultation = session,
                            onClick = { onOpenChat(session) }
                        )
                    }
                } else {
                    if (isPending) {
                        item {
                            FundFlowCard {
                                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Application Under Review", style = MaterialTheme.typography.titleMedium)
                                        StatusPill(label = "PENDING", tone = "PENDING")
                                    }
                                    Text(
                                        "Your credentials (${application.regulatoryCategory.displayName}: ${application.licenseNo}) are waiting for FundFlow Operations Officer approval. Once approved, you'll unlock the Consultant Dashboard.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    if (isRejected) {
                        item {
                            FundFlowCard {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Application Rejected", style = MaterialTheme.typography.titleMedium)
                                        StatusPill(label = "REJECTED", tone = "REJECTED")
                                    }
                                    if (application.reviewReason.isNotBlank()) {
                                        Text(
                                            "Reason: ${application.reviewReason}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                    Text("Update your details below and resubmit for review.", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }

                    if (!isPending) {
                        item {
                            FundFlowCard {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text("Consultant Application (UC-005)", style = MaterialTheme.typography.titleMedium)

                                    OutlinedTextField(
                                        value = fullName,
                                        onValueChange = { fullName = it.take(80); error = null },
                                        label = { Text("Full Name (as per MyKad/Passport)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("consultant_name_input")
                                    )
                                    OutlinedTextField(
                                        value = identityNo,
                                        onValueChange = { identityNo = it.take(40); error = null },
                                        label = { Text("Identity No. (MyKad / Passport)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("consultant_identity_input")
                                    )
                                    OutlinedTextField(
                                        value = email,
                                        onValueChange = { email = it.take(120); error = null },
                                        label = { Text("Contact Email") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                        modifier = Modifier.fillMaxWidth().testTag("consultant_email_input")
                                    )
                                    OutlinedTextField(
                                        value = phoneNumber,
                                        onValueChange = { phoneNumber = it.take(24); error = null },
                                        label = { Text("Phone Number") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                        modifier = Modifier.fillMaxWidth().testTag("consultant_phone_input")
                                    )

                                    HorizontalDivider()
                                    Text("Regulatory License", style = MaterialTheme.typography.labelLarge)

                                    ExposedDropdownMenuBox(
                                        expanded = categoryExpanded,
                                        onExpandedChange = { categoryExpanded = it }
                                    ) {
                                        OutlinedTextField(
                                            value = regulatoryCategory.displayName,
                                            onValueChange = {},
                                            readOnly = true,
                                            label = { Text("Regulatory Category") },
                                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                                .testTag("consultant_license_type_input")
                                        )
                                        ExposedDropdownMenu(
                                            expanded = categoryExpanded,
                                            onDismissRequest = { categoryExpanded = false }
                                        ) {
                                            RegulatoryCategory.entries.forEach { cat ->
                                                DropdownMenuItem(
                                                    text = { Text(cat.displayName) },
                                                    onClick = {
                                                        regulatoryCategory = cat
                                                        categoryExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    OutlinedTextField(
                                        value = licenseNo,
                                        onValueChange = { licenseNo = it.take(60); error = null },
                                        label = { Text("License Number") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("consultant_credential_input")
                                    )

                                    OutlinedButton(
                                        onClick = { showExpiryPicker = true },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("consultant_expiry_picker_button")
                                    ) {
                                        Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            if (licenseExpiryMillis > 0L) "License Expiry: ${formatShortDate(licenseExpiryMillis)}"
                                            else "Select License Expiry Date"
                                        )
                                    }

                                    OutlinedTextField(
                                        value = firmName,
                                        onValueChange = { firmName = it.take(120); error = null },
                                        label = { Text("Principal Firm / Agency") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("consultant_firm_input")
                                    )

                                    HorizontalDivider()
                                    Text("Qualifications & Profile", style = MaterialTheme.typography.labelLarge)
                                    Text(
                                        "Select all applicable professional qualifications:",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Qualification.entries.chunked(3).forEach { rowItems ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                rowItems.forEach { q ->
                                                    val selected = q in selectedQualifications
                                                    FilterChip(
                                                        selected = selected,
                                                        onClick = {
                                                            selectedQualifications = if (selected) {
                                                                selectedQualifications - q
                                                            } else {
                                                                selectedQualifications + q
                                                            }
                                                            error = null
                                                        },
                                                        label = { Text(q.name) },
                                                        modifier = Modifier.testTag("qual_chip_${q.name}")
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    OutlinedTextField(
                                        value = yearsExpText,
                                        onValueChange = { yearsExpText = it.filter { ch -> ch.isDigit() }.take(2); error = null },
                                        label = { Text("Years of Experience") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = specialization,
                                        onValueChange = { specialization = it.take(80); error = null },
                                        label = { Text("Specialization") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = bio,
                                        onValueChange = { bio = it.take(400); error = null },
                                        label = { Text("Short Bio (shown in consultant directory)") },
                                        maxLines = 3,
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    HorizontalDivider()
                                    Text("Verification Documents", style = MaterialTheme.typography.labelLarge)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        DocUploadButton(
                                            label = "Photo",
                                            attached = photoData.isNotBlank() || photoKey.isNotBlank(),
                                            modifier = Modifier.weight(1f),
                                            onClick = {
                                                pendingDocType = "PHOTO"
                                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                            }
                                        )
                                        DocUploadButton(
                                            label = "ID Doc",
                                            attached = idDocData.isNotBlank() || idDocKey.isNotBlank(),
                                            modifier = Modifier.weight(1f),
                                            onClick = {
                                                pendingDocType = "ID_DOCUMENT"
                                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                            }
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        DocUploadButton(
                                            label = "License Cert",
                                            attached = licenseCertData.isNotBlank() || licenseCertKey.isNotBlank(),
                                            modifier = Modifier.weight(1f),
                                            onClick = {
                                                pendingDocType = "LICENSE_CERT"
                                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                            }
                                        )
                                        DocUploadButton(
                                            label = "Qual Cert",
                                            attached = qualDocData.isNotBlank() || qualDocKey.isNotBlank(),
                                            modifier = Modifier.weight(1f),
                                            onClick = {
                                                pendingDocType = "QUALIFICATION_CERT"
                                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                            }
                                        )
                                    }

                                    HorizontalDivider()
                                    Text("Required Declarations", style = MaterialTheme.typography.labelLarge)
                                    DeclarationCheckbox(
                                        checked = fitProperDeclared,
                                        label = "I declare that I am a fit and proper person under SC/BNM guidelines.",
                                        tag = "decl_fit_proper_checkbox",
                                        onToggle = { fitProperDeclared = it; error = null }
                                    )
                                    DeclarationCheckbox(
                                        checked = termsAccepted,
                                        label = "I accept the FundFlow Consultant Terms & Code of Conduct.",
                                        tag = "decl_terms_checkbox",
                                        onToggle = { termsAccepted = it; error = null }
                                    )
                                    DeclarationCheckbox(
                                        checked = accuracyConfirmed,
                                        label = "I confirm all submitted details and documents are accurate.",
                                        tag = "decl_accuracy_checkbox",
                                        onToggle = { accuracyConfirmed = it; error = null }
                                    )

                                    error?.let {
                                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                                    }
                                    Button(
                                        onClick = {
                                            val yrs = yearsExpText.toIntOrNull() ?: 0
                                            val candidate = ConsultantApplication().apply {
                                                this.fullName = fullName.trim()
                                                this.identityNo = identityNo.trim()
                                                this.email = email.trim()
                                                this.phoneNumber = phoneNumber.trim()
                                                this.regulatoryCategory = regulatoryCategory
                                                this.licenseNo = licenseNo.trim()
                                                this.licenseExpiryMillis = licenseExpiryMillis
                                                this.firmName = firmName.trim()
                                                this.qualifications = selectedQualifications
                                                this.yearsExperience = yrs
                                                this.specialization = specialization.trim()
                                                this.bio = bio.trim()
                                                this.photoKey = photoKey
                                                this.photoData = photoData
                                                this.idDocumentKey = idDocKey
                                                this.idDocumentData = idDocData
                                                this.licenseCertKey = licenseCertKey
                                                this.licenseCertData = licenseCertData
                                                this.qualificationDocKey = qualDocKey
                                                this.qualificationDocData = qualDocData
                                                this.isFitProperDeclared = fitProperDeclared
                                                this.isTermsAccepted = termsAccepted
                                                this.isAccuracyConfirmed = accuracyConfirmed
                                            }
                                            when {
                                                fullName.isBlank() -> error = "Full name is required."
                                                identityNo.isBlank() -> error = "Identity number (MyKad/Passport) is required."
                                                email.isBlank() || !email.contains("@") -> error = "Valid contact email is required."
                                                phoneNumber.isBlank() -> error = "Phone number is required."
                                                licenseNo.isBlank() -> error = "License number is required."
                                                !candidate.isLicenseActive -> error = "License expiry date must be in the future."
                                                firmName.isBlank() -> error = "Principal firm is required."
                                                selectedQualifications.isEmpty() -> error = "Select at least one qualification."
                                                specialization.isBlank() -> error = "Specialization is required."
                                                bio.isBlank() -> error = "Short bio is required."
                                                !candidate.allDeclarationsAccepted() -> error = "Please accept all 3 required declarations."
                                                else -> onSubmitApplication(candidate, uploadedDocs.toList(), isRejected) {
                                                    uploadedDocs.clear()
                                                }
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("submit_consultant_app_button")
                                    ) {
                                        Text(if (isRejected) "Resubmit Application" else "Submit Application")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showExpiryPicker) {
        val initialMillis = if (licenseExpiryMillis > 0L) licenseExpiryMillis else System.currentTimeMillis() + 365L * 24 * 60 * 60 * 1000
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showExpiryPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let {
                            licenseExpiryMillis = it
                            error = null
                        }
                        showExpiryPicker = false
                    }
                ) { Text("Select") }
            },
            dismissButton = {
                TextButton(onClick = { showExpiryPicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun DocUploadButton(
    label: String,
    attached: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Icon(
            imageVector = if (attached) Icons.Rounded.CheckCircle else Icons.Rounded.UploadFile,
            contentDescription = null,
            tint = if (attached) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(if (attached) "$label ✓" else label, maxLines = 1)
    }
}

@Composable
private fun DeclarationCheckbox(
    checked: Boolean,
    label: String,
    tag: String,
    onToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle(!checked) },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onToggle,
            modifier = Modifier.testTag(tag)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
