package com.example

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.speech.RecognizerIntent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ai.configureAppCheck
import com.example.model.EscalationMode
import com.example.ui.components.EscalationTopBar
import com.example.ui.components.NotificationsBottomSheet
import com.example.ui.components.QuickResolveBottomBar
import com.example.ui.components.QuickResolveNavRail
import com.example.ui.components.QuickResolveTopBar
import com.example.ui.components.ROUTE_ASSISTANT
import com.example.ui.components.ROUTE_ESCALATION
import com.example.ui.components.ROUTE_PROFILE
import com.example.ui.components.ROUTE_SOLUTIONS
import com.example.ui.components.ROUTE_TICKETS
import com.example.ui.components.RefundReceiptBottomSheet
import com.example.ui.screens.AssistantChatScreen
import com.example.ui.screens.InstantHumanEscalationScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.SmartTriageHomeScreen
import com.example.ui.screens.SolutionsHubScreen
import com.example.ui.theme.QuickResolveTheme
import com.example.viewmodel.QuickResolveViewModel

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before UI, ViewModels, or Firebase calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                scrim = Color.Transparent.toArgb(),
                darkScrim = Color.Transparent.toArgb()
            ),
            navigationBarStyle = SystemBarStyle.light(
                scrim = Color.Transparent.toArgb(),
                darkScrim = Color.Transparent.toArgb()
            )
        )

        setContent {
            QuickResolveTheme {
                QuickResolveApp()
            }
        }
    }
}

private enum class InputOrigin {
    HOME_QUICK_ASK,
    ASSISTANT_CHAT
}

