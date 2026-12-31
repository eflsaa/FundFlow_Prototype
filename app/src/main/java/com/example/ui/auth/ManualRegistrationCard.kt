package com.example.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.service.FundFlowFormatters
import com.example.service.PasswordPolicy
import com.example.ui.theme.IncomeGreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManualRegistrationCard(
    enabled: Boolean,
    onContinueWithGoogle: (PendingRegistrationProfile) -> Unit,
    modifier: Modifier = Modifier
) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var fullName by remember { mutableStateOf("") }
    var phoneNumber by remember { mutableStateOf("") }
    var dateOfBirth by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf(FundFlowFormatters.GENDER_OPTIONS.first()) }
    var genderExpanded by remember { mutableStateOf(false) }
    var showDobPicker by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val minLenOk = PasswordPolicy.hasMinLength(password)
    val upperOk = PasswordPolicy.hasUppercase(password)
    val lowerOk = PasswordPolicy.hasLowercase(password)
    val digitOk = PasswordPolicy.hasDigit(password)
    val specialOk = PasswordPolicy.hasSpecialChar(password)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Create New Account",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Fill in your profile details below. Cloud login in this build uses Google Sign-In, so we securely apply your profile details once verified.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = username,
                onValueChange = { username = it.filter { ch -> !ch.isWhitespace() }.take(40); validationError = null },
                label = { Text("Username") },
                placeholder = { Text("e.g., ali_fundflow") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("signup_username_input")
            )

            OutlinedTextField(
                value = password,
                onValueChange = { password = it.take(64); validationError = null },
                label = { Text("Password") },
                placeholder = { Text("Min. 8 characters, strong") },
                singleLine = true,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(
                            imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (showPassword) "Hide password" else "Show password"
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("signup_password_input")
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Password strength requirements:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    PasswordRuleRow("At least 8 characters", minLenOk)
                    PasswordRuleRow("Uppercase letter (A–Z)", upperOk)
                    PasswordRuleRow("Lowercase letter (a–z)", lowerOk)
                    PasswordRuleRow("Number (0–9)", digitOk)
                    PasswordRuleRow("Special character (e.g., #, !, @, $)", specialOk)
                }
            }

            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it.take(80); validationError = null },
                label = { Text("Full Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("signup_fullname_input")
            )

            OutlinedTextField(
                value = phoneNumber,
                onValueChange = { phoneNumber = it.take(24); validationError = null },
                label = { Text("Phone Number") },
                placeholder = { Text("e.g., +60123456789") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth().testTag("signup_phone_input")
            )

            OutlinedTextField(
                value = dateOfBirth,
                onValueChange = { dateOfBirth = it.take(20); validationError = null },
                label = { Text("Date of Birth (YYYY-MM-DD)") },
                placeholder = { Text("e.g., 2002-05-14") },
                singleLine = true,
                trailingIcon = {
                    IconButton(onClick = { showDobPicker = true }) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarToday,
                            contentDescription = "Pick date of birth"
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("signup_dob_input")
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
                        .testTag("signup_gender_dropdown")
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

            validationError?.let { msg ->
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = msg,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Button(
                onClick = {
                    when {
                        username.trim().length < 3 ->
                            validationError = "Please enter a username (at least 3 characters)."
                        !PasswordPolicy.isStrong(password) ->
                            validationError = "Password needs: ${PasswordPolicy.getMissingRequirements(password).joinToString(", ")}."
                        fullName.trim().isEmpty() ->
                            validationError = "Please enter your full name."
                        phoneNumber.trim().length < 7 ->
                            validationError = "Please enter a valid phone number."
                        dateOfBirth.trim().isEmpty() ->
                            validationError = "Please select or enter your date of birth."
                        else -> {
                            validationError = null
                            val profile = PendingRegistrationProfile(
                                username = username.trim(),
                                fullName = fullName.trim(),
                                phoneNumber = phoneNumber.trim(),
                                dateOfBirth = dateOfBirth.trim(),
                                gender = gender
                            )
                            // Password is validated strictly and never stored in Firestore or memory.
                            password = ""
                            onContinueWithGoogle(profile)
                        }
                    }
                },
                enabled = enabled,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("signup_submit_button")
            ) {
                Text(
                    text = "Verify & Create with Google",
                    style = MaterialTheme.typography.labelLarge
                )
            }
            Text(
                text = "Note: For security, standalone Email/Password login isn't enabled on this backend. Your password is checked for strength only and never saved; Google Sign-In secures your cloud account.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (showDobPicker) {
        val pickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDobPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                                timeZone = TimeZone.getTimeZone("UTC")
                            }
                            dateOfBirth = fmt.format(Date(millis))
                            validationError = null
                        }
                        showDobPicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDobPicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun PasswordRuleRow(label: String, satisfied: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = if (satisfied) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (satisfied) IncomeGreen else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(15.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (satisfied) IncomeGreen else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
