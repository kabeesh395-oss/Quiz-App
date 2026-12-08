package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.PreferencesRepository
import com.example.data.QuizCatalog
import com.example.data.QuizRepository
import com.example.model.AnswerRecord
import com.example.model.AppPreferences
import com.example.model.LiveNotification
import com.example.model.NotificationCategory
import com.example.model.QuizAttemptSummary
import com.example.model.QuizDeck
import com.example.notifications.NotificationDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class MainTab {
    PLAY,
    HISTORY,
    ALERTS,
}

sealed interface QuizFlowState {
    data object Hub : QuizFlowState

    data class ActiveQuiz(
        val deck: QuizDeck,
        val currentIndex: Int = 0,
        val score: Int = 0,
        val selectedOptionIndex: Int? = null,
        val streak: Int = 0,
        val bestStreak: Int = 0,
        val answers: List<AnswerRecord> = emptyList(),
        val isTimedMode: Boolean = true,
        val remainingSeconds: Int = QuizViewModel.QUESTION_TIME_LIMIT_SECONDS,
        val timedOutCurrent: Boolean = false,
        val elapsedSessionSeconds: Int = 0,
        val bookmarkedQuestionIds: Set<String> = emptySet(),
    ) : QuizFlowState {
        val currentQuestion = deck.questions[currentIndex]
        val isAnswered: Boolean get() = selectedOptionIndex != null || timedOutCurrent
        val isLastQuestion: Boolean get() = currentIndex == deck.questions.lastIndex
        val progressFraction: Float get() = (currentIndex + if (isAnswered) 1 else 0).toFloat() / deck.questions.size
    }

    data class Results(
        val deck: QuizDeck,
        val score: Int,
        val totalQuestions: Int,
        val bestStreak: Int,
        val durationSeconds: Int,
        val answers: List<AnswerRecord>,
        val isNewPersonalBest: Boolean,
        val bookmarkedQuestionIds: Set<String>,
    ) : QuizFlowState {
        val accuracyPercent: Int
            get() = if (totalQuestions <= 0) 0 else ((score * 100f) / totalQuestions).toInt()
    }
}