@Composable
private fun QuickResolveApp(
    viewModel: QuickResolveViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_TICKETS
    val context = LocalContext.current

    var inputOrigin by remember { mutableStateOf(InputOrigin.ASSISTANT_CHAT) }

    fun openTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val bitmap = decodeScaledBitmap(context, uri, maxDimension = 1024)
            if (bitmap != null) {
                if (inputOrigin == InputOrigin.HOME_QUICK_ASK) {
                    viewModel.submitQuickAskFromHome(attachment = bitmap)
                    openTab(ROUTE_ASSISTANT)
                } else {
                    viewModel.setPendingAttachment(bitmap)
                }
            }
        }
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotEmpty()) {
                if (inputOrigin == InputOrigin.HOME_QUICK_ASK) {
                    viewModel.updateQuickAskDraft(spoken)
                    viewModel.submitQuickAskFromHome()
                    openTab(ROUTE_ASSISTANT)
                } else {
                    viewModel.updateChatInputDraft(spoken)
                }
            }
        }
    }

    fun launchPhotoPicker(origin: InputOrigin) {
        inputOrigin = origin
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    fun launchVoiceInput(origin: InputOrigin) {
        inputOrigin = origin
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your QuickResolve request")
        }
        try {
            voiceLauncher.launch(intent)
        } catch (_: ActivityNotFoundException) {
            viewModel.showToast("Voice recognition is not available on this device.")
        }
    }

    val isEscalationRoute = currentRoute == ROUTE_ESCALATION
    val hasUnread = uiState.notifications.any { it.unread }

    val topBarSubtitle = when (currentRoute) {
        ROUTE_ASSISTANT -> stringResource(R.string.subtitle_assistant_chat)
        ROUTE_SOLUTIONS -> stringResource(R.string.subtitle_solutions_hub)
        ROUTE_PROFILE -> stringResource(R.string.subtitle_account_settings)
        else -> stringResource(R.string.subtitle_active_tickets)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp && !isEscalationRoute

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavRail) {
                QuickResolveNavRail(
                    currentRoute = currentRoute,
                    onSelectRoute = ::openTab
                )
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    if (isEscalationRoute) {
                        EscalationTopBar(
                            onBackClick = { navController.popBackStack() },
                            onRefreshAiSummary = { viewModel.refreshEscalationSummaryWithAi() },
                            onViewReceipt = { viewModel.setReceiptSheetVisible(true) },
                            onProfileClick = { openTab(ROUTE_PROFILE) }
                        )
                    } else {
                        QuickResolveTopBar(
                            subtitle = topBarSubtitle,
                            hasUnreadNotifications = hasUnread,
                            onNotificationsClick = { viewModel.setNotificationsSheetVisible(true) },
                            onProfileClick = { openTab(ROUTE_PROFILE) }
                        )
                    }
                },
                bottomBar = {
                    if (!isEscalationRoute && !useNavRail) {
                        QuickResolveBottomBar(
                            currentRoute = currentRoute,
                            onSelectRoute = ::openTab
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_TICKETS,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable(ROUTE_TICKETS) {
                            SmartTriageHomeScreen(
                                uiState = uiState,
                                onQuickAskChanged = viewModel::updateQuickAskDraft,
                                onQuickAskSubmit = {
                                    viewModel.submitQuickAskFromHome()
                                    openTab(ROUTE_ASSISTANT)
                                },
                                onVoiceInputClick = { launchVoiceInput(InputOrigin.HOME_QUICK_ASK) },
                                onScanImageClick = { launchPhotoPicker(InputOrigin.HOME_QUICK_ASK) },
                                onResolveActiveTicket = { openTab(ROUTE_ASSISTANT) },
                                onShortcutClick = { shortcut ->
                                    viewModel.triggerShortcut(shortcut)
                                    openTab(ROUTE_ASSISTANT)
                                },
                                onToggleViewAllHistory = viewModel::toggleShowAllHistory,
                                onHistoryItemClick = { item ->
                                    viewModel.sendChatMessage(item.summaryPrompt)
                                    openTab(ROUTE_ASSISTANT)
                                },
                                onStartNewChat = { openTab(ROUTE_ASSISTANT) }
                            )
                        }

                        composable(ROUTE_ASSISTANT) {
                            AssistantChatScreen(
                                uiState = uiState,
                                onTalkToHumanClick = { navController.navigate(ROUTE_ESCALATION) },
                                onToggleTicketDetails = viewModel::toggleTicketDetails,
                                onViewReceiptClick = { viewModel.setReceiptSheetVisible(true) },
                                onMarkResolvedClick = viewModel::markActiveTicketResolved,
                                onFeedbackVote = viewModel::setCardFeedback,
                                onQuickChipClick = { prompt ->
                                    viewModel.sendChatMessage(prompt)
                                },
                                onInputChanged = viewModel::updateChatInputDraft,
                                onSendClick = viewModel::sendCurrentDraft,
                                onAttachImageClick = { launchPhotoPicker(InputOrigin.ASSISTANT_CHAT) },
                                onClearAttachment = { viewModel.setPendingAttachment(null) },
                                onVoiceInputClick = { launchVoiceInput(InputOrigin.ASSISTANT_CHAT) },
                                onRetryAi = viewModel::retryLastMessage,
                                onDismissToast = viewModel::dismissToast
                            )
                        }

                        composable(ROUTE_ESCALATION) {
                            InstantHumanEscalationScreen(
                                uiState = uiState,
                                onEnterScreen = viewModel::onEnterEscalationScreen,
                                onSelectMode = viewModel::selectEscalationMode,
                                onEditSummaryBullets = viewModel::updateEscalationBullets,
                                onRefreshAiSummary = viewModel::refreshEscalationSummaryWithAi,
                                onConfirmAndConnect = {
                                    val selectedMode = viewModel.confirmHumanEscalation()
                                    if (selectedMode == EscalationMode.CONTINUE_IN_CHAT) {
                                        navController.popBackStack()
                                        openTab(ROUTE_ASSISTANT)
                                    }
                                },
                                onBackToAiFixes = { navController.popBackStack() }
                            )
                        }

                        composable(ROUTE_SOLUTIONS) {
                            SolutionsHubScreen(
                                uiState = uiState,
                                onQueryChanged = viewModel::updateSolutionsQuery,
                                onRunGuideInChat = { guide ->
                                    viewModel.sendChatMessage(guide.prompt)
                                    openTab(ROUTE_ASSISTANT)
                                }
                            )
                        }

                        composable(ROUTE_PROFILE) {
                            ProfileSettingsScreen(
                                uiState = uiState,
                                onToggleAutoTransfer = viewModel::toggleAutoTransferContext,
                                onTogglePushAlerts = viewModel::togglePushTelemetryAlerts,
                                onUpdateCallbackPhone = viewModel::updateCallbackPhone,
                                onOpenEscalation = { navController.navigate(ROUTE_ESCALATION) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (uiState.showReceiptSheet) {
        RefundReceiptBottomSheet(
            ticket = uiState.activeTicket,
            onDismiss = { viewModel.setReceiptSheetVisible(false) }
        )
    }

    if (uiState.showNotificationsSheet) {
        NotificationsBottomSheet(
            notifications = uiState.notifications,
            onDismiss = { viewModel.setNotificationsSheetVisible(false) },
            onNotificationClick = { openTab(ROUTE_ASSISTANT) }
        )
    }
}

private fun decodeScaledBitmap(context: Context, uri: Uri, maxDimension: Int): Bitmap? {
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > maxDimension || bounds.outHeight / sampleSize > maxDimension) {
            sampleSize *= 2
        }
        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        }
    } catch (_: Exception) {
        null
    }
}
