package com.sikoro.messengerpro.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sikoro.messengerpro.R
import com.sikoro.messengerpro.data.OnboardingSyncPolicy
import com.sikoro.messengerpro.data.OnboardingSyncState

/**
 * MP-0006: inline loading/offline/error state for onboarding sync. Every visible
 * failure offers a retry or repair action and no queued state is labelled complete.
 */
@Composable
fun OnboardingSyncBanner(
    state: OnboardingSyncState,
    onRetry: () -> Unit,
    onDismiss: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val messageRes = OnboardingSyncPolicy.statusMessageRes(state)
    val message = when {
        messageRes != null -> stringResource(messageRes)
        state is OnboardingSyncState.Failed -> state.message
        else -> return
    }
    val retryLabelRes = OnboardingSyncPolicy.retryLabelRes(state)
    val isError = state is OnboardingSyncState.Failed
    val container =
        if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer
    val content =
        if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = container),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (OnboardingSyncPolicy.isBusy(state)) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = content,
                )
            } else {
                Icon(
                    imageVector = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CloudOff,
                    contentDescription = null,
                    tint = content,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = content,
                )
                if (!OnboardingSyncPolicy.isBusy(state)) {
                    Text(
                        text = stringResource(R.string.onboarding_nothing_completed),
                        style = MaterialTheme.typography.labelSmall,
                        color = content.copy(alpha = 0.8f),
                    )
                }
            }
            if (retryLabelRes != null) {
                TextButton(
                    onClick = {
                        if (state is OnboardingSyncState.Failed && !state.retryable) {
                            onDismiss()
                        } else {
                            onRetry()
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(retryLabelRes), color = content)
                }
            }
        }
    }
}
