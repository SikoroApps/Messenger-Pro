package com.sikoro.messengerpro

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.sikoro.messengerpro.data.Profile
import com.sikoro.messengerpro.data.OnboardingSyncState
import com.sikoro.messengerpro.data.SupabaseProvider
import com.sikoro.messengerpro.ui.AuthViewModel
import com.sikoro.messengerpro.ui.OnboardingViewModel
import com.sikoro.messengerpro.ui.ProfileSetupViewModel
import com.sikoro.messengerpro.ui.RootState
import com.sikoro.messengerpro.ui.RootViewModel
import com.sikoro.messengerpro.ui.components.AppBackground
import com.sikoro.messengerpro.ui.components.BrandMark
import com.sikoro.messengerpro.ui.screens.AuthFlow
import com.sikoro.messengerpro.ui.screens.ChatScreen
import com.sikoro.messengerpro.ui.screens.ConfigurationScreen
import com.sikoro.messengerpro.ui.screens.HomeScreen
import com.sikoro.messengerpro.ui.screens.ProfileSetupScreen
import com.sikoro.messengerpro.ui.theme.MessengerProTheme

@Composable
fun MessengerProApp() {
    if (!SupabaseProvider.isConfigured) {
        MessengerProTheme {
            ConfigurationScreen()
        }
        return
    }

    val rootViewModel: RootViewModel = viewModel()
    val onboardingViewModel: OnboardingViewModel = viewModel()
    val state by rootViewModel.state.collectAsStateWithLifecycle()

    MessengerProTheme {
        when (val current = state) {
            RootState.Loading -> SplashScreen()
            RootState.NotConfigured -> ConfigurationScreen()
            is RootState.SignedOut -> AuthFlowContainer(
                notice = current.notice,
                onboardingViewModel = onboardingViewModel,
            )
            is RootState.ProfileRequired -> {
                val profileViewModel: ProfileSetupViewModel = viewModel()
                ProfileSetupScreen(
                    userId = current.userId,
                    phone = current.phone,
                    viewModel = profileViewModel,
                    onSaved = { profile ->
                        rootViewModel.profileSaved(profile)
                        onboardingViewModel.markCompleted(profile.id)
                    },
                )
            }
            is RootState.SignedIn -> {
                LaunchedEffect(current.profile.id) {
                    onboardingViewModel.onSignedIn(current.profile.id)
                }
                MainNavigation(
                    profile = current.profile,
                    onSignOut = rootViewModel::signOut,
                    onboardingViewModel = onboardingViewModel,
                )
            }
            is RootState.Failure -> FailureScreen(
                message = current.message,
                onRetry = rootViewModel::retry,
                onSignOut = rootViewModel::signOut,
            )
        }
    }
}

@Composable
private fun AuthFlowContainer(notice: String?, onboardingViewModel: OnboardingViewModel) {
    val authViewModel: AuthViewModel = viewModel()
    val state by authViewModel.state.collectAsStateWithLifecycle()
    val welcomeSeen by onboardingViewModel.welcomeSeen.collectAsStateWithLifecycle()
    val onboardingSync by onboardingViewModel.syncState.collectAsStateWithLifecycle()
    val emptyGuidance = stringResource(R.string.onboarding_empty_guidance)
    AuthFlow(
        notice = notice,
        state = state,
        startAtPhoneEntry = welcomeSeen,
        welcomeGuidance = emptyGuidance
            .takeIf { onboardingSync is OnboardingSyncState.LocalOnly },
        onWelcomeContinue = onboardingViewModel::markWelcomeSeen,
        onSelectCountry = authViewModel::selectCountry,
        onPhoneChange = authViewModel::updatePhone,
        onOtpChange = authViewModel::updateOtp,
        onSendOtp = authViewModel::sendOtp,
        onVerifyOtp = authViewModel::verifyOtp,
        onResend = authViewModel::resendOtp,
        onBackToPhone = authViewModel::backToPhone,
        onClearError = authViewModel::clearError,
    )
}

@Composable
private fun MainNavigation(
    profile: Profile,
    onSignOut: () -> Unit,
    onboardingViewModel: OnboardingViewModel,
) {
    val navController = rememberNavController()
    val onboardingSync by onboardingViewModel.syncState.collectAsStateWithLifecycle()
    NavHost(
        navController = navController,
        startDestination = "home",
    ) {
        composable("home") {
            HomeScreen(
                profile = profile,
                onOpenChat = { conversationId ->
                    navController.navigate("chat/$conversationId")
                },
                onSignOut = onSignOut,
                onboardingSync = onboardingSync,
                onRetryOnboardingSync = { onboardingViewModel.retrySync(profile.id) },
                onDismissOnboardingSync = onboardingViewModel::dismissSyncFailure,
            )
        }
        composable(
            route = "chat/{conversationId}",
            arguments = listOf(navArgument("conversationId") { type = NavType.StringType }),
        ) { entry ->
            val conversationId = entry.arguments?.getString("conversationId").orEmpty()
            ChatScreen(
                conversationId = conversationId,
                onBack = { navController.popBackStack() },
            )
        }
    }
}

@Composable
private fun SplashScreen() {
    AppBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BrandMark(size = 86.dp)
            Text(
                text = "Messenger Pro",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 18.dp),
            )
            Text(
                text = "Restoring your session…",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )
            CircularProgressIndicator(modifier = Modifier.padding(top = 22.dp))
        }
    }
}

@Composable
private fun FailureScreen(
    message: String,
    onRetry: () -> Unit,
    onSignOut: () -> Unit,
) {
    AppBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(26.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BrandMark(size = 70.dp)
            Text(
                text = "Could not load your account",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 18.dp),
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp),
            )
            Button(
                onClick = onRetry,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 22.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text("Retry")
            }
            TextButton(onClick = onSignOut) {
                Text("Sign out")
            }
        }
    }
}
