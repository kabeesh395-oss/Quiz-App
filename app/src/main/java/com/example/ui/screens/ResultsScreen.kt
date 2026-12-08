package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AnswerRecord
import com.example.ui.components.formatDurationSeconds
import com.example.ui.theme.QuizPulseTheme
import com.example.viewmodel.QuizFlowState

private enum class ReviewFilter { ALL, MISSED, CORRECT }

@Composable
fun ResultsScreen(
    state: QuizFlowState.Results,
    onRestartQuiz: () -> Unit,
    onBackToHub: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBackToHub() }

    var selectedFilter by rememberSaveable { mutableStateOf(ReviewFilter.ALL) }
    val missedCount = state.answers.count { !it.isCorrect }
    val correctCount = state.answers.count { it.isCorrect }

    val filteredAnswers = remember(state.answers, selectedFilter) {
        when (selectedFilter) {
            ReviewFilter.ALL -> state.answers
            ReviewFilter.MISSED -> state.answers.filter { !it.isCorrect }
            ReviewFilter.CORRECT -> state.answers.filter { it.isCorrect }
        }
    }

    val tierMessage = when {
        state.score == state.totalQuestions -> stringResource(R.string.tier_mastery)
        state.score >= 8 -> stringResource(R.string.tier_strong)
        state.score >= 6 -> stringResource(R.string.tier_solid)
        state.score >= 4 -> stringResource(R.string.tier_developing)
        else -> stringResource(R.string.tier_practice)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "score_hero") {
                ScoreSummaryCard(
                    state = state,
                    tierMessage = tierMessage,
                )
            }

            item(key = "actions") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = onBackToHub,
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(vertical = 14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("choose_topic_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GridView,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(text = stringResource(R.string.results_switch_topic))
                    }

                    Button(
                        onClick = onRestartQuiz,
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(vertical = 14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("try_again_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(text = stringResource(R.string.results_try_again))
                    }
                }
            }

            item(key = "review_header") {
                Column(
                    modifier = Modifier.padding(top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.results_review_heading),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = selectedFilter == ReviewFilter.ALL,
                            onClick = { selectedFilter = ReviewFilter.ALL },
                            label = { Text(stringResource(R.string.results_filter_all, state.answers.size)) },
                            modifier = Modifier.testTag("filter_all_chip"),
                        )
                        FilterChip(
                            selected = selectedFilter == ReviewFilter.MISSED,
                            onClick = { selectedFilter = ReviewFilter.MISSED },
                            label = { Text(stringResource(R.string.results_filter_missed, missedCount)) },
                            modifier = Modifier.testTag("filter_missed_chip"),
                        )
                        FilterChip(
                            selected = selectedFilter == ReviewFilter.CORRECT,
                            onClick = { selectedFilter = ReviewFilter.CORRECT },
                            label = { Text(stringResource(R.string.results_filter_correct, correctCount)) },
                            modifier = Modifier.testTag("filter_correct_chip"),
                        )
                    }
                }
            }

            items(filteredAnswers, key = { it.question.id }) { record ->
                AnswerReviewCard(
                    record = record,
                    isBookmarked = record.question.id in state.bookmarkedQuestionIds,
                )
            }

            item(key = "bottom_pad") {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun ScoreSummaryCard(
    state: QuizFlowState.Results,
    tierMessage: String,
) {
    val semantic = QuizPulseTheme.semantic
    var animationTriggered by remember { mutableStateOf(false) }
    LaunchedEffect(state.score, state.totalQuestions) {
        animationTriggered = true
    }

    val targetFraction = if (state.totalQuestions > 0) {
        state.score.toFloat() / state.totalQuestions.toFloat()
    } else {
        0f
    }
    val animatedSweep by animateFloatAsState(
        targetValue = if (animationTriggered) targetFraction else 0f,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "score_ring_sweep",
    )

    val ringColor = when {
        state.accuracyPercent >= 80 -> semantic.correct
        state.accuracyPercent >= 50 -> MaterialTheme.colorScheme.primary
        else -> semantic.wrong
    }
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh

    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, semantic.cardBorderStrong),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = state.deck.title.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )

            if (state.isNewPersonalBest) {
                Surface(
                    shape = CircleShape,
                    color = semantic.streakContainer,
                    border = BorderStroke(1.dp, semantic.streak.copy(alpha = 0.6f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = semantic.streak,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "NEW PERSONAL BEST",
                            style = MaterialTheme.typography.labelSmall,
                            color = semantic.onStreakContainer,
                        )
                    }
                }
            }

            // Animated circular score ring drawn cleanly via DrawScope size
            Box(
                modifier = Modifier.size(156.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = 12.dp.toPx()
                    val inset = strokePx / 2f
                    val arcSize = Size(size.width - strokePx, size.height - strokePx)
                    drawArc(
                        color = trackColor,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = 360f * animatedSweep,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round),
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.results_score_fraction, state.score, state.totalQuestions),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("results_score_text"),
                    )
                    Text(
                        text = stringResource(R.string.results_title),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Text(
                text = tierMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StatPill(
                    label = stringResource(R.string.results_accuracy_label),
                    value = "${state.accuracyPercent}%",
                    modifier = Modifier.weight(1f),
                )
                StatPill(
                    label = stringResource(R.string.results_best_streak_label),
                    value = "${state.bestStreak}x",
                    modifier = Modifier.weight(1f),
                )
                StatPill(
                    label = stringResource(R.string.results_time_label),
                    value = formatDurationSeconds(state.durationSeconds),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun StatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AnswerReviewCard(
    record: AnswerRecord,
    isBookmarked: Boolean,
) {
    val semantic = QuizPulseTheme.semantic
    val statusColor = if (record.isCorrect) semantic.correct else semantic.wrong
    val pickedText = record.selectedOptionIndex?.let { record.question.options[it] }
        ?: stringResource(R.string.results_unanswered)
    val correctText = record.question.options[record.question.answerIndex]

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = if (record.isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Q${record.questionIndex + 1} • ${record.question.topicTag}",
                        style = MaterialTheme.typography.labelMedium,
                        color = statusColor,
                    )
                }

                if (isBookmarked) {
                    Icon(
                        imageVector = Icons.Rounded.Bookmark,
                        contentDescription = stringResource(R.string.quiz_bookmark_cd),
                        tint = semantic.streak,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Text(
                text = record.question.text,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Text(
                text = stringResource(R.string.results_your_answer, pickedText),
                style = MaterialTheme.typography.bodySmall,
                color = statusColor,
            )

            if (!record.isCorrect) {
                Text(
                    text = stringResource(R.string.results_correct_answer, correctText),
                    style = MaterialTheme.typography.bodySmall,
                    color = semantic.correct,
                )
            }

            Text(
                text = record.question.explanation,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
