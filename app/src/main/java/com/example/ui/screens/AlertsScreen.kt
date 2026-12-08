package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.NotificationsPaused
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppPreferences
import com.example.model.LiveNotification
import com.example.ui.components.categoryAccentColor
import com.example.ui.components.categoryIcon
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.QuizPulseTheme

@Composable
fun AlertsScreen(
    notifications: List<LiveNotification>,
    preferences: AppPreferences,
    hasSystemPermission: Boolean,
    onRequestSystemPermission: () -> Unit,
    onSendLiveTestAlert: () -> Unit,
    onSetDarkMode: (Boolean) -> Unit,
    onSetTimedMode: (Boolean) -> Unit,
    onSetOsNotificationsEnabled: (Boolean) -> Unit,
    onSetStreakAlertsEnabled: (Boolean) -> Unit,
    onSetTimerAlertsEnabled: (Boolean) -> Unit,
    onClearFeed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = QuizPulseTheme.semantic

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "alerts_header") {
                Column {
                    Text(
                        text = stringResource(R.string.alerts_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = stringResource(R.string.alerts_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item(key = "system_status") {
                SystemAlertStatusCard(
                    hasSystemPermission = hasSystemPermission,
                    osNotificationsEnabled = preferences.osNotificationsEnabled,
                    onRequestSystemPermission = onRequestSystemPermission,
                    onSendLiveTestAlert = onSendLiveTestAlert,
                )
            }

            item(key = "preferences_heading") {
                Text(
                    text = stringResource(R.string.alerts_preferences_heading),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            item(key = "preferences_card") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, semantic.cardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        PreferenceToggleRow(
                            title = stringResource(R.string.alerts_pref_dark_mode),
                            subtitle = stringResource(R.string.alerts_pref_dark_mode_desc),
                            checked = preferences.isDarkMode,
                            onCheckedChange = onSetDarkMode,
                            testTag = "switch_dark_mode",
                        )
                        HorizontalDivider(color = semantic.cardBorder)
                        PreferenceToggleRow(
                            title = stringResource(R.string.alerts_pref_timed_mode),
                            subtitle = stringResource(R.string.alerts_pref_timed_mode_desc),
                            checked = preferences.timedModeEnabled,
                            onCheckedChange = onSetTimedMode,
                            testTag = "switch_timed_mode",
                        )
                        HorizontalDivider(color = semantic.cardBorder)
                        PreferenceToggleRow(
                            title = stringResource(R.string.alerts_pref_os_push),
                            subtitle = stringResource(R.string.alerts_pref_os_push_desc),
                            checked = preferences.osNotificationsEnabled,
                            onCheckedChange = { enabled ->
                                onSetOsNotificationsEnabled(enabled)
                                if (enabled && !hasSystemPermission) {
                                    onRequestSystemPermission()
                                }
                            },
                            testTag = "switch_os_notifications",
                        )
                        HorizontalDivider(color = semantic.cardBorder)
                        PreferenceToggleRow(
                            title = stringResource(R.string.alerts_pref_streak),
                            subtitle = stringResource(R.string.alerts_pref_streak_desc),
                            checked = preferences.streakAlertsEnabled,
                            onCheckedChange = onSetStreakAlertsEnabled,
                            testTag = "switch_streak_alerts",
                        )
                        HorizontalDivider(color = semantic.cardBorder)
                        PreferenceToggleRow(
                            title = stringResource(R.string.alerts_pref_timer),
                            subtitle = stringResource(R.string.alerts_pref_timer_desc),
                            checked = preferences.timerAlertsEnabled,
                            onCheckedChange = onSetTimerAlertsEnabled,
                            testTag = "switch_timer_alerts",
                        )
                    }
                }
            }

            item(key = "feed_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.alerts_feed_heading),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    if (notifications.isNotEmpty()) {
                        TextButton(
                            onClick = onClearFeed,
                            modifier = Modifier.testTag("clear_alerts_button"),
                        ) {
                            Text(text = stringResource(R.string.alerts_clear_feed))
                        }
                    }
                }
            }

            if (notifications.isEmpty()) {
                item(key = "empty_feed") {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, semantic.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.alerts_empty_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.alerts_empty_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            } else {
                items(notifications, key = { it.id }) { alert ->
                    NotificationFeedCard(notification = alert)
                }
            }

            item(key = "bottom_pad") {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun SystemAlertStatusCard(
    hasSystemPermission: Boolean,
    osNotificationsEnabled: Boolean,
    onRequestSystemPermission: () -> Unit,
    onSendLiveTestAlert: () -> Unit,
) {
    val semantic = QuizPulseTheme.semantic
    val isFullyActive = hasSystemPermission && osNotificationsEnabled
    val statusColor = when {
        isFullyActive -> semantic.correct
        !osNotificationsEnabled -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> semantic.streak
    }
    val statusIcon = when {
        isFullyActive -> Icons.Rounded.NotificationsActive
        !osNotificationsEnabled -> Icons.Rounded.NotificationsPaused
        else -> Icons.Rounded.NotificationsOff
    }
    val statusTitle = when {
        isFullyActive -> stringResource(R.string.alerts_system_status_active)
        !osNotificationsEnabled -> stringResource(R.string.alerts_system_status_muted)
        else -> stringResource(R.string.alerts_system_status_needed)
    }

    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(statusColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = statusIcon,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = statusTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (isFullyActive) {
                            "Streak milestones, score summaries, and live tests post directly to Android notifications."
                        } else if (!osNotificationsEnabled) {
                            "In-app banners stay active. Enable Android System Notifications below to push to the status bar."
                        } else {
                            "Grant Android notification permission so real-time quiz alerts also reach your notification shade."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (!hasSystemPermission) {
                    OutlinedButton(
                        onClick = onRequestSystemPermission,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("grant_notification_permission_button"),
                    ) {
                        Text(text = stringResource(R.string.alerts_enable_permission))
                    }
                }

                Button(
                    onClick = onSendLiveTestAlert,
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("send_test_alert_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Send,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(text = stringResource(R.string.alerts_send_test))
                }
            }
        }
    }
}

@Composable
private fun PreferenceToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
        )
    }
}

@Composable
private fun NotificationFeedCard(notification: LiveNotification) {
    val accent = categoryAccentColor(notification.category)
    val icon = categoryIcon(notification.category)

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, QuizPulseTheme.semantic.cardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = notification.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = formatRelativeTime(notification.timestampMillis),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = notification.body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
