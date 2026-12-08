package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.QuizPulseTheme
import com.example.viewmodel.QuizFlowState

private val OPTION_LABELS = listOf("A", "B", "C", "D")

@Composable
fun ActiveQuizScreen(
    state: QuizFlowState.ActiveQuiz,
    onSelectOption: (Int) -> Unit,
    onNextQuestion: () -> Unit,
    onToggleBookmark: (String) -> Unit,
    onExitQuiz: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showExitDialog by rememberSaveable { mutableStateOf(false) }

    BackHandler {
        showExitDialog = true
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text(text = stringResource(R.string.quiz_exit_dialog_title)) },
            text = { Text(text = stringResource(R.string.quiz_exit_dialog_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExitDialog = false
                        onExitQuiz()
                    },
                    modifier = Modifier.testTag("confirm_exit_quiz_button"),
                ) {
                    Text(
                        text = stringResource(R.string.quiz_exit_confirm),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text(text = stringResource(R.string.quiz_exit_cancel))
                }
            },
        )
    }

    val semantic = QuizPulseTheme.semantic
    val question = state.currentQuestion
    val isBookmarked = question.id in state.bookmarkedQuestionIds
    val animatedProgress by animateFloatAsState(
        targetValue = state.progressFraction,
        animationSpec = tween(durationMillis = 280),
        label = "quiz_progress",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
        ) {
            // Top bar with exit, counter, score, streak, timer, bookmark
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(
                        onClick = { showExitDialog = true },
                        modifier = Modifier.testTag("exit_quiz_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.quiz_back_cd),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = state.deck.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = stringResource(
                                R.string.quiz_question_counter,
                                state.currentIndex + 1,
                                state.deck.questions.size,
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("question_counter_text"),
                        )
                    }

                    IconButton(
                        onClick = { onToggleBookmark(question.id) },
                        modifier = Modifier.testTag("bookmark_question_button"),
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = stringResource(R.string.quiz_bookmark_cd),
                            tint = if (isBookmarked) semantic.streak else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Live metrics strip: Score, Streak, Timer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MetricChip(
                        label = stringResource(R.string.quiz_score_label, state.score),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("live_score_badge"),
                    )

                    if (state.streak > 0) {
                        MetricChip(
                            label = stringResource(R.string.quiz_streak_label, state.streak),
                            icon = Icons.Rounded.Bolt,
                            containerColor = semantic.streakContainer,
                            contentColor = semantic.streak,
                            modifier = Modifier.testTag("live_streak_badge"),
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    if (state.isTimedMode) {
                        val isUrgent = state.remainingSeconds <= 5 && !state.isAnswered
                        MetricChip(
                            label = stringResource(R.string.quiz_timer_seconds, state.remainingSeconds),
                            icon = Icons.Rounded.Timer,
                            containerColor = if (isUrgent) semantic.wrongContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = if (isUrgent) semantic.wrong else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("live_timer_badge"),
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                        .testTag("quiz_progress_indicator"),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    strokeCap = StrokeCap.Round,
                )
            }

            // Scrollable Question + Options + Feedback body
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, semantic.cardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = MaterialTheme.shapes.extraSmall,
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Text(
                                    text = question.topicTag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                            Surface(
                                shape = MaterialTheme.shapes.extraSmall,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            ) {
                                Text(
                                    text = question.difficulty.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }

                        Text(
                            text = question.text,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("question_text"),
                        )
                    }
                }

                // Four Multiple-Choice Option Cards
                question.options.forEachIndexed { index, optionText ->
                    OptionAnswerCard(
                        letter = OPTION_LABELS[index],
                        text = optionText,
                        index = index,
                        correctIndex = question.answerIndex,
                        selectedIndex = state.selectedOptionIndex,
                        isLocked = state.isAnswered,
                        onSelect = { onSelectOption(index) },
                    )
                }

                // Immediate feedback & factual explanation once answered or timed out
                AnimatedVisibility(
                    visible = state.isAnswered,
                    enter = fadeIn(tween(200)) + expandVertically(tween(220)),
                ) {
                    val isCorrectSelection = state.selectedOptionIndex == question.answerIndex
                    val containerColor = when {
                        isCorrectSelection -> semantic.correctContainer
                        else -> semantic.wrongContainer
                    }
                    val borderColor = when {
                        isCorrectSelection -> semantic.correct
                        else -> semantic.wrong
                    }
                    val headingColor = when {
                        isCorrectSelection -> semantic.onCorrectContainer
                        else -> semantic.onWrongContainer
                    }
                    val headingText = when {
                        state.timedOutCurrent -> stringResource(R.string.quiz_feedback_timeout)
                        isCorrectSelection -> stringResource(R.string.quiz_feedback_correct)
                        else -> stringResource(R.string.quiz_feedback_wrong)
                    }

                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = containerColor,
                        border = BorderStroke(1.dp, borderColor.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("answer_feedback_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = if (isCorrectSelection) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                                    contentDescription = null,
                                    tint = borderColor,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = headingText,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = headingColor,
                                )
                            }
                            Text(
                                text = question.explanation,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }

            // Bottom Action Bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, semantic.cardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                ) {
                    Button(
                        onClick = onNextQuestion,
                        enabled = state.isAnswered,
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(vertical = 15.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("next_question_button"),
                    ) {
                        Text(
                            text = if (state.isLastQuestion) {
                                stringResource(R.string.quiz_view_results)
                            } else {
                                stringResource(R.string.quiz_next_question)
                            },
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OptionAnswerCard(
    letter: String,
    text: String,
    index: Int,
    correctIndex: Int,
    selectedIndex: Int?,
    isLocked: Boolean,
    onSelect: () -> Unit,
) {
    val semantic = QuizPulseTheme.semantic
    val isCorrectOption = index == correctIndex
    val isSelectedWrong = selectedIndex == index && !isCorrectOption

    val targetContainer = when {
        !isLocked -> MaterialTheme.colorScheme.surface
        isCorrectOption -> semantic.correctContainer
        isSelectedWrong -> semantic.wrongContainer
        else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)
    }

    val targetBorder = when {
        !isLocked -> semantic.cardBorder
        isCorrectOption -> semantic.correct
        isSelectedWrong -> semantic.wrong
        else -> semantic.cardBorder.copy(alpha = 0.5f)
    }

    val badgeContainer = when {
        !isLocked -> MaterialTheme.colorScheme.surfaceContainerHigh
        isCorrectOption -> semantic.correct
        isSelectedWrong -> semantic.wrong
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }

    val badgeTextColor = when {
        !isLocked -> MaterialTheme.colorScheme.onSurface
        isCorrectOption || isSelectedWrong -> MaterialTheme.colorScheme.onError
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val containerColor by animateColorAsState(
        targetValue = targetContainer,
        animationSpec = tween(220),
        label = "option_bg_$index",
    )
    val borderColor by animateColorAsState(
        targetValue = targetBorder,
        animationSpec = tween(220),
        label = "option_border_$index",
    )

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        border = BorderStroke(width = if (isLocked && (isCorrectOption || isSelectedWrong)) 1.5.dp else 1.dp, color = borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(
                enabled = !isLocked,
                role = Role.Button,
                onClick = onSelect,
            )
            .testTag("quiz_option_$index"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(badgeContainer),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = letter,
                    style = MaterialTheme.typography.labelMedium,
                    color = badgeTextColor,
                )
            }

            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                color = if (isLocked && !isCorrectOption && !isSelectedWrong) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                modifier = Modifier.weight(1f),
            )

            if (isLocked && isCorrectOption) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = stringResource(R.string.quiz_feedback_correct),
                    tint = semantic.correct,
                    modifier = Modifier.size(22.dp),
                )
            } else if (isLocked && isSelectedWrong) {
                Icon(
                    imageVector = Icons.Rounded.Cancel,
                    contentDescription = stringResource(R.string.quiz_feedback_wrong),
                    tint = semantic.wrong,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun MetricChip(
    label: String,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
    Surface(
        shape = CircleShape,
        color = containerColor,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(14.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor,
            )
        }
    }
}