class QuizViewModel(
    private val repository: QuizRepository,
    private val preferencesRepository: PreferencesRepository,
    private val notificationDispatcher: NotificationDispatcher,
    private val enableRealtimeTimerLoop: Boolean = true,
) : ViewModel() {

    val decks: List<QuizDeck> = QuizCatalog.decks

    val preferences: StateFlow<AppPreferences> = preferencesRepository.preferences

    val attempts: StateFlow<List<QuizAttemptSummary>> = repository.attempts.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val notifications: StateFlow<List<LiveNotification>> = repository.notifications.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val unreadAlertCount: StateFlow<Int> = notifications
        .map { list -> list.count { !it.isRead } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0,
        )

    private val _selectedTab = MutableStateFlow(MainTab.PLAY)
    val selectedTab: StateFlow<MainTab> = _selectedTab.asStateFlow()

    private val _quizState = MutableStateFlow<QuizFlowState>(QuizFlowState.Hub)
    val quizState: StateFlow<QuizFlowState> = _quizState.asStateFlow()

    private val _activeBanner = MutableStateFlow<LiveNotification?>(null)
    val activeBanner: StateFlow<LiveNotification?> = _activeBanner.asStateFlow()

    private val _hasSystemNotificationPermission = MutableStateFlow(notificationDispatcher.hasSystemPermission())
    val hasSystemNotificationPermission: StateFlow<Boolean> = _hasSystemNotificationPermission.asStateFlow()

    private var timerJob: Job? = null
    private var bannerDismissJob: Job? = null
    private var questionStartedAtMillis: Long = 0L
    private var nextSystemNotificationId: Int = 1001

    fun selectTab(tab: MainTab) {
        _selectedTab.value = tab
        if (tab == MainTab.ALERTS) {
            markAllAlertsRead()
        }
    }

    fun refreshNotificationPermission() {
        _hasSystemNotificationPermission.value = notificationDispatcher.hasSystemPermission()
    }

    fun startQuiz(deckId: String) {
        val deck = QuizCatalog.deckById(deckId)
        val timed = preferences.value.timedModeEnabled
        _selectedTab.value = MainTab.PLAY
        questionStartedAtMillis = System.currentTimeMillis()
        _quizState.value = QuizFlowState.ActiveQuiz(
            deck = deck,
            isTimedMode = timed,
            remainingSeconds = QUESTION_TIME_LIMIT_SECONDS,
        )
        startQuestionTimerIfNeeded()
    }

    fun selectOption(optionIndex: Int) {
        val state = _quizState.value as? QuizFlowState.ActiveQuiz ?: return
        // Strict guard preventing double scoring or changing answer after selection/timeout
        if (state.isAnswered) return
        if (optionIndex !in state.currentQuestion.options.indices) return

        timerJob?.cancel()

        val elapsedForQuestion = computeElapsedSeconds(state.isTimedMode, state.remainingSeconds)
        val isCorrect = optionIndex == state.currentQuestion.answerIndex
        val newScore = if (isCorrect) state.score + 1 else state.score
        val newStreak = if (isCorrect) state.streak + 1 else 0
        val newBestStreak = maxOf(state.bestStreak, newStreak)

        val record = AnswerRecord(
            questionIndex = state.currentIndex,
            question = state.currentQuestion,
            selectedOptionIndex = optionIndex,
            isCorrect = isCorrect,
            timedOut = false,
            elapsedSeconds = elapsedForQuestion,
        )

        _quizState.value = state.copy(
            score = newScore,
            selectedOptionIndex = optionIndex,
            streak = newStreak,
            bestStreak = newBestStreak,
            answers = state.answers + record,
            elapsedSessionSeconds = state.elapsedSessionSeconds + elapsedForQuestion,
        )

        if (isCorrect && preferences.value.streakAlertsEnabled && newStreak in STREAK_MILESTONES) {
            emitRealtimeNotification(
                title = "${newStreak}x Answer Streak!",
                body = "You answered $newStreak questions in a row accurately in ${state.deck.title}.",
                category = NotificationCategory.STREAK,
                alsoPostSystem = true,
            )
        }
    }

    fun nextQuestion() {
        val state = _quizState.value as? QuizFlowState.ActiveQuiz ?: return
        if (!state.isAnswered) return

        if (state.isLastQuestion) {
            completeQuiz(state)
        } else {
            questionStartedAtMillis = System.currentTimeMillis()
            _quizState.value = state.copy(
                currentIndex = state.currentIndex + 1,
                selectedOptionIndex = null,
                timedOutCurrent = false,
                remainingSeconds = QUESTION_TIME_LIMIT_SECONDS,
            )
            startQuestionTimerIfNeeded()
        }
    }

    fun restartQuiz() {
        val deck = when (val state = _quizState.value) {
            is QuizFlowState.ActiveQuiz -> state.deck
            is QuizFlowState.Results -> state.deck
            QuizFlowState.Hub -> decks.first()
        }
        timerJob?.cancel()
        startQuiz(deck.id)
    }

    fun exitToHub() {
        timerJob?.cancel()
        _quizState.value = QuizFlowState.Hub
    }

    fun toggleBookmark(questionId: String) {
        when (val state = _quizState.value) {
            is QuizFlowState.ActiveQuiz -> {
                val updated = if (questionId in state.bookmarkedQuestionIds) {
                    state.bookmarkedQuestionIds - questionId
                } else {
                    state.bookmarkedQuestionIds + questionId
                }
                _quizState.value = state.copy(bookmarkedQuestionIds = updated)
            }
            is QuizFlowState.Results -> {
                val updated = if (questionId in state.bookmarkedQuestionIds) {
                    state.bookmarkedQuestionIds - questionId
                } else {
                    state.bookmarkedQuestionIds + questionId
                }
                _quizState.value = state.copy(bookmarkedQuestionIds = updated)
            }
            QuizFlowState.Hub -> Unit
        }
    }

    fun setDarkMode(enabled: Boolean) {
        preferencesRepository.setDarkMode(enabled)
    }

    fun setTimedMode(enabled: Boolean) {
        preferencesRepository.setTimedMode(enabled)
    }

    fun setOsNotificationsEnabled(enabled: Boolean) {
        preferencesRepository.setOsNotificationsEnabled(enabled)
        refreshNotificationPermission()
    }

    fun setStreakAlertsEnabled(enabled: Boolean) {
        preferencesRepository.setStreakAlertsEnabled(enabled)
    }

    fun setTimerAlertsEnabled(enabled: Boolean) {
        preferencesRepository.setTimerAlertsEnabled(enabled)
    }

    fun dismissBanner() {
        bannerDismissJob?.cancel()
        _activeBanner.value = null
    }

    fun markAllAlertsRead() {
        viewModelScope.launch {
            repository.markAllNotificationsRead()
        }
    }

    fun clearAlerts() {
        viewModelScope.launch {
            repository.clearNotifications()
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearAttempts()
        }
    }

    fun sendLiveTestAlert() {
        val postedToOs = preferences.value.osNotificationsEnabled && notificationDispatcher.hasSystemPermission()
        val body = if (postedToOs) {
            "Real-time alert channel is active — delivered both in-app and to Android Notifications."
        } else {
            "In-app real-time alert delivered. Grant Android notification permission to also push to the status bar."
        }
        emitRealtimeNotification(
            title = "Live Alert Active",
            body = body,
            category = NotificationCategory.SYSTEM,
            alsoPostSystem = true,
        )
    }

    private fun completeQuiz(state: QuizFlowState.ActiveQuiz) {
        timerJob?.cancel()
        val total = state.deck.questions.size
        val duration = state.elapsedSessionSeconds.coerceAtLeast(1)

        // Transition immediately to Results so UI updates instantaneously
        _quizState.value = QuizFlowState.Results(
            deck = state.deck,
            score = state.score,
            totalQuestions = total,
            bestStreak = state.bestStreak,
            durationSeconds = duration,
            answers = state.answers,
            isNewPersonalBest = false,
            bookmarkedQuestionIds = state.bookmarkedQuestionIds,
        )

        viewModelScope.launch {
            val previousBest = repository.getBestScoreForDeck(state.deck.id)
            val isPersonalBest = previousBest == null || state.score > previousBest

            repository.recordAttempt(
                deckId = state.deck.id,
                deckTitle = state.deck.title,
                score = state.score,
                totalQuestions = total,
                bestStreak = state.bestStreak,
                durationSeconds = duration,
            )

            _quizState.update { current ->
                if (current is QuizFlowState.Results && current.deck.id == state.deck.id) {
                    current.copy(isNewPersonalBest = isPersonalBest && state.score > 0)
                } else {
                    current
                }
            }

            if (isPersonalBest && previousBest != null && state.score > 0) {
                emitRealtimeNotification(
                    title = "New Personal Best: ${state.score}/$total",
                    body = "You beat your previous high of $previousBest/$total in ${state.deck.title}!",
                    category = NotificationCategory.PERSONAL_BEST,
                    alsoPostSystem = true,
                )
            } else {
                emitRealtimeNotification(
                    title = "Quiz Complete: ${state.score}/$total",
                    body = "${state.deck.title} finished with ${((state.score * 100f) / total).toInt()}% accuracy and ${state.bestStreak}x best streak.",
                    category = NotificationCategory.COMPLETION,
                    alsoPostSystem = true,
                )
            }
        }
    }

    private fun startQuestionTimerIfNeeded() {
        timerJob?.cancel()
        if (!enableRealtimeTimerLoop) return
        val initial = _quizState.value as? QuizFlowState.ActiveQuiz ?: return
        if (!initial.isTimedMode || initial.isAnswered) return

        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val current = _quizState.value as? QuizFlowState.ActiveQuiz ?: break
                if (current.isAnswered || !current.isTimedMode) break

                val nextRemaining = (current.remainingSeconds - 1).coerceAtLeast(0)
                if (nextRemaining == TIMER_WARNING_SECONDS && preferences.value.timerAlertsEnabled) {
                    emitRealtimeNotification(
                        title = "5 Seconds Remaining",
                        body = "Lock in your choice for Question ${current.currentIndex + 1} before time runs out.",
                        category = NotificationCategory.TIMER,
                        alsoPostSystem = false,
                    )
                }

                if (nextRemaining == 0) {
                    handleQuestionTimeout(current)
                    break
                } else {
                    _quizState.value = current.copy(remainingSeconds = nextRemaining)
                }
            }
        }
    }

    internal fun handleQuestionTimeout(current: QuizFlowState.ActiveQuiz) {
        if (current.isAnswered) return
        val record = AnswerRecord(
            questionIndex = current.currentIndex,
            question = current.currentQuestion,
            selectedOptionIndex = null,
            isCorrect = false,
            timedOut = true,
            elapsedSeconds = QUESTION_TIME_LIMIT_SECONDS,
        )
        _quizState.value = current.copy(
            remainingSeconds = 0,
            timedOutCurrent = true,
            streak = 0,
            answers = current.answers + record,
            elapsedSessionSeconds = current.elapsedSessionSeconds + QUESTION_TIME_LIMIT_SECONDS,
        )
        if (preferences.value.timerAlertsEnabled) {
            emitRealtimeNotification(
                title = "Time Expired on Q${current.currentIndex + 1}",
                body = "Answer locked. Review the explanation and tap Next to continue.",
                category = NotificationCategory.TIMER,
                alsoPostSystem = false,
            )
        }
    }

    private fun computeElapsedSeconds(isTimedMode: Boolean, remainingSeconds: Int): Int {
        return if (isTimedMode) {
            (QUESTION_TIME_LIMIT_SECONDS - remainingSeconds).coerceAtLeast(1)
        } else {
            val delta = ((System.currentTimeMillis() - questionStartedAtMillis) / 1000L).toInt()
            delta.coerceAtLeast(1)
        }
    }

    private fun emitRealtimeNotification(
        title: String,
        body: String,
        category: NotificationCategory,
        alsoPostSystem: Boolean,
    ) {
        viewModelScope.launch {
            val saved = repository.recordNotification(
                title = title,
                body = body,
                category = category,
            )
            _activeBanner.value = saved
            bannerDismissJob?.cancel()
            bannerDismissJob = viewModelScope.launch {
                delay(BANNER_AUTO_DISMISS_MS)
                if (_activeBanner.value?.id == saved.id) {
                    _activeBanner.value = null
                }
            }
            if (alsoPostSystem && preferences.value.osNotificationsEnabled) {
                notificationDispatcher.postSystemNotification(
                    notificationId = nextSystemNotificationId++,
                    title = title,
                    body = body,
                    category = category,
                )
            }
        }
    }

    override fun onCleared() {
        timerJob?.cancel()
        bannerDismissJob?.cancel()
        super.onCleared()
    }

    companion object {
        const val QUESTION_TIME_LIMIT_SECONDS = 20
        const val TIMER_WARNING_SECONDS = 5
        private const val BANNER_AUTO_DISMISS_MS = 3600L
        private val STREAK_MILESTONES = setOf(3, 5, 7, 10)
    }

    class Factory(
        private val repository: QuizRepository,
        private val preferencesRepository: PreferencesRepository,
        private val notificationDispatcher: NotificationDispatcher,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return QuizViewModel(
                repository = repository,
                preferencesRepository = preferencesRepository,
                notificationDispatcher = notificationDispatcher,
            ) as T
        }
    }
}
