package com.example.ui

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.PhonelinkSetup
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PhonelinkSetup
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.OrbState
import com.example.ui.components.SafetyConfirmationDialog
import com.example.ui.screens.CodeScreen
import com.example.ui.screens.ControlScreen
import com.example.ui.screens.HudScreen
import com.example.ui.screens.ModelsScreen
import com.example.ui.screens.RepliesScreen
import com.example.ui.theme.CoolSlate
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanDim
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.VoidObsidian

enum class ZubyDestination(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    HUD("HUD", Icons.Rounded.GraphicEq, Icons.Outlined.GraphicEq, "nav_hud"),
    REPLIES("Replies", Icons.Rounded.Forum, Icons.Outlined.Forum, "nav_replies"),
    CODE("Code", Icons.Rounded.Code, Icons.Outlined.Code, "nav_code"),
    CONTROL("Control", Icons.Rounded.PhonelinkSetup, Icons.Outlined.PhonelinkSetup, "nav_control"),
    MODELS("Models", Icons.Rounded.Tune, Icons.Outlined.Tune, "nav_models"),
}

@Composable
fun ZubyApp(
    viewModel: ZubyViewModel = viewModel(),
) {
    val context = LocalContext.current
    var currentTab by remember { mutableStateOf(ZubyDestination.HUD) }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val actionLogs by viewModel.actionLogs.collectAsStateWithLifecycle()
    val codeSnippets by viewModel.codeSnippets.collectAsStateWithLifecycle()
    val friendMessages by viewModel.friendMessages.collectAsStateWithLifecycle()
    val wakeWords by viewModel.wakeWords.collectAsStateWithLifecycle()
    val hfModels by viewModel.hfModels.collectAsStateWithLifecycle()
    val accessibilityConnected by viewModel.accessibilityConnected.collectAsStateWithLifecycle()
    val notificationListenerConnected by viewModel.notificationListenerConnected.collectAsStateWithLifecycle()
    val screenSnapshot by viewModel.screenSnapshot.collectAsStateWithLifecycle()
    val orbState by viewModel.orbState.collectAsStateWithLifecycle()
    val activeEngine by viewModel.activeEngine.collectAsStateWithLifecycle()
    val rmsLevel by viewModel.rmsLevel.collectAsStateWithLifecycle()
    val liveTranscript by viewModel.liveTranscript.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.isSpeaking.collectAsStateWithLifecycle()
    val usingOfflineRecognizer by viewModel.usingOfflineRecognizer.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val pendingConfirmation by viewModel.pendingConfirmation.collectAsStateWithLifecycle()
    val latestGeneratedCode by viewModel.latestGeneratedCode.collectAsStateWithLifecycle()
    val isGeneratingCode by viewModel.isGeneratingCode.collectAsStateWithLifecycle()
    val isGeneratingReplies by viewModel.isGeneratingReplies.collectAsStateWithLifecycle()
    val hasHfToken by viewModel.hasHfToken.collectAsStateWithLifecycle()
    val hfTestStatus by viewModel.hfTestStatus.collectAsStateWithLifecycle()
    val voiceStatusLabel by viewModel.voiceStatusLabel.collectAsStateWithLifecycle()
    val speechCapabilityLabel by viewModel.speechCapabilityLabel.collectAsStateWithLifecycle()
    val wakeWordTestResult by viewModel.wakeWordTestResult.collectAsStateWithLifecycle()

    var micGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        micGranted = granted
        if (granted) {
            viewModel.startVoiceCapture(wakeWordMode = false)
        }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        viewModel.toggleHandsFreeWakeWord(true)
    }

    val systemSpeechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull().orEmpty()
            if (spoken.isNotBlank()) {
                viewModel.handleSystemSpeechResult(spoken)
            }
        }
    }

    val launchSystemSpeechDialog: (String) -> Unit = { promptLabel ->
        try {
            systemSpeechLauncher.launch(viewModel.buildSystemSpeechIntent(promptLabel))
        } catch (_: Exception) {
            viewModel.startVoiceCapture(wakeWordMode = false)
        }
    }

    val startDictation: (String, (String) -> Unit) -> Unit = { promptLabel, onText ->
        if (!micGranted) {
            viewModel.queueExternalDictation(onText)
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        } else {
            viewModel.queueExternalDictation(onText)
            launchSystemSpeechDialog(promptLabel)
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    // Return to HUD on system Back from secondary tabs
    BackHandler(enabled = currentTab != ZubyDestination.HUD) {
        currentTab = ZubyDestination.HUD
    }

    pendingConfirmation?.let { pending ->
        SafetyConfirmationDialog(
            pending = pending,
            onConfirm = { viewModel.confirmPendingAction() },
            onDismiss = { viewModel.dismissPendingAction() },
        )
    }

    val onOrbClick = {
        if (!micGranted) {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        } else if (orbState == OrbState.LISTENING) {
            viewModel.stopVoiceCapture()
        } else if (orbState == OrbState.SPEAKING) {
            viewModel.stopSpeaking()
        } else {
            viewModel.startVoiceCapture(wakeWordMode = false)
        }
    }

    val onToggleWakeWord: (Boolean) -> Unit = { enable ->
        if (!enable) {
            viewModel.toggleHandsFreeWakeWord(false)
        } else if (!micGranted) {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.toggleHandsFreeWakeWord(true)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 840.dp

        Scaffold(
            containerColor = VoidObsidian,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MidnightSurface.copy(alpha = 0.96f),
                        modifier = Modifier.navigationBarsPadding(),
                    ) {
                        ZubyDestination.entries.forEach { dest ->
                            val selected = currentTab == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = dest },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label,
                                    )
                                },
                                label = { Text(dest.label, style = MaterialTheme.typography.labelMedium) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ElectricCyan,
                                    selectedTextColor = ElectricCyan,
                                    indicatorColor = ElectricCyanDim.copy(alpha = 0.55f),
                                    unselectedIconColor = CoolSlate,
                                    unselectedTextColor = CoolSlate,
                                ),
                                modifier = Modifier.testTag(dest.testTag),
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
                if (useRail) {
                    NavigationRail(
                        containerColor = MidnightSurface.copy(alpha = 0.96f),
                        modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing),
                    ) {
                        ZubyDestination.entries.forEach { dest ->
                            val selected = currentTab == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = dest },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label,
                                    )
                                },
                                label = { Text(dest.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ElectricCyan,
                                    selectedTextColor = ElectricCyan,
                                    indicatorColor = ElectricCyanDim.copy(alpha = 0.55f),
                                    unselectedIconColor = CoolSlate,
                                    unselectedTextColor = CoolSlate,
                                ),
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (currentTab) {
                        ZubyDestination.HUD -> HudScreen(
                            settings = settings,
                            orbState = orbState,
                            activeEngine = activeEngine,
                            rmsLevel = rmsLevel,
                            liveTranscript = liveTranscript,
                            isSpeaking = isSpeaking,
                            usingOfflineRecognizer = usingOfflineRecognizer,
                            statusBanner = statusBanner,
                            messages = messages,
                            micPermissionGranted = micGranted,
                            onRequestMicPermission = { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                            onOrbClick = onOrbClick,
                            onToggleWakeWord = onToggleWakeWord,
                            onSubmitCommand = { viewModel.submitPrompt(it) },
                            onStopSpeaking = { viewModel.stopSpeaking() },
                            onReplayTts = { viewModel.speakMessage(it) },
                            onClearBanner = { viewModel.clearStatusBanner() },
                            onWipeHistory = { viewModel.wipeConversationHistory() },
                            onNavigateCode = { currentTab = ZubyDestination.CODE },
                            speechCapabilityLabel = speechCapabilityLabel,
                            onOpenVoiceDialog = { launchSystemSpeechDialog("Speak to Zuby…") },
                        )

                        ZubyDestination.REPLIES -> RepliesScreen(
                            settings = settings,
                            notificationListenerConnected = notificationListenerConnected,
                            friendMessages = friendMessages,
                            isGeneratingReplies = isGeneratingReplies,
                            onToggleHandsFreeAnnounce = { enabled ->
                                viewModel.updateSettings { it.copy(handsFreeAnnounceMessages = enabled) }
                            },
                            onOpenNotificationSettings = { viewModel.openNotificationListenerSettings() },
                            onDraftFriendChat = { name, ctx, hint -> viewModel.draftFriendMessage(name, ctx, hint) },
                            onGenerateReplies = { viewModel.generateRepliesFor(it) },
                            onSendReply = { msg, reply -> viewModel.requestSendFriendReply(msg, reply) },
                            onReadAloud = { viewModel.speakMessage(it) },
                            onDeleteMessage = { viewModel.deleteFriendMessage(it) },
                            onDictate = startDictation,
                        )

                        ZubyDestination.CODE -> CodeScreen(
                            settings = settings,
                            latestSnippet = latestGeneratedCode,
                            snippets = codeSnippets,
                            isGenerating = isGeneratingCode,
                            onGenerateCode = { prompt, lang, task -> viewModel.generateCodeSnippet(prompt, lang, task) },
                            onSelectSnippet = { viewModel.selectSnippet(it) },
                            onDeleteSnippet = { viewModel.deleteSnippet(it) },
                            onShareCode = { viewModel.shareText(it) },
                            onExplainAloud = { viewModel.speakMessage(it) },
                            onCopiedNotice = { viewModel.speakMessage("Code copied.") },
                            onDictate = startDictation,
                        )

                        ZubyDestination.CONTROL -> ControlScreen(
                            accessibilityConnected = accessibilityConnected,
                            screenSnapshot = screenSnapshot,
                            wakeWords = wakeWords,
                            wakeWordTestResult = wakeWordTestResult,
                            actionLogs = actionLogs,
                            onOpenAccessibilitySettings = { viewModel.openAccessibilitySettings() },
                            onScanScreen = { viewModel.scanActiveScreen() },
                            onQuickAction = { action, target -> viewModel.executeQuickAction(action, target) },
                            onAddWakeWord = { phrase, sens -> viewModel.addWakeWord(phrase, sens) },
                            onToggleWakeWord = { viewModel.toggleWakeWord(it) },
                            onUpdateSensitivity = { entry, sens -> viewModel.updateWakeWordSensitivity(entry, sens) },
                            onDeleteWakeWord = { viewModel.deleteWakeWord(it) },
                            onTestWakeWord = { viewModel.testWakeWordPhrase(it) },
                            onDictate = startDictation,
                        )

                        ZubyDestination.MODELS -> ModelsScreen(
                            settings = settings,
                            hfModels = hfModels,
                            hasHfToken = hasHfToken,
                            hfTestStatus = hfTestStatus,
                            voiceStatusLabel = voiceStatusLabel,
                            onUpdateSettings = { viewModel.updateSettings(it) },
                            onAddCustomHfModel = { repo, name, task -> viewModel.addCustomHfModel(repo, name, task) },
                            onDeleteHfModel = { viewModel.deleteHfModel(it) },
                            onTestHfConnection = { viewModel.testHuggingFaceConnection() },
                            onTestVoice = { viewModel.speakMessage("Hello, I am Zuby. Ready to operate your phone, write code, and reply to friends.") },
                            onWipeAllData = { viewModel.wipeAllLocalData() },
                            speechCapabilityLabel = speechCapabilityLabel,
                            onTestSpeechRecognition = {
                                viewModel.refreshSpeechCapability()
                                viewModel.queueExternalDictation {}
                                launchSystemSpeechDialog("Test Zuby speech recognition…")
                            },
                        )
                    }
                }
            }
        }
    }
}
