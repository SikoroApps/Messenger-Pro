package com.sikoro.messengerpro.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sikoro.messengerpro.data.ConversationSummary
import com.sikoro.messengerpro.ui.ChatsViewModel
import com.sikoro.messengerpro.ui.components.Avatar
import com.sikoro.messengerpro.ui.components.EmptyState
import com.sikoro.messengerpro.ui.components.ErrorBanner
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun ChatsContent(onOpenChat: (String) -> Unit) {
    val viewModel: ChatsViewModel = viewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showNewChat by rememberSaveable { mutableStateOf(false) }

    // Re-entering the inbox refetches the unread projection after a chat was
    // opened and marked read; the view model skips overlapping requests.
    LaunchedEffect(Unit) { viewModel.refresh() }

    LaunchedEffect(state.openConversationId) {
        state.openConversationId?.let { id ->
            viewModel.consumeOpenConversation()
            onOpenChat(id)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when {
            state.loading && state.conversations.isEmpty() -> {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }

            state.conversations.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 88.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    EmptyState(
                        title = "No conversations yet",
                        body = "Start a real conversation with a registered Messenger Pro phone number. No demo contacts, no simulated messages.",
                        actionLabel = "Start a chat",
                        onAction = { showNewChat = true },
                    )
                    ErrorBanner(
                        message = state.error,
                        onDismiss = viewModel::clearError,
                        modifier = Modifier.padding(horizontal = 24.dp),
                    )
                }
            }

            else -> {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    if (state.error != null) {
                        item {
                            ErrorBanner(
                                message = state.error,
                                onDismiss = viewModel::clearError,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            )
                        }
                    }
                    items(state.conversations, key = { it.conversationId }) { conversation ->
                        ConversationRow(conversation = conversation, onClick = {
                            onOpenChat(conversation.conversationId)
                        })
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 80.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        )
                    }
                }
                ExtendedFloatingActionButton(
                    onClick = { showNewChat = true },
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text("New chat") },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(18.dp),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                )
            }
        }
    }

    if (showNewChat) {
        NewChatDialog(
            loading = state.startingChat,
            error = state.error,
            onDismiss = {
                showNewChat = false
                viewModel.clearError()
            },
            onStart = viewModel::startChat,
        )
    }
}

@Composable
private fun ConversationRow(conversation: ConversationSummary, onClick: () -> Unit) {
    val displayName = when {
        conversation.type == "direct" && !conversation.otherUserName.isNullOrBlank() -> conversation.otherUserName
        else -> conversation.title
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Avatar(name = displayName, url = conversation.avatarUrl)
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = formatTimestamp(conversation.lastMessageAt),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = conversation.lastMessage ?: "No messages yet",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (conversation.unreadCount > 0) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                    ) {
                        Text(
                            text = conversation.unreadCount.coerceAtMost(99).toString(),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NewChatDialog(
    loading: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onStart: (String) -> Unit,
) {
    var phone by rememberSaveable { mutableStateOf("") }
    val valid = remember(phone) {
        Regex("^\\+[1-9]\\d{7,14}$").matches(phone.trim())
    }

    AlertDialog(
        onDismissRequest = { if (!loading) onDismiss() },
        title = { Text("New conversation") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Enter the full international phone number of a registered Messenger Pro user.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.trim().take(20) },
                    label = { Text("Phone number") },
                    placeholder = { Text("+254712345678") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                )
                if (error != null) {
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onStart(phone) },
                enabled = valid && !loading,
            ) {
                Text(if (loading) "Opening…" else "Start chat")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !loading) {
                Text("Cancel")
            }
        },
    )
}

private fun formatTimestamp(value: String?): String {
    if (value.isNullOrBlank()) return ""
    return runCatching {
        val instant = Instant.parse(value)
        val local = instant.atZone(ZoneId.systemDefault())
        val now = Instant.now().atZone(ZoneId.systemDefault())
        when {
            local.toLocalDate() == now.toLocalDate() ->
                local.format(DateTimeFormatter.ofPattern("HH:mm"))
            local.toLocalDate() == now.toLocalDate().minusDays(1) -> "Yesterday"
            else -> local.format(DateTimeFormatter.ofPattern("dd MMM"))
        }
    }.getOrDefault("")
}
