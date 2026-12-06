package com.sikoro.messengerpro.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sikoro.messengerpro.R
import com.sikoro.messengerpro.data.Profile
import com.sikoro.messengerpro.ui.ProfileSetupViewModel
import com.sikoro.messengerpro.ui.components.AppBackground
import com.sikoro.messengerpro.ui.components.Avatar
import com.sikoro.messengerpro.ui.components.BrandMark
import com.sikoro.messengerpro.ui.components.ErrorBanner
import com.sikoro.messengerpro.ui.theme.Midnight
import com.sikoro.messengerpro.ui.theme.Teal

@Composable
fun ProfileSetupScreen(
    userId: String,
    phone: String?,
    viewModel: ProfileSetupViewModel,
    onSaved: (Profile) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    AppBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(10.dp))
            BrandMark(size = 72.dp)
            Text(
                text = stringResource(R.string.profile_create_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = phone ?: stringResource(R.string.profile_phone_fallback),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val avatarFallback = stringResource(R.string.profile_avatar_fallback)
            Avatar(
                name = state.displayName.ifBlank { avatarFallback },
                url = state.avatarUrl.ifBlank { null },
                size = 88.dp,
            )

            OutlinedTextField(
                value = state.displayName,
                onValueChange = viewModel::updateName,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.display_name)) },
                placeholder = { Text(stringResource(R.string.profile_name_placeholder)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
            )

            OutlinedTextField(
                value = state.avatarUrl,
                onValueChange = viewModel::updateAvatar,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.profile_avatar_url_label)) },
                placeholder = { Text(stringResource(R.string.profile_avatar_url_placeholder)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
            )

            Text(
                text = stringResource(R.string.profile_avatar_note),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            ErrorBanner(message = state.error, onDismiss = viewModel::clearError)

            Button(
                onClick = { viewModel.save(userId, phone, onSaved) },
                enabled = !state.saving && state.displayName.trim().length >= 2,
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
                    text = if (state.saving) stringResource(R.string.profile_saving) else stringResource(R.string.save_profile),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
