package com.sikoro.messengerpro.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.sikoro.messengerpro.R
import com.sikoro.messengerpro.ui.AuthStage
import com.sikoro.messengerpro.ui.AuthUiState
import com.sikoro.messengerpro.ui.components.AppBackground
import com.sikoro.messengerpro.ui.components.BrandMark
import com.sikoro.messengerpro.ui.components.ErrorBanner
import com.sikoro.messengerpro.ui.theme.Midnight
import com.sikoro.messengerpro.ui.theme.Teal
import com.sikoro.messengerpro.util.Country
import com.sikoro.messengerpro.util.supportedCountries

@Composable
fun AuthFlow(
    notice: String?,
    state: AuthUiState,
    startAtPhoneEntry: Boolean = false,
    welcomeGuidance: String? = null,
    onWelcomeContinue: () -> Unit = {},
    onSelectCountry: (Country) -> Unit,
    onPhoneChange: (String) -> Unit,
    onOtpChange: (String) -> Unit,
    onSendOtp: () -> Unit,
    onVerifyOtp: () -> Unit,
    onResend: () -> Unit,
    onBackToPhone: () -> Unit,
    onClearError: () -> Unit,
) {
    var showPhoneEntry by remember(startAtPhoneEntry) { mutableStateOf(startAtPhoneEntry) }

    if (!showPhoneEntry) {
        WelcomeScreen(
            notice = notice,
            guidance = welcomeGuidance,
            onContinue = {
                onWelcomeContinue()
                showPhoneEntry = true
            },
        )
        return
    }

    if (state.stage == AuthStage.PHONE) {
        PhoneEntryScreen(
            state = state,
            onSelectCountry = onSelectCountry,
            onPhoneChange = onPhoneChange,
            onSendOtp = onSendOtp,
            onClearError = onClearError,
            onBack = { showPhoneEntry = false },
        )
    } else {
        OtpScreen(
            state = state,
            onOtpChange = onOtpChange,
            onVerify = onVerifyOtp,
            onResend = onResend,
            onBack = onBackToPhone,
            onClearError = onClearError,
        )
    }
}

@Composable
private fun PhoneEntryScreen(
    state: AuthUiState,
    onSelectCountry: (Country) -> Unit,
    onPhoneChange: (String) -> Unit,
    onSendOtp: () -> Unit,
    onClearError: () -> Unit,
    onBack: () -> Unit,
) {
    var countryMenuOpen by remember { mutableStateOf(false) }

    AppBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }

            BrandMark(size = 62.dp)
            Text(
                text = stringResource(R.string.enter_phone_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = stringResource(R.string.enter_phone_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.country),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = { countryMenuOpen = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text(
                        text = stringResource(R.string.country_format, state.country.flag, state.country.name, state.country.dialCode),
                        modifier = Modifier.weight(1f),
                    )
                    Icon(Icons.Rounded.ExpandMore, contentDescription = stringResource(R.string.choose_country))
                }
                DropdownMenu(
                    expanded = countryMenuOpen,
                    onDismissRequest = { countryMenuOpen = false },
                ) {
                    supportedCountries.forEach { country ->
                        DropdownMenuItem(
                            text = {
                                Text(stringResource(R.string.country_format, country.flag, country.name, country.dialCode))
                            },
                            onClick = {
                                onSelectCountry(country)
                                countryMenuOpen = false
                            },
                        )
                    }
                }
            }

            OutlinedTextField(
                value = state.rawPhone,
                onValueChange = onPhoneChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.phone_number)) },
                prefix = { Text("+${state.country.dialCode} ") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Phone,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { if (state.canSend) onSendOtp() }),
                leadingIcon = {
                    Icon(Icons.Rounded.Phone, contentDescription = null)
                },
            )

            ErrorBanner(message = state.error, onDismiss = onClearError)

            Text(
                text = stringResource(R.string.sms_rates),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onSendOtp,
                enabled = state.canSend && !state.loading,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Teal,
                    contentColor = Midnight,
                ),
            ) {
                Text(
                    text = if (state.loading) stringResource(R.string.sending_code) else stringResource(R.string.send_verification_code),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun OtpScreen(
    state: AuthUiState,
    onOtpChange: (String) -> Unit,
    onVerify: () -> Unit,
    onResend: () -> Unit,
    onBack: () -> Unit,
    onClearError: () -> Unit,
) {
    AppBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }

            BrandMark(size = 62.dp)
            Text(
                text = stringResource(R.string.check_messages_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = stringResource(R.string.otp_sent_to, state.e164Phone),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            OutlinedTextField(
                value = state.otp,
                onValueChange = onOtpChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.verification_code)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.NumberPassword,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { if (state.canVerify) onVerify() }),
            )

            ErrorBanner(message = state.error, onDismiss = onClearError)

            Button(
                onClick = onVerify,
                enabled = state.canVerify,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Teal,
                    contentColor = Midnight,
                ),
            ) {
                Text(
                    text = if (state.loading) stringResource(R.string.verifying) else stringResource(R.string.verify_code),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = onResend,
                    enabled = state.resendSeconds == 0 && !state.loading,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(
                        if (state.resendSeconds > 0) {
                            stringResource(R.string.resend_in, state.resendSeconds)
                        } else {
                            stringResource(R.string.resend_code)
                        },
                    )
                }
            }

            Text(
                text = stringResource(R.string.otp_wrong_number),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.size(8.dp))
        }
    }
}
