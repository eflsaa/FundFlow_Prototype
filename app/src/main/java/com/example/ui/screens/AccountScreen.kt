package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.decodeBase64Bitmap
import com.example.data.encodeProfileAvatar
import com.example.model.ConsultantApplication
import com.example.model.RequestStatus
import com.example.model.Subscription
import com.example.model.User
import com.example.service.FundFlowFormatters
import com.example.service.FundFlowFormatters.formatMoney
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.FundFlowCard
import com.example.ui.components.StatusPill
import kotlinx.coroutines.launch

@Composable
fun AccountScreen(
    user: User?,
    subscription: Subscription,
    consultantApp: ConsultantApplication?,
    isOfficer: Boolean,
    onUpdateProfile: (String, String?, String?, String?, String?, String, Double) -> Unit,
    onUpdateProfilePhoto: (String) -> Unit,
    onOpenSubscriptions: () -> Unit,
    onOpenConsultations: () -> Unit,
    onOpenConsultantPortal: () -> Unit,
    onOpenOfficerConsole: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccountData: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showSignOutDialog by remember { mutableStateOf(false) }
    var isUploadingPhoto by remember { mutableStateOf(false) }
    var photoError by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isUploadingPhoto = true
            photoError = null
            scope.launch {
                val encoded = encodeProfileAvatar(context, uri)
                isUploadingPhoto = false
                if (encoded != null) {
                    onUpdateProfilePhoto(encoded)
                } else {
                    photoError = "Could not process selected photo. Try another image."
                }
            }
        }
    }

    val displayName = user?.name?.ifBlank { "FundFlow Member" } ?: "FundFlow Member"
    val currency = user?.currency ?: "MYR"
    val initials = displayName.split(" ")
        .mapNotNull { it.firstOrNull()?.uppercase() }
        .take(2)
        .joinToString("")
        .ifEmpty { "FF" }

    val avatarBitmap = remember(user?.profilePhotoData) {
        decodeBase64Bitmap(user?.profilePhotoData.orEmpty())
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "Profile & Account",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            item {
                FundFlowCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clickable(enabled = !isUploadingPhoto) {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                    .testTag("upload_profile_photo_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(66.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    when {
                                        isUploadingPhoto -> CircularProgressIndicator(
                                            modifier = Modifier.size(22.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                        avatarBitmap != null -> Image(
                                            bitmap = avatarBitmap.asImageBitmap(),
                                            contentDescription = "Profile photo",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        else -> Text(
                                            text = initials,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    tonalElevation = 2.dp,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(26.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.CameraAlt,
                                            contentDescription = "Change profile photo",
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(displayName, style = MaterialTheme.typography.titleLarge)
                                val currentUsername = user?.username.orEmpty()
                                if (currentUsername.isNotBlank()) {
                                    Text(
                                        "@$currentUsername",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                val currentEmail = user?.email.orEmpty()
                                if (currentEmail.isNotBlank()) {
                                    Text(
                                        currentEmail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StatusPill(label = "${subscription.planType.name} PLAN", tone = "ACTIVE")
                                    val incomeTarget = user?.monthlyIncomeTarget ?: 0.0
                                    if (incomeTarget > 0.0) {
                                        StatusPill(
                                            label = "Income ${formatMoney(incomeTarget, currency)}",
                                            tone = "INFO"
                                        )
                                    }
                                }
                            }
                            TextButton(
                                onClick = { showEditDialog = true },
                                modifier = Modifier.testTag("edit_profile_button")
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Edit")
                            }
                        }

                        photoError?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        val phoneText = user?.phoneNumber.orEmpty()
                        val dobText = user?.dateOfBirth.orEmpty()
                        val genderText = user?.gender.orEmpty()
                        if (phoneText.isNotBlank() || dobText.isNotBlank() || genderText.isNotBlank()) {
                            HorizontalDivider()
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (phoneText.isNotBlank()) {
                                    ProfileDetailLine("Phone", phoneText)
                                }
                                if (dobText.isNotBlank()) {
                                    ProfileDetailLine("Date of Birth", dobText)
                                }
                                if (genderText.isNotBlank()) {
                                    ProfileDetailLine("Gender", genderText)
                                }
                            }
                        }
                    }
                }
            }

            item {
                FundFlowCard {
                    Column {
                        AccountMenuRow(
                            icon = Icons.Rounded.WorkspacePremium,
                            title = "Subscription Plan",
                            subtitle = "Current: ${subscription.planType.name} • Student & Pro options",
                            onClick = onOpenSubscriptions,
                            tag = "open_subscriptions_row"
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        AccountMenuRow(
                            icon = Icons.Rounded.SupportAgent,
                            title = "My Financial Consultations",
                            subtitle = "Chat privately with verified Malaysian consultants",
                            onClick = onOpenConsultations,
                            tag = "open_consultations_row"
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        AccountMenuRow(
                            icon = Icons.Rounded.Badge,
                            title = "Consultant Portal",
                            subtitle = when (consultantApp?.status) {
                                RequestStatus.APPROVED -> "Verified Consultant • Open Dashboard"
                                RequestStatus.PENDING -> "Application pending Operations Officer review"
                                RequestStatus.REJECTED -> "Application rejected • Update & reapply"
                                else -> "Apply as a verified financial consultant"
                            },
                            onClick = onOpenConsultantPortal,
                            tag = "open_consultant_portal_row"
                        )
                        if (isOfficer) {
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            AccountMenuRow(
                                icon = Icons.Rounded.AdminPanelSettings,
                                title = "Operations Officer Console",
                                subtitle = "Review student verifications & consultant applications",
                                onClick = onOpenOfficerConsole,
                                tag = "open_admin_console_row"
                            )
                        }
                    }
                }
            }

            item {
                FundFlowCard {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp).padding(top = 2.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("How Your Data Is Used", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "FundFlow stores your profile, savings balance, expense records, budgets, goals, and forecasts strictly under your account. No banking credentials are ever requested. Forecast guidance is informational rather than guaranteed financial advice.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                FundFlowCard {
                    Column {
                        AccountMenuRow(
                            icon = Icons.AutoMirrored.Rounded.Logout,
                            title = "Sign Out",
                            subtitle = "End your current session safely",
                            onClick = { showSignOutDialog = true },
                            tag = "sign_out_row"
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        AccountMenuRow(
                            icon = Icons.Rounded.DeleteForever,
                            title = "Delete Profile & Financial Data",
                            subtitle = "Permanently remove all FundFlow records",
                            destructive = true,
                            onClick = { showDeleteDialog = true },
                            tag = "delete_account_row"
                        )
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        EditProfileDialog(
            user = user,
            currency = currency,
            onDismiss = { showEditDialog = false },
            onSave = { name, username, phone, dob, gender, cur, income ->
                onUpdateProfile(name, username, phone, dob, gender, cur, income)
                showEditDialog = false
            }
        )
    }

    if (showSignOutDialog) {
        ConfirmActionDialog(
            title = "Sign Out",
            message = "Sign out of FundFlow on this device?",
            confirmLabel = "Sign Out",
            onConfirm = {
                showSignOutDialog = false
                onSignOut()
            },
            onDismiss = { showSignOutDialog = false }
        )
    }

    if (showDeleteDialog) {
        ConfirmActionDialog(
            title = "Delete FundFlow Data",
            message = "This permanently removes your profile, savings balance, expense records, budgets, goals, and forecasts from FundFlow.",
            confirmLabel = "Delete Everything",
            destructive = true,
            onConfirm = {
                showDeleteDialog = false
                onDeleteAccountData()
            },
            onDismiss = { showDeleteDialog = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditProfileDialog(
    user: User?,
    currency: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, Double) -> Unit
) {
    var name by remember { mutableStateOf(user?.name ?: "") }
    var username by remember { mutableStateOf(user?.username ?: "") }
    var phone by remember { mutableStateOf(user?.phoneNumber ?: "") }
    var dob by remember { mutableStateOf(user?.dateOfBirth ?: "") }
    var gender by remember { mutableStateOf(user?.gender?.ifBlank { FundFlowFormatters.GENDER_OPTIONS.first() } ?: FundFlowFormatters.GENDER_OPTIONS.first()) }
    var genderExpanded by remember { mutableStateOf(false) }
    var cur by remember { mutableStateOf(currency) }
    var incomeTargetText by remember { mutableStateOf((user?.monthlyIncomeTarget ?: 0.0).toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Profile") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(80) },
                    label = { Text("Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_display_name_input")
                )
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it.filter { ch -> !ch.isWhitespace() }.take(40) },
                    label = { Text("Username") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.take(24) },
                    label = { Text("Phone Number") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dob,
                    onValueChange = { dob = it.take(20) },
                    label = { Text("Date of Birth (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                ExposedDropdownMenuBox(
                    expanded = genderExpanded,
                    onExpandedChange = { genderExpanded = it }
                ) {
                    OutlinedTextField(
                        value = gender,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Gender") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = genderExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = genderExpanded,
                        onDismissRequest = { genderExpanded = false }
                    ) {
                        FundFlowFormatters.GENDER_OPTIONS.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option) },
                                onClick = {
                                    gender = option
                                    genderExpanded = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = cur,
                    onValueChange = { cur = it.uppercase().take(8) },
                    label = { Text("Currency (e.g. MYR)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = incomeTargetText,
                    onValueChange = { incomeTargetText = it },
                    label = { Text("Monthly Income (for 50/30/20)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name,
                        username,
                        phone,
                        dob,
                        gender,
                        cur,
                        incomeTargetText.toDoubleOrNull() ?: 0.0
                    )
                },
                modifier = Modifier.testTag("save_profile_button")
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun ProfileDetailLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun AccountMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    destructive: Boolean = false,
    onClick: () -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (destructive) MaterialTheme.colorScheme.errorContainer
                    else MaterialTheme.colorScheme.primaryContainer
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
