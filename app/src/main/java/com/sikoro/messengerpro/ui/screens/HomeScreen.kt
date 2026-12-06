package com.sikoro.messengerpro.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sikoro.messengerpro.data.Profile
import com.sikoro.messengerpro.data.OnboardingSyncState
import com.sikoro.messengerpro.ui.components.Avatar
import com.sikoro.messengerpro.ui.components.BrandMark
import com.sikoro.messengerpro.ui.components.EmptyState
import com.sikoro.messengerpro.ui.components.OnboardingSyncBanner
import com.sikoro.messengerpro.ui.components.SectionCard
import kotlinx.coroutines.launch

enum class HomeDestination(
    val label: String,
    val phase: String,
    val summary: String,
    val inBottomBar: Boolean,
) {
    CHATS("Chats", "Phase 2", "Direct conversations, real-time messages and honest receipts.", true),
    UPDATES("Updates", "Phase 2–3", "Status updates, channels and broadcast-style sharing.", false),
    COMMUNITIES("Communities", "Phase 3", "Groups, communities, channels and moderation.", true),
    CALLS("Calls", "Phase 5", "WebRTC voice and video calls with real signaling.", true),
    AI("AI Assistant", "Phase 6", "Multi-turn assistant, documents, vision and web research.", true),
    STUDIO("AI Studio", "Phase 8", "Native Kotlin generation and cloud APK builds.", false),
    SETTINGS("Settings", "Phase 1+9", "Profile, privacy, sessions and security controls.", true),
    ;

    val icon: ImageVector
        get() = when (this) {
            CHATS -> Icons.Rounded.ChatBubble
            UPDATES -> Icons.Rounded.Campaign
            COMMUNITIES -> Icons.Rounded.Groups
            CALLS -> Icons.Rounded.Call
            AI -> Icons.Rounded.AutoAwesome
            STUDIO -> Icons.Rounded.Build
            SETTINGS -> Icons.Rounded.Settings
        }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    profile: Profile,
    onOpenChat: (String) -> Unit,
    onSignOut: () -> Unit,
    onboardingSync: OnboardingSyncState = OnboardingSyncState.LocalOnly,
    onRetryOnboardingSync: () -> Unit = {},
    onDismissOnboardingSync: () -> Unit = {},
) {
    var selectedName by rememberSaveable { mutableStateOf(HomeDestination.CHATS.name) }
    val selected = HomeDestination.valueOf(selectedName)
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.safeDrawingPadding(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    BrandMark(size = 44.dp)
                    Column {
                        Text("Messenger Pro", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "0.1.0 · foundation build",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                HomeDestination.entries.forEach { destination ->
                    NavigationDrawerItem(
                        label = { Text(destination.label) },
                        icon = { Icon(destination.icon, contentDescription = null) },
                        selected = destination == selected,
                        onClick = {
                            selectedName = destination.name
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                    )
                }
                HorizontalDivider(
                    modifier = Modifier.padding(top = 8.dp),
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
                Text(
                    text = "All 1,000 features are registered as PLANNED until real tests produce evidence.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(20.dp),
                )
            }
        },
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = if (selected == HomeDestination.CHATS) "Messenger Pro" else selected.label,
                                style = MaterialTheme.typography.titleLarge,
                            )
                            if (selected == HomeDestination.CHATS) {
                                Text(
                                    text = "Signed in as ${profile.displayName}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Rounded.Menu, contentDescription = "Open navigation")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                    ),
                )
            },
            bottomBar = {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    HomeDestination.entries.filter { it.inBottomBar }.forEach { destination ->
                        NavigationBarItem(
                            selected = destination == selected,
                            onClick = { selectedName = destination.name },
                            icon = { Icon(destination.icon, contentDescription = destination.label) },
                            label = { Text(destination.label) },
                        )
                    }
                }
            },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                OnboardingSyncBanner(
                    state = onboardingSync,
                    onRetry = onRetryOnboardingSync,
                    onDismiss = onDismissOnboardingSync,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
                when (selected) {
                    HomeDestination.CHATS -> ChatsContent(onOpenChat)
                    HomeDestination.SETTINGS -> SettingsContent(profile, onSignOut)
                    else -> PlannedContent(
                        destination = selected,
                        onGoToChats = { selectedName = HomeDestination.CHATS.name },
                    )
                }
            }
        }
    }
}

@Composable
private fun PlannedContent(destination: HomeDestination, onGoToChats: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        EmptyState(
            title = "${destination.label} is planned",
            body = "${destination.summary} This build does not simulate it. The screen will be replaced by a real implementation in ${destination.phase}, with tests and evidence before it is marked complete.",
        )
        SectionCard {
            Text("What you can use today", style = MaterialTheme.typography.titleMedium)
            StatusLine("Phone OTP sign-in through Supabase Auth")
            StatusLine("Profile creation and editing")
            StatusLine("Direct conversations with real-time messages")
            StatusLine("Truthful error, empty and loading states")
        }
        SectionCard {
            Text("Why no fake controls", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "The project rules forbid placeholder buttons that pretend to work. Navigation into an unimplemented phase shows this status page instead.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onClick = onGoToChats, shape = RoundedCornerShape(14.dp)) {
                Text("Back to chats")
            }
        }
    }
}

@Composable
private fun SettingsContent(profile: Profile, onSignOut: () -> Unit) {
    var confirmSignOut by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SectionCard {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Avatar(name = profile.displayName, url = profile.avatarUrl, size = 62.dp)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(profile.displayName, style = MaterialTheme.typography.titleLarge)
                    Text(
                        profile.phone ?: "Phone hidden",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (!profile.about.isNullOrBlank()) {
                Text(
                    profile.about,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        SectionCard {
            Text("Build status", style = MaterialTheme.typography.titleMedium)
            StatusLine("Backend: Supabase configured")
            StatusLine("Auth: phone OTP only")
            StatusLine("Chats: direct conversations, real-time inserts")
            StatusLine("Catalogue: 1,000 features, MP-0001–MP-1000")
            StatusLine("Evidence: no feature is VERIFIED LIVE yet")
            Text(
                text = "This is a foundation build. Calls, AI, communities, hidden vaults and AI Studio are defined but not implemented. They remain PLANNED.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SectionCard {
            Text("Security notes", style = MaterialTheme.typography.titleMedium)
            StatusLine("Only the Supabase anon key is shipped in the APK")
            StatusLine("Row Level Security migrations are included")
            StatusLine("End-to-end encryption is not claimed")
            StatusLine("Hidden-chat PIN and biometrics are not implemented yet")
        }

        Button(
            onClick = { confirmSignOut = true },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
            ),
        ) {
            Icon(Icons.Rounded.Logout, contentDescription = null)
            Text("  Sign out")
        }

        Text(
            text = "Messenger Pro 0.1.0 · com.sikoro.messengerpro",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    if (confirmSignOut) {
        AlertDialog(
            onDismissRequest = { confirmSignOut = false },
            title = { Text("Sign out?") },
            text = { Text("Your local session will be cleared. Messages remain on the server.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmSignOut = false
                    onSignOut()
                }) { Text("Sign out") }
            },
            dismissButton = {
                TextButton(onClick = { confirmSignOut = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun StatusLine(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
