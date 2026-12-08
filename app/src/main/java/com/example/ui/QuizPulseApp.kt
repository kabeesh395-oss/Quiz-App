package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.LiveNotificationBanner
import com.example.ui.screens.ActiveQuizScreen
import com.example.ui.screens.AlertsScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.QuizHubScreen
import com.example.ui.screens.ResultsScreen
import com.example.viewmodel.MainTab
import com.example.viewmodel.QuizFlowState
import com.example.viewmodel.QuizViewModel

@Composable
fun QuizPulseApp(
    viewModel: QuizViewModel,
    modifier: Modifier = Modifier,
) {
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val quizState by viewModel.quizState.collectAsStateWithLifecycle()
    val attempts by viewModel.attempts.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val unreadAlertCount by viewModel.unreadAlertCount.collectAsStateWithLifecycle()
    val activeBanner by viewModel.activeBanner.collectAsStateWithLifecycle()
    val hasSystemPermission by viewModel.hasSystemNotificationPermission.collectAsStateWithLifecycle()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        viewModel.refreshNotificationPermission()
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshNotificationPermission()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val requestNotificationPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.refreshNotificationPermission()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        when (val currentQuiz = quizState) {
            is QuizFlowState.ActiveQuiz -> {
                ActiveQuizScreen(
                    state = currentQuiz,
                    onSelectOption = viewModel::selectOption,
                    onNextQuestion = viewModel::nextQuestion,
                    onToggleBookmark = viewModel::toggleBookmark,
                    onExitQuiz = viewModel::exitToHub,
                )
            }

            is QuizFlowState.Results -> {
                ResultsScreen(
                    state = currentQuiz,
                    onRestartQuiz = viewModel::restartQuiz,
                    onBackToHub = viewModel::exitToHub,
                )
            }

            QuizFlowState.Hub -> {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useNavigationRail = maxWidth >= 600.dp

                    if (useNavigationRail) {
                        Scaffold(
                            containerColor = MaterialTheme.colorScheme.background,
                            contentWindowInsets = WindowInsets.safeDrawing,
                        ) { innerPadding ->
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding),
                            ) {
                                NavigationRail(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                ) {
                                    MainTab.entries.forEach { tab ->
                                        NavigationRailItem(
                                            selected = selectedTab == tab,
                                            onClick = { viewModel.selectTab(tab) },
                                            icon = { TabIcon(tab = tab, selected = selectedTab == tab, unreadCount = unreadAlertCount) },
                                            label = { Text(text = tabLabel(tab)) },
                                            modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                                        )
                                    }
                                }
                                HubTabContent(
                                    selectedTab = selectedTab,
                                    viewModel = viewModel,
                                    attempts = attempts,
                                    notifications = notifications,
                                    preferences = preferences,
                                    unreadAlertCount = unreadAlertCount,
                                    hasSystemPermission = hasSystemPermission,
                                    onRequestPermission = requestNotificationPermission,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    } else {
                        Scaffold(
                            containerColor = MaterialTheme.colorScheme.background,
                            contentWindowInsets = WindowInsets.safeDrawing,
                            bottomBar = {
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                ) {
                                    MainTab.entries.forEach { tab ->
                                        NavigationBarItem(
                                            selected = selectedTab == tab,
                                            onClick = { viewModel.selectTab(tab) },
                                            icon = { TabIcon(tab = tab, selected = selectedTab == tab, unreadCount = unreadAlertCount) },
                                            label = { Text(text = tabLabel(tab)) },
                                            modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                                        )
                                    }
                                }
                            },
                        ) { innerPadding ->
                            HubTabContent(
                                selectedTab = selectedTab,
                                viewModel = viewModel,
                                attempts = attempts,
                                notifications = notifications,
                                preferences = preferences,
                                unreadAlertCount = unreadAlertCount,
                                hasSystemPermission = hasSystemPermission,
                                onRequestPermission = requestNotificationPermission,
                                modifier = Modifier.padding(innerPadding),
                            )
                        }
                    }
                }
            }
        }

        // Global real-time floating notification banner overlaid cleanly at top
        LiveNotificationBanner(
            notification = activeBanner,
            onDismiss = viewModel::dismissBanner,
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }
}

@Composable
private fun HubTabContent(
    selectedTab: MainTab,
    viewModel: QuizViewModel,
    attempts: List<com.example.model.QuizAttemptSummary>,
    notifications: List<com.example.model.LiveNotification>,
    preferences: com.example.model.AppPreferences,
    unreadAlertCount: Int,
    hasSystemPermission: Boolean,
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (selectedTab) {
        MainTab.PLAY -> QuizHubScreen(
            decks = viewModel.decks,
            attempts = attempts,
            preferences = preferences,
            unreadAlertCount = unreadAlertCount,
            onStartDeck = viewModel::startQuiz,
            onToggleTimedMode = viewModel::setTimedMode,
            onToggleDarkMode = viewModel::setDarkMode,
            onOpenAlerts = { viewModel.selectTab(MainTab.ALERTS) },
            modifier = modifier,
        )

        MainTab.HISTORY -> HistoryScreen(
            attempts = attempts,
            onStartFirstQuiz = { viewModel.startQuiz(viewModel.decks.first().id) },
            onClearHistory = viewModel::clearHistory,
            modifier = modifier,
        )

        MainTab.ALERTS -> AlertsScreen(
            notifications = notifications,
            preferences = preferences,
            hasSystemPermission = hasSystemPermission,
            onRequestSystemPermission = onRequestPermission,
            onSendLiveTestAlert = viewModel::sendLiveTestAlert,
            onSetDarkMode = viewModel::setDarkMode,
            onSetTimedMode = viewModel::setTimedMode,
            onSetOsNotificationsEnabled = viewModel::setOsNotificationsEnabled,
            onSetStreakAlertsEnabled = viewModel::setStreakAlertsEnabled,
            onSetTimerAlertsEnabled = viewModel::setTimerAlertsEnabled,
            onClearFeed = viewModel::clearAlerts,
            modifier = modifier,
        )
    }
}

@Composable
private fun TabIcon(
    tab: MainTab,
    selected: Boolean,
    unreadCount: Int,
) {
    val icon = when (tab) {
        MainTab.PLAY -> if (selected) Icons.Rounded.Quiz else Icons.Outlined.Quiz
        MainTab.HISTORY -> if (selected) Icons.Rounded.History else Icons.Outlined.History
        MainTab.ALERTS -> if (selected) Icons.Rounded.Notifications else Icons.Outlined.Notifications
    }
    if (tab == MainTab.ALERTS && unreadCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                    Text(text = unreadCount.coerceAtMost(99).toString())
                }
            },
        ) {
            Icon(imageVector = icon, contentDescription = tabLabel(tab))
        }
    } else {
        Icon(imageVector = icon, contentDescription = tabLabel(tab))
    }
}

@Composable
private fun tabLabel(tab: MainTab): String = when (tab) {
    MainTab.PLAY -> stringResource(R.string.nav_play)
    MainTab.HISTORY -> stringResource(R.string.nav_history)
    MainTab.ALERTS -> stringResource(R.string.nav_alerts)
}
