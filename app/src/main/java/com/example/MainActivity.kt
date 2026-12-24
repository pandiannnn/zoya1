package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.di.AppContainer
import com.example.domain.model.ThemePreference
import com.example.ui.components.LiquidGlassBackdrop
import com.example.ui.navigation.Routes
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.CreatorAdminScreen
import com.example.ui.screens.DeviceHubScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.VoiceStudioScreen
import com.example.ui.theme.ZoyaTheme
import com.example.ui.viewmodel.AuthUiState
import com.example.ui.viewmodel.ZoyaViewModel

private data class NavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = AppContainer.getInstance(applicationContext)
        setContent {
            val viewModel: ZoyaViewModel = viewModel(
                factory = viewModelFactory {
                    initializer {
                        ZoyaViewModel(
                            repository = container.zoyaRepository,
                            aiRepository = container.aiRepository,
                            deviceExecutor = container.deviceActionExecutor,
                            voiceEngine = container.createVoiceEngine(),
                        )
                    }
                }
            )
            ZoyaRootApp(viewModel)
        }
    }
}

@Composable
private fun ZoyaRootApp(viewModel: ZoyaViewModel) {
    val context = LocalContext.current
    val themePref by viewModel.themeOverride.collectAsStateWithLifecycle()
    val useDark = when (themePref) {
        ThemePreference.DARK -> true
        ThemePreference.LIGHT -> false
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
    }

    ZoyaTheme(darkTheme = useDark) {
        val authState by viewModel.authState.collectAsStateWithLifecycle()
        val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
        val hasCreator by viewModel.hasCreatorAccount.collectAsStateWithLifecycle()
        val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
        val errorMsg by viewModel.errorMessage.collectAsStateWithLifecycle()
        val feedbackMsg by viewModel.feedbackMessage.collectAsStateWithLifecycle()
        val regOutcome by viewModel.registrationOutcome.collectAsStateWithLifecycle()
        val appConfig by viewModel.appConfig.collectAsStateWithLifecycle()
        val totalMessages by viewModel.totalMessageCount.collectAsStateWithLifecycle()

        val orbState by viewModel.orbState.collectAsStateWithLifecycle()
        val rmsLevel by viewModel.rmsLevel.collectAsStateWithLifecycle()
        val partialTranscript by viewModel.partialTranscript.collectAsStateWithLifecycle()
        val voiceStatus by viewModel.voiceStatusMessage.collectAsStateWithLifecycle()
        val ttsAvailable by viewModel.ttsAvailable.collectAsStateWithLifecycle()
        val voiceCount by viewModel.availableVoiceCount.collectAsStateWithLifecycle()
        val speechAvailable by viewModel.speechRecognitionAvailable.collectAsStateWithLifecycle()

        val sessions by viewModel.chatSessions.collectAsStateWithLifecycle()
        val activeSessionId by viewModel.activeSessionId.collectAsStateWithLifecycle()
        val messages by viewModel.activeMessages.collectAsStateWithLifecycle()
        val recentMessages by viewModel.recentMessages.collectAsStateWithLifecycle()
        val isGenerating by viewModel.isGeneratingReply.collectAsStateWithLifecycle()
        val speakingMessageId by viewModel.speakingMessageId.collectAsStateWithLifecycle()
        val openReminderRequested by viewModel.openReminderDialogRequested.collectAsStateWithLifecycle()
        val reminders by viewModel.reminders.collectAsStateWithLifecycle()
        val deviceInfo by viewModel.deviceInfo.collectAsStateWithLifecycle()
        val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
        val exportedJson by viewModel.exportedJson.collectAsStateWithLifecycle()
        val adminUsers by viewModel.adminUsers.collectAsStateWithLifecycle()
        val adminLogs by viewModel.adminLogs.collectAsStateWithLifecycle()

        val snackbarHostState = remember { SnackbarHostState() }
        val micRationale = context.getString(R.string.mic_permission_rationale)
        val micPermissionLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (granted) {
                viewModel.toggleVoiceListening()
            } else {
                viewModel.voiceEngine.setIdle(micRationale)
            }
        }

        val requestMicAndListen: () -> Unit = {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
            if (granted) viewModel.toggleVoiceListening()
            else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }

        when {
            authState is AuthUiState.Checking -> {
                LiquidGlassBackdrop {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }

            currentUser == null || authState is AuthUiState.SignedOut || authState is AuthUiState.MfaChallenge -> {
                AuthScreen(
                    authState = authState,
                    hasCreatorAccount = hasCreator,
                    isBusy = isBusy,
                    errorMessage = errorMsg,
                    feedbackMessage = feedbackMsg,
                    onLogin = viewModel::login,
                    onRegister = viewModel::register,
                    onRecover = viewModel::recoverPassword,
                    onCancelMfa = viewModel::cancelMfaChallenge,
                    onClearError = viewModel::clearNotices,
                )
            }

            else -> {
                val user = currentUser!!
                val navController = rememberNavController()
                val backStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = backStackEntry?.destination?.route ?: Routes.HOME

                LaunchedEffect(errorMsg, feedbackMsg) {
                    val msg = errorMsg ?: feedbackMsg
                    if (!msg.isNullOrBlank()) {
                        snackbarHostState.showSnackbar(msg)
                        viewModel.clearNotices()
                    }
                }

                LaunchedEffect(openReminderRequested) {
                    if (openReminderRequested && currentRoute != Routes.DEVICE) {
                        navController.navigate(Routes.DEVICE) {
                            popUpTo(Routes.HOME) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                }

                val tabs = remember {
                    listOf(
                        NavTab(Routes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
                        NavTab(Routes.CHAT, "Chat", Icons.Filled.ChatBubble, Icons.AutoMirrored.Outlined.Chat),
                        NavTab(Routes.VOICE, "Voice", Icons.Filled.GraphicEq, Icons.Outlined.GraphicEq),
                        NavTab(Routes.DEVICE, "Device", Icons.Filled.Devices, Icons.Outlined.Devices),
                        NavTab(Routes.PROFILE, "Profile", Icons.Filled.Person, Icons.Outlined.Person),
                    )
                }

                LiquidGlassBackdrop {
                    BoxWithConstraints(Modifier.fillMaxSize()) {
                        val useRail = maxWidth >= 600.dp
                        val showChrome = currentRoute != Routes.CREATOR_ADMIN

                        Scaffold(
                            containerColor = Color.Transparent,
                            contentWindowInsets = WindowInsets.safeDrawing,
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            bottomBar = {
                                if (showChrome && !useRail) {
                                    NavigationBar(
                                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                                        windowInsets = WindowInsets.navigationBars,
                                    ) {
                                        tabs.forEach { tab ->
                                            val selected = currentRoute == tab.route
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = {
                                                    if (currentRoute != tab.route) {
                                                        navController.navigate(tab.route) {
                                                            popUpTo(Routes.HOME) { saveState = true }
                                                            launchSingleTop = true
                                                            restoreState = true
                                                        }
                                                    }
                                                },
                                                icon = {
                                                    Icon(
                                                        if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = tab.label,
                                                    )
                                                },
                                                label = { Text(tab.label) },
                                                modifier = Modifier.testTag("nav_${tab.route}"),
                                            )
                                        }
                                    }
                                }
                            },
                        ) { innerPadding ->
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding),
                            ) {
                                if (showChrome && useRail) {
                                    NavigationRail(
                                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                                    ) {
                                        tabs.forEach { tab ->
                                            val selected = currentRoute == tab.route
                                            NavigationRailItem(
                                                selected = selected,
                                                onClick = {
                                                    if (currentRoute != tab.route) {
                                                        navController.navigate(tab.route) {
                                                            popUpTo(Routes.HOME) { saveState = true }
                                                            launchSingleTop = true
                                                            restoreState = true
                                                        }
                                                    }
                                                },
                                                icon = {
                                                    Icon(
                                                        if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = tab.label,
                                                    )
                                                },
                                                label = { Text(tab.label) },
                                            )
                                        }
                                    }
                                }

                                NavHost(
                                    navController = navController,
                                    startDestination = Routes.HOME,
                                    modifier = Modifier.weight(1f),
                                    enterTransition = { fadeIn(tween(180)) },
                                    exitTransition = { fadeOut(tween(160)) },
                                ) {
                                    composable(Routes.HOME) {
                                        HomeScreen(
                                            user = user,
                                            orbState = orbState,
                                            rmsLevel = rmsLevel,
                                            voiceStatusMessage = voiceStatus,
                                            partialTranscript = partialTranscript,
                                            deviceInfo = deviceInfo,
                                            recentMessages = recentMessages,
                                            onOrbTap = requestMicAndListen,
                                            onQuickPrompt = { prompt ->
                                                viewModel.sendMessage(prompt, speakReply = false)
                                                navController.navigate(Routes.CHAT) {
                                                    launchSingleTop = true
                                                }
                                            },
                                            onRunDeviceAction = viewModel::runDeviceAction,
                                            onOpenChat = { navController.navigate(Routes.CHAT) { launchSingleTop = true } },
                                            onOpenVoiceStudio = { navController.navigate(Routes.VOICE) { launchSingleTop = true } },
                                        )
                                    }

                                    composable(Routes.CHAT) {
                                        ChatScreen(
                                            user = user,
                                            sessions = sessions,
                                            activeSessionId = activeSessionId,
                                            messages = messages,
                                            orbState = orbState,
                                            isGenerating = isGenerating,
                                            speakingMessageId = speakingMessageId,
                                            onSendMessage = { viewModel.sendMessage(it, speakReply = false) },
                                            onVoiceTap = requestMicAndListen,
                                            onSpeakMessage = viewModel::speakMessage,
                                            onStopSpeaking = { viewModel.voiceEngine.stopSpeaking() },
                                            onRunDeviceAction = viewModel::runDeviceAction,
                                            onNewSession = viewModel::startNewSession,
                                            onSelectSession = viewModel::selectSession,
                                            onDeleteSession = viewModel::deleteSession,
                                            onSelectLanguage = { lang -> viewModel.updatePreferences(language = lang) },
                                        )
                                    }

                                    composable(Routes.VOICE) {
                                        VoiceStudioScreen(
                                            user = user,
                                            appConfig = appConfig,
                                            ttsAvailable = ttsAvailable,
                                            availableVoiceCount = voiceCount,
                                            speechRecognitionAvailable = speechAvailable,
                                            onSelectVoice = { style -> viewModel.updatePreferences(voiceStyle = style) },
                                            onUpdateSpeedPitch = { spd, pch -> viewModel.updatePreferences(speechSpeed = spd, speechPitch = pch) },
                                            onPreviewVoice = viewModel::previewVoice,
                                            onSelectLanguage = { lang -> viewModel.updatePreferences(language = lang) },
                                            onSelectPersonality = { p -> viewModel.updatePreferences(personality = p) },
                                            onToggleWakePhrase = { enabled -> viewModel.updatePreferences(wakePhraseEnabled = enabled) },
                                        )
                                    }

                                    composable(Routes.DEVICE) {
                                        DeviceHubScreen(
                                            deviceInfo = deviceInfo,
                                            installedApps = installedApps,
                                            reminders = reminders,
                                            autoOpenReminderDialog = openReminderRequested,
                                            onConsumeAutoOpenReminder = viewModel::consumeReminderDialogRequest,
                                            onRunAction = viewModel::runDeviceAction,
                                            onRefreshDevice = viewModel::refreshDeviceInfo,
                                            onSetAlarm = viewModel::setAlarm,
                                            onLaunchApp = viewModel::launchApp,
                                            onAddReminder = viewModel::addReminder,
                                            onToggleReminder = viewModel::toggleReminder,
                                            onDeleteReminder = viewModel::deleteReminder,
                                        )
                                    }

                                    composable(Routes.PROFILE) {
                                        ProfileSettingsScreen(
                                            user = user,
                                            themeOverride = themePref,
                                            exportedJson = exportedJson,
                                            onUpdateName = { name -> viewModel.updatePreferences(displayName = name) },
                                            onUpdatePhotoUri = { uri -> viewModel.updatePreferences(photoUri = uri) },
                                            onSelectTheme = { pref ->
                                                viewModel.updatePreferences(themePreference = pref)
                                            },
                                            onToggleMfa = viewModel::toggleMfa,
                                            onExportData = viewModel::exportUserData,
                                            onDismissExport = viewModel::dismissExportedJson,
                                            onOpenCreatorAdmin = {
                                                navController.navigate(Routes.CREATOR_ADMIN) { launchSingleTop = true }
                                            },
                                            onLogout = viewModel::logout,
                                            onDeleteAccount = viewModel::deleteCurrentAccount,
                                        )
                                    }

                                    composable(Routes.CREATOR_ADMIN) {
                                        CreatorAdminScreen(
                                            actor = user,
                                            users = adminUsers,
                                            logs = adminLogs,
                                            appConfig = appConfig,
                                            totalMessages = totalMessages,
                                            onBack = { navController.popBackStack() },
                                            onToggleUserActive = viewModel::setUserActive,
                                            onUpdateUserRole = viewModel::updateUserRole,
                                            onSaveConfig = viewModel::updateAppConfig,
                                            onClearLogs = viewModel::clearLogs,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        regOutcome?.let { outcome ->
            AlertDialog(
                onDismissRequest = viewModel::dismissRegistrationOutcome,
                title = { Text("Save Your Recovery Details") },
                text = {
                    Column {
                        Text("One-time Recovery Code (use to reset your password):")
                        Text(
                            text = outcome.oneTimeRecoveryCode,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        outcome.mfaEnrollmentSecret?.let { mfa ->
                            Text(
                                text = "\nCreator MFA TOTP Secret:\n$mfa",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(onClick = viewModel::dismissRegistrationOutcome) {
                        Text("I've Saved It")
                    }
                },
            )
        }
    }
}
